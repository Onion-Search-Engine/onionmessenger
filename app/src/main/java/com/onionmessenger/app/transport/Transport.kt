package com.onionmessenger.app.transport

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.io.Closeable
import java.io.InputStream
import java.io.OutputStream

/** A typed address such as `tor:xxxx.onion`. Unknown schemes are kept, so newer codes still parse. */
data class TransportAddress(val scheme: String, val value: String) {
    init {
        require(SCHEME.matches(scheme)) { "Invalid address scheme" }
        require(value.isNotEmpty() && value.length <= MAX_VALUE && value.all { it in '!'..'~' }) {
            "Invalid address value"
        }
    }

    override fun toString() = "$scheme:$value"

    companion object {
        const val MAX_VALUE = 1024
        private val SCHEME = Regex("[a-z][a-z0-9-]{0,15}")

        fun parse(text: String): TransportAddress {
            val separator = text.indexOf(':')
            require(separator > 0) { "Missing address scheme" }
            return TransportAddress(text.substring(0, separator), text.substring(separator + 1))
        }
    }
}

sealed interface TransportState {
    data object Stopped : TransportState
    data class Starting(val percent: Int) : TransportState

    /** Running, but the device has no connectivity. */
    data object NoNetwork : TransportState
    data object Ready : TransportState

    /** Started, but waiting for the user to grant a permission or switch the radio on. */
    data object Blocked : TransportState

    /** This device lacks the hardware or the Android version. */
    data object Unsupported : TransportState
    data class Failed(val reason: String) : TransportState
}

/** A bidirectional byte stream to one peer. Closing it must unblock pending reads and writes. */
interface Connection : Closeable {
    val input: InputStream
    val output: OutputStream
}

/**
 * A way to reach peers. Implementations move bytes and know nothing about identities, encryption
 * or contacts; everything above this interface knows nothing about the network underneath.
 */
interface Transport {
    /** Scheme of the [TransportAddress]es this transport can dial. */
    val scheme: String
    val state: StateFlow<TransportState>

    /** Lasting addresses peers can use to reach us. Empty while unknown, or if there are none. */
    val localAddresses: StateFlow<List<TransportAddress>>

    /** True if using this transport shows the peer our IP address, so the user must agree first. */
    val revealsLocation: Boolean get() = false

    /** Devices currently in range, for transports that can discover them. */
    val nearby: StateFlow<List<NearbyPeer>> get() = NOBODY_NEARBY

    fun isValid(address: TransportAddress): Boolean

    /** Registers the handler for incoming connections. The transport closes each one afterwards. */
    fun listen(handler: suspend (Connection) -> Unit)

    suspend fun start()
    suspend fun stop()

    /** Opens a connection or throws [java.io.IOException]. The caller closes it. */
    suspend fun dial(address: TransportAddress): Connection
}

private val NOBODY_NEARBY = MutableStateFlow(emptyList<NearbyPeer>())
