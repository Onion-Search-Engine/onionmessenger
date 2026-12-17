package com.onionmessenger.app.crypto

import org.bouncycastle.crypto.generators.Argon2BytesGenerator
import org.bouncycastle.crypto.params.Argon2Parameters
import java.security.GeneralSecurityException
import java.security.SecureRandom
import java.text.Normalizer
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Encrypts a file under a password, for data that leaves the device.
 *
 * Format: `"OMSGBAK" | version (1) | salt (16) | nonce (12) | AES-256-GCM ciphertext and tag`. The
 * key is Argon2id(password, salt) with 64 MiB of memory and 3 passes, which makes guessing slow
 * and expensive. Everything before the ciphertext is authenticated with it.
 */
object PasswordBox {
    class NotABoxException : GeneralSecurityException("Not an encrypted backup")
    class CannotOpenException : GeneralSecurityException("Wrong password or damaged file")

    const val MIN_PASSWORD_LENGTH = 10

    private val MAGIC = "OMSGBAK".toByteArray()
    private const val VERSION: Byte = 1
    private const val SALT_SIZE = 16
    private const val NONCE_SIZE = 12
    private const val TAG_SIZE = 16
    private const val MEMORY_KIB = 64 * 1024
    private const val PASSES = 3
    private val HEADER_SIZE = MAGIC.size + 1 + SALT_SIZE + NONCE_SIZE

    fun seal(password: String, data: ByteArray, random: SecureRandom = SecureRandom()): ByteArray {
        require(password.length >= MIN_PASSWORD_LENGTH) { "Password too short" }
        return sealAny(password, data, random)
    }

    /** As [seal], for a password whose length the caller has already checked. */
    internal fun sealAny(password: String, data: ByteArray, random: SecureRandom = SecureRandom()): ByteArray {
        val header = MAGIC + VERSION + ByteArray(SALT_SIZE + NONCE_SIZE).also(random::nextBytes)
        return header + cipher(Cipher.ENCRYPT_MODE, password, header).doFinal(data)
    }

    /** @throws NotABoxException if [box] is something else. @throws CannotOpenException otherwise. */
    fun open(password: String, box: ByteArray): ByteArray {
        val prefix = MAGIC + VERSION
        if (box.size < HEADER_SIZE + TAG_SIZE || !box.copyOf(prefix.size).contentEquals(prefix)) throw NotABoxException()
        val cipher = cipher(Cipher.DECRYPT_MODE, password, box.copyOf(HEADER_SIZE))
        try {
            return cipher.doFinal(box, HEADER_SIZE, box.size - HEADER_SIZE)
        } catch (_: GeneralSecurityException) {
            throw CannotOpenException()
        }
    }

    /** Argon2id with the same cost as the boxes, for checking a secret without storing it. */
    internal fun derive(secret: String, salt: ByteArray): ByteArray {
        val out = ByteArray(32)
        argon2(secret, salt, out)
        return out
    }

    private fun argon2(secret: String, salt: ByteArray, out: ByteArray) = Argon2BytesGenerator().run {
        init(
            Argon2Parameters.Builder(Argon2Parameters.ARGON2_id)
                .withVersion(Argon2Parameters.ARGON2_VERSION_13)
                .withMemoryAsKB(MEMORY_KIB).withIterations(PASSES).withParallelism(1)
                .withSalt(salt)
                .build(),
        )
        // Keyboards may produce the same accented letter in different encodings.
        generateBytes(Normalizer.normalize(secret, Normalizer.Form.NFC).toByteArray(), out)
    }

    private fun cipher(mode: Int, password: String, header: ByteArray): Cipher {
        val saltStart = MAGIC.size + 1
        val key = ByteArray(32)
        argon2(password, header.copyOfRange(saltStart, saltStart + SALT_SIZE), key)
        return Cipher.getInstance("AES/GCM/NoPadding").apply {
            init(mode, SecretKeySpec(key, "AES"), GCMParameterSpec(TAG_SIZE * 8, header, HEADER_SIZE - NONCE_SIZE, NONCE_SIZE))
            updateAAD(header)
            key.fill(0)
        }
    }
}
