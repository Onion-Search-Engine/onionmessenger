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
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.nio.ByteBuffer
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Encrypts a whole connection, so that transports without encryption of their own (Wi-Fi,
 * Bluetooth, plain IP) do not reveal who is talking. Message contents are additionally protected
 * end to end by [Ratchet] sessions.
 *
 * Opening, version 3:
 * ```
 * dialler   -> "OMSG" | version (1) | ephemeral X25519 (32) | ephemeral ML-KEM-768 key (1184)
 * responder -> ephemeral X25519 (32) | ML-KEM-768 ciphertext (1088) | empty record
 * chain, keys = HKDF-SHA256(X25519 | ML-KEM secret, salt = responder fingerprint, info = transcript)
 * ```
 * Nothing identifying is sent in the clear. Because the responder's fingerprint enters the key
 * derivation, only someone holding the responder's contact code gets past this step. A stranger
 * who probes an open port learns that the app is running there, but not whose it is.
 *
 * The dialler then sends [authenticate]'s output, encapsulated to the responder's long-term keys,
 * and both sides derive new keys from it. From there only the true responder can read on, so the
 * dialler may safely reveal its own identity. Ephemeral secrets are dropped with the connection:
 * stealing long-term keys later does not open recorded traffic.
 *
 * Records are `length (u32) | AES-256-GCM`, with a separate key and counter for each direction.
 * All failures surface as [IOException].
 */
