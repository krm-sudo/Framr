package com.app.framr.ui.components

import android.view.LayoutInflater
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem as ExoMediaItem
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.Lifecycle
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.app.framr.R
import com.app.framr.data.MediaItem
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.delay

/**
 * Actions on the frosted Liquid Glass bar below the held Peek preview card.
 * Slide your held finger onto any pill and release to trigger immediately;
 * release outside the bar to smoothly spring back to the grid.
 */
enum class PeekHoldAction(val label: String, val accent: Color) {
    MOVE("Pindah", Color(0xFF0A84FF)),
    FAVORITE("Favorit", Color(0xFFFF375F)),
    SELECT("Pilih", Color(0xFFFFFFFF)),
    TRASH("Trash", Color(0xFFFF453A)),
}

/**
 * iOS 26 Liquid Glass Hold-Slide-Release Peek Overlay:
 * - Press & hold any grid photo/video -> this large preview card pops up with elastic spring
 *   while the background grid blurs subtly behind it.
 * - Videos play live (muted, looping); sliding left/right while holding scrubs the video.
 * - Sliding your held finger onto the frosted action bar below highlights & bounces the
 *   hovered action pill (Pindah / Favorit / Pilih / Trash).
 * - Releasing on a pill executes it; releasing anywhere else smoothly closes back to grid.
 */
@Composable
fun MediaPeekOverlay(
    item: MediaItem?,
    isFavorite: Boolean,
    hoveredAction: PeekHoldAction?,
    videoScrubFraction: Float?,
    hazeState: HazeState,
    liquidGlassEnabled: Boolean,
    reduceDynamicBlur: Boolean,
    onActionBoundsChanged: (PeekHoldAction, Rect) -> Unit,
    onCardBoundsChanged: (Rect) -> Unit,
) {
    // Retain last displayed item during exit so the liquid shrink & fade-out actually plays smoothly
    var cachedItem by remember { mutableStateOf<MediaItem?>(null) }
    if (item != null) cachedItem = item

    AnimatedVisibility(
        visible = item != null,
        enter = fadeIn(tween(220, easing = FastOutSlowInEasing)),
        exit = fadeOut(tween(180, easing = FastOutSlowInEasing))
    ) {
        val current = item ?: cachedItem ?: return@AnimatedVisibility
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.46f))
                .padding(horizontal = 22.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val cardShape = RoundedCornerShape(26.dp)
                val aspect = if (current.width > 0 && current.height > 0) {
                    (current.width.toFloat() / current.height.toFloat()).coerceIn(0.68f, 1.50f)
                } else 0.9f

                // Subtle reactive scale on card when hovering an action pill (iOS tactile feedback)
                val cardScale by animateFloatAsState(
                    targetValue = if (hoveredAction != null) 0.965f else 1f,
                    animationSpec = spring(dampingRatio = 0.68f, stiffness = 440f),
                    label = "peekCardScale"
                )

                Box(
                    modifier = Modifier
                        .animateEnterExit(
                            enter = scaleIn(
                                initialScale = 0.78f,
                                animationSpec = spring(dampingRatio = 0.62f, stiffness = 360f)
                            ) + slideInVertically(
                                initialOffsetY = { it / 16 },
                                animationSpec = spring(dampingRatio = 0.66f, stiffness = 360f)
                            ) + fadeIn(tween(180, easing = FastOutSlowInEasing)),
                            exit = scaleOut(
                                targetScale = 0.84f,
                                animationSpec = tween(170, easing = FastOutSlowInEasing)
                            ) + fadeOut(tween(150, easing = FastOutSlowInEasing))
                        )
                        .fillMaxWidth()
                        .aspectRatio(aspect)
                        .graphicsLayer {
                            scaleX = cardScale
                            scaleY = cardScale
                        }
                        .onGloballyPositioned { onCardBoundsChanged(it.boundsInRoot()) }
                        .shadow(28.dp, cardShape, ambientColor = Color.Black.copy(alpha = 0.65f))
                        .clip(cardShape)
                        .background(Color(0xFF121214))
                        .border(0.9.dp, Color.White.copy(alpha = 0.24f), cardShape)
                ) {
                    if (current.isVideo) {
                        PeekVideoPreview(
                            item = current,
                            scrubFraction = videoScrubFraction
                        )
                    } else {
                        PeekPhotoPreview(item = current)
                    }

                    // Filename pill top-left
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(12.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.50f))
                            .border(0.6.dp, Color.White.copy(alpha = 0.22f), CircleShape)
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

                Spacer(Modifier.height(16.dp))

                // Frosted Liquid Glass slide-to-select action bar (floats up smoothly with liquid spring)
                Row(
                    modifier = Modifier
                        .animateEnterExit(
                            enter = slideInVertically(
                                initialOffsetY = { (it * 0.65f).toInt() },
                                animationSpec = spring(dampingRatio = 0.62f, stiffness = 320f)
                            ) + scaleIn(
                                initialScale = 0.82f,
                                animationSpec = spring(dampingRatio = 0.62f, stiffness = 320f)
                            ) + fadeIn(tween(210, easing = FastOutSlowInEasing)),
                            exit = slideOutVertically(
                                targetOffsetY = { (it * 0.45f).toInt() },
                                animationSpec = tween(160, easing = FastOutSlowInEasing)
                            ) + scaleOut(
                                targetScale = 0.86f,
                                animationSpec = tween(160, easing = FastOutSlowInEasing)
                            ) + fadeOut(tween(140, easing = FastOutSlowInEasing))
                        )
                        .shadow(18.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.45f))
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
                    PeekSlidePill(
                        action = PeekHoldAction.MOVE,
                        icon = IosIcons.FolderMove,
                        label = "Pindah",
                        baseTint = Color.White,
                        isHovered = hoveredAction == PeekHoldAction.MOVE,
                        onBounds = { onActionBoundsChanged(PeekHoldAction.MOVE, it) }
                    )
                    PeekSlidePill(
                        action = PeekHoldAction.FAVORITE,
                        icon = if (isFavorite) IosIcons.HeartFilled else IosIcons.Heart,
                        label = "Favorit",
                        baseTint = if (isFavorite) Color(0xFFFF375F) else Color.White,
                        isHovered = hoveredAction == PeekHoldAction.FAVORITE,
                        onBounds = { onActionBoundsChanged(PeekHoldAction.FAVORITE, it) }
                    )
                    PeekSlidePill(
                        action = PeekHoldAction.SELECT,
                        icon = Icons.Rounded.CheckCircle,
                        label = "Pilih",
                        baseTint = Color.White,
                        isHovered = hoveredAction == PeekHoldAction.SELECT,
                        onBounds = { onActionBoundsChanged(PeekHoldAction.SELECT, it) }
                    )
                    PeekSlidePill(
                        action = PeekHoldAction.TRASH,
                        icon = IosIcons.Trash,
                        label = "Trash",
                        baseTint = Color(0xFFFF453A),
                        isHovered = hoveredAction == PeekHoldAction.TRASH,
                        onBounds = { onActionBoundsChanged(PeekHoldAction.TRASH, it) }
                    )
                }

                Spacer(Modifier.height(9.dp))
                Text(
                    text = when {
                        hoveredAction != null -> "Lepas untuk ${hoveredAction.label.lowercase()}"
                        current.isVideo -> "Geser ke tombol aksi · atau lepas untuk batal"
                        else -> "Geser jari ke tombol aksi · lepas untuk batal"
                    },
                    color = Color.White.copy(alpha = 0.78f),
                    fontSize = 11.5.sp,
                    fontWeight = if (hoveredAction != null) FontWeight.SemiBold else FontWeight.Normal
                )
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun PeekVideoPreview(
    item: MediaItem,
    scrubFraction: Float?
) {
    val context = LocalContext.current
    val exoPlayer = remember(item.uri) {
        ExoPlayer.Builder(context).setVideoChangeFrameRateStrategy(C.VIDEO_CHANGE_FRAME_RATE_STRATEGY_OFF).build().apply {
            setMediaItem(ExoMediaItem.fromUri(item.uri))
            repeatMode = Player.REPEAT_MODE_ALL
            volume = 0f
            playWhenReady = true
            prepare()
        }
    }

    var durationMs by remember(item.uri) { mutableLongStateOf(item.durationMs.coerceAtLeast(1L)) }
    var currentPosMs by remember(item.uri) { mutableLongStateOf(0L) }

    LaunchedEffect(scrubFraction) {
        val frac = scrubFraction
        if (frac != null && durationMs > 0L) {
            val target = (frac.coerceIn(0f, 1f) * durationMs).toLong()
            currentPosMs = target
            exoPlayer.seekTo(target)
        }
    }

    LaunchedEffect(exoPlayer) {
        while (true) {
            val d = exoPlayer.duration
            if (d > 0) durationMs = d
            if (scrubFraction == null) {
                currentPosMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            }
            delay(80)
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, exoPlayer) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                exoPlayer.pause()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            exoPlayer.pause()
            exoPlayer.release()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            factory = { ctx ->
                (LayoutInflater.from(ctx).inflate(R.layout.framr_player_view, null) as PlayerView).apply {
                    player = exoPlayer
                    useController = false
                }
            },
            update = { it.player = exoPlayer },
            modifier = Modifier.fillMaxSize()
        )

        val progress = (currentPosMs.toFloat() / durationMs.coerceAtLeast(1L)).coerceIn(0f, 1f)
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Color.Black.copy(alpha = 0.45f))
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (scrubFraction != null) 5.dp else 3.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.28f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .height(if (scrubFraction != null) 5.dp else 3.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                )
            }
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = formatPeekDuration(currentPosMs),
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = formatPeekDuration(durationMs),
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = 11.sp
                )
            }
        }
    }
}

