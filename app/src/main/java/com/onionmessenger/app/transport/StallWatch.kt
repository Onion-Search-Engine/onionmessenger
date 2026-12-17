package com.onionmessenger.app.transport

import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Notices a transport that keeps connecting without ever becoming ready, as Tor does where it is
 * blocked. [stalled] stays true until the transport is ready or [reset] is called, so that a
 * restart does not hide the problem.
 */
class StallWatch(private val after: Long) {
    private val _stalled = MutableStateFlow(false)
    val stalled: StateFlow<Boolean> = _stalled.asStateFlow()

    /** Runs until cancelled. [onStall] is called each time the transport has been starting for [after]. */
    suspend fun watch(states: Flow<TransportState>, onStall: () -> Unit) = coroutineScope {
        var timer: Job? = null
        states.collect { state ->
            when (state) {
                is TransportState.Starting -> if (timer?.isActive != true) {
                    timer = launch {
                        delay(after)
                        _stalled.value = true
                        onStall()
                    }
                }
                else -> {
                    timer?.cancel()
                    timer = null
                    if (state == TransportState.Ready) _stalled.value = false
                }
            }
        }
    }

    /** The user changed something, so the old verdict no longer holds. */
    fun reset() {
        _stalled.value = false
    }
}
