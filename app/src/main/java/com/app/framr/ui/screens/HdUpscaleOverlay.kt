package com.app.framr.ui.screens

import android.Manifest
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.framr.data.AiSrModelManager
import com.app.framr.data.HdEngineMode
import com.app.framr.data.HdNotificationHelper
import com.app.framr.data.HdTaskStatus
import com.app.framr.data.HdTaskManager
import androidx.compose.runtime.collectAsState
import com.app.framr.data.HdOutputFormat
import com.app.framr.data.HdPreset
import com.app.framr.data.HdScale
import com.app.framr.data.HdUpscaleResult
import com.app.framr.data.HdUpscaler
import com.app.framr.data.MediaItem
import com.app.framr.data.reencodeToFormat
import com.app.framr.ui.components.GlassCircleButton
import com.app.framr.ui.components.LocalLiquidBackdrop
import com.app.framr.ui.components.bouncyClickable
import com.app.framr.ui.components.liquidGlass
import com.app.framr.ui.i18n.LocalStrings
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * ChatGPT / OpenAI-style Halftone Dot-Matrix Wave overlay (reference 308011.mp4).
 * Pure Compose Canvas (zero per-frame allocations, 120fps):
 * - Uniform halftone dot grid over dimmed photo preview.
 * - Dual organic Gaussian spotlight waves glide across the grid, smoothly growing dot radius
 *   (1.05.dp -> 4.1.dp) and brightening from dim slate-indigo to luminous periwinkle-white.
 */
