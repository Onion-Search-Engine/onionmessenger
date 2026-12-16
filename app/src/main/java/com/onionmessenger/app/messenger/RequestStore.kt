package com.onionmessenger.app.messenger

import com.onionmessenger.app.contacts.Contact
import com.onionmessenger.app.contacts.ContactCode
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
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

/**
 * Someone who has our code and asks to be added. They have proved that the keys are theirs. The name
 * and the addresses are only what they say.
 *
 * @property id the fingerprint of their keys.
 * @property invited whether they used one of our invitations.
 */
@Serializable
data class ContactRequest(
    val id: String,
    val name: String,
    val addresses: List<String>,
    val x25519: String,
    val mlKem: String,
    val note: String,
    val receivedAt: Long,
    val invited: Boolean = false,
) {
    /** Unverified, because a request cannot show who is behind the keys. */
    internal fun toContact(): Contact {
        val keys = PublicKeys(Base64.getDecoder().decode(x25519), Base64.getDecoder().decode(mlKem))
        return Contact(name, addresses.map(TransportAddress::parse), keys.fingerprint, keys)
    }

    internal companion object {
        fun of(keys: PublicKeys, body: RequestBody, now: Long) = ContactRequest(
            keys.fingerprint.hex, body.name, body.addresses.map { it.toString() },
            Base64.getEncoder().encodeToString(keys.x25519), Base64.getEncoder().encodeToString(keys.mlKem),
            body.note, now,
        )
    }
}

@Serializable
data class BlockedSender(val id: String, val name: String)

/** Good for one request, within [VALID_MILLIS]. */
@Serializable
data class Invite(val token: String, val createdAt: Long) {
    val expiresAt: Long get() = createdAt + VALID_MILLIS
    fun isValid(now: Long) = now in createdAt until expiresAt

    companion object {
        const val VALID_MILLIS = 24 * 60 * 60 * 1000L

        fun create(now: Long): Invite {
            val token = ByteArray(ContactCode.INVITE_SIZE).also(SecureRandom()::nextBytes)
            return Invite(Base64.getUrlEncoder().withoutPadding().encodeToString(token), now)
        }
    }
}

/** When a sender last got a request without an invitation into the folder. */
@Serializable
data class Arrival(val id: String, val at: Long)

/**
 * Requests to be added, and what keeps them in bounds. Keys cost nothing to make, so the limit per
 * sender only stops the clumsy; the limits for all senders together protect the device. Whoever has
 * an invitation passes them all, except a block.
 */
@Serializable
data class Requests(
    val pending: List<ContactRequest> = emptyList(),
    val blocked: List<BlockedSender> = emptyList(),
    val invites: List<Invite> = emptyList(),
    val arrivals: List<Arrival> = emptyList(),
) {
    /** The state after [request] has arrived, unchanged if it is to be ignored. The sender never learns which. */
    internal fun receive(request: ContactRequest, token: String?, open: Boolean, now: Long): Requests {
        if (blocked.any { it.id == request.id }) return this
        val earlier = pending.find { it.id == request.id }
        val others = pending.filter { it.id != request.id }
        val invite = token?.let { given ->
            invites.find { it.isValid(now) && MessageDigest.isEqual(it.token.toByteArray(), given.toByteArray()) }
        }
        if (invite != null) return copy(pending = others + request.copy(invited = true), invites = invites - invite)
        // Sent again because our confirmation got lost. The invitation is used up, but has done its work.
        if (earlier?.invited == true || !open) return this

        val recent = arrivals.filter { now - it.at in 0 until DAY }
        val tooMany = recent.count { it.id == request.id } >= MAX_PER_SENDER_AND_DAY ||
            recent.count { now - it.at < HOUR } >= MAX_PER_HOUR ||
            others.count { !it.invited } >= MAX_PENDING
        if (tooMany) return this
        return copy(pending = others + request, arrivals = recent + Arrival(request.id, now))
    }

    internal fun without(id: String) = copy(pending = pending.filter { it.id != id })

    internal fun block(id: String): Requests {
        val sender = pending.find { it.id == id } ?: return this
        return without(id).copy(blocked = blocked.filter { it.id != id } + BlockedSender(id, sender.name))
    }

    internal fun unblock(id: String) = copy(blocked = blocked.filter { it.id != id })

    companion object {
        private const val HOUR = 60 * 60 * 1000L
        private const val DAY = 24 * HOUR
        const val MAX_PER_SENDER_AND_DAY = 3
        const val MAX_PER_HOUR = 10
        const val MAX_PENDING = 30
        const val MAX_INVITES = 20
    }
}

/** [Requests] in memory and, as one encrypted entry, on disk. */
class RequestStore private constructor(
    private val vault: Vault, initial: Requests, private val dispatcher: CoroutineDispatcher,
) {
    private val mutex = Mutex()
    private val state = MutableStateFlow(initial)
    val requests: StateFlow<Requests> = state.asStateFlow()

    /** Changes become visible only after they are safely on disk. One at a time, so an invitation is used once. */
    internal suspend fun update(transform: (Requests) -> Requests) = mutex.withLock {
        val updated = transform(state.value)
        if (updated != state.value) {
            withContext(NonCancellable) {
                withContext(dispatcher) { vault.write(ENTRY, encode(updated)) }
                state.value = updated
            }
        }
    }

    /** Without the invitations: restoring an old backup must not bring back one that was used or revoked. */
    internal fun export(includeMessages: Boolean): ByteArray = state.value.let { data ->
        encode(
            data.copy(
                pending = if (includeMessages) data.pending else data.pending.map { it.copy(note = "") },
                invites = emptyList(),
            ),
        )
    }

    companion object {
        internal const val ENTRY = "requests"
        private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

        fun open(vault: Vault, dispatcher: CoroutineDispatcher = Dispatchers.IO): RequestStore {
            val stored = vault.read(ENTRY)?.let { json.decodeFromString<Requests>(it.decodeToString()) } ?: Requests()
            // Fails now rather than later if one of them is unusable.
            stored.pending.forEach { it.toContact() }
            return RequestStore(vault, stored, dispatcher)
        }

        private fun encode(requests: Requests) = json.encodeToString(requests).toByteArray()
    }
}
