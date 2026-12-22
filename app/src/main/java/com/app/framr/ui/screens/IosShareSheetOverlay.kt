package com.app.framr.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.LocationOff
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.app.framr.data.AppLanguage
import com.app.framr.data.DiscoveredShareTarget
import com.app.framr.data.MediaItem
import com.app.framr.data.PrivacyShareHelper
import com.app.framr.data.SocialShareDiscovery
import com.app.framr.ui.components.GlassCircleButton
import com.app.framr.ui.components.Ios27MoreAppIcon
import com.app.framr.ui.components.Ios27SocialAppIcon
import com.app.framr.ui.components.IosIcons
import com.app.framr.ui.components.liquidElasticInteractive
import com.app.framr.ui.components.liquidGlass
import com.app.framr.ui.i18n.LocalStrings
import kotlinx.coroutines.launch

private val ShareIosBlue = Color(0xFF0A84FF)
private val ShareIosGreen = Color(0xFF34C759)

/**
 * Authentic Apple Photos iOS 26 / iOS 27 Floating Liquid Glass Share Sheet:
 * - Floating inset rounded container (10.dp horizontal/bottom margins, 36.dp corners)
 * - Apple Photos header: thumbnail + selection title + live Location status + Liquid Glass "Opsi >" pill + monochrome GlassCircleButton Close (×)
 * - Clean swipeable photo carousel without outer blue border (blue circular checkmark badge only)
 * - Horizontal row of Quick Share + auto-detected installed social media apps rendered with 4-layer iOS 27 Liquid Glass icons + "Lainnya" (•••)
 * - Bottom 4-button monochrome Liquid Glass circular action row (Salin, Favorit, Album, Brankas)
 */
