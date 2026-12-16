package com.onionmessenger.app.transport

import com.onionmessenger.app.crypto.Fingerprint
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * What a device broadcasts to be found nearby: a random salt and a tag computed from the salt and
 * the owner's fingerprint. Contacts, who know the fingerprint, recognise it. To everyone else it is
 * noise that changes with every new salt, so it cannot be used to follow a device around.
 */
class Beacon(val salt: ByteArray, val tag: ByteArray) {
    init {
        require(salt.size == SALT_SIZE && tag.size == TAG_SIZE) { "Invalid beacon" }
    }

    fun matches(fingerprint: Fingerprint) = MessageDigest.isEqual(tag, tagFor(fingerprint, salt))

    companion object {
        // Together with a 2-byte port these fill a Bluetooth LE scan response exactly.
        const val SALT_SIZE = 4
        const val TAG_SIZE = 7
        private val DOMAIN = "OnionMessenger/v1/beacon".toByteArray()

        fun create(fingerprint: Fingerprint): Beacon {
            val salt = ByteArray(SALT_SIZE).also(SecureRandom()::nextBytes)
            return Beacon(salt, tagFor(fingerprint, salt))
        }

        private fun tagFor(fingerprint: Fingerprint, salt: ByteArray) = Mac.getInstance("HmacSHA256").run {
            init(SecretKeySpec(fingerprint.bytes, algorithm))
            update(DOMAIN)
            doFinal(salt).copyOf(TAG_SIZE)
        }
    }
}

/** A device seen nearby. [beacon] tells contacts apart; [address] is only valid for a short time. */
class NearbyPeer(val beacon: Beacon, val address: TransportAddress)
