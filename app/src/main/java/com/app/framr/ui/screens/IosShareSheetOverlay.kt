package com.app.framr.ui.screens

import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.app.framr.data.AppLanguage
import com.app.framr.data.AppLockManager
import com.app.framr.data.FramrNearbyEngine
import com.app.framr.data.FramrNearbyState
import com.app.framr.data.IncomingConnectionPrompt
import com.app.framr.data.MediaItem
import com.app.framr.data.NearbyPeer
import com.app.framr.data.NearbyReadiness
import com.app.framr.data.NearbyRole
import com.app.framr.data.NearbyTransferPhase
import com.app.framr.data.QrCodeGenerator
import com.app.framr.data.TransferFileItem
import com.app.framr.data.TransferItemStatus
import com.app.framr.ui.components.bouncyClickable
import com.app.framr.ui.i18n.LocalStrings
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

private enum class ShareSheetMode {
    MAIN,
    SEND_NEARBY,
    RECEIVE_NEARBY
}

private val ShareBlue = Color(0xFF0A84FF)
private val ShareGreen = Color(0xFF30D158)
private val ShareIndigo = Color(0xFF5E5CE6)
private val ShareOrange = Color(0xFFFF9F0A)
private val ShareRed = Color(0xFFFF453A)

/**
 * iOS 26/27 Photos-style Share Sheet + 100% In-App Framr Share (Quick Share / SHAREit class):
 * - Zero browser redirects: everything runs inside Framr over Google Nearby Connections
 *   (Bluetooth/BLE discovery + high-speed Wi-Fi Direct / Hotspot transfer).
 * - Receiver generates an in-app QR code (`framr://share?code=...`) & broadcasts via Nearby radar.
 * - Sender can tap any discovered device OR tap "Scan QR Penerima" (Google Code Scanner, zero camera
 *   permission prompt) to pair directly.
 * - Receiver gets an iOS 26/27 Liquid Glass approval popup ("Terima / Tolak") with 4-digit code.
 * - Both Sender & Receiver enter a live synchronized Transfer Room showing per-file progress, MB/s
 *   speed, and completion status, with files saved straight to `Pictures/Framr Received`.
 * - Smart hardware readiness checklist with 1-tap system popup triggers (Bluetooth, Wi-Fi Panel,
 *   Nearby Permissions, Location) and automatic Settings fallback if OEM blocks direct popups.
 */
