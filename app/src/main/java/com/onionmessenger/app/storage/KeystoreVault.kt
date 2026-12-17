package com.onionmessenger.app.storage

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.AtomicFile
import java.io.File
import java.io.FileNotFoundException
import java.security.GeneralSecurityException
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Files encrypted with AES-256-GCM under a non-exportable Android Keystore key.
 * Format: `version (1) | nonce (12) | ciphertext and tag`, with the entry name as associated data.
 */
class KeystoreVault(private val directory: File) : Vault {

    override fun read(name: String): ByteArray? {
        val stored = try {
            file(name).readFully()
        } catch (_: FileNotFoundException) {
            return null
        }
        if (stored.size <= HEADER_SIZE || stored[0] != VERSION) {
            throw GeneralSecurityException("Unsupported vault entry")
        }
        val key = existingKey() ?: throw GeneralSecurityException("Vault key is missing")
        return Cipher.getInstance(TRANSFORMATION).run {
            init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, stored, 1, NONCE_SIZE))
            updateAAD(name.toByteArray())
            doFinal(stored, HEADER_SIZE, stored.size - HEADER_SIZE)
        }
    }

    override fun write(name: String, data: ByteArray) {
        val encrypted = Cipher.getInstance(TRANSFORMATION).run {
            // The Keystore insists on choosing the random nonce itself.
            init(Cipher.ENCRYPT_MODE, existingKey() ?: createKey())
            updateAAD(name.toByteArray())
            byteArrayOf(VERSION) + iv + doFinal(data)
        }
        directory.mkdirs()
        val file = file(name)
        val stream = file.startWrite()
        try {
            stream.write(encrypted)
            file.finishWrite(stream)
        } catch (e: Throwable) {
            file.failWrite(stream)
            throw e
        }
    }

    override fun delete(name: String) = file(name).delete()

    /** Every entry, for moving them all to a new format. */
    fun names(): List<String> =
        directory.listFiles().orEmpty().map { it.name }.filter { it.endsWith(SUFFIX) }.map { it.removeSuffix(SUFFIX) }

    /** Makes every entry unreadable at once, also copies taken earlier. */
    fun destroyKey() {
        KeyStore.getInstance(PROVIDER).apply { load(null) }.deleteEntry(KEY_ALIAS)
    }

    private fun file(name: String) = AtomicFile(File(directory, "$name$SUFFIX"))

    private fun existingKey(): SecretKey? =
        KeyStore.getInstance(PROVIDER).apply { load(null) }.getKey(KEY_ALIAS, null) as SecretKey?

    private fun createKey(): SecretKey = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, PROVIDER).run {
        init(
            KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build(),
        )
        generateKey()
    }

    private companion object {
        const val PROVIDER = "AndroidKeyStore"
        const val KEY_ALIAS = "onion-messenger-vault-v1"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val VERSION: Byte = 1
        const val NONCE_SIZE = 12
        const val HEADER_SIZE = 1 + NONCE_SIZE
        const val TAG_BITS = 128
        const val SUFFIX = ".vault"
    }
}
