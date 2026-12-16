package com.onionmessenger.app.crypto

import org.bouncycastle.crypto.generators.MLKEMKeyPairGenerator
import org.bouncycastle.crypto.params.MLKEMKeyGenerationParameters
import org.bouncycastle.crypto.params.MLKEMParameters
import org.bouncycastle.crypto.params.MLKEMPrivateKeyParameters
import org.bouncycastle.crypto.params.X25519PrivateKeyParameters
import java.security.MessageDigest
import java.security.SecureRandom

/** The public half of an identity: an X25519 key and an ML-KEM-768 key. */
class PublicKeys(x25519: ByteArray, mlKem: ByteArray) {
    val x25519: ByteArray = x25519.copyOf()
    val mlKem: ByteArray = mlKem.copyOf()

    init {
        require(x25519.size == X25519_SIZE) { "Invalid X25519 public key size" }
        require(mlKem.size == ML_KEM_768_SIZE) { "Invalid ML-KEM-768 public key size" }
    }

    /** Commits to both keys, so neither can be swapped without changing the fingerprint. */
    val fingerprint: Fingerprint by lazy {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(FINGERPRINT_DOMAIN)
        // Both keys have a fixed size, so plain concatenation is unambiguous.
        digest.update(this.x25519)
        digest.update(this.mlKem)
        Fingerprint(digest.digest())
    }

    override fun equals(other: Any?) =
        other is PublicKeys && x25519.contentEquals(other.x25519) && mlKem.contentEquals(other.mlKem)

    override fun hashCode() = x25519.contentHashCode()

    companion object {
        const val X25519_SIZE = 32
        const val ML_KEM_768_SIZE = 1184
        private val FINGERPRINT_DOMAIN = "OnionMessenger/v1/fingerprint".toByteArray()
    }
}

/** SHA-256 over a [PublicKeys] pair. This is what contact codes carry and users compare. */
class Fingerprint(bytes: ByteArray) {
    private val value = bytes.copyOf()

    init {
        require(value.size == SIZE) { "Invalid fingerprint size" }
    }

    val bytes: ByteArray get() = value.copyOf()
    val hex: String = value.joinToString("") { "%02x".format(it) }

    /** Grouped form for reading aloud or comparing on two screens. */
    val display: String get() = hex.chunked(4).joinToString(" ")

    override fun equals(other: Any?) = other is Fingerprint && value.contentEquals(other.value)
    override fun hashCode() = value.contentHashCode()
    override fun toString() = hex

    companion object {
        const val SIZE = 32

        fun fromHex(hex: String): Fingerprint {
            require(hex.length == SIZE * 2) { "Invalid fingerprint length" }
            return Fingerprint(ByteArray(SIZE) { hex.substring(it * 2, it * 2 + 2).toInt(16).toByte() })
        }
    }
}

/** A user's long-term key pairs. Private material leaves this class only through [encode]. */
class Identity private constructor(
    internal val x25519Private: X25519PrivateKeyParameters,
    internal val mlKemPrivate: MLKEMPrivateKeyParameters,
) {
    val publicKeys = PublicKeys(x25519Private.generatePublicKey().encoded, mlKemPrivate.publicKey)
    val fingerprint: Fingerprint get() = publicKeys.fingerprint

    /** Serialises the PRIVATE keys. Only ever hand the result to an encrypting vault or backup. */
    fun encode(): ByteArray =
        byteArrayOf(FORMAT_VERSION) + x25519Private.encoded + mlKemPrivate.seed

    companion object {
        private const val FORMAT_VERSION: Byte = 1
        private const val ML_KEM_SEED_SIZE = 64

        fun generate(random: SecureRandom = SecureRandom()): Identity {
            val generator = MLKEMKeyPairGenerator()
            generator.init(MLKEMKeyGenerationParameters(random, MLKEMParameters.ml_kem_768))
            return Identity(
                X25519PrivateKeyParameters(random),
                generator.generateKeyPair().private as MLKEMPrivateKeyParameters,
            )
        }

        fun decode(encoded: ByteArray): Identity {
            val x25519End = 1 + X25519PrivateKeyParameters.KEY_SIZE
            require(encoded.size == x25519End + ML_KEM_SEED_SIZE && encoded[0] == FORMAT_VERSION) {
                "Unsupported identity format"
            }
            return Identity(
                X25519PrivateKeyParameters(encoded, 1),
                MLKEMPrivateKeyParameters(
                    MLKEMParameters.ml_kem_768,
                    encoded.copyOfRange(x25519End, encoded.size),
                ),
            )
        }
    }
}
