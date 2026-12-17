package com.onionmessenger.app.transport

import io.matthewnelson.kmp.tor.runtime.core.config.TorConfig
import io.matthewnelson.kmp.tor.runtime.core.config.TorOption
import io.matthewnelson.kmp.tor.runtime.core.config.TorSetting
import java.io.IOException

/**
 * A Tor bridge line, as published by the Tor Project:
 * `[transport] address:port [fingerprint] [key=value ...]`.
 */
data class BridgeLine(val text: String, val transport: String?) {
    companion object {
        /** Pluggable transports this app can run. */
        val SUPPORTED = setOf("obfs4", "snowflake", "webtunnel", "meek_lite")
        private val ADDRESS = Regex("(\\d{1,3}(\\.\\d{1,3}){3}|\\[[0-9A-Fa-f:.]+]):\\d{1,5}")
        private val FINGERPRINT = Regex("[0-9A-Fa-f]{40}")

        /** @throws IllegalArgumentException if [line] is malformed or needs an unknown transport. */
        fun parse(line: String): BridgeLine {
            val words = line.trim().removePrefix("Bridge ").trim().split(Regex("\\s+"))
            require(words.all { word -> word.all { it in '!'..'~' } }) { "Invalid characters" }
            val transport = words.first().takeUnless(ADDRESS::matches)
            require(transport == null || transport in SUPPORTED) { "Unknown bridge type" }
            val rest = if (transport == null) words else words.drop(1)
            require(rest.isNotEmpty() && ADDRESS.matches(rest[0])) { "Missing bridge address" }
            val options = rest.drop(1).let { if (it.firstOrNull()?.let(FINGERPRINT::matches) == true) it.drop(1) else it }
            require(options.all { it.indexOf('=') > 0 }) { "Invalid bridge options" }
            return BridgeLine(words.joinToString(" "), transport)
        }

        /** Parses one bridge per line, ignoring blank lines. */
        fun parseAll(text: String): List<BridgeLine> = text.lines().filter { it.isNotBlank() }.map(::parse)
    }
}

/** Bridges ready for use: tor's `Bridge` and `ClientTransportPlugin` arguments. */
class ActiveBridges(val lines: List<String>, val plugins: List<String>)

interface BridgeProvider {
    /** Prepares the configured bridges before tor starts. Null means connecting without bridges. */
    @Throws(IOException::class)
    fun open(): ActiveBridges?
    fun close()

    /** Tor did not connect with the current bridges. Returns true if others will be used at the next start. */
    fun stalled(): Boolean = false

    object None : BridgeProvider {
        override fun open(): ActiveBridges? = null
        override fun close() = Unit
    }
}

/**
 * Sets an option for which kmp-tor 2.6.0 has no public builder (it declares `Bridge` and
 * `ClientTransportPlugin` but marks their builders as to do). Uses its private constructors, so
 * BridgesTest must pass before kmp-tor is upgraded. If this breaks it throws and tor does not start.
 */
internal fun TorConfig.BuilderScope.putRaw(option: TorOption, argument: String) {
    val item = TorSetting.LineItem::class.java
        .getDeclaredConstructor(TorOption::class.java, String::class.java, Set::class.java)
        .apply { isAccessible = true }
        .newInstance(option, argument, emptySet<String>())
    val setting = TorSetting::class.java
        .getDeclaredConstructor(Set::class.java, Map::class.java)
        .apply { isAccessible = true }
        .newInstance(setOf(item), emptyMap<String, Any>())
    put(setting)
}
