package com.onionmessenger.app.transport

import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.Closeable
import java.util.concurrent.atomic.AtomicLong

/**
 * Runs blocking I/O on [resource], closing it after [timeoutMillis] or on cancellation. Blocking
 * stream calls ignore coroutine cancellation, and closing is the only way to interrupt them.
 * [block] can start the time anew by calling its parameter.
 * On success the resource is left open.
 */
internal suspend fun <T> closingOnTimeout(
    resource: Closeable,
    timeoutMillis: Long,
    block: suspend (extend: () -> Unit) -> T,
): T = coroutineScope {
    var finished = false
    val lastSign = AtomicLong(System.nanoTime())
    // Undispatched, so it is already armed if we are cancelled straight away.
    val watchdog = launch(Dispatchers.Default, CoroutineStart.UNDISPATCHED) {
        try {
            while (true) {
                val left = timeoutMillis - (System.nanoTime() - lastSign.get()) / 1_000_000
                if (left <= 0) break
                delay(left)
            }
        } finally {
            if (!finished) runCatching { resource.close() }
        }
    }
    try {
        withContext(Dispatchers.IO) { block { lastSign.set(System.nanoTime()) } }.also { finished = true }
    } finally {
        watchdog.cancel()
    }
}
