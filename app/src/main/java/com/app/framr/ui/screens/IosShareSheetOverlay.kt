package com.app.framr.ui.screens
import androidx.compose.ui.graphics.Brush
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.animateContentSize
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Button
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.aspectRatio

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
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.rounded.KeyboardArrowRight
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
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
import com.app.framr.data.PrivacyShareHelper
import com.app.framr.data.QrCodeGenerator
import com.app.framr.data.TransferFileItem
import com.app.framr.data.TransferItemStatus
import com.app.framr.ui.components.IosIcons
import com.app.framr.ui.components.bouncyClickable
import com.app.framr.ui.i18n.LocalStrings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

private enum class ShareSheetMode {
    MAIN,
    OPTIONS,
    SEND_NEARBY,
    RECEIVE_NEARBY
}

private val ShareBlue = Color(0xFF0A84FF)
private val ShareGreen = Color(0xFF30D158)
private val ShareRed = Color(0xFFFF453A)

/**
 * Refined iOS 26/27 Photos Share Sheet & AirDrop-style Transfer UI:
 * - Zero verbose prose, zero parenthetical technical labels, zero nested tinted boxes.
 * - Grouped iOS Settings-style readiness list (only 3 rows: Akses Terdekat, Bluetooth, Wi-Fi).
 *   On Android < 13, tapping "Izinkan" on Akses Terdekat automatically chains into Location prompt.
 * - 100% custom in-app Framr QR Scanner (CameraX + bundled offline ML Kit, zero Google Lens).
 * - Fixed header + iOS segmented Terima | Kirim control so switching tabs never overlaps or ghosts.
 * - AirDrop-style circular progress ring in Transfer Room + clean centered Liquid Glass approval popup.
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

    val density = LocalDensity.current
    val slideAnim = remember { Animatable(1f) }
    val alphaAnim = remember { Animatable(0f) }
    val dragOffsetY = remember { Animatable(0f) }
    val dismissThresholdPx = with(density) { 120.dp.toPx() }

    LaunchedEffect(visible) {
        dragOffsetY.snapTo(0f)
        if (visible) {
            if (alphaAnim.value < 0.02f) {
                slideAnim.snapTo(1f)
            }
            launch {
                slideAnim.animateTo(0f, spring(dampingRatio = 0.74f, stiffness = 340f))
            }
            launch {
                alphaAnim.animateTo(1f, tween(150, easing = FastOutSlowInEasing))
            }
        } else {
            launch {
                slideAnim.animateTo(1f, tween(160, easing = FastOutLinearInEasing))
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

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val sheetBg = if (isDark) Color(0xFF1C1C1E) else Color(0xFFF2F2F7)
    val groupBg = if (isDark) Color(0xFF2C2C2E) else Color(0xFFFFFFFF)
    val subtleBg = if (isDark) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.06f)
    val dividerCol = if (isDark) Color.White.copy(alpha = 0.11f) else Color.Black.copy(alpha = 0.08f)
    val onBg = if (isDark) Color.White else Color(0xFF111113)
    val muted = if (isDark) Color(0xFFAEAEB2) else Color(0xFF6E6E73)
    val borderCol = if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f)

    // Selected items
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
    var showQrScanner by remember(visible) { mutableStateOf(false) }
    var includeLocation by remember(visible) { mutableStateOf(true) }
    var includeAllPhotosData by remember(visible) { mutableStateOf(false) }
    var shareFormat by remember(visible) { mutableStateOf(0) } // 0 = Auto, 1 = Current, 2 = Most Compatible

    // Live Nearby state & hardware readiness
    val nearbyState by FramrNearbyEngine.state.collectAsState()
    var readiness by remember(visible) { mutableStateOf(FramrNearbyEngine.checkReadiness(context)) }
    var toastPill by remember(visible) { mutableStateOf<String?>(null) }

    fun refreshReadiness() {
        readiness = FramrNearbyEngine.checkReadiness(context)
    }

    fun showPill(msg: String) {
        toastPill = msg
        scope.launch {
            delay(2200L)
            if (toastPill == msg) toastPill = null
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, visible) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && visible) {
                refreshReadiness()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun promptLocationIfNeeded() {
        val r = FramrNearbyEngine.checkReadiness(context)
        if (r.needsLocation && !r.isLocationOn) {
            AppLockManager.suppressNextRelock = true
            runCatching { context.startActivity(FramrNearbyEngine.buildLocationSettingsIntent()) }
        }
    }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        refreshReadiness()
        if (results.values.all { it }) {
            val after = FramrNearbyEngine.checkReadiness(context)
            if (after.needsLocation && !after.isLocationOn) {
                // Seamless single-button flow for Android < 13 (e.g., Redmi 9): auto-open Location!
                promptLocationIfNeeded()
            } else {
                showPill(if (isId) "Akses diaktifkan" else "Access enabled")
            }
        } else {
            AppLockManager.suppressNextRelock = true
            runCatching { context.startActivity(FramrNearbyEngine.buildAppSettingsIntent(context)) }
        }
    }

    val btEnableLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        refreshReadiness()
        if (FramrNearbyEngine.checkReadiness(context).isBluetoothOn) {
            showPill(if (isId) "Bluetooth aktif" else "Bluetooth on")
        }
    }

    val wifiEnableLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        refreshReadiness()
        if (FramrNearbyEngine.checkReadiness(context).isWifiOn) {
            showPill(if (isId) "Wi-Fi aktif" else "Wi-Fi on")
        }
    }

    fun triggerAccessAndLocation() {
        val cur = FramrNearbyEngine.checkReadiness(context)
        if (!cur.hasPermissions) {
            AppLockManager.suppressNextRelock = true
            permLauncher.launch(FramrNearbyEngine.requiredPermissions())
        } else if (cur.needsLocation && !cur.isLocationOn) {
            promptLocationIfNeeded()
        }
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

    fun handleQrResult(raw: String) {
        showQrScanner = false
        val parsed = FramrNearbyEngine.parseQrPayload(raw)
        if (parsed == null) {
            Toast.makeText(
                context,
                if (isId) "QR tidak dikenali" else "Invalid QR code",
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        val (code, name) = parsed
        mode = ShareSheetMode.SEND_NEARBY
        refreshReadiness()
        if (FramrNearbyEngine.checkReadiness(context).isReady && selectedItems.isNotEmpty()) {
            FramrNearbyEngine.startSendingDiscovery(
                context = context,
                items = selectedItems,
                targetQrCode = code,
                targetQrName = name
            )
        } else {
            showPill(if (isId) "Aktifkan Bluetooth & Wi-Fi" else "Enable Bluetooth & Wi-Fi")
        }
    }

    // Auto start/stop discovery or advertising cleanly
    LaunchedEffect(visible, mode, readiness.isReady) {
        if (!visible) {
            FramrNearbyEngine.stopAll(context)
            return@LaunchedEffect
        }
        val busy = nearbyState.phase == NearbyTransferPhase.CONNECTING ||
            nearbyState.phase == NearbyTransferPhase.WAITING_APPROVAL ||
            nearbyState.phase == NearbyTransferPhase.TRANSFERRING ||
            nearbyState.phase == NearbyTransferPhase.COMPLETED
        if (busy) return@LaunchedEffect

        when (mode) {
            ShareSheetMode.MAIN, ShareSheetMode.OPTIONS -> FramrNearbyEngine.stopAll(context)
            ShareSheetMode.SEND_NEARBY -> {
                if (readiness.isReady && selectedItems.isNotEmpty() && nearbyState.role != NearbyRole.SENDER) {
                    FramrNearbyEngine.startSendingDiscovery(context, selectedItems)
                }
            }
            ShareSheetMode.RECEIVE_NEARBY -> {
                if (readiness.isReady && nearbyState.role != NearbyRole.RECEIVER) {
                    FramrNearbyEngine.startReceiving(context) {
                        scope.launch(Dispatchers.Main) { onFilesReceived() }
                    }
                }
            }
        }
    }

    DisposableEffect(visible) {
        onDispose {
            if (!visible) FramrNearbyEngine.stopAll(context)
        }
    }

    val isInTransferRoom = nearbyState.phase == NearbyTransferPhase.CONNECTING ||
        nearbyState.phase == NearbyTransferPhase.WAITING_APPROVAL ||
        nearbyState.phase == NearbyTransferPhase.TRANSFERRING ||
        nearbyState.phase == NearbyTransferPhase.COMPLETED ||
        nearbyState.phase == NearbyTransferPhase.REJECTED

    BackHandler(enabled = visible) {
        when {
            showQrScanner -> showQrScanner = false
            nearbyState.incomingPrompt != null -> FramrNearbyEngine.rejectIncomingConnection(context)
            isInTransferRoom -> FramrNearbyEngine.stopAll(context)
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
            .zIndex(96f)
    ) {
        // Scrim
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = alphaAnim.value * 0.52f }
                .background(Color.Black)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    if (!isInTransferRoom && !showQrScanner) {
                        FramrNearbyEngine.stopAll(context)
                        onDismiss()
                    }
                }
        )

        // Full-height iOS 26 Photos Share Sheet with bouncy spring & swipe-down dismiss
        val sheetShape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
        val glassBtnBg = if (isDark) Color.White.copy(alpha = 0.13f) else Color.Black.copy(alpha = 0.06f)
        val glassBtnBorder = if (isDark) Color.White.copy(alpha = 0.20f) else Color.Black.copy(alpha = 0.09f)
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .graphicsLayer {
                    translationY = slideAnim.value * 1100f + dragOffsetY.value.coerceAtLeast(0f)
                    alpha = alphaAnim.value.coerceIn(0f, 1f)
                }
                .clip(sheetShape)
                .background(sheetBg)
                .border(0.6.dp, borderCol, sheetShape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
                    .padding(top = 10.dp, bottom = 14.dp)
            ) {
                // Swipe-down draggable handle & Apple iOS 26 Share Header
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(isInTransferRoom, showQrScanner) {
                            detectVerticalDragGestures(
                                onVerticalDrag = { _, dragAmount ->
                                    if (!isInTransferRoom && !showQrScanner) {
                                        val next = (dragOffsetY.value + dragAmount).coerceAtLeast(0f)
                                        scope.launch { dragOffsetY.snapTo(next) }
                                    }
                                },
                                onDragEnd = {
                                    if (!isInTransferRoom && !showQrScanner && dragOffsetY.value > dismissThresholdPx) {
                                        FramrNearbyEngine.stopAll(context)
                                        onDismiss()
                                    } else {
                                        scope.launch {
                                            dragOffsetY.animateTo(
                                                0f,
                                                spring(dampingRatio = 0.68f, stiffness = 380f)
                                            )
                                        }
                                    }
                                },
                                onDragCancel = {
                                    scope.launch {
                                        dragOffsetY.animateTo(
                                            0f,
                                            spring(dampingRatio = 0.68f, stiffness = 380f)
                                        )
                                    }
                                }
                            )
                        }
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .width(40.dp)
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(onBg.copy(alpha = 0.24f))
                    )

                    Spacer(Modifier.height(14.dp))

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
                                    .size(200)
                                    .allowRgb565(true)
                                    .crossfade(false)
                                    .build()
                            }
                            AsyncImage(
                                model = thumbReq,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(58.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .border(0.5.dp, borderCol, RoundedCornerShape(14.dp))
                            )
                        } else if (mode != ShareSheetMode.OPTIONS) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(
                                        (if (mode == ShareSheetMode.RECEIVE_NEARBY && !isInTransferRoom) ShareGreen else ShareBlue)
                                            .copy(alpha = 0.16f)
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
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            val allPhotos = selectedItems.isNotEmpty() && selectedItems.none { it.isVideo }
                            val mainTitle = when {
                                isInTransferRoom -> if (isId) "Berbagi" else "Sharing"
                                mode == ShareSheetMode.OPTIONS -> if (isId) "Opsi" else "Options"
                                mode == ShareSheetMode.RECEIVE_NEARBY -> if (isId) "Terima" else "Receive"
                                mode == ShareSheetMode.SEND_NEARBY -> if (isId) "Kirim Terdekat" else "Send Nearby"
                                allPhotos -> if (isId) "${selectedItems.size} Foto Dipilih" else "${selectedItems.size} Photo${if (selectedItems.size > 1) "s" else ""} Selected"
                                else -> if (isId) "${selectedItems.size} Item Dipilih" else "${selectedItems.size} Selected"
                            }
                            Text(
                                text = mainTitle,
                                color = onBg,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(2.dp))
                            if (mode == ShareSheetMode.MAIN) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = if (includeLocation) {
                                            formatShareSize(totalBytes)
                                        } else {
                                            if (isId) "Tanpa lokasi" else "Location Not Included"
                                        },
                                        color = muted,
                                        fontSize = 12.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(glassBtnBg)
                                            .border(0.6.dp, glassBtnBorder, CircleShape)
                                            .bouncyClickable(pressedScale = 0.90f) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                mode = ShareSheetMode.OPTIONS
                                            }
                                            .padding(horizontal = 9.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(1.dp)
                                    ) {
                                        Text(
                                            text = if (isId) "Opsi" else "Options",
                                            color = onBg,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.KeyboardArrowRight,
                                            contentDescription = null,
                                            tint = muted,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            } else {
                                Text(
                                    text = when {
                                        isInTransferRoom -> nearbyState.connectedPeerName ?: "Framr"
                                        mode == ShareSheetMode.OPTIONS -> if (isId) "Privasi & format" else "Privacy & format"
                                        mode == ShareSheetMode.RECEIVE_NEARBY -> FramrNearbyEngine.deviceAlias
                                        else -> formatShareSize(totalBytes)
                                    },
                                    color = muted,
                                    fontSize = 12.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Larger 42.dp Liquid Glass Close button that morphs into consistent iOS Back chevron in sub-modes
                        val showBackInHeader = !isInTransferRoom && mode != ShareSheetMode.MAIN && !startInReceiveMode
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(glassBtnBg)
                                .border(0.8.dp, glassBtnBorder, CircleShape)
                                .bouncyClickable(pressedScale = 0.86f) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    when {
                                        isInTransferRoom -> FramrNearbyEngine.stopAll(context)
                                        showBackInHeader -> {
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
                            AnimatedContent(
                                targetState = showBackInHeader,
                                transitionSpec = {
                                    (fadeIn(tween(150)) + scaleIn(
                                        initialScale = 0.72f,
                                        animationSpec = spring(dampingRatio = 0.68f, stiffness = 460f)
                                    )) togetherWith (fadeOut(tween(100)) + scaleOut(targetScale = 0.72f))
                                },
                                label = "shareCloseBackMorph"
                            ) { isBack ->
                                Icon(
                                    imageVector = if (isBack) IosIcons.ChevronLeft else Icons.Rounded.Close,
                                    contentDescription = if (isBack) "Kembali" else "Tutup",
                                    tint = if (isBack) ShareBlue else onBg,
                                    modifier = Modifier.size(if (isBack) 22.dp else 20.dp)
                                )
                            }
                        }
                    }
                }

                // iOS 26 Segmented Control directly below header when inside Nearby Share
                if (!isInTransferRoom && (mode == ShareSheetMode.SEND_NEARBY || mode == ShareSheetMode.RECEIVE_NEARBY)) {
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(subtleBg)
                            .padding(3.dp)
                    ) {
                        IosSegmentItem(
                            modifier = Modifier.weight(1f),
                            label = if (isId) "Terima" else "Receive",
                            selected = mode == ShareSheetMode.RECEIVE_NEARBY,
                            activeBg = groupBg,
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
                        IosSegmentItem(
                            modifier = Modifier.weight(1f),
                            label = if (isId) "Kirim" else "Send",
                            selected = mode == ShareSheetMode.SEND_NEARBY,
                            activeBg = groupBg,
                            onBg = onBg,
                            muted = muted,
                            onClick = {
                                if (mode != ShareSheetMode.SEND_NEARBY) {
                                    if (selectedItems.isEmpty()) {
                                        showPill(if (isId) "Pilih foto dulu" else "Pick a photo first")
                                    } else {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        FramrNearbyEngine.stopAll(context)
                                        refreshReadiness()
                                        mode = ShareSheetMode.SEND_NEARBY
                                    }
                                }
                            }
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Body content
                val contentKey = if (isInTransferRoom) "ROOM" else mode.name
                AnimatedContent(
                    targetState = contentKey,
                    transitionSpec = { fadeIn(tween(130)) togetherWith fadeOut(tween(100)) },
                    label = "shareBody"
                ) { active ->
                    when (active) {
                        "ROOM" -> AirDropTransferRoom(
                            state = nearbyState,
                            isId = isId,
                            groupBg = groupBg,
                            dividerCol = dividerCol,
                            onBg = onBg,
                            muted = muted,
                            onAction = {
                                val done = nearbyState.phase == NearbyTransferPhase.COMPLETED
                                FramrNearbyEngine.stopAll(context)
                                if (done) onDismiss()
                            }
                        )

                        ShareSheetMode.OPTIONS.name -> IosShareOptionsBody(
                            includeLocation = includeLocation,
                            includeAllPhotosData = includeAllPhotosData,
                            shareFormat = shareFormat,
                            isId = isId,
                            groupBg = groupBg,
                            dividerCol = dividerCol,
                            onBg = onBg,
                            muted = muted,
                            onToggleLocation = { includeLocation = it },
                            onToggleAllData = { includeAllPhotosData = it },
                            onSelectFormat = { shareFormat = it }
                        )

                        ShareSheetMode.MAIN.name -> IosMainShareBody(
                            context = context,
                            displayCarousel = displayCarousel,
                            selectedPaths = selectedPaths,
                            selectedItems = selectedItems,
                            isId = isId,
                            groupBg = groupBg,
                            subtleBg = subtleBg,
                            dividerCol = dividerCol,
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
                            onOpenSend = {
                                refreshReadiness()
                                mode = ShareSheetMode.SEND_NEARBY
                            },
                            onOpenScan = { showQrScanner = true },
                            onOpenReceive = {
                                refreshReadiness()
                                mode = ShareSheetMode.RECEIVE_NEARBY
                            },
                            onSystemShare = {
                                if (selectedItems.isNotEmpty()) {
                                    if (!includeLocation) {
                                        scope.launch {
                                            PrivacyShareHelper.shareMultipleWithoutMetadata(context, selectedItems)
                                            onDismiss()
                                        }
                                    } else {
                                        onSystemShare(selectedItems)
                                    }
                                }
                            },
                            onQuickFavorite = onQuickFavorite,
                            onQuickMoveAlbum = onQuickMoveAlbum,
                            onQuickHideVault = onQuickHideVault
                        )

                        ShareSheetMode.SEND_NEARBY.name -> IosSendBody(
                            readiness = readiness,
                            state = nearbyState,
                            isId = isId,
                            groupBg = groupBg,
                            dividerCol = dividerCol,
                            onBg = onBg,
                            muted = muted,
                            onTapAccess = { triggerAccessAndLocation() },
                            onTapBluetooth = { triggerBluetooth() },
                            onTapWifi = { triggerWifi() },
                            onScanQr = { showQrScanner = true },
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

                        ShareSheetMode.RECEIVE_NEARBY.name -> IosReceiveBody(
                            readiness = readiness,
                            state = nearbyState,
                            isId = isId,
                            groupBg = groupBg,
                            dividerCol = dividerCol,
                            onBg = onBg,
                            muted = muted,
                            onTapAccess = { triggerAccessAndLocation() },
                            onTapBluetooth = { triggerBluetooth() },
                            onTapWifi = { triggerWifi() },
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

                // Subtle inline status toast pill
                AnimatedVisibility(
                    visible = toastPill != null,
                    enter = fadeIn(tween(140)) + scaleIn(initialScale = 0.94f),
                    exit = fadeOut(tween(120)) + scaleOut(targetScale = 0.96f),
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(top = 10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (isDark) Color.White else Color(0xFF1C1C1E))
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = ShareGreen,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = toastPill.orEmpty(),
                            color = if (isDark) Color(0xFF111113) else Color.White,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // AirDrop-style Receiver Approval Popup
        val incoming = nearbyState.incomingPrompt
        AnimatedVisibility(
            visible = incoming != null,
            enter = fadeIn(tween(170)) + scaleIn(
                initialScale = 0.90f,
                animationSpec = spring(dampingRatio = 0.78f, stiffness = 440f)
            ),
            exit = fadeOut(tween(120)) + scaleOut(targetScale = 0.92f),
            modifier = Modifier
                .fillMaxSize()
                .zIndex(105f)
        ) {
            if (incoming != null) {
                AirDropApprovalPopup(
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

        // 100% In-App Framr iOS 26/27 QR Scanner
        FramrQrScannerOverlay(
            visible = showQrScanner,
            isId = isId,
            onQrDetected = { raw -> handleQrResult(raw) },
            onDismiss = { showQrScanner = false }
        )
    }
}

@Composable
private fun IosSegmentItem(
    modifier: Modifier,
    label: String,
    selected: Boolean,
    activeBg: Color,
    onBg: Color,
    muted: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .background(if (selected) activeBg else Color.Transparent)
            .bouncyClickable(pressedScale = 0.97f, onClick = onClick)
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) onBg else muted,
            fontSize = 13.5.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
        )
    }
}

@Composable
private fun IosMainShareBody(
    context: Context,
    displayCarousel: List<MediaItem>,
    selectedPaths: Set<String>,
    selectedItems: List<MediaItem>,
    isId: Boolean,
    groupBg: Color,
    subtleBg: Color,
    dividerCol: Color,
    onBg: Color,
    muted: Color,
    borderCol: Color,
    onTogglePath: (String) -> Unit,
    onOpenSend: () -> Unit,
    onOpenScan: () -> Unit,
    onOpenReceive: () -> Unit,
    onSystemShare: () -> Unit,
    onQuickFavorite: ((List<MediaItem>) -> Unit)?,
    onQuickMoveAlbum: ((List<MediaItem>) -> Unit)?,
    onQuickHideVault: ((List<MediaItem>) -> Unit)?
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(spring(dampingRatio = 0.84f, stiffness = 360f))
            .verticalScroll(rememberScrollState())
    ) {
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
                    val cardScale by animateFloatAsState(
                        targetValue = if (isChecked) 1f else 0.96f,
                        animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
                        label = "shareCardScale"
                    )
                    val req = remember(item.path) {
                        ImageRequest.Builder(context)
                            .data(File(item.path))
                            .size(420)
                            .allowRgb565(true)
                            .crossfade(false)
                            .build()
                    }
                    Box(
                        modifier = Modifier
                            .width(166.dp)
                            .height(228.dp)
                            .graphicsLayer {
                                scaleX = cardScale
                                scaleY = cardScale
                            }
                            .clip(RoundedCornerShape(20.dp))
                            .border(
                                width = if (isChecked) 2.4.dp else 0.6.dp,
                                color = if (isChecked) ShareBlue else borderCol,
                                shape = RoundedCornerShape(20.dp)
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
                                .padding(10.dp)
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(if (isChecked) ShareBlue else Color.Black.copy(alpha = 0.42f))
                                .border(1.6.dp, Color.White, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isChecked) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
        }

        // Apple iOS 26 style Squircle Quick-Share Row (no duplicate Terima row inside photo share sheet!)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(18.dp, Alignment.Start),
            verticalAlignment = Alignment.Top
        ) {
            IosSquircleShareIcon(
                icon = Icons.Rounded.WifiTethering,
                label = if (isId) "Terdekat" else "Nearby",
                brush = Brush.verticalGradient(listOf(Color(0xFF38B6FF), Color(0xFF007AFF))),
                iconTint = Color.White,
                textColor = onBg,
                onClick = onOpenSend
            )
            IosSquircleShareIcon(
                icon = Icons.Rounded.QrCodeScanner,
                label = if (isId) "Pindai QR" else "Scan QR",
                brush = Brush.verticalGradient(listOf(Color(0xFF6E6BF5), Color(0xFF0A84FF))),
                iconTint = Color.White,
                textColor = onBg,
                onClick = onOpenScan
            )
            IosSquircleShareIcon(
                icon = Icons.Rounded.Share,
                label = if (isId) "Lainnya" else "More",
                brush = Brush.verticalGradient(listOf(subtleBg, subtleBg)),
                iconTint = onBg,
                textColor = onBg,
                onClick = onSystemShare
            )
        }

        Spacer(Modifier.height(18.dp))
        HorizontalDivider(
            thickness = 0.5.dp,
            color = dividerCol,
            modifier = Modifier.padding(horizontal = 20.dp)
        )
        Spacer(Modifier.height(16.dp))

        // Apple iOS 26 style Circular Quick Actions Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            if (onQuickFavorite != null) {
                IosCircleAction(
                    icon = Icons.Rounded.FavoriteBorder,
                    label = if (isId) "Favorit" else "Favorite",
                    bg = subtleBg,
                    tint = onBg,
                    textColor = onBg,
                    onClick = { if (selectedItems.isNotEmpty()) onQuickFavorite(selectedItems) }
                )
            }
            if (onQuickMoveAlbum != null) {
                IosCircleAction(
                    icon = Icons.Rounded.DriveFileMove,
                    label = "Album",
                    bg = subtleBg,
                    tint = onBg,
                    textColor = onBg,
                    onClick = { if (selectedItems.isNotEmpty()) onQuickMoveAlbum(selectedItems) }
                )
            }
            if (onQuickHideVault != null) {
                IosCircleAction(
                    icon = Icons.Rounded.Lock,
                    label = if (isId) "Brankas" else "Vault",
                    bg = subtleBg,
                    tint = onBg,
                    textColor = onBg,
                    onClick = { if (selectedItems.isNotEmpty()) onQuickHideVault(selectedItems) }
                )
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun IosSquircleShareIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    brush: Brush,
    iconTint: Color,
    textColor: Color,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(68.dp)
            .bouncyClickable(pressedScale = 0.89f) { onClick() }
    ) {
        Box(
            modifier = Modifier
                .size(62.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(brush),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = iconTint,
                modifier = Modifier.size(30.dp)
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            color = textColor,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun IosShareOptionsBody(
    includeLocation: Boolean,
    includeAllPhotosData: Boolean,
    shareFormat: Int,
    isId: Boolean,
    groupBg: Color,
    dividerCol: Color,
    onBg: Color,
    muted: Color,
    onToggleLocation: (Boolean) -> Unit,
    onToggleAllData: (Boolean) -> Unit,
    onSelectFormat: (Int) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column {
            Text(
                text = if (isId) "SERTAKAN" else "INCLUDE",
                color = muted,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.5.sp,
                modifier = Modifier.padding(start = 12.dp, bottom = 7.dp)
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(groupBg)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isId) "Lokasi" else "Location",
                        color = onBg,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Switch(
                        checked = includeLocation,
                        onCheckedChange = onToggleLocation,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = ShareGreen,
                            uncheckedThumbColor = Color.White,
                            uncheckedTrackColor = onBg.copy(alpha = 0.16f),
                            uncheckedBorderColor = Color.Transparent
                        )
                    )
                }
                HorizontalDivider(thickness = 0.5.dp, color = dividerCol, modifier = Modifier.padding(start = 16.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isId) "Semua Data Foto" else "All Photos Data",
                        color = onBg,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Switch(
                        checked = includeAllPhotosData,
                        onCheckedChange = onToggleAllData,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = ShareGreen,
                            uncheckedThumbColor = Color.White,
                            uncheckedTrackColor = onBg.copy(alpha = 0.16f),
                            uncheckedBorderColor = Color.Transparent
                        )
                    )
                }
            }
        }

        Column {
            Text(
                text = "FORMAT",
                color = muted,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.5.sp,
                modifier = Modifier.padding(start = 12.dp, bottom = 7.dp)
            )
            val formats = if (isId) {
                listOf("Otomatis", "Saat Ini", "Paling Kompatibel")
            } else {
                listOf("Automatic", "Current", "Most Compatible")
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(groupBg)
            ) {
                formats.forEachIndexed { idx, label ->
                    if (idx > 0) {
                        HorizontalDivider(thickness = 0.5.dp, color = dividerCol, modifier = Modifier.padding(start = 16.dp))
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .bouncyClickable(pressedScale = 0.985f) { onSelectFormat(idx) }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = label,
                            color = onBg,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                        if (shareFormat == idx) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = ShareBlue,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IosSendBody(
    readiness: NearbyReadiness,
    state: FramrNearbyState,
    isId: Boolean,
    groupBg: Color,
    dividerCol: Color,
    onBg: Color,
    muted: Color,
    onTapAccess: () -> Unit,
    onTapBluetooth: () -> Unit,
    onTapWifi: () -> Unit,
    onScanQr: () -> Unit,
    onSelectPeer: (NearbyPeer) -> Unit,
    onRetry: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (!readiness.isReady) {
            IosReadinessGroup(
                readiness = readiness,
                isId = isId,
                groupBg = groupBg,
                dividerCol = dividerCol,
                onBg = onBg,
                onTapAccess = onTapAccess,
                onTapBluetooth = onTapBluetooth,
                onTapWifi = onTapWifi
            )
        } else {
            if (state.errorMessage != null) {
                IosErrorBanner(
                    message = state.errorMessage,
                    isId = isId,
                    groupBg = groupBg,
                    onBg = onBg,
                    onRetry = onRetry
                )
            }

            if (state.discoveredPeers.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(groupBg)
                        .padding(vertical = 26.dp, horizontal = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    AirDropRadar(color = ShareBlue)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = if (state.targetQrCode != null) {
                            if (isId) "Menghubungkan ke ${state.targetQrName ?: "penerima"}..." else "Connecting to ${state.targetQrName ?: "receiver"}..."
                        } else {
                            if (isId) "Mencari perangkat..." else "Searching..."
                        },
                        color = onBg,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                // Apple AirDrop "People / Devices" circular avatar bubbles
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(groupBg)
                        .padding(vertical = 18.dp, horizontal = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = if (isId) "Perangkat Terdekat" else "People Nearby",
                        color = muted,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(state.discoveredPeers, key = { it.endpointId }) { peer ->
                            val peerInitials = remember(peer.alias) {
                                val parts = peer.alias.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
                                when {
                                    parts.size >= 2 -> "${parts[0].first().uppercaseChar()}${parts[1].first().uppercaseChar()}"
                                    parts.size == 1 -> parts[0].take(2).uppercase(Locale.getDefault())
                                    else -> "FR"
                                }
                            }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .width(78.dp)
                                    .bouncyClickable(pressedScale = 0.90f) { onSelectPeer(peer) }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(66.dp)
                                        .clip(CircleShape)
                                        .border(2.dp, ShareBlue.copy(alpha = 0.85f), CircleShape)
                                        .padding(4.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.linearGradient(listOf(Color(0xFF5AC8FA), Color(0xFF007AFF)))
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = peerInitials,
                                        color = Color.White,
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(Modifier.height(7.dp))
                                Text(
                                    text = peer.alias,
                                    color = onBg,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = if (isId) "Ketuk" else "Tap",
                                    color = ShareBlue,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }

            // Single clean Scan QR pill button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(ShareBlue)
                    .bouncyClickable(pressedScale = 0.97f, onClick = onScanQr)
                    .padding(vertical = 13.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.QrCodeScanner,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (isId) "Pindai QR" else "Scan QR",
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun IosReceiveBody(
    readiness: NearbyReadiness,
    state: FramrNearbyState,
    isId: Boolean,
    groupBg: Color,
    dividerCol: Color,
    onBg: Color,
    muted: Color,
    onTapAccess: () -> Unit,
    onTapBluetooth: () -> Unit,
    onTapWifi: () -> Unit,
    onRetry: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (!readiness.isReady) {
            IosReadinessGroup(
                readiness = readiness,
                isId = isId,
                groupBg = groupBg,
                dividerCol = dividerCol,
                onBg = onBg,
                onTapAccess = onTapAccess,
                onTapBluetooth = onTapBluetooth,
                onTapWifi = onTapWifi
            )
        } else {
            if (state.errorMessage != null) {
                IosErrorBanner(
                    message = state.errorMessage,
                    isId = isId,
                    groupBg = groupBg,
                    onBg = onBg,
                    onRetry = onRetry
                )
            }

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
                    .background(groupBg)
                    .padding(vertical = 22.dp, horizontal = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (qrMatrix != null) {
                    Box(
                        modifier = Modifier
                            .size(196.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color.White)
                            .padding(14.dp)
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
                } else {
                    AirDropRadar(color = ShareGreen)
                }

                Spacer(Modifier.height(14.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(ShareGreen)
                    )
                    Text(
                        text = if (isId) "Siap menerima" else "Ready to receive",
                        color = onBg,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if (state.sessionCode.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = state.sessionCode,
                        color = muted,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 1.6.sp
                    )
                }
            }
        }
    }
}

/**
 * Clean 3-row iOS Settings-style grouped readiness list.
 * No extra paragraphs, no parentheticals, no separate Location row:
 * on Android < 13, "Akses Terdekat" automatically chains into Location prompt!
 */
