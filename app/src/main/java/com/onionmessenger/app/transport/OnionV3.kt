package com.onionmessenger.app.transport

import org.bouncycastle.crypto.digests.SHA3Digest

/** Validation of Tor v3 onion addresses, including the embedded checksum. */
object OnionV3 {
    private const val ALPHABET = "abcdefghijklmnopqrstuvwxyz234567"
    private const val LABEL_LENGTH = 56
    private const val SUFFIX = ".onion"

    fun isValid(host: String): Boolean {
        if (host.length != LABEL_LENGTH + SUFFIX.length || !host.endsWith(SUFFIX)) return false
        // 35 bytes: public key (32) | checksum (2) | version (1)
        val decoded = decodeBase32(host.removeSuffix(SUFFIX)) ?: return false
        if (decoded[34] != 3.toByte()) return false
        val checksum = ByteArray(32)
        SHA3Digest(256).apply {
            val prefix = ".onion checksum".toByteArray()
            update(prefix, 0, prefix.size)
            update(decoded, 0, 32)
            update(3)
            doFinal(checksum, 0)
        }
        return checksum[0] == decoded[32] && checksum[1] == decoded[33]
    }

    private fun decodeBase32(text: String): ByteArray? {
        val out = ByteArray(text.length * 5 / 8)
        var buffer = 0
        var bits = 0
        var index = 0
        for (char in text) {
            val value = ALPHABET.indexOf(char)
            if (value < 0) return null
            buffer = (buffer shl 5) or value
            bits += 5
            if (bits >= 8) {
                bits -= 8
                out[index++] = (buffer shr bits).toByte()
                buffer = buffer and ((1 shl bits) - 1)
            }
        }
        return out
    }
}
