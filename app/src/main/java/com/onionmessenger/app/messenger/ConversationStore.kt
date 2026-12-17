package com.onionmessenger.app.messenger

import com.onionmessenger.app.contacts.Avatar
import com.onionmessenger.app.contacts.Contact
import com.onionmessenger.app.crypto.Fingerprint
import com.onionmessenger.app.crypto.PublicKeys
import com.onionmessenger.app.storage.Vault
import com.onionmessenger.app.transport.TransportAddress
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.util.Base64

enum class MessageStatus {
    /** Outgoing, waiting for the recipient to be reachable. */
    QUEUED,

    /** Outgoing, stored by the recipient's device. */
    DELIVERED,

    RECEIVED,
}

enum class FileState {
    /** The recipient does not have it yet. */
    OFFERED,

    /** Incoming: to be downloaded as soon as the sender can be reached. */
    WANTED,

    /** Incoming: complete, but the sender has not been told. */
    RECEIVED,

    /** The recipient has it, and the sender knows. */
    DONE,

    /** Not on this device, and not to be had any more. */
    GONE,
}

/**
 * @property name as shown, already made safe.
 * @property key opens the file. Base64.
 * @property stored what [com.onionmessenger.app.files.FileStore] calls it on this device.
 */
@Serializable
data class SharedFile(
    val name: String,
    val size: Long,
    val key: String,
    val stored: String,
    val state: FileState = FileState.OFFERED,
) {
    val keyBytes: ByteArray get() = Base64.getDecoder().decode(key)
}

/**
 * @property text for a [file], its name.
 * @property expiresIn for a message that is to disappear, the seconds it is kept once seen.
 * @property expiresAt when the message disappears, once that is known.
 * @property replyTo the id of the message in the same chat that this one answers.
 */
@Serializable
data class Message(
    val id: String,
    val contactId: String,
    val text: String,
    val sentAt: Long,
    val status: MessageStatus,
    val file: SharedFile? = null,
    val expiresIn: Long? = null,
    val expiresAt: Long? = null,
    val replyTo: String? = null,
    val call: CallLog? = null,
) {
    val isOutgoing: Boolean get() = status != MessageStatus.RECEIVED

    /** For places with room for one line. */
    val preview: String get() = when {
        call != null -> "📞 $text"
        file == null -> text
        else -> "📎 $text"
    }
}

/**
 * A call, as a line in the chat. Kept on this phone only: neither side sends it. The message is
 * outgoing for a call made here, and its text is empty until the chat screen words it.
 */
@Serializable
data class CallLog(
    /** How long the two talked; 0 if they never did. */
    val seconds: Long,
    /** A [com.onionmessenger.app.messenger.EndReason], by name. */
    val reason: String,
)

data class Conversations(
    val contacts: List<Contact> = emptyList(),
    val messages: List<Message> = emptyList(),
) {
    fun contact(id: String) = contacts.find { it.id == id }
    fun messagesWith(contactId: String) = messages.filter { it.contactId == contactId }
    fun queuedFor(contactId: String) =
        messages.filter { it.contactId == contactId && it.status == MessageStatus.QUEUED }

    /** Files from a contact that are in [state]. */
    fun incomingFiles(contactId: String, state: FileState) =
        messages.filter { it.contactId == contactId && !it.isOutgoing && it.file?.state == state }
}

/**
 * Contacts and messages, kept in memory and written to the [Vault] as one encrypted entry on every
 * change. Simple and atomic; a real database is needed before histories get long.
 */
