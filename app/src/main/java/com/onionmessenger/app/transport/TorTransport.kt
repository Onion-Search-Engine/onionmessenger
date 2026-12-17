package com.onionmessenger.app.transport

import io.matthewnelson.kmp.tor.runtime.Action.Companion.startDaemonAsync
import io.matthewnelson.kmp.tor.runtime.Action.Companion.stopDaemonAsync
import io.matthewnelson.kmp.tor.runtime.RuntimeEvent
import io.matthewnelson.kmp.tor.runtime.TorRuntime
import io.matthewnelson.kmp.tor.runtime.TorState
import io.matthewnelson.kmp.tor.runtime.core.OnEvent
import io.matthewnelson.kmp.tor.runtime.core.config.TorOption
import io.matthewnelson.kmp.tor.runtime.core.net.IPSocketAddress
import io.matthewnelson.kmp.tor.runtime.core.net.Port.Companion.toPort
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.DataInputStream
import java.io.File
import java.io.IOException
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket

/**
 * Reaches peers through v3 onion services, using the tor daemon bundled by kmp-tor.
 *
 * Outgoing: SOCKS5 to the peer's .onion address. Incoming: our own onion service forwards to a
 * server socket bound to loopback only.
 *
 * Tor keeps the onion service's private key in [TorRuntime.Environment.workDirectory], which is
 * app-private storage but NOT wrapped by the Android Keystore.
 */