@Composable
fun IosShareSheetOverlay(
    visible: Boolean,
    initialItems: List<MediaItem>,
    carouselPool: List<MediaItem>,
    startInReceiveMode: Boolean = false,
    onSystemShare: (List<MediaItem>) -> Unit,
    onQuickFavorite: ((List<MediaItem>) -> Unit)? = null,
    onQuickMoveAlbum: ((List<MediaItem>) -> Unit)? = null,
    onQuickHideVault: ((List<MediaItem>) -> Unit)? = null,
    onFilesReceived: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val strings = LocalStrings.current
    val isId = strings.language == AppLanguage.INDONESIAN

    val slideAnim = remember { Animatable(1f) }
    val alphaAnim = remember { Animatable(0f) }

    LaunchedEffect(visible) {
        if (visible) {
            if (alphaAnim.value < 0.02f) {
                slideAnim.snapTo(1f)
            }
            launch {
                slideAnim.animateTo(0f, spring(dampingRatio = 0.86f, stiffness = 360f))
            }
            launch {
                alphaAnim.animateTo(1f, tween(160, easing = FastOutSlowInEasing))
            }
        } else {
            launch {
                slideAnim.animateTo(1f, tween(155, easing = FastOutLinearInEasing))
            }
            launch {
                alphaAnim.animateTo(0f, tween(130, easing = FastOutLinearInEasing))
            }
        }
    }

    val latestVisible = rememberUpdatedState(visible)
    val shouldCompose by remember {
        derivedStateOf { latestVisible.value || alphaAnim.value > 0.005f }
    }
    if (!shouldCompose) return

    val bgColor = MaterialTheme.colorScheme.background
    val isDark = bgColor.luminance() < 0.5f
    val sheetBg = if (isDark) Color(0xFF141419) else Color(0xFFF2F2F7)
    val cardBg = if (isDark) Color(0xFF212128) else Color(0xFFFFFFFF)
    val circleActionBg = if (isDark) Color.White.copy(alpha = 0.11f) else Color.Black.copy(alpha = 0.06f)
    val onBg = if (isDark) Color.White else Color(0xFF111113)
    val muted = if (isDark) Color.White.copy(alpha = 0.62f) else Color(0xFF636366)
    val borderCol = if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f)

    // Selectable items state (carousel shows initial items + nearby gallery items)
    val initialPaths = remember(initialItems, visible) { initialItems.map { it.path }.toSet() }
    var selectedPaths by remember(initialItems, visible) { mutableStateOf(initialPaths) }

    val displayCarousel = remember(initialItems, carouselPool, visible) {
        if (carouselPool.isEmpty()) {
            initialItems
        } else {
            val initSet = initialItems.map { it.path }.toSet()
            val extras = carouselPool.filter { it.path !in initSet }.take(24)
            initialItems + extras
        }
    }

    val selectedItems by remember(displayCarousel, selectedPaths) {
        derivedStateOf { displayCarousel.filter { it.path in selectedPaths } }
    }

    var mode by remember(visible, startInReceiveMode) {
        mutableStateOf(if (startInReceiveMode) ShareSheetMode.RECEIVE_NEARBY else ShareSheetMode.MAIN)
    }

    // Live Nearby state & hardware readiness
    val nearbyState by FramrNearbyEngine.state.collectAsState()
    var readiness by remember(visible) { mutableStateOf(FramrNearbyEngine.checkReadiness(context)) }
    var quickBannerText by remember(visible) { mutableStateOf<String?>(null) }

    fun refreshReadiness() {
        readiness = FramrNearbyEngine.checkReadiness(context)
    }

    fun showQuickBanner(msg: String) {
        quickBannerText = msg
        scope.launch {
            delay(2800L)
            if (quickBannerText == msg) quickBannerText = null
        }
    }

    // Refresh readiness whenever returning from system Bluetooth / Wi-Fi / Permission dialogs
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, visible) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && visible) {
                refreshReadiness()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Activity result launchers for 1-tap system popups
    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        refreshReadiness()
        if (results.values.all { it }) {
            showQuickBanner(if (isId) "Izin perangkat terdekat aktif" else "Nearby permissions granted")
        } else {
            Toast.makeText(
                context,
                if (isId) "Buka Pengaturan aplikasi untuk mengaktifkan izin Perangkat Terdekat" else "Enable Nearby Devices permission in App Settings",
                Toast.LENGTH_SHORT
            ).show()
            AppLockManager.suppressNextRelock = true
            runCatching { context.startActivity(FramrNearbyEngine.buildAppSettingsIntent(context)) }
        }
    }

    val btEnableLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        refreshReadiness()
        if (FramrNearbyEngine.checkReadiness(context).isBluetoothOn) {
            showQuickBanner(if (isId) "Bluetooth diaktifkan" else "Bluetooth enabled")
        }
    }

    val wifiEnableLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        refreshReadiness()
        if (FramrNearbyEngine.checkReadiness(context).isWifiOn) {
            showQuickBanner(if (isId) "Wi-Fi diaktifkan" else "Wi-Fi enabled")
        }
    }

    fun triggerPermissions() {
        AppLockManager.suppressNextRelock = true
        permLauncher.launch(FramrNearbyEngine.requiredPermissions())
    }

    fun triggerBluetooth() {
        AppLockManager.suppressNextRelock = true
        val ok = runCatching {
            btEnableLauncher.launch(FramrNearbyEngine.buildBluetoothEnableIntent())
            true
        }.getOrDefault(false)
        if (!ok) {
            runCatching { context.startActivity(FramrNearbyEngine.buildBluetoothSettingsIntent()) }
        }
    }

    fun triggerWifi() {
        AppLockManager.suppressNextRelock = true
        val ok = runCatching {
            wifiEnableLauncher.launch(FramrNearbyEngine.buildWifiEnableIntent())
            true
        }.getOrDefault(false)
        if (!ok) {
            runCatching { context.startActivity(FramrNearbyEngine.buildWifiSettingsIntent()) }
        }
    }

    fun triggerLocation() {
        AppLockManager.suppressNextRelock = true
        runCatching { context.startActivity(FramrNearbyEngine.buildLocationSettingsIntent()) }
    }

    fun launchQrScanner() {
        if (selectedItems.isEmpty()) {
            Toast.makeText(
                context,
                if (isId) "Pilih minimal 1 foto/video dulu" else "Select at least 1 photo/video first",
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        AppLockManager.suppressNextRelock = true
        val options = GmsBarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
            .enableAutoZoom()
            .build()
        val scanner = GmsBarcodeScanning.getClient(context, options)
        scanner.startScan()
            .addOnSuccessListener { barcode ->
                val raw = barcode.rawValue.orEmpty()
                val parsed = FramrNearbyEngine.parseQrPayload(raw)
                if (parsed != null) {
                    val (code, name) = parsed
                    mode = ShareSheetMode.SEND_NEARBY
                    refreshReadiness()
                    if (FramrNearbyEngine.checkReadiness(context).isReady) {
                        FramrNearbyEngine.startSendingDiscovery(
                            context = context,
                            items = selectedItems,
                            targetQrCode = code,
                            targetQrName = name
                        )
                    } else {
                        showQuickBanner(if (isId) "Aktifkan Bluetooth & Wi-Fi dulu untuk konek ke $name" else "Turn on Bluetooth & Wi-Fi to connect to $name")
                    }
                } else {
                    Toast.makeText(
                        context,
                        if (isId) "QR ini bukan QR Terima Framr" else "Not a valid Framr Receive QR code",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
            .addOnFailureListener {
                Toast.makeText(
                    context,
                    if (isId) "Scanner QR belum siap — pastikan Google Play Services aktif" else "QR Scanner unavailable — check Google Play Services",
                    Toast.LENGTH_SHORT
                ).show()
            }
    }

    // Automatically start/stop Nearby discovery/advertising when mode & readiness are active
    LaunchedEffect(visible, mode, readiness.isReady) {
        if (!visible) {
            FramrNearbyEngine.stopAll(context)
            return@LaunchedEffect
        }
        val activeTransfer = nearbyState.phase == NearbyTransferPhase.CONNECTING ||
            nearbyState.phase == NearbyTransferPhase.WAITING_APPROVAL ||
            nearbyState.phase == NearbyTransferPhase.TRANSFERRING ||
            nearbyState.phase == NearbyTransferPhase.COMPLETED
        if (activeTransfer) return@LaunchedEffect

        when (mode) {
            ShareSheetMode.MAIN -> {
                FramrNearbyEngine.stopAll(context)
            }
            ShareSheetMode.SEND_NEARBY -> {
                if (readiness.isReady && selectedItems.isNotEmpty() && nearbyState.role != NearbyRole.SENDER) {
                    FramrNearbyEngine.startSendingDiscovery(
                        context = context,
                        items = selectedItems
                    )
                }
            }
            ShareSheetMode.RECEIVE_NEARBY -> {
                if (readiness.isReady && nearbyState.role != NearbyRole.RECEIVER) {
                    FramrNearbyEngine.startReceiving(context) {
                        scope.launch(Dispatchers.Main) {
                            onFilesReceived()
                        }
                    }
                }
            }
        }
    }

    DisposableEffect(visible) {
        onDispose {
            if (!visible) {
                FramrNearbyEngine.stopAll(context)
            }
        }
    }

    val isInTransferRoom = nearbyState.phase == NearbyTransferPhase.CONNECTING ||
        nearbyState.phase == NearbyTransferPhase.WAITING_APPROVAL ||
        nearbyState.phase == NearbyTransferPhase.TRANSFERRING ||
        nearbyState.phase == NearbyTransferPhase.COMPLETED ||
        nearbyState.phase == NearbyTransferPhase.REJECTED

    BackHandler(enabled = visible) {
        when {
            nearbyState.incomingPrompt != null -> FramrNearbyEngine.rejectIncomingConnection(context)
            isInTransferRoom -> {
                FramrNearbyEngine.stopAll(context)
                if (mode == ShareSheetMode.MAIN) onDismiss()
            }
            mode != ShareSheetMode.MAIN && !startInReceiveMode -> {
                FramrNearbyEngine.stopAll(context)
                mode = ShareSheetMode.MAIN
            }
            else -> {
                FramrNearbyEngine.stopAll(context)
                onDismiss()
            }
        }
    }

    val totalBytes = remember(selectedItems) { selectedItems.sumOf { it.sizeBytes.coerceAtLeast(0L) } }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(92f)
    ) {
        // Dimmed backdrop
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = alphaAnim.value * 0.56f }
                .background(Color.Black)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    if (!isInTransferRoom) {
                        FramrNearbyEngine.stopAll(context)
                        onDismiss()
                    }
                }
        )

        // iOS 26/27 Liquid Glass Bottom Sheet
        val sheetShape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .graphicsLayer {
                    translationY = slideAnim.value * 980f
                    alpha = alphaAnim.value.coerceIn(0f, 1f)
                }
                .clip(sheetShape)
                .background(sheetBg)
                .border(0.75.dp, borderCol, sheetShape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(top = 10.dp, bottom = 14.dp)
            ) {
                // Grab handle
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(38.dp)
                        .height(4.5.dp)
                        .clip(CircleShape)
                        .background(onBg.copy(alpha = 0.22f))
                )

                Spacer(Modifier.height(10.dp))

                // Top Header Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (mode == ShareSheetMode.MAIN && selectedItems.isNotEmpty()) {
                        val firstThumb = selectedItems.first()
                        val thumbReq = remember(firstThumb.path) {
                            ImageRequest.Builder(context)
                                .data(File(firstThumb.path))
                                .size(160)
                                .allowRgb565(true)
                                .crossfade(false)
                                .build()
                        }
                        AsyncImage(
                            model = thumbReq,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(13.dp))
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(
                                    when {
                                        isInTransferRoom -> ShareBlue.copy(alpha = 0.16f)
                                        mode == ShareSheetMode.RECEIVE_NEARBY -> ShareGreen.copy(alpha = 0.16f)
                                        else -> ShareBlue.copy(alpha = 0.16f)
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = when {
                                    isInTransferRoom -> Icons.Rounded.WifiTethering
                                    mode == ShareSheetMode.RECEIVE_NEARBY -> Icons.Rounded.Download
                                    else -> Icons.Rounded.Upload
                                },
                                contentDescription = null,
                                tint = if (mode == ShareSheetMode.RECEIVE_NEARBY && !isInTransferRoom) ShareGreen else ShareBlue,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when {
                                isInTransferRoom -> if (isId) "Halaman Berbagi" else "Transfer Room"
                                mode == ShareSheetMode.RECEIVE_NEARBY -> if (isId) "Framr Share · Terima" else "Framr Share · Receive"
                                mode == ShareSheetMode.SEND_NEARBY -> if (isId) "Framr Share · Kirim" else "Framr Share · Send"
                                else -> if (isId) "${selectedItems.size} Item Dipilih" else "${selectedItems.size} Selected"
                            },
                            color = onBg,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = when {
                                isInTransferRoom -> nearbyState.connectedPeerName ?: (if (isId) "Perangkat Framr" else "Framr Device")
                                mode == ShareSheetMode.RECEIVE_NEARBY -> FramrNearbyEngine.deviceAlias
                                mode == ShareSheetMode.SEND_NEARBY -> if (isId) "${selectedItems.size} item · ${formatShareSize(totalBytes)}" else "${selectedItems.size} items · ${formatShareSize(totalBytes)}"
                                else -> "${formatShareSize(totalBytes)} · ${if (isId) "Kualitas Asli" else "Original Quality"}"
                            },
                            color = muted,
                            fontSize = 12.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(circleActionBg)
                            .bouncyClickable(pressedScale = 0.88f) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                when {
                                    isInTransferRoom -> {
                                        FramrNearbyEngine.stopAll(context)
                                    }
                                    mode != ShareSheetMode.MAIN && !startInReceiveMode -> {
                                        FramrNearbyEngine.stopAll(context)
                                        mode = ShareSheetMode.MAIN
                                    }
                                    else -> {
                                        FramrNearbyEngine.stopAll(context)
                                        onDismiss()
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Tutup",
                            tint = onBg,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Main Content Switcher
                val contentKey = if (isInTransferRoom) "TRANSFER_ROOM" else mode.name
                AnimatedContent(
                    targetState = contentKey,
                    transitionSpec = {
                        fadeIn(tween(170)) togetherWith fadeOut(tween(130))
                    },
                    label = "shareModeContent"
                ) { activeKey ->
                    when (activeKey) {
                        "TRANSFER_ROOM" -> TransferRoomSection(
                            state = nearbyState,
                            isId = isId,
                            cardBg = cardBg,
                            onBg = onBg,
                            muted = muted,
                            borderCol = borderCol,
                            onCancelOrDone = {
                                val done = nearbyState.phase == NearbyTransferPhase.COMPLETED
                                FramrNearbyEngine.stopAll(context)
                                if (done) {
                                    onDismiss()
                                }
                            }
                        )

                        ShareSheetMode.MAIN.name -> MainShareSection(
                            context = context,
                            displayCarousel = displayCarousel,
                            selectedPaths = selectedPaths,
                            selectedItems = selectedItems,
                            isId = isId,
                            cardBg = cardBg,
                            circleActionBg = circleActionBg,
                            onBg = onBg,
                            muted = muted,
                            borderCol = borderCol,
                            onTogglePath = { path ->
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedPaths = if (path in selectedPaths) {
                                    if (selectedPaths.size > 1) selectedPaths - path else selectedPaths
                                } else {
                                    selectedPaths + path
                                }
                            },
                            onOpenSendNearby = {
                                refreshReadiness()
                                mode = ShareSheetMode.SEND_NEARBY
                            },
                            onOpenScanQr = { launchQrScanner() },
                            onOpenReceive = {
                                refreshReadiness()
                                mode = ShareSheetMode.RECEIVE_NEARBY
                            },
                            onSystemShare = {
                                if (selectedItems.isNotEmpty()) onSystemShare(selectedItems)
                            },
                            onQuickFavorite = onQuickFavorite,
                            onQuickMoveAlbum = onQuickMoveAlbum,
                            onQuickHideVault = onQuickHideVault
                        )

                        ShareSheetMode.SEND_NEARBY.name -> SendNearbySection(
                            readiness = readiness,
                            state = nearbyState,
                            isId = isId,
                            cardBg = cardBg,
                            onBg = onBg,
                            muted = muted,
                            borderCol = borderCol,
                            onRequestPermissions = { triggerPermissions() },
                            onEnableBluetooth = { triggerBluetooth() },
                            onEnableWifi = { triggerWifi() },
                            onEnableLocation = { triggerLocation() },
                            onScanQr = { launchQrScanner() },
                            onSelectPeer = { peer ->
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                FramrNearbyEngine.connectToPeer(context, peer)
                            },
                            onRetry = {
                                refreshReadiness()
                                if (FramrNearbyEngine.checkReadiness(context).isReady && selectedItems.isNotEmpty()) {
                                    FramrNearbyEngine.startSendingDiscovery(context, selectedItems)
                                }
                            }
                        )

                        ShareSheetMode.RECEIVE_NEARBY.name -> ReceiveNearbySection(
                            readiness = readiness,
                            state = nearbyState,
                            isId = isId,
                            cardBg = cardBg,
                            onBg = onBg,
                            muted = muted,
                            borderCol = borderCol,
                            onRequestPermissions = { triggerPermissions() },
                            onEnableBluetooth = { triggerBluetooth() },
                            onEnableWifi = { triggerWifi() },
                            onEnableLocation = { triggerLocation() },
                            onRetry = {
                                refreshReadiness()
                                if (FramrNearbyEngine.checkReadiness(context).isReady) {
                                    FramrNearbyEngine.startReceiving(context) {
                                        scope.launch(Dispatchers.Main) { onFilesReceived() }
                                    }
                                }
                            }
                        )
                    }
                }

                // Quick Share-style floating status pill (e.g. "Bluetooth diaktifkan")
                AnimatedVisibility(
                    visible = quickBannerText != null,
                    enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.92f),
                    exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.94f),
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(top = 10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (isDark) Color.White else Color(0xFF1C1C1E))
                            .padding(horizontal = 16.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = ShareGreen,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = quickBannerText.orEmpty(),
                            color = if (isDark) Color(0xFF111113) else Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                // Bottom Terima | Kirim Liquid Glass Pill Switcher (Quick Share style, iOS 26/27 look)
                if (!isInTransferRoom && (mode == ShareSheetMode.SEND_NEARBY || mode == ShareSheetMode.RECEIVE_NEARBY)) {
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp)
                            .clip(CircleShape)
                            .background(cardBg)
                            .border(0.75.dp, borderCol, CircleShape)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        ModeSwitchTab(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Rounded.Download,
                            label = if (isId) "Terima" else "Receive",
                            selected = mode == ShareSheetMode.RECEIVE_NEARBY,
                            accent = ShareGreen,
                            onBg = onBg,
                            muted = muted,
                            onClick = {
                                if (mode != ShareSheetMode.RECEIVE_NEARBY) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    FramrNearbyEngine.stopAll(context)
                                    refreshReadiness()
                                    mode = ShareSheetMode.RECEIVE_NEARBY
                                }
                            }
                        )
                        ModeSwitchTab(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Rounded.Upload,
                            label = if (isId) "Kirim" else "Send",
                            selected = mode == ShareSheetMode.SEND_NEARBY,
                            accent = ShareBlue,
                            onBg = onBg,
                            muted = muted,
                            onClick = {
                                if (mode != ShareSheetMode.SEND_NEARBY) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    if (selectedItems.isEmpty()) {
                                        Toast.makeText(
                                            context,
                                            if (isId) "Pilih foto dari galeri dulu untuk mengirim" else "Pick a photo from gallery first to send",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    } else {
                                        FramrNearbyEngine.stopAll(context)
                                        refreshReadiness()
                                        mode = ShareSheetMode.SEND_NEARBY
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }

        // Receiver Approval Popup (iOS 26/27 Liquid Glass Modal on top of Share Sheet!)
        val incoming = nearbyState.incomingPrompt
        AnimatedVisibility(
            visible = incoming != null,
            enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.90f, animationSpec = spring(dampingRatio = 0.75f, stiffness = 420f)),
            exit = fadeOut(tween(130)) + scaleOut(targetScale = 0.92f),
            modifier = Modifier
                .fillMaxSize()
                .zIndex(98f)
        ) {
            if (incoming != null) {
                IncomingApprovalModal(
                    prompt = incoming,
                    isDark = isDark,
                    isId = isId,
                    onReject = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        FramrNearbyEngine.rejectIncomingConnection(context)
                    },
                    onAccept = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        FramrNearbyEngine.acceptIncomingConnection(context)
                    }
                )
            }
        }
    }
}

@Composable
private fun MainShareSection(
    context: Context,
    displayCarousel: List<MediaItem>,
    selectedPaths: Set<String>,
    selectedItems: List<MediaItem>,
    isId: Boolean,
    cardBg: Color,
    circleActionBg: Color,
    onBg: Color,
    muted: Color,
    borderCol: Color,
    onTogglePath: (String) -> Unit,
    onOpenSendNearby: () -> Unit,
    onOpenScanQr: () -> Unit,
    onOpenReceive: () -> Unit,
    onSystemShare: () -> Unit,
    onQuickFavorite: ((List<MediaItem>) -> Unit)?,
    onQuickMoveAlbum: ((List<MediaItem>) -> Unit)?,
    onQuickHideVault: ((List<MediaItem>) -> Unit)?
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
    ) {
        // Horizontal Selectable Photo Strip
        if (displayCarousel.isNotEmpty()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(
                    items = displayCarousel.distinctBy { it.path },
                    key = { it.path }
                ) { item ->
                    val isChecked = item.path in selectedPaths
                    val req = remember(item.path) {
                        ImageRequest.Builder(context)
                            .data(File(item.path))
                            .size(360)
                            .allowRgb565(true)
                            .crossfade(false)
                            .build()
                    }
                    Box(
                        modifier = Modifier
                            .width(108.dp)
                            .height(140.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .border(
                                width = if (isChecked) 2.dp else 0.6.dp,
                                color = if (isChecked) ShareBlue else borderCol,
                                shape = RoundedCornerShape(18.dp)
                            )
                            .clickable { onTogglePath(item.path) }
                    ) {
                        AsyncImage(
                            model = req,
                            contentDescription = item.displayName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(7.dp)
                                .size(23.dp)
                                .clip(CircleShape)
                                .background(if (isChecked) ShareBlue else Color.Black.copy(alpha = 0.42f))
                                .border(1.5.dp, Color.White, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isChecked) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }

        // 3 Primary Framr Share Cards (100% In-App, zero browser)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            ShareHeroRow(
                icon = Icons.Rounded.WifiTethering,
                iconBg = ShareBlue,
                title = if (isId) "Kirim Terdekat" else "Nearby Share",
                subtitle = if (isId) "Radar Bluetooth & Wi-Fi Direct antar Framr" else "Bluetooth & Wi-Fi Direct radar between Framr devices",
                cardBg = cardBg,
                onBg = onBg,
                muted = muted,
                borderCol = borderCol,
                onClick = onOpenSendNearby
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                ShareCompactCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Rounded.QrCodeScanner,
                    iconBg = ShareIndigo,
                    title = if (isId) "Scan QR Penerima" else "Scan Receiver QR",
                    subtitle = if (isId) "Konek instan di dalam Framr" else "Instant in-app pairing",
                    cardBg = cardBg,
                    onBg = onBg,
                    muted = muted,
                    borderCol = borderCol,
                    onClick = onOpenScanQr
                )
                ShareCompactCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Rounded.QrCode2,
                    iconBg = ShareGreen,
                    title = if (isId) "Mode Terima" else "Receive Mode",
                    subtitle = if (isId) "Tampilkan QR & radar terima" else "Show QR & receive radar",
                    cardBg = cardBg,
                    onBg = onBg,
                    muted = muted,
                    borderCol = borderCol,
                    onClick = onOpenReceive
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        // Quick Action Circles (System Share, Favorite, Move Album, Vault)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            QuickCircleBtn(
                icon = Icons.Rounded.Share,
                label = if (isId) "Aplikasi Lain" else "More Apps",
                circleBg = circleActionBg,
                iconTint = ShareBlue,
                textColor = onBg,
                onClick = onSystemShare
            )
            if (onQuickFavorite != null) {
                QuickCircleBtn(
                    icon = Icons.Rounded.FavoriteBorder,
                    label = if (isId) "Favorit" else "Favorite",
                    circleBg = circleActionBg,
                    iconTint = onBg,
                    textColor = onBg,
                    onClick = { if (selectedItems.isNotEmpty()) onQuickFavorite(selectedItems) }
                )
            }
            if (onQuickMoveAlbum != null) {
                QuickCircleBtn(
                    icon = Icons.Rounded.DriveFileMove,
                    label = if (isId) "Album" else "Album",
                    circleBg = circleActionBg,
                    iconTint = onBg,
                    textColor = onBg,
                    onClick = { if (selectedItems.isNotEmpty()) onQuickMoveAlbum(selectedItems) }
                )
            }
            if (onQuickHideVault != null) {
                QuickCircleBtn(
                    icon = Icons.Rounded.Lock,
                    label = if (isId) "Brankas" else "Vault",
                    circleBg = circleActionBg,
                    iconTint = onBg,
                    textColor = onBg,
                    onClick = { if (selectedItems.isNotEmpty()) onQuickHideVault(selectedItems) }
                )
            }
        }
    }
}

@Composable
private fun SendNearbySection(
    readiness: NearbyReadiness,
    state: FramrNearbyState,
    isId: Boolean,
    cardBg: Color,
    onBg: Color,
    muted: Color,
    borderCol: Color,
    onRequestPermissions: () -> Unit,
    onEnableBluetooth: () -> Unit,
    onEnableWifi: () -> Unit,
    onEnableLocation: () -> Unit,
    onScanQr: () -> Unit,
    onSelectPeer: (NearbyPeer) -> Unit,
    onRetry: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (!readiness.isReady) {
            ReadinessChecklistCard(
                readiness = readiness,
                isReceiver = false,
                isId = isId,
                cardBg = cardBg,
                onBg = onBg,
                muted = muted,
                borderCol = borderCol,
                onRequestPermissions = onRequestPermissions,
                onEnableBluetooth = onEnableBluetooth,
                onEnableWifi = onEnableWifi,
                onEnableLocation = onEnableLocation
            )
        } else {
            // Instant Scan QR shortcut banner right inside Send view
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(ShareIndigo.copy(alpha = 0.14f))
                    .border(0.8.dp, ShareIndigo.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                    .bouncyClickable(pressedScale = 0.97f, onClick = onScanQr)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(ShareIndigo),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.QrCodeScanner,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isId) "Scan QR Penerima" else "Scan Receiver QR",
                        color = onBg,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (isId) "Pindai QR di HP penerima untuk langsung terhubung" else "Scan receiver's Framr QR to pair instantly",
                        color = muted,
                        fontSize = 12.sp
                    )
                }
            }

            if (state.errorMessage != null) {
                ErrorRetryCard(
                    message = state.errorMessage,
                    isId = isId,
                    cardBg = cardBg,
                    onBg = onBg,
                    onRetry = onRetry
                )
            }

            // Radar & Discovered Devices Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(cardBg)
                    .border(0.75.dp, borderCol, RoundedCornerShape(22.dp))
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (state.discoveredPeers.isEmpty()) {
                    RadarPulseGraphic(color = ShareBlue)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = if (state.targetQrCode != null) {
                            if (isId) "Mencari ${state.targetQrName ?: "penerima"} (${state.targetQrCode})..." else "Searching for ${state.targetQrName ?: "receiver"}..."
                        } else {
                            if (isId) "Mencari perangkat Framr di sekitar..." else "Searching for nearby Framr devices..."
                        },
                        color = onBg,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (isId) "Minta penerima buka Framr → Bagikan → Mode Terima" else "Ask the receiver to open Framr → Share → Receive Mode",
                        color = muted,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = ShareBlue
                        )
                        Text(
                            text = if (isId) "Perangkat ditemukan · Ketuk untuk kirim" else "Devices found · Tap to send",
                            color = muted,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        state.discoveredPeers.forEach { peer ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(ShareBlue.copy(alpha = 0.12f))
                                    .border(0.75.dp, ShareBlue.copy(alpha = 0.32f), RoundedCornerShape(16.dp))
                                    .bouncyClickable(pressedScale = 0.97f) { onSelectPeer(peer) }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(ShareBlue),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Devices,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = peer.alias,
                                        color = onBg,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (peer.sessionCode.isNotBlank()) "Framr · Kode ${peer.sessionCode}" else "Framr Nearby",
                                        color = muted,
                                        fontSize = 12.sp
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(ShareBlue)
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = if (isId) "Kirim" else "Send",
                                        color = Color.White,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReceiveNearbySection(
    readiness: NearbyReadiness,
    state: FramrNearbyState,
    isId: Boolean,
    cardBg: Color,
    onBg: Color,
    muted: Color,
    borderCol: Color,
    onRequestPermissions: () -> Unit,
    onEnableBluetooth: () -> Unit,
    onEnableWifi: () -> Unit,
    onEnableLocation: () -> Unit,
    onRetry: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Quick Share-style Device Visibility Card (iOS 26/27 Liquid Glass)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(cardBg)
                .border(0.75.dp, borderCol, RoundedCornerShape(20.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(ShareGreen.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Devices,
                    contentDescription = null,
                    tint = ShareGreen,
                    modifier = Modifier.size(21.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = FramrNearbyEngine.deviceAlias,
                    color = onBg,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = if (readiness.isReady) {
                        if (isId) "Dapat dilihat oleh Framr di sekitar · Bluetooth & Wi-Fi Direct" else "Visible to nearby Framr devices"
                    } else {
                        if (isId) "Aktifkan syarat di bawah agar siap menerima" else "Enable requirements below to receive"
                    },
                    color = muted,
                    fontSize = 12.sp
                )
            }
        }

        if (!readiness.isReady) {
            ReadinessChecklistCard(
                readiness = readiness,
                isReceiver = true,
                isId = isId,
                cardBg = cardBg,
                onBg = onBg,
                muted = muted,
                borderCol = borderCol,
                onRequestPermissions = onRequestPermissions,
                onEnableBluetooth = onEnableBluetooth,
                onEnableWifi = onEnableWifi,
                onEnableLocation = onEnableLocation
            )
        } else {
            if (state.errorMessage != null) {
                ErrorRetryCard(
                    message = state.errorMessage,
                    isId = isId,
                    cardBg = cardBg,
                    onBg = onBg,
                    onRetry = onRetry
                )
            }

            // Receiver QR Code + Live Ready Status Card
            val qrMatrix = remember(state.qrPayload) {
                if (state.qrPayload.isNotBlank()) {
                    runCatching { QrCodeGenerator.encode(state.qrPayload) }.getOrNull()
                } else {
                    null
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(cardBg)
                    .border(0.75.dp, borderCol, RoundedCornerShape(24.dp))
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (qrMatrix != null) {
                    Box(
                        modifier = Modifier
                            .size(188.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color.White)
                            .padding(12.dp)
                            .drawBehind {
                                val n = qrMatrix.size
                                val cell = size.minDimension / n.toFloat()
                                for (r in 0 until n) {
                                    for (c in 0 until n) {
                                        if (qrMatrix.get(c, r)) {
                                            drawRect(
                                                color = Color.Black,
                                                topLeft = Offset(c * cell, r * cell),
                                                size = Size(cell + 0.5f, cell + 0.5f)
                                            )
                                        }
                                    }
                                }
                            }
                    )
                    Spacer(Modifier.height(12.dp))
                } else {
                    RadarPulseGraphic(color = ShareGreen)
                    Spacer(Modifier.height(10.dp))
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(ShareGreen)
                    )
                    Text(
                        text = if (isId) "Siap Menerima" else "Ready to Receive",
                        color = onBg,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (state.sessionCode.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(ShareGreen.copy(alpha = 0.16f))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = state.sessionCode,
                                color = ShareGreen,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (isId) "Minta pengirim ketuk Scan QR Penerima di aplikasi Framr, lalu pop-up konfirmasi akan muncul di sini." else "Ask the sender to scan this QR in Framr to trigger the approval popup here.",
                    color = muted,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun TransferRoomSection(
    state: FramrNearbyState,
    isId: Boolean,
    cardBg: Color,
    onBg: Color,
    muted: Color,
    borderCol: Color,
    onCancelOrDone: () -> Unit
) {
    val isSender = state.role == NearbyRole.SENDER
    val isDone = state.phase == NearbyTransferPhase.COMPLETED
    val isRejected = state.phase == NearbyTransferPhase.REJECTED
    val isWaiting = state.phase == NearbyTransferPhase.CONNECTING || state.phase == NearbyTransferPhase.WAITING_APPROVAL
    val accent = when {
        isDone -> ShareGreen
        isRejected -> ShareRed
        else -> ShareBlue
    }
    val pct = (state.overallProgress * 100f).toInt().coerceIn(0, 100)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Progress Header Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(cardBg)
                .border(0.75.dp, borderCol, RoundedCornerShape(22.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    if (isWaiting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.2.dp,
                            color = accent
                        )
                    } else {
                        Icon(
                            imageVector = when {
                                isDone -> Icons.Rounded.CheckCircle
                                isRejected -> Icons.Rounded.ErrorOutline
                                isSender -> Icons.Rounded.Upload
                                else -> Icons.Rounded.Download
                            },
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = state.statusMessage.ifBlank {
                            if (isSender) (if (isId) "Mengirim..." else "Sending...") else (if (isId) "Menerima..." else "Receiving...")
                        },
                        color = onBg,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = buildString {
                            append(state.connectedPeerName ?: "Framr")
                            if (state.speedBytesPerSec > 0L && state.phase == NearbyTransferPhase.TRANSFERRING) {
                                append(" · ")
                                append(formatShareSize(state.speedBytesPerSec))
                                append("/s")
                            }
                        },
                        color = muted,
                        fontSize = 12.5.sp
                    )
                }
                if (!isWaiting && !isRejected) {
                    Text(
                        text = "$pct%",
                        color = accent,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (!isRejected) {
                if (isWaiting) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape),
                        color = accent,
                        trackColor = onBg.copy(alpha = 0.10f)
                    )
                } else {
                    LinearProgressIndicator(
                        progress = { state.overallProgress.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape),
                        color = accent,
                        trackColor = onBg.copy(alpha = 0.10f)
                    )
                }
            }
        }

        // Synchronized Live File List
        if (state.transferItems.isNotEmpty()) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 220.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(cardBg)
                    .border(0.75.dp, borderCol, RoundedCornerShape(20.dp)),
                contentPadding = PaddingValues(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(
                    items = state.transferItems,
                    key = { it.index }
                ) { item ->
                    TransferFileRow(
                        item = item,
                        onBg = onBg,
                        muted = muted
                    )
                }
            }
        }

        // Action Button (Selesai / Batalkan)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(if (isDone) ShareGreen else if (isRejected) ShareBlue else ShareRed.copy(alpha = 0.15f))
                .bouncyClickable(pressedScale = 0.97f, onClick = onCancelOrDone)
                .padding(vertical = 13.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = when {
                    isDone -> if (isId) "Selesai" else "Done"
                    isRejected -> if (isId) "Kembali" else "Back"
                    else -> if (isId) "Batalkan Transfer" else "Cancel Transfer"
                },
                color = if (isDone || isRejected) Color.White else ShareRed,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun TransferFileRow(
    item: TransferFileItem,
    onBg: Color,
    muted: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        when (item.status) {
            TransferItemStatus.DONE -> Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = ShareGreen,
                modifier = Modifier.size(18.dp)
            )
            TransferItemStatus.ACTIVE -> CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = ShareBlue
            )
            TransferItemStatus.FAILED -> Icon(
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = ShareRed,
                modifier = Modifier.size(18.dp)
            )
            TransferItemStatus.PENDING -> Icon(
                imageVector = Icons.Rounded.Schedule,
                contentDescription = null,
                tint = muted,
                modifier = Modifier.size(18.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.fileName,
                color = onBg,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val sub = if (item.status == TransferItemStatus.ACTIVE && item.sizeBytes > 0L) {
                "${formatShareSize(item.transferredBytes)} / ${formatShareSize(item.sizeBytes)}"
            } else {
                formatShareSize(item.sizeBytes)
            }
            Text(
                text = sub,
                color = muted,
                fontSize = 11.5.sp
            )
        }
    }
}

@Composable
private fun ReadinessChecklistCard(
    readiness: NearbyReadiness,
    isReceiver: Boolean,
    isId: Boolean,
    cardBg: Color,
    onBg: Color,
    muted: Color,
    borderCol: Color,
    onRequestPermissions: () -> Unit,
    onEnableBluetooth: () -> Unit,
    onEnableWifi: () -> Unit,
    onEnableLocation: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(cardBg)
            .border(0.75.dp, borderCol, RoundedCornerShape(22.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = if (isReceiver) {
                if (isId) "Aktifkan untuk Mulai Menerima" else "Enable to Start Receiving"
            } else {
                if (isId) "Aktifkan untuk Mencari Perangkat" else "Enable to Discover Devices"
            },
            color = onBg,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = if (isId) "Framr Share memakai Bluetooth & Wi-Fi Direct langsung (tanpa perlu Wi-Fi router yang sama)." else "Framr Share uses Bluetooth & Wi-Fi Direct directly (no shared Wi-Fi router needed).",
            color = muted,
            fontSize = 12.sp
        )

        ReadinessRow(
            icon = Icons.Rounded.Security,
            title = if (isId) "Izin Perangkat Terdekat" else "Nearby Devices Permission",
            ready = readiness.hasPermissions,
            actionLabel = if (isId) "Izinkan" else "Allow",
            onBg = onBg,
            muted = muted,
            onClick = onRequestPermissions
        )
        ReadinessRow(
            icon = Icons.Rounded.Bluetooth,
            title = "Bluetooth",
            ready = readiness.isBluetoothOn,
            actionLabel = if (isId) "Aktifkan" else "Turn On",
            onBg = onBg,
            muted = muted,
            onClick = onEnableBluetooth
        )
        ReadinessRow(
            icon = Icons.Rounded.Wifi,
            title = if (isId) "Wi-Fi (untuk transfer cepat)" else "Wi-Fi (for high-speed transfer)",
            ready = readiness.isWifiOn,
            actionLabel = if (isId) "Aktifkan" else "Turn On",
            onBg = onBg,
            muted = muted,
            onClick = onEnableWifi
        )
        if (readiness.needsLocation) {
            ReadinessRow(
                icon = Icons.Rounded.LocationOn,
                title = if (isId) "Lokasi (syarat Android < 13)" else "Location (Android < 13)",
                ready = readiness.isLocationOn,
                actionLabel = if (isId) "Aktifkan" else "Turn On",
                onBg = onBg,
                muted = muted,
                onClick = onEnableLocation
            )
        }
    }
}

@Composable
private fun ReadinessRow(
    icon: ImageVector,
    title: String,
    ready: Boolean,
    actionLabel: String,
    onBg: Color,
    muted: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (ready) ShareGreen.copy(alpha = 0.10f) else ShareOrange.copy(alpha = 0.10f))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (ready) ShareGreen else ShareOrange,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = title,
            color = onBg,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )
        if (ready) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = ShareGreen,
                modifier = Modifier.size(20.dp)
            )
        } else {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(ShareBlue)
                    .bouncyClickable(pressedScale = 0.94f, onClick = onClick)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = actionLabel,
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun IncomingApprovalModal(
    prompt: IncomingConnectionPrompt,
    isDark: Boolean,
    isId: Boolean,
    onReject: () -> Unit,
    onAccept: () -> Unit
) {
    val surface = if (isDark) Color(0xFF1F1F26) else Color.White
    val onSurface = if (isDark) Color.White else Color(0xFF111113)
    val muted = if (isDark) Color.White.copy(alpha = 0.65f) else Color(0xFF636366)
    val border = if (isDark) Color.White.copy(alpha = 0.18f) else Color.Black.copy(alpha = 0.08f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.52f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 28.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(surface)
                .border(0.8.dp, border, RoundedCornerShape(28.dp))
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(ShareBlue.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Download,
                    contentDescription = null,
                    tint = ShareBlue,
                    modifier = Modifier.size(28.dp)
                )
            }
            Text(
                text = if (isId) "Permintaan Berbagi Masuk" else "Incoming Share Request",
                color = onSurface,
                fontSize = 17.5.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                text = if (isId) "${prompt.peerName} ingin mengirim foto/video ke HP kamu." else "${prompt.peerName} wants to send photos/videos to your device.",
                color = muted,
                fontSize = 13.5.sp,
                textAlign = TextAlign.Center
            )
            if (prompt.authDigits.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(onSurface.copy(alpha = 0.08f))
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = if (isId) "Kode Keamanan: ${prompt.authDigits}" else "Security Code: ${prompt.authDigits}",
                        color = onSurface,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.sp
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(ShareRed.copy(alpha = 0.14f))
                        .bouncyClickable(pressedScale = 0.96f, onClick = onReject)
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isId) "Tolak" else "Decline",
                        color = ShareRed,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(ShareBlue)
                        .bouncyClickable(pressedScale = 0.96f, onClick = onAccept)
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isId) "Terima" else "Accept",
                        color = Color.White,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun RadarPulseGraphic(color: Color) {
    val infinite = rememberInfiniteTransition(label = "radarPulse")
    val p1 by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse1"
    )
    val p2 by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, delayMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse2"
    )
    Box(
        modifier = Modifier.size(92.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val maxR = size.minDimension / 2f
            drawCircle(
                color = color.copy(alpha = (1f - p1) * 0.42f),
                radius = maxR * (0.28f + 0.72f * p1),
                style = Stroke(width = 3f)
            )
            drawCircle(
                color = color.copy(alpha = (1f - p2) * 0.42f),
                radius = maxR * (0.28f + 0.72f * p2),
                style = Stroke(width = 3f)
            )
        }
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(color.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.WifiTethering,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun ErrorRetryCard(
    message: String,
    isId: Boolean,
    cardBg: Color,
    onBg: Color,
    onRetry: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(ShareRed.copy(alpha = 0.12f))
            .border(0.75.dp, ShareRed.copy(alpha = 0.30f), RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.ErrorOutline,
            contentDescription = null,
            tint = ShareRed,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = message,
            color = onBg,
            fontSize = 12.5.sp,
            modifier = Modifier.weight(1f)
        )
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(cardBg)
                .bouncyClickable(pressedScale = 0.94f, onClick = onRetry)
                .padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
            Text(
                text = if (isId) "Coba Lagi" else "Retry",
                color = ShareBlue,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun ModeSwitchTab(
    modifier: Modifier,
    icon: ImageVector,
    label: String,
    selected: Boolean,
    accent: Color,
    onBg: Color,
    muted: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(if (selected) accent.copy(alpha = 0.18f) else Color.Transparent)
            .bouncyClickable(pressedScale = 0.96f, onClick = onClick)
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) accent else muted,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            color = if (selected) onBg else muted,
            fontSize = 13.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        )
    }
}

@Composable
private fun ShareHeroRow(
    icon: ImageVector,
    iconBg: Color,
    title: String,
    subtitle: String,
    cardBg: Color,
    onBg: Color,
    muted: Color,
    borderCol: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(cardBg)
            .border(0.75.dp, borderCol, RoundedCornerShape(20.dp))
            .bouncyClickable(pressedScale = 0.97f, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(iconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(22.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = onBg,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                color = muted,
                fontSize = 12.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ShareCompactCard(
    modifier: Modifier,
    icon: ImageVector,
    iconBg: Color,
    title: String,
    subtitle: String,
    cardBg: Color,
    onBg: Color,
    muted: Color,
    borderCol: Color,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(cardBg)
            .border(0.75.dp, borderCol, RoundedCornerShape(20.dp))
            .bouncyClickable(pressedScale = 0.96f, onClick = onClick)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(iconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(20.dp)
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                color = onBg,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                color = muted,
                fontSize = 11.5.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QuickCircleBtn(
    icon: ImageVector,
    label: String,
    circleBg: Color,
    iconTint: Color,
    textColor: Color,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .width(74.dp)
            .bouncyClickable(pressedScale = 0.92f, onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(circleBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = iconTint,
                modifier = Modifier.size(23.dp)
            )
        }
        Text(
            text = label,
            color = textColor,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun formatShareSize(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format(Locale.US, "%.0f KB", kb)
    val mb = kb / 1024.0
    if (mb < 1024.0) return String.format(Locale.US, "%.1f MB", mb)
    return String.format(Locale.US, "%.2f GB", mb / 1024.0)
}
