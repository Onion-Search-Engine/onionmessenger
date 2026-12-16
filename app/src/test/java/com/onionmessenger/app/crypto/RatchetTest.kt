package com.onionmessenger.app.crypto

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class RatchetTest {
    private val alice = Identity.generate()
    private val bob = Identity.generate()
    private val binding = ByteArray(32) { 7 }
    private val context = "alice>bob".toByteArray()

    /** One side of a session that stores its state after every step, as the app does. */
    private inner class Side(var state: Ratchet) {
        fun seal(text: String): ByteArray = state.encrypt(text.toByteArray(), context).run {
            state = Ratchet.decode(next.encode())
            message
        }

        fun open(message: ByteArray): String = state.decrypt(message, context).run {
            state = Ratchet.decode(next.encode())
            plaintext.decodeToString()
        }

        fun snapshot() = Side(Ratchet.decode(state.encode()))
    }

    private fun session(
        initiator: Identity = alice, claimed: PublicKeys = initiator.publicKeys, responderBinding: ByteArray = binding,
    ): Pair<Side, Side> {
        val offer = RatchetKeys.generate()
        val started = Ratchet.start(initiator, bob.publicKeys, offer.public, binding)
        return Side(started.ratchet) to Side(Ratchet.accept(bob, claimed, offer, started.opening, responderBinding))
    }

    private fun assertRefused(side: Side, message: ByteArray) {
        assertThrows(DecryptionException::class.java) { side.open(message) }
    }

    @Test
    fun `a conversation flows both ways`() {
        val (a, b) = session()
        for (round in 1..5) {
            repeat(round) { assertEquals("a$round$it 🧅", b.open(a.seal("a$round$it 🧅"))) }
            repeat(3) { assertEquals("b$round$it", a.open(b.seal("b$round$it"))) }
        }
        assertEquals(Ratchet.OVERHEAD + 5, a.seal("12345").size)
    }

    @Test
    fun `every modified byte is refused and does no harm`() {
        val (a, b) = session()
        val message = a.seal("pay 10")
        for (index in message.indices step 7) {
            assertRefused(b, message.copyOf().also { it[index] = (it[index].toInt() xor 1).toByte() })
        }
        for (size in listOf(0, 1, Ratchet.OVERHEAD - 1, message.size - 1, message.size + 1)) assertRefused(b, message.copyOf(size))
        assertThrows(DecryptionException::class.java) { b.state.decrypt(message, "bob>alice".toByteArray()) }
        assertEquals("pay 10", b.open(message))
    }

    @Test
    fun `replays are refused`() {
        val (a, b) = session()
        val first = a.seal("1")
        val second = a.seal("2")
        b.open(second)
        b.open(first)
        assertRefused(b, first)
        assertRefused(b, second)
        a.open(b.seal("reply"))
        b.open(a.seal("3"))
        assertRefused(b, first)
        assertRefused(b, second)
    }

    @Test
    fun `messages may arrive late and out of order, also across key changes`() {
        val (a, b) = session()
        val early = List(5) { a.seal("$it") }
        assertEquals("3", b.open(early[3]))
        a.open(b.seal("reply"))
        val later = List(3) { a.seal("later $it") }
        assertEquals("later 2", b.open(later[2]))
        for (i in listOf(4, 0, 2, 1)) assertEquals("$i", b.open(early[i]))
        assertEquals("later 0", b.open(later[0]))
    }

    @Test
    fun `the keys of missing messages are limited in number and lifetime`() {
        val (a, b) = session()
        b.open(a.seal("start"))
        val lost = a.seal("lost")
        b.open(a.seal("after"))
        repeat(Ratchet.MAX_AGE + 1) { a.open(b.seal("b")); b.open(a.seal("a")) }
        assertRefused(b, lost)
        repeat(Ratchet.MAX_SKIP + 1) { a.seal("lost too") }
        assertRefused(b, a.seal("too far ahead"))
    }

    @Test
    fun `a stolen state does not open earlier messages`() {
        val (a, b) = session()
        val recorded = List(3) { a.seal("secret $it") }
        recorded.forEach(b::open)
        val reply = b.seal("answer")
        a.open(reply)
        // Everything both phones hold now.
        val thieves = listOf(a.snapshot(), b.snapshot())
        for (thief in thieves) (recorded + reply).forEach { assertRefused(thief, it) }
    }

    @Test
    fun `a stolen state is useless after one exchange`() {
        val (a, b) = session()
        b.open(a.seal("hello"))
        a.open(b.seal("hi"))
        val thief = b.snapshot()
        // The thief can follow the next message, but not once Bob has answered with new keys.
        val next = a.seal("still readable")
        assertEquals("still readable", thief.snapshot().open(next))
        b.open(next)
        a.open(b.seal("new keys"))
        val healed = a.seal("private again")
        assertRefused(thief, healed)
        thief.open(next)
        assertRefused(thief, healed)
        assertEquals("private again", b.open(healed))
    }

    @Test
    fun `only the two identities can start a session`() {
        val mallory = Identity.generate()
        val (forger, victim) = session(initiator = mallory, claimed = alice.publicKeys)
        assertRefused(victim, forger.seal("I am Alice"))
        // Having Bob's own keys does not help to impersonate Alice to him.
        val offer = RatchetKeys.generate()
        val fake = Ratchet.start(bob, bob.publicKeys, offer.public, binding)
        assertRefused(Side(Ratchet.accept(bob, alice.publicKeys, offer, fake.opening, binding)), Side(fake.ratchet).seal("I am Alice"))
        // Nor does moving the opening to another connection.
        val (a, moved) = session(responderBinding = ByteArray(32))
        assertRefused(moved, a.seal("hello"))
    }

    @Test
    fun `identical messages look unrelated`() {
        val (a, _) = session()
        val first = a.seal("same")
        val second = a.seal("same")
        assertFalse(first.takeLast(20) == second.takeLast(20))
        assertTrue(first.size == second.size)
    }
}
