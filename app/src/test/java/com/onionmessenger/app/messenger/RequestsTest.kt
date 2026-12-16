package com.onionmessenger.app.messenger

import com.onionmessenger.app.contacts.ContactCode
import com.onionmessenger.app.contacts.SafetyNumber
import com.onionmessenger.app.crypto.DecryptionException
import com.onionmessenger.app.crypto.Identity
import com.onionmessenger.app.crypto.RatchetKeys
import com.onionmessenger.app.transport.TransportAddress
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

/** What strangers may and may not do. */
class RequestsTest {
    private val start = 1_000_000_000L
    private val hour = 60 * 60 * 1000L

    private fun request(id: String, note: String = "") = ContactRequest(id, "Name", emptyList(), "", "", note, start)

    private fun Requests.ask(id: String, at: Long = start, token: String? = null, open: Boolean = true) =
        receive(request(id), token, open, at)

    @Test
    fun `one sender gets through three times a day`() {
        var all = Requests()
        repeat(3) { all = all.ask("a", start + it).without("a") }
        assertEquals(3, all.arrivals.size)
        assertSame(all, all.ask("a", start + hour))
        assertEquals(1, all.ask("b", start + hour).pending.size)
        assertEquals(1, all.ask("a", start + 24 * hour + 5).pending.size)
    }

    @Test
    fun `a flood of new keys is held back, but not an invitation`() {
        var all = Requests()
        repeat(1000) { all = all.ask("sender $it", start + it) }
        assertEquals(Requests.MAX_PER_HOUR, all.pending.size)
        // Patience does not help either.
        repeat(1000) { all = all.ask("patient $it", start + it * hour / 4) }
        assertEquals(Requests.MAX_PENDING, all.pending.size)
        assertTrue(all.arrivals.size <= 24 * Requests.MAX_PER_HOUR)

        val now = start + 300 * hour
        val invite = Invite.create(now)
        all = all.copy(invites = listOf(invite)).ask("friend", now, invite.token, open = false)
        assertTrue(all.pending.single { it.id == "friend" }.invited)
    }

    @Test
    fun `a block outlasts everything, invitations too`() {
        val invite = Invite.create(start)
        val all = Requests(invites = listOf(invite)).ask("a").block("a")
        assertEquals(0, all.pending.size)
        assertSame(all, all.ask("a", start + 1000 * hour))
        assertSame(all, all.ask("a", token = invite.token))
        assertEquals(1, all.unblock("a").ask("a").pending.size)
    }

    @Test
    fun `an invitation ends with its use, its time or its withdrawal`() {
        val invite = Invite.create(start)
        val all = Requests(invites = listOf(invite))
        val used = all.ask("a", token = invite.token, open = false)
        assertEquals(listOf(true), used.pending.map { it.invited })
        // A replay by someone else, and a repetition after a lost confirmation.
        assertSame(used, used.ask("b", token = invite.token, open = false))
        assertSame(used, used.ask("a", token = invite.token, open = false))
        assertEquals(false, used.ask("b", token = invite.token).pending.single { it.id == "b" }.invited)
        // Also after the request was declined.
        assertEquals(0, used.without("a").ask("a", token = invite.token, open = false).pending.size)

        assertEquals(0, all.ask("a", start + 24 * hour, invite.token, open = false).pending.size)
        assertEquals(0, all.ask("a", start - 1, invite.token, open = false).pending.size)
        assertEquals(0, all.copy(invites = emptyList()).ask("a", token = invite.token, open = false).pending.size)
        assertEquals(0, all.ask("a", token = Invite.create(start).token, open = false).pending.size)
    }

    @Test
    fun `two at the same moment cannot share an invitation`() = runBlocking {
        val store = RequestStore.open(MemoryVault())
        val invite = Invite.create(start)
        store.update { it.copy(invites = listOf(invite)) }
        List(50) { number -> async(kotlinx.coroutines.Dispatchers.Default) { store.update { it.ask("$number", token = invite.token, open = false) } } }.awaitAll()
        assertEquals(1, store.requests.value.pending.size)
    }

