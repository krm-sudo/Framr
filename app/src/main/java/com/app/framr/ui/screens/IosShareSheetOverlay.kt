package com.app.framr.ui.screens
import androidx.compose.ui.graphics.Brush
import androidx.compose.animation.core.animateDpAsState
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
import com.app.framr.data.FrDropOverlayManager
import android.provider.Settings
import android.net.Uri
import android.content.Intent
import com.app.framr.data.FrDropStandbyService
import androidx.core.content.ContextCompat
import android.net.wifi.WifiManager
import android.location.LocationManager
import android.content.IntentFilter
import android.content.BroadcastReceiver
import android.bluetooth.BluetoothAdapter
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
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
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoLibrary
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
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
import coil.size.Precision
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
import com.app.framr.ui.components.GlassCircleButton
import com.app.framr.ui.components.IosIcons
import com.app.framr.ui.components.bouncyClickable
import com.app.framr.ui.components.liquidElasticInteractive
import com.app.framr.ui.components.liquidGlass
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
                slideAnim.animateTo(0f, spring(dampingRatio = 0.80f, stiffness = 210f))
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

        // Dense iOS 26 Photos Share Sheet with real jelly bounce & swipe-down dismiss (zero dead void!)
        val sheetShape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .heightIn(max = 720.dp)
                .graphicsLayer {
                    translationY = slideAnim.value * 960f + dragOffsetY.value.coerceAtLeast(0f)
                    val popScale = 1f - slideAnim.value * 0.05f
                    scaleX = popScale.coerceIn(0.92f, 1.03f)
                    scaleY = popScale.coerceIn(0.92f, 1.03f)
                    alpha = alphaAnim.value.coerceIn(0f, 1f)
                }
                .clip(sheetShape)
                .background(if (isDark) Color(0xFF101012) else Color(0xFFF2F2F7))
                .border(0.6.dp, borderCol, sheetShape)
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
                                                spring(dampingRatio = 0.78f, stiffness = 250f)
                                            )
                                        }
                                    }
                                },
                                onDragCancel = {
                                    scope.launch {
                                        dragOffsetY.animateTo(
                                            0f,
                                            spring(dampingRatio = 0.78f, stiffness = 250f)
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
                                            .liquidElasticInteractive(maxDragDp = 5.dp) {
                                                mode = ShareSheetMode.OPTIONS
                                            }
                                            .liquidGlass(
                                                hazeState = null,
                                                liquidGlassEnabled = true,
                                                reduceDynamicBlur = true,
                                                shape = CircleShape
                                            )
                                            .padding(horizontal = 10.dp, vertical = 4.dp),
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

                        // Real Framr GlassCircleButton (Kyant0 Liquid Glass + liquidElasticInteractive)
                        val showBackInHeader = !isInTransferRoom && mode != ShareSheetMode.MAIN && !startInReceiveMode
                        GlassCircleButton(
                            icon = if (showBackInHeader) IosIcons.ChevronLeft else Icons.Rounded.Close,
                            contentDescription = if (showBackInHeader) "Kembali" else "Tutup",
                            hazeState = null,
                            liquidGlassEnabled = true,
                            reduceDynamicBlur = true,
                            iconTintOverride = ShareBlue,
                            onClick = {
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
                            size = 44.dp,
                            iconSize = if (showBackInHeader) 22.dp else 21.dp
                        )
                    }
                }

                // Real Framr BouncySegmentedRow (iOS 26 full-pill sliding thumb)
                if (!isInTransferRoom && (mode == ShareSheetMode.SEND_NEARBY || mode == ShareSheetMode.RECEIVE_NEARBY)) {
                    Spacer(Modifier.height(12.dp))
                    BouncySegmentedRow(
                        options = listOf(
                            ShareSheetMode.RECEIVE_NEARBY to (if (isId) "Terima" else "Receive"),
                            ShareSheetMode.SEND_NEARBY to (if (isId) "Kirim" else "Send")
                        ),
                        selected = mode,
                        onSelect = { next ->
                            if (next == ShareSheetMode.SEND_NEARBY && selectedItems.isEmpty()) {
                                showPill(if (isId) "Pilih foto dulu" else "Pick a photo first")
                            } else if (next != mode) {
                                FramrNearbyEngine.stopAll(context)
                                refreshReadiness()
                                mode = next
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp),
                        height = 40.dp
                    )
                }

                Spacer(Modifier.height(14.dp))

                // Body content
                val contentKey = if (isInTransferRoom) "ROOM" else mode.name
                AnimatedContent(
                    targetState = contentKey,
                    transitionSpec = {
                        (fadeIn(tween(160)) +
                            slideInVertically(spring(dampingRatio = 0.84f, stiffness = 240f)) { it / 18 }) togetherWith
                            fadeOut(tween(110))
                    },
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

        // Incoming Tolak/Terima approval is handled globally by FrDropDynamicIslandOverlay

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
        val uniqueCarousel = remember(displayCarousel) { displayCarousel.distinctBy { it.path } }
        if (uniqueCarousel.isNotEmpty()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(
                    items = uniqueCarousel,
                    key = { it.path },
                    contentType = { "share_carousel_card" }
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

        // Apple iOS 26 flat quick-share icon row (zero loud gradients — authentic white AirDrop + clean monochrome tiles)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp, Alignment.Start),
            verticalAlignment = Alignment.Top
        ) {
            IosSquircleShareIcon(
                icon = Icons.Rounded.WifiTethering,
                label = "FrDrop",
                bgColor = Color.White,
                borderColor = borderCol.copy(alpha = 0.18f),
                iconTint = Color(0xFF007AFF),
                textColor = onBg,
                onClick = onOpenSend
            )
            IosSquircleShareIcon(
                icon = Icons.Rounded.QrCodeScanner,
                label = if (isId) "Pindai QR" else "Scan QR",
                bgColor = subtleBg,
                borderColor = Color.Transparent,
                iconTint = onBg,
                textColor = onBg,
                onClick = onOpenScan
            )
            IosSquircleShareIcon(
                icon = IosIcons.Share,
                label = if (isId) "Lainnya" else "More",
                bgColor = subtleBg,
                borderColor = Color.Transparent,
                iconTint = onBg,
                textColor = onBg,
                onClick = onSystemShare
            )
        }

        Spacer(Modifier.height(18.dp))

        // Authentic Apple iOS 26 Share Sheet single borderless grouped action list (label left, SF icon right)
        val actions = buildList {
            if (onQuickFavorite != null) {
                add(Triple(if (isId) "Tambah ke Favorit" else "Add to Favorites", IosIcons.Heart) {
                    if (selectedItems.isNotEmpty()) onQuickFavorite(selectedItems)
                })
            }
            if (onQuickMoveAlbum != null) {
                add(Triple(if (isId) "Pindahkan ke Album" else "Add to Album", IosIcons.FolderMove) {
                    if (selectedItems.isNotEmpty()) onQuickMoveAlbum(selectedItems)
                })
            }
            if (onQuickHideVault != null) {
                add(Triple(if (isId) "Sembunyikan ke Brankas" else "Move to Vault", IosIcons.Lock) {
                    if (selectedItems.isNotEmpty()) onQuickHideVault(selectedItems)
                })
            }
        }
        if (actions.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(groupBg)
            ) {
                actions.forEachIndexed { idx, (label, icon, onClick) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onClick)
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = label,
                            color = onBg,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Icon(
                            imageVector = icon,
                            contentDescription = label,
                            tint = onBg.copy(alpha = 0.88f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    if (idx < actions.lastIndex) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp)
                                .height(0.5.dp)
                                .background(borderCol.copy(alpha = 0.28f))
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun IosSquircleShareIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    bgColor: Color,
    borderColor: Color,
    iconTint: Color,
    textColor: Color,
    onClick: () -> Unit
) {
    val tileShape = RoundedCornerShape(17.dp)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(66.dp)
            .bouncyClickable(pressedScale = 0.89f) { onClick() }
    ) {
        Box(
            modifier = Modifier
                .size(60.dp)
                .clip(tileShape)
                .background(bgColor)
                .then(
                    if (borderColor.alpha > 0f) Modifier.border(0.5.dp, borderColor, tileShape)
                    else Modifier
                ),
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
                    BouncyIosToggle(
                        checked = includeLocation,
                        onCheckedChange = onToggleLocation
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
                    BouncyIosToggle(
                        checked = includeAllPhotosData,
                        onCheckedChange = onToggleAllData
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
                            .clickable { onSelectFormat(idx) }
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
    onRetry: () -> Unit,
    scrollable: Boolean = true,
    horizontalPadding: Dp = 18.dp
) {
    val bodyMod = Modifier
        .fillMaxWidth()
        .padding(horizontal = horizontalPadding)
        .then(if (scrollable) Modifier.verticalScroll(rememberScrollState()) else Modifier)
    Column(
        modifier = bodyMod,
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
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val cardBorder = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(groupBg)
            .border(0.5.dp, cardBorder, RoundedCornerShape(22.dp))
    ) {
        IosReadinessRow(
            sfKind = 0,
            title = if (isId) "Akses Terdekat" else "Nearby Access",
            ready = accessReady,
            actionLabel = if (isId) "Izinkan" else "Allow",
            onBg = onBg,
            onClick = onTapAccess
        )
        HorizontalDivider(thickness = 0.5.dp, color = dividerCol, modifier = Modifier.padding(start = 56.dp))
        IosReadinessRow(
            sfKind = 1,
            title = "Bluetooth",
            ready = readiness.isBluetoothOn,
            actionLabel = if (isId) "Aktifkan" else "Turn On",
            onBg = onBg,
            onClick = onTapBluetooth
        )
        HorizontalDivider(thickness = 0.5.dp, color = dividerCol, modifier = Modifier.padding(start = 56.dp))
        IosReadinessRow(
            sfKind = 2,
            title = "Wi-Fi",
            ready = readiness.isWifiOn,
            actionLabel = if (isId) "Aktifkan" else "Turn On",
            onBg = onBg,
            onClick = onTapWifi
        )
    }
}

@Composable
private fun MinimalistSfIcon(
    kind: Int,
    tint: Color,
    modifier: Modifier = Modifier
) {
    // Optically calibrated Apple SF Symbols (No Box) vectors matching C. Minimalist SF:
    // 0 = AirDrop / Akses Terdekat (3 balanced concentric open-bottom arcs + center dot)
    // 1 = Bluetooth (crisp SF Bluetooth rune with matched optical height & weight)
    // 2 = Wi-Fi (bold Apple SF wifi: 2 crisp thick arcs + equal-gap solid bottom dot, optically centered)
    // 3 = Mode Standby (clean concentric pulse arcs + dot)
    Canvas(modifier = modifier.size(26.dp)) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        when (kind) {
            0 -> {
                val sw = 1.75.dp.toPx()
                val cyArc = h * 0.53f
                val radii = floatArrayOf(w * 0.43f, w * 0.305f, w * 0.18f)
                for (r in radii) {
                    drawArc(
                        color = tint,
                        startAngle = 126f,
                        sweepAngle = 288f,
                        useCenter = false,
                        topLeft = Offset(cx - r, cyArc - r),
                        size = androidx.compose.ui.geometry.Size(r * 2f, r * 2f),
                        style = Stroke(width = sw, cap = StrokeCap.Round)
                    )
                }
                drawCircle(
                    color = tint,
                    radius = 1.65.dp.toPx(),
                    center = Offset(cx, cyArc)
                )
            }
            1 -> {
                val sw = 1.75.dp.toPx()
                val path = Path().apply {
                    moveTo(w * 0.25f, h * 0.29f)
                    lineTo(w * 0.74f, h * 0.70f)
                    lineTo(w * 0.50f, h * 0.89f)
                    lineTo(w * 0.50f, h * 0.11f)
                    lineTo(w * 0.74f, h * 0.30f)
                    lineTo(w * 0.25f, h * 0.71f)
                }
                drawPath(
                    path = path,
                    color = tint,
                    style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }
            2 -> {
                val sw = 2.65.dp.toPx()
                val pivotY = h * 0.808f
                val r1 = w * 0.55f
                val r2 = w * 0.354f
                drawArc(
                    color = tint,
                    startAngle = 226f,
                    sweepAngle = 88f,
                    useCenter = false,
                    topLeft = Offset(cx - r1, pivotY - r1),
                    size = androidx.compose.ui.geometry.Size(r1 * 2f, r1 * 2f),
                    style = Stroke(width = sw, cap = StrokeCap.Round)
                )
                drawArc(
                    color = tint,
                    startAngle = 226f,
                    sweepAngle = 88f,
                    useCenter = false,
                    topLeft = Offset(cx - r2, pivotY - r2),
                    size = androidx.compose.ui.geometry.Size(r2 * 2f, r2 * 2f),
                    style = Stroke(width = sw, cap = StrokeCap.Round)
                )
                drawCircle(
                    color = tint,
                    radius = 2.55.dp.toPx(),
                    center = Offset(cx, h * 0.70f)
                )
            }
            else -> {
                val sw = 1.75.dp.toPx()
                val cyArc = h * 0.52f
                val outerR = w * 0.42f
                val innerR = w * 0.255f
                drawArc(
                    color = tint,
                    startAngle = 140f,
                    sweepAngle = 260f,
                    useCenter = false,
                    topLeft = Offset(cx - outerR, cyArc - outerR),
                    size = androidx.compose.ui.geometry.Size(outerR * 2f, outerR * 2f),
                    style = Stroke(width = sw, cap = StrokeCap.Round)
                )
                drawArc(
                    color = tint,
                    startAngle = 146f,
                    sweepAngle = 248f,
                    useCenter = false,
                    topLeft = Offset(cx - innerR, cyArc - innerR),
                    size = androidx.compose.ui.geometry.Size(innerR * 2f, innerR * 2f),
                    style = Stroke(width = sw, cap = StrokeCap.Round)
                )
                drawCircle(
                    color = tint,
                    radius = 1.65.dp.toPx(),
                    center = Offset(cx, cyArc)
                )
            }
        }
    }
}

@Composable
private fun IosReadinessRow(
    sfKind: Int,
    title: String,
    ready: Boolean,
    actionLabel: String,
    onBg: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !ready, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier.size(26.dp),
            contentAlignment = Alignment.Center
        ) {
            MinimalistSfIcon(
                kind = sfKind,
                tint = onBg
            )
        }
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
                    .bouncyClickable(pressedScale = 0.94f, onClick = onClick)
                    .clip(CircleShape)
                    .background(ShareBlue)
                    .padding(horizontal = 15.dp, vertical = 6.dp)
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
    val phaseState = infinite.animateFloat(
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
            val phase = phaseState.value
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
private fun IosShareHorizontalActionButton(
    icon: ImageVector,
    label: String,
    tint: Color,
    bgColor: Color,
    borderColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = modifier
            .liquidElasticInteractive(maxDragDp = 5.dp, onClick = onClick)
            .clip(shape)
            .background(bgColor)
            .border(0.5.dp, borderColor, shape)
            .padding(horizontal = 10.dp, vertical = 13.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = label,
            color = tint,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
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
    isTabActive: Boolean = true,
    standbyEnabled: Boolean = false,
    standbyMinutes: Int = 10,
    onToggleStandby: (Boolean) -> Unit = {},
    onStandbyMinutesChange: (Int) -> Unit = {},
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
    var hasOverlayPerm by remember { mutableStateOf(FrDropOverlayManager.canShowOverlay(context)) }
    var promptedOverlayThisSession by remember { mutableStateOf(false) }
    val nearbyState by FramrNearbyEngine.state.collectAsState()

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, context) {
        val obs = LifecycleEventObserver { _, ev ->
            if (ev == Lifecycle.Event.ON_RESUME) {
                readiness = FramrNearbyEngine.checkReadiness(context)
                hasOverlayPerm = FrDropOverlayManager.canShowOverlay(context)
            }
        }
        val radioReceiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, intent: Intent?) {
                val updated = FramrNearbyEngine.checkReadiness(context)
                readiness = updated
                if (!updated.isReady) {
                    FrDropStandbyService.stop(context)
                    if (FramrNearbyEngine.state.value.phase != NearbyTransferPhase.IDLE &&
                        FramrNearbyEngine.state.value.phase != NearbyTransferPhase.TRANSFERRING
                    ) {
                        FramrNearbyEngine.stopAll(context)
                    }
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
            addAction(WifiManager.WIFI_STATE_CHANGED_ACTION)
            addAction(LocationManager.PROVIDERS_CHANGED_ACTION)
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        val registered = runCatching {
            ContextCompat.registerReceiver(
                context,
                radioReceiver,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
            true
        }.getOrDefault(false)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(obs)
            if (registered) runCatching { context.unregisterReceiver(radioReceiver) }
        }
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

    LaunchedEffect(isTabActive, subTab, readiness.isReady, standbyEnabled, profileName) {
        FramrNearbyEngine.customDeviceName = profileName.trim().ifEmpty { null }
        val activeTransfer = nearbyState.incomingPrompt != null ||
            nearbyState.phase == NearbyTransferPhase.CONNECTING ||
            nearbyState.phase == NearbyTransferPhase.WAITING_APPROVAL ||
            nearbyState.phase == NearbyTransferPhase.TRANSFERRING
        val shouldReceive = readiness.isReady && ((isTabActive && subTab == 0) || standbyEnabled)
        if (shouldReceive) {
            if (!activeTransfer && nearbyState.role != NearbyRole.RECEIVER) {
                FramrNearbyEngine.startReceiving(context, onFilesReceived)
            }
        } else if (!activeTransfer) {
            if (nearbyState.phase != NearbyTransferPhase.IDLE) {
                FramrNearbyEngine.stopAll(context)
            }
        }
    }

    // Authentic iOS AirDrop flow: after receiving finishes, automatically return to ready-to-receive
    // without forcing the user to manually tap "Selesai"
    LaunchedEffect(nearbyState.phase, nearbyState.role, subTab, readiness.isReady) {
        if (nearbyState.role == NearbyRole.RECEIVER &&
            (nearbyState.phase == NearbyTransferPhase.COMPLETED || nearbyState.phase == NearbyTransferPhase.REJECTED)
        ) {
            delay(1750L)
            FramrNearbyEngine.stopAll(context)
            if (subTab == 0 && readiness.isReady) {
                FramrNearbyEngine.startReceiving(context, onFilesReceived)
            }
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
                    BouncySegmentedRow(
                        options = listOf(
                            0 to (if (isId) "Terima" else "Receive"),
                            1 to (if (isId) "Kirim" else "Send")
                        ),
                        selected = subTab,
                        onSelect = { next ->
                            if (next != subTab) {
                                if (next == 0) readiness = FramrNearbyEngine.checkReadiness(context)
                                subTab = next
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        height = 42.dp
                    )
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
                        (fadeIn(tween(180)) +
                            slideInVertically(spring(dampingRatio = 0.84f, stiffness = 240f)) { it / 18 }) togetherWith
                            (fadeOut(tween(130)) +
                                slideOutVertically(tween(130)) { -it / 22 })
                    },
                    label = "shareSubTabTransition",
                    modifier = Modifier.fillMaxWidth().weight(1f)
                ) { activeSub ->
                    if (activeSub == 0) {
                        // Scoped to Terima tab only — zero wasted frame ticks on Kirim grid or transfer room
                        val pulseAnim = rememberInfiniteTransition(label = "airdropHeroPulse")
                        val pulsePhaseState = pulseAnim.animateFloat(
                            initialValue = 0f,
                            targetValue = 1f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(2200, easing = FastOutSlowInEasing),
                                repeatMode = RepeatMode.Restart
                            ),
                            label = "pulsePhase"
                        )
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
                            val cardBorder = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(24.dp))
                                    .background(groupBg)
                                    .border(0.5.dp, cardBorder, RoundedCornerShape(24.dp))
                                    .clickable { onOpenProfile() }
                                    .padding(vertical = 20.dp, horizontal = 18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier.size(134.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        val pulsePhase = pulsePhaseState.value
                                        val maxR = size.minDimension / 2f
                                        val breath = 0.5f + 0.5f * kotlin.math.sin(pulsePhase * 2.0 * Math.PI).toFloat()
                                        val glowAlpha = if (readiness.isReady) {
                                            0.18f + 0.08f * breath
                                        } else {
                                            0.11f + 0.06f * breath
                                        }
                                        drawCircle(
                                            brush = Brush.radialGradient(
                                                colors = listOf(heroTint.copy(alpha = glowAlpha), Color.Transparent),
                                                radius = maxR
                                            ),
                                            radius = maxR
                                        )
                                        // Smooth 3-ring AirDrop signal waves (gentle calm ripple even before permissions!)
                                        val rings = 3
                                        for (i in 0 until rings) {
                                            val p = (pulsePhase + i / rings.toFloat()) % 1f
                                            val fadeInEdge = (p / 0.18f).coerceIn(0f, 1f)
                                            val fadeOutEdge = (1f - p) * (1f - p)
                                            val peak = if (readiness.isReady) 0.52f else 0.34f
                                            val a = (fadeInEdge * fadeOutEdge * peak).coerceIn(0f, 1f)
                                            val strokeDp = if (readiness.isReady) 1.8.dp else 1.5.dp
                                            drawCircle(
                                                color = heroTint.copy(alpha = a),
                                                radius = maxR * (0.40f + 0.60f * p),
                                                style = Stroke(width = strokeDp.toPx())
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

                            }

                            Spacer(Modifier.height(14.dp))

                            androidx.compose.animation.AnimatedVisibility(
                                visible = !readiness.isReady,
                                enter = fadeIn(tween(200)) + slideInVertically(spring(dampingRatio = 0.85f, stiffness = 360f)) { it / 6 },
                                exit = fadeOut(tween(150)) + slideOutVertically(tween(150)) { -it / 6 }
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = if (isId) "KONEKSI" else "CONNECTION",
                                        color = muted,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = 0.6.sp,
                                        modifier = Modifier.padding(start = 12.dp, bottom = 6.dp)
                                    )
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
                                    onRetry = { FramrNearbyEngine.startReceiving(context, onFilesReceived) },
                                    scrollable = false,
                                    horizontalPadding = 0.dp
                                )
                            }

                            Spacer(Modifier.height(12.dp))

                            // FrDrop Mode Standby toggle + sleek iOS segmented auto-off selector (5 / 10 / 15 mnt)
                            val standbyAvailable = readiness.isReady
                            val effectiveStandby = standbyEnabled && standbyAvailable
                            val standbyInteraction = remember { MutableInteractionSource() }
                            val handleStandbyToggle: (Boolean) -> Unit = { nextEnabled ->
                                onToggleStandby(nextEnabled)
                                if (nextEnabled && !hasOverlayPerm && !promptedOverlayThisSession) {
                                    promptedOverlayThisSession = true
                                    runCatching {
                                        context.startActivity(
                                            Intent(
                                                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                                Uri.parse("package:${context.packageName}")
                                            )
                                        )
                                    }
                                }
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(groupBg)
                                    .border(0.5.dp, cardBorder, RoundedCornerShape(22.dp))
                                    .alpha(if (standbyAvailable) 1f else 0.48f)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(
                                            enabled = standbyAvailable,
                                            interactionSource = standbyInteraction,
                                            indication = null
                                        ) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            handleStandbyToggle(!effectiveStandby)
                                        }
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Box(
                                        modifier = Modifier.size(26.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        MinimalistSfIcon(
                                            kind = 3,
                                            tint = if (effectiveStandby) ShareGreen else onBg
                                        )
                                    }
                                    Text(
                                        text = if (isId) "Mode Standby" else "Standby Mode",
                                        color = onBg,
                                        fontSize = 15.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        modifier = Modifier.weight(1f)
                                    )
                                    BouncyIosToggle(
                                        checked = effectiveStandby,
                                        enabled = standbyAvailable,
                                        onCheckedChange = { if (standbyAvailable) handleStandbyToggle(it) },
                                        interactionSource = standbyInteraction
                                    )
                                }
                                AnimatedVisibility(visible = effectiveStandby) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        HorizontalDivider(
                                            thickness = 0.5.dp,
                                            color = dividerCol,
                                            modifier = Modifier.padding(start = 56.dp, end = 16.dp)
                                        )
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 11.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = if (isId) "Mati Otomatis" else "Auto-Off",
                                                color = muted,
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.Medium
                                            )
                                            Row(
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (isDark) Color.White.copy(alpha = 0.08f)
                                                        else Color.Black.copy(alpha = 0.06f)
                                                    )
                                                    .padding(3.dp),
                                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                listOf(5, 10, 15).forEach { min ->
                                                    val selected = standbyMinutes == min
                                                    Box(
                                                        modifier = Modifier
                                                            .clip(CircleShape)
                                                            .background(
                                                                if (selected) {
                                                                    if (isDark) Color(0xFF3A3A3C) else Color.White
                                                                } else Color.Transparent
                                                            )
                                                            .clickable {
                                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                onStandbyMinutesChange(min)
                                                            }
                                                            .padding(horizontal = 12.dp, vertical = 5.dp),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Text(
                                                            text = if (isId) "$min mnt" else "${min}m",
                                                            color = if (selected) onBg else muted,
                                                            fontSize = 12.5.sp,
                                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                                            maxLines = 1
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(Modifier.height(12.dp))

                            // Single useful quick action (no duplicate profile/identity buttons; elastic applied to whole card box!)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(groupBg)
                                    .border(0.5.dp, cardBorder, RoundedCornerShape(22.dp))
                                    .clickable { subTab = 1 }
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier.size(26.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = IosIcons.Share,
                                        contentDescription = null,
                                        tint = onBg,
                                        modifier = Modifier.size(23.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isId) "Kirim Media" else "Send Media",
                                        color = onBg,
                                        fontSize = 15.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = if (isId) "${mediaItems.size} item siap" else "${mediaItems.size} items ready",
                                        color = muted,
                                        fontSize = 12.5.sp,
                                        maxLines = 1
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = muted.copy(alpha = 0.65f),
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = if (isId) "Offline P2P · Kualitas Asli" else "Offline P2P · Original Quality",
                                color = muted.copy(alpha = 0.62f),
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
                                    items(recentPool, key = { "sharetab_${it.id}_${it.path}" }, contentType = { "share_pick" }) { item ->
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
                                            val pickReq = remember(item.uri) {
                                                ImageRequest.Builder(context)
                                                    .data(item.uri)
                                                    .size(240)
                                                    .precision(Precision.INEXACT)
                                                    .allowRgb565(true)
                                                    .crossfade(false)
                                                    .build()
                                            }
                                            AsyncImage(
                                                model = pickReq,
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
                                    .navigationBarsPadding()
                                    .padding(bottom = 96.dp)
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

        // Incoming Tolak/Terima approval is rendered globally by FrDropDynamicIslandOverlay
    }
}


/**
 * In-App Apple AirDrop Dynamic Island Top Morph Popup ("FrDrop").
 * Matches reference 307754.jpg + WWDC25 fluid spring morph:
 * - WAITING_APPROVAL: Expanded pitch-black 36.dp top card with blue AirDrop radar + mini sender avatar badge,
 *   rounded preview tile on the right, and side-by-side Tolak (#3A3A3C) & Terima (#0A325C / #309CFF) pills.
 * - CONNECTING / TRANSFERRING: Smoothly morphs into a compact live-progress pill at top of screen.
 * - COMPLETED: Morphs to compact green checkmark pill ("Tersimpan di Framr") and auto-dismisses.
 */
@Composable
fun FrDropDynamicIslandOverlay(
    suppressWhenShareSheetOpen: Boolean,
    onOpenShareTab: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val strings = LocalStrings.current
    val isId = strings.language == AppLanguage.INDONESIAN
    val nearbyState by FramrNearbyEngine.state.collectAsState()

    val incoming = nearbyState.incomingPrompt
    var dismissedTerminal by remember { mutableStateOf(false) }
    LaunchedEffect(nearbyState.phase, nearbyState.connectedEndpointId, incoming) {
        if (incoming == null && (
                nearbyState.phase == NearbyTransferPhase.COMPLETED ||
                nearbyState.phase == NearbyTransferPhase.REJECTED ||
                nearbyState.phase == NearbyTransferPhase.ERROR
            )
        ) {
            dismissedTerminal = false
            kotlinx.coroutines.delay(2600L)
            dismissedTerminal = true
        } else {
            dismissedTerminal = false
        }
    }

    // Dynamic Island Mode:
    // 0 = Incoming Tolak/Terima (exact 307754.jpg) — NEVER suppressed so receiver always sees it on ANY screen!
    // 1 = Live Progress (CONNECTING / WAITING_APPROVAL / TRANSFERRING)
    // 2 = Completed (Tersimpan di Framr / Terkirim)
    // 3 = Rejected / Error
    val islandMode = when {
        incoming != null -> 0
        suppressWhenShareSheetOpen -> -1
        nearbyState.phase == NearbyTransferPhase.CONNECTING ||
            nearbyState.phase == NearbyTransferPhase.WAITING_APPROVAL ||
            nearbyState.phase == NearbyTransferPhase.TRANSFERRING -> 1
        nearbyState.phase == NearbyTransferPhase.COMPLETED && !dismissedTerminal -> 2
        (nearbyState.phase == NearbyTransferPhase.REJECTED || nearbyState.phase == NearbyTransferPhase.ERROR) && !dismissedTerminal -> 3
        else -> -1
    }
    val isVisible = islandMode >= 0

    Box(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(top = 6.dp, start = 14.dp, end = 14.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        AnimatedVisibility(
            visible = isVisible,
            enter = slideInVertically(
                initialOffsetY = { -it / 3 },
                animationSpec = spring(dampingRatio = 0.62f, stiffness = 175f)
            ) + fadeIn(tween(240)) + scaleIn(
                initialScale = 0.36f,
                transformOrigin = TransformOrigin(0.5f, 0f),
                animationSpec = spring(dampingRatio = 0.58f, stiffness = 175f)
            ),
            exit = slideOutVertically(
                targetOffsetY = { -it / 2 },
                animationSpec = tween(260, easing = FastOutSlowInEasing)
            ) + fadeOut(tween(220)) + scaleOut(
                targetScale = 0.45f,
                transformOrigin = TransformOrigin(0.5f, 0f),
                animationSpec = tween(250, easing = FastOutSlowInEasing)
            )
        ) {
            val isExpandedApproval = islandMode == 0
            val cornerDp by animateDpAsState(
                targetValue = if (isExpandedApproval) 36.dp else 28.dp,
                animationSpec = spring(dampingRatio = 0.60f, stiffness = 200f),
                label = "frDropIslandCorner"
            )
            val islandShape = RoundedCornerShape(cornerDp)
            val peerName = incoming?.peerName?.takeIf { it.isNotBlank() }
                ?: nearbyState.connectedPeerName?.takeIf { it.isNotBlank() }
                ?: if (isId) "Perangkat Framr" else "Framr Device"
            val pct = (nearbyState.overallProgress * 100f).toInt().coerceIn(0, 100)

            Box(
                modifier = Modifier
                    .shadow(
                        elevation = 24.dp,
                        shape = islandShape,
                        ambientColor = Color.Black.copy(alpha = 0.70f),
                        spotColor = Color.Black.copy(alpha = 0.70f)
                    )
                    .clip(islandShape)
                    .background(Color(0xFF000000))
                    .border(0.6.dp, Color.White.copy(alpha = 0.13f), islandShape),
                contentAlignment = Alignment.TopCenter
            ) {
                AnimatedContent(
                    targetState = islandMode,
                    contentAlignment = Alignment.TopCenter,
                    transitionSpec = {
                        (fadeIn(tween(220, delayMillis = 55)) + scaleIn(
                            initialScale = 0.92f,
                            animationSpec = spring(dampingRatio = 0.62f, stiffness = 210f)
                        ) togetherWith fadeOut(tween(130))).using(
                            SizeTransform(clip = true) { _, _ ->
                                spring(dampingRatio = 0.60f, stiffness = 200f)
                            }
                        )
                    },
                    label = "frDropIslandMorph"
                ) { mode ->
                    when (mode) {
                        0 -> {
                            // Exact 307754.jpg pitch-black AirDrop Dynamic Island Confirmation Popup
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = 12.dp)
                                    ) {
                                        Box(modifier = Modifier.size(40.dp)) {
                                            Icon(
                                                imageVector = Icons.Rounded.WifiTethering,
                                                contentDescription = "FrDrop",
                                                tint = Color(0xFF0A84FF),
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .align(Alignment.TopStart)
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .size(18.dp)
                                                    .align(Alignment.BottomEnd)
                                                    .clip(CircleShape)
                                                    .background(Color(0xFF8E95A2))
                                                    .border(1.5.dp, Color.Black, CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = peerName.firstOrNull()?.uppercaseChar()?.toString() ?: "F",
                                                    color = Color.White,
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = "FrDrop",
                                            color = Color.White,
                                            fontSize = 16.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        val itemSummary = remember(incoming?.itemCount, incoming?.photoCount, incoming?.videoCount, isId) {
                                            val total = incoming?.itemCount ?: 0
                                            val photos = incoming?.photoCount ?: 0
                                            val videos = incoming?.videoCount ?: 0
                                            when {
                                                total <= 0 -> if (isId) "media" else "media"
                                                videos == 0 -> if (isId) "$photos foto" else if (photos == 1) "a photo" else "$photos photos"
                                                photos == 0 -> if (isId) "$videos video" else if (videos == 1) "a video" else "$videos videos"
                                                else -> if (isId) "$total media" else "$total items"
                                            }
                                        }
                                        Text(
                                            text = if (isId) {
                                                "$peerName ingin berbagi $itemSummary"
                                            } else {
                                                "$peerName would like to share $itemSummary"
                                            },
                                            color = Color(0xFF98989F),
                                            fontSize = 13.5.sp,
                                            lineHeight = 17.sp,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val digits = incoming?.authDigits.orEmpty()
                                        if (digits.isNotBlank()) {
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = digits.toCharArray().joinToString(" "),
                                                color = Color.White.copy(alpha = 0.55f),
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                letterSpacing = 1.sp
                                            )
                                        }
                                    }

                                    // Rounded-square preview card on the right (307754.jpg — shows real first photo/video thumbnail!)
                                    val previewBitmap = remember(incoming?.previewBytes) {
                                        incoming?.previewBytes?.let { bytes ->
                                            runCatching {
                                                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                                            }.getOrNull()
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(76.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(Color(0xFF1C1C1E))
                                            .border(0.5.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(16.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (previewBitmap != null) {
                                            androidx.compose.foundation.Image(
                                                bitmap = previewBitmap,
                                                contentDescription = null,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Rounded.PhotoLibrary,
                                                contentDescription = null,
                                                tint = Color(0xFF0A84FF).copy(alpha = 0.88f),
                                                modifier = Modifier.size(32.dp)
                                            )
                                        }
                                    }
                                }

                                // Side-by-side full-pill Tolak & Terima buttons (exact 307754.jpg palette)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(45.dp)
                                            .bouncyClickable(pressedScale = 0.95f) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                FramrNearbyEngine.rejectIncomingConnection(context)
                                            }
                                            .clip(CircleShape)
                                            .background(Color(0xFF3A3A3C)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (isId) "Tolak" else "Decline",
                                            color = Color.White,
                                            fontSize = 15.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(45.dp)
                                            .bouncyClickable(pressedScale = 0.95f) {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                FramrNearbyEngine.acceptIncomingConnection(context)
                                            }
                                            .clip(CircleShape)
                                            .background(Color(0xFF0A325C)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (isId) "Terima" else "Accept",
                                            color = Color(0xFF309CFF),
                                            fontSize = 15.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }

                        2 -> {
                            Row(
                                modifier = Modifier
                                    .clickable { onOpenShareTab() }
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(9.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = ShareGreen,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = if (nearbyState.role == NearbyRole.SENDER) {
                                        if (isId) "Berhasil terkirim" else "Sent successfully"
                                    } else {
                                        if (isId) "Tersimpan di Framr" else "Saved to Framr"
                                    },
                                    color = Color.White,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }

                        3 -> {
                            Row(
                                modifier = Modifier
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(9.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = null,
                                    tint = ShareRed,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (nearbyState.phase == NearbyTransferPhase.REJECTED) {
                                        if (isId) "FrDrop ditolak" else "FrDrop declined"
                                    } else {
                                        if (isId) "Transfer gagal" else "Transfer failed"
                                    },
                                    color = Color.White,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }

                        else -> {
                            // Live-progress Dynamic Island popup pill (CONNECTING / WAITING_APPROVAL / TRANSFERRING)
                            Row(
                                modifier = Modifier
                                    .clickable { onOpenShareTab() }
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WifiTethering,
                                    contentDescription = null,
                                    tint = Color(0xFF0A84FF),
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = when (nearbyState.phase) {
                                        NearbyTransferPhase.CONNECTING -> if (isId) "Menghubungkan..." else "Connecting..."
                                        NearbyTransferPhase.WAITING_APPROVAL -> if (isId) "Menunggu konfirmasi..." else "Waiting for approval..."
                                        else -> {
                                            val verb = if (nearbyState.role == NearbyRole.SENDER) {
                                                if (isId) "Mengirim" else "Sending"
                                            } else {
                                                if (isId) "Menerima" else "Receiving"
                                            }
                                            "$verb · $pct%"
                                        }
                                    },
                                    color = Color.White,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                                if (nearbyState.phase == NearbyTransferPhase.TRANSFERRING) {
                                    CircularProgressIndicator(
                                        progress = { nearbyState.overallProgress.coerceIn(0f, 1f) },
                                        color = Color(0xFF0A84FF),
                                        trackColor = Color.White.copy(alpha = 0.20f),
                                        strokeWidth = 2.4.dp,
                                        modifier = Modifier.size(18.dp)
                                    )
                                } else {
                                    CircularProgressIndicator(
                                        color = Color(0xFF0A84FF),
                                        strokeWidth = 2.2.dp,
                                        modifier = Modifier.size(16.dp)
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
