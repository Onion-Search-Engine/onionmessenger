package com.onionmessenger.app.storage

import com.onionmessenger.app.messenger.MemoryVault
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.GeneralSecurityException

class AppLockTest {
    private var now = 1_000_000L
    private val outer = MemoryVault()
    private fun lock() = AppLock(outer) { now }

    @Test
    fun `without a password the key is kept and found again`() {
        val key = lock().keyWithoutPassword()
        assertNotNull(key)
        assertArrayEquals(key, lock().keyWithoutPassword())
    }

    @Test
    fun `with a password the key is only found with it`() {
        val lock = lock()
        val key = lock.keyWithoutPassword()!!
        lock.setPassword(key, "correct horse")
        val later = lock()
        assertNull(later.keyWithoutPassword())
        assertTrue(later.options.value.hasPassword)
        assertEquals(AppLock.Attempt.Wrong, later.attempt("wrong one"))
        val opened = later.attempt("correct horse") as AppLock.Attempt.Opened
        assertArrayEquals(key, opened.key)
        // The stored lock does not contain the key in the clear.
        val stored = outer.read(AppLock.ENTRY)!!.decodeToString()
        assertFalse(stored.contains(java.util.Base64.getEncoder().encodeToString(key)))
    }

    @Test
    fun `removing the password keeps the same key and drops the PIN`() {
        val lock = lock()
        val key = lock.keyWithoutPassword()!!
        lock.setPassword(key, "correct horse")
        lock.setEmergencyPin("2468")
        lock.removePassword(key)
        assertArrayEquals(key, lock().keyWithoutPassword())
        assertFalse(lock().options.value.hasEmergencyPin)
    }

    @Test
    fun `the emergency PIN is recognised`() {
        val lock = lock()
        val key = lock.keyWithoutPassword()!!
        lock.setPassword(key, "correct horse")
        lock.setEmergencyPin("2468")
        assertEquals(AppLock.Attempt.Emergency, lock().attempt("2468"))
        assertTrue(lock.isEmergencyPin("2468"))
        assertFalse(lock.isEmergencyPin("correct horse"))
    }

    @Test
    fun `wrong attempts are slowed down, also across restarts`() {
        val lock = lock()
        lock.setPassword(lock.keyWithoutPassword()!!, "correct horse")
        repeat(4) { assertEquals(AppLock.Attempt.Wrong, lock.attempt("nope$it")) }
        val wait = lock.attempt("nope") as AppLock.Attempt.Wait
        assertEquals(now + 30_000, wait.until)
        // Even the right password waits, and a restart changes nothing.
        assertTrue(lock().attempt("correct horse") is AppLock.Attempt.Wait)
        now += 30_001
        assertTrue(lock().attempt("correct horse") is AppLock.Attempt.Opened)
        assertEquals(AppLock.Attempt.Wrong, lock().attempt("nope"))
    }

    @Test
    fun `too many wrong passwords in a row erase, if chosen`() {
        val lock = lock()
        val key = lock.keyWithoutPassword()!!
        assertThrows(IllegalArgumentException::class.java) { lock.setWipeAfter(5) }
        lock.setPassword(key, "correct horse")
        lock.setWipeAfter(5)
        assertEquals(5, lock().options.value.wipeAfter)
        repeat(3) { assertEquals(AppLock.Attempt.Wrong, lock.attempt("nope$it")) }
        // The right password starts the count again.
        assertTrue(lock.attempt("correct horse") is AppLock.Attempt.Opened)
        repeat(4) { assertEquals(AppLock.Attempt.Wrong, lock().attempt("nope$it")) }
        assertEquals(AppLock.Attempt.Emergency, lock().attempt("nope"))
        // Removing the password removes the limit too.
        val other = AppLock(MemoryVault()) { now }
        val otherKey = other.keyWithoutPassword()!!
        other.setPassword(otherKey, "correct horse")
        other.setWipeAfter(10)
        other.removePassword(otherKey)
        assertNull(other.options.value.wipeAfter)
    }

