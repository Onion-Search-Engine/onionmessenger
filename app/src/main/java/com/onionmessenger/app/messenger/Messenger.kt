package com.onionmessenger.app.messenger

import com.onionmessenger.app.contacts.Avatar
import com.onionmessenger.app.contacts.Contact
import com.onionmessenger.app.contacts.ContactCode
import com.onionmessenger.app.crypto.DecryptionException
import com.onionmessenger.app.crypto.PasswordBox
import com.onionmessenger.app.crypto.PublicKeys
import com.onionmessenger.app.crypto.RatchetKeys
import com.onionmessenger.app.files.FileStore
import com.onionmessenger.app.transport.Connection
import com.onionmessenger.app.transport.Transport
import com.onionmessenger.app.transport.TransportAddress
import com.onionmessenger.app.transport.TransportState
import com.onionmessenger.app.transport.closingOnTimeout
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.selects.select
import java.nio.ByteBuffer
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException
import java.io.OutputStream
import java.security.GeneralSecurityException
import java.security.MessageDigest
import java.util.Base64
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/** Why the last delivery attempt to a contact failed. */
enum class DeliveryIssue {
    UNREACHABLE,

    /** They answered but refused the message, most likely because they have not added us yet. */
    REJECTED,

    /** Their address served keys that do not match the contact code. No message was sent. */
    KEY_MISMATCH,

    /** A file of theirs does not fit on this device. */
    NO_SPACE,
}

enum class AddContactResult { ADDED, UPDATED, OWN_CODE }

/**
 * Connects identity, contacts, encryption and transports: encrypts and sends, receives and
 * decrypts, and keeps retrying queued messages until the recipient's device confirms them.
 *
 * @param autoDownloadLimit files up to this size are downloaded without asking.
 * @param openRequests whether people without an invitation may ask to be added.
 * @param transports in order of preference: each is tried before the ones after it.
 */
