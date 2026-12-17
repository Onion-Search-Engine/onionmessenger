package com.onionmessenger.app

import android.app.Application
import android.content.ComponentName
import android.content.Intent
import android.net.ConnectivityManager
import android.net.LinkProperties
import android.net.Network
import android.util.Log
import com.onionmessenger.app.crypto.PasswordBox
import com.onionmessenger.app.files.FileStore
import com.onionmessenger.app.messenger.Backup
import com.onionmessenger.app.messenger.ConversationStore
import com.onionmessenger.app.messenger.Messenger
import com.onionmessenger.app.messenger.Profile
import com.onionmessenger.app.messenger.RequestStore
import com.onionmessenger.app.messenger.SessionStore
import com.onionmessenger.app.settings.SettingsStore
import com.onionmessenger.app.storage.KeystoreVault
import com.onionmessenger.app.transport.Beacon
import com.onionmessenger.app.transport.BluetoothTransport
import com.onionmessenger.app.transport.DirectTransport
import com.onionmessenger.app.transport.I2pKeyStore
import com.onionmessenger.app.transport.I2pTransport
import com.onionmessenger.app.transport.LanTransport
import com.onionmessenger.app.transport.AutoBridgesStore
import com.onionmessenger.app.transport.PluggableTransports
import com.onionmessenger.app.transport.StallWatch
import com.onionmessenger.app.transport.TorTransport
import com.onionmessenger.app.transport.Transport
import com.onionmessenger.app.transport.TransportState
import com.onionmessenger.app.transport.androidTorEnvironment
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.io.IOException
import kotlin.system.exitProcess

sealed interface AppState {
    data object Loading : AppState
    data object NeedsProfile : AppState
    data object StorageError : AppState
    class Running(
        val profile: Profile,
        val store: ConversationStore,
        val settings: SettingsStore,
        val messenger: Messenger,
        val transports: List<Transport>,
        val requests: RequestStore,
        /** Whether to begin with the explanation about running in the background. */
        val showBackgroundGuide: Boolean,
        /** True while Tor has been trying to connect for too long: it may be blocked. */
        val torStalled: StateFlow<Boolean>,
    ) : AppState
}

