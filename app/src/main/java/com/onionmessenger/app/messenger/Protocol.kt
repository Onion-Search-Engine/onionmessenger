package com.onionmessenger.app.messenger

import com.onionmessenger.app.contacts.ContactCode
import com.onionmessenger.app.crypto.Fingerprint
import com.onionmessenger.app.crypto.Identity
import com.onionmessenger.app.crypto.PublicKeys
import com.onionmessenger.app.crypto.Ratchet
import com.onionmessenger.app.crypto.RatchetKeys
import com.onionmessenger.app.crypto.SecureChannel
import com.onionmessenger.app.files.FileStore
import com.onionmessenger.app.transport.Connection
import com.onionmessenger.app.transport.TransportAddress
import java.io.EOFException
import java.io.IOException
import java.nio.ByteBuffer
import java.util.Base64
import java.util.UUID

/**
 * The peer protocol, the same over every transport. Frames are `type (1) | body`, each inside one
 * [SecureChannel] record. Each request gets exactly one reply, except that asking for several
 * blocks of a file brings each in a frame of its own:
 *
 * | Request       | Reply                 |                                                          |
 * |---------------|-----------------------|----------------------------------------------------------|
 * | KEYS_REQUEST  | KEYS                  | Only on first contact                                    |
 * | AUTHENTICATE  | ACK                   | Required before the requests below                       |
 * | KEYS          | ACK                   | The dialler introduces itself                            |
 * | OFFER_REQUEST | OFFER                 | One-time keys, to start a [Ratchet] session              |
 * | MESSAGE       | ACK or REJECT         | An [Envelope] holding a [MessagePayload]                 |
 * | FILE_REQUEST  | FILE_BLOCKs or REJECT | A [BlockRequest]. Only the recipient knows the file's id |
 * | REQUEST       | ACK                   | `keys (1216)`, [Envelope] holding a [RequestBody]        |
 *
 * A REJECTed message makes the sender start a new session once, which is also how two people
 * recover when one of them has lost theirs.
 */
internal object FrameType {
    const val KEYS_REQUEST = 1
    const val KEYS = 2
    const val MESSAGE = 3
    const val ACK = 4

    /**
     * Deliberately carries no reason. Explaining it would tell strangers whether a given
     * fingerprint is among our contacts.
     */
    const val REJECT = 5
    const val AUTHENTICATE = 6
    const val OFFER_REQUEST = 7
    const val OFFER = 8
    const val FILE_REQUEST = 9
    const val FILE_BLOCK = 10

    /** Always confirmed if well-formed: whether it was kept, ignored or blocked is not the sender's business. */
    const val REQUEST = 11

    /** Sent straight back, for [LatencyProbe]. Answered by debug builds only, and only once authenticated. */
    const val ECHO = 12

    /**
     * Since 0.19, after a MESSAGE of kind [MessagePayload.Kind.CALL] on the same connection: `call id (16)`.
     * From then on the connection carries the call: CALL_STATE frames (`signal (1)`, see [CallSignal])
     * and AUDIO frames (one encoded packet each), in both directions, until one side hangs up.
     */
    const val CALL = 13
    const val CALL_STATE = 14
    const val AUDIO = 15

    /**
     * Since 0.20, during a call, and only once both phones said they have video (see [CallSignal.VIDEO]):
     * `flags (1) | sequence (2) | [width (2) | height (2), with CONFIG] | encoded picture`, see [VideoPacket].
     */
    const val VIDEO = 16

    /** Since 0.20: `sequence (2) | wants a full picture (1)`, the last VIDEO received, so that the sender can pace itself. */
    const val VIDEO_ACK = 17
}

internal class Frame(val type: Int, val body: ByteArray = ByteArray(0))

internal class FrameChannel private constructor(private val channel: SecureChannel) {

    fun send(frame: Frame) = channel.send(byteArrayOf(frame.type.toByte()) + frame.body)

