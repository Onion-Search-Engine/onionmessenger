package com.onionmessenger.app.messenger

import com.onionmessenger.app.contacts.Avatar
import com.onionmessenger.app.contacts.ContactCode
import com.onionmessenger.app.crypto.Identity
import com.onionmessenger.app.files.FileStore
import com.onionmessenger.app.transport.Beacon
import com.onionmessenger.app.transport.NearbyPeer
import com.onionmessenger.app.transport.TransportAddress
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.util.UUID

/** Two complete messengers talking through a real byte stream, without Tor. */
class MessengerTest {
    @get:Rule val folder = TemporaryFolder()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private inner class Peer(
        val name: String,
        val vault: MemoryVault = MemoryVault(),
        val directory: File = folder.newFolder(),
        autoDownloadLimit: Long = FileStore.MAX_SIZE,
        media: CallMedia? = null,
        video: CallVideoMedia? = null,
        callTiming: CallTiming = CallTiming(),
    ) {
        val profile = Profile.load(vault) ?: Profile.create(vault, name)
        val store = ConversationStore.open(vault)
        val direct = LoopbackTransport(scope, scheme = "ip", revealsLocation = true)
        val transport = LoopbackTransport(scope)
        val sessions = SessionStore(vault, profile.identity)
        val requests = RequestStore.open(vault)
        var openRequests = true
        /** Added to the real time, to let time pass at once. */
        @Volatile var later = 0L
        val files = FileStore(directory)
        val messenger = Messenger(
            profile, store, sessions, requests, files, listOf(direct, transport), scope,
            autoDownloadLimit = { autoDownloadLimit }, openRequests = { openRequests }, retryDelaysMillis = listOf(50L),
            now = { System.currentTimeMillis() + later },
            media = media, video = video, callTiming = callTiming,
        ).also { it.start() }
        val id = profile.identity.fingerprint.hex

        suspend fun code() = messenger.contactCode(includeLocation = false).first()
        fun received() = store.conversations.value.messages.filter { !it.isOutgoing }.map { it.text }

        suspend fun awaitReceived(vararg texts: String) = withTimeout(10_000) {
            store.conversations.first { received().size >= texts.size }
            assertEquals(texts.toList(), received())
        }

        suspend fun awaitDelivered() = withTimeout(10_000) {
            store.conversations.first { data -> data.messages.none { it.status == MessageStatus.QUEUED } }
        }
    }

    private val alice by lazy { Peer("Alice") }
    private val bob by lazy { Peer("Bob") }

    @After
    fun tearDown() = runBlocking<Unit> {
        alice.transport.stop()
        bob.transport.stop()
        alice.direct.stop()
        bob.direct.stop()
        scope.cancel()
    }

    @Test
    fun `contacts receive a new picture and its removal`() = runBlocking<Unit> {
        alice.transport.start()
        bob.transport.start()
        alice.messenger.addContact(bob.code())
        bob.messenger.addContact(alice.code())
        val picture = Avatar(byteArrayOf(-1, -40) + ByteArray(Avatar.MAX_BYTES - 2) { it.toByte() })

        alice.profile.setAvatar(picture)
        withTimeout(10_000) { bob.store.conversations.first { it.contact(alice.id)!!.avatar == picture } }
        assertEquals(emptyList<String>(), bob.received())
        // Kept on disk as well.
        assertEquals(picture, Peer("Bob", bob.vault).store.conversations.value.contact(alice.id)!!.avatar)

        alice.profile.setAvatar(null)
        withTimeout(10_000) { bob.store.conversations.first { it.contact(alice.id)!!.avatar == null } }
    }

    @Test
    fun `contacts learn a new name, but an alias stays`() = runBlocking<Unit> {
        alice.transport.start()
        bob.transport.start()
        alice.messenger.addContact(bob.code())
        bob.messenger.addContact(alice.code())
        bob.messenger.rename(alice.id, "Sister")

        alice.profile.setName("Alicia")
        withTimeout(10_000) { bob.store.conversations.first { it.contact(alice.id)!!.name == "Alicia" } }
        assertEquals("Sister", bob.store.conversations.value.contact(alice.id)!!.displayName)
        assertEquals(emptyList<String>(), bob.received())
        assertEquals("Alicia", alice.code().name)

        // Kept on disk, with the same keys.
        val stored = Profile.load(alice.vault)!!
        assertEquals("Alicia", stored.name.value)
        assertEquals(alice.id, stored.identity.fingerprint.hex)
        bob.messenger.rename(alice.id, null)
        assertEquals("Alicia", Peer("Bob", bob.vault).store.conversations.value.contact(alice.id)!!.displayName)
    }

    @Test
    fun `a new name waits for a contact who is offline`() = runBlocking<Unit> {
        alice.transport.start()
        alice.messenger.addContact(bob.code())
        bob.messenger.addContact(alice.code())
        alice.profile.setName("Alicia")
        alice.profile.setName("Ally")
        bob.transport.start()
        alice.messenger.addContact(bob.code())
        withTimeout(10_000) { bob.store.conversations.first { it.contact(alice.id)!!.name == "Ally" } }
    }

