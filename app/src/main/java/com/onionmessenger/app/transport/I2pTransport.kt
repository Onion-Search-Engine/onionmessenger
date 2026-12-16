package com.onionmessenger.app.transport

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import net.i2p.I2PException
import net.i2p.client.I2PClientFactory
import net.i2p.client.I2PSessionException
import net.i2p.client.streaming.I2PSocket
import net.i2p.client.streaming.I2PSocketManager
import net.i2p.client.streaming.I2PSocketManagerFactory
import net.i2p.crypto.SigType
import net.i2p.data.Base32
import net.i2p.data.Destination
import net.i2p.data.Hash
import net.i2p.router.CommSystemFacade
import net.i2p.router.Router
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.util.Properties

/** Keeps the private key behind our I2P address. */
interface I2pKeyStore {
    fun read(): ByteArray?
    fun write(key: ByteArray)
}

/**
 * Reaches peers through I2P, with a complete I2P router running inside the app.
 *
 * The router runs in hidden mode: it neither publishes this device's IP address in the network's
 * directory nor carries traffic for others. The routers it connects to still see the address, as
 * Tor's guard relays do. It listens for other routers, but offers no port through which other apps
 * could use it.
 *
 * @param directory the router's own files. None of them is tied to our address.
 * @param installCertificates puts the certificates that vouch for the first list of routers into
 *   `certificates` below the given directory.
 * @param stallTimeoutMillis how long the router may fail to connect, with a working network,
 *   before it is started afresh. Rarely, it gets stuck and does not recover by itself.
 */
