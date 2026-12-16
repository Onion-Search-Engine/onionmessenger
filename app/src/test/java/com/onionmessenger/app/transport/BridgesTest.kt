package com.onionmessenger.app.transport

import io.matthewnelson.kmp.tor.runtime.core.config.TorConfig
import io.matthewnelson.kmp.tor.runtime.core.config.TorOption
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class BridgesTest {
    private val fingerprint = "0123456789ABCDEF0123456789ABCDEF01234567"

    @Test
    fun `parses the published formats`() {
        assertNull(BridgeLine.parse("192.0.2.1:443 $fingerprint").transport)
        assertEquals("obfs4", BridgeLine.parse(" Bridge obfs4 192.0.2.1:443 $fingerprint cert=ab+/= iat-mode=0 ").transport)
        assertEquals("webtunnel", BridgeLine.parse("webtunnel [2001:db8::1]:443 $fingerprint url=https://example.org/x").transport)
        assertEquals(2, BridgeLine.parseAll("192.0.2.1:1\n\n192.0.2.2:2\n").size)
    }

    @Test
    fun `rejects anything else`() {
        for (bad in listOf(
            "", "hello", "obfs4", "obfs9 192.0.2.1:443", "obfs4 example.org:443",
            "192.0.2.1:443 $fingerprint junk", "192.0.2.1:443\u0000SocksPort",
        )) assertThrows(bad, IllegalArgumentException::class.java) { BridgeLine.parse(bad) }
    }

    @Test
    fun `raw options reach the tor configuration`() {
        val config = TorConfig.Builder {
            putRaw(TorOption.UseBridges, "1")
            putRaw(TorOption.ClientTransportPlugin, "obfs4 socks5 127.0.0.1:1234")
            putRaw(TorOption.Bridge, "obfs4 192.0.2.1:443 $fingerprint cert=x")
            putRaw(TorOption.Bridge, "obfs4 192.0.2.2:443 $fingerprint cert=y")
        }
        assertEquals(
            setOf(
                "UseBridges 1",
                "ClientTransportPlugin obfs4 socks5 127.0.0.1:1234",
                "Bridge obfs4 192.0.2.1:443 $fingerprint cert=x",
                "Bridge obfs4 192.0.2.2:443 $fingerprint cert=y",
            ),
            config.settings.flatMap { it.items }.map { it.toString() }.toSet(),
        )
    }
}