    @Test
    fun `an alias survives a new code and can be taken back`() = runBlocking<Unit> {
        alice.messenger.addContact(bob.code())
        alice.messenger.rename(bob.id, "Plumber")
        alice.messenger.addContact(bob.code().copy(name = "Robert"))
        assertEquals("Plumber", alice.store.conversations.value.contact(bob.id)!!.displayName)
        assertEquals("Plumber", Peer("Alice", alice.vault).store.conversations.value.contact(bob.id)!!.alias)
        alice.messenger.rename(bob.id, null)
        assertEquals("Robert", alice.store.conversations.value.contact(bob.id)!!.displayName)
    }

    @Test
    fun `a removed contact is forgotten, refused, and can be added again`() = runBlocking<Unit> {
        alice.transport.start()
        bob.transport.start()
        alice.messenger.addContact(bob.code())
        bob.messenger.addContact(alice.code())
        alice.messenger.send(bob.id, "before")
        bob.awaitReceived("before")
        alice.awaitDelivered()

        bob.messenger.removeContact(alice.id)
        assertEquals(Conversations(), bob.store.conversations.value)
        assertEquals(Conversations(), Peer("Bob", bob.vault).store.conversations.value)
        alice.messenger.send(bob.id, "after")
        withTimeout(10_000) { alice.messenger.deliveryIssues.first { it[bob.id] == DeliveryIssue.REJECTED } }
        assertEquals(emptyList<String>(), bob.received())

        bob.messenger.addContact(alice.code())
        bob.awaitReceived("after")
        bob.messenger.send(alice.id, "hello again")
        alice.awaitReceived("hello again")
    }

    @Test
    fun `unread messages are counted until read`() = runBlocking<Unit> {
        alice.transport.start()
        bob.transport.start()
        alice.messenger.addContact(bob.code())
        bob.messenger.addContact(alice.code())
        alice.messenger.send(bob.id, "one")
        alice.messenger.send(bob.id, "two")
        bob.awaitReceived("one", "two")
        assertEquals(2, bob.store.conversations.value.contact(alice.id)!!.unread)
        bob.messenger.markRead(alice.id)
        assertEquals(0, bob.store.conversations.value.contact(alice.id)!!.unread)
    }

    @Test
    fun `first contact downloads keys and messages flow both ways`() = runBlocking<Unit> {
        alice.transport.start()
        bob.transport.start()
        alice.messenger.addContact(bob.code())
        bob.messenger.addContact(alice.code())
        assertNull(alice.store.conversations.value.contact(bob.id)!!.keys)

        alice.messenger.send(bob.id, "one")
        alice.messenger.send(bob.id, "two")
        bob.awaitReceived("one", "two")
        alice.awaitDelivered()
        bob.messenger.send(alice.id, "three")
        alice.awaitReceived("three")
        bob.awaitDelivered()

        assertEquals(bob.profile.identity.publicKeys, alice.store.conversations.value.contact(bob.id)!!.keys)
        assertEquals(alice.profile.identity.publicKeys, bob.store.conversations.value.contact(alice.id)!!.keys)
        assertEquals(emptyMap<String, DeliveryIssue>(), alice.messenger.deliveryIssues.value)
    }

    @Test
    fun `messages wait in the queue while the recipient is offline`() = runBlocking<Unit> {
        alice.transport.start()
        alice.messenger.addContact(bob.code())
        bob.messenger.addContact(alice.code())
        alice.messenger.send(bob.id, "are you there?")
        withTimeout(10_000) {
            alice.messenger.deliveryIssues.first { it[bob.id] == DeliveryIssue.UNREACHABLE }
        }
        assertEquals(1, alice.store.conversations.value.queuedFor(bob.id).size)

        bob.transport.start()
        bob.awaitReceived("are you there?")
        alice.awaitDelivered()
    }

    @Test
    fun `queued messages survive a restart`() = runBlocking<Unit> {
        alice.messenger.addContact(bob.code())
        bob.messenger.addContact(alice.code())
        alice.messenger.send(bob.id, "written offline")

        val restarted = Peer("ignored", alice.vault)
        assertEquals("Alice", restarted.profile.name.value)
        assertEquals(alice.id, restarted.id)
        bob.transport.start()
        restarted.transport.start()
        bob.awaitReceived("written offline")
        restarted.awaitDelivered()
        restarted.transport.stop()
    }

    @Test
    fun `strangers are refused until added`() = runBlocking<Unit> {
        alice.transport.start()
        bob.transport.start()
        alice.messenger.addContact(bob.code())
        alice.messenger.send(bob.id, "hi, it's Alice")
        withTimeout(10_000) { alice.messenger.deliveryIssues.first { it[bob.id] == DeliveryIssue.REJECTED } }
        assertEquals(emptyList<String>(), bob.received())

        bob.messenger.addContact(alice.code())
        bob.awaitReceived("hi, it's Alice")
        alice.awaitDelivered()
    }

    @Test
    fun `keys that do not match the contact code are refused`() = runBlocking<Unit> {
        alice.transport.start()
        bob.transport.start()
        // The code promises someone else's keys, but Bob's address answers.
        val wrong = ContactCode("Carol", bob.code().addresses, Identity.generate().fingerprint)
        alice.messenger.addContact(wrong)
        alice.messenger.send(wrong.fingerprint.hex, "for Carol only")
        withTimeout(10_000) {
            alice.messenger.deliveryIssues.first { it[wrong.fingerprint.hex] == DeliveryIssue.UNREACHABLE }
        }
        assertNull(alice.store.conversations.value.contact(wrong.fingerprint.hex)!!.keys)
        assertEquals(1, alice.store.conversations.value.queuedFor(wrong.fingerprint.hex).size)
    }

