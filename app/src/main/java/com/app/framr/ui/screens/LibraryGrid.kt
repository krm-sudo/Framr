package com.app.framr.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items as lazyRowItems
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBackIosNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.size.Precision
import com.app.framr.R
import com.app.framr.data.MediaItem
import com.app.framr.data.SmartCategory
import com.app.framr.ui.components.GlassCircleButton
import com.app.framr.ui.components.IosIcons
import com.app.framr.ui.components.GlassPillButton
import com.app.framr.ui.components.bouncyClickable
import com.app.framr.ui.components.liquidGlass
import dev.chrisbanes.haze.HazeState
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun LibraryGrid(
    title: String,
    subtitle: String,
    items: List<MediaItem>,
    columns: Int = 3,
    isMainLibrary: Boolean = false,
    isLoading: Boolean = false,
    selectedPaths: Set<String> = emptySet(),
    smartCategories: List<SmartCategory> = emptyList(),
    onSmartCategoryClick: (SmartCategory) -> Unit = {},
    onItemClick: (MediaItem) -> Unit,
    onItemLongClick: (MediaItem) -> Unit = {},
    onToggleSelectAll: () -> Unit = {},
    onClearSelection: () -> Unit = {},
    onPullToUnlockVault: (() -> Unit)? = null,
    onBack: (() -> Unit)? = null,
    hazeState: HazeState? = null,
    liquidGlassEnabled: Boolean = true,
    reduceDynamicBlur: Boolean = false,
    modifier: Modifier = Modifier
) {
    val bg = MaterialTheme.colorScheme.background
    val isDark = bg.luminance() < 0.5f
    val cols = columns.coerceIn(3, 4)
    val inSelectionMode = selectedPaths.isNotEmpty()
    val gridState = rememberLazyGridState()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    // Pull-down-to-unlock Private Vault state (active only on main gallery when not selecting)
    val unlockThresholdPx = with(density) { 108.dp.toPx() }
    val maxPullPx = with(density) { 150.dp.toPx() }
    var pullPx by remember { mutableFloatStateOf(0f) }
    var reachedUnlock by remember { mutableStateOf(false) }

    val pullEnabled = isMainLibrary && onPullToUnlockVault != null && !inSelectionMode
    val animatedPullPx by animateFloatAsState(
        targetValue = pullPx,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 420f),
        label = "vaultPull"
    )

    val vaultNestedScroll = remember(pullEnabled, unlockThresholdPx, maxPullPx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (!pullEnabled) return Offset.Zero
                // If user is pushing back up while pulled, retract the pull indicator smoothly
                if (available.y < 0f && pullPx > 0f) {
                    val consumed = available.y.coerceAtLeast(-pullPx)
                    pullPx = (pullPx + consumed).coerceAtLeast(0f)
                    if (pullPx < unlockThresholdPx) reachedUnlock = false
                    return Offset(0f, consumed)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (!pullEnabled || source != NestedScrollSource.UserInput) return Offset.Zero
                val atTop = gridState.firstVisibleItemIndex == 0 && gridState.firstVisibleItemScrollOffset == 0
                if (atTop && available.y > 0f) {
                    val damped = available.y * 0.52f
                    val next = (pullPx + damped).coerceIn(0f, maxPullPx)
                    val nowReached = next >= unlockThresholdPx
                    if (nowReached && !reachedUnlock) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                    reachedUnlock = nowReached
                    pullPx = next
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (pullEnabled && pullPx > 0f) {
                    val shouldUnlock = pullPx >= unlockThresholdPx
                    pullPx = 0f
                    reachedUnlock = false
                    if (shouldUnlock) {
                        onPullToUnlockVault?.invoke()
                    }
                }
                return Velocity.Zero
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bg)
            .nestedScroll(vaultNestedScroll)
    ) {
        val showSkeleton = isLoading && items.isEmpty()
        AnimatedContent(
            targetState = showSkeleton,
            transitionSpec = {
                fadeIn(tween(240, easing = FastOutSlowInEasing)) togetherWith
                    fadeOut(tween(150, easing = FastOutSlowInEasing))
            },
            label = "libraryLoadFade"
        ) { loadingSkeleton ->
            if (loadingSkeleton) {
                val pulseAlpha = rememberSkeletonPulseAlpha()
                LazyVerticalGrid(
                    columns = GridCells.Fixed(cols),
                    userScrollEnabled = false,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 2.dp,
                        end = 2.dp,
                        top = if (onBack != null || inSelectionMode) 60.dp else 0.dp,
                        bottom = 126.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    item(span = { GridItemSpan(cols) }, contentType = "header") {
                        LibraryHeaderContent(
                            isMainLibrary = isMainLibrary,
                            inSelectionMode = inSelectionMode,
                            isDark = isDark,
                            title = title,
                            subtitle = "Memuat..."
                        )
                    }
                    item(span = { GridItemSpan(cols) }, contentType = "skeleton_header_1") {
                        SkeletonPillHeader(widthDp = 86, pulseAlpha = pulseAlpha)
                    }
                    items(count = cols * 2, contentType = { "skeleton_tile" }) {
                        SkeletonGridTile(pulseAlpha = pulseAlpha)
                    }
                    item(span = { GridItemSpan(cols) }, contentType = "skeleton_header_2") {
                        SkeletonPillHeader(widthDp = 68, pulseAlpha = pulseAlpha)
                    }
                    items(count = cols * 5, contentType = { "skeleton_tile" }) {
                        SkeletonGridTile(pulseAlpha = pulseAlpha)
                    }
                }
            } else {
                LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Fixed(cols),
                    modifier = Modifier
                        .fillMaxSize()
                        .offset { IntOffset(0, (animatedPullPx * 0.48f).roundToInt()) },
                    contentPadding = PaddingValues(
                        start = 2.dp,
                        end = 2.dp,
                        top = if (onBack != null || inSelectionMode) 60.dp else 0.dp,
                        bottom = 126.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    item(span = { GridItemSpan(cols) }, contentType = "header") {
                        LibraryHeaderContent(
                            isMainLibrary = isMainLibrary,
                            inSelectionMode = inSelectionMode,
                            isDark = isDark,
                            title = title,
                            subtitle = subtitle
                        )
                    }

                    if (isMainLibrary && !inSelectionMode && smartCategories.isNotEmpty()) {
                        item(span = { GridItemSpan(cols) }, contentType = "smart_categories") {
                            SmartCategoryStrip(
                                categories = smartCategories,
                                onSelect = onSmartCategoryClick
                            )
                        }
                    }

                    if (items.isEmpty()) {
                        item(span = { GridItemSpan(cols) }, contentType = "empty") {
                            Box(
                                modifier = Modifier.padding(top = 100.dp, start = 24.dp, end = 24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Belum ada foto atau video ditemukan.",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodyLarge
                                )
                            }
                        }
                    } else {
                        items(
                            items = items,
                            key = { it.id * 2 + if (it.isVideo) 1 else 0 },
                            contentType = { if (it.isVideo) "video" else "image" }
                        ) { item ->
                            MediaThumbTile(
                                item = item,
                                inSelectionMode = inSelectionMode,
                                isSelected = item.path in selectedPaths,
                                onClick = { onItemClick(item) },
                                onLongClick = { onItemLongClick(item) }
                            )
                        }
                    }
                }
            }
        }

        // Pull-down Private Vault padlock indicator (animates Lock -> LockOpen!)
        if (pullEnabled && animatedPullPx > 8f) {
            val progress = (animatedPullPx / unlockThresholdPx).coerceIn(0f, 1f)
            val isUnlockedState = animatedPullPx >= unlockThresholdPx
            val pillScale by animateFloatAsState(
                targetValue = if (isUnlockedState) 1.08f else 0.86f + (0.14f * progress),
                animationSpec = spring(dampingRatio = 0.55f, stiffness = 420f),
                label = "vaultPillScale"
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 10.dp)
                    .graphicsLayer {
                        alpha = progress
                        scaleX = pillScale
                        scaleY = pillScale
                    }
                    .shadow(14.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.4f))
                    .let { m ->
                        if (hazeState != null) {
                            m.liquidGlass(hazeState, liquidGlassEnabled, reduceDynamicBlur, CircleShape)
                        } else {
                            m.clip(CircleShape).background(MaterialTheme.colorScheme.surface)
                        }
                    }
                    .padding(horizontal = 16.dp, vertical = 9.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AnimatedContent(targetState = isUnlockedState, label = "lockIcon") { unlocked ->
                        Icon(
                            imageVector = if (unlocked) IosIcons.LockOpen else IosIcons.Lock,
                            contentDescription = "Brankas Privat",
                            tint = if (unlocked) Color(0xFF34C759) else MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = if (isUnlockedState) "Lepas untuk buka Brankas" else "Tarik untuk Brankas Privat",
                        color = MaterialTheme.colorScheme.onBackground,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // Subtle status bar gradient fade ornament
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(bg.copy(alpha = 0.80f), bg.copy(alpha = 0f))
                    )
                )
        )

        // Floating Liquid Glass Selection Bar when multi-selecting
        AnimatedVisibility(
            visible = inSelectionMode,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GlassCircleButton(
                        icon = Icons.Rounded.Close,
                        contentDescription = "Batal Pilih",
                        hazeState = hazeState,
                        liquidGlassEnabled = liquidGlassEnabled,
                        reduceDynamicBlur = reduceDynamicBlur,
                        onClick = onClearSelection,
                        size = 40.dp,
                        iconSize = 20.dp
                    )
                    GlassPillButton(
                        text = "${selectedPaths.size} dipilih",
                        hazeState = hazeState,
                        liquidGlassEnabled = liquidGlassEnabled,
                        reduceDynamicBlur = reduceDynamicBlur,
                        onClick = {}
                    )
                }
                val allSelected = items.isNotEmpty() && selectedPaths.size >= items.size
                GlassPillButton(
                    text = if (allSelected) "Batal Semua" else "Pilih Semua",
                    hazeState = hazeState,
                    liquidGlassEnabled = liquidGlassEnabled,
                    reduceDynamicBlur = reduceDynamicBlur,
                    onClick = onToggleSelectAll
                )
            }
        }

        // Floating circular Liquid Glass back button inside Albums (when not selecting)
        if (onBack != null && !inSelectionMode) {
            GlassCircleButton(
                icon = IosIcons.ChevronLeft,
                contentDescription = "Kembali",
                hazeState = hazeState,
                liquidGlassEnabled = liquidGlassEnabled,
                reduceDynamicBlur = reduceDynamicBlur,
                onClick = onBack,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .padding(start = 16.dp, top = 12.dp)
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MediaThumbTile(
    item: MediaItem,
    inSelectionMode: Boolean = false,
    isSelected: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {}
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val tileScale = if (inSelectionMode) {
        animateFloatAsState(
            targetValue = if (isSelected) 0.90f else 1f,
            animationSpec = spring(dampingRatio = 0.6f, stiffness = 420f),
            label = "selectScale"
        ).value
    } else 1f
    val request = remember(item.uri) {
        ImageRequest.Builder(context)
            .data(item.uri)
            .size(280)
            .precision(Precision.INEXACT)
            .allowRgb565(true)
            .crossfade(160)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .build()
    }
    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(if (isSelected) 10.dp else 3.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .combinedClickable(
                onClick = onClick,
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongClick()
                }
            )
    ) {
        AsyncImage(
            model = request,
            contentDescription = item.displayName,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = tileScale
                    scaleY = tileScale
                }
                .clip(RoundedCornerShape(if (isSelected) 10.dp else 0.dp))
        )

        if (isSelected) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.22f))
            )
        }

        if (inSelectionMode) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
                    .size(22.dp),
                contentAlignment = Alignment.Center
            ) {
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Dipilih",
                        tint = Color(0xFF0A84FF),
                        modifier = Modifier
                            .size(22.dp)
                            .background(Color.White, CircleShape)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.28f))
                            .border(1.5.dp, Color.White.copy(alpha = 0.85f), CircleShape)
                    )
                }
            }
        }

        if (item.isVideo) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(5.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.Black.copy(alpha = 0.62f))
                    .padding(horizontal = 5.dp, vertical = 2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        imageVector = IosIcons.PlayFill,
                        contentDescription = "Video",
                        tint = Color.White,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = formatDuration(item.durationMs),
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}


