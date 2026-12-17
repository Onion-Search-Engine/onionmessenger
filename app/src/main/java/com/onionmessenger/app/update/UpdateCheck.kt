package com.onionmessenger.app.update

import com.onionmessenger.app.storage.Vault
import com.onionmessenger.app.transport.TorTransport
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.InetSocketAddress
import java.net.Socket
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory

/**
 * Asks GitHub, over Tor, which versions have been published. Nothing is downloaded or installed:
 * the user is told, and checks and installs the file as they did the first time.
 *
 * GitHub sees a request from a Tor exit, not from the user, at most once a day.
 */
object UpdateCheck {
    const val HOST = "api.github.com"
    private const val PATH = "/repos/Onion-Search-Engine/onionmessenger/releases?per_page=10"
    private const val TIMEOUT = 60_000
    private const val MAX_RESPONSE = 2_000_000
    private val HEX = Regex("\\b[0-9a-f]{64}\\b")

    /**
     * A published version.
     * @property fileSha256 as the release notes give it, or null if they do not.
     * @property certificates every SHA-256 in the notes other than the file's: the signing certificate is among them.
     */
    @Serializable
    data class Release(val version: String, val url: String, val fileSha256: String?, val certificates: List<String>)

    /** The newest release after [current], or null if there is none. */
    fun newer(socks: InetSocketAddress, current: String): Release? = newest(parse(fetch(socks)), current)

    internal fun newest(releases: List<Release>, current: String): Release? {
        val own = versionOf(current) ?: return null
        return releases.filter { release -> versionOf(release.version)?.let { compare(it, own) > 0 } == true }
            .maxWithOrNull { a, b -> compare(versionOf(a.version)!!, versionOf(b.version)!!) }
    }

    /** From GitHub's answer; drafts are left out. Pre-releases count: every version is one so far. */
    internal fun parse(json: String): List<Release> = (Json.parseToJsonElement(json) as JsonArray).mapNotNull { element ->
        val release = element.jsonObject
        if (release.flag("draft")) return@mapNotNull null
        val tag = release["tag_name"]?.jsonPrimitive?.content ?: return@mapNotNull null
        val url = release["html_url"]?.jsonPrimitive?.content?.takeIf { it.startsWith("https://github.com/") } ?: return@mapNotNull null
        val body = release["body"]?.jsonPrimitive?.content.orEmpty().lowercase()
        // The notes give the file's SHA-256 first, then the certificate's.
        val hashes = HEX.findAll(body).map { it.value }.distinct().toList()
        Release(tag.removePrefix("v"), url, hashes.firstOrNull(), hashes.drop(1))
    }

    private fun JsonObject.flag(name: String) = this[name]?.jsonPrimitive?.boolean == true

    /** 0.14.0-beta as [0, 14, 0]. */
    internal fun versionOf(text: String): List<Int>? =
        text.removePrefix("v").substringBefore('-').split('.').map { it.toIntOrNull() ?: return null }.takeIf { it.size == 3 }

    private fun compare(a: List<Int>, b: List<Int>): Int = a.zip(b).firstOrNull { it.first != it.second }?.let { it.first.compareTo(it.second) } ?: 0

    private fun fetch(socks: InetSocketAddress): String {
        val socket = Socket()
        try {
            socket.soTimeout = TIMEOUT
            socket.connect(socks, TIMEOUT)
            // The name goes to Tor, which looks it up at the exit: nothing is asked of the local network.
            TorTransport.socksConnect(socket, HOST, 443)
            val secure = (SSLSocketFactory.getDefault() as SSLSocketFactory).createSocket(socket, HOST, 443, true) as SSLSocket
            secure.sslParameters = secure.sslParameters.apply { endpointIdentificationAlgorithm = "HTTPS" }
            secure.startHandshake()
            val request = "GET $PATH HTTP/1.0\r\nHost: $HOST\r\nUser-Agent: OnionMessenger\r\nAccept: application/vnd.github+json\r\n\r\n"
            secure.outputStream.apply { write(request.toByteArray()); flush() }
            val out = ByteArrayOutputStream()
            val buffer = ByteArray(16_384)
            while (true) {
                val read = secure.inputStream.read(buffer)
                if (read < 0) break
                out.write(buffer, 0, read)
                if (out.size() > MAX_RESPONSE) throw IOException("Response too large")
            }
            val text = out.toByteArray().decodeToString()
            val split = text.indexOf("\r\n\r\n").takeIf { it >= 0 } ?: throw IOException("Malformed response")
            val status = text.substring(0, split).lineSequence().first().split(" ").getOrNull(1)?.toIntOrNull()
            if (status != 200) throw IOException("HTTP $status")
            return text.substring(split + 4)
        } finally {
            socket.close()
        }
    }
}

/** What the last check found, kept in the encrypted storage. */
@Serializable
data class UpdateState(val checkedAt: Long = 0, val available: UpdateCheck.Release? = null, val announced: String? = null) {
    companion object {
        const val ENTRY = "update"
        private val json = Json { ignoreUnknownKeys = true }

        fun load(vault: Vault): UpdateState = vault.read(ENTRY)?.let { runCatching { json.decodeFromString<UpdateState>(it.decodeToString()) }.getOrNull() } ?: UpdateState()

        fun save(vault: Vault, state: UpdateState) = vault.write(ENTRY, json.encodeToString(state).toByteArray())
    }
}