    @Test
    fun `a message delivered twice is stored once`() = runBlocking<Unit> {
        bob.transport.start()
        bob.messenger.addContact(alice.code())
        val payload = MessagePayload(UUID.randomUUID(), 1, "once").encode()
        repeat(2) {
            bob.transport.dial(bob.code().addresses.single()).use { connection ->
                val channel = FrameChannel.dial(connection, bob.profile.identity.fingerprint)
                channel.authenticate(bob.profile.identity.publicKeys)
                channel.request(Frame(FrameType.KEYS, alice.profile.identity.publicKeys.toBody()))
                val offer = parseOffer(channel.request(Frame(FrameType.OFFER_REQUEST)))
                val keys = bob.profile.identity.publicKeys
                val opened = alice.sessions.start(keys, offer, channel.binding)
                val message = alice.sessions.encrypt(keys, opened.id, payload)
                val envelope = Envelope(alice.profile.identity.fingerprint, opened.id, opened.opening, message).encode()
                assertEquals(FrameType.ACK, channel.request(Frame(FrameType.MESSAGE, envelope)).type)
                // The very same bytes again are a replay.
                assertEquals(FrameType.REJECT, channel.request(Frame(FrameType.MESSAGE, envelope)).type)
            }
        }
        assertEquals(listOf("once"), bob.received())
    }

    @Test
    fun `garbage does not disturb the listener`() = runBlocking<Unit> {
        alice.transport.start()
        bob.transport.start()
        val address = bob.code().addresses.single()
        val header = "OMSG".toByteArray() + 3
        for (garbage in listOf(
            "GET / HTTP/1.1\r\n\r\n".toByteArray(),
            "OMSG".toByteArray() + 2 + ByteArray(1216),
            header + ByteArray(1216),
            header + ByteArray(1216) { -1 },
        )) {
            bob.transport.dial(address).use { connection ->
                runCatching { connection.output.write(garbage) }
                // Closed without a reply. A reset counts too, when our bytes were left unread.
                val reply = try { connection.input.read() } catch (_: IOException) { -1 }
                assertEquals(-1, reply)
            }
        }
        alice.messenger.addContact(bob.code())
        bob.messenger.addContact(alice.code())
        alice.messenger.send(bob.id, "still alive")
        bob.awaitReceived("still alive")
    }

    @Test
    fun `addresses of unsupported transports are skipped`() = runBlocking<Unit> {
        alice.transport.start()
        bob.transport.start()
        val code = bob.code()
        alice.messenger.addContact(code.copy(addresses = listOf(TransportAddress("i2p", "x.b32.i2p")) + code.addresses))
        bob.messenger.addContact(alice.code())
        alice.messenger.send(bob.id, "via loopback")
        bob.awaitReceived("via loopback")
    }

    @Test
    fun `contacts learn new addresses and keep in touch through them`() = runBlocking<Unit> {
        alice.transport.start()
        bob.transport.start()
        alice.messenger.addContact(bob.code())
        bob.messenger.addContact(alice.code())
        alice.messenger.send(bob.id, "hello")
        bob.awaitReceived("hello")

        val extra = TransportAddress("loop", "1")
        bob.transport.localAddresses.value += extra
        withTimeout(10_000) {
            alice.store.conversations.first { extra in it.contact(bob.id)!!.addresses }
            bob.store.conversations.first { extra in it.contact(alice.id)!!.announced }
        }
    }

    @Test
    fun `IP addresses are shared and used only when both agree`() = runBlocking<Unit> {
        for (peer in listOf(alice, bob)) { peer.transport.start(); peer.direct.start() }
        assertEquals(listOf("loop"), bob.code().addresses.map { it.scheme })
        alice.messenger.addContact(bob.code())
        bob.messenger.addContact(alice.code())
        alice.messenger.send(bob.id, "private")
        bob.awaitReceived("private")

        bob.messenger.setAllowDirect(alice.id, true)
        withTimeout(10_000) {
            alice.store.conversations.first { data -> data.contact(bob.id)!!.addresses.any { it.scheme == "ip" } }
        }
        // Alice knows Bob's IP address but has not agreed to use it.
        bob.transport.stop()
        alice.messenger.send(bob.id, "fast")
        withTimeout(10_000) { alice.messenger.deliveryIssues.first { it[bob.id] == DeliveryIssue.UNREACHABLE } }
        alice.messenger.setAllowDirect(bob.id, true)
        bob.awaitReceived("private", "fast")
    }

    @Test
    fun `nearby contacts are found by their beacon`() = runBlocking<Unit> {
        alice.transport.start()
        bob.transport.start()
        // Neither code holds an address, as when neither side has ever been online.
        alice.messenger.addContact(bob.code().copy(addresses = emptyList()))
        bob.messenger.addContact(alice.code().copy(addresses = emptyList()))
        alice.messenger.send(bob.id, "over here")
        val strangerAddress = alice.code().addresses.single()
        alice.transport.nearby.value = listOf(
            NearbyPeer(Beacon.create(Identity.generate().fingerprint), strangerAddress),
            NearbyPeer(Beacon.create(bob.profile.identity.fingerprint), bob.code().addresses.single()),
        )
        bob.awaitReceived("over here")
    }

