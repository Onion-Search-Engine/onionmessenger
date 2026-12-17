package com.onionmessenger.app.messenger

import com.onionmessenger.app.storage.Vault
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.util.UUID

/** A note the user writes for themselves. */
@Serializable
data class Note(val id: String, val text: String, val writtenAt: Long)

/**
 * Personal notes: like a chat with oneself, never sent anywhere. Kept in the [Vault], encrypted like
 * the messages, and in a backup only when the messages are.
 */
class NotesStore(private val vault: Vault, private val dispatcher: CoroutineDispatcher = Dispatchers.IO) {
    private val mutex = Mutex()
    private val state = MutableStateFlow(vault.read(ENTRY)?.let(::decode) ?: emptyList())
    val notes: StateFlow<List<Note>> = state.asStateFlow()

    suspend fun add(text: String, now: Long = System.currentTimeMillis()) {
        require(text.isNotBlank() && text.toByteArray().size <= MAX_BYTES) { "Invalid note" }
        update { it + Note(UUID.randomUUID().toString(), text, now) }
    }

    suspend fun delete(id: String) = update { notes -> notes.filterNot { it.id == id } }

    private suspend fun update(change: (List<Note>) -> List<Note>) = mutex.withLock {
        val updated = change(state.value)
        withContext(NonCancellable) {
            withContext(dispatcher) { vault.write(ENTRY, json.encodeToString(Stored(VERSION, updated)).toByteArray()) }
            state.value = updated
        }
    }

    @Serializable
    private class Stored(val version: Int, val notes: List<Note>)

    companion object {
        const val ENTRY = "notes"
        const val MAX_BYTES = 16 * 1024
        private const val VERSION = 1
        private val json = Json { ignoreUnknownKeys = true }

        private fun decode(bytes: ByteArray): List<Note> {
            val stored = json.decodeFromString<Stored>(bytes.decodeToString())
            check(stored.version == VERSION) { "Unsupported notes version" }
            return stored.notes
        }

        /** Checks that a backup's notes can be read. */
        internal fun validate(vault: Vault) {
            vault.read(ENTRY)?.let(::decode)
        }
    }
}
