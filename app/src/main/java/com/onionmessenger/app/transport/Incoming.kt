package com.onionmessenger.app.transport

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import java.io.IOException
import java.net.Socket

private const val MAX_INCOMING = 16
private const val ACCEPT_RETRY_DELAY = 100L

/**
 * Accepts connections until [isOpen] turns false, handling a limited number at once. Strangers can
 * connect, so nothing a single connection does may ever take the app down.
 */
internal fun CoroutineScope.acceptConnections(
    isOpen: () -> Boolean,
    accept: () -> Connection,
    handle: suspend (Connection) -> Unit,
    onError: (Throwable) -> Unit,
): Job = launch(Dispatchers.IO) {
    val slots = Semaphore(MAX_INCOMING)
    while (isOpen()) {
        slots.acquire()
        val connection = try {
            accept()
        } catch (_: IOException) {
            slots.release()
            delay(ACCEPT_RETRY_DELAY)
            continue
        }
        launch {
            try {
                connection.use { handle(it) }
            } catch (_: IOException) {
                // A peer hung up or spoke nonsense. Nothing to do for this connection.
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onError(e)
            } finally {
                slots.release()
            }
        }
    }
}

internal class SocketConnection(private val socket: Socket) : Connection {
    override val input = socket.getInputStream()
    override val output = socket.getOutputStream()
    override fun close() = socket.close()
}
