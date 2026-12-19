package com.app.framr.ui.screens

import android.Manifest
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.framr.data.AiSrModelManager
import com.app.framr.data.HdEngineMode
import com.app.framr.data.HdNotificationHelper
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
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Gemini-style Liquid Mesh-to-Image Reveal AGSL Shader (Android 13+ / API 33+):
 * - Flowing domain-warped FBM liquid mesh in Gemini's luminous aurora palette fills the photo during AI processing
 * - Smooth organic reveal wave (e: 0 -> 1) emerges the crisp HD image from inside the liquid mesh
 * - Luminous liquid light ribbon + subtle specular shimmer traces the spreading boundary
 * - Clips cleanly to source alpha so letterbox areas stay pure obsidian
 */
private const val GEMINI_LIQUID_MESH_AGSL = """
uniform shader image;
uniform float2 res;
uniform float t;
uniform float e;

float h(float2 q) {
    return fract(sin(dot(q, float2(127.1, 311.7))) * 43758.5453);
}

float n(float2 q) {
    float2 i = floor(q);
    float2 f = fract(q);
    f = f * f * (3.0 - 2.0 * f);
    return mix(
        mix(h(i), h(i + float2(1.0, 0.0)), f.x),
        mix(h(i + float2(0.0, 1.0)), h(i + float2(1.0, 1.0)), f.x),
        f.y
    );
}

float fbm(float2 q) {
    return 0.5 * n(q) + 0.25 * n(q * 2.03 + 3.1) + 0.125 * n(q * 4.1 + 7.7);
}

float2 warp(float2 u, float a) {
    return u + (float2(
        fbm(u * 3.0 + t * 0.34),
        fbm(u * 3.0 + float2(5.2, 1.3) - t * 0.28)
    ) - 0.5) * a;
}

float3 sampleImg(float2 u) {
    return float3(image.eval(clamp(u, float2(0.0), float2(1.0)) * res).rgb);
}

float3 softBlur(float2 u, float r) {
    float3 s = float3(0.0);
    for (int i = 0; i < 10; i++) {
        float ang = float(i) * 2.39996;
        float dist = sqrt((float(i) + 0.5) / 10.0) * r;
        s += sampleImg(u + float2(cos(ang), sin(ang)) * dist);
    }
    return s / 10.0;
}

float3 geminiAurora(float2 u) {
    float a = fbm(u * 2.1 + float2(t * 0.18, -t * 0.12));
    float b = fbm(u * 2.1 + a * 1.65 + float2(-t * 0.14, t * 0.20));
    float3 blue   = float3(0.22, 0.52, 1.00);
    float3 cyan   = float3(0.24, 0.80, 0.99);
    float3 violet = float3(0.58, 0.36, 0.98);
    float3 rose   = float3(0.95, 0.36, 0.64);
    float3 glow   = float3(0.99, 0.78, 0.42);
    float3 c = mix(blue, violet, smoothstep(0.20, 0.65, b));
    c = mix(c, cyan, smoothstep(0.18, 0.58, (1.0 - a) * b * 1.6));
    c = mix(c, rose, smoothstep(0.46, 0.86, a));
    return mix(c, glow, smoothstep(0.62, 0.96, a * b * 1.9));
}

half4 main(float2 xy) {
    half4 raw = image.eval(xy);
    if (raw.a < 0.01) {
        return raw;
    }
    float2 safeRes = max(res, float2(1.0));
    float2 u = xy / safeRes;
    float k = 1.0 - e;

    float radial = length(u - float2(0.5, 0.5)) * 0.34;
    float m = fbm(u * 2.9 + t * 0.22) * 0.68 + radial;
    float rv = clamp((e * 1.48 - m * 0.68) * 3.0, 0.0, 1.0);

    float3 aura = geminiAurora(warp(u, 0.19));
    float3 blurred = softBlur(warp(u, 0.075 * k), 0.045 * k);
    float3 revealed = sampleImg(warp(u, 0.036 * (1.0 - rv)));

    float3 col = mix(aura * 0.82 + blurred * 0.36, revealed, rv);

    float edgeBand = rv * (1.0 - rv);
    float3 ribbon = geminiAurora(u + 0.28) * edgeBand * 2.55;
    float coreLight = pow(clamp(edgeBand * 4.0, 0.0, 1.0), 2.2) * 0.82;
    float sparkle = step(0.986, h(floor(u * 56.0 + float2(floor(t * 5.0), 0.0)))) * edgeBand * 2.4;
    col += ribbon + float3(0.76, 0.90, 1.0) * (coreLight + sparkle);

    return half4(clamp(half3(col), half3(0.0), half3(1.0)), raw.a);
}
"""

