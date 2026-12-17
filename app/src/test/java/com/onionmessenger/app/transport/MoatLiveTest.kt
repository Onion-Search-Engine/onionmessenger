package com.onionmessenger.app.transport

import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

/** Asks the real Moat through a real meek client, as the app does. Off unless -PliveMoat is given. */
class MoatLiveTest {
    @Test
    fun `fetches bridges through meek`() {
        val lyrebird = System.getProperty("liveMoat").orEmpty()
        assumeTrue(lyrebird.isNotEmpty())
        val state = Files.createTempDirectory("meek").toFile()
        val process = ProcessBuilder(lyrebird).apply {
            environment().putAll(
                mapOf(
                    "TOR_PT_MANAGED_TRANSPORT_VER" to "1",
                    "TOR_PT_CLIENT_TRANSPORTS" to "meek_lite",
                    "TOR_PT_STATE_LOCATION" to state.path,
                    "TOR_PT_EXIT_ON_STDIN_CLOSE" to "1",
                ),
            )
            redirectErrorStream(true)
        }.start()
        try {
            val port = process.inputStream.bufferedReader().lineSequence()
                .first { it.startsWith("CMETHOD meek_lite") }
                .split(" ")[3].substringAfterLast(':').toInt()
            val moat = Moat(port)
            val answer = moat.settings(Moat.TRANSPORTS)
            println("country=${answer.country} options=${answer.options.map { "${it.type}:${it.lines.size}" }}")
            val builtin = moat.builtin()
            println("builtin=${builtin.mapValues { it.value.size }}")
            assertTrue(builtin.getValue("obfs4").isNotEmpty())
        } finally {
            process.destroy()
            state.deleteRecursively()
        }
    }
}
