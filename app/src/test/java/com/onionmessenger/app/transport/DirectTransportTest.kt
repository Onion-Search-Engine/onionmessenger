package com.onionmessenger.app.transport

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.net.InetAddress
import java.net.ServerSocket

class DirectTransportTest {
    @Test
    fun `addresses are parsed strictly`() {
        assertEquals("example.org" to 443, DirectTransport.parse("example.org:443"))
        assertEquals("203.0.113.7" to 1, DirectTransport.parse("203.0.113.7:1"))
        assertEquals("2001:db8::1" to 65535, DirectTransport.parse(DirectTransport.format("2001:db8::1", 65535)))
        for (bad in listOf("", "host", "host:0", "host:65536", ":80", "2001:db8::1:80", "[host]:80", "a b:80", "-a:80", "a..b:80")) {
            assertNull(bad, DirectTransport.parse(bad))
        }
    }

    @Test
    fun `only public addresses count as reachable`() {
        fun public(text: String) = DirectTransport.isPublic(InetAddress.getByName(text))
        for (ok in listOf("8.8.8.8", "2001:4860:4860::8888")) assertTrue(ok, public(ok))
        for (bad in listOf(
            "127.0.0.1", "10.0.0.1", "192.168.1.1", "172.16.0.1", "169.254.1.1", "100.64.0.1", "0.0.0.0",
            "224.0.0.1", "255.255.255.255", "::1", "fe80::1", "fc00::1", "::ffff:192.168.1.1",
        )) assertFalse(bad, public(bad))
    }

    @Test
    fun `connects, and refuses to be pointed at private machines`() = runBlocking<Unit> {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val port = ServerSocket(0).use { it.localPort }
        val server = DirectTransport(scope, { DirectTransport.Endpoint("127.0.0.1", port) }, publicOnly = false)
        server.listen { it.output.write(it.input.read() + 1) }
        server.start()
        val address = server.localAddresses.value.single()
        assertEquals("ip:127.0.0.1:$port", address.toString())
        server.dial(address).use {
            it.output.write(41)
            assertEquals(42, it.input.read())
        }
        val strict = DirectTransport(scope, { DirectTransport.Endpoint("", 0) })
        assertThrows(IOException::class.java) { runBlocking { strict.dial(address) } }
        server.stop()
        scope.cancel()
    }
}
