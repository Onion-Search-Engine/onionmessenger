package com.onionmessenger.app.transport

import com.onionmessenger.app.storage.Vault
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * What the app knows about bridges that work where the user is: Moat's latest answer, which of its
 * options is in use, and a recent copy of the public built-in bridges.
 *
 * @property options in the order to try them. A choice without lines uses the built-in bridges of its type.
 * @property received when Moat last answered, or 0 if the options are the app's own guess.
 * @property attempted when Moat was last asked, answered or not.
 * @property stale all options failed, so Moat should be asked again.
 */
@Serializable
data class AutoBridges(
    val options: List<Choice> = emptyList(),
    val country: String? = null,
    val received: Long = 0,
    val attempted: Long = 0,
    val current: Int = 0,
    val stale: Boolean = false,
    val builtin: Map<String, List<String>> = emptyMap(),
    val builtinReceived: Long = 0,
) {
    @Serializable
    data class Choice(val type: String, val lines: List<String> = emptyList())

    val choice: Choice? get() = options.getOrNull(current)

    /** Whether to ask Moat before starting Tor. Not more often than every [RETRY_AFTER], in case it is blocked. */
    fun shouldAsk(now: Long) =
        (received == 0L || stale || now - received > MAX_AGE) && now - attempted >= RETRY_AFTER

    fun builtinIsOld(now: Long) = now - builtinReceived > BUILTIN_AGE && now - attempted >= RETRY_AFTER

    /** Moat's options first, then those of the app's own that Moat did not mention. */
    fun answered(answer: Moat.Answer, builtin: Map<String, List<String>>?, now: Long): AutoBridges {
        val fromMoat = answer.options.map { Choice(it.type, it.lines) }
        val extra = FALLBACK.filter { fallback -> fromMoat.none { it.type == fallback.type && it.lines.isEmpty() } }
        return copy(
            options = fromMoat + extra, country = answer.country, received = now, attempted = now,
            current = 0, stale = false,
        ).withBuiltin(builtin, now)
    }

    /** Moat could not be reached. Keeps what there is, or falls back to the built-in bridges. */
    fun unanswered(now: Long) = if (options.isEmpty()) copy(options = FALLBACK, current = 0, attempted = now) else copy(attempted = now)

    fun withBuiltin(fresh: Map<String, List<String>>?, now: Long) =
        if (fresh.isNullOrEmpty()) this else copy(builtin = fresh, builtinReceived = now)

    /** The current option did not connect: move to the next, and ask Moat again after the last. */
    fun next(): AutoBridges = if (current + 1 < options.size) copy(current = current + 1) else copy(current = 0, stale = true)

    companion object {
        /** Tried in this order without Moat. Snowflake gets through most blocks. */
        val FALLBACK = listOf(Choice("snowflake"), Choice("obfs4"), Choice("meek"))
        const val MAX_AGE = 3 * 24 * 3_600_000L
        const val BUILTIN_AGE = 7 * 24 * 3_600_000L
        const val RETRY_AFTER = 15 * 60_000L
    }
}

/** Keeps [AutoBridges] in the encrypted vault. It is not part of a backup: it belongs to a place and a time. */
class AutoBridgesStore(private val vault: Vault) {
    private val json = Json { ignoreUnknownKeys = true }
    private val _state = MutableStateFlow(
        vault.read(ENTRY)?.let { runCatching { json.decodeFromString<AutoBridges>(it.decodeToString()) }.getOrNull() } ?: AutoBridges(),
    )
    val state: StateFlow<AutoBridges> = _state.asStateFlow()

    @Synchronized
    fun update(change: (AutoBridges) -> AutoBridges): AutoBridges {
        val updated = change(_state.value)
        vault.write(ENTRY, json.encodeToString(updated).toByteArray())
        _state.value = updated
        return updated
    }

    internal companion object {
        const val ENTRY = "bridges"
    }
}