@Composable
private fun IosReadinessGroup(
    readiness: NearbyReadiness,
    isId: Boolean,
    groupBg: Color,
    dividerCol: Color,
    onBg: Color,
    onTapAccess: () -> Unit,
    onTapBluetooth: () -> Unit,
    onTapWifi: () -> Unit
) {
    val accessReady = readiness.hasPermissions && (!readiness.needsLocation || readiness.isLocationOn)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(groupBg)
    ) {
        IosReadinessRow(
            icon = Icons.Rounded.Security,
            title = if (isId) "Akses Terdekat" else "Nearby Access",
            ready = accessReady,
            actionLabel = if (isId) "Izinkan" else "Allow",
            onBg = onBg,
            onClick = onTapAccess
        )
        HorizontalDivider(thickness = 0.5.dp, color = dividerCol, modifier = Modifier.padding(start = 52.dp))
        IosReadinessRow(
            icon = Icons.Rounded.Bluetooth,
            title = "Bluetooth",
            ready = readiness.isBluetoothOn,
            actionLabel = if (isId) "Aktifkan" else "Turn On",
            onBg = onBg,
            onClick = onTapBluetooth
        )
        HorizontalDivider(thickness = 0.5.dp, color = dividerCol, modifier = Modifier.padding(start = 52.dp))
        IosReadinessRow(
            icon = Icons.Rounded.Wifi,
            title = "Wi-Fi",
            ready = readiness.isWifiOn,
            actionLabel = if (isId) "Aktifkan" else "Turn On",
            onBg = onBg,
            onClick = onTapWifi
        )
    }
}

