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
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import com.app.framr.data.HdOutputFormat
import com.app.framr.data.HdPreset
import com.app.framr.data.HdScale
import com.app.framr.data.HdUpscaleResult
import com.app.framr.data.HdUpscaler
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
import kotlinx.coroutines.launch
import kotlin.math.abs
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

    var selectedScale by remember { mutableStateOf(HdScale.X2) }
    var selectedPreset by remember { mutableStateOf(HdPreset.BALANCED) }
    var selectedFormat by remember { mutableStateOf(HdOutputFormat.JPEG_HQ) }

    var result by remember { mutableStateOf<HdUpscaleResult?>(null) }
    var isProcessing by remember { mutableStateOf(true) }
    var isSaving by remember { mutableStateOf(false) }
    var splitFraction by remember { mutableFloatStateOf(0.5f) }
    var isZoomedIn by remember { mutableStateOf(false) }

    val previewZoom by animateFloatAsState(
        targetValue = if (isZoomedIn) 2.35f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "hdPreviewZoom"
    )

    BackHandler(enabled = true) {
        if (!isSaving) onDismiss()
    }

    // Recycle preview bitmaps cleanly when overlay closes or result is replaced
    DisposableEffect(Unit) {
        onDispose {
            result = null
        }
    }

    LaunchedEffect(item.uri, selectedScale, selectedPreset, selectedFormat) {
        isProcessing = true
        val computed = HdUpscaler.process(
            context = context,
            item = item,
            scale = selectedScale,
            preset = selectedPreset,
            format = selectedFormat
        )
        result = computed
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
            // Layer 1: Interactive Before / After Preview Stage (sampled by Liquid Glass dock & header)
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

                    // Right side (and full base): HD Enhanced Photo
                    Image(
                        bitmap = enhImage,
                        contentDescription = "HD Enhanced",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = 86.dp, bottom = 228.dp)
                            .graphicsLayer {
                                scaleX = previewZoom
                                scaleY = previewZoom
                            }
                    )

                    // Left side clipped to splitFraction: Original Photo
                    Image(
                        bitmap = origImage,
                        contentDescription = "Original",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = 86.dp, bottom = 228.dp)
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

                    // Glossy vertical divider + handle
                    val lineX = (boxW * splitFraction).roundToInt()
                    val handleCenterY = ((boxH - with(density) { 142.dp.toPx() }) * 0.5f).roundToInt()

                    Box(
                        modifier = Modifier
                            .offset { IntOffset(lineX - 1, 0) }
                            .width(2.dp)
                            .fillMaxHeight()
                            .padding(top = 96.dp, bottom = 236.dp)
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

                    // Before / After corner labels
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
                                .background(Color(0xFF0A84FF).copy(alpha = 0.82f))
                                .border(0.6.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                                .padding(horizontal = 11.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "HD ${selectedScale.factor}×" + if (isZoomedIn) " · 2.3×" else "",
                                color = Color.White,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Processing Pill Indicator (centered, non-blocking when switching presets)
            AnimatedVisibility(
                visible = isProcessing,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(bottom = 120.dp)
            ) {
                Row(
                    modifier = Modifier
                        .liquidGlass(
                            shape = CircleShape,
                            hazeState = hdHazeState,
                            enabled = liquidGlassEnabled,
                            reduceDynamicBlur = reduceDynamicBlur,
                            blurRadius = 18.dp,
                            lensHeight = 14.dp,
                            darkOverride = true
                        )
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.2.dp,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (isEnglish) "Enhancing HD…" else "Meningkatkan HD…",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Layer 2: Top Liquid Glass Bar (Close + Title + Format Toggle)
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
                    onClick = { if (!isSaving) onDismiss() }
                )

                Row(
                    modifier = Modifier
                        .liquidGlass(
                            shape = CircleShape,
                            hazeState = hdHazeState,
                            enabled = liquidGlassEnabled,
                            reduceDynamicBlur = reduceDynamicBlur,
                            blurRadius = 18.dp,
                            lensHeight = 14.dp,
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

                // Output format toggle pill (JPG 98% vs PNG)
                Box(
                    modifier = Modifier
                        .liquidGlass(
                            shape = CircleShape,
                            hazeState = hdHazeState,
                            enabled = liquidGlassEnabled,
                            reduceDynamicBlur = reduceDynamicBlur,
                            blurRadius = 18.dp,
                            lensHeight = 14.dp,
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
                        shape = RoundedCornerShape(28.dp),
                        hazeState = hdHazeState,
                        enabled = liquidGlassEnabled,
                        reduceDynamicBlur = reduceDynamicBlur,
                        blurRadius = 22.dp,
                        lensHeight = 18.dp,
                        darkOverride = true
                    )
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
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
                    } else {
                        Text(
                            text = if (isEnglish) "Analyzing photo resolution…" else "Menganalisis resolusi foto…",
                            color = Color.White.copy(alpha = 0.72f),
                            fontSize = 12.sp
                        )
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
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = sc.label,
                                color = if (active) Color.Black else Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                // Detail preset selector: Halus / Seimbang / Tajam
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HdPreset.entries.forEach { pr ->
                        val active = selectedPreset == pr
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (active) Color(0xFF0A84FF) else Color.White.copy(alpha = 0.11f)
                                )
                                .bouncyClickable(pressedScale = 0.94f) {
                                    if (selectedPreset != pr) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        selectedPreset = pr
                                    }
                                }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isEnglish) pr.labelEn else pr.labelId,
                                color = Color.White,
                                fontSize = 12.5.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }

                // Primary Save HD Copy button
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
