package com.onionmessenger.app.transport

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.putJsonArray
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.IOException
import java.net.InetSocketAddress
import java.net.Socket
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory

/**
 * Asks the Tor Project's Moat service which bridges work where the user is, as Tor Browser does.
 * Documented at https://gitlab.torproject.org/tpo/anti-censorship/rdsys/-/blob/main/doc/moat.md.
 *
 * The request goes through meek: to the network it looks like a visit to a site on a content delivery
 * network. Inside, TLS runs to bridges.torproject.org itself, so the network in between cannot read or
 * change the answer. Moat and the delivery network learn the IP address that asked.
 *
 * @param meekPort local SOCKS port of the meek client.
 * @param secure wraps a connected socket in TLS to [HOST]. Replaced in tests.
 */
class Moat(
    private val meekPort: Int,
    private val secure: (Socket) -> Socket = ::tls,
) {
    class Option(val type: String, val lines: List<String>)

    /** @property options most useful first; empty if Tor needs no bridge there. */
    class Answer(val options: List<Option>, val country: String?)

    /** Moat answered with an error, such as 406 when it cannot tell the country. */
    class Refused(val code: Int, detail: String) : IOException("Moat: $detail ($code)")

    /** Bridges recommended for the country of the requesting address. */
    fun settings(transports: List<String>): Answer = parseAnswer(post("circumvention/settings", request(transports)))

    /** Bridges for anywhere, when Moat knows nothing about the country. */
    fun defaults(transports: List<String>): Answer = parseAnswer(post("circumvention/defaults", request(transports)))

    /** The public bridges that clients carry, by type. */
    fun builtin(): Map<String, List<String>> = parseBuiltin(post("circumvention/builtin", null))

    /** Tries each front in turn until one answers. */
    private fun post(procedure: String, body: String?): String {
        var failure: IOException? = null
        for (front in FRONTS) {
            try {
                return exchange(credentials(front), procedure, body)
            } catch (e: Refused) {
                throw e
            } catch (e: IOException) {
                failure = failure?.apply { addSuppressed(e) } ?: e
            }
        }
        throw failure ?: IOException("No front")
    }

    private fun exchange(credentials: String, procedure: String, body: String?): String {
        val socket = Socket()
        try {
            socket.soTimeout = TIMEOUT
            socket.connect(InetSocketAddress("127.0.0.1", meekPort), TIMEOUT)
            // meek ignores the destination: its server passes the stream on to Moat.
            socks5Connect(socket, credentials, HOST, 443)
            val stream = secure(socket)
            val payload = body?.toByteArray() ?: ByteArray(0)
            val head = buildString {
                append(if (body == null) "GET" else "POST").append(" /moat/").append(procedure).append(" HTTP/1.0\r\n")
                append("Host: ").append(HOST).append("\r\n")
                if (body != null) {
                    append("Content-Type: application/vnd.api+json\r\n")
                    append("Content-Length: ").append(payload.size).append("\r\n")
                }
                append("\r\n")
            }
            stream.getOutputStream().apply { write(head.toByteArray() + payload); flush() }
            return responseBody(readAll(stream))
        } finally {
            socket.close()
        }
    }

    companion object {
        const val HOST = "bridges.torproject.org"

        /** From Tor Browser's settings; update them together with the built-in bridges. */
        internal const val REFLECTOR = "https://1723079976.rsc.cdn77.org"
        internal val FRONTS = listOf("www.cdn77.com", "cdn.zk.mk")

        /** The transports this app can run, as Moat names them. */
        val TRANSPORTS = listOf("obfs4", "snowflake", "webtunnel", "meek")

        private const val TIMEOUT = 30_000
        private const val MAX_RESPONSE = 1_000_000

        internal fun request(transports: List<String>) =
            buildJsonObject { putJsonArray("transports") { transports.forEach { add(JsonPrimitive(it)) } } }.toString()

        /** Arguments for the meek client, passed as SOCKS user name as the pluggable transport spec says. */
        internal fun credentials(front: String): String {
            fun escape(value: String) = value.replace("\\", "\\\\").replace("=", "\\=").replace(";", "\\;")
            return "url=${escape(REFLECTOR)};front=${escape(front)};utls=HelloRandomizedALPN"
        }

        internal fun parseAnswer(text: String): Answer {
            val json = Json.parseToJsonElement(text).jsonObject
            json["errors"]?.jsonArray?.firstOrNull()?.jsonObject?.let { error ->
                throw Refused(error["code"]?.jsonPrimitive?.int ?: 0, error["detail"]?.jsonPrimitive?.contentOrNull.orEmpty())
            }
            val options = json["settings"]?.jsonArray.orEmpty().mapNotNull { item ->
                val bridges = (item as? JsonObject)?.get("bridges") as? JsonObject ?: return@mapNotNull null
                val type = bridges["type"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                val lines = (bridges["bridge_strings"] as? JsonArray).orEmpty().mapNotNull { it.jsonPrimitive.contentOrNull }
                // Built-in bridges come from our own list; only those Moat hands out are kept.
                val own = if (bridges["source"]?.jsonPrimitive?.contentOrNull == "builtin") emptyList() else lines
                Option(type, own.filter { runCatching { BridgeLine.parse(it) }.isSuccess })
                    .takeIf { it.lines.isNotEmpty() || bridges["source"]?.jsonPrimitive?.contentOrNull == "builtin" }
            }
            return Answer(options, json["country"]?.jsonPrimitive?.contentOrNull?.takeIf { it.matches(Regex("[a-z]{2}")) })
        }

        internal fun parseBuiltin(text: String): Map<String, List<String>> =
            Json.parseToJsonElement(text).jsonObject.mapValues { (_, lines) ->
                (lines as? JsonArray).orEmpty().mapNotNull { it.jsonPrimitive.contentOrNull }
                    .filter { runCatching { BridgeLine.parse(it) }.isSuccess }
            }.filterValues { it.isNotEmpty() }

        internal fun responseBody(response: ByteArray): String {
            val text = response.decodeToString()
            val split = text.indexOf("\r\n\r\n").takeIf { it >= 0 } ?: throw IOException("Malformed response")
            val head = text.substring(0, split).lines()
            val status = head.first().split(" ").getOrNull(1)?.toIntOrNull()
            if (status != 200) throw IOException("HTTP $status")
            if (head.any { it.lowercase().startsWith("transfer-encoding:") }) throw IOException("Unexpected encoding")
            return text.substring(split + 4)
        }

        private fun readAll(socket: Socket): ByteArray {
            val out = ByteArrayOutputStream()
            val buffer = ByteArray(16_384)
            val input = socket.getInputStream()
            while (true) {
                val read = input.read(buffer)
                if (read < 0) return out.toByteArray()
                out.write(buffer, 0, read)
                if (out.size() > MAX_RESPONSE) throw IOException("Response too large")
            }
        }

        /** SOCKS5 CONNECT with user name and password authentication (RFC 1928 and 1929). */
        internal fun socks5Connect(socket: Socket, credentials: String, host: String, port: Int) {
            val input = DataInputStream(socket.getInputStream())
            val output = socket.getOutputStream()
            output.write(byteArrayOf(5, 1, 2))
            if (input.readUnsignedByte() != 5 || input.readUnsignedByte() != 2) throw IOException("SOCKS authentication refused")
            val args = credentials.toByteArray()
            // Up to 255 bytes go in the user name and the rest in the password, which may not be empty.
            val user = args.copyOfRange(0, minOf(args.size, 255))
            val password = if (args.size > 255) args.copyOfRange(255, args.size) else byteArrayOf(0)
            if (password.size > 255) throw IOException("Arguments too long")
            output.write(byteArrayOf(1, user.size.toByte()) + user + byteArrayOf(password.size.toByte()) + password)
            input.readUnsignedByte()
            if (input.readUnsignedByte() != 0) throw IOException("SOCKS authentication failed")
            TorTransport.socksRequest(socket, host, port)
        }

        private fun tls(socket: Socket): Socket {
            val secure = (SSLSocketFactory.getDefault() as SSLSocketFactory).createSocket(socket, HOST, 443, true) as SSLSocket
            // The handshake fails unless the certificate is valid for HOST.
            secure.sslParameters = secure.sslParameters.apply { endpointIdentificationAlgorithm = "HTTPS" }
            secure.startHandshake()
            return secure
        }
    }
}
