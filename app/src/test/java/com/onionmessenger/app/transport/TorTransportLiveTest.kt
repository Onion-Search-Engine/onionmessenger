package com.onionmessenger.app.transport

import io.matthewnelson.kmp.tor.resource.exec.tor.ResourceLoaderTorExec
import io.matthewnelson.kmp.tor.runtime.TorRuntime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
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
import java.io.IOException

/**
 * Publishes two onion services and connects one to the other through the REAL Tor network. Needs
 * internet access and a few minutes, so it only runs with `./gradlew test -PliveTor=true`.
 */
class TorTransportLiveTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun `bytes travel between two onion services`() = runBlocking<Unit> {
        assumeTrue(System.getProperty("liveTor") == "true")
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val (alice, bob) = listOf("alice", "bob").map { name ->
            val environment = TorRuntime.Environment.Builder(
                folder.newFolder(name, "work"),
                folder.newFolder(name, "cache"),
                ResourceLoaderTorExec::getOrCreate,
            )
            TorTransport(environment, scope, onError = { println("$name: $it") })
        }
        bob.listen { connection ->
            val bytes = ByteArray(4).also(DataInputStream(connection.input)::readFully)
            connection.output.write(bytes.reversedArray())
            connection.output.flush()
        }
        try {
            listOf(alice, bob).map { async { it.start() } }.awaitAll()
            withTimeout(180_000) {
                listOf(alice, bob).forEach { transport ->
                    val state = transport.state.first { it is TransportState.Ready || it is TransportState.Failed }
                    assertEquals(TransportState.Ready, state)
                }
            }
            val address = bob.localAddresses.value.single()
            // The service descriptor takes a while to spread.
            val connection = withTimeout(240_000) {
                var open: Connection? = null
                while (open == null) {
                    open = try {
                        alice.dial(address)
                    } catch (e: IOException) {
                        println("dial: ${e.message}")
                        delay(5_000)
                        null
                    }
                }
                open
            }
            connection.use {
                it.output.write(byteArrayOf(1, 2, 3, 4))
                it.output.flush()
                val reply = ByteArray(4).also(DataInputStream(it.input)::readFully)
                assertArrayEquals(byteArrayOf(4, 3, 2, 1), reply)
            }
        } finally {
            alice.stop()
            bob.stop()
            scope.cancel()
        }
    }
}
