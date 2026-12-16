package com.onionmessenger.app.contacts

import java.security.MessageDigest

/** A small JPEG picture. It fits in one message, so it travels like any other. */
class Avatar(bytes: ByteArray) {
    private val value = bytes.copyOf()

    init {
        require(value.size in 3..MAX_BYTES) { "Invalid picture size" }
        require(value[0] == 0xFF.toByte() && value[1] == 0xD8.toByte()) { "Not a JPEG picture" }
    }

    val bytes: ByteArray get() = value.copyOf()

    /** Changes with the content. */
    val id: String by lazy {
        MessageDigest.getInstance("SHA-256").digest(value).joinToString("") { "%02x".format(it) }
    }

    override fun equals(other: Any?) = other is Avatar && value.contentEquals(other.value)
    override fun hashCode() = value.contentHashCode()

    companion object {
        /** In Base64 this stays below the largest message text. */
        const val MAX_BYTES = 12_000
    }
}