    /** Returns null if the peer closed the connection between frames. */
    fun receive(): Frame? {
        val record = channel.receive() ?: return null
        if (record.isEmpty()) throw IOException("Empty frame")
        return Frame(record[0].toInt(), record.copyOfRange(1, record.size))
    }

    fun request(frame: Frame): Frame {
        send(frame)
        return reply()
    }

    /** Dialler: proves to itself that the peer holds the private half of [keys]. */
    fun authenticate(keys: PublicKeys) {
        val reply = channel.authenticate(keys, { send(Frame(FrameType.AUTHENTICATE, it)) }, ::reply)
        if (reply.type != FrameType.ACK) throw IOException("Expected confirmation")
    }

    fun acceptProof(identity: Identity, proof: ByteArray) =
        channel.acceptProof(identity, proof)

    val binding: ByteArray get() = channel.binding

    fun reply() = receive() ?: throw EOFException("Peer closed the connection")

    companion object {
        private const val MAX_FRAME = 1 + FileStore.SEALED_BLOCK_SIZE

        init {
            check(MAX_FRAME > Envelope.OVERHEAD + MessagePayload.MAX_SIZE)
        }

        fun dial(connection: Connection, responder: Fingerprint) =
            FrameChannel(SecureChannel.dial(connection.input, connection.output, responder, MAX_FRAME))

        fun accept(connection: Connection, self: Fingerprint) =
            FrameChannel(SecureChannel.accept(connection.input, connection.output, self, MAX_FRAME))
    }
}

internal fun PublicKeys.toBody(): ByteArray = x25519 + mlKem

internal fun parseKeys(body: ByteArray): PublicKeys {
    if (body.size != PublicKeys.X25519_SIZE + PublicKeys.ML_KEM_768_SIZE) throw IOException("Invalid keys")
    return PublicKeys(
        body.copyOfRange(0, PublicKeys.X25519_SIZE),
        body.copyOfRange(PublicKeys.X25519_SIZE, body.size),
    )
}

/**
 * An encrypted message: `sender fingerprint (32) | session (16) | opens (1) | [opening (1120)] | Ratchet message`.
 * The opening comes with the first message of a session. The sender is only CLAIMED until the
 * message has been decrypted.
 */
internal class Envelope(val sender: Fingerprint, val session: SessionId, val opening: ByteArray?, val message: ByteArray) {
    fun encode(): ByteArray =
        sender.bytes + session.bytes + (if (opening == null) byteArrayOf(0) else byteArrayOf(1) + opening) + message

    companion object {
        private const val SESSION = Fingerprint.SIZE
        private const val FLAG = SESSION + SessionId.SIZE
        const val OVERHEAD = FLAG + 1 + Ratchet.OPENING_SIZE + Ratchet.OVERHEAD

        fun decode(bytes: ByteArray): Envelope {
            val opens = bytes.getOrNull(FLAG) == 1.toByte()
            val start = FLAG + 1 + if (opens) Ratchet.OPENING_SIZE else 0
            if (bytes.size < start + Ratchet.OVERHEAD) throw IOException("Envelope too short")
            return Envelope(
                Fingerprint(bytes.copyOf(SESSION)),
                SessionId(bytes.copyOfRange(SESSION, FLAG)),
                if (opens) bytes.copyOfRange(FLAG + 1, start) else null,
                bytes.copyOfRange(start, bytes.size),
            )
        }
    }
}

internal fun parseOffer(frame: Frame): ByteArray {
    if (frame.type != FrameType.OFFER || frame.body.size != RatchetKeys.PUBLIC_SIZE) throw IOException("Expected an offer")
    return frame.body
}

/** Asks for [count] blocks of a file, beginning with number [first]. */
internal data class BlockRequest(val file: UUID, val first: Int, val count: Int) {
    fun encode(): ByteArray = ByteBuffer.allocate(SIZE)
        .putLong(file.mostSignificantBits).putLong(file.leastSignificantBits).putInt(first).putInt(count).array()

