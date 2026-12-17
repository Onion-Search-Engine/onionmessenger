package com.onionmessenger.app.messenger

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.nio.ByteBuffer
import java.util.UUID

class ProtocolPayloadTest {
    private val id = UUID.randomUUID()

    @Test
    fun `answers and new kinds survive a round trip`() {
        val quoted = UUID.randomUUID()
        val reply = MessagePayload.decode(MessagePayload(id, 5, "yes", replyTo = quoted).encode())
        assertEquals(MessagePayload(id, 5, "yes", MessagePayload.Kind.TEXT, quoted), reply)
        val delete = MessagePayload.decode(MessagePayload(id, 5, quoted.toString(), MessagePayload.Kind.DELETE).encode())
        assertEquals(MessagePayload.Kind.DELETE, delete.kind)
        assertEquals(quoted.toString(), delete.text)
        val plain = MessagePayload.decode(MessagePayload(id, 5, "x".repeat(MessagePayload.MAX_TEXT_BYTES), replyTo = quoted).encode())
        assertEquals(quoted, plain.replyTo)
    }

    @Test
    fun `earlier versions see a plain text and an ignored confirmation`() {
        // What 0.16 reads: the kind byte and the text, nothing after it.
        val reply = MessagePayload(id, 5, "yes", replyTo = UUID.randomUUID()).encode()
        assertEquals(MessagePayload.Kind.TEXT.ordinal, reply[1].toInt())
        val delete = MessagePayload(id, 5, "gone", MessagePayload.Kind.DELETE).encode()
        assertEquals(MessagePayload.Kind.FILE_RECEIVED.ordinal, delete[1].toInt())
        val length = ByteBuffer.wrap(delete, 26, 4).int
        assertEquals("gone", delete.decodeToString(30, 30 + length))
    }

    @Test
    fun `payloads without extra, and kinds from later versions, are read`() {
        val old = MessagePayload(id, 5, "hi").encode()
        assertNull(MessagePayload.decode(old).replyTo)
        val later = old.copyOf().also { it[1] = 42 }
        assertEquals(MessagePayload.Kind.UNKNOWN, MessagePayload.decode(later).kind)
        val laterNew = MessagePayload(id, 5, "x", MessagePayload.Kind.DELETE).encode().also { it[2 + 16 + 8 + 4 + 1 + 1] = 77 }
        assertEquals(MessagePayload.Kind.UNKNOWN, MessagePayload.decode(laterNew).kind)
    }

    @Test
    fun `a call's features reach later versions and leave earlier ones alone`() {
        val call = MessagePayload(id, 5, id.toString(), MessagePayload.Kind.CALL, features = CallFeatures.VIDEO).encode()
        val read = MessagePayload.decode(call)
        assertEquals(MessagePayload.Kind.CALL, read.kind)
        assertEquals(id.toString(), read.text)
        assertEquals(CallFeatures.VIDEO, read.features)
        // A 0.19 caller sent none: the padding after its extra is zeros.
        assertEquals(0, MessagePayload.decode(MessagePayload(id, 5, id.toString(), MessagePayload.Kind.CALL).encode()).features)
        val quoted = UUID.randomUUID()
        val both = MessagePayload.decode(MessagePayload(id, 5, "x", replyTo = quoted, features = 3).encode())
        assertEquals(quoted, both.replyTo)
        assertEquals(3, both.features)
    }
}