@Composable
private fun IosReadinessRow(
    icon: ImageVector,
    title: String,
    ready: Boolean,
    actionLabel: String,
    onBg: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (ready) ShareGreen else onBg,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = title,
            color = onBg,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (ready) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = ShareGreen,
                modifier = Modifier.size(22.dp)
            )
        } else {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(ShareBlue)
                    .bouncyClickable(pressedScale = 0.94f, onClick = onClick)
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text(
                    text = actionLabel,
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun AirDropTransferRoom(
    state: FramrNearbyState,
    isId: Boolean,
    groupBg: Color,
    dividerCol: Color,
    onBg: Color,
    muted: Color,
    onAction: () -> Unit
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
        // AirDrop Circular Progress Ring Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(groupBg)
                .padding(vertical = 22.dp, horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier.size(92.dp),
                contentAlignment = Alignment.Center
            ) {
                if (isWaiting) {
                    CircularProgressIndicator(
                        modifier = Modifier.fillMaxSize(),
                        strokeWidth = 4.5.dp,
                        color = accent,
                        trackColor = onBg.copy(alpha = 0.08f)
                    )
                } else {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val sw = 4.5.dp.toPx()
                        drawCircle(
                            color = onBg.copy(alpha = 0.08f),
                            style = Stroke(width = sw)
                        )
                        if (!isRejected) {
                            drawArc(
                                color = accent,
                                startAngle = -90f,
                                sweepAngle = 360f * state.overallProgress.coerceIn(0f, 1f),
                                useCenter = false,
                                style = Stroke(width = sw, cap = StrokeCap.Round)
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .size(66.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = when {
                            isDone -> Icons.Rounded.Check
                            isRejected -> Icons.Rounded.Close
                            else -> Icons.Rounded.Devices
                        },
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }

            Text(
                text = when {
                    isDone -> if (isId) "Selesai" else "Done"
                    isRejected -> if (isId) "Ditolak" else "Declined"
                    isWaiting -> if (isId) "Menunggu konfirmasi..." else "Waiting..."
                    isSender -> if (isId) "Mengirim · $pct%" else "Sending · $pct%"
                    else -> if (isId) "Menerima · $pct%" else "Receiving · $pct%"
                },
                color = onBg,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )

            if (state.speedBytesPerSec > 0L && state.phase == NearbyTransferPhase.TRANSFERRING) {
                Text(
                    text = "${formatShareSize(state.speedBytesPerSec)}/s",
                    color = muted,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        // Clean hairline file list
        if (state.transferItems.isNotEmpty()) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 180.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(groupBg),
                contentPadding = PaddingValues(vertical = 4.dp)
            ) {
                items(
                    items = state.transferItems,
                    key = { it.index }
                ) { item ->
                    if (item.index > 0) {
                        HorizontalDivider(thickness = 0.5.dp, color = dividerCol, modifier = Modifier.padding(start = 46.dp))
                    }
                    AirDropFileRow(item = item, onBg = onBg, muted = muted)
                }
            }
        }

        // Single clean action button
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(if (isDone) ShareGreen else if (isRejected) ShareBlue else ShareRed.copy(alpha = 0.14f))
                .bouncyClickable(pressedScale = 0.97f, onClick = onAction)
                .padding(vertical = 13.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = when {
                    isDone -> if (isId) "Selesai" else "Done"
                    isRejected -> if (isId) "Tutup" else "Close"
                    else -> if (isId) "Batal" else "Cancel"
                },
                color = if (isDone || isRejected) Color.White else ShareRed,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun AirDropFileRow(
    item: TransferFileItem,
    onBg: Color,
    muted: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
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
        Text(
            text = item.fileName,
            color = onBg,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = formatShareSize(item.sizeBytes),
            color = muted,
            fontSize = 12.sp
        )
    }
}

@Composable
private fun AirDropApprovalPopup(
    prompt: IncomingConnectionPrompt,
    isDark: Boolean,
    isId: Boolean,
    onReject: () -> Unit,
    onAccept: () -> Unit
) {
    val surface = if (isDark) Color(0xFF2C2C2E) else Color.White
    val onSurface = if (isDark) Color.White else Color(0xFF111113)
    val muted = if (isDark) Color(0xFFAEAEB2) else Color(0xFF6E6E73)
    val border = if (isDark) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.08f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.50f))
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
                .padding(horizontal = 32.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(surface)
                .border(0.7.dp, border, RoundedCornerShape(28.dp))
                .padding(horizontal = 22.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(CircleShape)
                    .background(ShareBlue.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.WifiTethering,
                    contentDescription = null,
                    tint = ShareBlue,
                    modifier = Modifier.size(28.dp)
                )
            }
            Text(
                text = prompt.peerName,
                color = onSurface,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                text = if (isId) "Ingin mengirim foto & video" else "Wants to share media",
                color = muted,
                fontSize = 14.sp,
                textAlign = TextAlign.Center
            )
            if (prompt.authDigits.isNotBlank()) {
                Text(
                    text = prompt.authDigits,
                    color = onSurface,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 2.sp,
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(onSurface.copy(alpha = 0.08f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(onSurface.copy(alpha = 0.09f))
                        .bouncyClickable(pressedScale = 0.96f, onClick = onReject)
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isId) "Tolak" else "Decline",
                        color = onSurface,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(ShareBlue)
                        .bouncyClickable(pressedScale = 0.96f, onClick = onAccept)
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isId) "Terima" else "Accept",
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun AirDropRadar(color: Color) {
    val infinite = rememberInfiniteTransition(label = "airDropRadar")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3000, easing = LinearEasing), RepeatMode.Restart),
        label = "radarPhase"
    )
    Box(
        modifier = Modifier.size(128.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val maxR = size.minDimension / 2f
            // Soft ambient glow behind AirDrop beacon
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(color.copy(alpha = 0.22f), Color.Transparent),
                    radius = maxR * 0.92f
                ),
                radius = maxR * 0.92f
            )
            // 3 staggered concentric AirDrop ripple rings
            for (i in 0 until 3) {
                val p = (phase + i / 3f) % 1f
                val alpha = ((1f - p) * (1f - p) * 0.55f).coerceIn(0f, 1f)
                drawCircle(
                    color = color.copy(alpha = alpha),
                    radius = maxR * (0.30f + 0.70f * p),
                    style = Stroke(width = 2.2.dp.toPx())
                )
            }
        }
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(listOf(color.copy(alpha = 0.92f), color))
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.WifiTethering,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(27.dp)
            )
        }
    }
}

@Composable
private fun IosErrorBanner(
    message: String,
    isId: Boolean,
    groupBg: Color,
    onBg: Color,
    onRetry: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(groupBg)
            .padding(horizontal = 14.dp, vertical = 12.dp),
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
            fontSize = 13.sp,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = if (isId) "Ulang" else "Retry",
            color = ShareBlue,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.bouncyClickable(pressedScale = 0.94f, onClick = onRetry)
        )
    }
}

