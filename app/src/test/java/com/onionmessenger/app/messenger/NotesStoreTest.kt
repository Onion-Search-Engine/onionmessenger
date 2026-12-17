package com.onionmessenger.app.messenger

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NotesStoreTest {
    @Test
    fun `notes are kept, survive a restart and can be deleted`() = runBlocking<Unit> {
        val vault = MemoryVault()
        val store = NotesStore(vault)
        store.add("buy bread", now = 1)
        store.add("call back", now = 2)
        val again = NotesStore(vault)
        assertEquals(listOf("buy bread", "call back"), again.notes.value.map { it.text })
        again.delete(again.notes.value.first().id)
        assertEquals(listOf("call back"), NotesStore(vault).notes.value.map { it.text })
    }

    @Test
    fun `a backup has the notes only with the messages`() = runBlocking<Unit> {
        val vault = MemoryVault()
        Profile.create(vault, "Alice")
        val store = ConversationStore.open(vault)
        NotesStore(vault).add("private")
        val folder = kotlin.io.path.createTempDirectory().toFile()
        val without = MemoryVault()
        Backup.decode(Backup.create(vault, store, folder, includeMessages = false).encode()).restore(without, folder)
        assertNull(without.read(NotesStore.ENTRY))
        val with = MemoryVault()
        Backup.decode(Backup.create(vault, store, folder, includeMessages = true).encode()).restore(with, folder)
        assertEquals(listOf("private"), NotesStore(with).notes.value.map { it.text })
        folder.deleteRecursively()
    }
}