    @Test
    fun `own code is refused and a known contact is updated`() = runBlocking<Unit> {
        assertEquals(AddContactResult.OWN_CODE, alice.messenger.addContact(alice.code()))
        assertEquals(AddContactResult.ADDED, alice.messenger.addContact(bob.code()))
        assertEquals(AddContactResult.UPDATED, alice.messenger.addContact(bob.code().copy(name = "Bobby")))
        assertEquals(listOf("Bobby"), alice.store.conversations.value.contacts.map { it.name })
        assertNotNull(alice.store.conversations.value.contact(bob.id))
    }

    // --- Sessions --------------------------------------------------------------------------------

    private suspend fun introduce() {
        alice.transport.start()
        bob.transport.start()
        alice.messenger.addContact(bob.code(), verified = true)
        bob.messenger.addContact(alice.code(), verified = true)
    }

    @Test
    fun `one session serves both directions and outlives a restart`() = runBlocking<Unit> {
        introduce()
        alice.messenger.send(bob.id, "one")
        bob.awaitReceived("one")
        bob.messenger.send(alice.id, "two")
        alice.awaitReceived("two")
        alice.awaitDelivered()
        bob.awaitDelivered()
        val session = alice.sessions.current(bob.id)
        assertNotNull(session)
        assertEquals(session, bob.sessions.current(alice.id))
        assertEquals(session, SessionStore(alice.vault, alice.profile.identity).current(bob.id))
    }

    @Test
    fun `a lost session is replaced by itself, whoever lost it`() = runBlocking<Unit> {
        introduce()
        alice.messenger.send(bob.id, "one")
        bob.awaitReceived("one")
        alice.awaitDelivered()
        // As after restoring a backup.
        for ((index, loser) in listOf(bob, alice).withIndex()) {
            loser.sessions.keepOnly { emptySet() }
            alice.messenger.send(bob.id, "after $index")
            withTimeout(10_000) { bob.store.conversations.first { bob.received().last() == "after $index" } }
            bob.messenger.send(alice.id, "reply $index")
            withTimeout(10_000) { alice.store.conversations.first { alice.received().lastOrNull() == "reply $index" } }
        }
        assertEquals(listOf("one", "after 0", "after 1"), bob.received())
    }

    @Test
    fun `both may start talking at the same time`() = runBlocking<Unit> {
        introduce()
        repeat(10) {
            alice.messenger.send(bob.id, "a$it")
            bob.messenger.send(alice.id, "b$it")
        }
        bob.awaitReceived(*Array(10) { "a$it" })
        alice.awaitReceived(*Array(10) { "b$it" })
        alice.awaitDelivered()
        bob.awaitDelivered()
        // Nobody lost anything, so nobody is warned.
        assertNull(alice.store.conversations.value.contact(bob.id)?.renewed)
        assertNull(bob.store.conversations.value.contact(alice.id)?.renewed)
    }

    @Test
    fun `a contact who starts over is pointed out, until the user has seen it`() = runBlocking<Unit> {
        introduce()
        alice.messenger.send(bob.id, "one")
        bob.awaitReceived("one")
        bob.messenger.send(alice.id, "two")
        alice.awaitReceived("two")
        alice.awaitDelivered()
        assertNull(alice.store.conversations.value.contact(bob.id)?.renewed)
        // Bob as after a new installation.
        bob.sessions.keepOnly { emptySet() }
        bob.messenger.send(alice.id, "three")
        alice.awaitReceived("two", "three")
        assertNotNull(alice.store.conversations.value.contact(bob.id)?.renewed)
        assertNull(bob.store.conversations.value.contact(alice.id)?.renewed)
        alice.messenger.dismissRenewal(bob.id)
        assertNull(alice.store.conversations.value.contact(bob.id)?.renewed)
    }

    @Test
    fun `disappearing messages are agreed on and go once their time is up`() = runBlocking<Unit> {
        introduce()
        alice.messenger.send(bob.id, "kept")
        bob.awaitReceived("kept")
        alice.messenger.setExpiry(bob.id, 300)
        withTimeout(10_000) { bob.store.conversations.first { it.contact(alice.id)?.expiry == 300L } }
        alice.messenger.send(bob.id, "gone")
        bob.awaitReceived("kept", "gone")
        val received = bob.store.conversations.value.messages.last()
        assertEquals(300L, received.expiresIn)
        // Unread, so its time has not begun.
        assertNull(received.expiresAt)
        bob.messenger.markRead(alice.id)
        assertNotNull(bob.store.conversations.value.messages.last().expiresAt)
        // Meant not to last, so left out of backups.
        val copy = MemoryVault().apply { write(ConversationStore.ENTRY, bob.store.export(includeMessages = true)) }
        assertEquals(listOf("kept"), ConversationStore.open(copy).conversations.value.messages.map { it.text })

        for (peer in listOf(alice, bob)) {
            peer.later = 301_000
            peer.messenger.deleteExpired()
            assertEquals(listOf("kept"), peer.store.conversations.value.messages.map { it.text })
        }
        // Either side can switch it off again.
        bob.messenger.setExpiry(alice.id, null)
        withTimeout(10_000) { alice.store.conversations.first { it.contact(bob.id)?.expiry == null } }
        alice.messenger.send(bob.id, "kept too")
        bob.awaitReceived("kept", "kept too")
        assertNull(bob.store.conversations.value.messages.last().expiresIn)
    }

