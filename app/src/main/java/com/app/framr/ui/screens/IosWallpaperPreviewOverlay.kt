package com.app.framr.ui.screens
import com.app.framr.ui.components.IosIcons

import android.app.WallpaperManager
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.core.graphics.drawable.toBitmap
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.app.framr.data.AppLanguage
import com.app.framr.data.MediaItem
import com.app.framr.ui.components.liquidElasticInteractive
import com.app.framr.ui.components.liquidGlass
import com.app.framr.ui.i18n.LocalStrings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private val WallpaperIosBlue = Color(0xFF0A84FF)

/**
 * Authentic 120fps Apple iOS 26 / iOS 27 Lock Screen Wallpaper Preview & Apply Overlay:
 * - GPU-only pinch-to-zoom & pan inside graphicsLayer (zero recomposition while dragging)
 * - Real-time iOS Lock Screen date + large bold translucent clock framing preview
 * - Compact Liquid Glass target segmented pill (Keduanya · Layar Kunci · Layar Utama)
 * - Smooth iOS zoom-out settle animation on apply + WYSIWYG cropped Bitmap on Dispatchers.IO
 * - Sleek floating Liquid Glass confirmation HUD pill (replaces raw Android Toast)
 */
@Composable
fun IosWallpaperPreviewOverlay(
    visible: Boolean,
    item: MediaItem?,
    liquidGlassEnabled: Boolean,
    reduceDynamicBlur: Boolean,
    onApplied: (success: Boolean, targetLabel: String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val strings = LocalStrings.current
    val isId = strings.language == AppLanguage.INDONESIAN

    // 0 = Both, 1 = Lock Screen, 2 = Home Screen
    var selectedTarget by remember(visible) { mutableIntStateOf(0) }
    var scale by remember(visible, item?.path) { mutableFloatStateOf(1f) }
    var offsetX by remember(visible, item?.path) { mutableFloatStateOf(0f) }
    var offsetY by remember(visible, item?.path) { mutableFloatStateOf(0f) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var hasInteracted by remember(visible) { mutableStateOf(false) }
    var isApplying by remember(visible) { mutableStateOf(false) }

    val settleScale = remember { Animatable(1f) }
    LaunchedEffect(visible) {
        if (visible) {
            settleScale.snapTo(1f)
        }
    }

    val hintAlpha by animateFloatAsState(
        targetValue = if (hasInteracted || isApplying) 0f else 0.78f,
        animationSpec = tween(220),
        label = "wallpaperHintAlpha"
    )
    val homePreviewProgress by animateFloatAsState(
        targetValue = if (selectedTarget == 2) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.84f, stiffness = 280f),
        label = "homeScreenPreviewMorph"
    )
    var homeApps by remember { mutableStateOf(HomePreviewAppCache.cachedApps) }
    LaunchedEffect(visible) {
        if (visible && homeApps.isEmpty()) {
            homeApps = HomePreviewAppCache.loadInstalledLauncherApps(context)
        }
    }

    val nowDate = remember(visible, isId) {
        val locale = if (isId) Locale("id", "ID") else Locale.US
        SimpleDateFormat(if (isId) "EEEE, d MMMM" else "EEEE, MMMM d", locale).format(Date())
    }
    val nowTime = remember(visible) {
        SimpleDateFormat("HH:mm", Locale.US).format(Date())
    }

    BackHandler(enabled = visible && !isApplying) {
        onDismiss()
    }

    AnimatedVisibility(
        visible = visible && item != null,
        enter = fadeIn(tween(180)) + scaleIn(
            initialScale = 0.96f,
            animationSpec = spring(dampingRatio = 0.88f, stiffness = Spring.StiffnessMediumLow)
        ),
        exit = fadeOut(tween(160)) + scaleOut(
            targetScale = 0.94f,
            animationSpec = tween(160)
        )
    ) {
        val currentItem = item ?: return@AnimatedVisibility

        val targetOptions = remember(isId) {
            listOf(
                Triple(0, if (isId) "Keduanya" else "Both", WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK),
                Triple(1, if (isId) "Layar Kunci" else "Lock", WallpaperManager.FLAG_LOCK),
                Triple(2, if (isId) "Utama" else "Home", WallpaperManager.FLAG_SYSTEM)
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .onSizeChanged { containerSize = it }
                .graphicsLayer {
                    scaleX = settleScale.value
                    scaleY = settleScale.value
                }
        ) {
            // 1. Fullscreen GPU-accelerated Pinch & Pan Preview Image
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(currentItem.uri)
                    .crossfade(120)
                    .build(),
                contentDescription = currentItem.displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(currentItem.path) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            if (isApplying) return@detectTransformGestures
                            if (!hasInteracted) hasInteracted = true
                            val newScale = (scale * zoom).coerceIn(1f, 3.2f)
                            val maxOffsetX = (containerSize.width * (newScale - 1f)) * 0.5f
                            val maxOffsetY = (containerSize.height * (newScale - 1f)) * 0.5f
                            scale = newScale
                            offsetX = (offsetX + pan.x).coerceIn(-maxOffsetX, maxOffsetX)
                            offsetY = (offsetY + pan.y).coerceIn(-maxOffsetY, maxOffsetY)
                        }
                    }
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = offsetX
                        translationY = offsetY
                    }
            )

            // Subtle top & bottom gradient scrim so clock & controls stay crisp on bright photos
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Black.copy(alpha = 0.36f),
                                Color.Transparent
                            )
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.46f)
                            )
                        )
                    )
            )

            // 2A. Authentic iOS 26/27 Lock Screen Date & Large Clock Preview (fades out cleanly on Home Screen mode)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(top = 68.dp)
                    .graphicsLayer {
                        val lockAlpha = (1f - homePreviewProgress * 1.4f).coerceIn(0f, 1f)
                        alpha = lockAlpha
                        scaleX = 1f - homePreviewProgress * 0.06f
                        scaleY = 1f - homePreviewProgress * 0.06f
                    },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = nowDate,
                    style = TextStyle(
                        color = Color.White.copy(alpha = 0.92f),
                        fontSize = 19.sp,
                        fontWeight = FontWeight.SemiBold,
                        shadow = Shadow(
                            color = Color.Black.copy(alpha = 0.35f),
                            offset = Offset(0f, 2f),
                            blurRadius = 8f
                        )
                    )
                )
                Text(
                    text = nowTime,
                    style = TextStyle(
                        color = Color.White.copy(alpha = 0.90f),
                        fontSize = 86.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-2.5).sp,
                        lineHeight = 90.sp,
                        shadow = Shadow(
                            color = Color.Black.copy(alpha = 0.28f),
                            offset = Offset(0f, 4f),
                            blurRadius = 16f
                        )
                    )
                )
            }

            // 2B. Live Home Screen Preview (user's real installed apps + frosted date widget + dock when "Utama" is active)
            if (homePreviewProgress > 0.01f) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .padding(top = 74.dp, start = 22.dp, end = 22.dp, bottom = 148.dp)
                        .graphicsLayer {
                            alpha = homePreviewProgress
                            scaleX = 0.94f + 0.06f * homePreviewProgress
                            scaleY = 0.94f + 0.06f * homePreviewProgress
                        },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Compact frosted Home Screen Date & Clock widget
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .background(Color.Black.copy(alpha = 0.26f))
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = nowDate,
                                color = Color.White.copy(alpha = 0.92f),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (isId) "Layar Utama" else "Home Screen",
                                color = Color.White.copy(alpha = 0.68f),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Text(
                            text = nowTime,
                            color = Color.White,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-1.0).sp
                        )
                    }

                    Spacer(Modifier.height(22.dp))

                    // 2 rows x 4 columns of the user's real installed phone app icons
                    val gridApps = homeApps.take(8)
                    val dockApps = if (homeApps.size >= 12) homeApps.subList(8, 12) else homeApps.take(4)

                    gridApps.chunked(4).forEach { rowApps ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            rowApps.forEach { appItem ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.width(68.dp)
                                ) {
                                    Image(
                                        bitmap = appItem.icon,
                                        contentDescription = appItem.label,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(54.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                    )
                                    Spacer(Modifier.height(5.dp))
                                    Text(
                                        text = appItem.label,
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center,
                                        style = TextStyle(
                                            shadow = Shadow(
                                                color = Color.Black.copy(alpha = 0.55f),
                                                offset = Offset(0f, 1f),
                                                blurRadius = 4f
                                            )
                                        )
                                    )
                                }
                            }
                            repeat(4 - rowApps.size) {
                                Spacer(Modifier.width(68.dp))
                            }
                        }
                    }

                    Spacer(Modifier.weight(1f))

                    // Frosted floating Home Screen 4-icon dock
                    if (dockApps.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(28.dp))
                                .background(Color.White.copy(alpha = 0.18f))
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            dockApps.forEach { appItem ->
                                Image(
                                    bitmap = appItem.icon,
                                    contentDescription = appItem.label,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(RoundedCornerShape(13.dp))
                                )
                            }
                        }
                    }
                }
            }

            // 3. Top iOS 26/27 Action Bar: Cancel (Liquid Glass) + Add/Apply (iOS Blue)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 10.dp)
                    .align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Liquid Glass "Batal" pill
                Box(
                    modifier = Modifier
                        .liquidElasticInteractive(
                            maxDragDp = 7.dp,
                            onClick = {
                                if (!isApplying) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onDismiss()
                                }
                            }
                        )
                        .shadow(
                            elevation = 8.dp,
                            shape = CircleShape,
                            ambientColor = Color.Black.copy(alpha = 0.34f),
                            spotColor = Color.Black.copy(alpha = 0.36f)
                        )
                        .liquidGlass(
                            hazeState = null,
                            shape = CircleShape,
                            liquidGlassEnabled = liquidGlassEnabled,
                            reduceDynamicBlur = reduceDynamicBlur,
                            darkOverride = true
                        )
                        .padding(horizontal = 16.dp, vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isId) "Batal" else "Cancel",
                        color = Color.White,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                // iOS Blue "Pasang" / "Tambah" pill with tiny inline spinner only while applying
                Box(
                    modifier = Modifier
                        .liquidElasticInteractive(
                            maxDragDp = 7.dp,
                            onClick = {
                                if (isApplying) return@liquidElasticInteractive
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                isApplying = true
                                val (_, chosenLabel, flag) = targetOptions[selectedTarget]
                                scope.launch {
                                    // Smooth subtle iOS settle pulse while applying on IO thread
                                    val applyJob = launch {
                                        val ok = applyCroppedWallpaper(
                                            context = context,
                                            imagePath = currentItem.path,
                                            flag = flag,
                                            scale = scale,
                                            offsetX = offsetX,
                                            offsetY = offsetY,
                                            viewportWidth = containerSize.width,
                                            viewportHeight = containerSize.height
                                        )
                                        settleScale.animateTo(
                                            0.93f,
                                            spring(dampingRatio = 0.85f, stiffness = 460f)
                                        )
                                        isApplying = false
                                        onApplied(ok, chosenLabel)
                                    }
                                    applyJob.join()
                                }
                            }
                        )
                        .shadow(
                            elevation = 10.dp,
                            shape = CircleShape,
                            ambientColor = WallpaperIosBlue.copy(alpha = 0.40f),
                            spotColor = WallpaperIosBlue.copy(alpha = 0.42f)
                        )
                        .clip(CircleShape)
                        .background(WallpaperIosBlue)
                        .padding(horizontal = 18.dp, vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (isApplying) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                    } else {
                        Text(
                            text = if (isId) "Pasang" else "Add",
                            color = Color.White,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // 4. Bottom Controls: Helper hint + Liquid Glass Target Segmented Pill + Lock Screen Orbs
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (isId) "Cubit untuk memperbesar & geser" else "Pinch to crop & drag",
                    color = Color.White.copy(alpha = hintAlpha),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(Modifier.height(12.dp))

                // Compact Liquid Glass Target Selector Capsule (Keduanya · Layar Kunci · Utama)
                Row(
                    modifier = Modifier
                        .shadow(
                            elevation = 10.dp,
                            shape = CircleShape,
                            ambientColor = Color.Black.copy(alpha = 0.36f),
                            spotColor = Color.Black.copy(alpha = 0.38f)
                        )
                        .liquidGlass(
                            hazeState = null,
                            shape = CircleShape,
                            liquidGlassEnabled = liquidGlassEnabled,
                            reduceDynamicBlur = reduceDynamicBlur,
                            darkOverride = true
                        )
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    targetOptions.forEach { (idx, label, _) ->
                        val active = selectedTarget == idx
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(
                                    if (active) Color.White.copy(alpha = 0.22f) else Color.Transparent
                                )
                                .clickable {
                                    if (!isApplying) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        selectedTarget = idx
                                    }
                                }
                                .padding(horizontal = 14.dp, vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                color = if (active) Color.White else Color.White.copy(alpha = 0.68f),
                                fontSize = 12.5.sp,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
                            )
                        }
                    }
                }

                Spacer(Modifier.height(18.dp))

                // Subtle iOS Lock Screen bottom orbs (hidden smoothly in Home Screen preview)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 36.dp)
                        .graphicsLayer {
                            alpha = (1f - homePreviewProgress * 1.4f).coerceIn(0f, 1f)
                        },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.34f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = IosIcons.FlashlightOn,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.72f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.34f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = IosIcons.CameraFill,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.72f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Sleek floating iOS 26/27 Liquid Glass HUD pill shown briefly after applying wallpaper
 * (replaces raw Android Toast).
 */
@Composable
fun IosLiquidHudToast(
    message: String?,
    liquidGlassEnabled: Boolean,
    reduceDynamicBlur: Boolean,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(message) {
        if (!message.isNullOrBlank()) {
            delay(1800L)
            onFinished()
        }
    }

    AnimatedVisibility(
        visible = !message.isNullOrBlank(),
        enter = fadeIn(tween(180)) + scaleIn(
            initialScale = 0.88f,
            animationSpec = spring(dampingRatio = 0.78f, stiffness = 460f)
        ),
        exit = fadeOut(tween(180)) + scaleOut(targetScale = 0.92f, animationSpec = tween(160)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .statusBarsPadding()
                .padding(top = 12.dp)
                .shadow(
                    elevation = 14.dp,
                    shape = CircleShape,
                    ambientColor = Color.Black.copy(alpha = 0.36f),
                    spotColor = Color.Black.copy(alpha = 0.38f)
                )
                .liquidGlass(
                    hazeState = null,
                    shape = CircleShape,
                    liquidGlassEnabled = liquidGlassEnabled,
                    reduceDynamicBlur = reduceDynamicBlur,
                    darkOverride = true
                )
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF34C759)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = IosIcons.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(13.dp)
                )
            }
            Text(
                text = message.orEmpty(),
                color = Color.White,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

private suspend fun applyCroppedWallpaper(
    context: Context,
    imagePath: String,
    flag: Int,
    scale: Float,
    offsetX: Float,
    offsetY: Float,
    viewportWidth: Int,
    viewportHeight: Int
): Boolean = withContext(Dispatchers.IO) {
    runCatching {
        val dm = context.resources.displayMetrics
        val targetW = dm.widthPixels.coerceAtLeast(1080)
        val targetH = dm.heightPixels.coerceAtLeast(1920)
        val vpW = if (viewportWidth > 0) viewportWidth.toFloat() else targetW.toFloat()
        val vpH = if (viewportHeight > 0) viewportHeight.toFloat() else targetH.toFloat()

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(imagePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching false

        var sample = 1
        while (bounds.outWidth / sample > 2800 || bounds.outHeight / sample > 2800) {
            sample *= 2
        }
        val decoded = BitmapFactory.decodeFile(
            imagePath,
            BitmapFactory.Options().apply { inSampleSize = sample }
        ) ?: return@runCatching false

        val exif = runCatching {
            ExifInterface(imagePath).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

        val rotMatrix = Matrix()
        when (exif) {
            ExifInterface.ORIENTATION_ROTATE_90 -> rotMatrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> rotMatrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> rotMatrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> rotMatrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> rotMatrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                rotMatrix.postRotate(90f)
                rotMatrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                rotMatrix.postRotate(270f)
                rotMatrix.postScale(-1f, 1f)
            }
        }

        val oriented = if (rotMatrix.isIdentity) {
            decoded
        } else {
            Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, rotMatrix, true).also {
                if (it !== decoded) decoded.recycle()
            }
        }

        // Compute exact WYSIWYG crop rect matching ContentScale.Crop + scale + offsetX/offsetY
        val bmpW = oriented.width.toFloat()
        val bmpH = oriented.height.toFloat()
        val baseFitScale = maxOf(vpW / bmpW, vpH / bmpH)
        val totalScale = baseFitScale * scale.coerceAtLeast(1f)

        val visibleBmpW = (vpW / totalScale).coerceIn(1f, bmpW)
        val visibleBmpH = (vpH / totalScale).coerceIn(1f, bmpH)
        val centerX = bmpW * 0.5f - (offsetX / totalScale)
        val centerY = bmpH * 0.5f - (offsetY / totalScale)

        val left = (centerX - visibleBmpW * 0.5f).coerceIn(0f, (bmpW - visibleBmpW).coerceAtLeast(0f)).roundToInt()
        val top = (centerY - visibleBmpH * 0.5f).coerceIn(0f, (bmpH - visibleBmpH).coerceAtLeast(0f)).roundToInt()
        val cropW = visibleBmpW.roundToInt().coerceIn(1, oriented.width - left)
        val cropH = visibleBmpH.roundToInt().coerceIn(1, oriented.height - top)

        val cropped = Bitmap.createBitmap(oriented, left, top, cropW, cropH)
        if (cropped !== oriented) oriented.recycle()

        try {
            WallpaperManager.getInstance(context).setBitmap(cropped, null, true, flag)
            true
        } finally {
            cropped.recycle()
        }
    }.getOrDefault(false)
}


private data class HomePreviewApp(
    val label: String,
    val icon: ImageBitmap
)

private object HomePreviewAppCache {
    @Volatile
    var cachedApps: List<HomePreviewApp> = emptyList()
        private set

    suspend fun loadInstalledLauncherApps(context: Context): List<HomePreviewApp> = withContext(Dispatchers.IO) {
        if (cachedApps.isNotEmpty()) return@withContext cachedApps
        val pm = context.packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolved = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(mainIntent, PackageManager.ResolveInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(mainIntent, 0)
            }
        }.getOrDefault(emptyList())

        val preferredOrder = listOf(
            "com.whatsapp", "com.instagram.android", "com.google.android.youtube", "org.telegram.messenger",
            "com.android.chrome", "com.zhiliaoapp.musically", "com.spotify.music", "com.app.framr",
            "com.google.android.gm", "com.google.android.apps.maps", "com.android.camera", "com.android.settings"
        )
        val sorted = resolved
            .distinctBy { it.activityInfo?.packageName }
            .sortedBy { ri ->
                val idx = preferredOrder.indexOf(ri.activityInfo?.packageName)
                if (idx >= 0) idx else 100
            }
            .take(12)

        val loaded = sorted.mapNotNull { ri ->
            runCatching {
                val label = ri.loadLabel(pm).toString().ifBlank { "App" }
                val bmp = ri.loadIcon(pm).toBitmap(width = 120, height = 120, config = Bitmap.Config.ARGB_8888)
                HomePreviewApp(label = label, icon = bmp.asImageBitmap())
            }.getOrNull()
        }
        cachedApps = loaded
        loaded
    }
}
