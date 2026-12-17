package com.onionmessenger.app.transport

import IPtProxy.Controller
import IPtProxy.OnTransportEvents
import android.content.Context
import android.content.pm.ApplicationInfo
import android.util.Log
import com.onionmessenger.app.settings.BridgeMode
import com.onionmessenger.app.settings.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.Json
import java.io.File
import java.io.IOException

/**
 * Runs the programs that disguise Tor traffic (obfs4, snowflake, webtunnel, meek) inside the app,
 * through the IPtProxy library. Tor reaches each one at a local SOCKS port.
 *
 * `assets/builtin-bridges.json` is the Tor Project's public list, from
 * https://bridges.torproject.org/moat/circumvention/builtin. Refresh it with every release. When
 * bridges are in use, the app also asks Moat for a current copy once a week.
 */
class PluggableTransports(
    private val context: Context,
    private val settings: () -> Settings,
    private val store: AutoBridgesStore,
    private val clock: () -> Long = System::currentTimeMillis,
) : BridgeProvider {
    private var running = emptySet<String>()
    private val _inUse = MutableStateFlow<List<String>>(emptyList())

    /** The bridge lines Tor was last started with: those that work, once it has connected. */
    val inUse: StateFlow<List<String>> = _inUse.asStateFlow()

    // The library allows a single instance per process.
    private val controller by lazy {
        val directory = File(context.cacheDir, "pluggable-transports").apply { mkdirs() }
        Controller(directory.path, false, false, "ERROR", object : OnTransportEvents {
            override fun connected(name: String?) = Unit
            override fun error(name: String?, error: Exception?) = Unit
            override fun stopped(name: String?, error: Exception?) = Unit
        })
    }

    override fun open(): ActiveBridges? {
        close()
        _inUse.value = emptyList()
        val current = settings()
        val bridges = try {
            when (current.bridgeMode) {
                BridgeMode.NONE -> return null
                BridgeMode.AUTO -> automatic()
                BridgeMode.OBFS4 -> refreshed().builtIn("obfs4")
                BridgeMode.SNOWFLAKE -> refreshed().builtIn("snowflake")
                BridgeMode.CUSTOM -> BridgeLine.parseAll(current.customBridges)
            }
        } catch (e: IllegalArgumentException) {
            throw IOException("Invalid bridge line", e)
        }
        if (bridges.isEmpty()) throw IOException("No bridges configured")
        val plugins = bridges.mapNotNull { it.transport }.distinct().map { name -> "$name socks5 127.0.0.1:${launch(name)}" }
        _inUse.value = bridges.map { it.text }
        return ActiveBridges(bridges.map { it.text }, plugins)
    }

    override fun close() {
        running.forEach { controller.stop(it) }
        running = emptySet()
    }

    /** Tor did not connect with the current bridges. Returns true if trying others might help. */
    override fun stalled(): Boolean {
        if (settings().bridgeMode != BridgeMode.AUTO) return false
        store.update { it.next() }
        return true
    }

    /** Asks Moat again at the next start, for example because the user moved to another country. */
    fun renew() {
        store.update { it.copy(stale = true, attempted = 0) }
    }

    private fun automatic(): List<BridgeLine> {
        val now = clock()
        var state = store.state.value
        if (state.shouldAsk(now)) {
            state = store.update { known ->
                try {
                    withMoat { moat ->
                        val builtin = runCatching { moat.builtin() }.getOrNull()
                        val answer = try {
                            moat.settings(Moat.TRANSPORTS).takeIf { it.options.isNotEmpty() } ?: moat.defaults(Moat.TRANSPORTS)
                        } catch (e: Moat.Refused) {
                            moat.defaults(Moat.TRANSPORTS)
                        }
                        known.answered(answer, builtin, now)
                    }
                } catch (e: IOException) {
                    known.unanswered(now)
                }
            }
        } else if (state.choice == null) {
            state = store.update { it.unanswered(now) }
        }
        val choice = checkNotNull(state.choice)
        // Only in debug builds, for trials: a release build says nothing about bridges in the log.
        if (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0) {
            Log.d("OnionMessenger", "Bridges: ${choice.type}, ${choice.lines.size} from Moat, option ${state.current + 1} of ${state.options.size}, answered ${state.received != 0L}")
        }
        return if (choice.lines.isEmpty()) state.builtIn(choice.type) else choice.lines.map(BridgeLine::parse)
    }

    /** The stored state, with the built-in bridges renewed if they are old and Moat can be reached. */
    private fun refreshed(): AutoBridges {
        val now = clock()
        if (!store.state.value.builtinIsOld(now)) return store.state.value
        val fresh = try {
            withMoat { it.builtin() }
        } catch (e: IOException) {
            null
        }
        return store.update { it.withBuiltin(fresh, now).copy(attempted = now) }
    }

    private fun AutoBridges.builtIn(type: String): List<BridgeLine> {
        val lines = builtin[type] ?: run {
            val json = context.assets.open("builtin-bridges.json").use { it.readBytes().decodeToString() }
            Json.decodeFromString<Map<String, List<String>>>(json)[type].orEmpty()
        }
        return lines.map(BridgeLine::parse)
    }

    /** Starts meek only for the request, so that it is not left running. */
    private fun <T> withMoat(block: (Moat) -> T): T {
        val port = launch(MEEK)
        try {
            return block(Moat(port.toInt()))
        } finally {
            controller.stop(MEEK)
            running = running - MEEK
        }
    }

    private fun launch(name: String): Long = try {
        controller.start(name, "")
        running = running + name
        controller.port(name).also { if (it <= 0) throw IOException("$name did not start") }
    } catch (e: LinkageError) {
        // The library is not built for 32-bit x86.
        throw IOException("Bridges are not available on this device", e)
    } catch (e: IOException) {
        throw e
    } catch (e: Exception) {
        throw IOException("$name did not start", e)
    }

    private companion object {
        const val MEEK = "meek_lite"
    }
}