class TorTransport(
    private val environment: TorRuntime.Environment,
    private val scope: CoroutineScope,
    private val bridges: BridgeProvider = BridgeProvider.None,
    private val onError: (Throwable) -> Unit = {},
) : Transport {
    override val scheme = SCHEME

    private val _state = MutableStateFlow<TransportState>(TransportState.Stopped)
    override val state: StateFlow<TransportState> = _state.asStateFlow()

    private val serviceDirectory = serviceDirectory(environment)
    private val _localAddresses = MutableStateFlow(listOfNotNull(readHostname()))
    override val localAddresses: StateFlow<List<TransportAddress>> = _localAddresses.asStateFlow()

    private val lifecycle = Mutex()

    @Volatile private var handler: (suspend (Connection) -> Unit)? = null
    @Volatile private var server: ServerSocket? = null
    @Volatile private var activeBridges: ActiveBridges? = null
    @Volatile private var torState: TorState? = null
    @Volatile private var socks: IPSocketAddress? = null

    private val runtime: TorRuntime by lazy {
        TorRuntime.Builder(environment) {
            val executor = OnEvent.Executor.Immediate
            observerStatic(RuntimeEvent.STATE, executor) { torState = it; publishState() }
            observerStatic(RuntimeEvent.LISTENERS, executor) { socks = it.socks.firstOrNull(); publishState() }
            observerStatic(RuntimeEvent.ERROR, executor) { onError(it) }

            // Evaluated on every daemon start, so it always sees the current server port.
            config {
                activeBridges?.let { active ->
                    putRaw(TorOption.UseBridges, "1")
                    active.plugins.forEach { putRaw(TorOption.ClientTransportPlugin, it) }
                    active.lines.forEach { putRaw(TorOption.Bridge, it) }
                }
                TorOption.__SocksPort.configure { auto() }
                TorOption.HiddenServiceDir.tryConfigure {
                    directory(serviceDirectory)
                    version(3)
                    port(virtual = ONION_PORT.toPort()) {
                        target(port = checkNotNull(server).localPort.toPort())
                    }
                }
            }
        }
    }

    override fun isValid(address: TransportAddress) =
        address.scheme == SCHEME && OnionV3.isValid(address.value)

    override fun listen(handler: suspend (Connection) -> Unit) {
        this.handler = handler
    }

    override suspend fun start() = lifecycle.withLock {
        if (torState?.daemon?.isOn == true) return@withLock
        _state.value = TransportState.Starting(0)
        try {
            withContext(Dispatchers.IO) {
                if (server == null) server = openServer()
                // Throws if bridges are wanted but unusable: never fall back to a direct connection.
                activeBridges = bridges.open()
                runtime.startDaemonAsync()
                val address = readHostname() ?: throw IOException("Tor did not create an onion service")
                _localAddresses.value = listOf(address)
            }
            publishState()
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            onError(e)
            _state.value = TransportState.Failed(e.message ?: e.javaClass.simpleName)
        }
    }

    override suspend fun stop() = lifecycle.withLock {
        if (server == null) return@withLock
        runtime.stopDaemonAsync()
        bridges.close()
        server?.close()
        server = null
        _state.value = TransportState.Stopped
    }

    /** Tor's SOCKS port, while it runs. */
    fun socksAddress(): InetSocketAddress? = socks?.let { InetSocketAddress(it.address.value, it.port.value) }

    override suspend fun dial(address: TransportAddress): Connection {
        require(isValid(address)) { "Not a v3 onion address" }
        val proxy = socks ?: throw IOException("Tor is not ready")
        val socket = Socket()
        try {
            closingOnTimeout(socket, DIAL_TIMEOUT) {
                socket.connect(InetSocketAddress(proxy.address.value, proxy.port.value))
                socksConnect(socket, address.value, ONION_PORT)
            }
        } catch (e: Throwable) {
            socket.close()
            throw e
        }
        return SocketConnection(socket)
    }

    private fun publishState() {
        val current = torState ?: return
        val daemon = current.daemon
        _state.value = when {
            daemon.isOff || daemon.isStopping -> TransportState.Stopped
            daemon.isOn && current.network.isDisabled -> TransportState.NoNetwork
            daemon.isBootstrapped && socks != null -> TransportState.Ready
            else -> TransportState.Starting(daemon.bootstrap.toInt())
        }
    }

    private fun readHostname(): TransportAddress? = File(serviceDirectory, "hostname")
        .takeIf { it.isFile }
        ?.let { TransportAddress(SCHEME, it.readText().trim()) }
        ?.takeIf(::isValid)

    private fun openServer(): ServerSocket {
        val socket = ServerSocket(0, BACKLOG, InetAddress.getByName("127.0.0.1"))
        scope.acceptConnections(
            isOpen = { !socket.isClosed },
            accept = { SocketConnection(socket.accept()) },
            handle = { handler?.invoke(it) },
            onError = onError,
        )
        return socket
    }

    companion object {
        const val SCHEME = "tor"

        /** Holds the private key behind our onion address. Tor writes it on its first start. */
        fun serviceDirectory(environment: TorRuntime.Environment) = File(environment.workDirectory, "onion-service")

        /** The port peers dial on the onion address. Part of the protocol. */
        const val ONION_PORT = 9876
        private const val DIAL_TIMEOUT = 90_000L
        private const val BACKLOG = 16

        /**
         * Minimal SOCKS5 CONNECT (RFC 1928) that always sends the host NAME. java.net's proxy
         * support may resolve names locally, which would leak onion addresses to DNS.
         */
        internal fun socksConnect(socket: Socket, host: String, port: Int) {
            val input = DataInputStream(socket.getInputStream())
            val output = socket.getOutputStream()
            output.write(byteArrayOf(5, 1, 0)) // version, one method, "no authentication"
            if (input.readUnsignedByte() != 5 || input.readUnsignedByte() != 0) {
                throw IOException("SOCKS handshake refused")
            }
            socksRequest(socket, host, port)
        }

        /** The CONNECT request of SOCKS5, once the handshake is done. */
        internal fun socksRequest(socket: Socket, host: String, port: Int) {
            val input = DataInputStream(socket.getInputStream())
            val output = socket.getOutputStream()
            val name = host.toByteArray(Charsets.US_ASCII)
            output.write(
                byteArrayOf(5, 1, 0, 3, name.size.toByte()) + name +
                    byteArrayOf((port shr 8).toByte(), port.toByte()),
            )
            input.readUnsignedByte() // version
            val reply = input.readUnsignedByte()
            if (reply != 0) throw IOException("SOCKS connect failed with code $reply")
            input.readUnsignedByte() // reserved
            val boundAddressSize = when (input.readUnsignedByte()) {
                1 -> 4
                3 -> input.readUnsignedByte()
                4 -> 16
                else -> throw IOException("Invalid SOCKS reply")
            }
            input.readFully(ByteArray(boundAddressSize + 2))
        }
    }
}