private val GeminiRevealEasing = CubicBezierEasing(0.18f, 0.88f, 0.24f, 1.0f)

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

    val initialEngine = remember {
        when {
            AiSrModelManager.isDownloaded(context, com.app.framr.data.AiSrModel.FAST_GENERAL_V3) -> HdEngineMode.AI_FAST
            AiSrModelManager.isDownloaded(context, com.app.framr.data.AiSrModel.PRO_X4PLUS) -> HdEngineMode.AI_PRO
            else -> HdEngineMode.AI_FAST
        }
    }

    var selectedEngine by remember { mutableStateOf(initialEngine) }
    var selectedScale by remember { mutableStateOf(HdScale.X2) }
    var selectedPreset by remember { mutableStateOf(HdPreset.BALANCED) }
    var selectedFormat by remember { mutableStateOf(HdOutputFormat.JPEG_HQ) }

    var downloadTrigger by remember { mutableIntStateOf(0) }
    var isDownloadingModel by remember { mutableStateOf(false) }
    var downloadPercent by remember { mutableIntStateOf(0) }

    val sessionCache = remember(item.uri) { mutableMapOf<String, HdUpscaleResult>() }
    var sourcePreviewBitmap by remember(item.uri) { mutableStateOf<Bitmap?>(null) }
    var result by remember { mutableStateOf<HdUpscaleResult?>(null) }
    var isProcessing by remember { mutableStateOf(false) }
    var progressPercent by remember { mutableIntStateOf(0) }
    var progressLabel by remember { mutableStateOf("") }
    var isSaving by remember { mutableStateOf(false) }
    var splitFraction by remember { mutableFloatStateOf(0.5f) }
    var isZoomedIn by remember { mutableStateOf(false) }

    // Manual trigger: NEVER auto-start HD processing until user picks engine + 2x/4x and taps "Proses HD"
    var processRequestId by remember { mutableIntStateOf(0) }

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
        val altFormat = if (selectedFormat == HdOutputFormat.JPEG_HQ) HdOutputFormat.PNG_LOSSLESS else HdOutputFormat.JPEG_HQ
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

    // Gemini Mesh-to-Image Reveal state: starts at 1f (clear photo); flows to 0f when processing starts, then blooms 0f -> 1f on finish
    val meshReveal = remember { Animatable(1f) }
    val showLiquidMesh = isProcessing || isDownloadingModel
    LaunchedEffect(showLiquidMesh) {
        if (showLiquidMesh) {
            meshReveal.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 480, easing = GeminiRevealEasing)
            )
        } else if (meshReveal.value < 0.996f) {
            meshReveal.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 2150, easing = GeminiRevealEasing)
            )
        }
    }

    // Continuous GPU frame clock ONLY while liquid mesh or reveal wave is active (0% GPU cost idle & after reveal!)
    var shaderTimeSec by remember { mutableFloatStateOf(0f) }
    val isShaderRunning = showLiquidMesh || meshReveal.value < 0.996f
    LaunchedEffect(isShaderRunning) {
        if (!isShaderRunning) return@LaunchedEffect
        val startNanos = withFrameNanos { it }
        while (true) {
            withFrameNanos { now ->
                shaderTimeSec = (now - startNanos) / 1_000_000_000f
            }
        }
    }

    val meshRuntimeShader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { RuntimeShader(GEMINI_LIQUID_MESH_AGSL) }.getOrNull()
        } else {
            null
        }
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
        if (!isControlsLocked) onDismiss()
    }

    DisposableEffect(Unit) {
        onDispose {
            HdNotificationHelper.cancelProgress(context)
            result = null
            sessionCache.clear()
        }
    }

    // Runs ONLY when user explicitly taps "Proses HD" (processRequestId > 0)
    LaunchedEffect(processRequestId) {
        if (processRequestId <= 0) return@LaunchedEffect
        if (needsModelDownload) return@LaunchedEffect

        val runEngine = selectedEngine
        val runScale = selectedScale
        val runPreset = selectedPreset
        val runFormat = selectedFormat
        val exactKey = "${runEngine.name}_${runScale.name}_${runPreset.name}_${runFormat.name}"

        isProcessing = true
        progressPercent = 0
        progressLabel = if (runEngine.aiModel != null) {
            if (isEnglish) "Starting Real-ESRGAN AI…" else "Memulai AI Real-ESRGAN…"
        } else {
            if (isEnglish) "Enhancing HD…" else "Meningkatkan HD…"
        }
        HdNotificationHelper.showProgress(
            context = context,
            percent = 0,
            status = progressLabel,
            previewThumb = sourcePreviewBitmap,
            isEnglish = isEnglish,
            force = true
        )
        val computed = try {
            HdUpscaler.process(
                context = context,
                item = item,
                scale = runScale,
                preset = runPreset,
                format = runFormat,
                engineMode = runEngine,
                onProgress = { pct, status ->
                    progressPercent = pct
                    progressLabel = status
                    HdNotificationHelper.showProgress(
                        context = context,
                        percent = pct,
                        status = status,
                        previewThumb = sourcePreviewBitmap,
                        isEnglish = isEnglish
                    )
                }
            )
        } catch (c: CancellationException) {
            HdNotificationHelper.cancelProgress(context)
            throw c
        } catch (t: Throwable) {
            HdNotificationHelper.cancelProgress(context)
            Toast.makeText(
                context,
                if (isEnglish) "AI failed, please try Instant mode" else "AI gagal, silakan coba mode Instan",
                Toast.LENGTH_SHORT
            ).show()
            null
        }
        if (computed != null) {
            sessionCache[exactKey] = computed
            result = computed
            HdNotificationHelper.showComplete(
                context = context,
                scaleLabel = runScale.label,
                outputWidth = computed.outputWidth,
                outputHeight = computed.outputHeight,
                previewThumb = computed.enhancedPreview,
                isEnglish = isEnglish
            )
        } else {
            HdNotificationHelper.cancelProgress(context)
        }
        isProcessing = false
    }

    val hdBackdrop = rememberLayerBackdrop()
    val hdHazeState = remember { HazeState() }

    CompositionLocalProvider(LocalLiquidBackdrop provides hdBackdrop) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF07080A))
        ) {
            // Layer 1: Preview Stage (Clear Original -> Gemini Liquid Mesh-to-Image -> Before/After Slider)
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .layerBackdrop(hdBackdrop)
                    .hazeSource(hdHazeState)
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onDoubleTap = {
                                if (!isShaderRunning && result != null) {
                                    isZoomedIn = !isZoomedIn
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            }
                        )
                    }
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures { change, dragAmount ->
                            if (isShaderRunning || result == null) return@detectHorizontalDragGestures
                            change.consume()
                            val widthPx = size.width.toFloat().coerceAtLeast(1f)
                            val prev = splitFraction
                            val next = (prev + dragAmount / widthPx).coerceIn(0.05f, 0.95f)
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
                val revealValue = meshReveal.value

                if (isShaderRunning || currentResult == null) {
                    val stageBitmap = currentResult?.enhancedPreview ?: sourcePreviewBitmap
                    var stageSize by remember { mutableStateOf(IntSize.Zero) }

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
                                    .clip(RoundedCornerShape(22.dp))
                                    .onSizeChanged { stageSize = it }
                            ) {
                                Image(
                                    bitmap = stageImg,
                                    contentDescription = "AI HD Preview",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            if (isShaderRunning &&
                                                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                                meshRuntimeShader != null &&
                                                stageSize.width > 0 &&
                                                stageSize.height > 0
                                            ) {
                                                meshRuntimeShader.setFloatUniform(
                                                    "res",
                                                    stageSize.width.toFloat(),
                                                    stageSize.height.toFloat()
                                                )
                                                meshRuntimeShader.setFloatUniform("t", shaderTimeSec)
                                                meshRuntimeShader.setFloatUniform("e", revealValue)
                                                renderEffect = RenderEffect.createRuntimeShaderEffect(
                                                    meshRuntimeShader,
                                                    "image"
                                                ).asComposeRenderEffect()
                                            }
                                        }
                                )

                                // Graceful Android < 13 fallback (only when liquid mesh is active)
                                if (isShaderRunning && Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        val coverAlpha = (1f - revealValue).coerceIn(0f, 1f)
                                        if (coverAlpha > 0.01f) {
                                            val cx = size.width * (0.5f + 0.18f * cos(shaderTimeSec * 1.1f))
                                            val cy = size.height * (0.5f + 0.16f * sin(shaderTimeSec * 0.9f))
                                            drawRect(
                                                brush = Brush.radialGradient(
                                                    colors = listOf(
                                                        Color(0xFF38BDF8).copy(alpha = 0.85f * coverAlpha),
                                                        Color(0xFF8B5CF6).copy(alpha = 0.82f * coverAlpha),
                                                        Color(0xFFEC4899).copy(alpha = 0.72f * coverAlpha),
                                                        Color(0xFF1D4ED8).copy(alpha = 0.88f * coverAlpha)
                                                    ),
                                                    center = Offset(cx, cy),
                                                    radius = size.maxDimension * 0.95f
                                                )
                                            )
                                        }
                                    }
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

            // Processing / Download Floating Liquid Glass Pill
            AnimatedVisibility(
                visible = isProcessing || isDownloadingModel,
                enter = fadeIn(tween(220)),
                exit = fadeOut(tween(280)),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(bottom = 140.dp, start = 28.dp, end = 28.dp)
            ) {
                Column(
                    modifier = Modifier
                        .liquidGlass(
                            hazeState = hdHazeState,
                            liquidGlassEnabled = liquidGlassEnabled,
                            reduceDynamicBlur = reduceDynamicBlur,
                            shape = RoundedCornerShape(24.dp),
                            darkOverride = true,
                            elevatedPopover = true
                        )
                        .border(
                            width = 0.85.dp,
                            brush = Brush.linearGradient(
                                listOf(
                                    Color(0xFF64D2FF).copy(alpha = 0.55f),
                                    Color(0xFFA855F7).copy(alpha = 0.40f),
                                    Color.White.copy(alpha = 0.22f)
                                )
                            ),
                            shape = RoundedCornerShape(24.dp)
                        )
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(
                            color = Color(0xFF64D2FF),
                            strokeWidth = 2.4.dp,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (isDownloadingModel) {
                                if (isEnglish) "Downloading AI model ($downloadPercent%)…"
                                else "Mengunduh model AI ($downloadPercent%)…"
                            } else {
                                progressLabel.ifBlank { if (isEnglish) "Enhancing HD…" else "Meningkatkan HD…" }
                            },
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    val barProgress = (if (isDownloadingModel) downloadPercent else progressPercent) / 100f
                    if (barProgress > 0f) {
                        LinearProgressIndicator(
                            progress = { barProgress.coerceIn(0f, 1f) },
                            color = Color(0xFF64D2FF),
                            trackColor = Color.White.copy(alpha = 0.18f),
                            modifier = Modifier
                                .width(204.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                        )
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
                Box(modifier = Modifier.alpha(if (isControlsLocked) 0.45f else 1f)) {
                    GlassCircleButton(
                        icon = Icons.Rounded.Close,
                        contentDescription = if (isEnglish) "Close" else "Tutup",
                        hazeState = hdHazeState,
                        liquidGlassEnabled = liquidGlassEnabled,
                        reduceDynamicBlur = reduceDynamicBlur,
                        size = 44.dp,
                        iconSize = 22.dp,
                        darkOverride = true,
                        onClick = { if (!isControlsLocked) onDismiss() }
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
                            selectedFormat = if (selectedFormat == HdOutputFormat.JPEG_HQ) {
                                HdOutputFormat.PNG_LOSSLESS
                            } else {
                                HdOutputFormat.JPEG_HQ
                            }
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

                // Engine Selector: AI Cepat | AI Pro | Instan (LOCKED while processing/downloading/saving)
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
                                isDownloadingModel = true
                                downloadPercent = 0
                                scope.launch {
                                    val res = AiSrModelManager.downloadModel(context, activeAiModel) { pct, _, _ ->
                                        downloadPercent = pct
                                    }
                                    isDownloadingModel = false
                                    if (res.isSuccess) {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        downloadTrigger++
                                    } else {
                                        Toast.makeText(
                                            context,
                                            if (isEnglish) "Download failed. Check internet connection."
                                            else "Gagal mengunduh model AI. Cek koneksi internet.",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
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
                    // Locked Processing state button
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF0A84FF).copy(alpha = 0.35f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (progressPercent > 0) {
                                    if (isEnglish) "Processing HD ($progressPercent%)…" else "Memproses HD ($progressPercent%)…"
                                } else {
                                    if (isEnglish) "Processing HD…" else "Memproses HD…"
                                },
                                color = Color.White,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                } else if (result == null) {
                    // Explicit "Proses HD" CTA — starts Gemini Liquid Mesh + Real-ESRGAN only when user taps!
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
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                processRequestId++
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
                            CircularProgressIndicator(
                                color = Color.Black,
                                strokeWidth = 2.2.dp,
                                modifier = Modifier.size(20.dp)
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
