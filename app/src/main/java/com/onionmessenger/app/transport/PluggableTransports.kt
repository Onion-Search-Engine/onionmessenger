package com.onionmessenger.app.transport

import IPtProxy.Controller
import IPtProxy.OnTransportEvents
import android.content.Context
import com.onionmessenger.app.settings.BridgeMode
import com.onionmessenger.app.settings.Settings
import kotlinx.serialization.json.Json
import java.io.File
import java.io.IOException

/**
 * Runs the programs that disguise Tor traffic (obfs4, snowflake, webtunnel, meek) inside the app,
 * through the IPtProxy library. Tor reaches each one at a local SOCKS port.
 *
 * `assets/builtin-bridges.json` is the Tor Project's public list, from
 * https://bridges.torproject.org/moat/circumvention/builtin. Refresh it with every release.
 */
class PluggableTransports(
    private val context: Context,
    private val settings: () -> Settings,
) : BridgeProvider {
    private var running = emptySet<String>()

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
        val current = settings()
        val bridges = try {
            when (current.bridgeMode) {
                BridgeMode.NONE -> return null
                BridgeMode.OBFS4 -> builtIn("obfs4")
                BridgeMode.SNOWFLAKE -> builtIn("snowflake")
                BridgeMode.CUSTOM -> BridgeLine.parseAll(current.customBridges)
            }
        } catch (e: IllegalArgumentException) {
            throw IOException("Invalid bridge line", e)
        }
        if (bridges.isEmpty()) throw IOException("No bridges configured")
        val plugins = bridges.mapNotNull { it.transport }.distinct().map { name -> "$name socks5 127.0.0.1:${launch(name)}" }
        return ActiveBridges(bridges.map { it.text }, plugins)
    }

    override fun close() {
        running.forEach { controller.stop(it) }
        running = emptySet()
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

    private fun builtIn(type: String): List<BridgeLine> {
        val json = context.assets.open("builtin-bridges.json").use { it.readBytes().decodeToString() }
        return Json.decodeFromString<Map<String, List<String>>>(json)[type].orEmpty().map(BridgeLine::parse)
    }
}
