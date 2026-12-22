package com.app.framr.data

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.Base64
import java.io.ByteArrayOutputStream
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.google.android.gms.nearby.Nearby
import com.google.android.gms.nearby.connection.AdvertisingOptions
import com.google.android.gms.nearby.connection.ConnectionInfo
import com.google.android.gms.nearby.connection.ConnectionLifecycleCallback
import com.google.android.gms.nearby.connection.ConnectionResolution
import com.google.android.gms.nearby.connection.ConnectionsClient
import com.google.android.gms.nearby.connection.ConnectionsStatusCodes
import com.google.android.gms.nearby.connection.DiscoveredEndpointInfo
import com.google.android.gms.nearby.connection.DiscoveryOptions
import com.google.android.gms.nearby.connection.EndpointDiscoveryCallback
import com.google.android.gms.nearby.connection.Payload
import com.google.android.gms.nearby.connection.PayloadCallback
import com.google.android.gms.nearby.connection.PayloadTransferUpdate
import com.google.android.gms.nearby.connection.Strategy
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.URLEncoder
import java.security.SecureRandom
import java.util.concurrent.ConcurrentHashMap

enum class NearbyRole {
    IDLE,
    SENDER,
    RECEIVER
}

enum class NearbyTransferPhase {
    IDLE,
    DISCOVERING,
    ADVERTISING,
    CONNECTING,
    WAITING_APPROVAL,
    TRANSFERRING,
    COMPLETED,
    REJECTED,
    ERROR
}

enum class TransferItemStatus {
    PENDING,
    ACTIVE,
    DONE,
    FAILED
}

data class NearbyPeer(
    val endpointId: String,
    val alias: String,
    val sessionCode: String,
    val foundAtMs: Long = System.currentTimeMillis()
)

data class IncomingConnectionPrompt(
    val endpointId: String,
    val peerName: String,
    val authDigits: String,
    val itemCount: Int = 0,
    val photoCount: Int = 0,
    val videoCount: Int = 0,
    val previewBytes: ByteArray? = null
)

data class TransferFileItem(
    val index: Int,
    val fileName: String,
    val sizeBytes: Long,
    val transferredBytes: Long = 0L,
    val status: TransferItemStatus = TransferItemStatus.PENDING,
    val localPath: String? = null
)

data class NearbyReadiness(
    val hasPermissions: Boolean,
    val isBluetoothOn: Boolean,
    val isWifiOn: Boolean,
    val needsLocation: Boolean,
    val isLocationOn: Boolean
) {
    val isReady: Boolean
        get() = hasPermissions && isBluetoothOn && isWifiOn && (!needsLocation || isLocationOn)
}

data class FramrNearbyState(
    val role: NearbyRole = NearbyRole.IDLE,
    val phase: NearbyTransferPhase = NearbyTransferPhase.IDLE,
    val sessionCode: String = "",
    val qrPayload: String = "",
    val targetQrCode: String? = null,
    val targetQrName: String? = null,
    val discoveredPeers: List<NearbyPeer> = emptyList(),
    val incomingPrompt: IncomingConnectionPrompt? = null,
    val connectedPeerName: String? = null,
    val connectedEndpointId: String? = null,
    val transferItems: List<TransferFileItem> = emptyList(),
    val overallProgress: Float = 0f,
    val speedBytesPerSec: Long = 0L,
    val statusMessage: String = "",
    val errorMessage: String? = null
)

/**
 * In-app Nearby Share engine powered by Google Play Services Nearby Connections (`P2P_POINT_TO_POINT`).
 * - Discovers nearby Framr devices automatically over Bluetooth/BLE and upgrades to high-speed
 *   Wi-Fi Direct / Wi-Fi Hotspot / LAN without requiring the same Wi-Fi router or internet.
 * - Supports Receiver-generated QR code (`framr://share?code=...`) scanned directly inside Framr
 *   for instant 1-to-1 pairing, receiver approval popup, and synchronized real-time transfer progress
 *   on both Sender and Receiver.
 */
object FramrNearbyEngine {

    private const val SERVICE_ID = "com.app.framr.nearby.v1"
    private const val CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    private val STRATEGY = Strategy.P2P_POINT_TO_POINT

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _state = MutableStateFlow(FramrNearbyState())
    val state: StateFlow<FramrNearbyState> = _state.asStateFlow()

    @Volatile
    var customDeviceName: String? = null