    companion object {
        private const val SIZE = 16 + 4 + 4
        const val MAX_COUNT = 32

        fun decode(bytes: ByteArray): BlockRequest {
            if (bytes.size != SIZE) throw IOException("Invalid file request")
            return ByteBuffer.wrap(bytes).run { BlockRequest(UUID(getLong(), getLong()), getInt(), getInt()) }
        }
    }
}

/**
 * The plaintext inside an envelope:
 * `version (1) | kind (1) | message id (16) | sent at, ms (i64) | length (u32) | UTF-8 text | [extra] | zeros`.
 *
 * Zeros pad it to a power of two, so its size says little about the length of the text.
 *
 * `extra`, since 0.17, is `1 | real kind (1) | quotes (1) | [quoted message id (16)]`. Earlier versions
 * stop reading after the text and so never see it. Kinds they do not know would make them refuse the
 * whole message, and with it everything queued behind it, so new kinds travel as [Kind.FILE_RECEIVED],
 * which they ignore when it names no file of theirs, with the real kind in `extra`. A kind that is not
 * known at all is accepted and ignored, so that later versions can add more.
 */
internal data class MessagePayload(
    val id: UUID,
    val sentAt: Long,
    val text: String,
    val kind: Kind = Kind.TEXT,
    /** The message this one answers, in the same chat. */
    val replyTo: UUID? = null,
    /** Since 0.20, for [Kind.CALL]: what the caller's app can do, see [CallFeatures]. Older versions ignore it. */
    val features: Int = 0,
) {
    enum class Kind {
        TEXT,

        /** The sender's current addresses, one `scheme:value` per line, replacing earlier ones. */
        ADDRESSES,

        /** The sender's picture as a JPEG in Base64, or nothing if they removed it. */
        AVATAR,

        /** A file the recipient can ask for under this message's id, see [FileOffer]. */
        FILE,

        /** The recipient has all of the file offered in the message with this id. */
        FILE_RECEIVED,

        /** What the sender calls themselves from now on. */
        NAME,

        /** Asks to be added, see [RequestBody]. Valid only in a REQUEST. */
        REQUEST,

        /** Seconds after which messages in this chat disappear from now on, or nothing to keep them. */
        TIMER,

        // --- Since 0.17: sent as FILE_RECEIVED, see above. --------------------------------------

        /** The sender took back their message with this id: it is to be removed, with its file. */
        DELETE,

        /** Since 0.19: the sender is about to call; the text is the call's id, which the CALL frame repeats. */
        CALL,

        /** A kind added by a later version. Never sent. */
        UNKNOWN,
        ;

        internal val isNew get() = ordinal > TIMER.ordinal
    }

    fun encode(): ByteArray {
        require(kind != Kind.UNKNOWN)
        val bytes = text.toByteArray()
        require(bytes.size <= MAX_TEXT_BYTES) { "Message too long" }
        require(features in 0..255)
        val extra = if (kind.isNew || replyTo != null || features != 0) {
            ByteBuffer.allocate(3 + (if (replyTo != null) 16 else 0) + (if (features != 0) 1 else 0)).apply {
                put(EXTRA)
                put(if (kind.isNew) kind.ordinal.toByte() else 0)
                put(if (replyTo != null) 1 else 0)
                if (replyTo != null) putLong(replyTo.mostSignificantBits).putLong(replyTo.leastSignificantBits)
                // Padding is zeros, which older senders leave there: no features.
                if (features != 0) put(features.toByte())
            }.array()
        } else {
            ByteArray(0)
        }
        var size = MIN_SIZE
        while (size < HEADER_SIZE + bytes.size + extra.size) size *= 2
        return ByteBuffer.allocate(size)
            .put(VERSION)
            .put((if (kind.isNew) Kind.FILE_RECEIVED else kind).ordinal.toByte())
            .putLong(id.mostSignificantBits)
            .putLong(id.leastSignificantBits)
            .putLong(sentAt)
            .putInt(bytes.size)
            .put(bytes)
            .put(extra)
            .array()
    }

    companion object {
        private const val VERSION: Byte = 3
        private const val EXTRA: Byte = 1
        private const val HEADER_SIZE = 2 + 16 + 8 + 4
        private const val MIN_SIZE = 256
        const val MAX_TEXT_BYTES = 16 * 1024
        const val MAX_SIZE = 2 * MAX_TEXT_BYTES

        fun decode(bytes: ByteArray): MessagePayload {
            if (bytes.size !in HEADER_SIZE..MAX_SIZE || bytes[0] != VERSION) {
                throw IOException("Unsupported message payload")
            }
            var kind = Kind.entries.getOrNull(bytes[1].toInt())?.takeIf { !it.isNew } ?: Kind.UNKNOWN
            val buffer = ByteBuffer.wrap(bytes, 2, bytes.size - 2)
            val id = UUID(buffer.getLong(), buffer.getLong())
            val sentAt = buffer.getLong()
            val length = buffer.getInt()
            if (length !in 0..minOf(buffer.remaining(), MAX_TEXT_BYTES)) throw IOException("Invalid text length")
            val text = bytes.decodeToString(HEADER_SIZE, HEADER_SIZE + length)
            buffer.position(HEADER_SIZE + length)
            var replyTo: UUID? = null
            var features = 0
            if (buffer.remaining() >= 3 && buffer.get() == EXTRA) {
                val real = buffer.get().toInt()
                if (real != 0) kind = Kind.entries.getOrNull(real)?.takeIf { it.isNew } ?: Kind.UNKNOWN
                if (buffer.get().toInt() == 1) {
                    if (buffer.remaining() < 16) throw IOException("Invalid quote")
                    replyTo = UUID(buffer.getLong(), buffer.getLong())
                }
                if (buffer.hasRemaining()) features = buffer.get().toInt() and 0xFF
            }
            return MessagePayload(id, sentAt, text, kind, replyTo, features)
        }
    }
}

