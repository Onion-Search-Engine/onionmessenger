package com.onionmessenger.app

import android.content.pm.ApplicationInfo
import com.onionmessenger.app.update.UpdateState
import com.onionmessenger.app.update.UpdateCheck
import com.onionmessenger.app.files.AppPackage
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.delay
import androidx.emoji2.bundled.BundledEmojiCompatConfig
import androidx.emoji2.text.EmojiCompat
import kotlinx.coroutines.asExecutor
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
import com.onionmessenger.app.storage.AppLock
import com.onionmessenger.app.storage.KeystoreVault
import com.onionmessenger.app.storage.SealedVault
import com.onionmessenger.app.storage.Vault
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
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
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
    /** The app password has to be entered before anything can be read. */
    data object Locked : AppState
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
        /** The bridges Tor is connected through, to pass on to others. Empty without bridges or connection. */
        val workingBridges: StateFlow<List<String>>,
        /** What the last look for new versions found. */
        val updates: StateFlow<UpdateState>,
    ) : AppState
}

/** Owns everything that must outlive the activity: the messenger keeps working in the background. */
class OnionMessengerApp : Application() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val outerVault by lazy { KeystoreVault(File(filesDir, "vault")) }
    val lock by lazy { AppLock(outerVault) }

    /** Readable only once the data key is known: after start without a password, or after unlocking. */
    @Volatile private var sealedVault: SealedVault? = null
    @Volatile private var dataKey: ByteArray? = null
    private val vault: Vault get() = sealedVault ?: throw IllegalStateException("Locked")

    /** The app is running but hidden behind the lock screen, after some time in the background. */
    private val _screenLocked = MutableStateFlow(false)
    val screenLocked: StateFlow<Boolean> = _screenLocked.asStateFlow()
    private var backgroundSince = 0L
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
        // The same pictures on every phone, also for emoji that an older Android does not know.
        EmojiCompat.init(BundledEmojiCompatConfig(this, Dispatchers.IO.asExecutor()).setReplaceAll(true))
        scope.launch(Dispatchers.IO) {
            val key = try {
                lock.keyWithoutPassword()
            } catch (e: Exception) {
                Log.e(TAG, "Cannot read the lock", e)
                _state.value = AppState.StorageError
                return@launch
            }
            if (key == null) _state.value = AppState.Locked else open(key)
        }
    }

    private fun open(key: ByteArray) {
        dataKey = key
        val sealed = SealedVault(outerVault, key)
        sealedVault = sealed
        openStorage {
            if (lock.needsMigration) {
                outerVault.names().filter { it != AppLock.ENTRY }.forEach(sealed::migrate)
                lock.migrated()
            }
            finishImport()
            Profile.load(vault)
        }
    }

    /**
     * Checks [secret] on the lock screen. The emergency PIN wipes everything and starts afresh, looking
     * like a new installation; the caller learns nothing about it, as the process ends.
     */
    suspend fun unlock(secret: String): AppLock.Attempt = withContext(Dispatchers.IO) {
        val attempt = lock.attempt(secret)
        when (attempt) {
            is AppLock.Attempt.Opened -> if (state.value == AppState.Locked) open(attempt.key) else _screenLocked.value = false
            AppLock.Attempt.Emergency -> wipe()
            else -> Unit
        }
        attempt
    }

    enum class LockChange { DONE, WRONG_PASSWORD, SAME_AS_PIN, SAME_AS_PASSWORD }

    /** Sets or changes the app password. [current] is needed if there is one already. */
    suspend fun setPassword(current: String?, new: String): LockChange = withContext(Dispatchers.IO) {
        val key = dataKey ?: return@withContext LockChange.WRONG_PASSWORD
        when {
            lock.options.value.hasPassword && (current == null || !lock.isPassword(current)) -> LockChange.WRONG_PASSWORD
            lock.isEmergencyPin(new) -> LockChange.SAME_AS_PIN
            else -> {
                lock.setPassword(key, new)
                LockChange.DONE
            }
        }
    }

    /** Removes the password, and with it the emergency PIN. */
    suspend fun removePassword(current: String): LockChange = withContext(Dispatchers.IO) {
        val key = dataKey
        if (key == null || !lock.isPassword(current)) return@withContext LockChange.WRONG_PASSWORD
        lock.removePassword(key)
        LockChange.DONE
    }

    suspend fun setEmergencyPin(pin: String): LockChange = withContext(Dispatchers.IO) {
        if (lock.isPassword(pin)) return@withContext LockChange.SAME_AS_PASSWORD
        lock.setEmergencyPin(pin)
        LockChange.DONE
    }

    suspend fun removeEmergencyPin() = withContext(Dispatchers.IO) { lock.removeEmergencyPin() }

    suspend fun setWipeAfter(attempts: Int?) = withContext(Dispatchers.IO) { lock.setWipeAfter(attempts) }

    suspend fun setAutoLock(seconds: Int) = withContext(Dispatchers.IO) { lock.setAutoLock(seconds) }

    suspend fun setBlockScreenshots(block: Boolean) = withContext(Dispatchers.IO) { lock.setBlockScreenshots(block) }

    /** The key in memory, for changing the password. Null while locked. */
    internal fun currentKey(): ByteArray? = dataKey

    /** The key of the hidden chats on show, until the user leaves the app for a while. */
    val revealedChats = MutableStateFlow<String?>(null)

    /** Shows the chats hidden under [code], if any. Whether there are any is not told apart. */
    suspend fun revealChats(code: String) {
        val running = state.value as? AppState.Running ?: return
        revealedChats.value = running.messenger.hiddenKey(code)
    }

    fun onScreenHidden() {
        backgroundSince = System.currentTimeMillis()
    }

    fun onScreenShown() {
        val options = lock.options.value
        if (options.hasPassword && backgroundSince != 0L &&
            System.currentTimeMillis() - backgroundSince >= options.autoLockSeconds * 1000L
        ) _screenLocked.value = true
        val away = System.currentTimeMillis() - backgroundSince
        val keepFor = if (options.hasPassword) minOf(options.autoLockSeconds * 1000L, HIDDEN_FOR) else HIDDEN_FOR
        if (backgroundSince != 0L && away >= keepFor) revealedChats.value = null
        backgroundSince = 0L
    }

    /**
     * Forgets the data key: until the password is entered again, nothing can be read, and no
     * messages arrive.
     */
    fun lockNow() {
        disconnect()
        restart()
    }

    /**
     * Destroys all data at once by deleting the key of the vault, then everything the app has written,
     * Tor's onion service keys included, so that what follows looks like a new installation.
     */
    private suspend fun wipe(): Nothing {
        val running = state.value as? AppState.Running
        disconnect()
        getSystemService(android.app.NotificationManager::class.java).cancelAll()
        try {
            outerVault.destroyKey()
        } catch (e: Exception) {
            Log.w(TAG, "Wipe: ${e.javaClass.simpleName}")
        }
        // Tor runs in a process of its own, which could write its files again.
        withTimeoutOrNull(STOP_TIMEOUT) {
            running?.transports?.forEach { transport -> transport.state.first { it == TransportState.Stopped } }
        }
        (listOf(torEnvironment.workDirectory, torEnvironment.cacheDirectory) +
            dataDir.listFiles().orEmpty().filter { it.name != "lib" }).forEach { it.deleteRecursively() }
        restart()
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
        val updates = MutableStateFlow(UpdateState.load(vault))
        scope.launch { watchUpdates(settings, tor, updates) }
        onNetworkChange(direct::refreshAddresses)
        return AppState.Running(
            profile, store, settings, messenger, transports, requests, backgroundGuide.isDue(), torStall.stalled,
            combine(tor.state, bridges.inUse) { state, lines -> if (state == TransportState.Ready) lines else emptyList() }
                .stateIn(scope, SharingStarted.Eagerly, emptyList()),
            updates.asStateFlow(),
        )
    }

    /** Once a day while Tor is connected, if the user asked for it. Failures are tried again an hour later. */
    private suspend fun watchUpdates(settings: SettingsStore, tor: TorTransport, updates: MutableStateFlow<UpdateState>) {
        val version = AppPackage.version(this)
        combine(settings.settings.map { it.checkUpdates }, tor.state) { wanted, state -> wanted && state == TransportState.Ready }
            .distinctUntilChanged()
            .collectLatest { ready ->
                while (ready) {
                    val wait = updates.value.checkedAt + UPDATE_EVERY - System.currentTimeMillis()
                    if (wait > 0) delay(wait)
                    val socks = tor.socksAddress() ?: return@collectLatest
                    val found = try {
                        withContext(Dispatchers.IO) { UpdateCheck.newer(socks, version) }
                    } catch (e: Exception) {
                        // Also an answer that is not what was expected: GitHub may have changed it.
                        if (e is CancellationException) throw e
                        if (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0) Log.d("OnionMessenger", "Update check failed", e)
                        delay(UPDATE_RETRY)
                        continue
                    }
                    var state = updates.value.copy(checkedAt = System.currentTimeMillis(), available = found)
                    if (found != null && state.announced != found.version) {
                        notifier.announceUpdate(found.version)
                        state = state.copy(announced = found.version)
                    }
                    withContext(Dispatchers.IO) { UpdateState.save(vault, state) }
                    updates.value = state
                }
            }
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

        /** Hidden chats stay on show for this long once the app is left. */
        const val HIDDEN_FOR = 60_000L

        /** Snowflake can need a couple of minutes on a slow network. */
        const val STALL_AFTER = 150_000L
        private const val UPDATE_EVERY = 24 * 60 * 60_000L
        private const val UPDATE_RETRY = 60 * 60_000L
    }
}
