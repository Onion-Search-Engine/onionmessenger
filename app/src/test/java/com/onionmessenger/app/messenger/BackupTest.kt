package com.onionmessenger.app.messenger

import com.onionmessenger.app.contacts.Avatar
import com.onionmessenger.app.contacts.Contact
import com.onionmessenger.app.crypto.Identity
import com.onionmessenger.app.crypto.PasswordBox
import com.onionmessenger.app.settings.SettingsStore
import com.onionmessenger.app.transport.TransportAddress
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class BackupTest {
    @get:Rule val folder = TemporaryFolder()

    private val vault = MemoryVault()
    private val profile = Profile.create(vault, "Alice")
    private val picture = Avatar(byteArrayOf(-1, -40, 1))
    private val bob = Contact(
        "Bob", listOf(TransportAddress("tor", "bob")), Identity.generate().fingerprint,
        announced = listOf(TransportAddress("tor", "old")), sentAvatar = "old", avatar = picture, unread = 1, alias = "Bobby", sentName = "Alice",
    )
    private val message = Message("1", bob.id, "hello", 1, MessageStatus.RECEIVED)
    private val store = ConversationStore.open(vault)

    private fun shared(state: FileState) = SharedFile("a.txt", 5, "AAAA", "stored", state)

    private fun onion(name: String) = File(folder.root, name).apply { mkdirs() }
    private fun File.fill(text: String) = apply {
        listOf("hs_ed25519_secret_key", "hs_ed25519_public_key", "hostname").forEach { File(this, it).writeText("$text $it") }
    }

    private fun backup(includeMessages: Boolean, onionDirectory: File = onion("a").fill("alice")): Backup = runBlocking {
        profile.setAvatar(picture)
        vault.write(Backup.I2P_ENTRY, byteArrayOf(7, 7))
        SettingsStore(vault).update { it.copy(tor = false, directPort = 4242) }
        store.update { Conversations(listOf(bob), listOf(message)) }
        Backup.decode(Backup.create(vault, store, onionDirectory, includeMessages).encode())
    }

    @Test
    fun `a restored profile is the same person with the same contacts and address`() {
        val target = MemoryVault()
        val directory = File(folder.root, "new")
        backup(includeMessages = true).restore(target, directory)

        val restored = Profile.load(target)!!
        assertEquals("Alice", restored.name.value)
        assertArrayEquals(profile.identity.encode(), restored.identity.encode())
        assertEquals(picture, restored.avatar.value)
        assertArrayEquals(byteArrayOf(7, 7), target.read(Backup.I2P_ENTRY))
        assertEquals(4242, SettingsStore(target).settings.value.directPort)
        assertEquals("alice hs_ed25519_secret_key", File(directory, "hs_ed25519_secret_key").readText())

        val data = ConversationStore.open(target).conversations.value
        assertEquals(listOf(message), data.messages)
        // Contacts must be told our addresses, picture and name again.
        assertEquals(listOf(bob.copy(announced = emptyList(), sentAvatar = null, sentName = null)), data.contacts)
    }

    @Test
    fun `restoring replaces everything that was there`() = runBlocking<Unit> {
        val target = MemoryVault()
        Profile.create(target, "Mallory").setAvatar(picture)
        val directory = onion("m").fill("mallory")
        val alice = MemoryVault().also { Profile.create(it, "Alice") }
        Backup.create(alice, ConversationStore.open(alice), File(folder.root, "none"), true).restore(target, directory)
        assertEquals("Alice", Profile.load(target)!!.name.value)
        assertNull(Profile.load(target)!!.avatar.value)
        assertFalse(directory.exists())
    }

    @Test
    fun `sessions never travel and files are marked as missing`() = runBlocking<Unit> {
        fun message(id: String, status: MessageStatus, state: FileState) = Message(id, bob.id, "a.txt", 1, status, shared(state))
        vault.write(SessionStore.ENTRY, byteArrayOf(1))
        store.update {
            Conversations(
                listOf(bob),
                listOf(
                    message("1", MessageStatus.RECEIVED, FileState.DONE),
                    message("2", MessageStatus.DELIVERED, FileState.DONE),
                    message("3", MessageStatus.QUEUED, FileState.OFFERED),
                ),
            )
        }
        val target = MemoryVault().also { it.write(SessionStore.ENTRY, byteArrayOf(2)) }
        Backup.decode(Backup.create(vault, store, File(folder.root, "none"), true).encode()).restore(target, File(folder.root, "new"))
        assertNull(target.read(SessionStore.ENTRY))
        // Received files may be asked for again. Our own are lost, and an unsent one was never announced.
        assertEquals(
            listOf("1" to FileState.OFFERED, "2" to FileState.GONE),
            ConversationStore.open(target).conversations.value.messages.map { it.id to it.file!!.state },
        )
    }

    @Test
    fun `messages can be left out`() {
        val target = MemoryVault()
        backup(includeMessages = false).restore(target, File(folder.root, "new"))
        val data = ConversationStore.open(target).conversations.value
        assertTrue(data.messages.isEmpty())
        assertEquals(0, data.contacts.single().unread)
    }

    @Test
    fun `damaged content is refused`() {
        val data = backup(includeMessages = true).encode()
        assertThrows(IllegalArgumentException::class.java) { Backup.decode(data.copyOf(data.size / 2)) }
        assertThrows(IllegalArgumentException::class.java) { Backup.decode("""{"version":1,"entries":{},"onionService":{}}""".toByteArray()) }
        assertThrows(IllegalArgumentException::class.java) {
            Backup.decode("""{"version":1,"entries":{},"onionService":{"../x":""}}""".toByteArray())
        }
    }

    @Test
    fun `only the right password opens an intact file`() {
        val box = PasswordBox.seal("correct horse é", "secret".toByteArray())
        assertFalse(String(box, Charsets.ISO_8859_1).contains("secret"))
        assertEquals("secret", PasswordBox.open("correct horse é", box).decodeToString())
        assertThrows(PasswordBox.CannotOpenException::class.java) { PasswordBox.open("correct horse e", box) }
        for (i in listOf(10, 30, box.size - 1)) {
            val damaged = box.copyOf().also { it[i] = (it[i] + 1).toByte() }
            assertThrows(PasswordBox.CannotOpenException::class.java) { PasswordBox.open("correct horse é", damaged) }
        }
        assertThrows(PasswordBox.NotABoxException::class.java) { PasswordBox.open("correct horse é", ByteArray(100)) }
        assertThrows(IllegalArgumentException::class.java) { PasswordBox.seal("short", ByteArray(1)) }
    }

    @Test
    fun `data written before there were files still opens`() {
        val old = """{"version":1,"contacts":[{"name":"Bob","addresses":["tor:bob"],"fingerprint":"${bob.id}"}],
            "messages":[{"id":"1","contactId":"${bob.id}","text":"hello","sentAt":1,"status":"RECEIVED"}]}"""
        val data = ConversationStore.open(MemoryVault().also { it.write(ConversationStore.ENTRY, old.toByteArray()) }).conversations.value
        assertEquals(listOf(message), data.messages)
        assertEquals("Bob", data.contacts.single().name)
    }
}