/**
 * Who asks to be added: `invitation or nothing | name | number of addresses | addresses`, one per
 * line, and then a few words of their own.
 */
internal class RequestBody(val invite: String?, val name: String, val addresses: List<TransportAddress>, val note: String) {
    fun encode() = (listOf(invite.orEmpty(), name, "${addresses.size}") + addresses + note).joinToString("\n")

    companion object {
        const val MAX_NOTE = 200

        fun decode(text: String): RequestBody = try {
            val lines = text.split('\n')
            val count = lines[2].toInt()
            require(count in 0..ContactCode.MAX_ADDRESSES && ContactCode.isValidName(lines[1]))
            val note = lines.drop(3 + count).joinToString("\n")
            require(note.length <= MAX_NOTE)
            RequestBody(
                lines[0].ifEmpty { null }, lines[1], lines.subList(3, 3 + count).map(TransportAddress::parse),
                note.filter { it == '\n' || !it.isISOControl() },
            )
        } catch (e: RuntimeException) {
            throw IOException("Invalid request", e)
        }
    }
}

/** What a message says about a file: `key, Base64 | size in bytes | name`, one per line. */
internal class FileOffer(val key: ByteArray, val size: Long, val name: String) {
    fun encode() = listOf(Base64.getEncoder().encodeToString(key), "$size", name).joinToString("\n")

    companion object {
        fun decode(text: String): FileOffer = try {
            val (key, size, name) = text.split('\n', limit = 3)
            val offer = FileOffer(Base64.getDecoder().decode(key), size.toLong(), FileStore.safeName(name))
            require(offer.key.size == FileStore.KEY_SIZE && offer.size in 0..FileStore.MAX_SIZE)
            offer
        } catch (e: RuntimeException) {
            throw IOException("Invalid file offer", e)
        }
    }
}