    val deviceAlias: String
        get() {
            val custom = customDeviceName?.trim().orEmpty()
            if (custom.isNotEmpty()) return custom
            val model = Build.MODEL?.trim().orEmpty()
            return if (model.isNotEmpty()) "Framr ($model)" else "Framr Android"
        }

    @Volatile
    private var appContext: Context? = null

    @Volatile
    private var client: ConnectionsClient? = null

    @Volatile
    private var pendingSendItems: List<MediaItem> = emptyList()

    @Volatile
    private var onFilesReceivedCallback: (() -> Unit)? = null

    @Volatile
    private var autoConnectingEndpoint: String? = null

    @Volatile
    private var transferStartMs: Long = 0L

    @Volatile
    private var pendingReceiverAuthDigits: String = ""

    @Volatile
    private var pendingReceiverPeerName: String = ""

    @Volatile
    private var awaitingUserAccept: Boolean = false

    private val outgoingPayloadToIndex = ConcurrentHashMap<Long, Int>()
    private val incomingPayloadMeta = ConcurrentHashMap<Long, IncomingFileMeta>()
    private val incomingPayloads = ConcurrentHashMap<Long, Payload>()

    private data class IncomingFileMeta(
        val index: Int,
        val fileName: String,
        val sizeBytes: Long,
        val mimeType: String
    )

    // ─────────────────────────────────────────────────────────────────────────────
    // Readiness & Permission Helpers
    // ─────────────────────────────────────────────────────────────────────────────

