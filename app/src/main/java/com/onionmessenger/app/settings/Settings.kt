package com.onionmessenger.app.settings

import com.onionmessenger.app.storage.Vault
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** In the order the settings show them. AUTO asks the Tor Project which bridges work. */
enum class BridgeMode { NONE, AUTO, OBFS4, SNOWFLAKE, CUSTOM }

/** Connection settings. Only Tor is on by default: everything else gives away some information. */
@Serializable
data class Settings(
    val tor: Boolean = true,
    val i2p: Boolean = false,
    val lan: Boolean = false,
    val bluetooth: Boolean = false,
    val direct: Boolean = false,
    /** Where direct connections arrive. Chosen once at random, so it can be forwarded by a router. */
    val directPort: Int = (20_000..60_000).random(),
    val directHost: String = "",
    val bridgeMode: BridgeMode = BridgeMode.NONE,
    val customBridges: String = "",
    /** Android keeps shown notifications outside our encrypted storage, so by default they say nothing. */
    val notificationPreview: Boolean = false,
    /** Whether people without an invitation may ask to be added. */
    val openRequests: Boolean = true,
    /** Files up to this many bytes are downloaded without asking. */
    val autoDownloadLimit: Long = 10_000_000,
    /** Whether to ask GitHub, over Tor, about new versions once a day. */
    val checkUpdates: Boolean = false,
    /**
     * How large pictures, videos and voice messages are sent, a [com.onionmessenger.app.files.SendSize].
     * With SAVE_DATA or MINIMUM, nothing is downloaded without asking on a metered network either.
     */
    val sendSize: String = "NORMAL",
    /** The voice last chosen for voice messages, a [com.onionmessenger.app.voice.VoiceDisguise.Preset]. */
    val voice: String = "OWN",
    /** Sent when the app has not been opened for the chosen number of days. */
    val farewell: Farewell? = null,
) {
    val dataSaver: Boolean get() = com.onionmessenger.app.files.SendSize.of(sendSize).savesData
}

/** A message written in advance for [contacts], by id. [sentFor] is the deadline it went out for. */
@Serializable
data class Farewell(val text: String, val contacts: List<String>, val sentFor: Long = 0)

class SettingsStore(private val vault: Vault) {
    private val mutex = Mutex()
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val state = MutableStateFlow(
        vault.read(ENTRY)?.let { json.decodeFromString<Settings>(it.decodeToString()) } ?: Settings().also(::write),
    )
    val settings: StateFlow<Settings> = state.asStateFlow()

    suspend fun update(change: (Settings) -> Settings) = mutex.withLock {
        val updated = change(state.value)
        withContext(Dispatchers.IO) { write(updated) }
        state.value = updated
    }

    private fun write(settings: Settings) = vault.write(ENTRY, json.encodeToString(settings).toByteArray())

    internal companion object {
        const val ENTRY = "settings"
    }
}
