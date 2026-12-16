package com.onionmessenger.app.crypto

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.ExecutionException
import java.util.concurrent.Executors

class SecureChannelTest {
    private val bob = Identity.generate()
    private val mallory = Identity.generate()

    /** Runs both ends over a socket and returns all bytes that crossed the wire. */
    private fun connect(
        responder: (InputStream, OutputStream) -> Unit,
        dialler: (InputStream, OutputStream) -> Unit,
    ): ByteArray {
        val wire = ByteArrayOutputStream()
        val executor = Executors.newSingleThreadExecutor()
        ServerSocket(0, 1, InetAddress.getLoopbackAddress()).use { server ->
            val remote = executor.submit {
                server.accept().use { responder(it.getInputStream(), Tap(it.getOutputStream(), wire)) }
            }
            try {
                Socket(server.inetAddress, server.localPort).use {
                    dialler(it.getInputStream(), Tap(it.getOutputStream(), wire))
                }
                remote.get()
            } catch (e: ExecutionException) {
                throw e.cause!!
            } finally {
                executor.shutdown()
            }
        }
        return wire.toByteArray()
    }

    private class Tap(private val out: OutputStream, private val copy: ByteArrayOutputStream) : OutputStream() {
        override fun write(b: Int) = write(byteArrayOf(b.toByte()))
        override fun write(b: ByteArray, off: Int, len: Int) {
            synchronized(copy) { copy.write(b, off, len) }
            out.write(b, off, len)
        }
        override fun flush() = out.flush()
    }

    private fun honestResponder(identity: Identity) = { input: InputStream, output: OutputStream ->
        val channel = SecureChannel.accept(input, output, identity.fingerprint, 4096)
        channel.acceptProof(identity, channel.receive()!!)
        while (true) channel.send(channel.receive() ?: break)
    }

    @Test
    fun `records travel both ways and nothing identifying is visible`() {
        val secret = "identity of Alice".toByteArray()
        val wire = connect(honestResponder(bob)) { input, output ->
            val channel = SecureChannel.dial(input, output, bob.fingerprint, 4096)
            channel.authenticate(bob.publicKeys, channel::send) {
                channel.send(secret)
                assertArrayEquals(secret, channel.receive())
            }
            repeat(3) {
                channel.send(byteArrayOf(it.toByte()))
                assertArrayEquals(byteArrayOf(it.toByte()), channel.receive())
            }
        }
        for (hidden in listOf(secret, bob.fingerprint.bytes, bob.publicKeys.x25519, bob.publicKeys.mlKem)) {
            assertFalse(wire.contains(hidden))
        }
        assertTrue(wire.contains("OMSG".toByteArray()))
    }

    @Test
    fun `without the right contact code the channel does not open`() {
        assertThrows(IOException::class.java) {
            connect(honestResponder(bob)) { input, output ->
                SecureChannel.dial(input, output, mallory.fingerprint, 4096)
            }
        }
    }

    @Test
    fun `an impostor who knows the contact code cannot read past authentication`() {
        var leaked: ByteArray? = null
        assertThrows(IOException::class.java) {
            connect({ input, output ->
                // Mallory has Bob's code, so the first step succeeds, but not his private keys.
                val channel = SecureChannel.accept(input, output, bob.fingerprint, 4096)
                channel.acceptProof(mallory, channel.receive()!!)
                leaked = channel.receive()
            }) { input, output ->
                val channel = SecureChannel.dial(input, output, bob.fingerprint, 4096)
                channel.authenticate(bob.publicKeys, channel::send) {
                    channel.send("I am Alice".toByteArray())
                    channel.receive() ?: throw IOException("closed")
                }
            }
        }
        assertTrue(leaked == null)
    }

    private fun ByteArray.contains(part: ByteArray) =
        (0..size - part.size).any { start -> part.indices.all { this[start + it] == part[it] } }
}
