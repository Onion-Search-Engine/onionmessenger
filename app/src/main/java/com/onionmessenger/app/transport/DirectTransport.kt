package com.onionmessenger.app.transport

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.Inet4Address
import java.net.Inet6Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket

/**
 * Plain TCP over the internet. Contents stay encrypted, but both sides, and the networks in
 * between, see the two IP addresses. Off by default and allowed contact by contact.
 *
 * Works only if at least one side can be reached from outside: a public IPv6 or IPv4 address, or a
 * router that forwards the port. No outside server is asked for our address.
 */
class DirectTransport(
    private val scope: CoroutineScope,
    private val settings: () -> Endpoint,
    private val publicOnly: Boolean = true,
    private val onError: (Throwable) -> Unit = {},
) : Transport {
    /** @property host public name or address, for users behind a router; blank to detect it. */
    class Endpoint(val host: String, val port: Int)

    override val scheme = SCHEME
    override val revealsLocation = true
    private val _state = MutableStateFlow<TransportState>(TransportState.Stopped)
    override val state: StateFlow<TransportState> = _state.asStateFlow()
    private val _localAddresses = MutableStateFlow(emptyList<TransportAddress>())
    override val localAddresses: StateFlow<List<TransportAddress>> = _localAddresses.asStateFlow()

    private val lifecycle = Mutex()
    private var server: ServerSocket? = null

    @Volatile private var handler: (suspend (Connection) -> Unit)? = null

    override fun listen(handler: suspend (Connection) -> Unit) {
        this.handler = handler
    }

    override fun isValid(address: TransportAddress) = address.scheme == SCHEME && parse(address.value) != null

    override suspend fun start() = lifecycle.withLock {
        if (server != null) return@withLock
        withContext(Dispatchers.IO) {
            try {
                val socket = ServerSocket().apply {
                    reuseAddress = true
                    bind(InetSocketAddress(settings().port))
                }
                server = socket
                scope.acceptConnections(
                    isOpen = { !socket.isClosed },
                    accept = { SocketConnection(socket.accept()) },
                    handle = { handler?.invoke(it) },
                    onError = onError,
                )
                _state.value = TransportState.Ready
                refreshAddresses()
            } catch (e: IOException) {
                _state.value = TransportState.Failed(e.message ?: e.javaClass.simpleName)
            }
        }
    }

    override suspend fun stop() = lifecycle.withLock {
        server?.close()
        server = null
        _localAddresses.value = emptyList()
        _state.value = TransportState.Stopped
    }

    /** Call when the device changes network. */
    fun refreshAddresses() {
        val current = server ?: return
        val configured = settings().host.trim()
        val hosts = if (configured.isNotEmpty()) listOf(configured) else detectPublicAddresses()
        _localAddresses.value = hosts.map { TransportAddress(SCHEME, format(it, current.localPort)) }.filter(::isValid)
    }

    override suspend fun dial(address: TransportAddress): Connection = withContext(Dispatchers.IO) {
        val (host, port) = parse(address.value) ?: throw IOException("Invalid address")
        val target = InetAddress.getByName(host)
        // A contact must not be able to point us at machines inside our own network.
        if (publicOnly && !isPublic(target)) throw IOException("Not a public address")
        val socket = Socket()
        try {
            closingOnTimeout(socket, DIAL_TIMEOUT) { socket.connect(InetSocketAddress(target, port)) }
        } catch (e: Throwable) {
            socket.close()
            throw e
        }
        SocketConnection(socket)
    }

    private fun detectPublicAddresses(): List<String> = try {
        NetworkInterface.getNetworkInterfaces().asSequence()
            .filter { it.isUp && !it.isLoopback }
            .flatMap { it.inetAddresses.asSequence() }
            .filter(::isPublic)
            .mapNotNull { it.hostAddress?.substringBefore('%') }
            .distinct().take(MAX_ADDRESSES).toList()
    } catch (_: IOException) {
        emptyList()
    }

    companion object {
        const val SCHEME = "ip"
        private const val DIAL_TIMEOUT = 15_000L
        private const val MAX_ADDRESSES = 3
        private val HOST_NAME = Regex("(?=.{1,253}$)[A-Za-z0-9]([A-Za-z0-9-]*[A-Za-z0-9])?(\\.[A-Za-z0-9]([A-Za-z0-9-]*[A-Za-z0-9])?)*")
        private val IPV6 = Regex("[0-9A-Fa-f:.]*:[0-9A-Fa-f:.]*")

        internal fun format(host: String, port: Int) = if (':' in host) "[$host]:$port" else "$host:$port"

        /** Splits `host:port` or `[ipv6]:port`; null if malformed. */
        internal fun parse(value: String): Pair<String, Int>? {
            val port = value.substringAfterLast(':', "").toIntOrNull()?.takeIf { it in 1..65535 } ?: return null
            val host = value.substringBeforeLast(':')
            return when {
                host.startsWith("[") && host.endsWith("]") ->
                    host.substring(1, host.length - 1).takeIf(IPV6::matches)?.let { it to port }
                HOST_NAME.matches(host) -> host to port
                else -> null
            }
        }

        internal fun isPublic(address: InetAddress): Boolean {
            if (address.isAnyLocalAddress || address.isLoopbackAddress || address.isLinkLocalAddress ||
                address.isSiteLocalAddress || address.isMulticastAddress
            ) return false
            val bytes = address.address.map { it.toInt() and 0xff }
            return when (address) {
                // Shared carrier space (100.64/10), benchmarking and reserved ranges.
                is Inet4Address -> !(bytes[0] == 100 && bytes[1] in 64..127) && bytes[0] != 0 && bytes[0] < 224 &&
                    !(bytes[0] == 198 && bytes[1] in 18..19)
                // Global unicast is 2000::/3; this excludes private fc00::/7.
                is Inet6Address -> bytes[0] and 0xe0 == 0x20
                else -> false
            }
        }
    }
}
