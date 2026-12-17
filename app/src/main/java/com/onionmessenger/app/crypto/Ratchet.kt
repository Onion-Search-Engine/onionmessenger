package com.onionmessenger.app.crypto

import org.bouncycastle.crypto.digests.SHA256Digest
import org.bouncycastle.crypto.generators.HKDFBytesGenerator
import org.bouncycastle.crypto.generators.MLKEMKeyPairGenerator
import org.bouncycastle.crypto.kems.MLKEMExtractor
import org.bouncycastle.crypto.kems.MLKEMGenerator
import org.bouncycastle.crypto.params.HKDFParameters
import org.bouncycastle.crypto.params.MLKEMKeyGenerationParameters
import org.bouncycastle.crypto.params.MLKEMParameters
import org.bouncycastle.crypto.params.MLKEMPrivateKeyParameters
import org.bouncycastle.crypto.params.MLKEMPublicKeyParameters
import org.bouncycastle.crypto.params.X25519PrivateKeyParameters
import org.bouncycastle.crypto.params.X25519PublicKeyParameters
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.nio.ByteBuffer
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/** The message is malformed, forged, modified, replayed, or not for us. */
class DecryptionException(message: String, cause: Throwable? = null) : Exception(message, cause)

/** Short-lived keys that each side replaces all the time: X25519 and ML-KEM-768. */
class RatchetKeys private constructor(
    internal val x25519: X25519PrivateKeyParameters,
    internal val mlKem: MLKEMPrivateKeyParameters,
) {
    /** `X25519 (32) | ML-KEM-768 (1184)` */
    val public: ByteArray = x25519.generatePublicKey().encoded + mlKem.publicKey

    internal fun encode(): ByteArray = x25519.encoded + mlKem.seed

    companion object {
        const val PUBLIC_SIZE = PublicKeys.X25519_SIZE + PublicKeys.ML_KEM_768_SIZE
        internal const val PRIVATE_SIZE = 32 + 64

        fun generate(random: SecureRandom = SecureRandom()): RatchetKeys {
            val generator = MLKEMKeyPairGenerator()
            generator.init(MLKEMKeyGenerationParameters(random, MLKEMParameters.ml_kem_768))
            return RatchetKeys(X25519PrivateKeyParameters(random), generator.generateKeyPair().private as MLKEMPrivateKeyParameters)
        }

        internal fun decode(bytes: ByteArray) = RatchetKeys(
            X25519PrivateKeyParameters(bytes, 0),
            MLKEMPrivateKeyParameters(MLKEMParameters.ml_kem_768, bytes.copyOfRange(32, PRIVATE_SIZE)),
        )
    }
}

/**
 * A session between two people, after Signal's Double Ratchet specification, written from scratch.
 *
 * Every message has its own key, taken from a chain that only moves forward: having today's state
 * does not open yesterday's messages. Every time the direction of the conversation changes, new
 * key pairs are mixed in, so someone who copied the state is locked out again after one exchange.
 *
 * It differs from the specification in one way: each step of the second kind mixes in an ML-KEM-768
 * secret next to the X25519 one, so both properties hold as long as either of the two does:
 * ```
 * root, chain = HKDF-SHA256(X25519(own, peer) | ML-KEM secret, salt = root, info = domain | SHA-256(keys | ciphertext))
 * message key = HMAC-SHA256(chain, 1), next chain = HMAC-SHA256(chain, 2)
 * ```
 * Message: `ratchet keys (1216) | ML-KEM ciphertext (1088) | previous chain length (u32) | number (u32) | AES-256-GCM`
 *
 * Instances never change. [encrypt] and [decrypt] return the next state, which MUST be stored
 * before the result is used, and an earlier state must never be used again: that would encrypt two
 * messages with one key. For the same reason a session must not be copied or put in a backup.
 */
