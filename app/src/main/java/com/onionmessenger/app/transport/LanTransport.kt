package com.onionmessenger.app.transport

import android.content.Context
import android.net.ConnectivityManager
import android.net.LinkProperties
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import kotlin.coroutines.resume

/**
 * Finds and reaches contacts on the same Wi-Fi network, with no internet needed. Devices announce a
 * [Beacon] through DNS service discovery. Others on the network can see that the app is running and
 * which devices connect to each other, but not whose they are.
 */
class LanTransport(
    context: Context,
    private val scope: CoroutineScope,
    private val createBeacon: () -> Beacon,
    private val onError: (Throwable) -> Unit = {},
) : Transport {
    override val scheme = "lan"
    private val _state = MutableStateFlow<TransportState>(TransportState.Stopped)
    override val state: StateFlow<TransportState> = _state.asStateFlow()

    // Local addresses change all the time, so contacts find us by beacon instead.
    override val localAddresses: StateFlow<List<TransportAddress>> = MutableStateFlow(emptyList())
    private val _nearby = MutableStateFlow(emptyList<NearbyPeer>())
    override val nearby: StateFlow<List<NearbyPeer>> = _nearby.asStateFlow()

    private val connectivity = context.getSystemService(ConnectivityManager::class.java)
    private val discovery = context.getSystemService(NsdManager::class.java)
    private val peers = MutableStateFlow(emptyMap<String, NearbyPeer>())

    @Volatile private var handler: (suspend (Connection) -> Unit)? = null
    @Volatile private var session: Session? = null
    private var networkCallback: ConnectivityManager.NetworkCallback? = null

    override fun listen(handler: suspend (Connection) -> Unit) {
        this.handler = handler
    }

    override fun isValid(address: TransportAddress) =
        address.scheme == scheme && DirectTransport.parse(address.value) != null

    @Synchronized
    private fun beginWatching() {
        if (networkCallback != null) return
        _state.value = TransportState.NoNetwork
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onLinkPropertiesChanged(network: Network, properties: LinkProperties) =
                onNetwork(network, properties.linkAddresses.map { it.address }.firstOrNull { it is Inet4Address })

            override fun onLost(network: Network) {
                if (session?.network == network) onNetwork(network, null)
            }
        }
        networkCallback = callback
        connectivity.registerNetworkCallback(
            NetworkRequest.Builder()
                .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
                .removeCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build(),
            callback,
        )
    }

    override suspend fun start() = withContext(Dispatchers.IO) { beginWatching() }

    override suspend fun stop() = withContext(Dispatchers.IO) { endWatching() }

    @Synchronized
    private fun endWatching() {
        networkCallback?.let(connectivity::unregisterNetworkCallback)
        networkCallback = null
        session?.close()
        session = null
        _state.value = TransportState.Stopped
    }

    @Synchronized
    private fun onNetwork(network: Network, address: InetAddress?) {
        if (networkCallback == null) return
        if (address != null && session?.network == network && session?.address == address) return
        session?.close()
        session = null
        _state.value = if (address == null) {
            TransportState.NoNetwork
        } else {
            try {
                session = Session(network, address)
                TransportState.Ready
            } catch (e: IOException) {
                TransportState.Failed(e.message ?: e.javaClass.simpleName)
            }
        }
    }

    override suspend fun dial(address: TransportAddress): Connection = withContext(Dispatchers.IO) {
        val current = session ?: throw IOException("Not connected to Wi-Fi")
        val (host, port) = DirectTransport.parse(address.value) ?: throw IOException("Invalid address")
        val socket = Socket()
        try {
            // Stay on Wi-Fi even when mobile data or a VPN is the default route.
            current.network.bindSocket(socket)
            closingOnTimeout(socket, DIAL_TIMEOUT) { socket.connect(InetSocketAddress(host, port)) }
        } catch (e: Throwable) {
            socket.close()
            throw e
        }
        SocketConnection(socket)
    }

    /** Everything tied to one network: the listening socket, our announcement and the peers found. */
    private inner class Session(val network: Network, val address: InetAddress) {
        // Bound to the Wi-Fi address only, so it cannot be reached over mobile data.
        private val server = ServerSocket(0, BACKLOG, address)
        private val beacon = createBeacon()
        private val ownName = "om-" + beacon.salt.toHex()
        private val found = Channel<NsdServiceInfo>(Channel.UNLIMITED)
        private val jobs: List<Job>

        private val registration = object : NsdManager.RegistrationListener {
            override fun onServiceRegistered(info: NsdServiceInfo) = Unit
            override fun onServiceUnregistered(info: NsdServiceInfo) = Unit
            override fun onUnregistrationFailed(info: NsdServiceInfo, code: Int) = Unit
            override fun onRegistrationFailed(info: NsdServiceInfo, code: Int) =
                onError(IOException("Announcement failed: $code"))
        }

        private val browsing = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(type: String) = Unit
            override fun onDiscoveryStopped(type: String) = Unit
            override fun onStopDiscoveryFailed(type: String, code: Int) = Unit
            override fun onStartDiscoveryFailed(type: String, code: Int) = onError(IOException("Discovery failed: $code"))
            override fun onServiceFound(info: NsdServiceInfo) {
                if (info.serviceName != ownName) found.trySend(info)
            }
            override fun onServiceLost(info: NsdServiceInfo) = setPeer(info.serviceName, null)
        }

        init {
            val accepting = scope.acceptConnections(
                isOpen = { !server.isClosed },
                accept = { SocketConnection(server.accept()) },
                handle = { handler?.invoke(it) },
                onError = onError,
            )
            val info = NsdServiceInfo().apply {
                serviceName = ownName
                serviceType = SERVICE_TYPE
                port = server.localPort
                setAttribute(SALT, beacon.salt.toHex())
                setAttribute(TAG, beacon.tag.toHex())
            }
            discovery.registerService(info, NsdManager.PROTOCOL_DNS_SD, registration)
            discovery.discoverServices(SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, browsing)
            // Older Android versions can only look up one service at a time.
            val resolving = scope.launch { for (service in found) setPeer(service.serviceName, resolve(service)) }
            jobs = listOf(accepting, resolving)
        }

        private fun setPeer(name: String, peer: NearbyPeer?) {
            if (session !== this && peer != null) return
            peers.update { if (peer == null) it - name else it + (name to peer) }
            _nearby.value = peers.value.values.toList()
        }

        fun close() {
            server.close()
            jobs.forEach { it.cancel() }
            runCatching { discovery.unregisterService(registration) }
            runCatching { discovery.stopServiceDiscovery(browsing) }
            peers.value = emptyMap()
            _nearby.value = emptyList()
        }
    }

    @Suppress("DEPRECATION") // The replacement needs API 34.
    private suspend fun resolve(service: NsdServiceInfo): NearbyPeer? = withTimeoutOrNull(RESOLVE_TIMEOUT) {
        suspendCancellableCoroutine { continuation ->
            discovery.resolveService(service, object : NsdManager.ResolveListener {
                override fun onResolveFailed(info: NsdServiceInfo, code: Int) {
                    if (continuation.isActive) continuation.resume(null)
                }
                override fun onServiceResolved(info: NsdServiceInfo) {
                    if (continuation.isActive) continuation.resume(runCatching { toPeer(info) }.getOrNull())
                }
            })
        }
    }

    @Suppress("DEPRECATION")
    private fun toPeer(info: NsdServiceInfo): NearbyPeer? {
        // Anyone on the network can announce anything, so nothing here is trusted yet.
        val salt = info.attributes[SALT]?.decodeToString()?.fromHex() ?: return null
        val tag = info.attributes[TAG]?.decodeToString()?.fromHex() ?: return null
        val host = info.host?.hostAddress?.substringBefore('%') ?: return null
        return NearbyPeer(Beacon(salt, tag), TransportAddress(scheme, DirectTransport.format(host, info.port)))
    }

    private companion object {
        const val SERVICE_TYPE = "_onionmsg._tcp"
        const val SALT = "s"
        const val TAG = "t"
        const val BACKLOG = 16
        const val DIAL_TIMEOUT = 10_000L
        const val RESOLVE_TIMEOUT = 10_000L

        fun ByteArray.toHex() = joinToString("") { "%02x".format(it) }
        fun String.fromHex() = ByteArray(length / 2) { substring(it * 2, it * 2 + 2).toInt(16).toByte() }
    }
}