@Composable
private fun LibraryHeaderContent(
    isMainLibrary: Boolean,
    inSelectionMode: Boolean,
    isDark: Boolean,
    title: String,
    subtitle: String
) {
    if (isMainLibrary && !inSelectionMode) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(top = 14.dp, bottom = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Image(
                    painter = painterResource(
                        if (isDark) R.drawable.ic_framr_fg_light_ink else R.drawable.ic_framr_fg_dark_ink
                    ),
                    contentDescription = "Framr",
                    modifier = Modifier.size(30.dp)
                )
                Spacer(Modifier.width(7.dp))
                Text(
                    text = "Framr",
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }
    } else if (!inSelectionMode) {
        Column(
            modifier = Modifier
                .statusBarsPadding()
                .padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 14.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    } else {
        Spacer(Modifier.statusBarsPadding().height(8.dp))
    }
}

/**
 * Calm, unified breathing opacity shared across all skeleton tiles (zero harsh per-tile spotlights!).
 */
@Composable
private fun rememberSkeletonPulseAlpha(): Float {
    val transition = rememberInfiniteTransition(label = "gallerySkeletonPulse")
    val alpha by transition.animateFloat(
        initialValue = 0.42f,
        targetValue = 0.84f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 880, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "skeletonAlpha"
    )
    return alpha
}

@Composable
private fun SkeletonPillHeader(widthDp: Int, pulseAlpha: Float) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val fill = if (isDark) Color(0xFF1E1E22) else Color(0xFFE6E6EC)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 14.dp, top = 14.dp, bottom = 10.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .width(widthDp.dp)
                .height(15.dp)
                .clip(CircleShape)
                .background(fill.copy(alpha = pulseAlpha))
        )
    }
}