class Ratchet private constructor(
    private val root: ByteArray,
    private val own: RatchetKeys,
    /** For the peer, to derive our sending chain. Sent with each message of the chain. */
    private val ciphertext: ByteArray,
    private val peer: ByteArray?,
    private val sending: Chain?,
    private val receiving: Chain?,
    private val previousLength: Int,
    private val skipped: List<SkippedKey>,
) {
    internal class Chain(val key: ByteArray, val next: Int) {
        val messageKey: ByteArray get() = hmac(key, 1)
        fun advance() = Chain(hmac(key, 2), next + 1)
    }

    /** Opens a message that was overtaken by a later one. [age] counts the key changes since. */
    internal class SkippedKey(val keys: ByteArray, val number: Int, val messageKey: ByteArray, val age: Int)

    class Encrypted(val next: Ratchet, val message: ByteArray)
    /** Whether the other side has written in this session, which proves they keep it. */
    val hasReceived: Boolean get() = receiving != null

    class Decrypted(val next: Ratchet, val plaintext: ByteArray)

    fun encrypt(plaintext: ByteArray, context: ByteArray): Encrypted {
        val chain = checkNotNull(sending) { "Nothing received yet" }
        val header = own.public + ciphertext + ByteBuffer.allocate(8).putInt(previousLength).putInt(chain.next).array()
        val message = header + aead(Cipher.ENCRYPT_MODE, chain.messageKey, header, context, plaintext)
        return Encrypted(copy(sending = chain.advance()), message)
    }

    /** On failure this state stays valid, so forged messages cannot disturb the session. */
    fun decrypt(message: ByteArray, context: ByteArray, random: SecureRandom = SecureRandom()): Decrypted = try {
        if (message.size < OVERHEAD) throw DecryptionException("Message too short")
        val header = message.copyOf(HEADER_SIZE)
        val body = message.copyOfRange(HEADER_SIZE, message.size)
        val keys = header.copyOf(RatchetKeys.PUBLIC_SIZE)
        val numbers = ByteBuffer.wrap(header, HEADER_SIZE - 8, 8)
        val previous = numbers.getInt()
        val number = numbers.getInt()

        val overtaken = skipped.find { it.number == number && it.keys.contentEquals(digest(keys)) }
        if (overtaken != null) {
            val plaintext = aead(Cipher.DECRYPT_MODE, overtaken.messageKey, header, context, body)
            Decrypted(copy(skipped = skipped - overtaken), plaintext)
        } else {
            val current = if (peer != null && keys.contentEquals(peer)) this else {
                skipTo(previous).turn(keys, header.copyOfRange(RatchetKeys.PUBLIC_SIZE, HEADER_SIZE - 8), random)
            }
            val ready = current.skipTo(number)
            val chain = checkNotNull(ready.receiving)
            if (number != chain.next) throw DecryptionException("Already received")
            val plaintext = aead(Cipher.DECRYPT_MODE, chain.messageKey, header, context, body)
            Decrypted(ready.copy(receiving = chain.advance()), plaintext)
        }
    } catch (e: Exception) {
        // One indistinguishable failure for every cause.
        throw DecryptionException("Message could not be authenticated", e)
    }

    /** Keeps the keys of messages that have not arrived, within limits. */
    private fun skipTo(number: Int): Ratchet {
        var chain = receiving ?: return this
        if (number - chain.next > MAX_SKIP) throw DecryptionException("Too many messages missing")
        val keys = digest(checkNotNull(peer))
        val added = mutableListOf<SkippedKey>()
        while (chain.next < number) {
            added += SkippedKey(keys, chain.next, chain.messageKey, 0)
            chain = chain.advance()
        }
        return copy(receiving = chain, skipped = (skipped + added).takeLast(MAX_SKIP))
    }

    /** The peer has new keys: follow, and answer with new keys of our own. */
    private fun turn(peerKeys: ByteArray, received: ByteArray, random: SecureRandom): Ratchet {
        val secret = MLKEMExtractor(own.mlKem).extractSecret(received)
        val (receivingRoot, receivingChain) = step(root, agree(own.x25519, peerKeys.x25519()) + secret, peerKeys + received)
        return copy(
            root = receivingRoot,
            peer = peerKeys,
            receiving = receivingChain,
            previousLength = sending?.next ?: 0,
            skipped = skipped.mapNotNull { if (it.age == MAX_AGE) null else SkippedKey(it.keys, it.number, it.messageKey, it.age + 1) },
        ).renew(random)
    }

    /** New keys of our own, and with them a new sending chain. */
    private fun renew(random: SecureRandom): Ratchet {
        val peerKeys = checkNotNull(peer)
        val keys = RatchetKeys.generate(random)
        val sealed = MLKEMGenerator(random).generateEncapsulated(peerKeys.mlKem())
        val (nextRoot, chain) = step(root, agree(keys.x25519, peerKeys.x25519()) + sealed.secret, keys.public + sealed.encapsulation)
        return copy(root = nextRoot, own = keys, ciphertext = sealed.encapsulation, sending = chain)
    }

    private fun copy(
        root: ByteArray = this.root,
        own: RatchetKeys = this.own,
        ciphertext: ByteArray = this.ciphertext,
        peer: ByteArray? = this.peer,
        sending: Chain? = this.sending,
        receiving: Chain? = this.receiving,
        previousLength: Int = this.previousLength,
        skipped: List<SkippedKey> = this.skipped,
    ) = Ratchet(root, own, ciphertext, peer, sending, receiving, previousLength, skipped)

    /** Contains SECRET keys. Only for an encrypting vault, and never for a backup. */
    fun encode(): ByteArray = ByteArrayOutputStream().also { bytes ->
        DataOutputStream(bytes).run {
            writeByte(FORMAT)
            write(root)
            write(own.encode())
            write(ciphertext)
            writeBoolean(peer != null)
            peer?.let(::write)
            for (chain in listOf(sending, receiving)) {
                writeBoolean(chain != null)
                chain?.let { write(it.key); writeInt(it.next) }
            }
            writeInt(previousLength)
            writeInt(skipped.size)
            skipped.forEach { write(it.keys); writeInt(it.number); write(it.messageKey); writeInt(it.age) }
        }
    }.toByteArray()

    companion object {
        private const val FORMAT = 1
        private const val KEM_CIPHERTEXT_SIZE = 1088
        private const val HEADER_SIZE = RatchetKeys.PUBLIC_SIZE + KEM_CIPHERTEXT_SIZE + 8
        private const val TAG_SIZE = 16
        const val OVERHEAD = HEADER_SIZE + TAG_SIZE

        /** What the initiator of a session sends along with its first message. */
        const val OPENING_SIZE = PublicKeys.X25519_SIZE + KEM_CIPHERTEXT_SIZE
        internal const val MAX_SKIP = 256
        internal const val MAX_AGE = 10
        private val START = "OnionMessenger/v3/session/X25519+ML-KEM-768/HKDF-SHA256".toByteArray()
        private val STEP = "OnionMessenger/v3/ratchet".toByteArray()
        private val MESSAGE = "OnionMessenger/v3/message/AES-256-GCM".toByteArray()

        class Started(val ratchet: Ratchet, val opening: ByteArray)

        /**
         * Starts a session with the owner of [peer], who has just made the one-time keys [offer]:
         * ```
         * secret = X25519(own identity, offer) | X25519(ephemeral, peer identity) | X25519(ephemeral, offer)
         *          | ML-KEM secret for the peer's identity | channel binding
         * ```
         * The first part proves who we are. It needs our identity key or the offer's, so stealing
         * the PEER's identity key is not enough to write to them in our name.
         *
         * @param binding ties the session to the connection on which it is started.
         */
        fun start(
            identity: Identity, peer: PublicKeys, offer: ByteArray, binding: ByteArray, random: SecureRandom = SecureRandom(),
        ): Started {
            require(offer.size == RatchetKeys.PUBLIC_SIZE) { "Invalid offer" }
            val ephemeral = X25519PrivateKeyParameters(random)
            val sealed = MLKEMGenerator(random).generateEncapsulated(
                MLKEMPublicKeyParameters(MLKEMParameters.ml_kem_768, peer.mlKem),
            )
            val opening = ephemeral.generatePublicKey().encoded + sealed.encapsulation
            val secret = agree(identity.x25519Private, offer.x25519()) + agree(ephemeral, peer.x25519) +
                agree(ephemeral, offer.x25519()) + sealed.secret + binding
            val root = root(secret, identity.publicKeys, peer, offer, opening)
            // The placeholder keys are replaced at once.
            val blank = Ratchet(root, RatchetKeys.generate(random), ByteArray(KEM_CIPHERTEXT_SIZE), offer, null, null, 0, emptyList())
            return Started(blank.renew(random), opening)
        }

        /** The other side of [start]. Nothing is proven until the first message decrypts. */
        fun accept(identity: Identity, peer: PublicKeys, offer: RatchetKeys, opening: ByteArray, binding: ByteArray): Ratchet = try {
            require(opening.size == OPENING_SIZE) { "Invalid opening" }
            val ephemeral = opening.copyOf(PublicKeys.X25519_SIZE)
            val secret = agree(offer.x25519, peer.x25519) + agree(identity.x25519Private, ephemeral) +
                agree(offer.x25519, ephemeral) +
                MLKEMExtractor(identity.mlKemPrivate).extractSecret(opening.copyOfRange(PublicKeys.X25519_SIZE, OPENING_SIZE)) +
                binding
            val root = root(secret, peer, identity.publicKeys, offer.public, opening)
            Ratchet(root, offer, ByteArray(KEM_CIPHERTEXT_SIZE), null, null, null, 0, emptyList())
        } catch (e: Exception) {
            throw DecryptionException("Session could not be opened", e)
        }

        private fun root(secret: ByteArray, initiator: PublicKeys, responder: PublicKeys, offer: ByteArray, opening: ByteArray) =
            hkdf(secret, START, digest(initiator.fingerprint.bytes + responder.fingerprint.bytes + offer + opening), 32)

        fun decode(encoded: ByteArray): Ratchet = DataInputStream(ByteArrayInputStream(encoded)).run {
            fun bytes(size: Int) = ByteArray(size).also(::readFully)
            require(readUnsignedByte() == FORMAT) { "Unsupported session format" }
            val root = bytes(32)
            val own = RatchetKeys.decode(bytes(RatchetKeys.PRIVATE_SIZE))
            val ciphertext = bytes(KEM_CIPHERTEXT_SIZE)
            val peer = if (readBoolean()) bytes(RatchetKeys.PUBLIC_SIZE) else null
            val (sending, receiving) = List(2) { if (readBoolean()) Chain(bytes(32), readInt()) else null }
            val previousLength = readInt()
            val skipped = List(readInt()) { SkippedKey(bytes(32), readInt(), bytes(32), readInt()) }
            Ratchet(root, own, ciphertext, peer, sending, receiving, previousLength, skipped)
        }

        private fun step(root: ByteArray, secret: ByteArray, transcript: ByteArray): Pair<ByteArray, Chain> {
            val okm = hkdf(secret, root, STEP + digest(transcript), 64)
            return okm.copyOf(32) to Chain(okm.copyOfRange(32, 64), 0)
        }

        private fun aead(mode: Int, messageKey: ByteArray, header: ByteArray, context: ByteArray, input: ByteArray): ByteArray {
            // Each message key is used once, so deriving the nonce with the key is safe.
            val okm = hkdf(messageKey, ByteArray(32), MESSAGE, 32 + 12)
            return Cipher.getInstance("AES/GCM/NoPadding").run {
                init(mode, SecretKeySpec(okm, 0, 32, "AES"), GCMParameterSpec(TAG_SIZE * 8, okm, 32, 12))
                updateAAD(header)
                updateAAD(context)
                doFinal(input)
            }
        }

        private fun hkdf(secret: ByteArray, salt: ByteArray, info: ByteArray, size: Int) = ByteArray(size).also {
            HKDFBytesGenerator(SHA256Digest()).run {
                init(HKDFParameters(secret, salt, info))
                generateBytes(it, 0, size)
            }
            secret.fill(0)
        }

        private fun hmac(key: ByteArray, input: Int) = Mac.getInstance("HmacSHA256").run {
            init(SecretKeySpec(key, "HmacSHA256"))
            doFinal(byteArrayOf(input.toByte()))
        }

        private fun agree(private: X25519PrivateKeyParameters, public: ByteArray) =
            ByteArray(X25519PrivateKeyParameters.SECRET_SIZE)
                .also { private.generateSecret(X25519PublicKeyParameters(public), it, 0) }

        private fun digest(data: ByteArray) = MessageDigest.getInstance("SHA-256").digest(data)
        private fun ByteArray.x25519() = copyOf(PublicKeys.X25519_SIZE)
        private fun ByteArray.mlKem() = MLKEMPublicKeyParameters(
            MLKEMParameters.ml_kem_768, copyOfRange(PublicKeys.X25519_SIZE, RatchetKeys.PUBLIC_SIZE),
        )
    }
}