    @Test
    fun `chats are hidden under a code that differs for each profile`() = runBlocking<Unit> {
        introduce()
        val key = alice.messenger.hiddenKey("2580")
        assertEquals(key, alice.messenger.hiddenKey(" 2580 "))
        assertTrue(key != alice.messenger.hiddenKey("2581"))
        assertTrue(key != bob.messenger.hiddenKey("2580"))
        alice.messenger.hide(bob.id, "2580")
        assertEquals(key, alice.store.conversations.value.contact(bob.id)?.hidden)
        alice.messenger.hide(bob.id, null)
        assertNull(alice.store.conversations.value.contact(bob.id)?.hidden)
    }

    // --- Files -----------------------------------------------------------------------------------

    private fun content(size: Int) = ByteArray(size) { (it * 31 + it / 1000).toByte() }

    private suspend fun Peer.awaitFile(state: FileState): Message = withTimeout(20_000) {
        store.conversations.first { data -> data.messages.lastOrNull()?.file?.state == state }.messages.last()
    }

    private fun Peer.read(message: Message): ByteArray = ByteArrayOutputStream().also {
        val file = message.file!!
        files.open(file.stored, file.keyBytes, file.size).copyTo(it)
    }.toByteArray()

    @Test
    fun `answers show what they answer, on both sides`() = runBlocking<Unit> {
        introduce()
        alice.messenger.send(bob.id, "lunch?")
        bob.awaitReceived("lunch?")
        val question = bob.store.conversations.value.messages.single()
        bob.messenger.send(alice.id, "yes", replyTo = question)
        alice.awaitReceived("yes")
        val answer = alice.store.conversations.value.messages.single { !it.isOutgoing }
        assertEquals(alice.store.conversations.value.messages.single { it.isOutgoing }.id, answer.replyTo)
        assertEquals(question.id, bob.store.conversations.value.messages.single { it.isOutgoing }.replyTo)
    }

    @Test
    fun `a message taken back goes on both sides, with its file`() = runBlocking<Unit> {
        introduce()
        alice.messenger.send(bob.id, "wrong chat")
        alice.messenger.sendFile(bob.id, "secret.txt") { it.write(content(100)) }
        alice.messenger.send(bob.id, "stays")
        bob.awaitReceived("wrong chat", "secret.txt", "stays")
        withTimeout(20_000) { alice.store.conversations.first { data -> data.messages.any { it.file?.state == FileState.DONE } } }
        alice.awaitDelivered()
        assertEquals(1, bob.directory.listFiles()!!.size)
        val unread = bob.store.conversations.value.contact(alice.id)!!.unread
        for (text in listOf("wrong chat", "secret.txt")) {
            alice.messenger.deleteForEveryone(alice.store.conversations.value.messages.single { it.text == text })
        }
        withTimeout(10_000) { bob.store.conversations.first { bob.received() == listOf("stays") } }
        withTimeout(10_000) { alice.store.conversations.first { it.contact(bob.id)!!.deletions.isEmpty() } }
        assertEquals(listOf("stays"), alice.store.conversations.value.messages.map { it.text })
        assertEquals(0, bob.directory.listFiles()!!.size)
        assertEquals(0, alice.directory.listFiles()!!.size)
        assertEquals(unread - 2, bob.store.conversations.value.contact(alice.id)!!.unread)
    }

    @Test
    fun `a message taken back before it went is never sent, and only the sender can take it back`() = runBlocking<Unit> {
        alice.messenger.addContact(bob.code())
        bob.messenger.addContact(alice.code())
        alice.messenger.send(bob.id, "never mind")
        alice.messenger.deleteForEveryone(alice.store.conversations.value.messages.single())
        assertTrue(alice.store.conversations.value.contact(bob.id)!!.deletions.isEmpty())
        alice.messenger.send(bob.id, "hello")
        alice.transport.start()
        bob.transport.start()
        bob.awaitReceived("hello")
        // Bob asks to remove Alice's own message, under its id: nothing happens.
        bob.messenger.send(alice.id, "hi")
        alice.awaitReceived("hi")
        val theirs = bob.store.conversations.value.messages.single { !it.isOutgoing }
        val forged = theirs.copy(status = MessageStatus.DELIVERED, contactId = alice.id)
        bob.store.update { it.copy(messages = it.messages + forged) }
        bob.messenger.deleteForEveryone(forged)
        withTimeout(10_000) { bob.store.conversations.first { it.contact(alice.id)!!.deletions.isEmpty() } }
        assertEquals(listOf("hi", "hello"), alice.store.conversations.value.messages.map { it.text }.sortedDescending())
    }

    @Test
    fun `files arrive whole and are stored encrypted`() = runBlocking<Unit> {
        introduce()
        for (size in listOf(0, 10, FileStore.BLOCK_SIZE, 3_000_001)) {
            val sent = content(size)
            alice.messenger.sendFile(bob.id, "../report.pdf") { it.write(sent) }
            alice.awaitFile(FileState.DONE)
            val received = bob.awaitFile(FileState.DONE)
            assertEquals("report.pdf", received.text)
            assertArrayEquals(sent, bob.read(received))
            assertEquals(MessageStatus.RECEIVED, received.status)
        }
        val text = "find me if you can".repeat(100)
        alice.messenger.sendFile(bob.id, "a.txt") { it.write(text.toByteArray()) }
        alice.awaitFile(FileState.DONE)
        for (file in (alice.directory.listFiles()!! + bob.directory.listFiles()!!)) {
            assertEquals(-1, String(file.readBytes(), Charsets.ISO_8859_1).indexOf("find me"))
        }
    }