@Composable
private fun SkeletonGridTile(pulseAlpha: Float) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val fill = if (isDark) Color(0xFF1A1A1E) else Color(0xFFE8E8EE)
    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .background(fill.copy(alpha = pulseAlpha))
    )
}

private fun formatDuration(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60
    val sec = totalSec % 60
    return String.format(Locale.US, "%d:%02d", min, sec)
}

@Composable
private fun SmartCategoryStrip(
    categories: List<SmartCategory>,
    onSelect: (SmartCategory) -> Unit
) {
    val context = LocalContext.current
    LazyRow(
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
    ) {
        lazyRowItems(
            items = categories,
            key = { it.id }
        ) { cat ->
            val coverUri = cat.cover?.uri
            val request = remember(coverUri) {
                ImageRequest.Builder(context)
                    .data(coverUri)
                    .size(180)
                    .precision(Precision.INEXACT)
                    .allowRgb565(true)
                    .crossfade(140)
                    .memoryCachePolicy(CachePolicy.ENABLED)
                    .diskCachePolicy(CachePolicy.ENABLED)
                    .build()
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .width(78.dp)
                    .bouncyClickable(pressedScale = 0.92f) { onSelect(cat) }
            ) {
                Box(
                    modifier = Modifier
                        .size(66.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    AsyncImage(
                        model = request,
                        contentDescription = cat.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Text(
                    text = cat.name,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}
