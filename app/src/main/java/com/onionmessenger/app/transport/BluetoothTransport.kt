package com.onionmessenger.app.transport

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothServerSocket
import android.bluetooth.BluetoothSocket
import android.bluetooth.le.AdvertiseCallback
import android.bluetooth.le.AdvertiseData
import android.bluetooth.le.AdvertiseSettings
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.os.ParcelUuid
import androidx.annotation.RequiresApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.nio.ByteBuffer
import java.util.UUID

/**
 * Reaches contacts within a few metres over Bluetooth Low Energy: advertising carries a [Beacon] and
 * an L2CAP channel carries the data, without pairing. Needs Android 10.
 *
 * Passers-by can see that a device runs the app. Android randomises the Bluetooth address and the
 * beacon is replaced at the same pace, so they cannot recognise it again later.
 */
@SuppressLint("MissingPermission") // Checked by hasPermissions() before anything starts.
class BluetoothTransport(
    private val context: Context,
    private val scope: CoroutineScope,
    private val createBeacon: () -> Beacon,
    private val onError: (Throwable) -> Unit = {},
) : Transport {
    override val scheme = "bt"
    private val _state = MutableStateFlow<TransportState>(TransportState.Stopped)
    override val state: StateFlow<TransportState> = _state.asStateFlow()
    override val localAddresses: StateFlow<List<TransportAddress>> = MutableStateFlow(emptyList())
    private val _nearby = MutableStateFlow(emptyList<NearbyPeer>())
    override val nearby: StateFlow<List<NearbyPeer>> = _nearby.asStateFlow()

    private val adapter: BluetoothAdapter? = context.getSystemService(BluetoothManager::class.java)?.adapter
    private val isSupported = Build.VERSION.SDK_INT >= 29 && adapter != null &&
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH_LE)

    @Volatile private var handler: (suspend (Connection) -> Unit)? = null
    private var session: Session? = null
    private var wanted = false

    private val radioSwitched = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = refresh()
    }

    override fun listen(handler: suspend (Connection) -> Unit) {
        this.handler = handler
    }

    override fun isValid(address: TransportAddress) = address.scheme == scheme && parse(address) != null

    override suspend fun start() = withContext(Dispatchers.IO) {
        if (!isSupported) {
            _state.value = TransportState.Unsupported
            return@withContext
        }
        synchronized(this@BluetoothTransport) {
            if (!wanted) context.registerReceiver(radioSwitched, IntentFilter(BluetoothAdapter.ACTION_STATE_CHANGED))
            wanted = true
        }
        refresh()
    }

    override suspend fun stop() = withContext(Dispatchers.IO) {
        synchronized(this@BluetoothTransport) {
            if (wanted) context.unregisterReceiver(radioSwitched)
            wanted = false
        }
        refresh()
    }

    /** Starts or stops to match what is wanted, permitted and possible right now. */
    @Synchronized
    private fun refresh() {
        val possible = wanted && hasPermissions(context) && adapter?.isEnabled == true
        if (!possible) {
            if (Build.VERSION.SDK_INT >= 29) session?.close()
            session = null
        }
        _state.value = when {
            !wanted -> TransportState.Stopped
            !possible -> TransportState.Blocked
            session != null -> TransportState.Ready
            Build.VERSION.SDK_INT >= 29 -> try {
                session = Session()
                TransportState.Ready
            } catch (e: IOException) {
                TransportState.Failed(e.message ?: e.javaClass.simpleName)
            }
            else -> TransportState.Unsupported
        }
    }

    override suspend fun dial(address: TransportAddress): Connection = withContext(Dispatchers.IO) {
        val (device, psm) = parse(address) ?: throw IOException("Invalid address")
        if (Build.VERSION.SDK_INT < 29 || state.value != TransportState.Ready) throw IOException("Bluetooth is not ready")
        // "Insecure" means without pairing. Encryption is the secure channel's job.
        val socket = adapter!!.getRemoteDevice(device).createInsecureL2capChannel(psm)
        try {
            closingOnTimeout(socket, DIAL_TIMEOUT) { socket.connect() }
        } catch (e: Throwable) {
            socket.close()
            throw e
        }
        BluetoothConnection(socket)
    }

    private fun parse(address: TransportAddress): Pair<String, Int>? {
        val device = address.value.substringBefore('/')
        val psm = address.value.substringAfter('/', "").toIntOrNull()?.takeIf { it in 1..0xffff } ?: return null
        return if (BluetoothAdapter.checkBluetoothAddress(device)) device to psm else null
    }

    @RequiresApi(29)
    private inner class Session {
        private val server: BluetoothServerSocket = adapter!!.listenUsingInsecureL2capChannel()
        private val seen = HashMap<String, Pair<NearbyPeer, Long>>()
        private val jobs: List<Job>
        @Volatile private var closed = false

        private val advertising = object : AdvertiseCallback() {
            override fun onStartFailure(code: Int) = onError(IOException("Bluetooth advertising failed: $code"))
        }

        private val scanning = object : ScanCallback() {
            override fun onScanFailed(code: Int) = onError(IOException("Bluetooth scan failed: $code"))
            override fun onScanResult(type: Int, result: ScanResult) {
                val data = result.scanRecord?.getServiceData(SERVICE) ?: return
                if (data.size != DATA_SIZE) return
                val buffer = ByteBuffer.wrap(data)
                val salt = ByteArray(Beacon.SALT_SIZE).also(buffer::get)
                val tag = ByteArray(Beacon.TAG_SIZE).also(buffer::get)
                val psm = buffer.getShort().toInt() and 0xffff
                if (psm == 0) return
                val address = TransportAddress(scheme, "${result.device.address}/$psm")
                publish(address.value, NearbyPeer(Beacon(salt, tag), address))
            }
        }

        init {
            val filters = listOf(ScanFilter.Builder().setServiceUuid(SERVICE).build())
            val settings = ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_POWER).build()
            adapter!!.bluetoothLeScanner?.startScan(filters, settings, scanning)
            jobs = listOf(
                scope.acceptConnections(
                    isOpen = { !closed },
                    accept = { BluetoothConnection(server.accept()) },
                    handle = { handler?.invoke(it) },
                    onError = onError,
                ),
                scope.launch {
                    while (isActive) {
                        advertise()
                        delay(BEACON_LIFETIME)
                    }
                },
                scope.launch {
                    while (isActive) {
                        delay(PEER_LIFETIME / 2)
                        publish(null, null)
                    }
                },
            )
        }

        /** Restarting also makes Android pick a new random Bluetooth address. */
        private fun advertise() {
            val advertiser = adapter?.bluetoothLeAdvertiser ?: return onError(IOException("Cannot advertise"))
            val beacon = createBeacon()
            val data = ByteBuffer.allocate(DATA_SIZE).put(beacon.salt).put(beacon.tag).putShort(server.psm.toShort()).array()
            advertiser.stopAdvertising(advertising)
            advertiser.startAdvertising(
                AdvertiseSettings.Builder()
                    .setAdvertiseMode(AdvertiseSettings.ADVERTISE_MODE_BALANCED)
                    .setConnectable(true)
                    .build(),
                AdvertiseData.Builder().addServiceUuid(SERVICE).build(),
                AdvertiseData.Builder().addServiceData(SERVICE, data).build(),
                advertising,
            )
        }

        @Synchronized
        private fun publish(key: String?, peer: NearbyPeer?) {
            if (closed) return
            val now = System.nanoTime() / 1_000_000
            val before = seen.keys.toSet()
            if (key != null && peer != null) seen[key] = peer to now
            seen.values.removeAll { (_, time) -> now - time > PEER_LIFETIME }
            // Repeated sightings of the same devices are not news.
            if (seen.keys != before) _nearby.value = seen.values.map { it.first }
        }

        fun close() {
            closed = true
            jobs.forEach { it.cancel() }
            runCatching { server.close() }
            // These throw once the radio is off, which is often why we are here.
            runCatching { adapter?.bluetoothLeAdvertiser?.stopAdvertising(advertising) }
            runCatching { adapter?.bluetoothLeScanner?.stopScan(scanning) }
            _nearby.value = emptyList()
        }
    }

    private class BluetoothConnection(private val socket: BluetoothSocket) : Connection {
        override val input = socket.inputStream
        override val output = socket.outputStream
        override fun close() = socket.close()
    }

    companion object {
        private val SERVICE = ParcelUuid(UUID.fromString("6f6e696f-6e6d-4573-9a1d-7c0e5b8f2d41"))
        private const val DATA_SIZE = Beacon.SALT_SIZE + Beacon.TAG_SIZE + 2
        private const val DIAL_TIMEOUT = 20_000L
        private const val BEACON_LIFETIME = 10 * 60_000L
        private const val PEER_LIFETIME = 60_000L

        val PERMISSIONS: Array<String> = if (Build.VERSION.SDK_INT >= 31) {
            arrayOf(
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.BLUETOOTH_ADVERTISE,
                Manifest.permission.BLUETOOTH_CONNECT,
            )
        } else {
            // Android 10 and 11 treat scanning for Bluetooth devices as a form of location access.
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
        }

        fun hasPermissions(context: Context) =
            PERMISSIONS.all { context.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }
    }
}