    @Test
    fun `large files wait for a yes, and messages overtake them`() = runBlocking<Unit> {
        val careful = Peer("Carol", autoDownloadLimit = 1000)
        alice.transport.start()
        careful.transport.start()
        alice.messenger.addContact(careful.code())
        careful.messenger.addContact(alice.code())
        alice.messenger.sendFile(careful.id, "film.mp4") { it.write(content(1001)) }
        val offered = careful.awaitFile(FileState.OFFERED)
        alice.messenger.send(careful.id, "have a look")
        withTimeout(10_000) { careful.store.conversations.first { careful.received().size == 2 } }
        assertEquals(0, careful.files.blocks(offered.file!!.stored))
        careful.messenger.downloadFile(offered)
        withTimeout(10_000) { alice.store.conversations.first { it.messages.first().file?.state == FileState.DONE } }
        assertArrayEquals(content(1001), careful.read(offered))
        careful.transport.stop()
    }

    @Test
    fun `an interrupted download goes on where it stopped`() = runBlocking<Unit> {
        introduce()
        val sent = content(20_000_000)
        alice.messenger.sendFile(bob.id, "big.bin") { it.write(sent) }
        withTimeout(10_000) { bob.messenger.transfers.first { it.values.any { blocks -> blocks > 5 } } }
        alice.transport.interrupt()
        alice.transport.stop()
        withTimeout(10_000) { bob.messenger.deliveryIssues.first { it[alice.id] == DeliveryIssue.UNREACHABLE } }
        val stored = bob.store.conversations.value.messages.single().file!!.stored
        val before = bob.files.blocks(stored)
        assertTrue("$before", before in 6 until FileStore.blocksFor(sent.size.toLong()))
        val first = File(bob.directory, stored).readBytes().copyOf(before * FileStore.SEALED_BLOCK_SIZE)

        alice.transport.start()
        val received = bob.awaitFile(FileState.DONE)
        assertArrayEquals(sent, bob.read(received))
        assertArrayEquals(first, File(bob.directory, stored).readBytes().copyOf(first.size))
    }

    @Test
    fun `a deleted file can no longer be fetched and leaves nothing behind`() = runBlocking<Unit> {
        val careful = Peer("Carol", autoDownloadLimit = 0)
        alice.transport.start()
        careful.transport.start()
        alice.messenger.addContact(careful.code())
        careful.messenger.addContact(alice.code())
        alice.messenger.sendFile(careful.id, "oops.txt") { it.write(content(10)) }
        val offered = careful.awaitFile(FileState.OFFERED)
        alice.messenger.deleteFile(alice.store.conversations.value.messages.single())
        assertEquals(0, alice.directory.listFiles()!!.size)
        careful.messenger.downloadFile(offered)
        careful.awaitFile(FileState.GONE)
        assertEquals(0, careful.directory.listFiles()!!.size)
        careful.transport.stop()
    }

    @Test
    fun `removing a contact removes their files, and leftovers go at the next start`() = runBlocking<Unit> {
        introduce()
        alice.messenger.sendFile(bob.id, "a.txt") { it.write(1) }
        bob.awaitFile(FileState.DONE)
        bob.messenger.removeContact(alice.id)
        assertEquals(0, bob.directory.listFiles()!!.size)
        assertNull(bob.sessions.current(alice.id))

        alice.awaitFile(FileState.DONE)
        File(alice.directory, "leftover").writeText("x")
        Peer("Alice", alice.vault, alice.directory)
        assertEquals(1, alice.directory.listFiles()!!.size)
    }

    // --- Requests --------------------------------------------------------------------------------

    private suspend fun Peer.awaitRequest(from: Peer) = withTimeout(10_000) {
        requests.requests.first { all -> all.pending.any { it.id == from.id } }.pending.first { it.id == from.id }
    }

    private suspend fun Peer.awaitRequestSent(to: Peer) = withTimeout(10_000) {
        store.conversations.first { it.contact(to.id)!!.requestSent }
    }

    @Test
    fun `a request waits for an answer, and its message arrives once after that`() = runBlocking<Unit> {
        alice.transport.start()
        bob.transport.start()
        bob.messenger.addContact(alice.code(), note = "It's Bob from work")
        val request = alice.awaitRequest(bob)
        assertEquals("Bob", request.name)
        assertEquals("It's Bob from work", request.note)
        assertEquals(false, request.invited)
        bob.awaitRequestSent(alice)
        assertEquals(emptyList<String>(), alice.received())
        assertEquals(emptyList<Any>(), alice.store.conversations.value.contacts)
        assertNull(alice.sessions.current(bob.id))
        assertEquals(MessageStatus.QUEUED, bob.store.conversations.value.messages.single().status)

        // Asking again brings the latest words.
        bob.messenger.addContact(alice.code(), note = "Bob, remember?")
        withTimeout(10_000) { alice.requests.requests.first { it.pending.single().note == "Bob, remember?" } }

        alice.messenger.acceptRequest(bob.id)
        alice.awaitReceived("It's Bob from work", "Bob, remember?")
        bob.awaitDelivered()
        assertEquals(false, alice.store.conversations.value.contact(bob.id)!!.verified)
        assertEquals(emptyList<Any>(), alice.requests.requests.value.pending)
        alice.messenger.send(bob.id, "Hi")
        bob.awaitReceived("Hi")
    }

