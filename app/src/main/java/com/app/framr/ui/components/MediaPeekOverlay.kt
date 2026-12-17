package com.app.framr.ui.components

import android.view.LayoutInflater
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem as ExoMediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.app.framr.R
import com.app.framr.data.MediaItem
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.delay

/**
 * iOS 26 Liquid Glass Peek Overlay triggered on long-press of a grid thumbnail:
 * - For videos: Plays a muted live looping preview with horizontal drag-to-scrub & timestamp pill.
 * - For photos: Shows a sharp high-res magnifier preview card with pinch/drag inspection.
 * Includes quick action buttons (Buka, Favorit, Pilih, Trash).
 */
@Composable
fun MediaPeekOverlay(
    item: MediaItem?,
    isFavorite: Boolean,
    hazeState: HazeState,
    liquidGlassEnabled: Boolean,
    reduceDynamicBlur: Boolean,
    onDismiss: () -> Unit,
    onOpenFull: (MediaItem) -> Unit,
    onToggleFavorite: (MediaItem) -> Unit,
    onStartSelect: (MediaItem) -> Unit,
    onRequestTrash: (MediaItem) -> Unit
) {
    AnimatedVisibility(
        visible = item != null,
        enter = fadeIn(tween(150)) + scaleIn(
            initialScale = 0.88f,
            animationSpec = spring(dampingRatio = 0.70f, stiffness = 460f)
        ),
        exit = fadeOut(tween(120)) + scaleOut(
            targetScale = 0.92f,
            animationSpec = tween(120)
        )
    ) {
        val current = item ?: return@AnimatedVisibility
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.56f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .padding(horizontal = 22.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    ),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val cardShape = RoundedCornerShape(26.dp)
                val aspect = if (current.width > 0 && current.height > 0) {
                    (current.width.toFloat() / current.height.toFloat()).coerceIn(0.65f, 1.55f)
                } else 0.9f

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(aspect)
                        .shadow(28.dp, cardShape, ambientColor = Color.Black.copy(alpha = 0.65f))
                        .clip(cardShape)
                        .background(Color(0xFF121214))
                        .border(0.9.dp, Color.White.copy(alpha = 0.22f), cardShape)
                ) {
                    if (current.isVideo) {
                        PeekVideoScrubber(item = current)
                    } else {
                        PeekPhotoLoupe(item = current)
                    }

                    // Filename pill top-left
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(12.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.48f))
                            .border(0.6.dp, Color.White.copy(alpha = 0.2f), CircleShape)
                            .padding(horizontal = 11.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = current.displayName,
                            color = Color.White,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Quick frosted Liquid Glass actions strip
                Row(
                    modifier = Modifier
                        .shadow(16.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.45f))
                        .liquidGlass(
                            hazeState = hazeState,
                            liquidGlassEnabled = liquidGlassEnabled,
                            reduceDynamicBlur = reduceDynamicBlur,
                            shape = CircleShape,
                            darkOverride = true,
                            elevatedPopover = true
                        )
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PeekActionPill(
                        icon = Icons.Rounded.OpenInFull,
                        label = "Buka",
                        tint = Color.White,
                        onClick = {
                            onDismiss()
                            onOpenFull(current)
                        }
                    )
                    PeekActionPill(
                        icon = if (isFavorite) IosIcons.HeartFilled else IosIcons.Heart,
                        label = "Favorit",
                        tint = if (isFavorite) Color(0xFFFF375F) else Color.White,
                        onClick = { onToggleFavorite(current) }
                    )
                    PeekActionPill(
                        icon = Icons.Rounded.CheckCircle,
                        label = "Pilih",
                        tint = Color.White,
                        onClick = {
                            onDismiss()
                            onStartSelect(current)
                        }
                    )
                    PeekActionPill(
                        icon = IosIcons.Trash,
                        label = "Trash",
                        tint = Color(0xFFFF453A),
                        onClick = {
                            onDismiss()
                            onRequestTrash(current)
                        }
                    )
                }

                if (current.isVideo) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Geser kiri/kanan pada video untuk scrub cepat",
                        color = Color.White.copy(alpha = 0.72f),
                        fontSize = 11.5.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun PeekVideoScrubber(item: MediaItem) {
    val context = LocalContext.current
    val exoPlayer = remember(item.uri) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(ExoMediaItem.fromUri(item.uri))
            repeatMode = Player.REPEAT_MODE_ALL
            volume = 0f
            playWhenReady = true
            prepare()
        }
    }

    var durationMs by remember(item.uri) { mutableLongStateOf(item.durationMs.coerceAtLeast(1L)) }
    var currentPosMs by remember(item.uri) { mutableLongStateOf(0L) }
    var isScrubbing by remember { mutableStateOf(false) }

    LaunchedEffect(exoPlayer) {
        while (true) {
            val d = exoPlayer.duration
            if (d > 0) durationMs = d
            if (!isScrubbing) {
                currentPosMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            }
            delay(120L)
        }
    }

    DisposableEffect(exoPlayer) {
        onDispose { exoPlayer.release() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(exoPlayer, durationMs) {
                detectHorizontalDragGestures(
                    onDragStart = {
                        isScrubbing = true
                        exoPlayer.pause()
                    },
                    onDragEnd = {
                        isScrubbing = false
                        exoPlayer.play()
                    },
                    onDragCancel = {
                        isScrubbing = false
                        exoPlayer.play()
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        val deltaRatio = dragAmount / size.width.coerceAtLeast(1)
                        val target = (currentPosMs + (deltaRatio * durationMs).toLong())
                            .coerceIn(0L, durationMs)
                        currentPosMs = target
                        exoPlayer.seekTo(target)
                    }
                )
            }
    ) {
        AndroidView(
            factory = { ctx ->
                (LayoutInflater.from(ctx).inflate(R.layout.framr_player_view, null) as PlayerView).apply {
                    player = exoPlayer
                    useController = false
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        // Minimal scrub progress bar at bottom of peek card
        val fraction = (currentPosMs.toFloat() / durationMs.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Color.Black.copy(alpha = 0.34f))
                .padding(horizontal = 14.dp, vertical = 9.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.5.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.32f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .height(3.5.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                )
            }
            Spacer(Modifier.height(5.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = formatPeekTime(currentPosMs),
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = formatPeekTime(durationMs),
                    color = Color.White.copy(alpha = 0.78f),
                    fontSize = 11.sp
                )
            }
        }
    }
}

@Composable
private fun PeekPhotoLoupe(item: MediaItem) {
    val context = LocalContext.current
    var zoom by remember(item.uri) { mutableFloatStateOf(1f) }
    var offsetX by remember(item.uri) { mutableFloatStateOf(0f) }
    var offsetY by remember(item.uri) { mutableFloatStateOf(0f) }

    val req = remember(item.uri) {
        ImageRequest.Builder(context)
            .data(item.uri)
            .crossfade(false)
            .build()
    }

    AsyncImage(
        model = req,
        contentDescription = item.displayName,
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(item.uri) {
                detectTransformGestures { _, pan, gestureZoom, _ ->
                    val nextZoom = (zoom * gestureZoom).coerceIn(1f, 3.2f)
                    zoom = nextZoom
                    if (nextZoom > 1f) {
                        offsetX = (offsetX + pan.x).coerceIn(-360f, 360f)
                        offsetY = (offsetY + pan.y).coerceIn(-360f, 360f)
                    } else {
                        offsetX = 0f
                        offsetY = 0f
                    }
                }
            }
            .graphicsLayer {
                scaleX = zoom
                scaleY = zoom
                translationX = offsetX
                translationY = offsetY
            }
    )
}

@Composable
private fun PeekActionPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .bouncyClickable(pressedScale = 0.88f, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            color = tint,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

private fun formatPeekTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val h = totalSec / 3600L
    val m = (totalSec % 3600L) / 60L
    val s = totalSec % 60L
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
}


/**
 * Actions available in the Pinterest-style hold-drag-release radial menu.
 */
enum class RadialHoldAction(val title: String, val accent: Color) {
    FAVORITE("Favorit", Color(0xFFFF375F)),
    MOVE("Pindah Folder", Color(0xFF0A84FF)),
    SELECT("Pilih Item", Color(0xFFFFFFFF)),
    TRASH("Hapus ke Trash", Color(0xFFFF453A)),
}

/**
 * Computes screen-space centers for the 4 radial buttons fanning cleanly away from edges.
 */
fun computeRadialButtonOffsets(
    anchorPx: Offset,
    containerW: Float,
    containerH: Float,
    radiusPx: Float
): List<Pair<RadialHoldAction, Offset>> {
    val actions = RadialHoldAction.entries
    // Pick base fan angle pointing toward screen center so buttons never clip off-screen
    val baseDeg = when {
        anchorPx.y < containerH * 0.28f -> if (anchorPx.x > containerW * 0.5f) 135.0 else 45.0
        anchorPx.x < containerW * 0.30f -> -40.0
        anchorPx.x > containerW * 0.70f -> -140.0
        else -> -90.0
    }
    val spreadDeg = 135.0
    val startDeg = baseDeg - spreadDeg / 2.0
    val stepDeg = spreadDeg / (actions.size - 1)
    return actions.mapIndexed { idx, action ->
        val rad = Math.toRadians(startDeg + idx * stepDeg)
        val dx = (kotlin.math.cos(rad) * radiusPx).toFloat()
        val dy = (kotlin.math.sin(rad) * radiusPx).toFloat()
        action to Offset(anchorPx.x + dx, anchorPx.y + dy)
    }
}

fun findHoveredRadialAction(
    fingerPx: Offset,
    buttons: List<Pair<RadialHoldAction, Offset>>,
    hitRadiusPx: Float
): RadialHoldAction? {
    var best: RadialHoldAction? = null
    var bestDist = hitRadiusPx
    for ((action, center) in buttons) {
        val dist = kotlin.math.hypot((fingerPx.x - center.x).toDouble(), (fingerPx.y - center.y).toDouble()).toFloat()
        if (dist <= bestDist) {
            bestDist = dist
            best = action
        }
    }
    return best
}

/**
 * Pinterest-style Hold -> Radial Arc Drag -> Release Overlay:
 * - Shows a floating thumbnail preview near the finger with crisp spring pop.
 * - Blooms 4 circular Liquid Glass buttons around the touch point.
 * - Sliding onto a button pops it up (1.32x), lights it in accent color, ticks haptics,
 *   and displays the bold action title at the top.
 * - Releasing over a button executes it; releasing elsewhere smoothly closes back to the grid.
 */
@Composable
fun RadialHoldOverlay(
    item: MediaItem?,
    isFavorite: Boolean,
    anchorPx: Offset,
    fingerPx: Offset,
    hoveredAction: RadialHoldAction?,
    buttonPositions: List<Pair<RadialHoldAction, Offset>>,
    containerW: Float,
    containerH: Float,
) {
    AnimatedVisibility(
        visible = item != null,
        enter = fadeIn(tween(120)),
        exit = fadeOut(tween(110))
    ) {
        val current = item ?: return@AnimatedVisibility
        val context = LocalContext.current
        val density = androidx.compose.ui.platform.LocalDensity.current
        val btnSizeDp = 50.dp
        val btnHalfPx = with(density) { (btnSizeDp / 2).toPx() }
        val previewSizeDp = 128.dp
        val previewPx = with(density) { previewSizeDp.toPx() }

        // Keep preview thumbnail safely inside bounds, slightly opposite the radial fan
        val previewX = (anchorPx.x - previewPx / 2f).coerceIn(16f, (containerW - previewPx - 16f).coerceAtLeast(16f))
        val previewY = (anchorPx.y - previewPx / 2f).coerceIn(120f, (containerH - previewPx - 120f).coerceAtLeast(120f))

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.62f))
        ) {
            // Bold top label just like Pinterest ("Bagikan" / "Kirim dengan Telegram")
            AnimatedVisibility(
                visible = hoveredAction != null,
                enter = fadeIn(tween(100)) + scaleIn(initialScale = 0.90f, animationSpec = spring(dampingRatio = 0.72f, stiffness = 500f)),
                exit = fadeOut(tween(90)),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 24.dp, top = 56.dp)
            ) {
                val active = hoveredAction ?: return@AnimatedVisibility
                Text(
                    text = if (active == RadialHoldAction.FAVORITE && isFavorite) "Hapus Favorit" else active.title,
                    color = Color.White,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // Floating thumbnail card with spring pop
            val cardShape = RoundedCornerShape(22.dp)
            val cardScale by androidx.compose.animation.core.animateFloatAsState(
                targetValue = 1.0f,
                animationSpec = spring(dampingRatio = 0.68f, stiffness = 460f),
                label = "radialCardScale"
            )
            Box(
                modifier = Modifier
                    .offset {
                        androidx.compose.ui.unit.IntOffset(
                            previewX.toInt(),
                            previewY.toInt()
                        )
                    }
                    .size(previewSizeDp)
                    .graphicsLayer {
                        scaleX = cardScale
                        scaleY = cardScale
                    }
                    .shadow(22.dp, cardShape, ambientColor = Color.Black.copy(alpha = 0.65f))
                    .clip(cardShape)
                    .background(Color(0xFF141416))
                    .border(1.dp, Color.White.copy(alpha = 0.28f), cardShape)
            ) {
                AsyncImage(
                    model = remember(current.uri) {
                        ImageRequest.Builder(context)
                            .data(current.uri)
                            .size(360)
                            .crossfade(false)
                            .build()
                    },
                    contentDescription = current.displayName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Subtle finger cursor dot when dragging between buttons
            val cursorSizePx = with(density) { 18.dp.toPx() }
            Box(
                modifier = Modifier
                    .offset {
                        androidx.compose.ui.unit.IntOffset(
                            (fingerPx.x - cursorSizePx / 2f).toInt(),
                            (fingerPx.y - cursorSizePx / 2f).toInt()
                        )
                    }
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.22f))
                    .border(1.dp, Color.White.copy(alpha = 0.65f), CircleShape)
            )

            // 4 circular radial buttons
            buttonPositions.forEach { (action, center) ->
                val isHovered = hoveredAction == action
                val scale by androidx.compose.animation.core.animateFloatAsState(
                    targetValue = if (isHovered) 1.32f else 1.0f,
                    animationSpec = spring(dampingRatio = 0.58f, stiffness = 520f),
                    label = "radialBtnScale"
                )
                val bgColor = when {
                    isHovered -> action.accent
                    else -> Color(0xFF1C1C1E).copy(alpha = 0.88f)
                }
                val iconTint = when {
                    isHovered && action == RadialHoldAction.SELECT -> Color.Black
                    isHovered -> Color.White
                    action == RadialHoldAction.TRASH -> Color(0xFFFF453A)
                    action == RadialHoldAction.FAVORITE && isFavorite -> Color(0xFFFF375F)
                    else -> Color.White
                }
                val icon = when (action) {
                    RadialHoldAction.FAVORITE -> if (isFavorite) IosIcons.HeartFilled else IosIcons.Heart
                    RadialHoldAction.MOVE -> androidx.compose.material.icons.Icons.Rounded.Folder
                    RadialHoldAction.SELECT -> Icons.Rounded.CheckCircle
                    RadialHoldAction.TRASH -> IosIcons.Trash
                }

                Box(
                    modifier = Modifier
                        .offset {
                            androidx.compose.ui.unit.IntOffset(
                                (center.x - btnHalfPx).toInt(),
                                (center.y - btnHalfPx).toInt()
                            )
                        }
                        .size(btnSizeDp)
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        }
                        .shadow(if (isHovered) 18.dp else 10.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.55f))
                        .clip(CircleShape)
                        .background(bgColor)
                        .border(
                            width = if (isHovered) 1.2.dp else 0.7.dp,
                            color = Color.White.copy(alpha = if (isHovered) 0.55f else 0.22f),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = action.title,
                        tint = iconTint,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}