@Composable
private fun IosActionRow(
    icon: ImageVector,
    tint: Color,
    title: String,
    onBg: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .bouncyClickable(pressedScale = 0.98f, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = title,
            color = onBg,
            fontSize = 15.5.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun IosCircleAction(
    icon: ImageVector,
    label: String,
    bg: Color,
    tint: Color,
    textColor: Color,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .width(72.dp)
            .bouncyClickable(pressedScale = 0.92f, onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(bg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(24.dp)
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


/**
 * Dedicated full-screen "Berbagi" dock tab (Apple iOS 26/27 AirDrop hub).
 * - Smooth spring-animated Terima | Kirim switcher with AnimatedContent crossfade + vertical drift.
 * - Glowing AirDrop concentric identity hero so Terima feels alive & balanced even while waiting for permissions.
 * - Built-in 3-column recent photo/video picker grid inside Kirim with smooth selection spring scale.
 */
@Composable
fun FramrShareTabScreen(
    mediaItems: List<MediaItem>,
    profileName: String = "",
    profileAvatarPath: String = "",
    profileAvatarVersion: Long = 0L,
    onOpenProfile: () -> Unit = {},
    onSendSelected: (List<MediaItem>) -> Unit,
    onFilesReceived: () -> Unit = {}
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val strings = LocalStrings.current
    val isId = strings.language == AppLanguage.INDONESIAN

    val bg = MaterialTheme.colorScheme.background
    val groupBg = if (isDark) Color(0xFF1C1C1E) else Color.White
    val subtleBg = if (isDark) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.06f)
    val dividerCol = if (isDark) Color.White.copy(alpha = 0.11f) else Color.Black.copy(alpha = 0.08f)
    val onBg = if (isDark) Color.White else Color(0xFF111113)
    val muted = if (isDark) Color(0xFFAEAEB2) else Color(0xFF6E6E73)

    var subTab by remember { mutableStateOf(0) } // 0 = Terima, 1 = Kirim
    var pickedPaths by remember { mutableStateOf(setOf<String>()) }
    var readiness by remember { mutableStateOf(FramrNearbyEngine.checkReadiness(context)) }
    val nearbyState by FramrNearbyEngine.state.collectAsState()

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, ev ->
            if (ev == Lifecycle.Event.ON_RESUME) {
                readiness = FramrNearbyEngine.checkReadiness(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        readiness = FramrNearbyEngine.checkReadiness(context)
        if (!readiness.hasPermissions) return@rememberLauncherForActivityResult
        if (readiness.needsLocation && !readiness.isLocationOn) {
            runCatching { context.startActivity(FramrNearbyEngine.buildLocationSettingsIntent()) }
        }
    }

    val btLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        readiness = FramrNearbyEngine.checkReadiness(context)
    }

    LaunchedEffect(subTab, readiness.isReady, profileName) {
        FramrNearbyEngine.customDeviceName = profileName.trim().ifEmpty { null }
        if (subTab == 0 && readiness.isReady) {
            val activeTransfer = nearbyState.phase == NearbyTransferPhase.CONNECTING ||
                nearbyState.phase == NearbyTransferPhase.WAITING_APPROVAL ||
                nearbyState.phase == NearbyTransferPhase.TRANSFERRING
            if (!activeTransfer) {
                FramrNearbyEngine.startReceiving(context, onFilesReceived)
            }
        } else if (subTab != 0) {
            FramrNearbyEngine.stopAll(context)
        }
    }

    val isInTransferRoom = nearbyState.phase == NearbyTransferPhase.CONNECTING ||
        nearbyState.phase == NearbyTransferPhase.WAITING_APPROVAL ||
        nearbyState.phase == NearbyTransferPhase.TRANSFERRING ||
        nearbyState.phase == NearbyTransferPhase.COMPLETED

    val recentPool = remember(mediaItems) {
        mediaItems.distinctBy { it.path }.take(90)
    }
    val pickedItems by remember(recentPool, pickedPaths) {
        derivedStateOf { recentPool.filter { it.path in pickedPaths } }
    }

    // Gentle AirDrop breathing pulse animation
    val pulseAnim = rememberInfiniteTransition(label = "airdropHeroPulse")
    val pulsePhase by pulseAnim.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulsePhase"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            Column(modifier = Modifier.padding(horizontal = 18.dp)) {
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = strings.tabShare,
                        color = onBg,
                        fontSize = 34.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.6).sp
                    )
                    FramrProfileAvatar(
                        name = profileName,
                        avatarPath = profileAvatarPath,
                        avatarVersion = profileAvatarVersion,
                        size = 44.dp,
                        borderColor = if (isDark) Color.White.copy(alpha = 0.20f) else Color.Black.copy(alpha = 0.10f),
                        modifier = Modifier.bouncyClickable(pressedScale = 0.88f) {
                            onOpenProfile()
                        }
                    )
                }
                Spacer(Modifier.height(12.dp))

                if (!isInTransferRoom) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(13.dp))
                            .background(subtleBg)
                            .padding(3.dp)
                    ) {
                        IosSegmentItem(
                            modifier = Modifier.weight(1f),
                            label = if (isId) "Terima" else "Receive",
                            selected = subTab == 0,
                            activeBg = groupBg,
                            onBg = onBg,
                            muted = muted,
                            onClick = {
                                if (subTab != 0) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    readiness = FramrNearbyEngine.checkReadiness(context)
                                    subTab = 0
                                }
                            }
                        )
                        IosSegmentItem(
                            modifier = Modifier.weight(1f),
                            label = if (isId) "Kirim" else "Send",
                            selected = subTab == 1,
                            activeBg = groupBg,
                            onBg = onBg,
                            muted = muted,
                            onClick = {
                                if (subTab != 1) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    subTab = 1
                                }
                            }
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                }
            }

            if (isInTransferRoom) {
                AirDropTransferRoom(
                    state = nearbyState,
                    isId = isId,
                    groupBg = groupBg,
                    dividerCol = dividerCol,
                    onBg = onBg,
                    muted = muted,
                    onAction = {
                        FramrNearbyEngine.stopAll(context)
                        if (subTab == 0 && readiness.isReady) {
                            FramrNearbyEngine.startReceiving(context, onFilesReceived)
                        }
                    }
                )
            } else {
                AnimatedContent(
                    targetState = subTab,
                    transitionSpec = {
                        (fadeIn(tween(220, easing = FastOutSlowInEasing)) +
                            slideInVertically(spring(dampingRatio = 0.86f, stiffness = 360f)) { it / 16 }) togetherWith
                            (fadeOut(tween(150, easing = FastOutLinearInEasing)) +
                                slideOutVertically(tween(150)) { -it / 24 })
                    },
                    label = "shareSubTabTransition",
                    modifier = Modifier.fillMaxWidth().weight(1f)
                ) { activeSub ->
                    if (activeSub == 0) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 18.dp)
                                .padding(bottom = 118.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            // Apple iOS 26 AirDrop Hero Identity Card connected to user Profile
                            val heroTint = if (readiness.isReady) ShareGreen else ShareBlue
                            val effectiveAlias = profileName.trim().ifEmpty { FramrNearbyEngine.deviceAlias }
                            val hasCustomIdentity = profileName.isNotBlank() || profileAvatarPath.isNotBlank()
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(24.dp))
                                    .background(groupBg)
                                    .bouncyClickable(pressedScale = 0.985f) { onOpenProfile() }
                                    .padding(vertical = 24.dp, horizontal = 18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier.size(134.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        val maxR = size.minDimension / 2f
                                        drawCircle(
                                            brush = Brush.radialGradient(
                                                colors = listOf(heroTint.copy(alpha = if (readiness.isReady) 0.22f else 0.10f), Color.Transparent),
                                                radius = maxR
                                            ),
                                            radius = maxR
                                        )
                                        val rings = if (readiness.isReady) 3 else 2
                                        for (i in 0 until rings) {
                                            val p = if (readiness.isReady) {
                                                (pulsePhase + i / rings.toFloat()) % 1f
                                            } else {
                                                0.45f + i * 0.35f
                                            }
                                            val a = if (readiness.isReady) ((1f - p) * (1f - p) * 0.52f) else 0.14f
                                            drawCircle(
                                                color = heroTint.copy(alpha = a.coerceIn(0f, 1f)),
                                                radius = maxR * (0.42f + 0.58f * p),
                                                style = Stroke(width = 1.8.dp.toPx())
                                            )
                                        }
                                    }
                                    if (hasCustomIdentity) {
                                        FramrProfileAvatar(
                                            name = effectiveAlias,
                                            avatarPath = profileAvatarPath,
                                            avatarVersion = profileAvatarVersion,
                                            size = 74.dp,
                                            borderColor = heroTint
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(66.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    Brush.verticalGradient(
                                                        if (readiness.isReady) {
                                                            listOf(Color(0xFF4CD964), Color(0xFF28CD41))
                                                        } else {
                                                            listOf(Color(0xFF38B6FF), Color(0xFF007AFF))
                                                        }
                                                    )
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.WifiTethering,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(30.dp)
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = effectiveAlias,
                                    color = onBg,
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.height(4.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(if (readiness.isReady) ShareGreen else muted.copy(alpha = 0.6f))
                                    )
                                    Text(
                                        text = if (readiness.isReady) {
                                            if (isId) "Siap menerima" else "Ready to receive"
                                        } else {
                                            if (isId) "Izin diperlukan" else "Permissions needed"
                                        },
                                        color = if (readiness.isReady) ShareGreen else muted,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                                Spacer(Modifier.height(10.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(subtleBg)
                                        .padding(horizontal = 12.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = if (isId) "Ubah Profil" else "Edit Profile",
                                        color = ShareBlue,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            Spacer(Modifier.height(14.dp))

                            androidx.compose.animation.AnimatedVisibility(
                                visible = !readiness.isReady,
                                enter = fadeIn(tween(200)) + slideInVertically(spring(dampingRatio = 0.85f, stiffness = 360f)) { it / 6 },
                                exit = fadeOut(tween(150)) + slideOutVertically(tween(150)) { -it / 6 }
                            ) {
                                IosReadinessGroup(
                                    readiness = readiness,
                                    isId = isId,
                                    groupBg = groupBg,
                                    dividerCol = dividerCol,
                                    onBg = onBg,
                                    onTapAccess = {
                                        if (!readiness.hasPermissions) {
                                            permLauncher.launch(FramrNearbyEngine.requiredPermissions())
                                        } else if (readiness.needsLocation && !readiness.isLocationOn) {
                                            runCatching { context.startActivity(FramrNearbyEngine.buildLocationSettingsIntent()) }
                                        }
                                    },
                                    onTapBluetooth = {
                                        runCatching { btLauncher.launch(FramrNearbyEngine.buildBluetoothEnableIntent()) }
                                            .onFailure { runCatching { context.startActivity(FramrNearbyEngine.buildBluetoothSettingsIntent()) } }
                                    },
                                    onTapWifi = {
                                        runCatching { context.startActivity(FramrNearbyEngine.buildWifiEnableIntent()) }
                                            .onFailure { runCatching { context.startActivity(FramrNearbyEngine.buildWifiSettingsIntent()) } }
                                    }
                                )
                            }

                            if (readiness.isReady) {
                                IosReceiveBody(
                                    readiness = readiness,
                                    state = nearbyState,
                                    isId = isId,
                                    groupBg = groupBg,
                                    dividerCol = dividerCol,
                                    onBg = onBg,
                                    muted = muted,
                                    onTapAccess = {},
                                    onTapBluetooth = {},
                                    onTapWifi = {},
                                    onRetry = { FramrNearbyEngine.startReceiving(context, onFilesReceived) }
                                )
                            }

                            Spacer(Modifier.height(18.dp))
                            Text(
                                text = if (isId) "Offline · Bluetooth & Wi-Fi" else "Offline · Bluetooth & Wi-Fi",
                                color = muted.copy(alpha = 0.68f),
                                fontSize = 11.5.sp
                            )
                        }
                    } else {
                        Box(modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp)) {
                            if (recentPool.isEmpty()) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Text(
                                        text = if (isId) "Belum ada foto atau video" else "No photos or videos yet",
                                        color = muted,
                                        fontSize = 14.sp
                                    )
                                }
                            } else {
                                LazyVerticalGrid(
                                    columns = GridCells.Fixed(3),
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(bottom = 172.dp),
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    items(recentPool, key = { "sharetab_${it.id}_${it.path}" }) { item ->
                                        val selected = item.path in pickedPaths
                                        val tileScale by animateFloatAsState(
                                            targetValue = if (selected) 0.94f else 1f,
                                            animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
                                            label = "shareTileScale"
                                        )
                                        Box(
                                            modifier = Modifier
                                                .aspectRatio(1f)
                                                .graphicsLayer {
                                                    scaleX = tileScale
                                                    scaleY = tileScale
                                                }
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    pickedPaths = if (selected) pickedPaths - item.path else pickedPaths + item.path
                                                }
                                        ) {
                                            AsyncImage(
                                                model = ImageRequest.Builder(context)
                                                    .data(item.uri)
                                                    .size(280)
                                                    .crossfade(false)
                                                    .build(),
                                                contentDescription = item.displayName,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                            if (selected) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .background(ShareBlue.copy(alpha = 0.22f))
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(6.dp)
                                                    .size(22.dp)
                                                    .clip(CircleShape)
                                                    .background(if (selected) ShareBlue else Color.Black.copy(alpha = 0.35f))
                                                    .border(1.5.dp, Color.White, CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (selected) {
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
                            }

                            androidx.compose.animation.AnimatedVisibility(
                                visible = pickedItems.isNotEmpty(),
                                enter = fadeIn(tween(180)) + slideInVertically(spring(dampingRatio = 0.78f, stiffness = 420f)) { it / 2 },
                                exit = fadeOut(tween(140)) + slideOutVertically(tween(140)) { it / 2 },
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 108.dp)
                            ) {
                                Button(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSendSelected(pickedItems)
                                    },
                                    shape = RoundedCornerShape(percent = 50),
                                    colors = ButtonDefaults.buttonColors(containerColor = ShareBlue),
                                    contentPadding = PaddingValues(horizontal = 26.dp, vertical = 12.dp)
                                ) {
                                    Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(18.dp), tint = Color.White)
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = if (isId) "Kirim (${pickedItems.size})" else "Send (${pickedItems.size})",
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        nearbyState.incomingPrompt?.let { prompt ->
            AirDropApprovalPopup(
                prompt = prompt,
                isDark = isDark,
                isId = isId,
                onReject = { FramrNearbyEngine.rejectIncomingConnection(context) },
                onAccept = { FramrNearbyEngine.acceptIncomingConnection(context) }
            )
        }
    }
}
