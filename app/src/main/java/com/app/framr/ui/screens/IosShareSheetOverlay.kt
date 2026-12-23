package com.app.framr.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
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
import androidx.compose.ui.unit.Dp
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
import com.app.framr.ui.components.LocalLiquidBackdrop
import com.app.framr.ui.components.liquidElasticInteractive
import com.app.framr.ui.components.liquidGlass
import com.app.framr.ui.i18n.LocalStrings
import kotlinx.coroutines.launch

private val ShareIosBlue = Color(0xFF0A84FF)
private val ShareIosGreen = Color(0xFF34C759)

/**
 * Authentic Apple Photos iOS 26 Tall Frosted Share Sheet:
 * - Isolated from LocalLiquidBackdrop so underlying photos never bleed/refract silhouettes into sheet buttons
 * - Crisp frosted Apple sheet rising generously upward (~82% height like iOS 26 Photos)
 * - Tall, prominent swipeable photo carousel (~214dp x 272dp) with blue checkmark badge
 * - Large 66dp real Apple iOS 26 app icons row (Quick Share + installed apps + Lainnya)
 * - Large 64dp clean frosted neutral gray circular quick-action buttons (Salin, Favorit, Album, Brankas)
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
    var privacyMode by remember(visible) { mutableStateOf(false) }
    var originalFormat by remember(visible) { mutableStateOf(false) }
    var showOptionsPage by remember(visible) { mutableStateOf(false) }
    var shareTargets by remember {
        mutableStateOf(
            SocialShareDiscovery.getCachedTargets(
                context = context,
                isMultiple = initialItems.size > 1,
                hasVideo = initialItems.any { it.isVideo },
                hasImage = initialItems.any { !it.isVideo }
            )
        )
    }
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

    // Isolate modal sheet from behind-screen LiquidBackdrop so buttons stay clean frosted neutral gray with ZERO photo silhouette bleed
    CompositionLocalProvider(LocalLiquidBackdrop provides null) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(150))
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = if (isDark) 0.54f else 0.34f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { onDismiss() }
                    ),
                contentAlignment = Alignment.BottomCenter
            ) {
                val carouselHeight = (maxHeight * 0.35f).coerceIn(220.dp, 290.dp)
                val carouselWidth = (carouselHeight * 0.78f).coerceIn(176.dp, 226.dp)

                Box(
                    modifier = Modifier.animateEnterExit(
                        enter = slideInVertically(
                            animationSpec = spring(
                                dampingRatio = 0.76f,
                                stiffness = 220f
                            ),
                            initialOffsetY = { (it * 0.72f).toInt() }
                        ) + fadeIn(tween(180)),
                        exit = slideOutVertically(
                            animationSpec = tween(150),
                            targetOffsetY = { it / 2 }
                        ) + fadeOut(tween(120))
                    )
                ) {
                    val sheetShape = RoundedCornerShape(38.dp)
                    // Clean, solid-frosted Apple iOS 26 sheet (no thin see-through text bleed)
                    val sheetBg = if (isDark) {
                        Color(0xFF1C1C1E).copy(alpha = 0.98f)
                    } else {
                        Color(0xFFF5F5F7).copy(alpha = 0.98f)
                    }
                    val onBg = if (isDark) Color.White else Color(0xFF111113)
                    val muted = if (isDark) Color(0xFF98989F) else Color(0xFF6E6E73)
                    val dividerColor = if (isDark) {
                        Color.White.copy(alpha = 0.09f)
                    } else {
                        Color.Black.copy(alpha = 0.07f)
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .navigationBarsPadding()
                            .padding(start = 10.dp, end = 10.dp, top = 16.dp, bottom = 10.dp)
                            .graphicsLayer {
                                translationY = dragOffsetY.value.coerceAtLeast(0f)
                            }
                            .shadow(
                                elevation = if (isDark) 20.dp else 12.dp,
                                shape = sheetShape,
                                ambientColor = Color.Black.copy(alpha = if (isDark) 0.42f else 0.14f),
                                spotColor = Color.Black.copy(alpha = if (isDark) 0.44f else 0.16f)
                            )
                            .clip(sheetShape)
                            .background(sheetBg)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {}
                            )

                    ) {
                        // Subtle clean frosted hairline around the floating sheet
                        Canvas(modifier = Modifier.matchParentSize()) {
                            val cr = 38.dp.toPx()
                            drawRoundRect(
                                brush = Brush.verticalGradient(
                                    colorStops = arrayOf(
                                        0.00f to Color.White.copy(alpha = if (isDark) 0.14f else 0.80f),
                                        0.20f to Color.White.copy(alpha = if (isDark) 0.05f else 0.28f),
                                        1.00f to Color.White.copy(alpha = if (isDark) 0.06f else 0.18f)
                                    )
                                ),
                                topLeft = Offset(0.75f, 0.75f),
                                size = Size(size.width - 1.5f, size.height - 1.5f),
                                cornerRadius = CornerRadius(cr, cr),
                                style = Stroke(width = 1.2f)
                            )
                        }

                        AnimatedContent(
                            targetState = showOptionsPage,
                            transitionSpec = {
                                fadeIn(tween(200, easing = FastOutSlowInEasing)) togetherWith fadeOut(tween(150, easing = FastOutSlowInEasing))
                            },
                            label = "shareSheetMode"
                        ) { inOptions ->
                            val shouldStrip = privacyMode || !includeLocation
                            if (inOptions) {
                                ShareOptionsSubSheet(
                                    isDark = isDark,
                                    isId = isId,
                                    onBg = onBg,
                                    muted = muted,
                                    includeLocation = includeLocation,
                                    privacyMode = privacyMode,
                                    originalFormat = originalFormat,
                                    liquidGlassEnabled = liquidGlassEnabled,
                                    reduceDynamicBlur = reduceDynamicBlur,
                                    onToggleLocation = { enabled ->
                                        includeLocation = enabled
                                        if (enabled) privacyMode = false
                                    },
                                    onTogglePrivacyMode = { enabled ->
                                        privacyMode = enabled
                                        if (enabled) includeLocation = false
                                    },
                                    onSelectOriginalFormat = { originalFormat = it },
                                    onBack = { showOptionsPage = false }
                                )
                            } else {
                                val headerDismissModifier = Modifier.pointerInput(Unit) {
                                    detectVerticalDragGestures(
                                        onDragEnd = {
                                            scope.launch {
                                                if (dragOffsetY.value > 160f) {
                                                    onDismiss()
                                                } else {
                                                    dragOffsetY.animateTo(
                                                        0f,
                                                        spring(dampingRatio = 0.76f, stiffness = 230f)
                                                    )
                                                }
                                            }
                                        },
                                        onDragCancel = {
                                            scope.launch {
                                                dragOffsetY.animateTo(0f, spring(dampingRatio = 0.76f, stiffness = 230f))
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
                                MainPhotosShareContent(
                                    headerDismissModifier = headerDismissModifier,
                                    isDark = isDark,
                                    isId = isId,
                                    onBg = onBg,
                                    muted = muted,
                                    dividerColor = dividerColor,
                                    carouselWidth = carouselWidth,
                                    carouselHeight = carouselHeight,
                                    selectedItems = selectedItems,
                                    orderedCarousel = orderedCarousel,
                                    selectedPaths = selectedPaths,
                                    includeLocation = includeLocation,
                                    privacyMode = privacyMode,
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
                                        SocialShareDiscovery.recordUsage(context, target.app)
                                        shareTargets = SocialShareDiscovery.sortTargetsByUsage(context, shareTargets)
                                        isSharingBusy = true
                                        scope.launch {
                                            val ok = PrivacyShareHelper.shareToTarget(
                                                context = context,
                                                items = selectedItems,
                                                stripMetadata = shouldStrip,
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
                                        if (shouldStrip) {
                                            isSharingBusy = true
                                            scope.launch {
                                                PrivacyShareHelper.shareWithChooser(
                                                    context = context,
                                                    items = selectedItems,
                                                    stripMetadata = true,
                                                    chooserTitle = if (isId) "Mode Privasi" else "Privacy Share"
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
                                                stripMetadata = shouldStrip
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
}

@Composable
private fun MainPhotosShareContent(
    headerDismissModifier: Modifier = Modifier,
    isDark: Boolean,
    isId: Boolean,
    onBg: Color,
    muted: Color,
    dividerColor: Color,
    carouselWidth: Dp,
    carouselHeight: Dp,
    selectedItems: List<MediaItem>,
    orderedCarousel: List<MediaItem>,
    selectedPaths: Set<String>,
    includeLocation: Boolean,
    privacyMode: Boolean,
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
            .verticalScroll(rememberScrollState())
            .padding(top = 20.dp, bottom = 22.dp)
    ) {
        // 1. Apple Photos iOS 26 Header (drag down here to dismiss; never fights horizontal rows)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(headerDismissModifier)
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.Top
        ) {
            if (primaryItem != null) {
                val headerThumbReq = remember(primaryItem.uri) {
                    ImageRequest.Builder(context)
                        .data(primaryItem.uri)
                        .size(180)
                        .precision(Precision.INEXACT)
                        .crossfade(false)
                        .build()
                }
                AsyncImage(
                    model = headerThumbReq,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(if (isDark) Color(0xFF2C2C30) else Color(0xFFE5E5EA))
                )
                Spacer(Modifier.width(14.dp))
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = countTitle,
                    color = onBg,
                    fontSize = 16.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(3.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = when {
                            privacyMode -> IosIcons.PrivacyShield
                            includeLocation -> IosIcons.LocationFill
                            else -> IosIcons.LocationSlash
                        },
                        contentDescription = null,
                        tint = if (privacyMode) ShareIosGreen else muted,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = when {
                            privacyMode -> if (isId) "Mode Privasi Aktif" else "Privacy Mode On"
                            includeLocation -> if (isId) "Lokasi Disertakan" else "Location Included"
                            else -> if (isId) "Tanpa Lokasi" else "No Location"
                        },
                        color = muted,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1
                    )
                }
                Spacer(Modifier.height(9.dp))

                // Clean neutral frosted gray "Opsi >" pill (zero silhouette, zero background color bleed)
                Row(
                    modifier = Modifier
                        .liquidElasticInteractive(maxDragDp = 6.dp, onClick = onOpenOptions)
                        .liquidGlass(
                            hazeState = null,
                            shape = CircleShape,
                            liquidGlassEnabled = liquidGlassEnabled,
                            reduceDynamicBlur = reduceDynamicBlur
                        )
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = if (isId) "Opsi" else "Options",
                        color = onBg,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                    Icon(
                        imageVector = IosIcons.ChevronRight,
                        contentDescription = null,
                        tint = onBg.copy(alpha = 0.72f),
                        modifier = Modifier.size(15.dp)
                    )
                }
            }

            Spacer(Modifier.width(10.dp))

            // Clean neutral frosted gray Close (×) button matching main screen •••
            GlassCircleButton(
                icon = IosIcons.Close,
                contentDescription = if (isId) "Tutup" else "Close",
                hazeState = null,
                liquidGlassEnabled = liquidGlassEnabled,
                reduceDynamicBlur = reduceDynamicBlur,
                onClick = onDismiss,
                size = 44.dp,
                iconSize = 20.dp
            )
        }

        // 2. Large Prominent Apple Photos iOS 26 Carousel
        if (orderedCarousel.isNotEmpty()) {
            Spacer(Modifier.height(20.dp))
            LazyRow(
                state = carouselState,
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(
                    items = orderedCarousel,
                    key = { it.path }
                ) { item ->
                    val isSelected = item.path in selectedPaths
                    val cardShape = RoundedCornerShape(22.dp)
                    Box(
                        modifier = Modifier
                            .width(carouselWidth)
                            .height(carouselHeight)
                            .clip(cardShape)
                            .background(if (isDark) Color(0xFF26262A) else Color(0xFFE5E5EA))
                            .clickable { onToggleSelect(item) }
                    ) {
                        val carouselReq = remember(item.uri) {
                            ImageRequest.Builder(context)
                                .data(item.uri)
                                .size(640)
                                .precision(Precision.INEXACT)
                                .crossfade(false)
                                .build()
                        }
                        AsyncImage(
                            model = carouselReq,
                            contentDescription = item.displayName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )

                        // Bottom-right Apple Photos selection checkmark badge
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(12.dp)
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isSelected) ShareIosBlue else Color.Black.copy(alpha = 0.28f)
                                )
                                .border(
                                    width = 1.8.dp,
                                    color = Color.White,
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = IosIcons.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(26.dp))

        // 3. Large Real Apple iOS 26 App Icons Row (pre-composed 120fps horizontalScroll = zero mid-scroll PNG decode jank!)
        val appRowScrollState = rememberScrollState()
        Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.Top,
            modifier = Modifier
                .fillMaxWidth()
                .height(104.dp)
                .horizontalScroll(appRowScrollState)
                .padding(horizontal = 20.dp)
        ) {
            shareTargets.forEach { target ->
                key("${target.app.name}_${target.packageName}") {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(78.dp)
                            .height(104.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .clickable(onClick = { onTapAppTarget(target) })
                        ) {
                            Ios27SocialAppIcon(
                                app = target.app,
                                size = 66.dp
                            )
                        }
                        Spacer(Modifier.height(7.dp))
                        Text(
                            text = target.label,
                            color = onBg.copy(alpha = if (isSharingBusy) 0.45f else 0.92f),
                            fontSize = 11.5.sp,
                            lineHeight = 13.5.sp,
                            fontWeight = FontWeight.Medium,
                            minLines = 2,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // Trailing "Lainnya" (•••) tile matching Apple Photos iOS 26
            key("more_apps_tile") {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(78.dp)
                        .height(104.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(onClick = onTapMoreApps)
                    ) {
                        Ios27MoreAppIcon(
                            isDark = isDark,
                            size = 66.dp
                        )
                    }
                    Spacer(Modifier.height(7.dp))
                    Text(
                        text = if (isId) "Lainnya" else "More",
                        color = onBg.copy(alpha = 0.92f),
                        fontSize = 11.5.sp,
                        lineHeight = 13.5.sp,
                        fontWeight = FontWeight.Medium,
                        minLines = 2,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        Spacer(Modifier.height(22.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .height(0.75.dp)
                .background(dividerColor)
        )
        Spacer(Modifier.height(20.dp))

        // 4. Large Bold Apple iOS 26 Bottom 4 Circular Quick-Action Buttons (64dp circles, 27dp icons)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.Top
        ) {
            ShareCircularQuickAction(
                icon = IosIcons.Copy,
                label = if (isId) "Salin" else "Copy",
                onBg = onBg,
                liquidGlassEnabled = liquidGlassEnabled,
                reduceDynamicBlur = reduceDynamicBlur,
                onClick = onQuickCopy
            )
            ShareCircularQuickAction(
                icon = IosIcons.Heart,
                label = if (isId) "Favorit" else "Favorite",
                onBg = onBg,
                liquidGlassEnabled = liquidGlassEnabled,
                reduceDynamicBlur = reduceDynamicBlur,
                onClick = onQuickFavorite
            )
            ShareCircularQuickAction(
                icon = IosIcons.FolderMove,
                label = if (isId) "Album" else "Album",
                onBg = onBg,
                liquidGlassEnabled = liquidGlassEnabled,
                reduceDynamicBlur = reduceDynamicBlur,
                onClick = onQuickMoveAlbum
            )
            ShareCircularQuickAction(
                icon = IosIcons.LockFill,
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
        modifier = Modifier.width(80.dp)
    ) {
        GlassCircleButton(
            icon = icon,
            contentDescription = label,
            hazeState = null,
            liquidGlassEnabled = liquidGlassEnabled,
            reduceDynamicBlur = reduceDynamicBlur,
            onClick = onClick,
            size = 64.dp,
            iconSize = 27.dp,
            elasticDrag = false
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = label,
            color = onBg.copy(alpha = 0.90f),
            fontSize = 12.sp,
            lineHeight = 14.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 2,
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
    privacyMode: Boolean,
    originalFormat: Boolean,
    liquidGlassEnabled: Boolean,
    reduceDynamicBlur: Boolean,
    onToggleLocation: (Boolean) -> Unit,
    onTogglePrivacyMode: (Boolean) -> Unit,
    onSelectOriginalFormat: (Boolean) -> Unit,
    onBack: () -> Unit
) {
    val cardBg = if (isDark) Color(0xFF28282C) else Color.White
    val divColor = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.07f)
    val switchColors = SwitchDefaults.colors(
        checkedThumbColor = Color.White,
        checkedTrackColor = ShareIosGreen,
        uncheckedThumbColor = Color.White,
        uncheckedTrackColor = if (isDark) Color(0xFF3A3A3F) else Color(0xFFD1D1D6),
        uncheckedBorderColor = Color.Transparent
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 20.dp)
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
                size = 44.dp,
                iconSize = 22.dp
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = if (isId) "Opsi Berbagi" else "Share Options",
                color = onBg,
                fontSize = 17.5.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            GlassCircleButton(
                icon = IosIcons.Check,
                contentDescription = if (isId) "Selesai" else "Done",
                hazeState = null,
                liquidGlassEnabled = liquidGlassEnabled,
                reduceDynamicBlur = reduceDynamicBlur,
                onClick = onBack,
                size = 44.dp,
                iconSize = 20.dp
            )
        }

        Spacer(Modifier.height(20.dp))

        Text(
            text = if (isId) "PRIVASI & DATA" else "PRIVACY & DATA",
            color = muted,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.4.sp,
            modifier = Modifier.padding(start = 8.dp, bottom = 8.dp)
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(cardBg)
        ) {
            // 1. Mode Privasi (Clean Share — strips GPS + camera/EXIF metadata)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = IosIcons.PrivacyShield,
                            contentDescription = null,
                            tint = if (privacyMode) ShareIosGreen else ShareIosBlue,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (isId) "Mode Privasi" else "Privacy Mode",
                            color = onBg,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = if (isId) {
                            "Bersihkan koordinat GPS, model kamera, & seluruh metadata EXIF sebelum dikirim"
                        } else {
                            "Strip GPS coordinates, camera info, & all EXIF metadata before sharing"
                        },
                        color = muted,
                        fontSize = 12.5.sp,
                        lineHeight = 16.sp
                    )
                }
                Spacer(Modifier.width(12.dp))
                Switch(
                    checked = privacyMode,
                    onCheckedChange = onTogglePrivacyMode,
                    colors = switchColors
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp)
                    .height(0.75.dp)
                    .background(divColor)
            )

            // 2. Lokasi (GPS coordinates)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isId) "Sertakan Lokasi" else "Include Location",
                        color = onBg,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (includeLocation && !privacyMode) {
                            if (isId) "Koordinat GPS & data asli disertakan" else "GPS coordinates & original data included"
                        } else {
                            if (isId) "Lokasi foto disembunyikan saat mengirim" else "Photo location hidden when sharing"
                        },
                        color = muted,
                        fontSize = 12.5.sp,
                        lineHeight = 16.sp
                    )
                }
                Spacer(Modifier.width(12.dp))
                Switch(
                    checked = includeLocation && !privacyMode,
                    onCheckedChange = onToggleLocation,
                    colors = switchColors
                )
            }
        }

        Spacer(Modifier.height(20.dp))

        Text(
            text = "FORMAT",
            color = muted,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.4.sp,
            modifier = Modifier.padding(start = 8.dp, bottom = 8.dp)
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(cardBg)
        ) {
            listOf(
                Triple(
                    false,
                    if (isId) "Otomatis" else "Automatic",
                    if (isId) "Format paling kompatibel untuk semua aplikasi" else "Most compatible format across all apps"
                ),
                Triple(
                    true,
                    if (isId) "Kualitas Asli" else "Original Quality",
                    if (isId) "Pertahankan file & resolusi penuh tanpa ubahan" else "Keep original file & full resolution untouched"
                )
            ).forEachIndexed { idx, (isOrig, title, desc) ->
                if (idx > 0) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp)
                            .height(0.75.dp)
                            .background(divColor)
                    )
                }
                val selected = originalFormat == isOrig
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectOriginalFormat(isOrig) }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            color = onBg,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = desc,
                            color = muted,
                            fontSize = 12.5.sp,
                            lineHeight = 16.sp
                        )
                    }
                    if (selected) {
                        Spacer(Modifier.width(10.dp))
                        Icon(
                            imageVector = IosIcons.Check,
                            contentDescription = null,
                            tint = ShareIosBlue,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
    }
}
