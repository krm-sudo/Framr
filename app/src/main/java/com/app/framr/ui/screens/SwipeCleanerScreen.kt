package com.app.framr.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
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
import coil.request.videoFrameMillis
import com.app.framr.data.MediaItem
import com.app.framr.ui.components.GlassCircleButton
import com.app.framr.ui.components.IosIcons
import com.app.framr.ui.components.bouncyClickable
import com.app.framr.ui.components.liquidGlass
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.launch
import kotlin.math.abs

enum class SwipeFilter(val label: String) {
    ALL("Semua"),
    SCREENSHOTS("Screenshot"),
    OLD_SCREENSHOTS("SS Lama"),
    LARGE_VIDEOS("Video Besar")
}

private enum class SwipeAction { KEEP, TRASH, FAVORITE }

private data class SwipeRecord(val item: MediaItem, val action: SwipeAction)

/**
 * Tinder-style iOS 26 Liquid Glass photo/video cleaner:
 * - Swipe Right: Simpan
 * - Swipe Left: Pindah ke Trash (with Undo!)
 * - Swipe Up: Tambahkan ke Favorit
 */
@Composable
fun SwipeCleanerScreen(
    allItems: List<MediaItem>,
    initialFilter: SwipeFilter = SwipeFilter.ALL,
    hazeState: HazeState,
    liquidGlassEnabled: Boolean,
    reduceDynamicBlur: Boolean,
    onClose: () -> Unit,
    onMoveToTrash: (MediaItem) -> Unit,
    onAddFavorite: (MediaItem) -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val fg = if (isDark) Color.White else Color(0xFF111113)
    val muted = if (isDark) Color.White.copy(alpha = 0.65f) else Color(0xFF636366)

    var activeFilter by remember { mutableStateOf(initialFilter) }
    val history = remember(activeFilter) { mutableStateListOf<SwipeRecord>() }
    var currentIndex by remember(activeFilter) { mutableIntStateOf(0) }
    var trashedCount by remember(activeFilter) { mutableIntStateOf(0) }
    var favCount by remember(activeFilter) { mutableIntStateOf(0) }

    val filtered = remember(allItems, activeFilter) {
        val nowSec = System.currentTimeMillis() / 1000L
        when (activeFilter) {
            SwipeFilter.ALL -> allItems
            SwipeFilter.SCREENSHOTS -> allItems.filter {
                val lowPath = it.path.lowercase()
                val lowName = it.displayName.lowercase()
                val lowBucket = it.bucketName.lowercase()
                lowBucket.contains("screenshot") || lowName.startsWith("screenshot") || lowPath.contains("/screenshots/")
            }
            SwipeFilter.OLD_SCREENSHOTS -> allItems.filter {
                val lowPath = it.path.lowercase()
                val lowName = it.displayName.lowercase()
                val lowBucket = it.bucketName.lowercase()
                val isSs = lowBucket.contains("screenshot") || lowName.startsWith("screenshot") || lowPath.contains("/screenshots/")
                isSs && (nowSec - it.dateModifiedSec) >= 14L * 86_400L
            }.sortedBy { it.dateModifiedSec }
            SwipeFilter.LARGE_VIDEOS -> allItems.filter { it.isVideo }.sortedByDescending { it.sizeBytes }
        }
    }

    val offsetX = remember { Animatable(0f) }
    val offsetY = remember { Animatable(0f) }
    var isAnimating by remember { mutableStateOf(false) }

    BackHandler(onBack = onClose)

    fun commitAction(item: MediaItem, action: SwipeAction) {
        if (isAnimating) return
        isAnimating = true
        scope.launch {
            try {
                val targetX = when (action) {
                    SwipeAction.KEEP -> 1200f
                    SwipeAction.TRASH -> -1200f
                    SwipeAction.FAVORITE -> 0f
                }
                val targetY = if (action == SwipeAction.FAVORITE) -1400f else 0f
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                val j1 = launch { offsetX.animateTo(targetX, spring(dampingRatio = 0.85f, stiffness = 420f)) }
                val j2 = launch { offsetY.animateTo(targetY, spring(dampingRatio = 0.85f, stiffness = 420f)) }
                j1.join(); j2.join()

                history.add(SwipeRecord(item, action))
                when (action) {
                    SwipeAction.TRASH -> {
                        trashedCount++
                        onMoveToTrash(item)
                    }
                    SwipeAction.FAVORITE -> {
                        favCount++
                        onAddFavorite(item)
                        currentIndex++
                    }
                    SwipeAction.KEEP -> {
                        currentIndex++
                    }
                }
                offsetX.snapTo(0f)
                offsetY.snapTo(0f)
            } finally {
                isAnimating = false
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                GlassCircleButton(
                    icon = IosIcons.ChevronLeft,
                    contentDescription = "Tutup",
                    hazeState = hazeState,
                    liquidGlassEnabled = liquidGlassEnabled,
                    reduceDynamicBlur = reduceDynamicBlur,
                    size = 42.dp,
                    iconSize = 20.dp,
                    onClick = onClose
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Swipe Sortir",
                        color = fg,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (filtered.isEmpty()) "0 item" else "${(currentIndex + 1).coerceAtMost(filtered.size)} / ${filtered.size}",
                        color = muted,
                        fontSize = 12.sp
                    )
                }
                GlassCircleButton(
                    icon = Icons.Rounded.Undo,
                    contentDescription = "Batal",
                    hazeState = hazeState,
                    liquidGlassEnabled = liquidGlassEnabled,
                    reduceDynamicBlur = reduceDynamicBlur,
                    size = 42.dp,
                    iconSize = 20.dp,
                    iconTintOverride = if (history.isNotEmpty()) fg else muted.copy(alpha = 0.4f),
                    onClick = {
                        if (history.isNotEmpty() && currentIndex > 0) {
                            history.removeAt(history.lastIndex)
                            currentIndex--
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    }
                )
            }

            // Filter chips (Smart Screenshot Cleaner included!)
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(SwipeFilter.entries, key = { it.name }) { filter ->
                    val selected = activeFilter == filter
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(
                                if (selected) fg else (if (isDark) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.06f))
                            )
                            .border(
                                0.7.dp,
                                if (selected) Color.Transparent else (if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f)),
                                CircleShape
                            )
                            .bouncyClickable(pressedScale = 0.90f) {
                                activeFilter = filter
                            }
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = filter.label,
                            color = if (selected) (if (isDark) Color.Black else Color.White) else fg,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // Card Stack
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                if (filtered.isEmpty() || currentIndex >= filtered.size) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(28.dp))
                            .background(if (isDark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.04f))
                            .padding(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = Color(0xFF34C759),
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = if (filtered.isEmpty()) "Tidak ada item di filter ini" else "Selesai disortir!",
                            color = fg,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        if (trashedCount > 0 || favCount > 0) {
                            Text(
                                text = "$favCount difavoritkan • $trashedCount masuk Trash",
                                color = muted,
                                fontSize = 13.5.sp
                            )
                        }
                    }
                } else {
                    // Render next card peeking behind for depth
                    val nextItem = filtered.getOrNull(currentIndex + 1)
                    if (nextItem != null) {
                        val nextReq = remember(nextItem.uri, nextItem.isVideo) {
                            ImageRequest.Builder(context)
                                .data(nextItem.uri)
                                .size(640)
                                .crossfade(false)
                                .apply { if (nextItem.isVideo) videoFrameMillis(0L) }
                                .build()
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = 0.94f
                                    scaleY = 0.94f
                                    translationY = 18f
                                    alpha = 0.65f
                                }
                                .clip(RoundedCornerShape(28.dp))
                                .background(Color(0xFF1A1A1D))
                        ) {
                            AsyncImage(
                                model = nextReq,
                                contentDescription = nextItem.displayName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    val active = filtered[currentIndex]
                    val activeReq = remember(active.uri, active.isVideo) {
                        ImageRequest.Builder(context)
                            .data(active.uri)
                            .size(900)
                            .crossfade(false)
                            .apply { if (active.isVideo) videoFrameMillis(0L) }
                            .build()
                    }
                    val rotDeg = (offsetX.value / 28f).coerceIn(-16f, 16f)
                    val keepAlpha = (offsetX.value / 240f).coerceIn(0f, 1f)
                    val trashAlpha = (-offsetX.value / 240f).coerceIn(0f, 1f)
                    val favAlpha = (-offsetY.value / 240f).coerceIn(0f, 1f)

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                translationX = offsetX.value
                                translationY = offsetY.value
                                rotationZ = rotDeg
                            }
                            .shadow(22.dp, RoundedCornerShape(28.dp), ambientColor = Color.Black.copy(alpha = 0.45f))
                            .clip(RoundedCornerShape(28.dp))
                            .background(Color(0xFF121214))
                            .border(0.9.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(28.dp))
                            .pointerInput(active.path) {
                                detectDragGestures(
                                    onDragEnd = {
                                        when {
                                            offsetX.value > 220f -> commitAction(active, SwipeAction.KEEP)
                                            offsetX.value < -220f -> commitAction(active, SwipeAction.TRASH)
                                            offsetY.value < -220f && abs(offsetX.value) < 180f -> commitAction(active, SwipeAction.FAVORITE)
                                            else -> {
                                                scope.launch {
                                                    launch { offsetX.animateTo(0f, spring(dampingRatio = 0.58f, stiffness = 420f)) }
                                                    launch { offsetY.animateTo(0f, spring(dampingRatio = 0.58f, stiffness = 420f)) }
                                                }
                                            }
                                        }
                                    },
                                    onDragCancel = {
                                        scope.launch {
                                            launch { offsetX.animateTo(0f, spring(dampingRatio = 0.6f, stiffness = 420f)) }
                                            launch { offsetY.animateTo(0f, spring(dampingRatio = 0.6f, stiffness = 420f)) }
                                        }
                                    },
                                    onDrag = { change, drag ->
                                        change.consume()
                                        scope.launch {
                                            offsetX.snapTo(offsetX.value + drag.x)
                                            offsetY.snapTo(offsetY.value + drag.y)
                                        }
                                    }
                                )
                            }
                    ) {
                        AsyncImage(
                            model = activeReq,
                            contentDescription = active.displayName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )

                        // Stamp badges
                        if (keepAlpha > 0.08f) {
                            SwipeStamp("SIMPAN", Color(0xFF34C759), keepAlpha, Modifier.align(Alignment.TopStart).padding(20.dp))
                        }
                        if (trashAlpha > 0.08f) {
                            SwipeStamp("TRASH", Color(0xFFFF453A), trashAlpha, Modifier.align(Alignment.TopEnd).padding(20.dp))
                        }
                        if (favAlpha > 0.08f) {
                            SwipeStamp("FAVORIT", Color(0xFFFF375F), favAlpha, Modifier.align(Alignment.BottomCenter).padding(bottom = 86.dp))
                        }

                        // Metadata footer
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .background(Color.Black.copy(alpha = 0.44f))
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Text(
                                text = active.displayName,
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${active.bucketName} • ${formatMb(active.sizeBytes)}",
                                color = Color.White.copy(alpha = 0.78f),
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }

            // Bottom quick buttons (Trash / Favorit / Simpan)
            val currentItem = filtered.getOrNull(currentIndex)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassCircleButton(
                    icon = IosIcons.Trash,
                    contentDescription = "Trash",
                    hazeState = hazeState,
                    liquidGlassEnabled = liquidGlassEnabled,
                    reduceDynamicBlur = reduceDynamicBlur,
                    size = 56.dp,
                    iconSize = 24.dp,
                    iconTintOverride = Color(0xFFFF453A),
                    onClick = { if (currentItem != null) commitAction(currentItem, SwipeAction.TRASH) }
                )
                GlassCircleButton(
                    icon = IosIcons.HeartFilled,
                    contentDescription = "Favorit",
                    hazeState = hazeState,
                    liquidGlassEnabled = liquidGlassEnabled,
                    reduceDynamicBlur = reduceDynamicBlur,
                    size = 52.dp,
                    iconSize = 23.dp,
                    iconTintOverride = Color(0xFFFF375F),
                    onClick = { if (currentItem != null) commitAction(currentItem, SwipeAction.FAVORITE) }
                )
                GlassCircleButton(
                    icon = Icons.Rounded.Check,
                    contentDescription = "Simpan",
                    hazeState = hazeState,
                    liquidGlassEnabled = liquidGlassEnabled,
                    reduceDynamicBlur = reduceDynamicBlur,
                    size = 56.dp,
                    iconSize = 25.dp,
                    iconTintOverride = Color(0xFF34C759),
                    onClick = { if (currentItem != null) commitAction(currentItem, SwipeAction.KEEP) }
                )
            }
        }
    }
}

@Composable
private fun SwipeStamp(
    text: String,
    color: Color,
    alpha: Float,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .graphicsLayer { this.alpha = alpha }
            .clip(RoundedCornerShape(12.dp))
            .background(Color.Black.copy(alpha = 0.45f))
            .border(2.dp, color, RoundedCornerShape(12.dp))
            .padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
        Text(
            text = text,
            color = color,
            fontSize = 15.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.sp
        )
    }
}

private fun formatMb(bytes: Long): String {
    val mb = bytes / (1024f * 1024f)
    return if (mb >= 1f) "%.1f MB".format(mb) else "${(bytes / 1024L).coerceAtLeast(1L)} KB"
}
