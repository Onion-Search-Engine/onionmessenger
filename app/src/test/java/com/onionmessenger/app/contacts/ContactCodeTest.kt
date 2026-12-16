package com.onionmessenger.app.contacts

import com.onionmessenger.app.crypto.Identity
import com.onionmessenger.app.transport.TransportAddress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class ContactCodeTest {
    private val tor = TransportAddress("tor", "duckduckgogg42xjoc72x3sjasowoarfbgcmvfimaftt6twagswzczad.onion")
    private val code = ContactCode("Zoë 🧅", listOf(tor), Identity.generate().fingerprint)

    @Test
    fun `round trip`() = assertEquals(code, ContactCode.parse(code.encode()))

    @Test
    fun `addresses of transports we do not know yet are kept`() {
        val future = code.copy(addresses = listOf(TransportAddress("i2p", "example.b32.i2p"), tor))
        assertEquals(future, ContactCode.parse(future.encode()))
    }

    @Test
    fun `line breaks added while sharing are ignored`() =
        assertEquals(code, ContactCode.parse(code.encode().chunked(40).joinToString("\r\n", " ", "\n")))

    @Test
    fun `damaged codes are rejected`() {
        val text = code.encode()
        val start = ContactCode.PREFIX.length
        for (index in start until text.length - 1) {
            val replacement = if (text[index] == 'A') 'B' else 'A'
            assertThrows("char $index", IllegalArgumentException::class.java) {
                ContactCode.parse(text.replaceRange(index, index + 1, replacement.toString()))
            }
        }
        for (bad in listOf("", "hello", ContactCode.PREFIX, text.dropLast(5), "$text!!", text.drop(1))) {
            assertThrows(bad, IllegalArgumentException::class.java) { ContactCode.parse(bad) }
        }
    }

    @Test
    fun `deceptive names are rejected`() {
        for (name in listOf("", " ", " Bob", "Bob\n", "Bob‮evil", "Bob​", "x".repeat(65))) {
            assertFalse(name, ContactCode.isValidName(name))
        }
        assertTrue(ContactCode.isValidName("x".repeat(64)))
    }

    @Test
    fun `a full size code fits comfortably in a QR code`() =
        assertTrue(code.copy(name = "x".repeat(64)).encode().length < 300)
}
