package com.onionmessenger.app.transport

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.DataInputStream
import java.io.File

/**
 * Joins the REAL I2P network, calls its own address, stops, and does it again with the same
 * address. Needs internet access and several minutes, so it only runs with
 * `./gradlew test -PliveI2p=true`.
 */
class I2pTransportLiveTest {
    @get:Rule val folder = TemporaryFolder()

    @Test
    fun `an address can be reached, also after a restart`() = runBlocking<Unit> {
        assumeTrue(System.getProperty("liveI2p") == "true")
        // Calls to ourselves go through real tunnels instead of being refused.
        System.setProperty("i2cp.disableLoopback", "true")
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val keys = object : I2pKeyStore {
            private var key: ByteArray? = null
            override fun read() = key
            override fun write(key: ByteArray) { this.key = key }
        }
        // I2P takes over System.out.
        val out = System.out
        val transport = I2pTransport(
            folder.newFolder("i2p"), keys, scope,
            installCertificates = { File("src/main/assets/i2p/certificates").copyRecursively(File(it, "certificates"), overwrite = true) },
            onError = { out.println("i2p: $it") },
        )
        transport.listen { connection ->
            val bytes = ByteArray(4).also(DataInputStream(connection.input)::readFully)
            connection.output.write(bytes.reversedArray())
            connection.output.flush()
        }
        val addresses = List(2) {
            val begin = System.currentTimeMillis()
            transport.start()
            withTimeout(600_000) { transport.state.first { out.println("$it"); it is TransportState.Ready || it is TransportState.Failed } }
            assertEquals(TransportState.Ready, transport.state.value)
            out.println("ready after ${(System.currentTimeMillis() - begin) / 1000} s")
            val address = transport.localAddresses.value.single()
            transport.dial(address).use {
                it.output.write(byteArrayOf(1, 2, 3, 4))
                it.output.flush()
                assertArrayEquals(byteArrayOf(4, 3, 2, 1), ByteArray(4).also(DataInputStream(it.input)::readFully))
            }
            val stopping = System.currentTimeMillis()
            transport.stop()
            out.println("stopped after ${System.currentTimeMillis() - stopping} ms")
            address
        }
        assertEquals(addresses[0], addresses[1])
        scope.cancel()
    }
}
