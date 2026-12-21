package com.app.framr.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.app.framr.data.AppLanguage
import com.app.framr.data.LocalSendEngine
import com.app.framr.data.LocalSendPeer
import com.app.framr.data.MediaItem
import com.app.framr.data.QrCodeGenerator
import com.app.framr.data.ReceivedLocalFile
import com.app.framr.ui.components.bouncyClickable
import com.app.framr.ui.i18n.LocalStrings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

private enum class ShareSheetMode {
    MAIN,
    NEARBY,
    QR_LINK,
    RECEIVE
}

private val ShareBlue = Color(0xFF0A84FF)
private val ShareGreen = Color(0xFF30D158)
private val ShareIndigo = Color(0xFF5E5CE6)
private val ShareOrange = Color(0xFFFF9F0A)

/**
 * iOS 26 Photos-style Share Sheet with:
 * - Header thumbnail + item count + X close button
 * - Horizontal selectable photo strip with blue checkmarks
 * - LocalSend v2 Nearby Transfer (compatible with official LocalSend on PC/Mac/iOS/Android)
 * - Pure-Kotlin QR Code & Wi-Fi Browser Download Link (zero external libraries!)
 * - LocalSend Receive Mode (saves straight to Pictures/Framr Received)
 * - System Share + Quick Action Circles (Favorit, Pindah Album, Brankas)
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
    val sheetBg = if (isDark) Color(0xFF16161B) else Color(0xFFF2F2F7)
    val cardBg = if (isDark) Color(0xFF23232A) else Color(0xFFFFFFFF)
    val circleActionBg = if (isDark) Color.White.copy(alpha = 0.11f) else Color.Black.copy(alpha = 0.06f)
    val onBg = if (isDark) Color.White else Color(0xFF111113)
    val muted = if (isDark) Color.White.copy(alpha = 0.62f) else Color(0xFF636366)
    val borderCol = if (isDark) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.08f)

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
    val latestSelectedItems = rememberUpdatedState(selectedItems)

    var mode by remember(visible, startInReceiveMode) {
        mutableStateOf(if (startInReceiveMode) ShareSheetMode.RECEIVE else ShareSheetMode.MAIN)
    }

    // LocalSend runtime states
    val discoveredPeers = remember(visible) { mutableStateMapOf<String, LocalSendPeer>() }
    var sendingToPeer by remember(visible) { mutableStateOf<LocalSendPeer?>(null) }
    var sendProgress by remember(visible) { mutableFloatStateOf(0f) }
    var sendStatus by remember(visible) { mutableStateOf("") }
    var serverPort by remember(visible) { mutableIntStateOf(LocalSendEngine.DEFAULT_PORT) }
    var localIp by remember(visible) { mutableStateOf<String?>(null) }
    var receivedFiles by remember(visible) { mutableStateOf<List<ReceivedLocalFile>>(emptyList()) }

    val needsNetwork = visible && (mode == ShareSheetMode.NEARBY || mode == ShareSheetMode.QR_LINK || mode == ShareSheetMode.RECEIVE)

    // Start local HTTP server when in QR_LINK or RECEIVE mode
    DisposableEffect(visible, mode) {
        var server: LocalSendEngine.LocalHttpServer? = null
        if (visible && (mode == ShareSheetMode.QR_LINK || mode == ShareSheetMode.RECEIVE)) {
            localIp = LocalSendEngine.getLocalIpv4Address()
            val srv = LocalSendEngine.LocalHttpServer(
                context = context,
                sharedItemsProvider = { latestSelectedItems.value },
                onFileReceived = { rec ->
                    scope.launch(Dispatchers.Main) {
                        receivedFiles = listOf(rec) + receivedFiles
                        onFilesReceived()
                        Toast.makeText(
                            context,
                            if (isId) "Diterima: ${rec.fileName}" else "Received: ${rec.fileName}",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            )
            serverPort = runCatching { srv.start() }.getOrDefault(LocalSendEngine.DEFAULT_PORT)
            server = srv
        }
        onDispose {
            server?.stop()
        }
    }

    // Run LocalSend v2 UDP multicast discovery when in NEARBY or RECEIVE mode
    LaunchedEffect(visible, mode, serverPort) {
        if (visible && (mode == ShareSheetMode.NEARBY || mode == ShareSheetMode.RECEIVE)) {
            localIp = LocalSendEngine.getLocalIpv4Address()
            LocalSendEngine.runDiscoveryLoop(
                context = context,
                listenPort = serverPort,
                onPeerFound = { peer ->
                    scope.launch(Dispatchers.Main) {
                        discoveredPeers[peer.fingerprint] = peer
                    }
                }
            )
        }
    }

    BackHandler(enabled = visible) {
        if (mode != ShareSheetMode.MAIN && !startInReceiveMode) {
            mode = ShareSheetMode.MAIN
        } else {
            onDismiss()
        }
    }

    val totalBytes = remember(selectedItems) { selectedItems.sumOf { it.sizeBytes.coerceAtLeast(0L) } }
    val sizeSummary = remember(totalBytes) {
        when {
            totalBytes >= 1_073_741_824L -> String.format(Locale.US, "%.2f GB", totalBytes / 1_073_741_824.0)
            totalBytes >= 1_048_576L -> String.format(Locale.US, "%.1f MB", totalBytes / 1_048_576.0)
            else -> "${(totalBytes / 1024L).coerceAtLeast(1L)} KB"
        }
    }

    Box(
        modifier = Modifier
            .zIndex(90f)
            .fillMaxSize()
            .drawBehind {
                val p = alphaAnim.value.coerceIn(0f, 1f)
                if (p > 0.002f) {
                    drawRect(Color.Black.copy(alpha = 0.48f * p))
                }
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.BottomCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    translationY = slideAnim.value * 560f
                    alpha = alphaAnim.value.coerceIn(0f, 1f)
                }
                .clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
                .background(sheetBg)
                .border(
                    width = 0.85.dp,
                    color = borderCol,
                    shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .navigationBarsPadding()
                .padding(top = 12.dp, bottom = 18.dp)
                .verticalScroll(rememberScrollState())
        ) {
            // Subtle iOS grab handle
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .width(38.dp)
                    .height(4.5.dp)
                    .clip(CircleShape)
                    .background(onBg.copy(alpha = 0.18f))
            )

            Spacer(Modifier.height(14.dp))

            // Top Header (matches iOS 26 Share Sheet: Thumbnail + Count/Status + Circular Close X)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (mode != ShareSheetMode.RECEIVE && selectedItems.isNotEmpty()) {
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
                            .size(50.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(cardBg)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(ShareIndigo.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = null,
                            tint = ShareIndigo,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    val headerTitle = when (mode) {
                        ShareSheetMode.RECEIVE -> if (isId) "Terima File Terdekat" else "Receive Nearby Files"
                        else -> if (isId) "${selectedItems.size} Item Dipilih" else "${selectedItems.size} Items Selected"
                    }
                    val headerSub = when (mode) {
                        ShareSheetMode.RECEIVE -> if (isId) "Siap menerima dari LocalSend & Framr" else "Ready for LocalSend & Framr"
                        else -> if (isId) "$sizeSummary · Kualitas Asli" else "$sizeSummary · Original Quality"
                    }
                    Text(
                        text = headerTitle,
                        color = onBg,
                        fontSize = 16.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = headerSub,
                        color = muted,
                        fontSize = 12.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Circular iOS Close button
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(circleActionBg)
                        .border(0.6.dp, borderCol, CircleShape)
                        .bouncyClickable(pressedScale = 0.88f) {
                            if (mode != ShareSheetMode.MAIN && !startInReceiveMode) {
                                mode = ShareSheetMode.MAIN
                            } else {
                                onDismiss()
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = if (isId) "Tutup" else "Close",
                        tint = onBg,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            AnimatedContent(
                targetState = mode,
                transitionSpec = {
                    fadeIn(tween(150)) togetherWith fadeOut(tween(110))
                },
                label = "iosShareSheetMode"
            ) { currentMode ->
                when (currentMode) {
                    ShareSheetMode.MAIN -> {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            // Horizontal Selectable Photo Carousel (matches iOS 26 Share Sheet!)
                            if (displayCarousel.isNotEmpty()) {
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 18.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    items(
                                        items = displayCarousel,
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
                                                .width(112.dp)
                                                .height(146.dp)
                                                .clip(RoundedCornerShape(18.dp))
                                                .background(cardBg)
                                                .border(
                                                    width = if (isChecked) 2.dp else 0.6.dp,
                                                    color = if (isChecked) ShareBlue else borderCol,
                                                    shape = RoundedCornerShape(18.dp)
                                                )
                                                .clickable {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    selectedPaths = if (isChecked) {
                                                        if (selectedPaths.size > 1) selectedPaths - item.path else selectedPaths
                                                    } else {
                                                        selectedPaths + item.path
                                                    }
                                                }
                                        ) {
                                            AsyncImage(
                                                model = req,
                                                contentDescription = item.displayName,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                            // iOS bottom-right checkmark badge
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.BottomEnd)
                                                    .padding(8.dp)
                                                    .size(24.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (isChecked) ShareBlue else Color.Black.copy(alpha = 0.35f)
                                                    )
                                                    .border(
                                                        width = 1.6.dp,
                                                        color = Color.White,
                                                        shape = CircleShape
                                                    ),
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

                            // Primary iOS App Squircle Row (AirDrop / LocalSend, QR & Link, Receive, Other Apps)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                ShareSquircleButton(
                                    icon = Icons.Rounded.WifiTethering,
                                    label = if (isId) "Kirim\nTerdekat" else "Nearby\nSend",
                                    bgColor = ShareBlue,
                                    textColor = onBg,
                                    onClick = { mode = ShareSheetMode.NEARBY }
                                )
                                ShareSquircleButton(
                                    icon = Icons.Rounded.QrCode2,
                                    label = if (isId) "QR &\nLink Wi-Fi" else "QR &\nWi-Fi Link",
                                    bgColor = ShareGreen,
                                    textColor = onBg,
                                    onClick = { mode = ShareSheetMode.QR_LINK }
                                )
                                ShareSquircleButton(
                                    icon = Icons.Rounded.Download,
                                    label = if (isId) "Terima\nFile" else "Receive\nFiles",
                                    bgColor = ShareIndigo,
                                    textColor = onBg,
                                    onClick = { mode = ShareSheetMode.RECEIVE }
                                )
                                ShareSquircleButton(
                                    icon = Icons.Rounded.Share,
                                    label = if (isId) "Aplikasi\nLain" else "More\nApps",
                                    bgColor = ShareOrange,
                                    textColor = onBg,
                                    onClick = {
                                        val list = selectedItems
                                        onDismiss()
                                        if (list.isNotEmpty()) onSystemShare(list)
                                    }
                                )
                            }

                            Spacer(Modifier.height(20.dp))

                            // Bottom iOS Quick Action Circles (matches bottom row of iOS 26 Share Sheet!)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                if (onQuickFavorite != null) {
                                    ShareCircleAction(
                                        icon = Icons.Rounded.FavoriteBorder,
                                        label = if (isId) "Favorit" else "Favorite",
                                        circleBg = circleActionBg,
                                        borderCol = borderCol,
                                        fg = onBg,
                                        onClick = {
                                            val list = selectedItems
                                            onDismiss()
                                            if (list.isNotEmpty()) onQuickFavorite(list)
                                        }
                                    )
                                }
                                if (onQuickMoveAlbum != null) {
                                    ShareCircleAction(
                                        icon = Icons.Rounded.DriveFileMove,
                                        label = if (isId) "Album" else "Album",
                                        circleBg = circleActionBg,
                                        borderCol = borderCol,
                                        fg = onBg,
                                        onClick = {
                                            val list = selectedItems
                                            onDismiss()
                                            if (list.isNotEmpty()) onQuickMoveAlbum(list)
                                        }
                                    )
                                }
                                if (onQuickHideVault != null) {
                                    ShareCircleAction(
                                        icon = Icons.Rounded.Lock,
                                        label = if (isId) "Brankas" else "Vault",
                                        circleBg = circleActionBg,
                                        borderCol = borderCol,
                                        fg = onBg,
                                        onClick = {
                                            val list = selectedItems
                                            onDismiss()
                                            if (list.isNotEmpty()) onQuickHideVault(list)
                                        }
                                    )
                                }
                                ShareCircleAction(
                                    icon = Icons.Rounded.Share,
                                    label = if (isId) "Sistem" else "System",
                                    circleBg = circleActionBg,
                                    borderCol = borderCol,
                                    fg = onBg,
                                    onClick = {
                                        val list = selectedItems
                                        onDismiss()
                                        if (list.isNotEmpty()) onSystemShare(list)
                                    }
                                )
                            }
                        }
                    }

                    ShareSheetMode.NEARBY -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Status banner
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(cardBg)
                                    .border(0.7.dp, borderCol, RoundedCornerShape(18.dp))
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.2.dp,
                                    color = ShareBlue
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isId) "Mencari perangkat LocalSend / Framr..." else "Searching LocalSend / Framr devices...",
                                        color = onBg,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = if (isId) {
                                            "Pastikan kedua perangkat di Wi-Fi atau hotspot yang sama (${localIp ?: "Offline"})"
                                        } else {
                                            "Ensure both devices share the same Wi-Fi or hotspot (${localIp ?: "Offline"})"
                                        },
                                        color = muted,
                                        fontSize = 12.sp
                                    )
                                }
                            }

                            if (sendingToPeer != null) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(ShareBlue.copy(alpha = if (isDark) 0.18f else 0.10f))
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = sendStatus,
                                        color = onBg,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    LinearProgressIndicator(
                                        progress = { sendProgress.coerceIn(0f, 1f) },
                                        color = ShareBlue,
                                        trackColor = onBg.copy(alpha = 0.14f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(5.dp)
                                            .clip(CircleShape)
                                    )
                                }
                            }

                            val peers = discoveredPeers.values.sortedByDescending { it.lastSeenMs }
                            if (peers.isEmpty()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(cardBg)
                                        .padding(vertical = 24.dp, horizontal = 16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Devices,
                                        contentDescription = null,
                                        tint = muted,
                                        modifier = Modifier.size(34.dp)
                                    )
                                    Text(
                                        text = if (isId) "Belum ada perangkat terdeteksi" else "No nearby devices found yet",
                                        color = onBg,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = if (isId) {
                                            "Buka LocalSend atau mode Terima di Framr pada perangkat tujuan, atau pakai QR & Link Wi-Fi."
                                        } else {
                                            "Open LocalSend or Framr Receive on the other device, or use QR & Wi-Fi Link."
                                        },
                                        color = muted,
                                        fontSize = 12.sp,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            } else {
                                peers.forEach { peer ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(cardBg)
                                            .border(0.7.dp, borderCol, RoundedCornerShape(18.dp))
                                            .bouncyClickable(enabled = sendingToPeer == null) {
                                                sendingToPeer = peer
                                                sendProgress = 0.05f
                                                sendStatus = if (isId) "Menghubungi ${peer.alias}..." else "Connecting to ${peer.alias}..."
                                                scope.launch {
                                                    val res = LocalSendEngine.sendFilesToPeer(
                                                        peer = peer,
                                                        items = selectedItems,
                                                        onProgress = { p, msg ->
                                                            scope.launch(Dispatchers.Main) {
                                                                sendProgress = p
                                                                sendStatus = msg
                                                            }
                                                        }
                                                    )
                                                    sendingToPeer = null
                                                    res.onSuccess { count ->
                                                        Toast.makeText(
                                                            context,
                                                            if (isId) "$count file terkirim ke ${peer.alias}" else "$count files sent to ${peer.alias}",
                                                            Toast.LENGTH_SHORT
                                                        ).show()
                                                        onDismiss()
                                                    }.onFailure { err ->
                                                        Toast.makeText(
                                                            context,
                                                            err.message ?: (if (isId) "Gagal mengirim" else "Transfer failed"),
                                                            Toast.LENGTH_LONG
                                                        ).show()
                                                    }
                                                }
                                            }
                                            .padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(42.dp)
                                                .clip(CircleShape)
                                                .background(ShareBlue.copy(alpha = 0.16f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Devices,
                                                contentDescription = null,
                                                tint = ShareBlue,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = peer.alias,
                                                color = onBg,
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${peer.deviceModel} · ${peer.ip}",
                                                color = muted,
                                                fontSize = 12.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(ShareBlue)
                                                .padding(horizontal = 14.dp, vertical = 7.dp)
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

                    ShareSheetMode.QR_LINK -> {
                        val shareUrl = localIp?.let { "http://$it:$serverPort/" }
                        val qrMatrix = remember(shareUrl) {
                            shareUrl?.let { QrCodeGenerator.encode(it) }
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (shareUrl == null || qrMatrix == null) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(cardBg)
                                        .padding(22.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (isId) {
                                            "Hubungkan HP ke Wi-Fi atau aktifkan Hotspot dulu untuk membuat QR & Link lokal."
                                        } else {
                                            "Connect to Wi-Fi or turn on Hotspot first to generate a local QR & link."
                                        },
                                        color = muted,
                                        fontSize = 13.5.sp,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            } else {
                                // Pure white quiet-zone card so QR scans effortlessly in both Dark & Light mode!
                                Box(
                                    modifier = Modifier
                                        .size(216.dp)
                                        .clip(RoundedCornerShape(24.dp))
                                        .background(Color.White)
                                        .border(1.dp, Color.Black.copy(alpha = 0.08f), RoundedCornerShape(24.dp))
                                        .padding(18.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        val count = qrMatrix.size
                                        val cell = size.minDimension / count.toFloat()
                                        for (y in 0 until count) {
                                            for (x in 0 until count) {
                                                if (qrMatrix.get(x, y)) {
                                                    drawRect(
                                                        color = Color.Black,
                                                        topLeft = Offset(x * cell, y * cell),
                                                        size = Size(cell + 0.5f, cell + 0.5f)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                Text(
                                    text = if (isId) {
                                        "Scan QR dari kamera HP lain / buka link di browser (Wi-Fi atau Hotspot yang sama)"
                                    } else {
                                        "Scan with any phone camera or open the link in a browser on the same Wi-Fi"
                                    },
                                    color = muted,
                                    fontSize = 12.5.sp,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 8.dp)
                                )

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(cardBg)
                                        .border(0.7.dp, borderCol, RoundedCornerShape(16.dp))
                                        .bouncyClickable {
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                            cm?.setPrimaryClip(ClipData.newPlainText("Framr Share Link", shareUrl))
                                            Toast.makeText(
                                                context,
                                                if (isId) "Link disalin" else "Link copied",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = shareUrl,
                                        color = ShareBlue,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = if (isId) "Salin" else "Copy",
                                        tint = ShareBlue,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    ShareSheetMode.RECEIVE -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(cardBg)
                                    .border(0.7.dp, borderCol, RoundedCornerShape(18.dp))
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.2.dp,
                                    color = ShareIndigo
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = LocalSendEngine.deviceAlias,
                                        color = onBg,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (isId) {
                                            "Aktif di ${localIp ?: "Offline"}:$serverPort · Disimpan ke Pictures/Framr Received"
                                        } else {
                                            "Active on ${localIp ?: "Offline"}:$serverPort · Saves to Pictures/Framr Received"
                                        },
                                        color = muted,
                                        fontSize = 12.sp
                                    )
                                }
                            }

                            if (receivedFiles.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(cardBg)
                                        .padding(vertical = 22.dp, horizontal = 16.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (isId) {
                                            "Menunggu file masuk dari aplikasi LocalSend (PC/iPhone/Android) atau Framr lain..."
                                        } else {
                                            "Waiting for incoming files from LocalSend (PC/iPhone/Android) or another Framr..."
                                        },
                                        color = muted,
                                        fontSize = 13.sp,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            } else {
                                receivedFiles.forEach { rec ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(cardBg)
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = ShareGreen,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = rec.fileName,
                                                color = onBg,
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${(rec.sizeBytes / 1024L).coerceAtLeast(1L)} KB",
                                                color = muted,
                                                fontSize = 11.5.sp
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
    }
}

@Composable
private fun ShareSquircleButton(
    icon: ImageVector,
    label: String,
    bgColor: Color,
    textColor: Color,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(74.dp)
            .bouncyClickable(pressedScale = 0.90f, onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .size(58.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(bgColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(29.dp)
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            color = textColor,
            fontSize = 11.5.sp,
            lineHeight = 14.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ShareCircleAction(
    icon: ImageVector,
    label: String,
    circleBg: Color,
    borderCol: Color,
    fg: Color,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(72.dp)
            .bouncyClickable(pressedScale = 0.90f, onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(circleBg)
                .border(0.7.dp, borderCol, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = fg,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            color = fg,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
