package com.onionmessenger.app.contacts

import com.onionmessenger.app.crypto.Fingerprint
import com.onionmessenger.app.transport.TransportAddress
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.security.MessageDigest
import java.util.Base64

/**
 * What a user shares, as a QR code or as text, to be added as a contact.
 *
 * Text form: `onionmsg:` + base64url of
 * ```
 * version (1) | name (u8 length) | address count (u8) | addresses as "scheme:value" (u16 length each)
 * | key fingerprint (32) | [invitation (16), in version 2] | checksum (4)
 * ```
 * The keys themselves are too big for a comfortable QR code. They are downloaded on first contact
 * and checked against the fingerprint. The checksum only catches copying mistakes. A code without
 * addresses still works nearby, where contacts are recognised by fingerprint.
 *
 * @property invite lets one request past the owner's limits. Base64url.
 */
data class ContactCode(
    val name: String,
    val addresses: List<TransportAddress>,
    val fingerprint: Fingerprint,
    val invite: String? = null,
) {
    init {
        require(isValidName(name)) { "Invalid contact name" }
        require(addresses.size <= MAX_ADDRESSES) { "Invalid number of addresses" }
        require(invite == null || isValidInvite(invite)) { "Invalid invitation" }
    }

    fun encode(): String {
        val body = ByteArrayOutputStream()
        DataOutputStream(body).run {
            writeByte(if (invite == null) VERSION else VERSION_WITH_INVITE)
            val nameBytes = name.toByteArray()
            writeByte(nameBytes.size)
            write(nameBytes)
            writeByte(addresses.size)
            for (address in addresses) {
                val bytes = address.toString().toByteArray()
                writeShort(bytes.size)
                write(bytes)
            }
            write(fingerprint.bytes)
            if (invite != null) write(Base64.getUrlDecoder().decode(invite))
        }
        val bytes = body.toByteArray()
        return PREFIX + Base64.getUrlEncoder().withoutPadding().encodeToString(bytes + checksum(bytes))
    }

    companion object {
        const val PREFIX = "onionmsg:"
        const val VERSION = 1
        const val VERSION_WITH_INVITE = 2
        const val INVITE_SIZE = 16
        const val MAX_NAME_BYTES = 64
        const val MAX_ADDRESSES = 8
        private const val MAX_TEXT = 8192
        private const val CHECKSUM_SIZE = 4

        /** Control and formatting characters could disguise one name as another. */
        fun isValidName(name: String) = name.isNotBlank() && name == name.trim() &&
            name.toByteArray().size <= MAX_NAME_BYTES &&
            name.none { it.isISOControl() || it.category == CharCategory.FORMAT }

        /** Accepts one spelling only, so that equal invitations are equal texts. */
        fun isValidInvite(invite: String): Boolean = try {
            val bytes = Base64.getUrlDecoder().decode(invite)
            bytes.size == INVITE_SIZE && Base64.getUrlEncoder().withoutPadding().encodeToString(bytes) == invite
        } catch (_: IllegalArgumentException) {
            false
        }

        /** @throws IllegalArgumentException if [text] is not a valid contact code. */
        fun parse(text: String): ContactCode {
            // Messaging apps and mail clients like to insert line breaks.
            val compact = text.filterNot { it.isWhitespace() }
            require(compact.length <= MAX_TEXT && compact.startsWith(PREFIX)) { "Not a contact code" }
            val bytes = Base64.getUrlDecoder().decode(compact.removePrefix(PREFIX))
            require(bytes.size > CHECKSUM_SIZE) { "Contact code too short" }
            val body = bytes.copyOfRange(0, bytes.size - CHECKSUM_SIZE)
            require(checksum(body).contentEquals(bytes.copyOfRange(body.size, bytes.size))) {
                "Contact code is damaged"
            }
            val input = DataInputStream(ByteArrayInputStream(body))
            fun read(size: Int): ByteArray {
                require(size <= input.available()) { "Contact code is truncated" }
                return ByteArray(size).also(input::readFully)
            }
            fun u8() = read(1)[0].toInt() and 0xff
            val version = u8()
            require(version == VERSION || version == VERSION_WITH_INVITE) { "Unsupported contact code version" }
            val name = read(u8()).decodeToString(throwOnInvalidSequence = true)
            val addresses = List(u8()) {
                TransportAddress.parse(read((u8() shl 8) or u8()).decodeToString())
            }
            val fingerprint = Fingerprint(read(Fingerprint.SIZE))
            val invite = if (version == VERSION) null else Base64.getUrlEncoder().withoutPadding().encodeToString(read(INVITE_SIZE))
            require(input.available() == 0) { "Trailing data in contact code" }
            return ContactCode(name, addresses, fingerprint, invite)
        }

        private fun checksum(body: ByteArray) =
            MessageDigest.getInstance("SHA-256").digest(body).copyOf(CHECKSUM_SIZE)
    }
}
