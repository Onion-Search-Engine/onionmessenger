package com.onionmessenger.app.storage

import java.security.GeneralSecurityException
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * A second layer of encryption inside [inner], under the data key that [AppLock] keeps. With an app
 * password, that key exists only in memory once the password has been entered, so a copy of the
 * phone's storage, even with the Keystore key, opens nothing without it.
 *
 * Format: `"OMV2" | nonce (12) | AES-256-GCM ciphertext and tag`, with the entry name as associated data.
 */
class SealedVault(private val inner: Vault, key: ByteArray) : Vault {
    private val key = SecretKeySpec(key.copyOf(), "AES")
    private val random = SecureRandom()

    override fun read(name: String): ByteArray? {
        val stored = inner.read(name) ?: return null
        if (!isSealed(stored)) throw GeneralSecurityException("Entry is not sealed")
        return open(name, stored)
    }

    override fun write(name: String, data: ByteArray) = inner.write(name, seal(name, data))

    override fun delete(name: String) = inner.delete(name)

    /** Seals an entry written by a version without the data key. Does nothing to one already sealed. */
    fun migrate(name: String) {
        val stored = inner.read(name) ?: return
        if (!isSealed(stored)) inner.write(name, seal(name, stored))
    }

    private fun seal(name: String, data: ByteArray): ByteArray {
        val nonce = ByteArray(NONCE_SIZE).also(random::nextBytes)
        return Cipher.getInstance(TRANSFORMATION).run {
            init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(TAG_BITS, nonce))
            updateAAD(name.toByteArray())
            MAGIC + nonce + doFinal(data)
        }
    }

    private fun open(name: String, stored: ByteArray): ByteArray = Cipher.getInstance(TRANSFORMATION).run {
        init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, stored, MAGIC.size, NONCE_SIZE))
        updateAAD(name.toByteArray())
        doFinal(stored, HEADER_SIZE, stored.size - HEADER_SIZE)
    }

    private companion object {
        val MAGIC = "OMV2".toByteArray()
        const val NONCE_SIZE = 12
        val HEADER_SIZE = MAGIC.size + NONCE_SIZE
        const val TAG_BITS = 128
        const val TRANSFORMATION = "AES/GCM/NoPadding"

        fun isSealed(stored: ByteArray) =
            stored.size > HEADER_SIZE && stored.copyOf(MAGIC.size).contentEquals(MAGIC)
    }
}