    @Test
    fun `accepting reaches someone who sent no message`() = runBlocking<Unit> {
        alice.transport.start()
        bob.transport.start()
        bob.messenger.addContact(alice.code())
        alice.awaitRequest(bob)
        bob.awaitRequestSent(alice)
        alice.messenger.acceptRequest(bob.id)
        withTimeout(10_000) { bob.store.conversations.first { !it.contact(alice.id)!!.awaiting } }
    }

    @Test
    fun `a sender cannot tell whether they were kept, declined, blocked or ignored`() = runBlocking<Unit> {
        alice.transport.start()
        bob.transport.start()
        val closed = Peer("Carol").apply { openRequests = false; transport.start() }
        bob.messenger.addContact(closed.code())
        bob.messenger.addContact(alice.code())
        alice.awaitRequest(bob)
        bob.awaitRequestSent(closed)
        bob.awaitRequestSent(alice)
        alice.messenger.blockRequest(bob.id)
        bob.messenger.addContact(alice.code(), note = "Hello?")
        bob.awaitRequestSent(alice)
        withTimeout(10_000) { bob.messenger.deliveryIssues.first { it[alice.id] == DeliveryIssue.REJECTED } }
        assertEquals(emptyList<Any>(), closed.requests.requests.value.pending)
        assertEquals(emptyList<Any>(), alice.requests.requests.value.pending)
        assertEquals("Bob", RequestStore.open(alice.vault).requests.value.blocked.single().name)
        assertEquals(emptyList<String>(), alice.received())
        closed.transport.stop()
    }

    @Test
    fun `an invitation works once, even when requests are closed`() = runBlocking<Unit> {
        alice.openRequests = false
        alice.transport.start()
        bob.transport.start()
        val carol = Peer("Carol").apply { transport.start() }
        val code = alice.code().copy(invite = alice.messenger.createInvite()!!.token)
        bob.messenger.addContact(ContactCode.parse(code.encode()))
        assertEquals(true, alice.awaitRequest(bob).invited)
        assertEquals(emptyList<Invite>(), alice.requests.requests.value.invites)

        carol.messenger.addContact(code)
        carol.awaitRequestSent(alice)
        assertEquals(listOf(bob.id), alice.requests.requests.value.pending.map { it.id })
        carol.transport.stop()
    }

    @Test
    fun `nothing is downloaded unasked from an unverified contact`() = runBlocking<Unit> {
        alice.transport.start()
        bob.transport.start()
        bob.messenger.addContact(alice.code())
        alice.awaitRequest(bob)
        alice.messenger.acceptRequest(bob.id)
        bob.messenger.sendFile(alice.id, "a.jpg") { it.write(content(1000)) }
        alice.awaitFile(FileState.OFFERED)
        assertTrue(alice.messenger.verify(bob.id, bob.code()))
        bob.messenger.sendFile(alice.id, "b.jpg") { it.write(content(1000)) }
        withTimeout(10_000) { alice.store.conversations.first { data -> data.messages.any { it.text == "b.jpg" && it.file?.state == FileState.DONE } } }
        assertEquals(FileState.OFFERED, alice.store.conversations.value.messages.first { it.text == "a.jpg" }.file!!.state)
    }

    @Test
    fun `other keys end the trust in a verified contact`() = runBlocking<Unit> {
        alice.messenger.addContact(bob.code(), verified = true)
        val impostor = Peer("Bob")
        assertEquals(false, alice.messenger.verify(bob.id, impostor.code()))
        alice.store.conversations.value.contact(bob.id)!!.let { assertTrue(!it.verified && it.keyAlert) }
        alice.messenger.setVerified(bob.id, true)
        assertEquals(false, alice.store.conversations.value.contact(bob.id)!!.keyAlert)

        // Bob's address with keys that are not his.
        alice.messenger.addContact(impostor.code().copy(addresses = bob.code().addresses))
        alice.store.conversations.value.contact(bob.id)!!.let { assertTrue(!it.verified && it.keyAlert) }
        assertEquals(false, alice.store.conversations.value.contact(impostor.id)!!.keyAlert)
    }

    // --- Calls ------------------------------------------------------------------------------------

    private class QuietMedia : CallMedia {
        override fun start(compact: Boolean, voice: com.onionmessenger.app.voice.VoiceDisguise.Preset, onPacket: (ByteArray) -> Unit) =
            object : CallMedia.Session {
                override fun play(packet: ByteArray) = Unit
                override var muted = false
                override var speaker = false
                override var voice = voice
                override fun stop() = Unit
            }
    }

    private class RecordingVideo : CallVideoMedia {
        val received = java.util.concurrent.CopyOnWriteArrayList<ByteArray>()
        val acks = java.util.concurrent.CopyOnWriteArrayList<ByteArray>()
        @Volatile var send: ((ByteArray) -> Unit)? = null
        @Volatile var acknowledge: ((ByteArray) -> Unit)? = null