@Composable
fun IosShareSheetOverlay(
    visible: Boolean,
    initialItems: List<MediaItem>,
    carouselPool: List<MediaItem>,
    liquidGlassEnabled: Boolean = true,
    reduceDynamicBlur: Boolean = false,
    onSystemShare: (List<MediaItem>) -> Unit,
    onQuickFavorite: (List<MediaItem>) -> Unit = {},
    onQuickMoveAlbum: (List<MediaItem>) -> Unit = {},
    onQuickHideVault: (List<MediaItem>) -> Unit = {},
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val strings = LocalStrings.current
    val isId = strings.language == AppLanguage.INDONESIAN
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    var selectedPaths by remember(visible, initialItems) {
        mutableStateOf(initialItems.map { it.path }.toSet())
    }
    var includeLocation by remember(visible) { mutableStateOf(true) }
    var showOptionsPage by remember(visible) { mutableStateOf(false) }
    var shareTargets by remember { mutableStateOf<List<DiscoveredShareTarget>>(emptyList()) }
    var isSharingBusy by remember { mutableStateOf(false) }

    val orderedCarousel = remember(visible, initialItems, carouselPool) {
        if (!visible) {
            emptyList()
        } else {
            val base = carouselPool.ifEmpty { initialItems }
            val initialSet = initialItems.map { it.path }.toSet()
            val firstAnchor = initialItems.firstOrNull()
            if (firstAnchor != null) {
                val anchorIdx = base.indexOfFirst { it.path == firstAnchor.path }
                if (anchorIdx >= 0) {
                    val start = (anchorIdx - 2).coerceAtLeast(0)
                    val end = (anchorIdx + 18).coerceAtMost(base.size)
                    val slice = base.subList(start, end)
                    val missing = initialItems.filter { item -> slice.none { it.path == item.path } }
                    (missing + slice).distinctBy { it.path }
                } else {
                    (initialItems + base.take(18)).distinctBy { it.path }
                }
            } else {
                base.take(20).filter { it.path in initialSet || base.isNotEmpty() }
            }
        }
    }

    val selectedItems = remember(selectedPaths, orderedCarousel, initialItems) {
        val byPath = (orderedCarousel + initialItems).associateBy { it.path }
        selectedPaths.mapNotNull { byPath[it] }
    }

    val hasVideo = remember(selectedItems) { selectedItems.any { it.isVideo } }
    val hasImage = remember(selectedItems) { selectedItems.any { !it.isVideo } }
    val isMultiple = selectedItems.size > 1

    LaunchedEffect(visible, isMultiple, hasVideo, hasImage) {
        if (visible) {
            shareTargets = SocialShareDiscovery.discoverInstalledTargets(
                context = context,
                isMultiple = isMultiple,
                hasVideo = hasVideo,
                hasImage = hasImage
            )
        }
    }

    val dragOffsetY = remember { Animatable(0f) }
    LaunchedEffect(visible) {
        if (visible) {
            dragOffsetY.snapTo(0f)
        }
    }

    BackHandler(enabled = visible) {
        if (showOptionsPage) {
            showOptionsPage = false
        } else {
            onDismiss()
        }
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(180)),
        exit = fadeOut(tween(150))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = if (isDark) 0.46f else 0.28f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { onDismiss() }
                ),
            contentAlignment = Alignment.BottomCenter
        ) {
            AnimatedVisibility(
                visible = visible,
                enter = slideInVertically(
                    animationSpec = spring(
                        dampingRatio = 0.86f,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    initialOffsetY = { it / 2 }
                ) + fadeIn(tween(160)),
                exit = slideOutVertically(
                    animationSpec = tween(160),
                    targetOffsetY = { it / 2 }
                ) + fadeOut(tween(130))
            ) {
                val sheetShape = RoundedCornerShape(36.dp)
                val sheetBg = if (isDark) {
                    Color(0xFF1A1A1E).copy(alpha = 0.94f)
                } else {
                    Color(0xFFF6F6FA).copy(alpha = 0.95f)
                }
                val onBg = if (isDark) Color.White else Color(0xFF111113)
                val muted = if (isDark) Color(0xFF98989F) else Color(0xFF6E6E73)
                val dividerColor = if (isDark) {
                    Color.White.copy(alpha = 0.08f)
                } else {
                    Color.Black.copy(alpha = 0.07f)
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 10.dp, vertical = 10.dp)
                        .graphicsLayer {
                            translationY = dragOffsetY.value.coerceAtLeast(0f)
                        }
                        .shadow(
                            elevation = if (isDark) 24.dp else 14.dp,
                            shape = sheetShape,
                            ambientColor = Color.Black.copy(alpha = if (isDark) 0.48f else 0.16f),
                            spotColor = Color.Black.copy(alpha = if (isDark) 0.50f else 0.18f)
                        )
                        .clip(sheetShape)
                        .background(sheetBg)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                        .pointerInput(Unit) {
                            detectVerticalDragGestures(
                                onDragEnd = {
                                    scope.launch {
                                        if (dragOffsetY.value > 180f) {
                                            onDismiss()
                                        } else {
                                            dragOffsetY.animateTo(
                                                0f,
                                                spring(dampingRatio = 0.80f, stiffness = 420f)
                                            )
                                        }
                                    }
                                },
                                onDragCancel = {
                                    scope.launch {
                                        dragOffsetY.animateTo(0f, spring(dampingRatio = 0.80f, stiffness = 420f))
                                    }
                                },
                                onVerticalDrag = { _, dragAmount ->
                                    scope.launch {
                                        val next = (dragOffsetY.value + dragAmount).coerceAtLeast(0f)
                                        dragOffsetY.snapTo(next)
                                    }
                                }
                            )
                        }
                ) {
                    // Subtle iOS 26/27 Liquid Glass specular rim around the floating sheet
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val cr = 36.dp.toPx()
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.00f to Color.White.copy(alpha = if (isDark) 0.22f else 0.72f),
                                    0.18f to Color.White.copy(alpha = if (isDark) 0.06f else 0.24f),
                                    0.85f to Color.White.copy(alpha = if (isDark) 0.04f else 0.12f),
                                    1.00f to Color.White.copy(alpha = if (isDark) 0.12f else 0.30f)
                                )
                            ),
                            topLeft = Offset(0.75f, 0.75f),
                            size = Size(size.width - 1.5f, size.height - 1.5f),
                            cornerRadius = CornerRadius(cr, cr),
                            style = Stroke(width = 1.5f)
                        )
                    }

                    AnimatedContent(
                        targetState = showOptionsPage,
                        transitionSpec = {
                            fadeIn(tween(150)) togetherWith fadeOut(tween(110))
                        },
                        label = "shareSheetMode"
                    ) { inOptions ->
                        if (inOptions) {
                            ShareOptionsSubSheet(
                                isDark = isDark,
                                isId = isId,
                                onBg = onBg,
                                muted = muted,
                                includeLocation = includeLocation,
                                liquidGlassEnabled = liquidGlassEnabled,
                                reduceDynamicBlur = reduceDynamicBlur,
                                onToggleLocation = { includeLocation = it },
                                onBack = { showOptionsPage = false }
                            )
                        } else {
                            MainPhotosShareContent(
                                isDark = isDark,
                                isId = isId,
                                onBg = onBg,
                                muted = muted,
                                dividerColor = dividerColor,
                                selectedItems = selectedItems,
                                orderedCarousel = orderedCarousel,
                                selectedPaths = selectedPaths,
                                includeLocation = includeLocation,
                                shareTargets = shareTargets,
                                isSharingBusy = isSharingBusy,
                                liquidGlassEnabled = liquidGlassEnabled,
                                reduceDynamicBlur = reduceDynamicBlur,
                                onToggleSelect = { item ->
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    val next = selectedPaths.toMutableSet()
                                    if (item.path in next) {
                                        if (next.size > 1) next.remove(item.path)
                                    } else {
                                        next.add(item.path)
                                    }
                                    selectedPaths = next
                                },
                                onOpenOptions = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    showOptionsPage = true
                                },
                                onTapAppTarget = { target ->
                                    if (isSharingBusy || selectedItems.isEmpty()) return@MainPhotosShareContent
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    isSharingBusy = true
                                    scope.launch {
                                        val ok = PrivacyShareHelper.shareToTarget(
                                            context = context,
                                            items = selectedItems,
                                            stripMetadata = !includeLocation,
                                            targetPackage = target.packageName,
                                            targetActivity = target.activityName
                                        )
                                        isSharingBusy = false
                                        if (ok) {
                                            onDismiss()
                                        } else {
                                            Toast.makeText(
                                                context,
                                                if (isId) "Tidak dapat membuka ${target.label}" else "Unable to open ${target.label}",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                },
                                onTapMoreApps = {
                                    if (isSharingBusy || selectedItems.isEmpty()) return@MainPhotosShareContent
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    if (!includeLocation) {
                                        isSharingBusy = true
                                        scope.launch {
                                            PrivacyShareHelper.shareWithChooser(
                                                context = context,
                                                items = selectedItems,
                                                stripMetadata = true,
                                                chooserTitle = if (isId) "Bagikan Tanpa Lokasi" else "Share Without Location"
                                            )
                                            isSharingBusy = false
                                            onDismiss()
                                        }
                                    } else {
                                        onSystemShare(selectedItems)
                                    }
                                },
                                onQuickCopy = {
                                    val first = selectedItems.firstOrNull() ?: return@MainPhotosShareContent
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    scope.launch {
                                        val copied = PrivacyShareHelper.copyToClipboard(
                                            context = context,
                                            item = first,
                                            stripMetadata = !includeLocation
                                        )
                                        Toast.makeText(
                                            context,
                                            if (copied) {
                                                if (isId) "Foto disalin ke papan klip" else "Photo copied to clipboard"
                                            } else {
                                                if (isId) "Gagal menyalin foto" else "Failed to copy photo"
                                            },
                                            Toast.LENGTH_SHORT
                                        ).show()
                                        if (copied) onDismiss()
                                    }
                                },
                                onQuickFavorite = {
                                    if (selectedItems.isNotEmpty()) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onQuickFavorite(selectedItems)
                                        onDismiss()
                                    }
                                },
                                onQuickMoveAlbum = {
                                    if (selectedItems.isNotEmpty()) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onQuickMoveAlbum(selectedItems)
                                    }
                                },
                                onQuickHideVault = {
                                    if (selectedItems.isNotEmpty()) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onQuickHideVault(selectedItems)
                                    }
                                },
                                onDismiss = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onDismiss()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MainPhotosShareContent(
    isDark: Boolean,
    isId: Boolean,
    onBg: Color,
    muted: Color,
    dividerColor: Color,
    selectedItems: List<MediaItem>,
    orderedCarousel: List<MediaItem>,
    selectedPaths: Set<String>,
    includeLocation: Boolean,
    shareTargets: List<DiscoveredShareTarget>,
    isSharingBusy: Boolean,
    liquidGlassEnabled: Boolean,
    reduceDynamicBlur: Boolean,
    onToggleSelect: (MediaItem) -> Unit,
    onOpenOptions: () -> Unit,
    onTapAppTarget: (DiscoveredShareTarget) -> Unit,
    onTapMoreApps: () -> Unit,
    onQuickCopy: () -> Unit,
    onQuickFavorite: () -> Unit,
    onQuickMoveAlbum: () -> Unit,
    onQuickHideVault: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val primaryItem = selectedItems.firstOrNull() ?: orderedCarousel.firstOrNull()

    val countTitle = remember(selectedItems, isId) {
        val photos = selectedItems.count { !it.isVideo }
        val videos = selectedItems.count { it.isVideo }
        when {
            photos > 0 && videos == 0 -> if (isId) "$photos Foto Dipilih" else if (photos == 1) "1 Photo Selected" else "$photos Photos Selected"
            videos > 0 && photos == 0 -> if (isId) "$videos Video Dipilih" else if (videos == 1) "1 Video Selected" else "$videos Videos Selected"
            else -> if (isId) "${selectedItems.size} Item Dipilih" else "${selectedItems.size} Items Selected"
        }
    }

    val carouselState = rememberLazyListState()
    LaunchedEffect(orderedCarousel) {
        val firstSelectedIdx = orderedCarousel.indexOfFirst { it.path in selectedPaths }
        if (firstSelectedIdx > 0) {
            carouselState.scrollToItem(firstSelectedIdx)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 18.dp, bottom = 16.dp)
    ) {
        // 1. Apple Photos iOS 26/27 Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp),
            verticalAlignment = Alignment.Top
        ) {
            // Left rounded square thumbnail
            if (primaryItem != null) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(primaryItem.uri)
                        .size(160)
                        .precision(Precision.INEXACT)
                        .crossfade(120)
                        .build(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(if (isDark) Color(0xFF2C2C30) else Color(0xFFE5E5EA))
                )
                Spacer(Modifier.width(12.dp))
            }

            // Center title + live Location status + real Liquid Glass "Opsi >" pill
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = countTitle,
                    color = onBg,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = if (includeLocation) Icons.Rounded.NearMe else Icons.Rounded.LocationOff,
                        contentDescription = null,
                        tint = muted,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = if (includeLocation) {
                            if (isId) "Lokasi Disertakan" else "Location Included"
                        } else {
                            if (isId) "Tanpa Lokasi" else "No Location"
                        },
                        color = muted,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1
                    )
                }
                Spacer(Modifier.height(7.dp))

                // Real Framr Liquid Glass "Opsi >" pill (matches < and ••• design system)
                Row(
                    modifier = Modifier
                        .liquidElasticInteractive(maxDragDp = 6.dp, onClick = onOpenOptions)
                        .shadow(
                            elevation = if (isDark) 8.dp else 3.dp,
                            shape = CircleShape,
                            ambientColor = Color.Black.copy(alpha = if (isDark) 0.30f else 0.07f),
                            spotColor = Color.Black.copy(alpha = if (isDark) 0.32f else 0.09f)
                        )
                        .liquidGlass(
                            hazeState = null,
                            shape = CircleShape,
                            liquidGlassEnabled = liquidGlassEnabled,
                            reduceDynamicBlur = reduceDynamicBlur,
                            elevatedPopover = !isDark
                        )
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = if (isId) "Opsi" else "Options",
                        color = onBg,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = onBg.copy(alpha = 0.72f),
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            Spacer(Modifier.width(10.dp))

            // Right monochrome Liquid Glass Close (×) button (identical to Viewer < and •••)
            GlassCircleButton(
                icon = Icons.Rounded.Close,
                contentDescription = if (isId) "Tutup" else "Close",
                hazeState = null,
                liquidGlassEnabled = liquidGlassEnabled,
                reduceDynamicBlur = reduceDynamicBlur,
                onClick = onDismiss,
                size = 42.dp,
                iconSize = 20.dp
            )
        }

        // 2. Clean Apple Photos Carousel (NO outer blue border — blue circular checkmark badge only)
        if (orderedCarousel.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            LazyRow(
                state = carouselState,
                contentPadding = PaddingValues(horizontal = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(
                    items = orderedCarousel,
                    key = { it.path }
                ) { item ->
                    val isSelected = item.path in selectedPaths
                    val cardShape = RoundedCornerShape(20.dp)
                    Box(
                        modifier = Modifier
                            .width(150.dp)
                            .height(188.dp)
                            .clip(cardShape)
                            .background(if (isDark) Color(0xFF26262A) else Color(0xFFE5E5EA))
                            .clickable { onToggleSelect(item) }
                    ) {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(item.uri)
                                .size(420)
                                .precision(Precision.INEXACT)
                                .crossfade(120)
                                .build(),
                            contentDescription = item.displayName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )

                        // Bottom-right Apple Photos selection checkmark badge
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(10.dp)
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isSelected) ShareIosBlue else Color.Black.copy(alpha = 0.28f)
                                )
                                .border(
                                    width = 1.6.dp,
                                    color = Color.White,
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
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

        Spacer(Modifier.height(18.dp))

        // 3. Horizontal Auto-Detected Quick Share + Social Media Apps Row (4-Layer iOS 27 Liquid Glass Icons)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(
                items = shareTargets,
                key = { "${it.app.name}_${it.packageName}" }
            ) { target ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.width(64.dp)
                ) {
                    Box(
                        modifier = Modifier.liquidElasticInteractive(
                            maxDragDp = 7.dp,
                            onClick = { onTapAppTarget(target) }
                        )
                    ) {
                        Ios27SocialAppIcon(
                            app = target.app,
                            size = 60.dp
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = target.label,
                        color = onBg.copy(alpha = if (isSharingBusy) 0.45f else 0.90f),
                        fontSize = 11.sp,
                        lineHeight = 13.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Trailing "Lainnya" (•••) tile matching Apple Photos iOS 26/27
            item(key = "more_apps_tile") {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.width(64.dp)
                ) {
                    Box(
                        modifier = Modifier.liquidElasticInteractive(
                            maxDragDp = 7.dp,
                            onClick = onTapMoreApps
                        )
                    ) {
                        Ios27MoreAppIcon(
                            isDark = isDark,
                            size = 60.dp
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (isId) "Lainnya" else "More",
                        color = onBg.copy(alpha = 0.90f),
                        fontSize = 11.sp,
                        lineHeight = 13.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .height(0.7.dp)
                .background(dividerColor)
        )
        Spacer(Modifier.height(14.dp))

        // 4. Apple iOS 26/27 Bottom 4-Button Monochrome Liquid Glass Quick-Action Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.Top
        ) {
            ShareCircularQuickAction(
                icon = Icons.Rounded.ContentCopy,
                label = if (isId) "Salin" else "Copy",
                onBg = onBg,
                liquidGlassEnabled = liquidGlassEnabled,
                reduceDynamicBlur = reduceDynamicBlur,
                onClick = onQuickCopy
            )
            ShareCircularQuickAction(
                icon = Icons.Rounded.FavoriteBorder,
                label = if (isId) "Favorit" else "Favorite",
                onBg = onBg,
                liquidGlassEnabled = liquidGlassEnabled,
                reduceDynamicBlur = reduceDynamicBlur,
                onClick = onQuickFavorite
            )
            ShareCircularQuickAction(
                icon = Icons.Rounded.FolderCopy,
                label = if (isId) "Album" else "Album",
                onBg = onBg,
                liquidGlassEnabled = liquidGlassEnabled,
                reduceDynamicBlur = reduceDynamicBlur,
                onClick = onQuickMoveAlbum
            )
            ShareCircularQuickAction(
                icon = Icons.Rounded.Lock,
                label = if (isId) "Brankas" else "Vault",
                onBg = onBg,
                liquidGlassEnabled = liquidGlassEnabled,
                reduceDynamicBlur = reduceDynamicBlur,
                onClick = onQuickHideVault
            )
        }
    }
}

@Composable
private fun ShareCircularQuickAction(
    icon: ImageVector,
    label: String,
    onBg: Color,
    liquidGlassEnabled: Boolean,
    reduceDynamicBlur: Boolean,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(72.dp)
    ) {
        GlassCircleButton(
            icon = icon,
            contentDescription = label,
            hazeState = null,
            liquidGlassEnabled = liquidGlassEnabled,
            reduceDynamicBlur = reduceDynamicBlur,
            onClick = onClick,
            size = 52.dp,
            iconSize = 22.dp
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            color = onBg.copy(alpha = 0.88f),
            fontSize = 11.sp,
            lineHeight = 13.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun ShareOptionsSubSheet(
    isDark: Boolean,
    isId: Boolean,
    onBg: Color,
    muted: Color,
    includeLocation: Boolean,
    liquidGlassEnabled: Boolean,
    reduceDynamicBlur: Boolean,
    onToggleLocation: (Boolean) -> Unit,
    onBack: () -> Unit
) {
    val cardBg = if (isDark) Color(0xFF26262B) else Color.White

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlassCircleButton(
                icon = IosIcons.ChevronLeft,
                contentDescription = if (isId) "Kembali" else "Back",
                hazeState = null,
                liquidGlassEnabled = liquidGlassEnabled,
                reduceDynamicBlur = reduceDynamicBlur,
                onClick = onBack,
                size = 42.dp,
                iconSize = 22.dp
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = if (isId) "Opsi Berbagi" else "Share Options",
                color = onBg,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            GlassCircleButton(
                icon = Icons.Rounded.Check,
                contentDescription = if (isId) "Selesai" else "Done",
                hazeState = null,
                liquidGlassEnabled = liquidGlassEnabled,
                reduceDynamicBlur = reduceDynamicBlur,
                onClick = onBack,
                size = 42.dp,
                iconSize = 20.dp
            )
        }

        Spacer(Modifier.height(18.dp))

        Text(
            text = if (isId) "SERTAKAN" else "INCLUDE",
            color = muted,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.4.sp,
            modifier = Modifier.padding(start = 8.dp, bottom = 8.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(cardBg)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isId) "Lokasi" else "Location",
                    color = onBg,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (includeLocation) {
                        if (isId) "Koordinat GPS & data asli disertakan" else "GPS coordinates & original metadata included"
                    } else {
                        if (isId) "GPS & metadata kamera dihapus saat mengirim" else "GPS & camera metadata stripped when sharing"
                    },
                    color = muted,
                    fontSize = 12.5.sp,
                    lineHeight = 16.sp
                )
            }
            Spacer(Modifier.width(12.dp))
            Switch(
                checked = includeLocation,
                onCheckedChange = onToggleLocation,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = ShareIosGreen,
                    uncheckedThumbColor = Color.White,
                    uncheckedTrackColor = if (isDark) Color(0xFF3A3A3F) else Color(0xFFD1D1D6),
                    uncheckedBorderColor = Color.Transparent
                )
            )
        }

        Spacer(Modifier.height(10.dp))
    }
}