class ConversationStore private constructor(
    private val vault: Vault,
    initial: Conversations,
    private val dispatcher: CoroutineDispatcher,
) {
    private val mutex = Mutex()
    private val state = MutableStateFlow(initial)
    val conversations: StateFlow<Conversations> = state.asStateFlow()

    /** Changes become visible only after they are safely on disk. */
    suspend fun update(transform: (Conversations) -> Conversations) = mutex.withLock {
        val current = state.value
        val updated = transform(current)
        if (updated != current) {
            // Leaving the screen must not drop a message or leave disk and memory out of step.
            withContext(NonCancellable) {
                withContext(dispatcher) { vault.write(ENTRY, encode(updated)) }
                state.value = updated
            }
        }
    }

    /**
     * The content for a backup. By the time it is restored, contacts may have learnt other addresses
     * or another name or picture from us, so what they know is left open and they are told again.
     *
     * Files are not included. Received ones can be downloaded again if the sender still has them.
     */
    internal fun export(includeMessages: Boolean): ByteArray = state.value.let { data ->
        encode(
            Conversations(
                data.contacts.map {
                    it.copy(announced = emptyList(), sentAvatar = null, sentName = null, unread = if (includeMessages) it.unread else 0)
                },
                if (includeMessages) data.messages.mapNotNull(::withoutFile) else emptyList(),
            ),
        )
    }

    private fun withoutFile(message: Message): Message? {
        // Meant not to last, so not to be kept in a backup either.
        if (message.expiresIn != null) return null
        val file = message.file ?: return message
        return when {
            !message.isOutgoing -> message.copy(
                file = if (file.state == FileState.GONE) file else file.copy(state = FileState.OFFERED),
            )
            // Never announced, and now there is nothing to announce.
            message.status == MessageStatus.QUEUED -> null
            else -> message.copy(file = file.copy(state = FileState.GONE))
        }
    }

    @Serializable
    private class StoredContact(
        val name: String,
        val addresses: List<String>,
        val fingerprint: String,
        val x25519: String? = null,
        val mlKem: String? = null,
        val allowDirect: Boolean = false,
        val announced: List<String> = emptyList(),
        val avatar: String? = null,
        val sentAvatar: String? = "",
        val unread: Int = 0,
        val alias: String? = null,
        val sentName: String? = null,
        val verified: Boolean = false,
        val keyAlert: Boolean = false,
        val awaiting: Boolean = false,
        val requestSent: Boolean = false,
        val invite: String? = null,
        val expiry: Long? = null,
        val expirySent: Boolean = true,
        val renewed: Long? = null,
        val hidden: String? = null,
        val deletions: List<String> = emptyList(),
    )

    @Serializable
    private class Stored(val version: Int, val contacts: List<StoredContact>, val messages: List<Message>)

    companion object {
        internal const val ENTRY = "conversations"
        private const val VERSION = 1
        private val json = Json { encodeDefaults = true; ignoreUnknownKeys = true }

        fun open(vault: Vault, dispatcher: CoroutineDispatcher = Dispatchers.IO): ConversationStore =
            ConversationStore(vault, vault.read(ENTRY)?.let(::decode) ?: Conversations(), dispatcher)

        private fun encode(data: Conversations): ByteArray {
            val base64 = Base64.getEncoder()
            val contacts = data.contacts.map { contact ->
                StoredContact(
                    contact.name,
                    contact.addresses.map { it.toString() },
                    contact.fingerprint.hex,
                    contact.keys?.let { base64.encodeToString(it.x25519) },
                    contact.keys?.let { base64.encodeToString(it.mlKem) },
                    contact.allowDirect,
                    contact.announced.map { it.toString() },
                    contact.avatar?.let { base64.encodeToString(it.bytes) },
                    contact.sentAvatar,
                    contact.unread,
                    contact.alias,
                    contact.sentName,
                    contact.verified,
                    contact.keyAlert,
                    contact.awaiting,
                    contact.requestSent,
                    contact.invite,
                    contact.expiry,
                    contact.expirySent,
                    contact.renewed,
                    contact.hidden,
                    contact.deletions,
                )
            }
            return json.encodeToString(Stored(VERSION, contacts, data.messages)).toByteArray()
        }

        private fun decode(bytes: ByteArray): Conversations {
            val stored = json.decodeFromString<Stored>(bytes.decodeToString())
            check(stored.version == VERSION) { "Unsupported storage version" }
            val base64 = Base64.getDecoder()
            return Conversations(
                stored.contacts.map { contact ->
                    Contact(
                        contact.name,
                        contact.addresses.map(TransportAddress::parse),
                        Fingerprint.fromHex(contact.fingerprint),
                        if (contact.x25519 != null && contact.mlKem != null) {
                            PublicKeys(base64.decode(contact.x25519), base64.decode(contact.mlKem))
                        } else {
                            null
                        },
                        contact.allowDirect,
                        contact.announced.map(TransportAddress::parse),
                        contact.avatar?.let { Avatar(base64.decode(it)) },
                        contact.sentAvatar,
                        contact.unread,
                        contact.alias,
                        contact.sentName,
                        contact.verified,
                        contact.keyAlert,
                        contact.awaiting,
                        contact.requestSent,
                        contact.invite,
                        contact.expiry,
                        contact.expirySent,
                        contact.renewed,
                        contact.hidden,
                        contact.deletions,
                    )
                },
                stored.messages,
            )
        }
    }
}
