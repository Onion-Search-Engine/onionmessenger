package com.onionmessenger.app.storage

/**
 * Small named blobs, encrypted at rest by the implementation.
 *
 * [read] returns null only when nothing was ever written. Data that exists but cannot be decrypted
 * must throw, so that it is never mistaken for a fresh install and overwritten.
 */
interface Vault {
    fun read(name: String): ByteArray?
    fun write(name: String, data: ByteArray)

    /** Does nothing if there is no such entry. */
    fun delete(name: String)
}