        override fun start(compact: Boolean, send: (ByteArray) -> Unit, acknowledge: (ByteArray) -> Unit): VideoSession {
            this.send = send
            this.acknowledge = acknowledge
            return object : VideoSession {
                override fun receive(packet: ByteArray) { received += packet }
                override fun acknowledged(ack: ByteArray) { acks += ack }
                override fun stop() = Unit
            }
        }
    }

    private suspend fun connectedCall(caller: Peer, called: Peer) {
        caller.transport.start()
        called.transport.start()
        caller.messenger.addContact(called.code())
        called.messenger.addContact(caller.code())
        caller.messenger.call(called.id)
        withTimeout(20_000) { called.messenger.call.first { it is CallState.Incoming } }
        called.messenger.answer()
        withTimeout(10_000) { caller.messenger.call.first { it is CallState.Active } }
        withTimeout(10_000) { called.messenger.call.first { it is CallState.Active } }
    }

    @Test
    fun `two phones with video exchange pictures and confirmations during a call`() = runBlocking<Unit> {
        val aliceVideo = RecordingVideo()
        val bobVideo = RecordingVideo()
        val alice = Peer("Alice", media = QuietMedia(), video = aliceVideo)
        val bob = Peer("Bob", media = QuietMedia(), video = bobVideo)
        try {
            connectedCall(alice, bob)
            withTimeout(5_000) { alice.messenger.callVideo.first { it != null } }
            withTimeout(5_000) { bob.messenger.callVideo.first { it != null } }
            aliceVideo.send!!(byteArrayOf(2, 0, 1, 9, 9))
            bobVideo.acknowledge!!(byteArrayOf(0, 1, 0))
            withTimeout(5_000) { while (bobVideo.received.isEmpty() || aliceVideo.acks.isEmpty()) kotlinx.coroutines.delay(20) }
            assertArrayEquals(byteArrayOf(2, 0, 1, 9, 9), bobVideo.received.single())
            assertArrayEquals(byteArrayOf(0, 1, 0), aliceVideo.acks.single())
            alice.messenger.hangUp()
            withTimeout(10_000) { bob.messenger.call.first { it is CallState.Ended } }
            assertNull(bob.messenger.callVideo.value)
        } finally {
            alice.transport.stop()
            bob.transport.stop()
        }
    }

    @Test
    fun `a call with a phone without video stays a voice call, both ways`() = runBlocking<Unit> {
        for (videoOnCaller in listOf(true, false)) {
            val caller = Peer("Caller", media = QuietMedia(), video = if (videoOnCaller) RecordingVideo() else null)
            val called = Peer("Called", media = QuietMedia(), video = if (videoOnCaller) null else RecordingVideo())
            try {
                connectedCall(caller, called)
                // Long enough for any video setup to have happened.
                kotlinx.coroutines.delay(500)
                assertNull(caller.messenger.callVideo.value)
                assertNull(called.messenger.callVideo.value)
                assertTrue(caller.messenger.call.value is CallState.Active)
                caller.messenger.hangUp()
                withTimeout(10_000) { called.messenger.call.first { it is CallState.Ended } }
            } finally {
                caller.transport.stop()
                called.transport.stop()
            }
        }
    }

    private val quick = CallTiming(stillHereMillis = 100, lostMillis = 1_000, goodbyeMillis = 300)

    private suspend fun withCall(callerTiming: CallTiming, calledTiming: CallTiming, block: suspend (Peer, Peer) -> Unit) {
        val caller = Peer("Caller", media = QuietMedia(), callTiming = callerTiming)
        val called = Peer("Called", media = QuietMedia(), callTiming = calledTiming)
        try {
            connectedCall(caller, called)
            block(caller, called)
        } finally {
            caller.transport.stop()
            called.transport.stop()
        }
    }

    private suspend fun Peer.ended(withinMillis: Long) =
        withTimeout(withinMillis) { messenger.call.first { it is CallState.Ended } } as CallState.Ended

    @Test
    fun `a call whose connection breaks without a word ends on both phones`() = runBlocking<Unit> {
        withCall(quick, quick) { caller, called ->
            kotlinx.coroutines.delay(300)
            caller.transport.stuck = true
            called.transport.stuck = true
            val ends = listOf(caller, called).map { async(Dispatchers.Default) { it.ended(5_000) } }.map { it.await() }
            assertEquals(listOf(EndReason.LOST, EndReason.LOST), ends.map { it.reason })
        }
    }

    @Test
    fun `a call without any sound goes on, as when both are muted`() = runBlocking<Unit> {
        withCall(quick, quick) { caller, called ->
            kotlinx.coroutines.delay(3_000)
            assertTrue(caller.messenger.call.value is CallState.Active)
            assertTrue(called.messenger.call.value is CallState.Active)
        }
    }

    @Test
    fun `hanging up works at once even if nothing can be sent`() = runBlocking<Unit> {
        withCall(CallTiming(stillHereMillis = 100, lostMillis = 60_000, goodbyeMillis = 300), quick) { caller, called ->
            kotlinx.coroutines.delay(300)
            caller.transport.stuck = true
            called.transport.stuck = true
            kotlinx.coroutines.delay(200)
            caller.messenger.hangUp()
            assertEquals(EndReason.HUNG_UP, caller.ended(2_000).reason)
        }
    }
}