@Composable
private fun AiDotMatrixWaveOverlay(
    progressPercent: Int,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "aiDotMatrixWave")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "aiDotPhase"
    )
    val dimColor = Color(0xFF5A688A)
    val midColor = Color(0xFF96AEFF)
    val peakColor = Color(0xFFEAF0FF)

    Box(modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (w <= 1f || h <= 1f) return@Canvas

            // Dark translucent veil so the halftone dot matrix pops crisply over the photo
            drawRect(color = Color.Black.copy(alpha = 0.58f))

            val spacing = 13.dp.toPx().coerceAtLeast(18f)
            val minR = 1.05.dp.toPx()
            val maxR = 4.15.dp.toPx()

            val cols = (w / spacing).toInt().coerceAtLeast(1)
            val rows = (h / spacing).toInt().coerceAtLeast(1)
            val startX = (w - (cols - 1) * spacing) * 0.5f
            val startY = (h - (rows - 1) * spacing) * 0.5f

            // Two smooth orbiting Gaussian spotlight waves (organic Lissajous sweep)
            val t = phase.toDouble()
            val cx1 = 0.50f + 0.34f * cos(t).toFloat()
            val cy1 = 0.50f + 0.30f * sin(t * 1.0 + 0.6).toFloat()
            val cx2 = 0.50f - 0.28f * sin(t * 1.0).toFloat()
            val cy2 = 0.50f + 0.26f * cos(t * 1.0 + 1.1).toFloat()

            val invW = 1f / w
            val invH = 1f / h

            for (r in 0 until rows) {
                val y = startY + r * spacing
                val ny = y * invH
                val dy1 = ny - cy1
                val dy2 = ny - cy2
                val dy1Sq = dy1 * dy1
                val dy2Sq = dy2 * dy2
                for (c in 0 until cols) {
                    val x = startX + c * spacing
                    val nx = x * invW
                    val dx1 = nx - cx1
                    val dx2 = nx - cx2
                    val d1Sq = dx1 * dx1 + dy1Sq
                    val d2Sq = dx2 * dx2 + dy2Sq

                    val w1 = exp((-d1Sq / 0.115f).toDouble()).toFloat()
                    val w2 = 0.58f * exp((-d2Sq / 0.145f).toDouble()).toFloat()
                    val intensity = (w1 + w2).coerceIn(0f, 1f)
                    val shaped = intensity * intensity * (3f - 2f * intensity) // smoothstep

                    val radius = minR + (maxR - minR) * shaped
                    val alpha = 0.18f + 0.80f * shaped
                    val dotColor = when {
                        shaped < 0.5f -> androidx.compose.ui.graphics.lerp(dimColor, midColor, shaped * 2f)
                        else -> androidx.compose.ui.graphics.lerp(midColor, peakColor, (shaped - 0.5f) * 2f)
                    }.copy(alpha = alpha)

                    if (shaped > 0.62f) {
                        drawCircle(
                            color = midColor.copy(alpha = (shaped - 0.62f) * 0.42f),
                            radius = radius * 1.65f,
                            center = Offset(x, y)
                        )
                    }
                    drawCircle(
                        color = dotColor,
                        radius = radius,
                        center = Offset(x, y)
                    )
                }
            }
        }

        // Sleek bottom-right percentage pill matching 308011.mp4 ("40%" -> "91%")
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(14.dp)
                .clip(CircleShape)
                .background(Color(0xFF28282E).copy(alpha = 0.88f))
                .border(0.6.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                .padding(horizontal = 14.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "${progressPercent.coerceIn(0, 100)}%",
                color = Color.White,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

/**
 * Modern AI-style loading indicator (pure Canvas, zero lag):
 * - Rotating luminous orbital sweep ring + gently breathing 4-point AI sparkle star in the center.
 * - Compact mode (`showStar = false`) renders a sleek sweeping arc for buttons.
 */
@Composable
private fun ModernAiLoader(
    modifier: Modifier = Modifier,
    size: Dp = 46.dp,
    color: Color = Color.White,
    showStar: Boolean = true
) {
    val transition = rememberInfiniteTransition(label = "modernAiLoader")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "aiRingAngle"
    )
    val pulse by transition.animateFloat(
        initialValue = 0.84f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "aiStarPulse"
    )
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f
        val minDim = this.size.minDimension
        val strokeW = (minDim * if (showStar) 0.068f else 0.12f).coerceAtLeast(2f)
        val ringPad = strokeW * 1.1f

        // Subtle frosted track ring
        drawCircle(
            color = color.copy(alpha = 0.18f),
            radius = (minDim / 2f) - ringPad,
            center = Offset(cx, cy),
            style = Stroke(width = strokeW)
        )

        // Luminous rotating sweep arc
        rotate(degrees = angle, pivot = Offset(cx, cy)) {
            drawArc(
                brush = Brush.sweepGradient(
                    0.0f to Color.Transparent,
                    0.55f to color.copy(alpha = 0.25f),
                    0.88f to color.copy(alpha = 0.95f),
                    1.0f to color
                ),
                startAngle = 0f,
                sweepAngle = 290f,
                useCenter = false,
                topLeft = Offset(ringPad, ringPad),
                size = androidx.compose.ui.geometry.Size(w - ringPad * 2f, h - ringPad * 2f),
                style = Stroke(width = strokeW, cap = StrokeCap.Round)
            )
        }

        if (showStar) {
            // Soft central halo + crisp breathing 4-point AI sparkle star
            val r = minDim * 0.24f * pulse
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(color.copy(alpha = 0.36f), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = r * 1.55f
                ),
                radius = r * 1.55f,
                center = Offset(cx, cy)
            )
            val star = Path().apply {
                moveTo(cx, cy - r)
                quadraticTo(cx, cy, cx + r, cy)
                quadraticTo(cx, cy, cx, cy + r)
                quadraticTo(cx, cy, cx - r, cy)
                quadraticTo(cx, cy, cx, cy - r)
                close()
            }
            rotate(degrees = -angle * 0.25f, pivot = Offset(cx, cy)) {
                drawPath(path = star, color = color.copy(alpha = 0.96f))
            }
        }
    }
}