/** Owns everything that must outlive the activity: the messenger keeps working in the background. */
class OnionMessengerApp : Application() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val vault by lazy { KeystoreVault(File(filesDir, "vault")) }
    internal val files by lazy { FileStore(File(filesDir, "files")) }
    private val torEnvironment by lazy { androidTorEnvironment() }
    private val onionDirectory get() = TorTransport.serviceDirectory(torEnvironment)

    private val _state = MutableStateFlow<AppState>(AppState.Loading)
    val state: StateFlow<AppState> = _state.asStateFlow()

    /** Whether the user wants to be reachable. Each transport also has its own switch in settings. */
    private val _online = MutableStateFlow(false)
    val online: StateFlow<Boolean> = _online.asStateFlow()

    private val backgroundGuide by lazy { BackgroundGuide(vault) { BackgroundGuide.isExempt(this) } }

    private val notifier by lazy { MessageNotifier(this) }

    /** The chat on screen, or [MessageNotifier.ALL_CHATS]. New messages there need no notification. */
    val visibleChat = MutableStateFlow<String?>(null)

    /** The chat a tapped notification asks for. The screens reset it once they have opened it. */
    val requestedChat = MutableStateFlow<String?>(null)

    override fun onCreate() {
        super.onCreate()
        openStorage {
            finishImport()
            Profile.load(vault)
        }
    }

    fun createProfile(name: String) {
        _state.value = AppState.Loading
        openStorage { Profile.create(vault, name) }
    }

    /** The whole profile, encrypted with [password]. Takes a moment, on purpose. */
    suspend fun exportProfile(password: String, includeMessages: Boolean): ByteArray = withContext(Dispatchers.IO) {
        val running = state.value as AppState.Running
        PasswordBox.seal(password, Backup.create(vault, running.store, onionDirectory, includeMessages).encode())
    }

    /**
     * Takes over the profile in [file], replacing the current one if there is any.
     * Nothing is changed unless the file opens and is complete.
     */
    suspend fun importProfile(file: ByteArray, password: String) = withContext(Dispatchers.IO) {
        val backup = PasswordBox.open(password, file)
        Backup.decode(backup)
        val running = state.value as? AppState.Running
        // One encrypted entry first, unpacked afterwards: a crash in between loses nothing.
        vault.write(IMPORT_ENTRY, backup)
        if (running == null) {
            _state.value = AppState.Loading
            openStorage {
                finishImport()
                Profile.load(vault)
            }
        } else {
            disconnect()
            withTimeoutOrNull(STOP_TIMEOUT) {
                running.transports.forEach { transport -> transport.state.first { it == TransportState.Stopped } }
            }
            restart()
        }
    }

    private fun finishImport() {
        val backup = vault.read(IMPORT_ENTRY) ?: return
        Backup.decode(backup).restore(vault, onionDirectory)
        vault.delete(IMPORT_ENTRY)
    }

    /** The old profile lives on in many running parts. A new process is the sure way to drop it. */
    private fun restart(): Nothing {
        val activity = ComponentName(this, MainActivity::class.java)
        startActivity(Intent.makeRestartActivityTask(activity))
        exitProcess(0)
    }

    fun backgroundGuideShown() {
        scope.launch(Dispatchers.IO) { backgroundGuide.markShown() }
    }

    /** Call with the app on screen, as Android requires to start a foreground service. */
    fun connect() = ConnectionService.start(this)

    internal fun goOnline() {
        _online.value = true
    }

    fun disconnect() {
        _online.value = false
        ConnectionService.stop(this)
    }

    private fun openStorage(profile: () -> Profile?) {
        scope.launch(Dispatchers.IO) {
            _state.value = try {
                profile()?.let(::run) ?: AppState.NeedsProfile
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Cannot open storage", e)
                AppState.StorageError
            }
        }
    }

    private fun run(profile: Profile): AppState.Running {
        val store = ConversationStore.open(vault)
        val requests = RequestStore.open(vault)
        val settings = SettingsStore(vault)
        val current = { settings.settings.value }
        val beacon = { Beacon.create(profile.identity.fingerprint) }

        val lan = LanTransport(this, scope, beacon, onError = report("Wi-Fi"))
        val bluetooth = BluetoothTransport(this, scope, beacon, onError = report("Bluetooth"))
        val direct = DirectTransport(
            scope,
            settings = { DirectTransport.Endpoint(current().directHost, current().directPort) },
            onError = report("Direct"),
        )
        val bridges = PluggableTransports(this, current, AutoBridgesStore(vault))
        val tor = TorTransport(torEnvironment, scope, bridges, onError = report("Tor"))
        // Where Tor is blocked, it keeps connecting: then automatic bridges move on to another kind.
        val torStall = StallWatch(STALL_AFTER)
        val torRetries = MutableStateFlow(0)
        scope.launch { torStall.watch(tor.state) { if (bridges.stalled()) torRetries.value++ } }
        val i2pKeys = object : I2pKeyStore {
            override fun read() = vault.read(Backup.I2P_ENTRY)
            override fun write(key: ByteArray) = vault.write(Backup.I2P_ENTRY, key)
        }
        val i2p = I2pTransport(
            File(filesDir, "i2p"), i2pKeys, scope,
            installCertificates = { copyAssets("i2p/certificates", File(it, "certificates")) },
            onError = report("I2P"),
        )
        // In order of preference: nearby first, then the fastest. A new transport is added here,
        // with a switch in Settings; the messenger needs no change.
        val transports = listOf(lan, bluetooth, direct, tor, i2p)
        val messenger = Messenger(
            profile, store, SessionStore(vault, profile.identity), requests, files, transports, scope,
            autoDownloadLimit = { current().autoDownloadLimit },
            openRequests = { current().openRequests },
        ).also { it.start() }

        // Besides its switch, each transport restarts when a setting it read at start changes.
        follow(lan, settings.settings.map { Wish(it.lan) })
        follow(bluetooth, settings.settings.map { Wish(it.bluetooth) })
        follow(direct, settings.settings.map { Wish(it.direct, it.directHost to it.directPort) })
        val torWishes = settings.settings.map { Wish(it.tor, it.bridgeMode to it.customBridges) }.distinctUntilChanged()
        scope.launch { torWishes.collect { torStall.reset() } }
        follow(tor, combine(torWishes, torRetries) { wish, retry -> wish.copy(configuration = wish.configuration to retry) })
        follow(i2p, settings.settings.map { Wish(it.i2p) })
        scope.launch { notifier.run(store, requests, settings, visibleChat) }
        onNetworkChange(direct::refreshAddresses)
        return AppState.Running(
            profile, store, settings, messenger, transports, requests, backgroundGuide.isDue(), torStall.stalled,
        )
    }

    /** Replaces [target], so that certificates withdrawn by an update do not stay behind. */
    private fun copyAssets(path: String, target: File) {
        target.deleteRecursively()
        fun copy(from: String, to: File) {
            val children = assets.list(from).orEmpty()
            if (children.isEmpty()) {
                assets.open(from).use { input -> to.outputStream().use { input.copyTo(it) } }
            } else {
                if (!to.mkdirs()) throw IOException("Cannot create ${to.name}")
                children.forEach { copy("$from/$it", File(to, it)) }
            }
        }
        copy(path, target)
    }

    private data class Wish(val enabled: Boolean, val configuration: Any? = null)

    private fun follow(transport: Transport, wishes: Flow<Wish>) {
        scope.launch {
            combine(online, wishes) { online, wish -> wish.copy(enabled = online && wish.enabled) }
                .distinctUntilChanged()
                .collect { wish ->
                    try {
                        transport.stop()
                        if (wish.enabled) transport.start()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        report(transport.scheme)(e)
                    }
                }
        }
    }

    private fun onNetworkChange(action: () -> Unit) =
        getSystemService(ConnectivityManager::class.java).registerDefaultNetworkCallback(
            object : ConnectivityManager.NetworkCallback() {
                override fun onLinkPropertiesChanged(network: Network, properties: LinkProperties) {
                    scope.launch(Dispatchers.IO) { action() }
                }
                override fun onLost(network: Network) {
                    scope.launch(Dispatchers.IO) { action() }
                }
            },
        )

    /** Logs only the kind of error: messages could contain addresses. */
    private fun report(source: String): (Throwable) -> Unit = { Log.w(TAG, "$source: ${it.javaClass.simpleName}") }

    private companion object {
        const val TAG = "OnionMessenger"
        const val IMPORT_ENTRY = "import"
        const val STOP_TIMEOUT = 10_000L

        /** Snowflake can need a couple of minutes on a slow network. */
        const val STALL_AFTER = 150_000L
    }
}