    @Test
    fun `sealed entries need the key, and old ones are moved over`() {
        outer.write("profile", "old data".toByteArray())
        val key = ByteArray(32) { it.toByte() }
        val sealed = SealedVault(outer, key)
        assertThrows(GeneralSecurityException::class.java) { sealed.read("profile") }
        sealed.migrate("profile")
        sealed.migrate("profile")
        assertEquals("old data", sealed.read("profile")!!.decodeToString())
        assertFalse(outer.read("profile")!!.decodeToString().contains("old data"))
        // Another key, or the entry under another name, does not open it.
        assertThrows(GeneralSecurityException::class.java) { SealedVault(outer, ByteArray(32)).read("profile") }
        outer.write("other", outer.read("profile")!!)
        assertThrows(GeneralSecurityException::class.java) { sealed.read("other") }
    }

    @Test
    fun `the cover password opens a key of its own, and goes with the password`() {
        val lock = lock()
        val key = lock.keyWithoutPassword()!!
        lock.setPassword(key, "correct horse")
        val coverKey = lock.setCover("1357")
        assertFalse(coverKey.contentEquals(key))
        val later = lock()
        assertTrue(later.options.value.hasCover)
        val cover = later.attempt("1357") as AppLock.Attempt.Opened
        assertTrue(cover.cover)
        assertArrayEquals(coverKey, cover.key)
        val own = later.attempt("correct horse") as AppLock.Attempt.Opened
        assertFalse(own.cover)
        assertTrue(later.isCoverPassword("1357"))
        later.removePassword(key)
        assertFalse(lock().options.value.hasCover)
    }

    @Test
    fun `tries from the disguise screens are neither counted nor slowed down`() {
        val lock = lock()
        val key = lock.keyWithoutPassword()!!
        lock.setPassword(key, "correct horse")
        lock.setWipeAfter(5)
        repeat(20) { assertEquals(AppLock.Attempt.Wrong, lock.attempt("12345$it", counted = false)) }
        assertTrue(lock.attempt("correct horse", counted = false) is AppLock.Attempt.Opened)
        lock.setEmergencyPin("2468")
        assertEquals(AppLock.Attempt.Emergency, lock.attempt("2468", counted = false))
        // Counted ones still are.
        repeat(4) { assertEquals(AppLock.Attempt.Wrong, lock.attempt("nope$it")) }
    }

    @Test
    fun `the deadline for not opening follows the last opening`() {
        val lock = lock()
        assertNull(lock.idleDeadline())
        lock.setIdle(7, erase = true)
        assertEquals(now + 7 * AppLock.DAY, lock.idleDeadline())
        now += 30 * 60_000L
        lock.opened()
        // Not written more than once an hour.
        assertEquals(now - 30 * 60_000L + 7 * AppLock.DAY, lock().idleDeadline())
        now += 2 * 60 * 60_000L
        lock.opened()
        assertEquals(now + 7 * AppLock.DAY, lock().idleDeadline())
        assertTrue(lock().options.value.idleErase)
        lock.setIdle(null, erase = false)
        assertNull(lock().idleDeadline())
    }

    @Test
    fun `the panic action and the connected panic app are kept`() {
        val lock = lock()
        assertEquals(AppLock.PanicAction.LOCK, lock.options.value.panicAction)
        lock.setPanicAction(AppLock.PanicAction.ERASE)
        lock.setPanicTrigger("info.guardianproject.ripple")
        assertEquals(AppLock.PanicAction.ERASE, lock().options.value.panicAction)
        assertEquals("info.guardianproject.ripple", lock().options.value.panicTrigger)
    }

    @Test
    fun `coming back from the app's own file picker does not lock, unless it took long`() {
        val options = AppLock.Options(hasPassword = true, autoLockSeconds = 0)
        val away = 1_000_000L
        assertTrue(AppLock.locksOnReturn(options, away, away + 5_000, expectedReturn = false))
        assertFalse(AppLock.locksOnReturn(options, away, away + 60_000, expectedReturn = true))
        assertTrue(AppLock.locksOnReturn(options, away, away + AppLock.RETURN_GRACE, expectedReturn = true))
        assertFalse(AppLock.locksOnReturn(options.copy(hasPassword = false), away, away + 5_000, expectedReturn = false))
        assertFalse(AppLock.locksOnReturn(options.copy(autoLockSeconds = 60), away, away + 5_000, expectedReturn = false))
    }
}