    fun requiredPermissions(): Array<String> {
        return when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> arrayOf(
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.BLUETOOTH_ADVERTISE,
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.NEARBY_WIFI_DEVICES
            )
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> arrayOf(
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.BLUETOOTH_ADVERTISE,
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.ACCESS_FINE_LOCATION
            )
            else -> arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION
            )
        }
    }

    fun checkReadiness(context: Context): NearbyReadiness {
        val permsOk = requiredPermissions().all { perm ->
            ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED
        }
        val btOn = runCatching {
            val mgr = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
            mgr?.adapter?.isEnabled == true
        }.getOrDefault(false)

        val wifiOn = runCatching {
            val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            wm?.isWifiEnabled == true
        }.getOrDefault(false)

        val needsLoc = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
        val locOn = if (!needsLoc) {
            true
        } else {
            runCatching {
                val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    lm?.isLocationEnabled == true
                } else {
                    lm?.isProviderEnabled(LocationManager.GPS_PROVIDER) == true ||
                        lm?.isProviderEnabled(LocationManager.NETWORK_PROVIDER) == true
                }
            }.getOrDefault(false)
        }

        return NearbyReadiness(
            hasPermissions = permsOk,
            isBluetoothOn = btOn,
            isWifiOn = wifiOn,
            needsLocation = needsLoc,
            isLocationOn = locOn
        )
    }

    fun buildBluetoothEnableIntent(): Intent = Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE)

    fun buildBluetoothSettingsIntent(): Intent = Intent(Settings.ACTION_BLUETOOTH_SETTINGS)

    fun buildWifiEnableIntent(): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            Intent(Settings.Panel.ACTION_WIFI)
        } else {
            Intent(Settings.ACTION_WIFI_SETTINGS)
        }
    }

    fun buildWifiSettingsIntent(): Intent = Intent(Settings.ACTION_WIFI_SETTINGS)

    fun buildLocationSettingsIntent(): Intent = Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)

    fun buildAppSettingsIntent(context: Context): Intent {
        return Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null)
        )
    }

    // ─────────────────────────────────────────────────────────────────────────────
    // QR Payload Helpers
    // ─────────────────────────────────────────────────────────────────────────────

    private fun generateSessionCode(): String {
        val rng = SecureRandom()
        return buildString(6) {
            repeat(6) { append(CODE_CHARS[rng.nextInt(CODE_CHARS.length)]) }
        }
    }

    fun buildQrPayload(code: String, alias: String): String {
        val encName = runCatching { URLEncoder.encode(alias, "UTF-8") }.getOrDefault(alias)
        return "framr://share?code=$code&name=$encName"
    }

    fun parseQrPayload(raw: String): Pair<String, String>? {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("framr://share", ignoreCase = true)) return null
        val uri = runCatching { Uri.parse(trimmed) }.getOrNull() ?: return null
        val code = uri.getQueryParameter("code")?.trim()?.uppercase().orEmpty()
        if (code.length < 4) return null
        val name = uri.getQueryParameter("name")?.trim().orEmpty().ifBlank { "Perangkat Framr" }
        return code to name
    }

    private fun encodeEndpointName(alias: String, code: String): String = "$alias|$code"

    private fun decodeEndpointName(raw: String): Pair<String, String> {
        val idx = raw.lastIndexOf('|')
        return if (idx > 0 && idx < raw.lastIndex) {
            raw.substring(0, idx) to raw.substring(idx + 1).uppercase()
        } else {
            raw to ""
        }
    }

    private fun ensureClient(context: Context): ConnectionsClient {
        val app = context.applicationContext
        appContext = app
        return client ?: Nearby.getConnectionsClient(app).also { client = it }
    }

    // ─────────────────────────────────────────────────────────────────────────────
    // Lifecycle Controls: Receiver / Sender / QR Connect / Stop
    // ─────────────────────────────────────────────────────────────────────────────

    fun startReceiving(context: Context, onFilesReceived: () -> Unit) {
        stopAll(context)
        onFilesReceivedCallback = onFilesReceived
        val c = ensureClient(context)
        val code = generateSessionCode()
        val qr = buildQrPayload(code, deviceAlias)

        _state.value = FramrNearbyState(
            role = NearbyRole.RECEIVER,
            phase = NearbyTransferPhase.ADVERTISING,
            sessionCode = code,
            qrPayload = qr,
            statusMessage = "Siap menerima lewat Bluetooth & Wi-Fi Direct"
        )

        val options = AdvertisingOptions.Builder()
            .setStrategy(STRATEGY)
            .build()

        runCatching {
            c.startAdvertising(
                encodeEndpointName(deviceAlias, code),
                SERVICE_ID,
                connectionLifecycleCallback,
                options
            ).addOnFailureListener { e ->
                _state.value = _state.value.copy(
                    phase = NearbyTransferPhase.ERROR,
                    errorMessage = friendlyNearbyError(e.message)
                )
            }
        }.onFailure { e ->
            _state.value = _state.value.copy(
                phase = NearbyTransferPhase.ERROR,
                errorMessage = friendlyNearbyError(e.message)
            )
        }
    }

    fun startSendingDiscovery(
        context: Context,
        items: List<MediaItem>,
        targetQrCode: String? = null,
        targetQrName: String? = null
    ) {
        stopAll(context)
        pendingSendItems = items
        autoConnectingEndpoint = null
        awaitingUserAccept = false
        val c = ensureClient(context)

        val initialTransferItems = items.mapIndexed { idx, m ->
            val f = File(m.path)
            TransferFileItem(
                index = idx,
                fileName = m.displayName.ifBlank { f.name },
                sizeBytes = if (f.exists()) f.length() else m.sizeBytes,
                status = TransferItemStatus.PENDING
            )
        }

        _state.value = FramrNearbyState(
            role = NearbyRole.SENDER,
            phase = NearbyTransferPhase.DISCOVERING,
            targetQrCode = targetQrCode?.uppercase(),
            targetQrName = targetQrName,
            transferItems = initialTransferItems,
            statusMessage = if (targetQrCode != null) {
                "Mencari ${targetQrName ?: "penerima"} ($targetQrCode)..."
            } else {
                "Mencari perangkat Framr di sekitar..."
            }
        )

        val options = DiscoveryOptions.Builder()
            .setStrategy(STRATEGY)
            .build()

        runCatching {
            c.startDiscovery(
                SERVICE_ID,
                endpointDiscoveryCallback,
                options
            ).addOnFailureListener { e ->
                _state.value = _state.value.copy(
                    phase = NearbyTransferPhase.ERROR,
                    errorMessage = friendlyNearbyError(e.message)
                )
            }
        }.onFailure { e ->
            _state.value = _state.value.copy(
                phase = NearbyTransferPhase.ERROR,
                errorMessage = friendlyNearbyError(e.message)
            )
        }
    }

    fun connectToPeer(context: Context, peer: NearbyPeer) {
        val c = ensureClient(context)
        autoConnectingEndpoint = peer.endpointId
        _state.value = _state.value.copy(
            phase = NearbyTransferPhase.CONNECTING,
            connectedPeerName = peer.alias,
            connectedEndpointId = peer.endpointId,
            statusMessage = "Menghubungkan ke ${peer.alias}...",
            errorMessage = null
        )
        c.requestConnection(
            deviceAlias,
            peer.endpointId,
            connectionLifecycleCallback
        ).addOnFailureListener { e ->
            autoConnectingEndpoint = null
            _state.value = _state.value.copy(
                phase = NearbyTransferPhase.ERROR,
                errorMessage = friendlyNearbyError(e.message)
            )
        }
    }

    fun acceptIncomingConnection(context: Context) {
        val prompt = _state.value.incomingPrompt ?: return
        val c = ensureClient(context)
        awaitingUserAccept = false
        transferStartMs = System.currentTimeMillis()
        _state.value = _state.value.copy(
            incomingPrompt = null,
            phase = NearbyTransferPhase.TRANSFERRING,
            connectedPeerName = prompt.peerName,
            connectedEndpointId = prompt.endpointId,
            statusMessage = "Menerima dari ${prompt.peerName}..."
        )
        val pkt = JSONObject().apply { put("type", "accept") }.toString().toByteArray(Charsets.UTF_8)
        c.sendPayload(prompt.endpointId, Payload.fromBytes(pkt))
            .addOnFailureListener { e ->
                _state.value = _state.value.copy(
                    phase = NearbyTransferPhase.ERROR,
                    errorMessage = friendlyNearbyError(e.message)
                )
            }
    }

    fun rejectIncomingConnection(context: Context) {
        val prompt = _state.value.incomingPrompt ?: return
        val c = ensureClient(context)
        awaitingUserAccept = false
        val pkt = JSONObject().apply { put("type", "reject") }.toString().toByteArray(Charsets.UTF_8)
        runCatching { c.sendPayload(prompt.endpointId, Payload.fromBytes(pkt)) }
        scope.launch {
            delay(80L)
            runCatching { c.disconnectFromEndpoint(prompt.endpointId) }
        }
        _state.value = _state.value.copy(
            incomingPrompt = null,
            phase = NearbyTransferPhase.ADVERTISING,
            statusMessage = "Permintaan ditolak · Siap menerima"
        )
    }

    fun stopAll(context: Context? = null) {
        val c = context?.let { ensureClient(it) } ?: client
        runCatching { c?.stopAdvertising() }
        runCatching { c?.stopDiscovery() }
        runCatching { c?.stopAllEndpoints() }
        outgoingPayloadToIndex.clear()
        incomingPayloadMeta.clear()
        incomingPayloads.clear()
        autoConnectingEndpoint = null
        pendingSendItems = emptyList()
        _state.value = FramrNearbyState()
    }

    // ─────────────────────────────────────────────────────────────────────────────
    // Nearby Connections Callbacks
    // ─────────────────────────────────────────────────────────────────────────────

    private val endpointDiscoveryCallback = object : EndpointDiscoveryCallback() {
        override fun onEndpointFound(endpointId: String, info: DiscoveredEndpointInfo) {
            val (alias, code) = decodeEndpointName(info.endpointName)
            val peer = NearbyPeer(
                endpointId = endpointId,
                alias = alias.ifBlank { "Perangkat Framr" },
                sessionCode = code
            )
            val cur = _state.value
            val updatedPeers = (cur.discoveredPeers.filterNot { it.endpointId == endpointId } + peer)
            _state.value = cur.copy(discoveredPeers = updatedPeers)

            // Auto-connect immediately when QR code matches this discovered receiver!
            val target = cur.targetQrCode
            if (!target.isNullOrBlank() && code.equals(target, ignoreCase = true) && autoConnectingEndpoint == null) {
                appContext?.let { ctx ->
                    connectToPeer(ctx, peer)
                }
            }
        }

        override fun onEndpointLost(endpointId: String) {
            val cur = _state.value
            _state.value = cur.copy(
                discoveredPeers = cur.discoveredPeers.filterNot { it.endpointId == endpointId }
            )
        }
    }

    private val connectionLifecycleCallback = object : ConnectionLifecycleCallback() {
        override fun onConnectionInitiated(endpointId: String, connectionInfo: ConnectionInfo) {
            val cur = _state.value
            val (cleanName, _) = decodeEndpointName(connectionInfo.endpointName)
            val peerLabel = cleanName.ifBlank { "Perangkat Framr" }

            if (cur.role == NearbyRole.SENDER) {
                _state.value = cur.copy(
                    phase = NearbyTransferPhase.WAITING_APPROVAL,
                    connectedPeerName = peerLabel,
                    connectedEndpointId = endpointId,
                    statusMessage = "Menunggu $peerLabel menekan Terima..."
                )
                client?.acceptConnection(endpointId, payloadCallback)
            } else {
                // Pre-accept encrypted Nearby transport silently so Wi-Fi bandwidth upgrades immediately
                // and sender can deliver the tiny photo preview offer before showing Tolak / Terima!
                pendingReceiverAuthDigits = connectionInfo.authenticationDigits
                pendingReceiverPeerName = peerLabel
                awaitingUserAccept = true
                client?.acceptConnection(endpointId, payloadCallback)
            }
        }

        override fun onConnectionResult(endpointId: String, result: ConnectionResolution) {
            val cur = _state.value
            when (result.status.statusCode) {
                ConnectionsStatusCodes.STATUS_OK -> {
                    runCatching { client?.stopDiscovery() }
                    runCatching { client?.stopAdvertising() }
                    if (cur.role == NearbyRole.SENDER) {
                        _state.value = cur.copy(
                            phase = NearbyTransferPhase.WAITING_APPROVAL,
                            connectedEndpointId = endpointId,
                            statusMessage = "Menunggu ${cur.connectedPeerName ?: "penerima"} menekan Terima..."
                        )
                        sendOfferWithPreview(endpointId)
                    } else {
                        // Wait briefly for sender's preview offer; fallback to popup without thumbnail if older client
                        scope.launch {
                            delay(850L)
                            if (awaitingUserAccept && _state.value.incomingPrompt == null && _state.value.phase != NearbyTransferPhase.TRANSFERRING) {
                                _state.value = _state.value.copy(
                                    incomingPrompt = IncomingConnectionPrompt(
                                        endpointId = endpointId,
                                        peerName = pendingReceiverPeerName.ifBlank { "Perangkat Framr" },
                                        authDigits = pendingReceiverAuthDigits
                                    ),
                                    statusMessage = "${pendingReceiverPeerName.ifBlank { "Perangkat Framr" }} ingin mengirim file"
                                )
                            }
                        }
                    }
                }
                ConnectionsStatusCodes.STATUS_CONNECTION_REJECTED -> {
                    autoConnectingEndpoint = null
                    _state.value = cur.copy(
                        phase = NearbyTransferPhase.REJECTED,
                        incomingPrompt = null,
                        statusMessage = "Permintaan ditolak oleh perangkat tujuan"
                    )
                }
                else -> {
                    autoConnectingEndpoint = null
                    _state.value = cur.copy(
                        phase = NearbyTransferPhase.ERROR,
                        incomingPrompt = null,
                        errorMessage = "Koneksi terputus (kode ${result.status.statusCode})"
                    )
                }
            }
        }

        override fun onDisconnected(endpointId: String) {
            val cur = _state.value
            if (cur.phase == NearbyTransferPhase.TRANSFERRING || cur.phase == NearbyTransferPhase.CONNECTING) {
                _state.value = cur.copy(
                    phase = NearbyTransferPhase.ERROR,
                    errorMessage = "Koneksi terputus sebelum transfer selesai"
                )
            }
        }
    }

    // ─────────────────────────────────────────────────────────────────────────────
    // Sender File Streaming
    // ─────────────────────────────────────────────────────────────────────────────

    private fun buildPreviewThumbnailBytes(item: MediaItem?): ByteArray? {
        if (item == null) return null
        return runCatching {
            val rawBitmap: Bitmap? = if (item.isVideo) {
                val mmr = MediaMetadataRetriever()
                try {
                    mmr.setDataSource(item.path)
                    mmr.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                } finally {
                    runCatching { mmr.release() }
                }
            } else {
                val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(item.path, opts)
                var sample = 1
                val maxDim = maxOf(opts.outWidth, opts.outHeight)
                while (maxDim / sample > 320) sample *= 2
                val decOpts = BitmapFactory.Options().apply { inSampleSize = sample }
                BitmapFactory.decodeFile(item.path, decOpts)
            }
            if (rawBitmap == null) return@runCatching null
            val side = minOf(rawBitmap.width, rawBitmap.height).coerceAtLeast(1)
            val x = ((rawBitmap.width - side) / 2).coerceAtLeast(0)
            val y = ((rawBitmap.height - side) / 2).coerceAtLeast(0)
            val cropped = Bitmap.createBitmap(rawBitmap, x, y, side, side)
            val scaled = Bitmap.createScaledBitmap(cropped, 160, 160, true)
            val baos = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 65, baos)
            if (scaled !== cropped) scaled.recycle()
            if (cropped !== rawBitmap) cropped.recycle()
            rawBitmap.recycle()
            baos.toByteArray()
        }.getOrNull()
    }

    private fun sendOfferWithPreview(endpointId: String) {
        val c = client ?: return
        val items = pendingSendItems
        scope.launch {
            val photoCount = items.count { !it.isVideo }
            val videoCount = items.count { it.isVideo }
            val previewBytes = buildPreviewThumbnailBytes(items.firstOrNull())
            val offer = JSONObject().apply {
                put("type", "offer")
                put("sender", deviceAlias)
                put("count", items.size)
                put("photoCount", photoCount)
                put("videoCount", videoCount)
                if (previewBytes != null && previewBytes.isNotEmpty()) {
                    put("previewB64", Base64.encodeToString(previewBytes, Base64.NO_WRAP))
                }
            }.toString().toByteArray(Charsets.UTF_8)
            c.sendPayload(endpointId, Payload.fromBytes(offer))
        }
    }

    private fun beginSendingQueuedFiles(endpointId: String) {
        val c = client ?: return
        val items = pendingSendItems
        scope.launch {
            val validPairs = items.mapNotNull { m ->
                val f = File(m.path)
                if (f.exists() && f.isFile) m to f else null
            }
            if (validPairs.isEmpty()) {
                _state.value = _state.value.copy(
                    phase = NearbyTransferPhase.ERROR,
                    errorMessage = "File tidak ditemukan di penyimpanan"
                )
                return@launch
            }

            // 1. Send manifest so Receiver immediately sees the full Transfer Room file list
            val filesArr = JSONArray()
            validPairs.forEachIndexed { idx, (m, f) ->
                filesArr.put(
                    JSONObject().apply {
                        put("index", idx)
                        put("name", m.displayName.ifBlank { f.name })
                        put("size", f.length())
                        put("mime", m.mimeType.ifBlank { "application/octet-stream" })
                    }
                )
            }
            val manifest = JSONObject().apply {
                put("type", "manifest")
                put("sender", deviceAlias)
                put("files", filesArr)
            }.toString().toByteArray(Charsets.UTF_8)

            c.sendPayload(endpointId, Payload.fromBytes(manifest))
            delay(25L)

            // 2. Send each file's metadata mapping + Payload.fromFile
            validPairs.forEachIndexed { idx, (m, f) ->
                val filePayload = runCatching { Payload.fromFile(f) }.getOrNull() ?: return@forEachIndexed
                outgoingPayloadToIndex[filePayload.id] = idx

                val mapPacket = JSONObject().apply {
                    put("type", "file_map")
                    put("payloadId", filePayload.id)
                    put("index", idx)
                    put("name", m.displayName.ifBlank { f.name })
                    put("size", f.length())
                    put("mime", m.mimeType.ifBlank { "application/octet-stream" })
                }.toString().toByteArray(Charsets.UTF_8)

                c.sendPayload(endpointId, Payload.fromBytes(mapPacket))
                delay(15L)
                c.sendPayload(endpointId, filePayload)
            }
        }
    }

    // ─────────────────────────────────────────────────────────────────────────────
    // Payload Callback (Both Sender & Receiver Live Progress)
    // ─────────────────────────────────────────────────────────────────────────────

    private val payloadCallback = object : PayloadCallback() {
        override fun onPayloadReceived(endpointId: String, payload: Payload) {
            when (payload.type) {
                Payload.Type.BYTES -> {
                    val raw = payload.asBytes()?.toString(Charsets.UTF_8) ?: return
                    val obj = runCatching { JSONObject(raw) }.getOrNull() ?: return
                    when (obj.optString("type")) {
                        "offer" -> {
                            val senderName = obj.optString("sender").ifBlank { pendingReceiverPeerName.ifBlank { "Perangkat Framr" } }
                            val count = obj.optInt("count", 0)
                            val photoCount = obj.optInt("photoCount", 0)
                            val videoCount = obj.optInt("videoCount", 0)
                            val b64 = obj.optString("previewB64", "")
                            val previewBytes = if (b64.isNotEmpty()) {
                                runCatching { Base64.decode(b64, Base64.DEFAULT) }.getOrNull()
                            } else null
                            _state.value = _state.value.copy(
                                incomingPrompt = IncomingConnectionPrompt(
                                    endpointId = endpointId,
                                    peerName = senderName,
                                    authDigits = pendingReceiverAuthDigits,
                                    itemCount = count,
                                    photoCount = photoCount,
                                    videoCount = videoCount,
                                    previewBytes = previewBytes
                                ),
                                statusMessage = "$senderName ingin berbagi media"
                            )
                        }
                        "accept" -> {
                            if (_state.value.role == NearbyRole.SENDER) {
                                transferStartMs = System.currentTimeMillis()
                                _state.value = _state.value.copy(
                                    phase = NearbyTransferPhase.TRANSFERRING,
                                    statusMessage = "Terhubung · Mengirim file..."
                                )
                                beginSendingQueuedFiles(endpointId)
                            }
                        }
                        "reject" -> {
                            if (_state.value.role == NearbyRole.SENDER) {
                                autoConnectingEndpoint = null
                                runCatching { client?.disconnectFromEndpoint(endpointId) }
                                _state.value = _state.value.copy(
                                    phase = NearbyTransferPhase.REJECTED,
                                    statusMessage = "Permintaan ditolak oleh perangkat tujuan"
                                )
                            }
                        }
                        "manifest" -> {
                            val arr = obj.optJSONArray("files") ?: JSONArray()
                            val list = mutableListOf<TransferFileItem>()
                            for (i in 0 until arr.length()) {
                                val f = arr.getJSONObject(i)
                                list.add(
                                    TransferFileItem(
                                        index = f.optInt("index", i),
                                        fileName = f.optString("name", "File_${i + 1}"),
                                        sizeBytes = f.optLong("size", 0L),
                                        status = TransferItemStatus.PENDING
                                    )
                                )
                            }
                            transferStartMs = System.currentTimeMillis()
                            _state.value = _state.value.copy(
                                phase = NearbyTransferPhase.TRANSFERRING,
                                transferItems = list,
                                statusMessage = "Menerima ${list.size} file..."
                            )
                        }
                        "file_map" -> {
                            val pid = obj.optLong("payloadId", -1L)
                            if (pid != -1L) {
                                incomingPayloadMeta[pid] = IncomingFileMeta(
                                    index = obj.optInt("index", 0),
                                    fileName = obj.optString("name", "Framr_${System.currentTimeMillis()}.jpg"),
                                    sizeBytes = obj.optLong("size", 0L),
                                    mimeType = obj.optString("mime", "image/jpeg")
                                )
                            }
                        }
                    }
                }
                Payload.Type.FILE -> {
                    incomingPayloads[payload.id] = payload
                }
            }
        }

        override fun onPayloadTransferUpdate(endpointId: String, update: PayloadTransferUpdate) {
            val cur = _state.value
            val isSender = cur.role == NearbyRole.SENDER
            val idx = if (isSender) {
                outgoingPayloadToIndex[update.payloadId] ?: return
            } else {
                incomingPayloadMeta[update.payloadId]?.index ?: return
            }

            when (update.status) {
                PayloadTransferUpdate.Status.IN_PROGRESS -> {
                    updateItemProgress(
                        index = idx,
                        transferred = update.bytesTransferred,
                        status = TransferItemStatus.ACTIVE
                    )
                }
                PayloadTransferUpdate.Status.SUCCESS -> {
                    if (isSender) {
                        val size = cur.transferItems.getOrNull(idx)?.sizeBytes ?: update.totalBytes
                        updateItemProgress(
                            index = idx,
                            transferred = size,
                            status = TransferItemStatus.DONE
                        )
                        checkAllCompleted()
                    } else {
                        val payload = incomingPayloads.remove(update.payloadId)
                        val meta = incomingPayloadMeta[update.payloadId]
                        if (payload != null && meta != null) {
                            scope.launch {
                                val savedPath = saveIncomingFile(payload, meta)
                                updateItemProgress(
                                    index = meta.index,
                                    transferred = meta.sizeBytes,
                                    status = if (savedPath != null) TransferItemStatus.DONE else TransferItemStatus.FAILED,
                                    savedPath = savedPath
                                )
                                if (savedPath != null) {
                                    onFilesReceivedCallback?.invoke()
                                }
                                checkAllCompleted()
                            }
                        }
                    }
                }
                PayloadTransferUpdate.Status.FAILURE,
                PayloadTransferUpdate.Status.CANCELED -> {
                    updateItemProgress(
                        index = idx,
                        transferred = update.bytesTransferred,
                        status = TransferItemStatus.FAILED
                    )
                    checkAllCompleted()
                }
            }
        }
    }

    private fun updateItemProgress(
        index: Int,
        transferred: Long,
        status: TransferItemStatus,
        savedPath: String? = null
    ) {
        val cur = _state.value
        val items = cur.transferItems.map { item ->
            if (item.index == index) {
                item.copy(
                    transferredBytes = transferred.coerceAtMost(item.sizeBytes.coerceAtLeast(transferred)),
                    status = status,
                    localPath = savedPath ?: item.localPath
                )
            } else {
                item
            }
        }
        val total = items.sumOf { it.sizeBytes.coerceAtLeast(1L) }.toFloat()
        val doneBytes = items.sumOf { it.transferredBytes }
        val progress = (doneBytes / total).coerceIn(0f, 1f)
        val elapsedSec = ((System.currentTimeMillis() - transferStartMs).coerceAtLeast(350L)) / 1000.0
        val speed = (doneBytes / elapsedSec).toLong().coerceAtLeast(0L)
        val doneCount = items.count { it.status == TransferItemStatus.DONE }

        _state.value = cur.copy(
            transferItems = items,
            overallProgress = progress,
            speedBytesPerSec = speed,
            statusMessage = if (cur.role == NearbyRole.SENDER) {
                "Mengirim $doneCount/${items.size} file..."
            } else {
                "Menerima $doneCount/${items.size} file..."
            }
        )
    }

    private fun checkAllCompleted() {
        val cur = _state.value
        if (cur.transferItems.isEmpty()) return
        val allFinished = cur.transferItems.all {
            it.status == TransferItemStatus.DONE || it.status == TransferItemStatus.FAILED
        }
        if (allFinished) {
            val okCount = cur.transferItems.count { it.status == TransferItemStatus.DONE }
            _state.value = cur.copy(
                phase = NearbyTransferPhase.COMPLETED,
                overallProgress = 1f,
                statusMessage = if (cur.role == NearbyRole.SENDER) {
                    "$okCount file berhasil dikirim!"
                } else {
                    "$okCount file tersimpan di Pictures/Framr Received"
                }
            )
        }
    }

    private fun saveIncomingFile(payload: Payload, meta: IncomingFileMeta): String? {
        val ctx = appContext ?: return null
        val pfd: ParcelFileDescriptor = payload.asFile()?.asParcelFileDescriptor() ?: return null
        return runCatching {
            val pictures = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
            val destDir = File(pictures, "Framr Received").apply { mkdirs() }
            val safeName = meta.fileName.replace(Regex("[/\\\\:*?\"<>|]"), "_").ifBlank {
                "Framr_${System.currentTimeMillis()}.jpg"
            }
            var dest = File(destDir, safeName)
            if (dest.exists()) {
                val base = dest.nameWithoutExtension
                val ext = dest.extension
                dest = File(destDir, if (ext.isNotEmpty()) "${base}_${System.currentTimeMillis()}.$ext" else "${base}_${System.currentTimeMillis()}")
            }
            pfd.use { descriptor ->
                BufferedInputStream(FileInputStream(descriptor.fileDescriptor), 65536).use { input ->
                    BufferedOutputStream(FileOutputStream(dest), 65536).use { output ->
                        val buf = ByteArray(65536)
                        var n: Int
                        while (input.read(buf).also { n = it } != -1) {
                            output.write(buf, 0, n)
                        }
                        output.flush()
                    }
                }
            }
            MediaRepository.rescanPaths(ctx, arrayOf(dest.absolutePath))
            dest.absolutePath
        }.getOrNull()
    }

    private fun friendlyNearbyError(raw: String?): String {
        val msg = raw.orEmpty()
        return when {
            msg.contains("8001") -> "Layanan sudah aktif, coba muat ulang"
            msg.contains("8002") -> "Izin Perangkat Terdekat / Bluetooth belum aktif"
            msg.contains("8007") -> "Bluetooth atau Wi-Fi sedang mati"
            msg.contains("8034") -> "Izin Bluetooth/Wi-Fi belum diizinkan"
            msg.isBlank() -> "Gagal memulai Framr Share — pastikan Bluetooth & Wi-Fi aktif"
            else -> "Gagal terhubung: $msg"
        }
    }
}