@Composable
fun HdUpscaleOverlay(
    item: MediaItem,
    liquidGlassEnabled: Boolean,
    reduceDynamicBlur: Boolean,
    onDismiss: () -> Unit,
    onSaved: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val strings = LocalStrings.current
    val isEnglish = strings.setAsWallpaper == "Set as Wallpaper"

    val initialEngine = remember { HdEngineMode.AI_FAST }

    var selectedEngine by remember { mutableStateOf(initialEngine) }
    var selectedScale by remember { mutableStateOf(HdScale.X2) }
    var selectedPreset by remember { mutableStateOf(HdPreset.BALANCED) }
    var selectedFormat by remember { mutableStateOf(HdOutputFormat.JPEG_HQ) }

    val modelDownload by HdTaskManager.modelDownloadState.collectAsState()
    val downloadTrigger = modelDownload.completedVersion
    val isDownloadingModel = modelDownload.isDownloading
    val downloadPercent = modelDownload.percent

    LaunchedEffect(modelDownload.failed) {
        if (modelDownload.failed) {
            Toast.makeText(
                context,
                if (isEnglish) "Download failed. Check internet connection."
                else "Gagal mengunduh model AI. Cek koneksi internet.",
                Toast.LENGTH_SHORT
            ).show()
            HdTaskManager.clearModelDownloadError()
        }
    }

    val hdTask by HdTaskManager.state.collectAsState()
    val isThisItemRunning = hdTask.status == HdTaskStatus.RUNNING && hdTask.itemUri == item.uri.toString()
    val isAnyTaskRunning = hdTask.status == HdTaskStatus.RUNNING

    val sessionCache = remember(item.uri) { mutableMapOf<String, HdUpscaleResult>() }
    var sourcePreviewBitmap by remember(item.uri) { mutableStateOf<Bitmap?>(null) }
    var result by remember { mutableStateOf<HdUpscaleResult?>(null) }
    val isProcessing = isThisItemRunning
    val progressPercent = if (isThisItemRunning) hdTask.percent else 0
    val progressLabel = if (isThisItemRunning) hdTask.statusText else ""
    var isSaving by remember { mutableStateOf(false) }
    var splitFraction by remember { mutableFloatStateOf(0.5f) }
    var isZoomedIn by remember { mutableStateOf(false) }

    // Sync completed result from app-scoped HdTaskManager if this photo just finished in background
    LaunchedEffect(hdTask.status, hdTask.result, item.uri) {
        if (hdTask.status == HdTaskStatus.COMPLETED && hdTask.itemUri == item.uri.toString()) {
            val doneRes = hdTask.result ?: return@LaunchedEffect
            val key = "${selectedEngine.name}_${selectedScale.name}_${selectedPreset.name}_${selectedFormat.name}"
            sessionCache[key] = doneRes
            result = doneRes
        }
    }

    val isControlsLocked = isProcessing || isDownloadingModel || isSaving

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* Permission result handled safely inside HdNotificationHelper */ }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !HdNotificationHelper.hasPermission(context)) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val activeAiModel = selectedEngine.aiModel
    val needsModelDownload = remember(selectedEngine, downloadTrigger) {
        activeAiModel != null && !AiSrModelManager.isDownloaded(context, activeAiModel)
    }

    // Load fast preview of source photo immediately so user sees the crisp original photo while choosing mode & scale
    LaunchedEffect(item.uri) {
        sourcePreviewBitmap = withContext(Dispatchers.IO) {
            try {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(item.uri)?.use {
                    BitmapFactory.decodeStream(it, null, bounds)
                }
                val maxDim = maxOf(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
                var sample = 1
                while (maxDim / sample > 1080) sample *= 2
                val opts = BitmapFactory.Options().apply {
                    inSampleSize = sample
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                context.contentResolver.openInputStream(item.uri)?.use {
                    BitmapFactory.decodeStream(it, null, opts)
                }
            } catch (_: Throwable) {
                null
            }
        }
    }

    // Sync cached result when user changes engine/scale/format while NOT processing (never auto-runs AI!)
    LaunchedEffect(selectedEngine, selectedScale, selectedPreset, selectedFormat) {
        if (isProcessing) return@LaunchedEffect
        val exactKey = "${selectedEngine.name}_${selectedScale.name}_${selectedPreset.name}_${selectedFormat.name}"
        val cachedExact = sessionCache[exactKey]
        if (cachedExact != null) {
            result = cachedExact
            return@LaunchedEffect
        }
        val altFormat = selectedFormat.next()
        val altKey = "${selectedEngine.name}_${selectedScale.name}_${selectedPreset.name}_${altFormat.name}"
        val cachedAlt = sessionCache[altKey]
        if (cachedAlt != null) {
            val converted = withContext(Dispatchers.Default) {
                cachedAlt.reencodeToFormat(selectedFormat)
            }
            sessionCache[exactKey] = converted
            result = converted
            return@LaunchedEffect
        }
        // Selected combo hasn't been processed yet — wait for user to tap "Proses HD"
        result = null
    }



    val previewZoom by animateFloatAsState(
        targetValue = if (isZoomedIn) 2.35f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "hdPreviewZoom"
    )

    BackHandler(enabled = true) {
        if (!isDownloadingModel && !isSaving) {
            if (isProcessing) {
                Toast.makeText(
                    context,
                    if (isEnglish) "HD processing continues in background (check Settings)"
                    else "Proses HD tetap berjalan di latar belakang (cek di Setelan)",
                    Toast.LENGTH_SHORT
                ).show()
            }
            onDismiss()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            // Do NOT cancel HdTaskManager here — allow background HD task to continue cleanly!
            sessionCache.clear()
        }
    }

    val hdBackdrop = rememberLayerBackdrop()
    val hdHazeState = remember { HazeState() }

    CompositionLocalProvider(LocalLiquidBackdrop provides hdBackdrop) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF07080A))
        ) {
            val latestCanCompare by rememberUpdatedState(!isProcessing && result != null)

            // Layer 1: Preview Stage (Clear Original -> Before/After Slider with live state — never freezes!)
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .layerBackdrop(hdBackdrop)
                    .hazeSource(hdHazeState)
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onDoubleTap = {
                                if (latestCanCompare) {
                                    isZoomedIn = !isZoomedIn
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            }
                        )
                    }
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures { change, dragAmount ->
                            if (!latestCanCompare) return@detectHorizontalDragGestures
                            change.consume()
                            val widthPx = size.width.toFloat().coerceAtLeast(1f)
                            val prev = splitFraction
                            val next = (prev + dragAmount / widthPx).coerceIn(0.04f, 0.96f)
                            if ((prev < 0.5f && next >= 0.5f) || (prev > 0.5f && next <= 0.5f)) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            splitFraction = next
                        }
                    }
            ) {
                val boxW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
                val boxH = constraints.maxHeight.toFloat().coerceAtLeast(1f)
                val density = LocalDensity.current

                val currentResult = result

                if (isProcessing || currentResult == null) {
                    val stageBitmap = currentResult?.enhancedPreview ?: sourcePreviewBitmap

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = 86.dp, bottom = 264.dp, start = 14.dp, end = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (stageBitmap != null) {
                            val stageImg = remember(stageBitmap) { stageBitmap.asImageBitmap() }
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(22.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    bitmap = stageImg,
                                    contentDescription = "AI HD Preview",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize()
                                )

                                // Lightweight pure-white scan shimmer ONLY during actual HD processing (NEVER during AI model download!)
                                AnimatedVisibility(
                                    visible = isProcessing,
                                    enter = fadeIn(tween(220)),
                                    exit = fadeOut(tween(300)),
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    AiDotMatrixWaveOverlay(
                                        progressPercent = progressPercent,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // Pure 120fps Interactive Before / After Comparison Stage
                    val origImage = remember(currentResult.originalPreview) {
                        currentResult.originalPreview.asImageBitmap()
                    }
                    val enhImage = remember(currentResult.enhancedPreview) {
                        currentResult.enhancedPreview.asImageBitmap()
                    }

                    Image(
                        bitmap = enhImage,
                        contentDescription = "HD Enhanced",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = 86.dp, bottom = 264.dp, start = 14.dp, end = 14.dp)
                            .graphicsLayer {
                                scaleX = previewZoom
                                scaleY = previewZoom
                            }
                    )

                    Image(
                        bitmap = origImage,
                        contentDescription = "Original",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = 86.dp, bottom = 264.dp, start = 14.dp, end = 14.dp)
                            .drawWithContent {
                                val splitX = size.width * splitFraction
                                clipRect(left = 0f, top = 0f, right = splitX, bottom = size.height) {
                                    this@drawWithContent.drawContent()
                                }
                            }
                            .graphicsLayer {
                                scaleX = previewZoom
                                scaleY = previewZoom
                            }
                    )

                    val lineX = (boxW * splitFraction).roundToInt()
                    val handleCenterY = ((boxH - with(density) { 178.dp.toPx() }) * 0.5f).roundToInt()

                    Box(
                        modifier = Modifier
                            .offset { IntOffset(lineX - 1, 0) }
                            .width(2.dp)
                            .fillMaxHeight()
                            .padding(top = 96.dp, bottom = 272.dp)
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.White.copy(alpha = 0.25f),
                                        Color.White.copy(alpha = 0.95f),
                                        Color.White.copy(alpha = 0.25f)
                                    )
                                )
                            )
                    )

                    val handlePx = with(density) { 40.dp.roundToPx() }
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(lineX - handlePx / 2, handleCenterY - handlePx / 2) }
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.55f))
                            .border(1.2.dp, Color.White.copy(alpha = 0.85f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CompareArrows,
                            contentDescription = "Compare",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(top = 74.dp, start = 18.dp, end = 18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.52f))
                                .border(0.6.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                                .padding(horizontal = 11.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = if (isEnglish) "Original" else "Asli",
                                color = Color.White.copy(alpha = 0.88f),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color(0xFF0A84FF).copy(alpha = 0.86f))
                                .border(0.6.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                                .padding(horizontal = 11.dp, vertical = 4.dp)
                        ) {
                            val badgeEngine = if (selectedEngine.aiModel != null) "AI " else ""
                            Text(
                                text = "${badgeEngine}HD ${selectedScale.factor}×" + if (isZoomedIn) " · 2.3×" else "",
                                color = Color.White,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Layer 2: Top Liquid Glass Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(modifier = Modifier.alpha(if (isDownloadingModel || isSaving) 0.45f else 1f)) {
                    GlassCircleButton(
                        icon = Icons.Rounded.Close,
                        contentDescription = if (isEnglish) "Close" else "Tutup",
                        hazeState = hdHazeState,
                        liquidGlassEnabled = liquidGlassEnabled,
                        reduceDynamicBlur = reduceDynamicBlur,
                        size = 44.dp,
                        iconSize = 22.dp,
                        darkOverride = true,
                        onClick = {
                            if (!isDownloadingModel && !isSaving) {
                                if (isProcessing) {
                                    Toast.makeText(
                                        context,
                                        if (isEnglish) "HD processing continues in background (check Settings)"
                                        else "Proses HD tetap berjalan di latar belakang (cek di Setelan)",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                                onDismiss()
                            }
                        }
                    )
                }

                Row(
                    modifier = Modifier
                        .liquidGlass(
                            hazeState = hdHazeState,
                            liquidGlassEnabled = liquidGlassEnabled,
                            reduceDynamicBlur = reduceDynamicBlur,
                            shape = CircleShape,
                            darkOverride = true
                        )
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = Color(0xFF64D2FF),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = strings.enhanceHd,
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Box(
                    modifier = Modifier
                        .alpha(if (isControlsLocked) 0.45f else 1f)
                        .liquidGlass(
                            hazeState = hdHazeState,
                            liquidGlassEnabled = liquidGlassEnabled,
                            reduceDynamicBlur = reduceDynamicBlur,
                            shape = CircleShape,
                            darkOverride = true
                        )
                        .bouncyClickable(pressedScale = if (isControlsLocked) 1f else 0.92f) {
                            if (isControlsLocked) return@bouncyClickable
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            selectedFormat = selectedFormat.next()
                        }
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = selectedFormat.label,
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Layer 3: Bottom iOS 27 Liquid Glass Control Panel
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .liquidGlass(
                        hazeState = hdHazeState,
                        liquidGlassEnabled = liquidGlassEnabled,
                        reduceDynamicBlur = reduceDynamicBlur,
                        shape = RoundedCornerShape(28.dp),
                        darkOverride = true,
                        elevatedPopover = true
                    )
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                val stats = result
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (stats != null && !isProcessing) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${stats.originalWidth}×${stats.originalHeight} · ${HdUpscaler.formatFileSize(stats.originalBytes)}",
                                color = Color.White.copy(alpha = 0.65f),
                                fontSize = 11.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "→ ${stats.outputWidth}×${stats.outputHeight} · ${HdUpscaler.formatFileSize(stats.outputBytes)}",
                                color = Color(0xFF30D158),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = if (isEnglish) "2× tap zoom" else "2× ketuk zoom",
                            color = Color.White.copy(alpha = 0.45f),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    } else if (needsModelDownload && activeAiModel != null) {
                        Text(
                            text = if (isEnglish) {
                                "Real-ESRGAN (${activeAiModel.sizeLabel}) downloads once, then works 100% offline."
                            } else {
                                "Model Real-ESRGAN (${activeAiModel.sizeLabel}) diunduh 1× lalu jalan 100% offline."
                            },
                            color = Color.White.copy(alpha = 0.80f),
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )
                    } else if (isProcessing) {
                        Text(
                            text = if (isEnglish) "Processing locked until complete…" else "Sedang memproses HD, kontrol dikunci…",
                            color = Color(0xFF64D2FF),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    } else {
                        Text(
                            text = if (isEnglish) {
                                "Choose mode & scale (2×/4×), then tap Process HD."
                            } else {
                                "Pilih mode & skala (2×/4×), lalu ketuk Proses HD."
                            },
                            color = Color.White.copy(alpha = 0.78f),
                            fontSize = 12.sp
                        )
                    }
                }

                // Engine Selector: AI HD | Instan (LOCKED while processing/downloading/saving)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    HdEngineMode.entries.forEach { eng ->
                        val active = selectedEngine == eng
                        val downloaded = eng.aiModel == null || AiSrModelManager.isDownloaded(context, eng.aiModel)
                        val label = (if (isEnglish) eng.labelEn else eng.labelId) +
                            if (!downloaded && eng.aiModel != null) " · ${eng.aiModel.sizeLabel}" else ""
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .alpha(if (isControlsLocked && !active) 0.40f else 1f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (active) Color(0xFF0A84FF) else Color.White.copy(alpha = 0.11f)
                                )
                                .bouncyClickable(pressedScale = if (isControlsLocked) 1f else 0.94f) {
                                    if (!isControlsLocked && selectedEngine != eng) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        selectedEngine = eng
                                    }
                                }
                                .padding(vertical = 8.dp, horizontal = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                color = Color.White,
                                fontSize = 11.5.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Scale selector: 2x HD vs 4x Ultra HD (LOCKED while processing/downloading/saving)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HdScale.entries.forEach { sc ->
                        val active = selectedScale == sc
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .alpha(if (isControlsLocked && !active) 0.40f else 1f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (active) Color.White else Color.White.copy(alpha = 0.11f)
                                )
                                .bouncyClickable(pressedScale = if (isControlsLocked) 1f else 0.94f) {
                                    if (!isControlsLocked && selectedScale != sc) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        selectedScale = sc
                                    }
                                }
                                .padding(vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = sc.label,
                                color = if (active) Color.Black else Color.White,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                // Primary CTA: Download Model -> Process HD -> Processing (Locked) -> Save HD Copy
                if (needsModelDownload && activeAiModel != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(CircleShape)
                            .background(if (!isDownloadingModel) Color(0xFF0A84FF) else Color(0xFF0A84FF).copy(alpha = 0.45f))
                            .bouncyClickable(pressedScale = if (isDownloadingModel) 1f else 0.97f) {
                                if (isDownloadingModel) return@bouncyClickable
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                HdTaskManager.startModelDownload(context, activeAiModel, isEnglish)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudDownload,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(19.dp)
                            )
                            Text(
                                text = if (isDownloadingModel) {
                                    if (isEnglish) "Downloading ($downloadPercent%)…" else "Mengunduh ($downloadPercent%)…"
                                } else {
                                    if (isEnglish) "Download AI Model (${activeAiModel.sizeLabel})"
                                    else "Unduh Model AI (${activeAiModel.sizeLabel})"
                                },
                                color = Color.White,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                } else if (isProcessing) {
                    // Processing status pill + explicit "Batal" (Cancel) button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF0A84FF).copy(alpha = 0.35f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(9.dp)
                            ) {
                                ModernAiLoader(
                                    size = 18.dp,
                                    color = Color.White,
                                    showStar = false
                                )
                                Text(
                                    text = if (progressPercent > 0) {
                                        if (isEnglish) "Processing ($progressPercent%)…" else "Memproses ($progressPercent%)…"
                                    } else {
                                        if (isEnglish) "Processing…" else "Memproses…"
                                    },
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .height(48.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFFF453A).copy(alpha = 0.88f))
                                .bouncyClickable(pressedScale = 0.94f) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    HdTaskManager.cancelTask(context, isEnglish)
                                    Toast.makeText(
                                        context,
                                        if (isEnglish) "HD processing cancelled" else "Proses HD dibatalkan",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                                .padding(horizontal = 20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isEnglish) "Cancel" else "Batal",
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                } else if (result == null) {
                    // Explicit "Proses HD" CTA — starts app-scoped HdTaskManager only when user taps!
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color(0xFF0A84FF),
                                        Color(0xFF5E5CE6)
                                    )
                                )
                            )
                            .bouncyClickable(pressedScale = 0.97f) {
                                if (isControlsLocked) return@bouncyClickable
                                if (isAnyTaskRunning) {
                                    Toast.makeText(
                                        context,
                                        if (isEnglish) "Another HD task is running (check Settings)"
                                        else "Proses HD lain sedang berjalan (cek di Setelan)",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    return@bouncyClickable
                                }
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                HdTaskManager.startTask(
                                    context = context,
                                    item = item,
                                    scale = selectedScale,
                                    preset = selectedPreset,
                                    format = selectedFormat,
                                    engineMode = selectedEngine,
                                    previewThumb = sourcePreviewBitmap,
                                    isEnglish = isEnglish,
                                    onFailed = {
                                        scope.launch(Dispatchers.Main) {
                                            Toast.makeText(
                                                context,
                                                if (isEnglish) "AI failed, please try Instant mode"
                                                else "AI gagal, silakan coba mode Instan",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(19.dp)
                            )
                            Text(
                                text = if (isEnglish) "Process HD (${selectedScale.factor}×)" else "Proses HD (${selectedScale.factor}×)",
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                } else {
                    // Result ready -> Save HD Copy
                    val canSave = !isSaving && result != null
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(CircleShape)
                            .background(
                                if (canSave) Color.White else Color.White.copy(alpha = 0.25f)
                            )
                            .bouncyClickable(pressedScale = if (canSave) 0.97f else 1f) {
                                val toSave = result ?: return@bouncyClickable
                                if (!canSave) return@bouncyClickable
                                isSaving = true
                                scope.launch {
                                    val savedUri = HdUpscaler.saveToGallery(context, item, toSave)
                                    isSaving = false
                                    if (savedUri != null) {
                                        HdTaskManager.markSaved(context, isEnglish)
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        Toast.makeText(
                                            context,
                                            if (isEnglish) "Saved HD copy to Pictures/Framr HD"
                                            else "Salinan HD tersimpan di Pictures/Framr HD",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                        onSaved()
                                        onDismiss()
                                    } else {
                                        Toast.makeText(
                                            context,
                                            if (isEnglish) "Failed to save HD photo"
                                            else "Gagal menyimpan foto HD",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSaving) {
                            ModernAiLoader(
                                size = 20.dp,
                                color = Color.Black,
                                showStar = false
                            )
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = if (canSave) Color.Black else Color.Black.copy(alpha = 0.45f),
                                    modifier = Modifier.size(19.dp)
                                )
                                Text(
                                    text = if (isEnglish) "Save HD Copy" else "Simpan Salinan HD",
                                    color = if (canSave) Color.Black else Color.Black.copy(alpha = 0.45f),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