class SecureChannel private constructor(
    private val input: DataInputStream,
    private val output: DataOutputStream,
    private val isDialler: Boolean,
    private val maxRecord: Int,
    private val random: SecureRandom,
) {
    private lateinit var chain: ByteArray
    private lateinit var sending: Direction
    private lateinit var receiving: Direction

    /** Known only to the two ends of this connection, to tie other secrets to it. */
    val binding: ByteArray get() = MessageDigest.getInstance("SHA-256").digest(BINDING + chain)

    fun send(plaintext: ByteArray) {
        val record = sending.seal(plaintext)
        output.writeInt(record.size)
        output.write(record)
        output.flush()
    }

    /** Returns null if the peer closed the connection between records. */
    fun receive(): ByteArray? {
        val first = input.read()
        if (first < 0) return null
        val length = (first shl 24) or (input.readUnsignedByte() shl 16) or input.readUnsignedShort()
        // Checked before allocating anything.
        if (length !in TAG_SIZE..maxRecord + TAG_SIZE) throw IOException("Invalid record length")
        return receiving.open(ByteArray(length).also(input::readFully))
    }

    /**
     * Dialler: makes everything after this readable only by the owner of [responder]. [exchange]
     * sends the given proof; the new keys apply to the reply and everything that follows.
     */
    fun <T> authenticate(responder: PublicKeys, exchange: (proof: ByteArray) -> Unit, reply: () -> T): T = guarded {
        val ephemeral = X25519PrivateKeyParameters(random)
        val encapsulation = MLKEMGenerator(random)
            .generateEncapsulated(MLKEMPublicKeyParameters(MLKEMParameters.ml_kem_768, responder.mlKem))
        val proof = ephemeral.generatePublicKey().encoded + encapsulation.encapsulation
        exchange(proof)
        derive(
            chain + agree(ephemeral, responder.x25519) + encapsulation.secret,
            responder.fingerprint, AUTHENTICATE, proof,
        )
        reply()
    }

    /** Responder: counterpart of [authenticate]. A forged proof makes the next record unreadable. */
    fun acceptProof(identity: Identity, proof: ByteArray) = guarded {
        if (proof.size != PublicKeys.X25519_SIZE + KEM_CIPHERTEXT_SIZE) throw IOException("Invalid proof")
        derive(
            chain + agree(identity.x25519Private, proof.copyOf(PublicKeys.X25519_SIZE)) +
                MLKEMExtractor(identity.mlKemPrivate)
                    .extractSecret(proof.copyOfRange(PublicKeys.X25519_SIZE, proof.size)),
            identity.fingerprint, AUTHENTICATE, proof,
        )
    }

    private fun openAsDialler(responder: Fingerprint) {
        val x25519 = X25519PrivateKeyParameters(random)
        val mlKem = MLKEMKeyPairGenerator().run {
            init(MLKEMKeyGenerationParameters(random, MLKEMParameters.ml_kem_768))
            generateKeyPair().private as MLKEMPrivateKeyParameters
        }
        val hello = MAGIC + VERSION + x25519.generatePublicKey().encoded + mlKem.publicKey
        output.write(hello)
        output.flush()

        val reply = ByteArray(PublicKeys.X25519_SIZE + KEM_CIPHERTEXT_SIZE).also(input::readFully)
        derive(
            agree(x25519, reply.copyOf(PublicKeys.X25519_SIZE)) +
                MLKEMExtractor(mlKem).extractSecret(reply.copyOfRange(PublicKeys.X25519_SIZE, reply.size)),
            responder, OPEN, hello + reply,
        )
        // Fails here if someone else answers at this address.
        if (receive()?.isEmpty() != true) throw IOException("Unexpected reply")
    }

    private fun openAsResponder(self: Fingerprint) {
        val prefix = ByteArray(MAGIC.size + 1).also(input::readFully)
        if (!prefix.contentEquals(MAGIC + VERSION)) throw IOException("Unsupported protocol")
        val keys = ByteArray(PublicKeys.X25519_SIZE + PublicKeys.ML_KEM_768_SIZE).also(input::readFully)
        val x25519 = X25519PrivateKeyParameters(random)
        val encapsulation = MLKEMGenerator(random).generateEncapsulated(
            MLKEMPublicKeyParameters(
                MLKEMParameters.ml_kem_768,
                keys.copyOfRange(PublicKeys.X25519_SIZE, keys.size),
            ),
        )
        val reply = x25519.generatePublicKey().encoded + encapsulation.encapsulation
        output.write(reply)
        derive(
            agree(x25519, keys.copyOf(PublicKeys.X25519_SIZE)) + encapsulation.secret,
            self, OPEN, prefix + keys + reply,
        )
        send(ByteArray(0))
    }

    private fun derive(secrets: ByteArray, responder: Fingerprint, step: ByteArray, transcript: ByteArray) {
        val okm = ByteArray(3 * KEY_SIZE)
        HKDFBytesGenerator(SHA256Digest()).apply {
            val info = step + MessageDigest.getInstance("SHA-256").digest(transcript)
            init(HKDFParameters(secrets, responder.bytes, info))
            generateBytes(okm, 0, okm.size)
        }
        chain = okm.copyOf(KEY_SIZE)
        val fromDialler = Direction(okm.copyOfRange(KEY_SIZE, 2 * KEY_SIZE))
        val fromResponder = Direction(okm.copyOfRange(2 * KEY_SIZE, okm.size))
        sending = if (isDialler) fromDialler else fromResponder
        receiving = if (isDialler) fromResponder else fromDialler
        secrets.fill(0)
        okm.fill(0)
    }

    private fun agree(private: X25519PrivateKeyParameters, public: ByteArray) =
        ByteArray(X25519PrivateKeyParameters.SECRET_SIZE)
            .also { private.generateSecret(X25519PublicKeyParameters(public), it, 0) }

    private class Direction(key: ByteArray) {
        private val key = SecretKeySpec(key, "AES")
        private var counter = 0L

        fun seal(plaintext: ByteArray): ByteArray = cipher(Cipher.ENCRYPT_MODE).doFinal(plaintext)

        fun open(record: ByteArray): ByteArray = guarded { cipher(Cipher.DECRYPT_MODE).doFinal(record) }

        private fun cipher(mode: Int) = Cipher.getInstance("AES/GCM/NoPadding").also {
            val nonce = ByteBuffer.allocate(NONCE_SIZE).putInt(0).putLong(counter++).array()
            it.init(mode, key, GCMParameterSpec(TAG_SIZE * 8, nonce))
        }
    }

    companion object {
        private val MAGIC = "OMSG".toByteArray()
        private const val VERSION: Byte = 3
        private const val KEM_CIPHERTEXT_SIZE = 1088
        private const val KEY_SIZE = 32
        private const val NONCE_SIZE = 12
        private const val TAG_SIZE = 16
        private val OPEN = "OnionMessenger/v3/open".toByteArray()
        private val AUTHENTICATE = "OnionMessenger/v3/authenticate".toByteArray()
        private val BINDING = "OnionMessenger/v3/binding".toByteArray()

        /** Opens the channel to whoever owns [responder]; fails if someone else answers. */
        fun dial(
            input: InputStream, output: OutputStream, responder: Fingerprint, maxRecord: Int,
            random: SecureRandom = SecureRandom(),
        ) = SecureChannel(DataInputStream(input.buffered()), DataOutputStream(output.buffered()), true, maxRecord, random)
            .also { guarded { it.openAsDialler(responder) } }

        fun accept(
            input: InputStream, output: OutputStream, self: Fingerprint, maxRecord: Int,
            random: SecureRandom = SecureRandom(),
        ) = SecureChannel(DataInputStream(input.buffered()), DataOutputStream(output.buffered()), false, maxRecord, random)
            .also { guarded { it.openAsResponder(self) } }

        private inline fun <T> guarded(block: () -> T): T = try {
            block()
        } catch (e: IOException) {
            throw e
        } catch (e: Exception) {
            // Invalid keys or a failed tag: for the caller, simply a broken connection.
            throw IOException("Secure channel failed", e)
        }
    }
}