    @Test
    fun `a backup keeps blocks but brings back no invitation`() = runBlocking {
        val keys = Identity.generate().publicKeys
        val vault = MemoryVault()
        val store = RequestStore.open(vault)
        val body = RequestBody(null, "Eve", listOf(TransportAddress("tor", "x")), "Hello")
        store.update {
            Requests(listOf(ContactRequest.of(keys, body, start)), listOf(BlockedSender("b", "Spam")), listOf(Invite.create(start)))
        }
        val target = MemoryVault()
        target.write(RequestStore.ENTRY, store.export(includeMessages = false))
        val restored = RequestStore.open(target).requests.value
        assertEquals("Spam", restored.blocked.single().name)
        assertEquals("", restored.pending.single().note)
        assertEquals(keys.fingerprint, restored.pending.single().toContact().fingerprint)
        assertEquals(emptyList<Invite>(), restored.invites)
    }

    @Test
    fun `a sealed request opens once, for the recipient, and proves its sender`() {
        val alice = Identity.generate()
        val bob = Identity.generate()
        val binding = ByteArray(32) { 7 }
        val offer = RatchetKeys.generate()
        val sealed = SessionStore(MemoryVault(), bob).sealOnce(alice.publicKeys, offer.public, binding, "hi".toByteArray())
        val recipient = SessionStore(MemoryVault(), alice)
        assertEquals("hi", recipient.openOnce(bob.publicKeys, sealed, offer, binding).decodeToString())

        fun refused(block: () -> Unit) { assertThrows(DecryptionException::class.java) { block() } }
        // Replayed on another connection.
        refused { recipient.openOnce(bob.publicKeys, sealed, RatchetKeys.generate(), binding) }
        refused { recipient.openOnce(bob.publicKeys, sealed, offer, ByteArray(32)) }
        // Passed off as someone else's.
        val eve = Identity.generate().publicKeys
        refused { recipient.openOnce(eve, sealed, offer, binding) }
        refused { recipient.openOnce(eve, Envelope(eve.fingerprint, sealed.session, sealed.opening, sealed.message), offer, binding) }
    }

    @Test
    fun `malformed requests are refused`() {
        val good = RequestBody(null, "Bob", listOf(TransportAddress("tor", "x")), "two\nlines")
        RequestBody.decode(good.encode()).let {
            assertEquals("two\nlines", it.note)
            assertEquals(good.addresses, it.addresses)
        }
        for (bad in listOf("", "\nBob", "\nBob\n-1\n", "\nBob\n9\n", "\nBob\n2\ntor:x\n", "\n \n0\n", "\nBob\n0\n" + "x".repeat(201))) {
            assertThrows(bad, IOException::class.java) { RequestBody.decode(bad) }
        }
    }

    @Test
    fun `a code carries an invitation`() {
        val code = ContactCode("Alice", emptyList(), Identity.generate().fingerprint)
        val invited = code.copy(invite = Invite.create(start).token)
        assertEquals(invited, ContactCode.parse(invited.encode()))
        assertEquals(code, ContactCode.parse(code.encode()))
        assertThrows(IllegalArgumentException::class.java) { code.copy(invite = "short") }
    }

    @Test
    fun `the safety number is the same on both sides and different for anyone else`() {
        val (a, b, c) = List(3) { Identity.generate().fingerprint }
        assertEquals(SafetyNumber.of(a, b), SafetyNumber.of(b, a))
        assertNotEquals(SafetyNumber.of(a, b), SafetyNumber.of(a, c))
        assertEquals(12, SafetyNumber.of(a, b).size)
        assertTrue(SafetyNumber.of(a, b).all { it.matches(Regex("[0-9]{5}")) })
    }
}
