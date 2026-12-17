package com.onionmessenger.app.transport

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.DataInputStream
import java.io.IOException
import java.net.ServerSocket
import kotlin.concurrent.thread

class MoatTest {
    private val fingerprint = "0123456789ABCDEF0123456789ABCDEF01234567"
    private val webtunnel = "webtunnel [2001:db8::1]:443 $fingerprint url=https://example.org/abc ver=0.0.1"
    private val obfs4 = "obfs4 192.0.2.1:443 $fingerprint cert=abc iat-mode=0"

    @Test
    fun `reads the recommended bridges in order`() {
        val answer = Moat.parseAnswer(
            """{"settings":[
                {"bridges":{"type":"webtunnel","source":"bridgedb","bridge_strings":["$webtunnel","not a bridge"]}},
                {"bridges":{"type":"snowflake","source":"builtin","bridge_strings":["snowflake 192.0.2.3:80 $fingerprint"]}},
                {"bridges":{"type":"obfs4","source":"bridgedb","bridge_strings":["junk"]}}
            ],"country":"ir"}""",
        )
        assertEquals(listOf("webtunnel", "snowflake"), answer.options.map { it.type })
        assertEquals(listOf(webtunnel), answer.options[0].lines)
        // Built-in bridges come from the app's own copy.
        assertEquals(emptyList<String>(), answer.options[1].lines)
        assertEquals("ir", answer.country)
    }

    @Test
    fun `an empty answer means no bridge is needed`() {
        val answer = Moat.parseAnswer("""{"settings":[],"country":"it"}""")
        assertTrue(answer.options.isEmpty())
        assertNull(Moat.parseAnswer("""{"settings":[],"country":"<b>"}""").country)
    }

    @Test
    fun `errors come in the body`() {
        val error = assertThrows(Moat.Refused::class.java) {
            Moat.parseAnswer("""{"errors":[{"code":406,"detail":"Could not find country code"}]}""")
        }
        assertEquals(406, error.code)
    }

    @Test
    fun `keeps only valid built-in lines`() {
        assertEquals(
            mapOf("obfs4" to listOf(obfs4)),
            Moat.parseBuiltin("""{"obfs4":["$obfs4","bad"],"meek-azure":["also bad"],"snowflake":[]}"""),
        )
    }

    @Test
    fun `meek arguments are escaped`() {
        assertEquals(
            "url=https://1723079976.rsc.cdn77.org;front=a\\;b\\=c;utls=HelloRandomizedALPN",
            Moat.credentials("a;b=c"),
        )
    }

    @Test
    fun `reads the body of a plain HTTP answer`() {
        assertEquals("{}", Moat.responseBody("HTTP/1.1 200 OK\r\nContent-Type: x\r\n\r\n{}".toByteArray()))
        assertThrows(IOException::class.java) { Moat.responseBody("HTTP/1.1 403 Forbidden\r\n\r\n".toByteArray()) }
        assertThrows(IOException::class.java) {
            Moat.responseBody("HTTP/1.1 200 OK\r\nTransfer-Encoding: chunked\r\n\r\n2\r\n{}".toByteArray())
        }
    }

    /** A stand-in for meek: checks the SOCKS exchange, then answers as Moat would. */
    @Test
    fun `asks through the meek SOCKS port`() {
        val server = ServerSocket(0)
        var user = ""
        var request = ""
        val worker = thread {
            server.accept().use { socket ->
                val input = DataInputStream(socket.getInputStream())
                val output = socket.getOutputStream()
                check(input.readUnsignedByte() == 5)
                repeat(input.readUnsignedByte()) { input.readUnsignedByte() }
                output.write(byteArrayOf(5, 2))
                check(input.readUnsignedByte() == 1)
                user = String(ByteArray(input.readUnsignedByte()).also { input.readFully(it) })
                ByteArray(input.readUnsignedByte()).also { input.readFully(it) }
                output.write(byteArrayOf(1, 0))
                repeat(4) { input.readUnsignedByte() }
                ByteArray(input.readUnsignedByte() + 2).also { input.readFully(it) }
                output.write(byteArrayOf(5, 0, 0, 1, 0, 0, 0, 0, 0, 0))
                val reader = socket.getInputStream().bufferedReader()
                val head = generateSequence { reader.readLine() }.takeWhile { it.isNotEmpty() }.toList()
                val length = head.first { it.startsWith("Content-Length:") }.substringAfter(":").trim().toInt()
                request = head.first() + "\n" + CharArray(length).also { reader.read(it) }.concatToString()
                val body = """{"settings":[{"bridges":{"type":"obfs4","source":"bridgedb","bridge_strings":["$obfs4"]}}],"country":"tm"}"""
                output.write("HTTP/1.1 200 OK\r\nContent-Length: ${body.length}\r\n\r\n$body".toByteArray())
            }
        }
        val answer = Moat(server.localPort, secure = { it }).settings(listOf("obfs4", "webtunnel"))
        worker.join()
        server.close()
        assertEquals(listOf(obfs4), answer.options.single().lines)
        assertEquals("tm", answer.country)
        assertTrue(user, user.startsWith("url=https://") && user.contains("front=www.cdn77.com"))
        assertEquals("POST /moat/circumvention/settings HTTP/1.0\n{\"transports\":[\"obfs4\",\"webtunnel\"]}", request)
    }
}
