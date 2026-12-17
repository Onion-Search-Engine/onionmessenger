package com.onionmessenger.app.messenger

import com.onionmessenger.app.crypto.DecryptionException
import com.onionmessenger.app.crypto.Identity
import com.onionmessenger.app.crypto.PublicKeys
import com.onionmessenger.app.crypto.Ratchet
import com.onionmessenger.app.crypto.RatchetKeys
import com.onionmessenger.app.storage.Vault
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.security.MessageDigest

/** Names a session. Derived from its opening, so both sides get the same one. */
internal class SessionId(val bytes: ByteArray) {
    init {
        require(bytes.size == SIZE) { "Invalid session id" }
    }

    override fun equals(other: Any?) = other is SessionId && bytes.contentEquals(other.bytes)
    override fun hashCode() = bytes.contentHashCode()

    companion object {
        const val SIZE = 16
        fun of(opening: ByteArray) = SessionId(MessageDigest.getInstance("SHA-256").digest(opening).copyOf(SIZE))
    }
}

/**
 * The [Ratchet] sessions with all contacts, in one encrypted entry. Each change is on disk before
 * its result is used, so that no key is ever used twice.
 *
 * There can be more than one session with a contact for a while: when both start one at the same
 * time, or when one of them has lost theirs. The one last heard on is used for sending.
 *
 * Never part of a backup. After a restore both sides simply start a new session.
 */
internal class SessionStore(
    private val vault: Vault,
    private val identity: Identity,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    private class Session(val id: SessionId, val ratchet: Ratchet)

    class Opened(val id: SessionId, val opening: ByteArray)

    private val mutex = Mutex()
    private var sessions: Map<String, List<Session>> = vault.read(ENTRY)?.let(::decode) ?: emptyMap()

    suspend fun current(contactId: String): SessionId? = mutex.withLock { sessions[contactId]?.firstOrNull()?.id }

    /** The sessions in which [contactId] has written to us, so that they surely had them. */
    suspend fun heard(contactId: String): Set<SessionId> = mutex.withLock {
        sessions[contactId].orEmpty().filter { it.ratchet.hasReceived }.map { it.id }.toSet()
    }

    suspend fun start(peer: PublicKeys, offer: ByteArray, binding: ByteArray): Opened = mutex.withLock {
        val started = Ratchet.start(identity, peer, offer, binding)
        val id = SessionId.of(started.opening)
        save(peer.fingerprint.hex, Session(id, started.ratchet))
        Opened(id, started.opening)
    }

    suspend fun encrypt(peer: PublicKeys, id: SessionId, plaintext: ByteArray): ByteArray = mutex.withLock {
        val session = checkNotNull(find(peer, id)) { "No such session" }
        val encrypted = session.ratchet.encrypt(plaintext, context(identity.publicKeys, peer, id))
        save(peer.fingerprint.hex, Session(id, encrypted.next))
        encrypted.message
    }

    /** @param offer the keys we offered on this connection, if [opening] answers them. */
    suspend fun decrypt(
        peer: PublicKeys, id: SessionId, message: ByteArray, opening: ByteArray?, offer: RatchetKeys?, binding: ByteArray,
    ): ByteArray = mutex.withLock {
        val ratchet = find(peer, id)?.ratchet ?: run {
            if (opening == null || offer == null || SessionId.of(opening) != id) throw DecryptionException("No such session")
            Ratchet.accept(identity, peer, offer, opening, binding)
        }
        val decrypted = ratchet.decrypt(message, context(peer, identity.publicKeys, id))
        save(peer.fingerprint.hex, Session(id, decrypted.next))
        decrypted.plaintext
    }

    /**
     * Encrypts a single message to someone who does not know us yet, in a session that neither side
     * keeps. The recipient learns for certain who it is from, as in any other session.
     */
    fun sealOnce(peer: PublicKeys, offer: ByteArray, binding: ByteArray, plaintext: ByteArray): Envelope {
        val started = Ratchet.start(identity, peer, offer, binding)
        val id = SessionId.of(started.opening)
        val message = started.ratchet.encrypt(plaintext, ONCE + context(identity.publicKeys, peer, id)).message
        return Envelope(identity.fingerprint, id, started.opening, message)
    }

    /** Counterpart of [sealOnce]. Stores nothing, so strangers cannot fill the device with sessions. */
    fun openOnce(peer: PublicKeys, envelope: Envelope, offer: RatchetKeys, binding: ByteArray): ByteArray {
        val opening = envelope.opening
        if (opening == null || SessionId.of(opening) != envelope.session || peer.fingerprint != envelope.sender) {
            throw DecryptionException("Not a single message")
        }
        return Ratchet.accept(identity, peer, offer, opening, binding)
            .decrypt(envelope.message, ONCE + context(peer, identity.publicKeys, envelope.session)).plaintext
    }

    suspend fun drop(contactId: String, id: SessionId) = mutex.withLock {
        write(sessions + (contactId to sessions[contactId].orEmpty().filter { it.id != id }))
    }

    suspend fun keepOnly(contactIds: () -> Set<String>) = mutex.withLock {
        val wanted = contactIds()
        if (!wanted.containsAll(sessions.keys)) write(sessions.filterKeys { it in wanted })
    }

    private fun find(peer: PublicKeys, id: SessionId) = sessions[peer.fingerprint.hex]?.find { it.id == id }

    private fun context(sender: PublicKeys, recipient: PublicKeys, id: SessionId) =
        sender.fingerprint.bytes + recipient.fingerprint.bytes + id.bytes

    /** Puts [session] first, in place of its earlier state. */
    private suspend fun save(contactId: String, session: Session) {
        val others = sessions[contactId].orEmpty().filter { it.id != session.id }
        write(sessions + (contactId to (listOf(session) + others).take(MAX_SESSIONS)))
    }

    private suspend fun write(updated: Map<String, List<Session>>) = withContext(NonCancellable) {
        withContext(dispatcher) { vault.write(ENTRY, encode(updated)) }
        sessions = updated
    }

    private fun encode(sessions: Map<String, List<Session>>): ByteArray = ByteArrayOutputStream().also { bytes ->
        DataOutputStream(bytes).run {
            writeByte(FORMAT)
            writeInt(sessions.size)
            for ((contactId, list) in sessions) {
                writeUTF(contactId)
                writeInt(list.size)
                for (session in list) {
                    val state = session.ratchet.encode()
                    write(session.id.bytes)
                    writeInt(state.size)
                    write(state)
                }
            }
        }
    }.toByteArray()

    private fun decode(encoded: ByteArray) = DataInputStream(ByteArrayInputStream(encoded)).run {
        check(readUnsignedByte() == FORMAT) { "Unsupported session format" }
        List(readInt()) {
            readUTF() to List(readInt()) {
                Session(SessionId(ByteArray(SessionId.SIZE).also(::readFully)), Ratchet.decode(ByteArray(readInt()).also(::readFully)))
            }
        }.toMap()
    }

    companion object {
        const val ENTRY = "sessions"
        private val ONCE = "OnionMessenger/v3/once".toByteArray()
        private const val FORMAT = 1
        private const val MAX_SESSIONS = 3
    }
}
