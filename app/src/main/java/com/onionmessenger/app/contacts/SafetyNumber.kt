package com.onionmessenger.app.contacts

import com.onionmessenger.app.crypto.Fingerprint
import java.math.BigInteger
import java.security.MessageDigest

/**
 * A number that two people see alike on both phones, if nobody has come between them: 60 digits from
 * a SHA-512 hash over both key fingerprints, the smaller one first.
 */
object SafetyNumber {
    private val DOMAIN = "OnionMessenger/v1/safety-number".toByteArray()
    private const val GROUPS = 12
    private const val BYTES_PER_GROUP = 5

    /** Twelve groups of five digits. */
    fun of(one: Fingerprint, other: Fingerprint): List<String> {
        val digest = MessageDigest.getInstance("SHA-512").apply {
            update(DOMAIN)
            listOf(one, other).sortedBy { it.hex }.forEach { update(it.bytes) }
        }.digest()
        return List(GROUPS) { group ->
            val bytes = digest.copyOfRange(group * BYTES_PER_GROUP, (group + 1) * BYTES_PER_GROUP)
            "%05d".format(java.util.Locale.ROOT, BigInteger(1, bytes).mod(BigInteger.valueOf(100_000)).toInt())
        }
    }
}