class Messenger internal constructor(
    private val profile: Profile,
    private val store: ConversationStore,
    private val sessions: SessionStore,
    private val requests: RequestStore,
    private val files: FileStore,
    private val transports: List<Transport>,
    private val scope: CoroutineScope,
    private val autoDownloadLimit: () -> Long = { 0 },
    private val openRequests: () -> Boolean = { true },
    private val retryDelaysMillis: List<Long> = DEFAULT_RETRY_DELAYS,
    private val now: () -> Long = System::currentTimeMillis,
    /** Debug builds answer [FrameType.ECHO], for [probeLatency]. */
    private val debuggable: Boolean = false,
    /** Sound for calls; none means calls are neither made nor answered. */
    private val media: CallMedia? = null,
    /** Whether calls go at the lowest quality, to save data. */
    private val compactCalls: () -> Boolean = { false },
    /** Pictures for calls; none means calls stay voice only, as with phones before 0.20. */
    private val video: CallVideoMedia? = null,
    private val callTiming: CallTiming = CallTiming(),
) {
    private class Outbox(val wake: Channel<Unit>, val job: Job) {
        /** Set whenever something got through. */
        @Volatile var progress = false
    }

    private val outboxes = ConcurrentHashMap<String, Outbox>()
    private val issues = MutableStateFlow<Map<String, DeliveryIssue>>(emptyMap())
    val deliveryIssues: StateFlow<Map<String, DeliveryIssue>> = issues.asStateFlow()

    /** How many blocks of a file have been transferred, by [SharedFile.stored]. */
    private val transferred = MutableStateFlow<Map<String, Int>>(emptyMap())
    val transfers: StateFlow<Map<String, Int>> = transferred.asStateFlow()

    /** Our own code to share. Transports that reveal our location are left out unless asked for. */
    fun contactCode(includeLocation: Boolean): Flow<ContactCode> =
        combine(combine(transports.map { it.localAddresses }) {}, profile.name) { _, name ->
            ContactCode(name, ownAddresses(includeLocation), profile.identity.fingerprint)
        }

    private fun ownAddresses(includeLocation: Boolean): List<TransportAddress> = transports
        .filter { includeLocation || !it.revealsLocation }
        .flatMap { it.localAddresses.value }
        .take(ContactCode.MAX_ADDRESSES)

    /** Call once, before any transport starts. Starting and stopping them is up to the caller. */
    fun start() {
        val shared = store.conversations.value.messages.filter { it.file != null }
        // Before anything else can add a file.
        files.keepOnly(shared.mapNotNull { it.file?.stored }.toSet())
        transferred.value = shared.filter { !it.isOutgoing && it.file?.state == FileState.WANTED }
            .mapNotNull { it.file }.associate { it.stored to files.blocks(it.stored) }
        scope.launch { sessions.keepOnly(::contactIds) }
        // Accepted just before the app was stopped.
        scope.launch { requests.update { all -> all.copy(pending = all.pending.filter { it.id !in contactIds() }) } }
        for (transport in transports) {
            transport.listen(::serve)
            scope.launch {
                transport.state.collect { if (it == TransportState.Ready) wakeAll() }
            }
            // Contacts are told about new addresses as soon as they can be reached.
            scope.launch { transport.localAddresses.collect { wakeAll() } }
            scope.launch {
                transport.nearby.collect { peers ->
                    store.conversations.value.contacts
                        .filter { contact -> peers.any { it.beacon.matches(contact.fingerprint) } }
                        .forEach { wake(it.id) }
                }
            }
        }
        scope.launch { removeExpired() }
        scope.launch { profile.avatar.collect { wakeAll() } }
        scope.launch { profile.name.collect { wakeAll() } }
        store.conversations.value.contacts.forEach { openOutbox(it.id) }
    }

    /** Lets us and [contactId] connect directly, which shows each of us the other's IP address. */
    suspend fun setAllowDirect(contactId: String, allow: Boolean) {
        updateContact(contactId) { it.copy(allowDirect = allow) }
        wake(contactId)
    }

    /** Also starts the time of the messages that disappear once seen. */
    suspend fun markRead(contactId: String) = store.update { data ->
        val seen = now()
        data.copy(
            contacts = data.contacts.map { if (it.id == contactId) it.copy(unread = 0) else it },
            messages = data.messages.map {
                if (it.contactId == contactId && it.expiresIn != null && it.expiresAt == null) it.copy(expiresAt = seen + it.expiresIn * 1000) else it
            },
        )
    }

    /**
     * Makes messages in this chat disappear [seconds] after they have been sent or seen, or keeps
     * them if null. Applies to new messages, on both sides: the contact is told.
     */
    suspend fun setExpiry(contactId: String, seconds: Long?) {
        require(seconds == null || seconds in MIN_EXPIRY..MAX_EXPIRY) { "Invalid expiry" }
        updateContact(contactId) { if (it.expiry == seconds) it else it.copy(expiry = seconds, expirySent = false) }
        wake(contactId)
    }

    /** The user has seen that the contact started a new session. */
    suspend fun dismissRenewal(contactId: String) = updateContact(contactId) { it.copy(renewed = null) }

    /** Hides the chat under [code], or shows it in the list again if null. */
    suspend fun hide(contactId: String, code: String?) {
        val key = code?.let { hiddenKey(it) }
        updateContact(contactId) { it.copy(hidden = key) }
    }

    /**
     * What chats hidden under [code] are marked with. Slow to guess even for someone who has the
     * stored data, and different for each profile, so that equal codes do not stand out.
     */
    suspend fun hiddenKey(code: String): String = withContext(Dispatchers.Default) {
        val salt = MessageDigest.getInstance("SHA-256").digest(HIDDEN_SALT + profile.identity.fingerprint.bytes).copyOf(16)
        Base64.getEncoder().encodeToString(PasswordBox.derive(code.trim(), salt))
    }

    /** Deletes messages whose time is up, for as long as the messenger runs. */
    private suspend fun removeExpired() {
        while (true) {
            deleteExpired()
            val next = store.conversations.value.messages.mapNotNull { it.expiresAt }.minOrNull()
            delay(((next ?: Long.MAX_VALUE) - now()).coerceIn(1_000L, EXPIRY_CHECK))
        }
    }

    internal suspend fun deleteExpired() {
        val time = now()
        var removed = emptyList<Message>()
        store.update { data ->
            removed = data.messages.filter { it.expiresAt != null && it.expiresAt <= time }
            if (removed.isEmpty()) data else data.copy(messages = data.messages - removed.toSet())
        }
        removed.forEach { message -> message.file?.let { discard(it) } }
    }

    /** Shows the contact under [alias] on this device only. Null goes back to the name they chose. */
    suspend fun rename(contactId: String, alias: String?) {
        require(alias == null || ContactCode.isValidName(alias)) { "Invalid name" }
        updateContact(contactId) { it.copy(alias = alias) }
    }

    /**
     * Forgets the contact and the whole conversation. They are not told, and whatever they send
     * from now on is refused as from any stranger.
     */
    suspend fun removeContact(contactId: String) {
        var removed = emptyList<Message>()
        store.update { data ->
            removed = data.messagesWith(contactId)
            Conversations(data.contacts.filter { it.id != contactId }, data.messages.filter { it.contactId != contactId })
        }
        outboxes.remove(contactId)?.job?.cancelAndJoin()
        sessions.keepOnly(::contactIds)
        removed.forEach { message -> message.file?.let { discard(it) } }
        issues.update { it - contactId }
    }

    private fun contactIds() = store.conversations.value.contacts.map { it.id }.toSet()

    private suspend fun updateContact(id: String, change: (Contact) -> Contact) = store.update { data ->
        data.copy(contacts = data.contacts.map { if (it.id == id) change(it) else it })
    }

    /**
     * Adds the owner of [code], or updates them if they are a contact already. If they have not
     * added us, they get a request, together with [note] if it is not empty.
     *
     * @param verified whether the user has seen the code on the other person's own device.
     */
    suspend fun addContact(
        code: ContactCode, allowDirect: Boolean = false, note: String = "", verified: Boolean = false,
    ): AddContactResult {
        require(note.length <= RequestBody.MAX_NOTE) { "Note too long" }
        if (code.fingerprint == profile.identity.fingerprint) return AddContactResult.OWN_CODE
        var result = AddContactResult.ADDED
        store.update { data ->
            val known = data.contact(code.fingerprint.hex)
            if (known == null) {
                result = AddContactResult.ADDED
                data.withNew(
                    // Our name is left open: sending it shows whether they have added us.
                    Contact(
                        code.name, code.addresses, code.fingerprint,
                        allowDirect = allowDirect,
                        // They have these from our code.
                        announced = ownAddresses(includeLocation = false),
                        verified = verified, awaiting = true, invite = code.invite,
                    ),
                )
            } else {
                // Same keys, so the same person: accept the new name and addresses.
                result = AddContactResult.UPDATED
                val updated = known.copy(
                    name = code.name, addresses = code.addresses, allowDirect = allowDirect,
                    verified = known.verified || verified, keyAlert = known.keyAlert && !verified,
                    // If they ignored the first request, this is the way to send another.
                    requestSent = false, invite = code.invite,
                    // The way back to a chat whose code was forgotten.
                    hidden = null,
                )
                data.copy(contacts = data.contacts.map { if (it.id == known.id) updated else it })
            }.let {
                // Goes with the request, and as an ordinary message once they have accepted.
                if (note.isBlank()) it else it.copy(messages = it.messages + newMessage(code.fingerprint.hex, note.trim()))
            }
        }
        requests.update { it.without(code.fingerprint.hex).unblock(code.fingerprint.hex) }
        openOutbox(code.fingerprint.hex)
        return result
    }

    private fun newMessage(contactId: String, text: String, file: SharedFile? = null): Message {
        val sent = now()
        val expiry = store.conversations.value.contact(contactId)?.expiry
        return Message(
            UUID.randomUUID().toString(), contactId, text, sent, MessageStatus.QUEUED, file,
            expiresIn = expiry, expiresAt = expiry?.let { sent + it * 1000 },
        )
    }

    /** An address belongs to one person. If it now comes with other keys, the earlier ones are in doubt. */
    private fun Conversations.withNew(contact: Contact) = copy(
        contacts = contacts.map { known ->
            if (known.verified && known.addresses.any { it in contact.addresses }) known.copy(verified = false, keyAlert = true) else known
        } + contact,
    )

    // --- Requests and verification ---------------------------------------------------------------

    /** Adds the sender as an unverified contact. Only now do they learn anything. */
    suspend fun acceptRequest(id: String) {
        val contact = requests.requests.value.pending.find { it.id == id }?.toContact() ?: return
        store.update { data ->
            // They have our addresses from our code, or they could not have asked.
            if (data.contact(id) != null) data else data.withNew(contact.copy(announced = ownAddresses(includeLocation = false)))
        }
        requests.update { it.without(id) }
        openOutbox(id)
    }

    /** The sender is not told. They can ask again, within the limits. */
    suspend fun declineRequest(id: String) = requests.update { it.without(id) }

    suspend fun declineAllRequests() = requests.update { it.copy(pending = emptyList()) }

    /** Like declining, but for good. */
    suspend fun blockRequest(id: String) = requests.update { it.block(id) }

    suspend fun unblock(id: String) = requests.update { it.unblock(id) }

    /** Returns null if there are too many already. */
    suspend fun createInvite(): Invite? {
        val invite = Invite.create(now())
        requests.update { all ->
            val valid = all.invites.filter { it.isValid(now()) }
            all.copy(invites = if (valid.size < Requests.MAX_INVITES) valid + invite else valid)
        }
        return invite.takeIf { it in requests.requests.value.invites }
    }

    suspend fun revokeInvite(invite: Invite) = requests.update { it.copy(invites = it.invites - invite) }

    suspend fun setVerified(contactId: String, verified: Boolean) =
        updateContact(contactId) { it.copy(verified = verified, keyAlert = false) }

    /** Compares what is on the other person's screen with what we have. Other keys end the trust in these. */
    suspend fun verify(contactId: String, code: ContactCode): Boolean {
        val matches = code.fingerprint.hex == contactId
        updateContact(contactId) { it.copy(verified = matches, keyAlert = !matches) }
        return matches
    }

    /** Queues [text], perhaps as an answer to [replyTo]. It leaves the queue only when the recipient's device has stored it. */
    suspend fun send(contactId: String, text: String, replyTo: Message? = null) {
        require(text.isNotBlank() && text.toByteArray().size <= MAX_TEXT_BYTES) { "Invalid message text" }
        val message = newMessage(contactId, text).copy(replyTo = replyTo?.takeIf { it.contactId == contactId }?.id)
        store.update { data ->
            requireNotNull(data.contact(contactId)) { "Unknown contact" }
            data.copy(messages = data.messages + message)
        }
        openOutbox(contactId)
    }

    // --- Files -----------------------------------------------------------------------------------

    /**
     * Stores an encrypted copy of what [write] puts out and offers it to the contact. Continues
     * even if the caller is gone.
     *
     * @throws IOException if the file cannot be read, or is too large.
     */
    suspend fun sendFile(contactId: String, name: String, write: (OutputStream) -> Unit) = scope.async(Dispatchers.IO) {
        val stored = files.create(write)
        val safeName = FileStore.safeName(name)
        val file = SharedFile(safeName, stored.size, Base64.getEncoder().encodeToString(stored.key), stored.name)
        val message = newMessage(contactId, safeName, file)
        store.update { data ->
            if (data.contact(contactId) == null) data else data.copy(messages = data.messages + message)
        }
        if (store.conversations.value.contact(contactId) == null) files.delete(stored.name) else openOutbox(contactId)
    }.await()

    suspend fun downloadFile(message: Message) {
        setFileState(message, FileState.WANTED, onlyFrom = setOf(FileState.OFFERED))
        wake(message.contactId)
    }

    /** Stops a download. It can be started again, from the beginning. */
    suspend fun cancelDownload(message: Message) {
        setFileState(message, FileState.OFFERED, onlyFrom = setOf(FileState.WANTED))
        message.file?.let { discard(it) }
    }

    /** Removes a message, and its file, from this device only. */
    suspend fun deleteMessage(message: Message) {
        store.update { data -> data.copy(messages = data.messages.filterNot { it.isSame(message) }) }
        message.file?.let { discard(it) }
    }

    /**
     * Removes one of the user's own messages here, and asks the contact's device to remove it too. A
     * message still waiting is simply never sent. What the contact has already read, copied or saved
     * stays with them, and a changed app could ignore the request.
     */
    suspend fun deleteForEveryone(message: Message) {
        require(message.isOutgoing) { "Only one's own messages" }
        val sent = message.status != MessageStatus.QUEUED
        store.update { data ->
            data.copy(
                contacts = if (!sent) data.contacts else data.contacts.map {
                    if (it.id == message.contactId) it.copy(deletions = it.deletions + message.id) else it
                },
                messages = data.messages.filterNot { it.isSame(message) },
            )
        }
        message.file?.let { discard(it) }
        if (sent) openOutbox(message.contactId)
    }

    /** Removes the file from this device. If the recipient does not have it yet, they will not get it. */
    suspend fun deleteFile(message: Message) {
        if (message.status == MessageStatus.QUEUED) {
            store.update { data -> data.copy(messages = data.messages.filterNot { it.isSame(message) }) }
        }
        setFileState(message, FileState.GONE)
        message.file?.let { discard(it) }
    }

    private suspend fun discard(file: SharedFile) = withContext(Dispatchers.IO) {
        files.delete(file.stored)
        transferred.update { it - file.stored }
    }

    private suspend fun setFileState(
        message: Message, state: FileState, onlyFrom: Set<FileState> = FileState.entries.toSet(),
    ) = store.update { data ->
        data.copy(
            messages = data.messages.map {
                if (it.isSame(message) && it.file != null && it.file.state in onlyFrom) it.copy(file = it.file.copy(state = state)) else it
            },
        )
    }

    private fun Message.isSame(other: Message) =
        id == other.id && contactId == other.contactId && isOutgoing == other.isOutgoing

    // --- Sending ---------------------------------------------------------------------------------

    private fun wakeAll() = outboxes.values.forEach { it.wake.trySend(Unit) }

    private fun wake(contactId: String) = outboxes[contactId]?.wake?.trySend(Unit)

    /** Starts delivering to a contact, or wakes the delivery up if it is already there. */
    private fun openOutbox(contactId: String) {
        outboxes.computeIfAbsent(contactId) {
            val wake = Channel<Unit>(Channel.CONFLATED)
            Outbox(wake, scope.launch(start = CoroutineStart.LAZY) { runOutbox(contactId, wake) })
        }.apply {
            job.start()
            wake.trySend(Unit)
        }
    }

    private suspend fun runOutbox(contactId: String, wake: Channel<Unit>) {
        var failures = 0
        while (true) {
            if (!hasWork(contactId)) {
                wake.receive()
                failures = 0
                continue
            }
            val issue = try {
                deliverQueued(contactId)
                null
            } catch (e: CancellationException) {
                throw e
            } catch (e: DeliveryException) {
                e.issue
            } catch (_: Exception) {
                DeliveryIssue.UNREACHABLE
            }
            issues.update { if (issue == null) it - contactId else it + (contactId to issue) }
            if (issue != null) {
                val delay = retryDelaysMillis[failures.coerceAtMost(retryDelaysMillis.lastIndex)]
                val woken = withTimeoutOrNull(delay) { wake.receive() } != null
                val progress = outboxes[contactId]?.run { progress.also { progress = false } } ?: false
                failures = if (woken || progress) 0 else failures + 1
            }
        }
    }

    private class DeliveryException(val issue: DeliveryIssue) : IOException(issue.name)

    private fun hasWork(contactId: String): Boolean {
        val data = store.conversations.value
        val contact = data.contact(contactId) ?: return false
        // Nothing but the user's own messages is worth trying again and again until they accept.
        if (contact.awaiting && contact.requestSent) return data.queuedFor(contactId).isNotEmpty()
        return data.queuedFor(contactId).isNotEmpty() || newAddressesFor(contact) != null ||
            !hasAvatar(contact) || contact.sentName != profile.name.value || contact.deletions.isNotEmpty() ||
            data.incomingFiles(contactId, FileState.WANTED).isNotEmpty() ||
            data.incomingFiles(contactId, FileState.RECEIVED).isNotEmpty() || !contact.expirySent
    }

    /** The addresses [contact] should have, or null if they have them already. */
    private fun newAddressesFor(contact: Contact): List<TransportAddress>? =
        ownAddresses(includeLocation = contact.allowDirect).takeIf { it != contact.announced }

    private fun hasAvatar(contact: Contact) = contact.sentAvatar == profile.avatar.value?.id.orEmpty()

    private suspend fun deliverQueued(contactId: String) {
        val contact = requireNotNull(store.conversations.value.contact(contactId))
        for ((transport, address) in routesTo(contact)) {
            try {
                val connection = transport.dial(address)
                connection.use {
                    closingOnTimeout(connection, SESSION_TIMEOUT) { extend -> runSession(contact, connection, extend) }
                }
                return
            } catch (e: DeliveryException) {
                throw e
            } catch (_: IOException) {
                // Not there, or someone else is. Try the next route.
            }
        }
        throw DeliveryException(DeliveryIssue.UNREACHABLE)
    }

    /**
     * For a prototype of calls: for each way to reach [contactId], how long small packets sent every
     * 20 ms take there and back during [seconds]. Debug builds only.
     */
    internal suspend fun probeLatency(contactId: String, seconds: Int): List<LatencyProbe.Result> = withContext(Dispatchers.IO) {
        check(debuggable)
        val contact = store.conversations.value.contacts.first { it.id == contactId }
        // Right after starting, Tor and I2P need a while.
        withTimeoutOrNull(300_000) { while (routesTo(contact).none { it.first.scheme == "tor" }) delay(2_000) }
        routesTo(contact).map { (transport, address) ->
            val route = "${transport.scheme} ${address.value.take(12)}…"
            val rtt = java.util.Collections.synchronizedList(mutableListOf<Double>())
            var sent = 0
            try {
                transport.dial(address).use { connection ->
                    val channel = FrameChannel.dial(connection, contact.fingerprint)
                    channel.authenticate(contact.keys ?: fetchKeys(contact, channel))
                    val reader = launch {
                        while (true) {
                            val frame = channel.receive() ?: break
                            if (frame.type != FrameType.ECHO) break
                            val at = java.nio.ByteBuffer.wrap(frame.body).long
                            rtt += (System.nanoTime() - at) / 1e6
                            if (rtt.size >= sent && sent >= seconds * 1000 / LatencyProbe.INTERVAL_MS) break
                        }
                    }
                    val count = (seconds * 1000 / LatencyProbe.INTERVAL_MS).toInt()
                    val start = System.nanoTime()
                    repeat(count) { i ->
                        val body = java.nio.ByteBuffer.allocate(LatencyProbe.PAYLOAD).putLong(System.nanoTime()).array()
                        channel.send(Frame(FrameType.ECHO, body))
                        sent++
                        // On a fixed clock, as a microphone delivers, however long sending took.
                        val next = start + (i + 1) * LatencyProbe.INTERVAL_MS * 1_000_000
                        val wait = (next - System.nanoTime()) / 1_000_000
                        if (wait > 0) delay(wait)
                    }
                    withTimeoutOrNull(10_000) { reader.join() }
                    reader.cancel()
                }
            } catch (e: IOException) {
                android.util.Log.i("LatencyProbe", "$route failed: $e")
            }
            LatencyProbe.Result(route, sent, rtt.toList()).also { android.util.Log.i("LatencyProbe", it.toString()) }
        }
    }

    // --- Calls ----------------------------------------------------------------------------------

    private val callState = MutableStateFlow<CallState?>(null)

    /** The call going on or just ended, if any. */
    val call: StateFlow<CallState?> = callState.asStateFlow()

    private class Announced(val contactId: String, val at: Long, val features: Int)

    /** Calls announced in a message, by id, waiting for their CALL frame. */
    private val announcedCalls = ConcurrentHashMap<UUID, Announced>()

    private val videoSession = MutableStateFlow<VideoSession?>(null)

    /** The video of the call going on, once both phones have video; the camera stays off until the user turns it on. */
    val callVideo: StateFlow<VideoSession?> = videoSession.asStateFlow()

    /** What the user decided about the call ringing here: true to answer. */
    @Volatile private var decision: CompletableDeferred<Boolean>? = null

    /** Completed when the user hangs up. */
    @Volatile private var hangUp: CompletableDeferred<Unit>? = null
    @Volatile private var session: CallMedia.Session? = null
    private val callBusy = java.util.concurrent.atomic.AtomicBoolean(false)

    var muted: Boolean
        get() = session?.muted ?: false
        set(value) { session?.muted = value }
    var speaker: Boolean
        get() = session?.speaker ?: false
        set(value) { session?.speaker = value }

    /** The voice for calls: chosen before or during a call, and kept for the next one. */
    @Volatile var callVoice: com.onionmessenger.app.voice.VoiceDisguise.Preset = com.onionmessenger.app.voice.VoiceDisguise.Preset.OWN
        set(value) {
            field = value
            session?.voice = value
        }

    /** Calls [contactId], over the quickest way that reaches them. Does nothing if a call is going on. */
    fun call(contactId: String) {
        val contact = store.conversations.value.contact(contactId) ?: return
        if (media == null || !callBusy.compareAndSet(false, true)) return
        callState.value = CallState.Calling(contactId)
        hangUp = CompletableDeferred()
        scope.launch(Dispatchers.IO) {
            var reason = EndReason.UNREACHABLE
            var talked = 0L
            try {
                for ((transport, address) in routesTo(contact)) {
                    if (hangUp?.isCompleted == true) { reason = EndReason.HUNG_UP; break }
                    val connection = try {
                        transport.dial(address)
                    } catch (_: IOException) {
                        continue
                    }
                    val result = connection.use {
                        try {
                            closingOnTimeout(connection, SESSION_TIMEOUT) { extend ->
                                val channel = FrameChannel.dial(connection, contact.fingerprint)
                                val keys = contact.keys ?: fetchKeys(contact, channel)
                                channel.authenticate(keys)
                                val id = UUID.randomUUID()
                                val features = if (video != null) CallFeatures.VIDEO else 0
                                deliver(MessagePayload(id, now(), id.toString(), MessagePayload.Kind.CALL, features = features), keys, channel)
                                channel.send(Frame(FrameType.CALL, uuidBytes(id)))
                                runCall(channel, connection, contactId, transport.scheme, outgoing = true, extend)
                            }
                        } catch (_: IOException) {
                            null
                        } catch (_: DeliveryException) {
                            null
                        }
                    }
                    if (result != null) {
                        reason = result.first
                        talked = result.second
                        break
                    }
                }
            } finally {
                endCall(contactId, reason, talked, outgoing = true)
            }
        }
    }

    /** Answers the call ringing here. */
    fun answer() { decision?.complete(true) }

    /** Declines the call ringing here, or ends the one going on. */
    fun hangUp() {
        decision?.complete(false)
        hangUp?.complete(Unit)
    }

    /** On a connection that has just announced a call: rings, and carries the call if answered. */
    private suspend fun serveCall(channel: FrameChannel, connection: Connection, body: ByteArray, extend: () -> Unit) {
        val id = if (body.size == 16) uuidFrom(body) else throw IOException("Invalid call")
        val announced = announcedCalls.remove(id) ?: throw IOException("Unknown call")
        val contactId = announced.contactId
        if (System.nanoTime() - announced.at > CALL_ANNOUNCED_NANOS) throw IOException("Unknown call")
        // Not a stranger: the call was announced in a message only a contact could have sealed.
        if (media == null || !callBusy.compareAndSet(false, true)) {
            channel.send(Frame(FrameType.CALL_STATE, byteArrayOf(CallSignal.BUSY.toByte())))
            return
        }
        callState.value = CallState.Incoming(contactId)
        decision = CompletableDeferred()
        hangUp = CompletableDeferred()
        var reason = EndReason.LOST
        var talked = 0L
        try {
            val callerVideo = announced.features and CallFeatures.VIDEO != 0
            val result = runCall(channel, connection, contactId, scheme = "", outgoing = false, extend, callerVideo)
            reason = result.first
            talked = result.second
        } finally {
            endCall(contactId, reason, talked, outgoing = false)
        }
    }

    /**
     * Puts the call in the chat, like a message that neither side sends. It disappears with the chat's
     * other messages, and counts as read: a missed call has its own notification.
     */
    private fun logCall(contactId: String, reason: EndReason, seconds: Long, outgoing: Boolean) {
        // Cancelled before it rang anywhere: nothing happened worth keeping.
        if (outgoing && seconds == 0L && reason == EndReason.HUNG_UP && callState.value is CallState.Calling) return
        scope.launch {
            val sent = now()
            store.update { data ->
                val contact = data.contact(contactId) ?: return@update data
                val expiry = contact.expiry
                data.copy(
                    messages = data.messages + Message(
                        UUID.randomUUID().toString(), contactId, "", sent,
                        if (outgoing) MessageStatus.DELIVERED else MessageStatus.RECEIVED,
                        expiresIn = expiry, expiresAt = expiry?.let { sent + it * 1000 },
                        call = CallLog(seconds, reason.name),
                    ),
                )
            }
        }
    }

    /**
     * Both sides of a call, once the connection is there: ringing, then the sound both ways until
     * someone hangs up or the connection breaks. Returns why it ended and for how many seconds they talked.
     */
    private suspend fun runCall(
        channel: FrameChannel,
        connection: Connection,
        contactId: String,
        scheme: String,
        outgoing: Boolean,
        extend: () -> Unit,
        callerVideo: Boolean = false,
    ): Pair<EndReason, Long> = coroutineScope {
        val sending = Any()
        // Set by the reader when the phone called says it has video too.
        val calledVideo = java.util.concurrent.atomic.AtomicBoolean(false)
        val heardAt = java.util.concurrent.atomic.AtomicLong(System.nanoTime())
        // Set once the other phone is known to say that it is still there (0.20.1 and later).
        val saysStillHere = java.util.concurrent.atomic.AtomicBoolean(false)
        fun send(frame: Frame) = synchronized(sending) { channel.send(frame) }
        fun signal(value: Int) = send(Frame(FrameType.CALL_STATE, byteArrayOf(value.toByte())))
        val signals = Channel<Int>(Channel.UNLIMITED)
        val reader = launch(Dispatchers.IO) {
            try {
                while (true) {
                    val frame = channel.receive() ?: break
                    extend()
                    heardAt.set(System.nanoTime())
                    when (frame.type) {
                        FrameType.AUDIO -> session?.play(frame.body)
                        FrameType.CALL_STATE -> if (frame.body.size == 1) {
                            val value = frame.body[0].toInt()
                            if (value == CallSignal.VIDEO) {
                                if (outgoing && video != null) calledVideo.set(true)
                            } else {
                                signals.send(value)
                            }
                        } else if (frame.body.firstOrNull()?.toInt() == CallSignal.STILL_HERE) {
                            saysStillHere.set(true)
                        }
                        FrameType.VIDEO -> videoSession.value?.receive(frame.body)
                        FrameType.VIDEO_ACK -> videoSession.value?.acknowledged(frame.body)
                        else -> break
                    }
                }
            } catch (_: IOException) {
                // The connection broke: the same as hanging up, for this call.
            } finally {
                signals.close()
            }
        }
        val local = checkNotNull(hangUp)
        try {
            // Ringing.
            if (outgoing) {
                val answered = withTimeoutOrNull(RING_MILLIS) {
                    while (true) {
                        val next = select {
                            signals.onReceiveCatching { it.getOrNull() ?: -1 }
                            local.onAwait { 0 }
                        }
                        when (next) {
                            CallSignal.RINGING -> callState.value = CallState.Ringing(contactId)
                            CallSignal.ANSWER -> return@withTimeoutOrNull EndReason.HUNG_UP to true
                            CallSignal.DECLINE -> return@withTimeoutOrNull EndReason.DECLINED to false
                            CallSignal.BUSY -> return@withTimeoutOrNull EndReason.BUSY to false
                            0 -> { signal(CallSignal.HANG_UP); return@withTimeoutOrNull EndReason.HUNG_UP to false }
                            -1 -> return@withTimeoutOrNull EndReason.UNREACHABLE to false
                        }
                    }
                    @Suppress("UNREACHABLE_CODE") null
                } ?: run { signal(CallSignal.HANG_UP); EndReason.NO_ANSWER to false }
                if (!answered.second) return@coroutineScope answered.first to 0L
            } else {
                signal(CallSignal.RINGING)
                if (callerVideo && video != null) signal(CallSignal.VIDEO)
                val asked = checkNotNull(decision)
                val outcome = withTimeoutOrNull(RING_MILLIS) {
                    select {
                        asked.onAwait { if (it) 1 else 2 }
                        signals.onReceiveCatching { 3 }
                    }
                }
                when (outcome) {
                    1 -> signal(CallSignal.ANSWER)
                    2 -> { signal(CallSignal.DECLINE); return@coroutineScope EndReason.DECLINED to 0L }
                    // They hung up first, or nobody answered.
                    else -> { runCatching { signal(CallSignal.HANG_UP) }; return@coroutineScope EndReason.MISSED to 0L }
                }
            }
            // Talking.
            val started = System.nanoTime()
            callState.value = CallState.Active(contactId, started / 1_000_000, scheme)
            session = checkNotNull(media).start(compactCalls(), callVoice) { packet ->
                try {
                    send(Frame(FrameType.AUDIO, packet))
                } catch (_: IOException) {
                    // The reader sees it too and ends the call.
                }
            }
            val both = video != null && if (outgoing) calledVideo.get() else callerVideo
            if (both) {
                fun sendQuietly(type: Int, body: ByteArray) = try {
                    send(Frame(type, body))
                } catch (_: IOException) {
                    // As for the sound.
                }
                videoSession.value = checkNotNull(video).start(
                    compactCalls(), { sendQuietly(FrameType.VIDEO, it) }, { sendQuietly(FrameType.VIDEO_ACK, it) },
                )
            }
            val stillHere = launch(Dispatchers.IO) {
                try {
                    while (true) {
                        send(Frame(FrameType.CALL_STATE, byteArrayOf(CallSignal.STILL_HERE.toByte(), 0)))
                        delay(callTiming.stillHereMillis)
                    }
                } catch (_: IOException) {
                    // The reader sees it too and ends the call.
                }
            }
            // A connection can break without either phone being told, above all over Tor. An older
            // version that is muted is silent too, so only SESSION_TIMEOUT ends a call with one.
            val silence = async {
                while (true) {
                    val silent = (System.nanoTime() - heardAt.get()) / 1_000_000
                    if (saysStillHere.get() && silent >= callTiming.lostMillis) break
                    delay(callTiming.lostMillis / 20)
                }
            }
            val reason = select {
                signals.onReceiveCatching { if (it.getOrNull() == CallSignal.HANG_UP) EndReason.HUNG_UP else EndReason.LOST }
                silence.onAwait { EndReason.LOST }
                local.onAwait { EndReason.HUNG_UP }
            }
            silence.cancel()
            stillHere.cancel()
            if (local.isCompleted) {
                // On a broken connection sending can block until it is closed, which must not keep the call open.
                val goodbye = launch(Dispatchers.IO) { runCatching { signal(CallSignal.HANG_UP) } }
                withTimeoutOrNull(callTiming.goodbyeMillis) { goodbye.join() }
            }
            reason to (System.nanoTime() - started) / 1_000_000_000
        } finally {
            videoSession.value?.stop()
            videoSession.value = null
            session?.stop()
            session = null
            // Blocking reads end only when the connection closes.
            runCatching { connection.close() }
            reader.cancel()
        }
    }

    private fun endCall(contactId: String, reason: EndReason, seconds: Long, outgoing: Boolean) {
        logCall(contactId, reason, seconds, outgoing)
        session?.stop()
        session = null
        decision = null
        hangUp = null
        callState.value = CallState.Ended(contactId, reason, seconds)
        callBusy.set(false)
        scope.launch {
            delay(ENDED_SHOWN_MILLIS)
            callState.compareAndSet(CallState.Ended(contactId, reason, seconds), null)
        }
    }

    /** The contact called [name], for [probeLatency]. */
    internal fun probeTarget(name: String) = store.conversations.value.contacts.first { it.name == name }

    private fun routesTo(contact: Contact): List<Pair<Transport, TransportAddress>> = transports
        .filter { it.state.value == TransportState.Ready }
        .flatMap { transport ->
            val nearby = transport.nearby.value.filter { it.beacon.matches(contact.fingerprint) }.map { it.address }
            val known = contact.addresses.filter { it.scheme == transport.scheme && transport.isValid(it) }
                .filter { contact.allowDirect || !transport.revealsLocation }
            (nearby + known).map { transport to it }
        }

    private suspend fun runSession(contact: Contact, connection: Connection, extend: () -> Unit) {
        val channel = FrameChannel.dial(connection, contact.fingerprint)
        val keys = contact.keys ?: fetchKeys(contact, channel)
        channel.authenticate(keys)
        val progress = {
            outboxes[contact.id]?.progress = true
            extend()
        }
        var batch = 1
        while (true) {
            // Messages go between the parts of a file, so they need not wait for the end of it.
            try {
                deliverPending(contact.id, keys, channel, progress)
            } catch (e: DeliveryException) {
                if (e.issue == DeliveryIssue.REJECTED) sendRequest(contact.id, keys, channel)
                throw e
            }
            val message = store.conversations.value.incomingFiles(contact.id, FileState.WANTED).firstOrNull() ?: break
            val started = System.nanoTime()
            download(message, batch, channel, progress)
            val seconds = (System.nanoTime() - started) / 1e9
            batch = when {
                seconds < 2 -> (batch * 2).coerceAtMost(BlockRequest.MAX_COUNT)
                seconds > 8 -> (batch / 2).coerceAtLeast(1)
                else -> batch
            }
        }
    }

    /** Once. Their answer is the same whatever becomes of it. */
    private suspend fun sendRequest(contactId: String, keys: PublicKeys, channel: FrameChannel) {
        val data = store.conversations.value
        val contact = data.contact(contactId)?.takeIf { it.awaiting && !it.requestSent } ?: return
        val note = data.queuedFor(contactId).lastOrNull { it.file == null && it.text.length <= RequestBody.MAX_NOTE }
        val body = RequestBody(contact.invite, profile.name.value, ownAddresses(contact.allowDirect), note?.text.orEmpty())
        val payload = MessagePayload(UUID.randomUUID(), now(), body.encode(), MessagePayload.Kind.REQUEST)
        val offer = parseOffer(channel.request(Frame(FrameType.OFFER_REQUEST)))
        val envelope = sessions.sealOnce(keys, offer, channel.binding, payload.encode())
        val reply = channel.request(Frame(FrameType.REQUEST, profile.identity.publicKeys.toBody() + envelope.encode()))
        if (reply.type == FrameType.ACK) updateContact(contactId) { it.copy(requestSent = true, invite = null) }
    }

    private suspend fun deliverPending(contactId: String, keys: PublicKeys, channel: FrameChannel, progress: () -> Unit) {
        suspend fun deliver(payload: MessagePayload) {
            deliver(payload, keys, channel)
            accepted(contactId)
            progress()
        }
        for (message in store.conversations.value.queuedFor(contactId)) {
            val id = UUID.fromString(message.id)
            deliver(
                if (message.file == null) {
                    MessagePayload(id, message.sentAt, message.text, replyTo = message.replyTo?.let(::uuidOrNull))
                } else {
                    val offer = message.file.run { FileOffer(keyBytes, size, name) }
                    MessagePayload(id, message.sentAt, offer.encode(), MessagePayload.Kind.FILE)
                },
            )
            markDelivered(message)
            // Taken back while it was on its way.
            if (store.conversations.value.messages.none { it.isSame(message) }) {
                updateContact(contactId) { it.copy(deletions = (it.deletions + message.id).distinct()) }
            }
        }
        for (deleted in store.conversations.value.contact(contactId)?.deletions.orEmpty()) {
            deliver(MessagePayload(UUID.randomUUID(), now(), deleted, MessagePayload.Kind.DELETE))
            updateContact(contactId) { it.copy(deletions = it.deletions - deleted) }
        }
        store.conversations.value.contact(contactId)?.let(::newAddressesFor)?.let { addresses ->
            val text = addresses.joinToString("\n")
            deliver(MessagePayload(UUID.randomUUID(), now(), text, MessagePayload.Kind.ADDRESSES))
            updateContact(contactId) { it.copy(announced = addresses) }
        }
        if (store.conversations.value.contact(contactId)?.let(::hasAvatar) == false) {
            val avatar = profile.avatar.value
            val text = avatar?.let { Base64.getEncoder().encodeToString(it.bytes) }.orEmpty()
            deliver(MessagePayload(UUID.randomUUID(), now(), text, MessagePayload.Kind.AVATAR))
            updateContact(contactId) { it.copy(sentAvatar = avatar?.id.orEmpty()) }
        }
        store.conversations.value.contact(contactId)?.takeIf { !it.expirySent }?.let { contact ->
            deliver(MessagePayload(UUID.randomUUID(), now(), contact.expiry?.toString().orEmpty(), MessagePayload.Kind.TIMER))
            updateContact(contactId) { if (it.expiry == contact.expiry) it.copy(expirySent = true) else it }
        }
        val name = profile.name.value
        if (store.conversations.value.contact(contactId)?.let { it.sentName != name } == true) {
            deliver(MessagePayload(UUID.randomUUID(), now(), name, MessagePayload.Kind.NAME))
            updateContact(contactId) { it.copy(sentName = name) }
        }
        for (message in store.conversations.value.incomingFiles(contactId, FileState.RECEIVED)) {
            deliver(MessagePayload(UUID.randomUUID(), now(), message.id, MessagePayload.Kind.FILE_RECEIVED))
            setFileState(message, FileState.DONE, onlyFrom = setOf(FileState.RECEIVED))
        }
    }

    /** They treat us as a contact, so there is nothing left to ask for. */
    private suspend fun accepted(contactId: String) {
        if (store.conversations.value.contact(contactId)?.awaiting != true) return
        updateContact(contactId) { it.copy(awaiting = false, requestSent = false, invite = null) }
        wake(contactId)
    }

    private suspend fun deliver(payload: MessagePayload, keys: PublicKeys, channel: FrameChannel) {
        val contactId = keys.fingerprint.hex
        suspend fun attempt(session: SessionId, opening: ByteArray?): Boolean {
            val message = sessions.encrypt(keys, session, payload.encode())
            val envelope = Envelope(profile.identity.fingerprint, session, opening, message)
            val reply = channel.request(Frame(FrameType.MESSAGE, envelope.encode()))
            if (reply.type == FrameType.ACK) return true
            // They do not have this session, so it is of no use to us either.
            if (session in sessions.heard(contactId)) renewed(contactId)
            sessions.drop(contactId, session)
            return false
        }
        val session = sessions.current(contactId)
        if (session != null && attempt(session, opening = null)) return
        // They may have our fingerprint but not our keys yet.
        channel.request(Frame(FrameType.KEYS, profile.identity.publicKeys.toBody()))
        val offer = parseOffer(channel.request(Frame(FrameType.OFFER_REQUEST)))
        val opened = sessions.start(keys, offer, channel.binding)
        if (!attempt(opened.id, opened.opening)) throw DeliveryException(DeliveryIssue.REJECTED)
    }

    /** Fetches up to [count] more blocks of a file, beginning where the last attempt ended. */
    private suspend fun download(message: Message, count: Int, channel: FrameChannel, progress: () -> Unit) {
        val file = checkNotNull(message.file)
        val total = FileStore.blocksFor(file.size)
        val first = files.blocks(file.stored)
        if (first < total) {
            if (files.freeSpace < (total - first).toLong() * FileStore.SEALED_BLOCK_SIZE + SPARE_SPACE) {
                throw DeliveryException(DeliveryIssue.NO_SPACE)
            }
            val request = BlockRequest(UUID.fromString(message.id), first, minOf(count, total - first))
            var reply = channel.request(Frame(FrameType.FILE_REQUEST, request.encode()))
            for (index in first until first + request.count) {
                if (index > first) reply = channel.reply()
                try {
                    if (reply.type != FrameType.FILE_BLOCK) throw GeneralSecurityException("Refused")
                    files.append(file.stored, file.keyBytes, index, reply.body)
                } catch (_: GeneralSecurityException) {
                    // Withdrawn, or not what was promised.
                    setFileState(message, FileState.GONE, onlyFrom = setOf(FileState.WANTED))
                    discard(file)
                    // The rest of the batch may still be on its way. A new connection starts clean.
                    if (index > first) throw IOException("Invalid file block")
                    return
                }
                transferred.update { it + (file.stored to index + 1) }
                progress()
            }
        }
        if (files.blocks(file.stored) >= total) {
            setFileState(message, FileState.RECEIVED, onlyFrom = setOf(FileState.WANTED))
            transferred.update { it - file.stored }
        }
        // Cancelled or deleted while a block was on its way.
        val now = store.conversations.value.messages.find { it.isSame(message) }?.file?.state
        if (now == null || now == FileState.OFFERED || now == FileState.GONE) discard(file)
    }

    private suspend fun fetchKeys(contact: Contact, channel: FrameChannel): PublicKeys {
        val reply = channel.request(Frame(FrameType.KEYS_REQUEST))
        if (reply.type != FrameType.KEYS) throw IOException("Expected keys")
        val keys = parseKeys(reply.body)
        if (keys.fingerprint != contact.fingerprint) throw DeliveryException(DeliveryIssue.KEY_MISMATCH)
        saveKeys(keys)
        return keys
    }

    private suspend fun markDelivered(message: Message) = store.update { data ->
        data.copy(
            messages = data.messages.map {
                if (it == message) it.copy(status = MessageStatus.DELIVERED) else it
            },
        )
    }

    // --- Receiving -------------------------------------------------------------------------------

    private suspend fun serve(connection: Connection) = closingOnTimeout(connection, SESSION_TIMEOUT) { extend ->
        val channel = FrameChannel.accept(connection, profile.identity.fingerprint)
        var authenticated = false
        var offer: RatchetKeys? = null
        var echoes = 0
        while (true) {
            val frame = channel.receive() ?: break
            // Diallers must make sure who we are before they tell us who they are.
            if (!authenticated && frame.type != FrameType.KEYS_REQUEST && frame.type != FrameType.AUTHENTICATE) {
                throw IOException("Not authenticated")
            }
            val reply = when (frame.type) {
                FrameType.AUTHENTICATE -> {
                    channel.acceptProof(profile.identity, frame.body)
                    authenticated = true
                    Frame(FrameType.ACK)
                }
                FrameType.KEYS_REQUEST -> Frame(FrameType.KEYS, profile.identity.publicKeys.toBody())
                FrameType.KEYS -> {
                    saveKeys(parseKeys(frame.body))
                    // Same answer whether or not they are a contact.
                    Frame(FrameType.ACK)
                }
                FrameType.OFFER_REQUEST -> Frame(FrameType.OFFER, RatchetKeys.generate().also { offer = it }.public)
                FrameType.MESSAGE -> {
                    val accepted = accept(frame.body, offer, channel.binding)
                    // Good for one session only.
                    offer = null
                    // Strangers get no extra time.
                    if (accepted) extend()
                    Frame(if (accepted) FrameType.ACK else FrameType.REJECT)
                }
                FrameType.REQUEST -> {
                    val (request, invite) = openRequest(frame.body, offer, channel.binding)
                    offer = null
                    // Answered at once, so that not even the time it takes tells them anything.
                    scope.launch { receiveRequest(request, invite) }
                    Frame(FrameType.ACK)
                }
                FrameType.CALL -> {
                    if (!authenticated) throw IOException("Not authenticated")
                    serveCall(channel, connection, frame.body, extend)
                    // The connection carried the call and is done.
                    break
                }
                FrameType.ECHO -> {
                    if (!debuggable || frame.body.size > LatencyProbe.PAYLOAD || ++echoes > LatencyProbe.MAX_ECHOES) {
                        throw IOException("Unexpected frame type ${frame.type}")
                    }
                    extend()
                    Frame(FrameType.ECHO, frame.body)
                }
                FrameType.FILE_REQUEST -> {
                    if (sendBlocks(BlockRequest.decode(frame.body), channel, extend)) continue
                    Frame(FrameType.REJECT)
                }
                else -> throw IOException("Unexpected frame type ${frame.type}")
            }
            channel.send(reply)
        }
    }

    /** Stores keys only for a contact whose fingerprint they match and whose keys are missing. */
    private suspend fun saveKeys(keys: PublicKeys) = store.update { data ->
        data.copy(
            contacts = data.contacts.map {
                if (it.keys == null && it.fingerprint == keys.fingerprint) it.copy(keys = keys) else it
            },
        )
    }

    /**
     * Whoever knows the id of a file got it from us. The blocks are sealed with a key that went the
     * same way, so there is nothing more to check.
     */
    private fun sendBlocks(request: BlockRequest, channel: FrameChannel, extend: () -> Unit): Boolean {
        val id = request.file.toString()
        val file = store.conversations.value.messages.find { it.isOutgoing && it.id == id }?.file ?: return false
        val total = FileStore.blocksFor(file.size)
        if (file.state == FileState.GONE || request.count !in 1..BlockRequest.MAX_COUNT) return false
        if (request.first !in 0..total - request.count || files.blocks(file.stored) < total) return false
        for (index in request.first until request.first + request.count) {
            channel.send(Frame(FrameType.FILE_BLOCK, files.sealedBlock(file.stored, index)))
            if (file.state != FileState.DONE) transferred.update { it + (file.stored to index + 1) }
            extend()
        }
        return true
    }

    /** @throws IOException unless it comes from the owner of the keys in it and was made for this connection. */
    private fun openRequest(body: ByteArray, offer: RatchetKeys?, binding: ByteArray): Pair<ContactRequest, String?> {
        if (offer == null || body.size <= KEYS_SIZE) throw IOException("Invalid request")
        val keys = parseKeys(body.copyOf(KEYS_SIZE))
        val envelope = Envelope.decode(body.copyOfRange(KEYS_SIZE, body.size))
        val payload = try {
            MessagePayload.decode(sessions.openOnce(keys, envelope, offer, binding))
        } catch (e: DecryptionException) {
            throw IOException("Invalid request", e)
        }
        if (payload.kind != MessagePayload.Kind.REQUEST) throw IOException("Not a request")
        val content = RequestBody.decode(payload.text)
        return ContactRequest.of(keys, content, now()) to content.invite
    }

    private suspend fun receiveRequest(request: ContactRequest, invite: String?) {
        if (request.id == profile.identity.fingerprint.hex) return
        if (store.conversations.value.contact(request.id) != null) {
            // We have added each other. Saying our name tells them so.
            updateContact(request.id) { it.copy(awaiting = false, requestSent = false, invite = null, sentName = null) }
            wake(request.id)
        } else {
            requests.update { it.receive(request, invite, openRequests(), now()) }
        }
    }

    private suspend fun accept(body: ByteArray, offer: RatchetKeys?, binding: ByteArray): Boolean {
        val contact: Contact
        val payload: MessagePayload
        val file: SharedFile?
        try {
            val envelope = Envelope.decode(body)
            contact = store.conversations.value.contact(envelope.sender.hex) ?: return false
            val keys = contact.keys ?: return false
            val heard = sessions.heard(contact.id)
            payload = MessagePayload.decode(
                sessions.decrypt(keys, envelope.session, envelope.message, envelope.opening, offer, binding),
            )
            // A new session, while one they surely had is still there: they lost theirs.
            if (envelope.opening != null && heard.isNotEmpty() && envelope.session !in heard) renewed(contact.id)
            file = if (payload.kind == MessagePayload.Kind.FILE) FileOffer.decode(payload.text).toSharedFile(contact) else null
        } catch (_: DecryptionException) {
            return false
        } catch (_: IOException) {
            return false
        }
        accepted(contact.id)
        when (payload.kind) {
            MessagePayload.Kind.REQUEST -> return false
            MessagePayload.Kind.ADDRESSES -> return acceptAddresses(contact, payload.text)
            MessagePayload.Kind.AVATAR -> return acceptAvatar(contact, payload.text)
            MessagePayload.Kind.NAME -> {
                if (!ContactCode.isValidName(payload.text)) return false
                updateContact(contact.id) { it.copy(name = payload.text) }
                return true
            }
            MessagePayload.Kind.FILE_RECEIVED -> {
                val message = store.conversations.value.messagesWith(contact.id).find { it.isOutgoing && it.id == payload.text }
                message?.file?.let { done ->
                    setFileState(message, FileState.DONE, onlyFrom = setOf(FileState.OFFERED))
                    transferred.update { it - done.stored }
                }
                return true
            }
            MessagePayload.Kind.TIMER -> {
                val seconds = if (payload.text.isEmpty()) null else payload.text.toLongOrNull() ?: return false
                if (seconds != null && seconds !in MIN_EXPIRY..MAX_EXPIRY) return false
                updateContact(contact.id) { it.copy(expiry = seconds, expirySent = true) }
                return true
            }
            MessagePayload.Kind.DELETE -> {
                removeTheirs(contact, payload.text)
                return true
            }
            MessagePayload.Kind.CALL -> {
                val id = uuidOrNull(payload.text) ?: return false
                // Only the connection the call comes on may use it, and only soon.
                announcedCalls[id] = Announced(contact.id, System.nanoTime(), payload.features)
                return true
            }
            // From a later version: nothing to do with it, but no reason to refuse it either.
            MessagePayload.Kind.UNKNOWN -> return true
            MessagePayload.Kind.TEXT, MessagePayload.Kind.FILE -> Unit
        }
        val message = Message(
            payload.id.toString(),
            contact.id,
            file?.name ?: payload.text,
            // The sender's clock may be wrong, but never show a message from the future.
            payload.sentAt.coerceIn(0, now()),
            MessageStatus.RECEIVED,
            file,
            expiresIn = contact.expiry,
            replyTo = payload.replyTo?.toString()?.takeIf { quoted ->
                store.conversations.value.messages.any { it.contactId == contact.id && it.id == quoted }
            },
        )
        store.update { data ->
            // A retry after a lost ACK, or a replay: confirm it again but keep a single copy.
            val duplicate = data.messages.any {
                it.id == message.id && it.contactId == contact.id && !it.isOutgoing
            }
            // The contact may have been removed a moment ago.
            if (duplicate || data.contact(contact.id) == null) data else data.copy(
                contacts = data.contacts.map { if (it.id == contact.id) it.copy(unread = it.unread + 1) else it },
                messages = data.messages + message,
            )
        }
        // They are clearly online, so anything waiting for them can go now.
        wake(contact.id)
        return true
    }

    /** Their message [id], which they took back. Only their own, and only in their chat. */
    private suspend fun removeTheirs(contact: Contact, id: String) {
        val message = store.conversations.value.messages.find { it.contactId == contact.id && !it.isOutgoing && it.id == id } ?: return
        store.update { data ->
            // Calls are never unread: they are left out of the count.
            val incoming = data.messagesWith(contact.id).filter { !it.isOutgoing && it.call == null }
            val unseen = incoming.indexOfFirst { it.isSame(message) } >= incoming.size - (data.contact(contact.id)?.unread ?: 0)
            data.copy(
                contacts = data.contacts.map {
                    if (it.id == contact.id && unseen && it.unread > 0) it.copy(unread = it.unread - 1) else it
                },
                messages = data.messages.filterNot { it.isSame(message) },
            )
        }
        message.file?.let { discard(it) }
    }

    private suspend fun renewed(contactId: String) = updateContact(contactId) { it.copy(renewed = now()) }

    private fun FileOffer.toSharedFile(sender: Contact) = SharedFile(
        name, size, Base64.getEncoder().encodeToString(key), files.newName(),
        if (sender.verified && size <= autoDownloadLimit()) FileState.WANTED else FileState.OFFERED,
    )

    private suspend fun acceptAddresses(contact: Contact, text: String): Boolean {
        val addresses = try {
            text.lines().filter { it.isNotEmpty() }.map(TransportAddress::parse)
        } catch (_: IllegalArgumentException) {
            return false
        }
        if (addresses.size > ContactCode.MAX_ADDRESSES) return false
        updateContact(contact.id) { it.copy(addresses = addresses) }
        return true
    }

    private suspend fun acceptAvatar(contact: Contact, text: String): Boolean {
        val avatar = try {
            if (text.isEmpty()) null else Avatar(Base64.getDecoder().decode(text))
        } catch (_: IllegalArgumentException) {
            return false
        }
        updateContact(contact.id) { it.copy(avatar = avatar) }
        return true
    }

    companion object {
        const val MAX_TEXT_BYTES = MessagePayload.MAX_TEXT_BYTES
        const val MAX_NOTE = RequestBody.MAX_NOTE

        private const val KEYS_SIZE = PublicKeys.X25519_SIZE + PublicKeys.ML_KEM_768_SIZE

        /** Without any progress. */
        private const val SESSION_TIMEOUT = 120_000L
        private const val RING_MILLIS = 45_000L
        private const val ENDED_SHOWN_MILLIS = 2_500L
        private const val CALL_ANNOUNCED_NANOS = 30_000_000_000L
        private const val SPARE_SPACE = 50L * 1024 * 1024
        const val MIN_EXPIRY = 60L
        const val MAX_EXPIRY = 365L * 24 * 60 * 60
        const val MIN_HIDE_CODE = 4
        private const val EXPIRY_CHECK = 30_000L
        private val HIDDEN_SALT = "OnionMessenger/hidden".toByteArray()
        private val DEFAULT_RETRY_DELAYS = listOf(5_000L, 15_000L, 30_000L, 60_000L, 120_000L, 300_000L, 600_000L)
    }
}

private fun uuidBytes(id: UUID): ByteArray =
    ByteBuffer.allocate(16).putLong(id.mostSignificantBits).putLong(id.leastSignificantBits).array()

private fun uuidFrom(bytes: ByteArray): UUID = ByteBuffer.wrap(bytes).let { UUID(it.long, it.long) }

private fun uuidOrNull(text: String): UUID? = try {
    UUID.fromString(text)
} catch (_: IllegalArgumentException) {
    null
}
