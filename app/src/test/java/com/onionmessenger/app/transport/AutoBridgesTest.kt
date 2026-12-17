package com.onionmessenger.app.transport

import com.onionmessenger.app.messenger.MemoryVault
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AutoBridgesTest {
    private val hour = 3_600_000L
    private val answer = Moat.Answer(
        listOf(Moat.Option("webtunnel", listOf("webtunnel 192.0.2.1:443 url=https://example.org/x")), Moat.Option("snowflake", emptyList())),
        "ir",
    )

    @Test
    fun `asks when it knows nothing, and not again too soon`() {
        val empty = AutoBridges()
        assertTrue(empty.shouldAsk(10 * hour))
        val failed = empty.unanswered(10 * hour)
        assertFalse(failed.shouldAsk(10 * hour + 60_000))
        assertTrue(failed.shouldAsk(11 * hour))
        assertEquals(AutoBridges.FALLBACK, failed.options)
    }

    @Test
    fun `puts Moat's options first and keeps the rest as fallback`() {
        val state = AutoBridges().answered(answer, null, 10 * hour)
        assertEquals(listOf("webtunnel", "snowflake", "obfs4", "meek"), state.options.map { it.type })
        assertEquals("ir", state.country)
        assertFalse(state.shouldAsk(11 * hour))
        assertTrue(state.shouldAsk(10 * hour + AutoBridges.MAX_AGE + 1))
    }

    @Test
    fun `moves on when stalled, and asks again after the last`() {
        var state = AutoBridges().answered(answer, null, 10 * hour)
        repeat(3) { state = state.next() }
        assertEquals("meek", state.choice?.type)
        state = state.next()
        assertEquals(0, state.current)
        assertTrue(state.stale)
        assertTrue(state.shouldAsk(10 * hour + AutoBridges.RETRY_AFTER))
    }

    @Test
    fun `keeps the previous answer when Moat cannot be reached`() {
        val known = AutoBridges().answered(answer, mapOf("obfs4" to listOf("x")), 10 * hour).next()
        val later = known.unanswered(20 * hour)
        assertEquals(known.options, later.options)
        assertEquals(1, later.current)
        assertEquals(mapOf("obfs4" to listOf("x")), later.builtin)
    }

    @Test
    fun `survives a restart`() {
        val vault = MemoryVault()
        AutoBridgesStore(vault).update { it.answered(answer, null, 5L) }
        assertEquals("ir", AutoBridgesStore(vault).state.value.country)
    }

    @Test
    fun `notices a start that never finishes`() = runTest {
        val states = MutableStateFlow<TransportState>(TransportState.Stopped)
        val watch = StallWatch(1_000)
        var calls = 0
        val job = launch { watch.watch(states) { calls++ } }
        runCurrent()
        states.value = TransportState.Starting(10)
        runCurrent()
        states.value = TransportState.Starting(20)
        advanceTimeBy(999)
        assertFalse(watch.stalled.value)
        advanceTimeBy(2)
        assertTrue(watch.stalled.value)
        assertEquals(1, calls)
        // A restart keeps the verdict; only success clears it.
        states.value = TransportState.Stopped
        runCurrent()
        assertTrue(watch.stalled.value)
        states.value = TransportState.Ready
        runCurrent()
        assertFalse(watch.stalled.value)
        job.cancel()
    }
}