@Composable
private fun PeekPhotoPreview(item: MediaItem) {
    val context = LocalContext.current
    AsyncImage(
        model = remember(item.uri) {
            ImageRequest.Builder(context)
                .data(item.uri)
                .crossfade(false)
                .build()
        },
        contentDescription = item.displayName,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize()
    )
}

@Composable
private fun PeekSlidePill(
    action: PeekHoldAction,
    icon: ImageVector,
    label: String,
    baseTint: Color,
    isHovered: Boolean,
    onBounds: (Rect) -> Unit
) {
    val scale by animateFloatAsState(
        targetValue = if (isHovered) 1.15f else 1f,
        animationSpec = spring(dampingRatio = 0.52f, stiffness = 500f),
        label = "peekPillScale"
    )
    val bgColor by animateColorAsState(
        targetValue = if (isHovered) action.accent else Color.Transparent,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = 420f),
        label = "peekPillBg"
    )
    val contentTint by animateColorAsState(
        targetValue = when {
            isHovered && action == PeekHoldAction.SELECT -> Color.Black
            isHovered -> Color.White
            else -> baseTint
        },
        animationSpec = tween(120),
        label = "peekPillTint"
    )

    Row(
        modifier = Modifier
            .onGloballyPositioned { onBounds(it.boundsInRoot()) }
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(bgColor)
            .padding(horizontal = 11.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = contentTint,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            color = contentTint,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

private fun formatPeekDuration(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val h = totalSec / 3600L
    val m = (totalSec % 3600L) / 60L
    val s = totalSec % 60L
    return if (h > 0) String.format("%d:%02d:%02d", h, m, s) else String.format("%d:%02d", m, s)
}
