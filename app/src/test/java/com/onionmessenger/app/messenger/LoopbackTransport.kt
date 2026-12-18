package com.onionmessenger.app.messenger

import com.onionmessenger.app.storage.Vault
import com.onionmessenger.app.transport.Connection
import com.onionmessenger.app.transport.NearbyPeer
import com.onionmessenger.app.transport.Transport
import com.onionmessenger.app.transport.TransportAddress
import com.onionmessenger.app.transport.TransportState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket

/** A second [Transport] implementation, over loopback TCP, which the messenger cannot tell from Tor. */
class LoopbackTransport(
    private val scope: CoroutineScope,
    override val scheme: String = "loop",
    override val revealsLocation: Boolean = false,
) : Transport {
    private val loopback = InetAddress.getByName("127.0.0.1")
    private var server: ServerSocket? = null
    private val clients = java.util.concurrent.CopyOnWriteArrayList<Socket>()
    private val port = ServerSocket(0, 1, loopback).use { it.localPort }
    private lateinit var handler: suspend (Connection) -> Unit

    override val state = MutableStateFlow<TransportState>(TransportState.Stopped)
    override val localAddresses = MutableStateFlow(listOf(TransportAddress(scheme, "$port")))
    override val nearby = MutableStateFlow(emptyList<NearbyPeer>())

    override fun isValid(address: TransportAddress) = address.value.toIntOrNull() != null

    override fun listen(handler: suspend (Connection) -> Unit) {
        this.handler = handler
    }

    override suspend fun start() {
        val socket = withContext(Dispatchers.IO) {
            ServerSocket().apply {
                reuseAddress = true
                bind(java.net.InetSocketAddress(loopback, port))
            }
        }
        server = socket
        state.value = TransportState.Ready
        scope.launch(Dispatchers.IO) {
            while (true) {
                val client = try { socket.accept() } catch (_: IOException) { break }
                clients += client
                launch { runCatching { SocketConnection(client).use { handler(it) } } }
            }
        }
    }

    /** Nothing more gets through, and nobody is told: sending blocks, as it does once the network's buffers are full. */
    @Volatile var stuck = false

    /** Cuts the connections others have made to us, as when the network goes away. */
    fun interrupt() = clients.forEach { it.close() }

    override suspend fun stop() {
        server?.close()
        state.value = TransportState.Stopped
    }

    override suspend fun dial(address: TransportAddress): Connection = withContext(Dispatchers.IO) {
        SocketConnection(Socket(loopback, address.value.toInt()))
    }

    private inner class SocketConnection(private val socket: Socket) : Connection {
        override val input = socket.getInputStream()
        override val output: java.io.OutputStream = object : java.io.FilterOutputStream(socket.getOutputStream()) {
            override fun write(b: Int) = write(byteArrayOf(b.toByte()), 0, 1)
            override fun write(b: ByteArray, off: Int, len: Int) {
                while (stuck) {
                    if (socket.isClosed) throw IOException("Closed")
                    Thread.sleep(10)
                }
                out.write(b, off, len)
            }
        }
        override fun close() = socket.close()
    }
}

class MemoryVault : Vault {
    private val entries = mutableMapOf<String, ByteArray>()

    @Synchronized
    override fun read(name: String) = entries[name]?.copyOf()

    @Synchronized
    override fun write(name: String, data: ByteArray) {
        entries[name] = data.copyOf()
    }

    @Synchronized
    override fun delete(name: String) {
        entries.remove(name)
    }
}
