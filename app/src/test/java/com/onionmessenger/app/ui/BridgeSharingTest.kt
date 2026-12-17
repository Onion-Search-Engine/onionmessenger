package com.onionmessenger.app.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BridgeSharingTest {
    private val obfs4 = "obfs4 203.0.113.5:443 0123456789ABCDEF0123456789ABCDEF01234567 cert=abc iat-mode=0"
    private val webtunnel = "webtunnel [2001:db8::1]:443 0123456789ABCDEF0123456789ABCDEF01234567 url=https://example.com/path ver=0.0.1"

    @Test
    fun `a message of bridge lines is recognised`() {
        assertEquals("$obfs4\n$webtunnel", bridgesIn("  $obfs4\n\nBridge $webtunnel  \n"))
    }

    @Test
    fun `ordinary messages are not`() {
        assertNull(bridgesIn("See you at 203.0.113.5:443 tomorrow"))
        assertNull(bridgesIn("$obfs4\nand some words"))
        assertNull(bridgesIn(""))
        assertNull(bridgesIn(List(11) { obfs4 }.joinToString("\n")))
    }
}
