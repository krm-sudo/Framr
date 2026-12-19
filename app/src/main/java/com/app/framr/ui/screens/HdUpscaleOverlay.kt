package com.app.framr.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.framr.data.AiSrModelManager
import com.app.framr.data.HdEngineMode
import com.app.framr.data.HdOutputFormat
import com.app.framr.data.HdPreset
import com.app.framr.data.HdScale
import com.app.framr.data.HdUpscaleResult
import com.app.framr.data.HdUpscaler
import com.app.framr.data.reencodeToFormat
import com.app.framr.data.MediaItem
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
import kotlin.math.roundToInt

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

    // Default to AI_FAST if already downloaded, else show AI_FAST ready to download or Instant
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
    var result by remember { mutableStateOf<HdUpscaleResult?>(null) }
    var isProcessing by remember { mutableStateOf(false) }
    var progressPercent by remember { mutableIntStateOf(0) }
    var progressLabel by remember { mutableStateOf("") }
    var isSaving by remember { mutableStateOf(false) }
    var splitFraction by remember { mutableFloatStateOf(0.5f) }
    var isZoomedIn by remember { mutableStateOf(false) }

    val activeAiModel = selectedEngine.aiModel
    val needsModelDownload = remember(selectedEngine, downloadTrigger) {
        activeAiModel != null && !AiSrModelManager.isDownloaded(context, activeAiModel)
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
        if (!isSaving && !isDownloadingModel) onDismiss()
    }

    DisposableEffect(Unit) {
        onDispose {
            result = null
            sessionCache.clear()
        }
    }

    LaunchedEffect(item.uri, selectedEngine, selectedScale, selectedPreset, selectedFormat, needsModelDownload, downloadTrigger) {
        if (needsModelDownload) {
            isProcessing = false
            return@LaunchedEffect
        }

        val exactKey = "${selectedEngine.name}_${selectedScale.name}_${selectedPreset.name}_${selectedFormat.name}"
        val cachedExact = sessionCache[exactKey]
        if (cachedExact != null) {
            result = cachedExact
            isProcessing = false
            return@LaunchedEffect
        }

        // If same engine/scale/preset already computed in the other format (JPG <-> PNG), re-encode instantly!
        val altFormat = if (selectedFormat == HdOutputFormat.JPEG_HQ) HdOutputFormat.PNG_LOSSLESS else HdOutputFormat.JPEG_HQ
        val altKey = "${selectedEngine.name}_${selectedScale.name}_${selectedPreset.name}_${altFormat.name}"
        val cachedAlt = sessionCache[altKey]
        if (cachedAlt != null) {
            isProcessing = true
            progressPercent = 90
            progressLabel = if (isEnglish) "Converting to ${selectedFormat.label}…" else "Mengonversi ke ${selectedFormat.label}…"
            val converted = withContext(Dispatchers.Default) {
                cachedAlt.reencodeToFormat(selectedFormat)
            }
            sessionCache[exactKey] = converted
            result = converted
            isProcessing = false
            return@LaunchedEffect
        }

        isProcessing = true
        progressPercent = 0
        progressLabel = if (activeAiModel != null) {
            if (isEnglish) "Starting Real-ESRGAN AI…" else "Memulai AI Real-ESRGAN…"
        } else {
            if (isEnglish) "Enhancing HD…" else "Meningkatkan HD…"
        }
        val computed = try {
            HdUpscaler.process(
                context = context,
                item = item,
                scale = selectedScale,
                preset = selectedPreset,
                format = selectedFormat,
                engineMode = selectedEngine,
                onProgress = { pct, status ->
                    progressPercent = pct
                    progressLabel = status
                }
            )
        } catch (c: CancellationException) {
            // Normal when user switches mode mid-run — NEVER treat cancellation as AI failure!
            throw c
        } catch (t: Throwable) {
            Toast.makeText(
                context,
                if (isEnglish) "AI failed, switching to Instant mode" else "AI gagal, beralih ke mode Instan",
                Toast.LENGTH_SHORT
            ).show()
            selectedEngine = HdEngineMode.INSTANT
            null
        }
        if (computed != null) {
            sessionCache[exactKey] = computed
            result = computed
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
            // Layer 1: Interactive Before / After Preview Stage
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .layerBackdrop(hdBackdrop)
                    .hazeSource(hdHazeState)
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onDoubleTap = {
                                isZoomedIn = !isZoomedIn
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        )
                    }
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures { change, dragAmount ->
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
                if (currentResult != null) {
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
                            .padding(top = 86.dp, bottom = 264.dp)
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
                            .padding(top = 86.dp, bottom = 264.dp)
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

            // Processing / Download Progress Indicator
            AnimatedVisibility(
                visible = isProcessing || isDownloadingModel,
                enter = fadeIn(),
                exit = fadeOut(),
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
                            shape = RoundedCornerShape(22.dp),
                            darkOverride = true,
                            elevatedPopover = true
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
                            color = Color(0xFF0A84FF),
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
                            color = Color(0xFF0A84FF),
                            trackColor = Color.White.copy(alpha = 0.16f),
                            modifier = Modifier
                                .width(200.dp)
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
                GlassCircleButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = if (isEnglish) "Close" else "Tutup",
                    hazeState = hdHazeState,
                    liquidGlassEnabled = liquidGlassEnabled,
                    reduceDynamicBlur = reduceDynamicBlur,
                    size = 44.dp,
                    iconSize = 22.dp,
                    darkOverride = true,
                    onClick = { if (!isSaving && !isDownloadingModel) onDismiss() }
                )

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
                        .liquidGlass(
                            hazeState = hdHazeState,
                            liquidGlassEnabled = liquidGlassEnabled,
                            reduceDynamicBlur = reduceDynamicBlur,
                            shape = CircleShape,
                            darkOverride = true
                        )
                        .bouncyClickable(pressedScale = 0.92f) {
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

            // Layer 3: Bottom iOS 26 Liquid Glass Control Panel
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
                // Live Resolution & File Size Comparison Strip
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
                    if (stats != null) {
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
                    } else {
                        Text(
                            text = if (isEnglish) "Preparing photo…" else "Menyiapkan foto…",
                            color = Color.White.copy(alpha = 0.72f),
                            fontSize = 12.sp
                        )
                    }
                }

                // Engine Selector: AI Cepat (18 MB) | AI Pro (68 MB) | Instan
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
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (active) Color(0xFF0A84FF) else Color.White.copy(alpha = 0.11f)
                                )
                                .bouncyClickable(pressedScale = 0.94f) {
                                    if (selectedEngine != eng && !isDownloadingModel) {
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

                // Scale selector: 2x HD vs 4x Ultra HD
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HdScale.entries.forEach { sc ->
                        val active = selectedScale == sc
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (active) Color.White else Color.White.copy(alpha = 0.11f)
                                )
                                .bouncyClickable(pressedScale = 0.94f) {
                                    if (selectedScale != sc) {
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

                // Primary CTA: Download AI Model (if needed) OR Save HD Copy
                if (needsModelDownload && activeAiModel != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(CircleShape)
                            .background(if (!isDownloadingModel) Color(0xFF0A84FF) else Color(0xFF0A84FF).copy(alpha = 0.45f))
                            .bouncyClickable(pressedScale = 0.97f) {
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
                } else {
                    val canSave = !isProcessing && !isSaving && result != null
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(CircleShape)
                            .background(
                                if (canSave) Color.White else Color.White.copy(alpha = 0.25f)
                            )
                            .bouncyClickable(pressedScale = 0.97f) {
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
