package com.example.dj_ms.sync

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.os.Build
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.nio.charset.StandardCharsets
import java.util.concurrent.ConcurrentHashMap

/**
 * Lightweight embedded HTTP + NSD (mDNS) server that runs on the Host Phone so a companion
 * Tablet on the same Wi-Fi (or phone hotspot) can become a live synced Event Billboard and
 * send walk-up guest song requests directly back to the Host Phone.
 */
class BillboardHostServer(
    private val context: Context?,
    private val scope: CoroutineScope,
    private val snapshotProvider: () -> BillboardSnapshot,
    private val onGuestWishReceived: (senderKey: String, guestName: String, text: String) -> Unit
) {

    private val _state = MutableStateFlow(BillboardHostServerState())
    val state: StateFlow<BillboardHostServerState> = _state.asStateFlow()

    private var serverSocket: ServerSocket? = null
    private var udpDiscoverySocket: DatagramSocket? = null
    private var acceptJob: Job? = null
    private var udpDiscoveryJob: Job? = null
    private var cleanupJob: Job? = null
    private var nsdManager: NsdManager? = null
    private var registrationListener: NsdManager.RegistrationListener? = null
    private val recentClients = ConcurrentHashMap<String, Long>()

    fun start(preferredPort: Int = DEFAULT_PORT) {
        if (_state.value.isHosting && serverSocket?.isClosed == false) return
        stop()

        try {
            val socket = bindServerSocket(preferredPort)
            serverSocket = socket
            val boundPort = socket.localPort
            val localIp = findLocalIpv4Address() ?: "127.0.0.1"
            val hostAddress = "$localIp:$boundPort"

            _state.value = BillboardHostServerState(
                isHosting = true,
                hostAddress = hostAddress,
                port = boundPort,
                connectedClients = 0,
                errorMessage = null
            )

            registerNsdService(boundPort)
            startUdpDiscoveryResponder(boundPort)

            acceptJob = scope.launch(Dispatchers.IO) {
                while (isActive && !socket.isClosed) {
                    val client = runCatching { socket.accept() }.getOrNull() ?: break
                    launch(Dispatchers.IO) {
                        handleClientSocket(client)
                    }
                }
            }

            cleanupJob = scope.launch(Dispatchers.IO) {
                while (isActive && _state.value.isHosting) {
                    delay(4_000L)
                    pruneInactiveClientsAndRefreshIp(boundPort)
                }
            }
        } catch (t: Throwable) {
            _state.value = BillboardHostServerState(
                isHosting = false,
                errorMessage = t.message ?: "Failed to start billboard host server"
            )
        }
    }

    fun stop() {
        acceptJob?.cancel()
        acceptJob = null
        udpDiscoveryJob?.cancel()
        udpDiscoveryJob = null
        cleanupJob?.cancel()
        cleanupJob = null
        unregisterNsdService()
        runCatching { udpDiscoverySocket?.close() }
        udpDiscoverySocket = null
        runCatching { serverSocket?.close() }
        serverSocket = null
        recentClients.clear()
        _state.value = BillboardHostServerState(isHosting = false)
    }

    private fun startUdpDiscoveryResponder(httpPort: Int) {
        udpDiscoveryJob?.cancel()
        runCatching { udpDiscoverySocket?.close() }
        udpDiscoveryJob = scope.launch(Dispatchers.IO) {
            runCatching {
                val ds = DatagramSocket(null).apply {
                    reuseAddress = true
                    broadcast = true
                    bind(InetSocketAddress(DISCOVERY_UDP_PORT))
                }
                udpDiscoverySocket = ds
                val buf = ByteArray(512)
                val packet = DatagramPacket(buf, buf.size)
                while (isActive && !ds.isClosed) {
                    ds.receive(packet)
                    val msg = String(packet.data, 0, packet.length, StandardCharsets.UTF_8).trim()
                    if (msg == UDP_DISCOVERY_MAGIC) {
                        val deviceLabel = Build.MODEL?.takeIf { it.isNotBlank() } ?: "Host Phone"
                        val reply = "$UDP_DISCOVERY_REPLY_PREFIX|$httpPort|DJ-MS ($deviceLabel)"
                            .toByteArray(StandardCharsets.UTF_8)
                        val replyPacket = DatagramPacket(reply, reply.size, packet.address, packet.port)
                        runCatching { ds.send(replyPacket) }
                    }
                }
            }
        }
    }

    private fun bindServerSocket(preferredPort: Int): ServerSocket {
        if (preferredPort == 0) {
            return ServerSocket(0).apply { reuseAddress = true }
        }
        return runCatching {
            ServerSocket().apply {
                reuseAddress = true
                bind(InetSocketAddress(preferredPort))
            }
        }.getOrElse {
            ServerSocket(0).apply { reuseAddress = true }
        }
    }

    private fun handleClientSocket(socket: Socket) {
        socket.use { client ->
            runCatching {
                client.soTimeout = 5_000
                val input = BufferedInputStream(client.getInputStream())
                val request = readHttpRequest(input) ?: return
                val remoteIp = client.inetAddress?.hostAddress ?: "unknown"

                when {
                    request.method == "GET" && request.path.startsWith("/api/billboard") -> {
                        recordClientPing(remoteIp)
                        val snapshot = snapshotProvider()
                        val json = BillboardSyncJson.snapshotAdapter.toJson(snapshot)
                        writeHttpResponse(client, 200, "OK", json)
                    }

                    request.method == "GET" && request.path.startsWith("/api/ping") -> {
                        val snapshot = snapshotProvider()
                        val ping = BillboardPingResponse(
                            ok = true,
                            hostDeviceName = snapshot.hostDeviceName,
                            partyTitle = snapshot.activeSession?.title
                                ?: snapshot.hostSettings.partyTitle
                        )
                        writeHttpResponse(client, 200, "OK", BillboardSyncJson.pingAdapter.toJson(ping))
                    }

                    request.method == "POST" && request.path.startsWith("/api/request") -> {
                        recordClientPing(remoteIp)
                        val parsed = runCatching {
                            BillboardSyncJson.wishRequestAdapter.fromJson(request.body)
                        }.getOrNull()
                        if (parsed == null || parsed.text.isBlank()) {
                            val err = BillboardSyncJson.wishResponseAdapter.toJson(
                                RemoteGuestWishResponse(false, "Invalid request payload")
                            )
                            writeHttpResponse(client, 400, "Bad Request", err)
                        } else {
                            onGuestWishReceived(
                                parsed.senderKey.ifBlank { "billboard:$remoteIp" },
                                parsed.guestName.ifBlank { "Billboard Guest" },
                                parsed.text
                            )
                            val ok = BillboardSyncJson.wishResponseAdapter.toJson(
                                RemoteGuestWishResponse(true, "Wish received by Host Phone")
                            )
                            writeHttpResponse(client, 200, "OK", ok)
                        }
                    }

                    else -> {
                        writeHttpResponse(client, 404, "Not Found", """{"error":"Not Found"}""")
                    }
                }
            }
        }
    }

    private fun recordClientPing(clientIp: String) {
        val now = System.currentTimeMillis()
        recentClients[clientIp] = now
        val activeCount = countActiveClients(now)
        if (_state.value.connectedClients != activeCount) {
            _state.value = _state.value.copy(connectedClients = activeCount)
        }
    }

    private fun pruneInactiveClientsAndRefreshIp(boundPort: Int) {
        val now = System.currentTimeMillis()
        recentClients.entries.removeIf { now - it.value > CLIENT_TIMEOUT_MS }
        val activeCount = recentClients.size
        val localIp = findLocalIpv4Address() ?: _state.value.hostAddress.substringBefore(":").ifBlank { "127.0.0.1" }
        val updatedAddr = "$localIp:$boundPort"
        val current = _state.value
        if (current.isHosting && (current.connectedClients != activeCount || current.hostAddress != updatedAddr)) {
            _state.value = current.copy(
                hostAddress = updatedAddr,
                connectedClients = activeCount
            )
        }
    }

    private fun countActiveClients(now: Long): Int {
        recentClients.entries.removeIf { now - it.value > CLIENT_TIMEOUT_MS }
        return recentClients.size
    }

    private fun registerNsdService(port: Int) {
        val ctx = context ?: return
        runCatching {
            val manager = ctx.getSystemService(Context.NSD_SERVICE) as? NsdManager ?: return
            nsdManager = manager
            val deviceLabel = Build.MODEL?.takeIf { it.isNotBlank() } ?: "Host Phone"
            val serviceInfo = NsdServiceInfo().apply {
                serviceName = "DJ-MS ($deviceLabel)"
                serviceType = SERVICE_TYPE
                setPort(port)
            }
            val listener = object : NsdManager.RegistrationListener {
                override fun onServiceRegistered(info: NsdServiceInfo) {}
                override fun onRegistrationFailed(info: NsdServiceInfo, errorCode: Int) {}
                override fun onServiceUnregistered(info: NsdServiceInfo) {}
                override fun onUnregistrationFailed(info: NsdServiceInfo, errorCode: Int) {}
            }
            registrationListener = listener
            manager.registerService(serviceInfo, NsdManager.PROTOCOL_DNS_SD, listener)
        }
    }

    private fun unregisterNsdService() {
        val listener = registrationListener ?: return
        runCatching { nsdManager?.unregisterService(listener) }
        registrationListener = null
    }

    private data class ParsedHttpRequest(
        val method: String,
        val path: String,
        val body: String
    )

    private fun readHttpRequest(input: BufferedInputStream): ParsedHttpRequest? {
        val headerBuf = ByteArrayOutputStream()
        var matched = 0
        while (headerBuf.size() < MAX_HEADER_BYTES) {
            val b = input.read()
            if (b == -1) return null
            headerBuf.write(b)
            matched = when {
                (matched == 0 || matched == 2) && b == '\r'.code -> matched + 1
                (matched == 1 || matched == 3) && b == '\n'.code -> matched + 1
                b == '\r'.code -> 1
                else -> 0
            }
            if (matched == 4) break
        }
        val headerText = headerBuf.toString(StandardCharsets.UTF_8.name())
        val lines = headerText.split("\r\n").filter { it.isNotEmpty() }
        if (lines.isEmpty()) return null

        val requestLineParts = lines.first().split(" ")
        if (requestLineParts.size < 2) return null
        val method = requestLineParts[0].uppercase()
        val path = requestLineParts[1]

        var contentLength = 0
        for (i in 1 until lines.size) {
            val line = lines[i]
            val colonIdx = line.indexOf(':')
            if (colonIdx > 0) {
                val key = line.substring(0, colonIdx).trim()
                if (key.equals("Content-Length", ignoreCase = true)) {
                    contentLength = line.substring(colonIdx + 1).trim().toIntOrNull()
                        ?.coerceIn(0, MAX_BODY_BYTES) ?: 0
                }
            }
        }

        val body = if (contentLength > 0) {
            val bodyBytes = ByteArray(contentLength)
            var totalRead = 0
            while (totalRead < contentLength) {
                val read = input.read(bodyBytes, totalRead, contentLength - totalRead)
                if (read == -1) break
                totalRead += read
            }
            String(bodyBytes, 0, totalRead, StandardCharsets.UTF_8)
        } else {
            ""
        }

        return ParsedHttpRequest(method, path, body)
    }

    private fun writeHttpResponse(socket: Socket, statusCode: Int, statusText: String, jsonBody: String) {
        val bodyBytes = jsonBody.toByteArray(StandardCharsets.UTF_8)
        val headers = buildString {
            append("HTTP/1.1 ").append(statusCode).append(' ').append(statusText).append("\r\n")
            append("Content-Type: application/json; charset=utf-8\r\n")
            append("Content-Length: ").append(bodyBytes.size).append("\r\n")
            append("Cache-Control: no-store\r\n")
            append("Connection: close\r\n")
            append("\r\n")
        }.toByteArray(StandardCharsets.UTF_8)

        val out = socket.getOutputStream()
        out.write(headers)
        out.write(bodyBytes)
        out.flush()
    }

    companion object {
        const val DEFAULT_PORT = 8765
        const val DISCOVERY_UDP_PORT = 8766
        const val UDP_DISCOVERY_MAGIC = "DJMS_DISCOVER_V1"
        const val UDP_DISCOVERY_REPLY_PREFIX = "DJMS_HOST_V1"
        const val SERVICE_TYPE = "_djms._tcp."
        private const val CLIENT_TIMEOUT_MS = 12_000L
        private const val MAX_HEADER_BYTES = 16 * 1024
        private const val MAX_BODY_BYTES = 64 * 1024

        fun findAllLocalIpv4Addresses(): Set<String> {
            val result = LinkedHashSet<String>()
            runCatching {
                val interfaces = NetworkInterface.getNetworkInterfaces() ?: return emptySet()
                while (interfaces.hasMoreElements()) {
                    val nif = interfaces.nextElement()
                    if (!nif.isUp || nif.isLoopback) continue
                    val addrs = nif.inetAddresses
                    while (addrs.hasMoreElements()) {
                        val addr = addrs.nextElement()
                        if (addr is Inet4Address && !addr.isLoopbackAddress) {
                            addr.hostAddress?.let { result.add(it) }
                        }
                    }
                }
            }
            return result
        }

        fun findLocalIpv4Address(): String? {
            return runCatching {
                val candidates = mutableListOf<Pair<Int, String>>()
                val interfaces = NetworkInterface.getNetworkInterfaces() ?: return null
                while (interfaces.hasMoreElements()) {
                    val nif = interfaces.nextElement()
                    if (!nif.isUp || nif.isLoopback) continue
                    val name = nif.name.orEmpty().lowercase()
                    val priority = when {
                        name.startsWith("wlan") -> 0
                        name.startsWith("swlan") || name.startsWith("ap") -> 1
                        name.startsWith("eth") -> 2
                        name.startsWith("rmnet") || name.startsWith("ccmni") -> 4
                        else -> 3
                    }
                    val addrs = nif.inetAddresses
                    while (addrs.hasMoreElements()) {
                        val addr = addrs.nextElement()
                        if (addr is Inet4Address && !addr.isLoopbackAddress) {
                            val ip = addr.hostAddress ?: continue
                            val siteBonus = if (addr.isSiteLocalAddress) 0 else 10
                            candidates.add((priority + siteBonus) to ip)
                        }
                    }
                }
                candidates.minByOrNull { it.first }?.second
            }.getOrNull()
        }
    }
}
