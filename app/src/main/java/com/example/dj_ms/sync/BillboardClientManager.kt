package com.example.dj_ms.sync

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import android.os.Build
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
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.NetworkInterface
import java.nio.charset.StandardCharsets
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.Executor
import java.util.concurrent.TimeUnit

/**
 * Companion Billboard client that runs on a Tablet (or secondary device) to discover a Host Phone
 * running DJ-MS on the local Wi-Fi, stream live party updates every ~1.5 seconds, and forward
 * walk-up guest song requests directly back to the Host Phone.
 */
class BillboardClientManager(
    private val context: Context?,
    private val scope: CoroutineScope
) {

    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(3, TimeUnit.SECONDS)
        .readTimeout(4, TimeUnit.SECONDS)
        .writeTimeout(4, TimeUnit.SECONDS)
        .build()

    private val _connectionState = MutableStateFlow<BillboardClientConnectionState>(
        BillboardClientConnectionState.Disconnected
    )
    val connectionState: StateFlow<BillboardClientConnectionState> = _connectionState.asStateFlow()

    private val _discoveredHosts = MutableStateFlow<List<DiscoveredBillboardHost>>(emptyList())
    val discoveredHosts: StateFlow<List<DiscoveredBillboardHost>> = _discoveredHosts.asStateFlow()

    private val _latestSnapshot = MutableStateFlow<BillboardSnapshot?>(null)
    val latestSnapshot: StateFlow<BillboardSnapshot?> = _latestSnapshot.asStateFlow()

    private val _isDiscovering = MutableStateFlow(false)
    val isDiscovering: StateFlow<Boolean> = _isDiscovering.asStateFlow()

    private var activeHostAddress: String? = null
    private var pollingJob: Job? = null
    private var udpDiscoveryJob: Job? = null
    private var nsdManager: NsdManager? = null
    private var discoveryListener: NsdManager.DiscoveryListener? = null
    private var multicastLock: WifiManager.MulticastLock? = null
    private val activeInfoCallbacks = CopyOnWriteArrayList<Any>()

    fun startDiscovery() {
        val ctx = context ?: return
        if (_isDiscovering.value) return
        stopDiscovery()

        runCatching {
            val wifiManager = ctx.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            multicastLock = wifiManager?.createMulticastLock("djms_billboard_nsd")?.apply {
                setReferenceCounted(false)
                acquire()
            }

            val manager = ctx.getSystemService(Context.NSD_SERVICE) as? NsdManager ?: return
            nsdManager = manager
            _discoveredHosts.value = emptyList()

            val listener = object : NsdManager.DiscoveryListener {
                override fun onDiscoveryStarted(regType: String) {
                    _isDiscovering.value = true
                }

                override fun onServiceFound(service: NsdServiceInfo) {
                    if (!service.serviceType.contains("_djms")) return
                    resolveDiscoveredService(manager, service)
                }

                override fun onServiceLost(service: NsdServiceInfo) {
                    _discoveredHosts.value = _discoveredHosts.value.filterNot {
                        it.serviceName == service.serviceName
                    }
                }

                override fun onDiscoveryStopped(serviceType: String) {
                    _isDiscovering.value = false
                }

                override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
                    _isDiscovering.value = false
                    runCatching { manager.stopServiceDiscovery(this) }
                }

                override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {
                    _isDiscovering.value = false
                }
            }
            discoveryListener = listener
            manager.discoverServices(
                BillboardHostServer.SERVICE_TYPE,
                NsdManager.PROTOCOL_DNS_SD,
                listener
            )
            startUdpBroadcastDiscovery()
        }
    }

    private fun startUdpBroadcastDiscovery() {
        udpDiscoveryJob?.cancel()
        udpDiscoveryJob = scope.launch(Dispatchers.IO) {
            runCatching {
                DatagramSocket().use { socket ->
                    socket.broadcast = true
                    socket.soTimeout = 1_200
                    val probeBytes = BillboardHostServer.UDP_DISCOVERY_MAGIC
                        .toByteArray(StandardCharsets.UTF_8)
                    val recvBuf = ByteArray(512)
                    while (isActive) {
                        val targets = LinkedHashSet<InetAddress>().apply {
                            runCatching { add(InetAddress.getByName("255.255.255.255")) }
                            runCatching {
                                val ifaces = NetworkInterface.getNetworkInterfaces()
                                while (ifaces != null && ifaces.hasMoreElements()) {
                                    val nif = ifaces.nextElement()
                                    if (!nif.isUp || nif.isLoopback) continue
                                    nif.interfaceAddresses.forEach { ia ->
                                        ia.broadcast?.let { add(it) }
                                    }
                                }
                            }
                        }
                        targets.forEach { bcast ->
                            runCatching {
                                socket.send(
                                    DatagramPacket(
                                        probeBytes,
                                        probeBytes.size,
                                        bcast,
                                        BillboardHostServer.DISCOVERY_UDP_PORT
                                    )
                                )
                            }
                        }

                        val deadline = System.currentTimeMillis() + 1_800L
                        while (isActive && System.currentTimeMillis() < deadline) {
                            val resp = DatagramPacket(recvBuf, recvBuf.size)
                            val received = runCatching { socket.receive(resp); true }.getOrDefault(false)
                            if (!received) break
                            val text = String(resp.data, 0, resp.length, StandardCharsets.UTF_8).trim()
                            if (text.startsWith("${BillboardHostServer.UDP_DISCOVERY_REPLY_PREFIX}|")) {
                                val parts = text.split("|", limit = 3)
                                val port = parts.getOrNull(1)?.toIntOrNull()
                                    ?: BillboardHostServer.DEFAULT_PORT
                                val name = parts.getOrNull(2)?.takeIf { it.isNotBlank() } ?: "DJ-MS Host"
                                val ip = resp.address?.hostAddress
                                if (!ip.isNullOrBlank()) {
                                    addDiscoveredHost(name, ip, port)
                                }
                            }
                        }
                        delay(1_200L)
                    }
                }
            }
        }
    }

    fun stopDiscovery() {
        _isDiscovering.value = false
        udpDiscoveryJob?.cancel()
        udpDiscoveryJob = null
        val manager = nsdManager
        if (manager != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                unregisterAllServiceInfoCallbacks(manager)
            }
            discoveryListener?.let { listener ->
                runCatching { manager.stopServiceDiscovery(listener) }
            }
        }
        discoveryListener = null
        activeInfoCallbacks.clear()
        runCatching {
            if (multicastLock?.isHeld == true) {
                multicastLock?.release()
            }
        }
        multicastLock = null
    }

    private fun resolveDiscoveredService(manager: NsdManager, service: NsdServiceInfo) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            registerServiceInfoCallbackApi34(manager, service)
        } else {
            @Suppress("DEPRECATION")
            runCatching {
                manager.resolveService(service, object : NsdManager.ResolveListener {
                    override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {}
                    override fun onServiceResolved(serviceInfo: NsdServiceInfo) {
                        val ip = serviceInfo.host?.hostAddress ?: return
                        if (serviceInfo.port <= 0) return
                        addDiscoveredHost(serviceInfo.serviceName, ip, serviceInfo.port)
                    }
                })
            }
        }
    }

    @RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
    private fun registerServiceInfoCallbackApi34(manager: NsdManager, service: NsdServiceInfo) {
        val executor = Executor { command -> scope.launch(Dispatchers.IO) { command.run() } }
        val callback = object : NsdManager.ServiceInfoCallback {
            override fun onServiceInfoCallbackRegistrationFailed(errorCode: Int) {}

            override fun onServiceUpdated(serviceInfo: NsdServiceInfo) {
                val ipv4 = serviceInfo.hostAddresses.firstOrNull { it is Inet4Address }
                    ?: serviceInfo.hostAddresses.firstOrNull()
                    ?: return
                val ip = ipv4.hostAddress ?: return
                if (serviceInfo.port <= 0) return
                addDiscoveredHost(serviceInfo.serviceName, ip, serviceInfo.port)
            }

            override fun onServiceLost() {
                _discoveredHosts.value = _discoveredHosts.value.filterNot {
                    it.serviceName == service.serviceName
                }
            }

            override fun onServiceInfoCallbackUnregistered() {}
        }
        activeInfoCallbacks.add(callback)
        runCatching {
            manager.registerServiceInfoCallback(service, executor, callback)
        }
    }

    @RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
    private fun unregisterAllServiceInfoCallbacks(manager: NsdManager) {
        activeInfoCallbacks.forEach { cb ->
            (cb as? NsdManager.ServiceInfoCallback)?.let {
                runCatching { manager.unregisterServiceInfoCallback(it) }
            }
        }
    }

    private fun addDiscoveredHost(serviceName: String, ip: String, port: Int) {
        // Don't list our own local IP if this device is also running the host server
        val ownIps = BillboardHostServer.findAllLocalIpv4Addresses()
        if (ip in ownIps) return

        val entry = DiscoveredBillboardHost(
            serviceName = serviceName,
            hostAddress = ip,
            port = port
        )
        val current = _discoveredHosts.value
        val updated = (current.filterNot { it.addressWithPort == entry.addressWithPort } + entry)
            .sortedBy { it.serviceName }
        _discoveredHosts.value = updated
    }

    fun connect(rawAddress: String) {
        val normalized = normalizeHostAddress(rawAddress) ?: return
        pollingJob?.cancel()
        activeHostAddress = normalized
        _connectionState.value = BillboardClientConnectionState.Connecting(normalized)

        pollingJob = scope.launch(Dispatchers.IO) {
            while (isActive && activeHostAddress == normalized) {
                val result = fetchSnapshotOnce(normalized)
                if (result.isSuccess) {
                    val snapshot = result.getOrThrow()
                    _latestSnapshot.value = snapshot
                    _connectionState.value = BillboardClientConnectionState.Connected(
                        hostAddress = normalized,
                        hostDeviceName = snapshot.hostDeviceName.ifBlank { normalized },
                        partyTitle = snapshot.activeSession?.title
                            ?: snapshot.hostSettings.partyTitle,
                        lastSyncMs = System.currentTimeMillis()
                    )
                    delay(POLL_INTERVAL_MS)
                } else {
                    val errorMsg = result.exceptionOrNull()?.message ?: "Host unreachable"
                    _connectionState.value = BillboardClientConnectionState.Reconnecting(
                        hostAddress = normalized,
                        errorMessage = errorMsg
                    )
                    delay(RECONNECT_DELAY_MS)
                }
            }
        }
    }

    fun disconnect() {
        pollingJob?.cancel()
        pollingJob = null
        activeHostAddress = null
        _latestSnapshot.value = null
        _connectionState.value = BillboardClientConnectionState.Disconnected
    }

    suspend fun fetchSnapshotOnce(hostAddress: String): Result<BillboardSnapshot> = withContext(Dispatchers.IO) {
        runCatching {
            val request = Request.Builder()
                .url("http://$hostAddress/api/billboard")
                .get()
                .build()
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("HTTP ${response.code}")
                }
                val body = response.body.string()
                BillboardSyncJson.snapshotAdapter.fromJson(body)
                    ?: error("Empty billboard snapshot")
            }
        }
    }

    suspend fun sendGuestWish(
        senderKey: String,
        guestName: String,
        text: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val target = activeHostAddress ?: return@withContext Result.failure(
            IllegalStateException("Not connected to a Host Phone")
        )
        runCatching {
            val payload = BillboardSyncJson.wishRequestAdapter.toJson(
                RemoteGuestWishRequest(
                    senderKey = senderKey,
                    guestName = guestName,
                    text = text
                )
            )
            val request = Request.Builder()
                .url("http://$target/api/request")
                .post(payload.toRequestBody(JSON_MEDIA_TYPE))
                .build()
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("Host rejected wish (HTTP ${response.code})")
                }
            }
            // Refresh immediately so the guest sees their request appear right away
            fetchSnapshotOnce(target).onSuccess { snap ->
                _latestSnapshot.value = snap
            }
            Unit
        }
    }

    fun shutdown() {
        disconnect()
        stopDiscovery()
    }

    companion object {
        private const val POLL_INTERVAL_MS = 700L
        private const val RECONNECT_DELAY_MS = 2_000L
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

        fun normalizeHostAddress(raw: String): String? {
            val cleaned = raw.trim()
                .removePrefix("http://")
                .removePrefix("https://")
                .substringBefore("/")
                .trim()
            if (cleaned.isBlank()) return null
            return if (cleaned.contains(":")) {
                cleaned
            } else {
                "$cleaned:${BillboardHostServer.DEFAULT_PORT}"
            }
        }
    }
}