class I2pTransport(
    private val directory: File,
    private val keys: I2pKeyStore,
    private val scope: CoroutineScope,
    private val installCertificates: (File) -> Unit,
    private val stallTimeoutMillis: Long = 300_000,
    private val onError: (Throwable) -> Unit = {},
) : Transport {
    override val scheme = SCHEME

    private val _state = MutableStateFlow<TransportState>(TransportState.Stopped)
    override val state: StateFlow<TransportState> = _state.asStateFlow()

    private val _localAddresses = MutableStateFlow(listOfNotNull(keys.read()?.let(::addressOf)))
    override val localAddresses: StateFlow<List<TransportAddress>> = _localAddresses.asStateFlow()

    private val lifecycle = Mutex()
    private var job: Job? = null

    @Volatile private var handler: (suspend (Connection) -> Unit)? = null
    @Volatile private var sockets: I2PSocketManager? = null

    /** Whether peers can find us: the session has tunnels and has published them. */
    @Volatile private var reachable = false

    override fun isValid(address: TransportAddress) = address.scheme == SCHEME && ADDRESS.matches(address.value)

    override fun listen(handler: suspend (Connection) -> Unit) {
        this.handler = handler
    }

    override suspend fun start() = lifecycle.withLock {
        if (job?.isActive == true) return@withLock
        _state.value = TransportState.Starting(0)
        job = scope.launch(Dispatchers.IO) { run() }
    }

    /** Returns once the router has shut down, which takes a few seconds. */
    override suspend fun stop() = lifecycle.withLock {
        val running = job ?: return@withLock
        running.cancelAndJoin()
        job = null
        _state.value = TransportState.Stopped
    }

    override suspend fun dial(address: TransportAddress): Connection = withContext(Dispatchers.IO) {
        require(isValid(address)) { "Not an I2P address" }
        val manager = sockets ?: throw IOException("I2P is not ready")
        try {
            val hash = Hash(Base32.decode(address.value.removeSuffix(SUFFIX)))
            val destination = manager.session.lookupDest(hash, LOOKUP_TIMEOUT) ?: throw IOException("Address not found")
            val options = manager.buildOptions().apply { connectTimeout = CONNECT_TIMEOUT }
            I2pConnection(manager.connect(destination, options))
        } catch (e: I2PException) {
            throw IOException("Cannot connect over I2P", e)
        }
    }

    private class StalledException : IOException("I2P does not connect")

    private suspend fun run() {
        try {
            installCertificates(directory)
            val key = keys.read() ?: createKey().also(keys::write)
            _localAddresses.value = listOf(addressOf(key))
            while (true) {
                try {
                    runRouter(key)
                } catch (e: StalledException) {
                    onError(e)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            onError(e)
            _state.value = TransportState.Failed(e.message ?: e.javaClass.simpleName)
        }
    }

    private suspend fun runRouter(key: ByteArray) {
        // Otherwise the router ends the whole app when it stops.
        val router = Router(null, routerOptions()).apply { killVMOnEnd = false }
        try {
            router.runRouter()
            val manager = I2PSocketManagerFactory.createDisconnectedManager(
                ByteArrayInputStream(key), null, 0, sessionOptions(),
            )
            sockets = manager
            while (!router.context.clientManager().isAlive) delay(READY_INTERVAL)
            stayConnected(router, manager)
        } finally {
            withContext(NonCancellable) {
                sockets?.let { runCatching { it.destroySocketManager() } }
                sockets = null
                runCatching { router.shutdown(Router.EXIT_HARD) }
            }
        }
    }

    private suspend fun stayConnected(router: Router, manager: I2PSocketManager): Unit = coroutineScope {
        launch {
            var stalledFor = 0L
            while (true) {
                val current = stateOf(router)
                _state.value = current
                if (current is TransportState.Starting) stalledFor += POLL_INTERVAL else stalledFor = 0
                if (stalledFor > stallTimeoutMillis) throw StalledException()
                delay(POLL_INTERVAL)
            }
        }
        var accepting = false
        while (true) {
            try {
                // Returns once there are tunnels through which we can be reached.
                runInterruptible { manager.session.connect() }
                if (!accepting) acceptFrom(manager)
                accepting = true
                reachable = true
                while (!manager.session.isClosed) delay(POLL_INTERVAL)
            } catch (e: I2PSessionException) {
                // Also thrown when interrupted, because we are being stopped.
                ensureActive()
                onError(e)
            } finally {
                reachable = false
            }
            delay(RETRY_DELAY)
        }
    }

    /** I2P does not measure its progress, so the percentages only tell the stages apart. */
    private fun stateOf(router: Router): TransportState {
        val network = router.context.commSystem()
        return when {
            network.status == CommSystemFacade.Status.DISCONNECTED -> TransportState.NoNetwork
            network.countActivePeers() == 0 -> TransportState.Starting(10)
            !reachable || router.context.tunnelManager().inboundClientTunnelCount == 0 -> TransportState.Starting(50)
            else -> TransportState.Ready
        }
    }

    private fun acceptFrom(manager: I2PSocketManager) {
        val server = manager.serverSocket
        scope.acceptConnections(
            isOpen = { !manager.isDestroyed },
            accept = {
                try {
                    I2pConnection(server.accept())
                } catch (e: I2PException) {
                    throw IOException("Not listening", e)
                }
            },
            handle = { handler?.invoke(it) },
            onError = onError,
        )
    }

    private fun routerOptions() = Properties().apply {
        setProperty("i2p.dir.base", directory.path)
        setProperty("i2p.dir.config", directory.path)
        setProperty("router.hiddenMode", "true")
        setProperty("router.isHidden", "true")
        // Take a new router identity when our IP address changes, so the two places are not linked.
        setProperty("i2np.laptopMode", "true")
        setProperty("i2np.upnp.enable", "false")
        setProperty("i2cp.disableInterface", "true")
        // The device keeps its own clock. This would ask public time servers.
        setProperty("time.disabled", "true")
    }

    private fun sessionOptions() = Properties().apply {
        // X25519 with ratchet. The other end of every connection is this app, so nothing older is needed.
        setProperty("i2cp.leaseSetEncType", "4")
        setProperty("inbound.length", "3")
        setProperty("outbound.length", "3")
        setProperty("inbound.quantity", "2")
        setProperty("outbound.quantity", "2")
    }

    private fun createKey(): ByteArray = ByteArrayOutputStream().also {
        I2PClientFactory.createClient().createDestination(it, SigType.EdDSA_SHA512_Ed25519)
    }.toByteArray()

    private fun addressOf(key: ByteArray) =
        TransportAddress(SCHEME, Destination.create(ByteArrayInputStream(key)).toBase32())

    private class I2pConnection(private val socket: I2PSocket) : Connection {
        override val input = socket.inputStream
        override val output = socket.outputStream
        override fun close() = socket.close()
    }

    companion object {
        const val SCHEME = "i2p"
        private const val SUFFIX = ".b32.i2p"
        private val ADDRESS = Regex("[a-z2-7]{52}\\.b32\\.i2p")
        private const val LOOKUP_TIMEOUT = 30_000L
        private const val CONNECT_TIMEOUT = 60_000L
        private const val READY_INTERVAL = 200L
        private const val POLL_INTERVAL = 2_000L
        private const val RETRY_DELAY = 5_000L
    }
}
