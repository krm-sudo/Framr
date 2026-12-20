package com.app.framr.ui.screens

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.ExifInterface
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.Redo
import androidx.compose.material.icons.rounded.Rotate90DegreesCw
import androidx.compose.material.icons.rounded.Title
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.framr.data.MediaItem
import com.app.framr.ui.components.LiquidGlassSlider
import com.app.framr.ui.components.bouncyClickable
import com.app.framr.ui.components.liquidGlass
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

private enum class PhotoEditorTab(val label: String) {
    ADJUST("Sesuaikan"),
    FILTERS("Filter"),
    MARKUP("Coret"),
    CROP("Potong")
}

private enum class AdjustParam(val label: String, val isBipolar: Boolean) {
    EXPOSURE("Eksposur", true),
    BRIGHTNESS("Kecerahan", true),
    CONTRAST("Kontras", true),
    SATURATION("Saturasi", true),
    WARMTH("Hangat", true),
    VIGNETTE("Vignette", false),
    GRAIN("Grain / Noise", false)
}

private enum class PhotoFilterPreset(val label: String) {
    ORIGINAL("Asli"),
    VIVID("Vivid"),
    WARM("Hangat"),
    COOL("Sejuk"),
    DRAMATIC("Dramatis"),
    MONO("Mono"),
    NOIR("Noir"),
    FILM("Film")
}

private enum class MarkupTool(val label: String) {
    PEN("Pena"),
    HIGHLIGHTER("Stabilo"),
    MOSAIC("Sensor"),
    ARROW("Panah"),
    TEXT("Teks")
}

private enum class CropAspect(val label: String, val ratio: Float?) {
    FREE("Bebas", null),
    SQUARE("1:1", 1f),
    FOUR_THREE("4:3", 4f / 3f),
    SIXTEEN_NINE("16:9", 16f / 9f),
    NINE_SIXTEEN("9:16", 9f / 16f)
}

private sealed interface MarkupOp {
    data class Stroke(
        val tool: MarkupTool,
        val points: List<Offset>,
        val colorArgb: Int,
        val widthNorm: Float
    ) : MarkupOp

    data class Arrow(
        val start: Offset,
        val end: Offset,
        val colorArgb: Int,
        val widthNorm: Float
    ) : MarkupOp

    data class TextLabel(
        val position: Offset,
        val text: String,
        val colorArgb: Int,
        val sizeNorm: Float,
        val withBackground: Boolean = true
    ) : MarkupOp
}

private data class PhotoEditState(
    val exposure: Float = 0f,     // -1f..1f
    val brightness: Float = 0f,   // -1f..1f
    val contrast: Float = 0f,     // -1f..1f
    val saturation: Float = 0f,   // -1f..1f
    val warmth: Float = 0f,       // -1f..1f
    val vignette: Float = 0f,     // 0f..1f
    val grain: Float = 0f,        // 0f..1f
    val grainColored: Boolean = false,
    val filter: PhotoFilterPreset = PhotoFilterPreset.ORIGINAL,
    val rotationDeg: Int = 0,     // 0, 90, 180, 270
    val flipH: Boolean = false,
    val cropLeft: Float = 0f,     // normalized 0..1 on oriented image
    val cropTop: Float = 0f,
    val cropRight: Float = 1f,
    val cropBottom: Float = 1f,
    val markupOps: List<MarkupOp> = emptyList()
) {
    val isEdited: Boolean
        get() = abs(exposure) > 0.005f ||
            abs(brightness) > 0.005f ||
            abs(contrast) > 0.005f ||
            abs(saturation) > 0.005f ||
            abs(warmth) > 0.005f ||
            vignette > 0.005f ||
            grain > 0.005f ||
            filter != PhotoFilterPreset.ORIGINAL ||
            rotationDeg % 360 != 0 ||
            flipH ||
            cropLeft > 0.005f ||
            cropTop > 0.005f ||
            cropRight < 0.995f ||
            cropBottom < 0.995f ||
            markupOps.isNotEmpty()
}

private val MARKUP_SWATCHES = listOf(
    Color(0xFFFFFFFF),
    Color(0xFF111111),
    Color(0xFFFFD60A),
    Color(0xFFFF453A),
    Color(0xFF0A84FF),
    Color(0xFF30D158),
    Color(0xFFFF9F0A)
)

/**
 * Clean, lightweight iPhone-style Photo Editor with iOS 26 Liquid Glass controls
 * and spring-driven motion: Adjust (Exposure/Brightness/Contrast/Saturation/Warmth/
 * Vignette/Film Grain), Filters, Markup (Pen/Highlighter/Privacy Mosaic/Arrow/Text
 * with vector Undo/Redo), and Visual Crop/Rotate/Flip. Zero extra deps; 1:1 export parity.
 */
@Composable
fun PhotoEditorScreen(
    item: MediaItem,
    liquidGlassEnabled: Boolean,
    reduceDynamicBlur: Boolean,
    onClose: () -> Unit,
    onSaved: () -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val textTapRadiusPx = with(density) { 38.dp.toPx() }
    val textDragRadiusPx = with(density) { 44.dp.toPx() }
    val cropTouchSlopPx = with(density) { 30.dp.toPx() }
    val scope = rememberCoroutineScope()
    val hazeState = remember { HazeState() }

    var previewBitmap by remember(item.uri) { mutableStateOf<Bitmap?>(null) }
    var isSaving by remember { mutableStateOf(false) }
    var activeTab by remember { mutableStateOf(PhotoEditorTab.ADJUST) }
    var activeAdjust by remember { mutableStateOf(AdjustParam.EXPOSURE) }
    var activeAspect by remember { mutableStateOf(CropAspect.FREE) }
    var edit by remember(item.uri) { mutableStateOf(PhotoEditState()) }

    // Markup controls & lightweight vector redo stack (zero bitmap snapshots)
    var activeMarkupTool by remember { mutableStateOf(MarkupTool.PEN) }
    var markupColor by remember { mutableStateOf(Color(0xFFFF453A)) }
    var markupSize by remember { mutableFloatStateOf(0.35f) } // 0..1 slider
    var redoStack by remember(item.uri) { mutableStateOf<List<MarkupOp>>(emptyList()) }

    // Active in-progress drawing gesture (outside PhotoEditState for locked 120fps drag)
    var activeStrokePoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var activeArrowStart by remember { mutableStateOf<Offset?>(null) }
    var activeArrowEnd by remember { mutableStateOf<Offset?>(null) }
    var draggingTextIndex by remember { mutableIntStateOf(-1) }

    // Text callout overlay state (supports adding new text OR editing/deleting tapped text)
    var pendingTextPos by remember { mutableStateOf<Offset?>(null) }
    var editingTextIndex by remember { mutableIntStateOf(-1) }
    var draftText by remember { mutableStateOf("") }
    var draftTextBg by remember { mutableStateOf(true) }

    // Keep latest mutable state safely accessible inside gesture pointerInput without cancelling drags
    val latestEdit by rememberUpdatedState(edit)
    val latestActiveTool by rememberUpdatedState(activeMarkupTool)
    val latestMarkupColor by rememberUpdatedState(markupColor)
    val latestMarkupSize by rememberUpdatedState(markupSize)

    // Clear any transient in-progress stroke when switching tabs or tools
    LaunchedEffect(activeTab, activeMarkupTool) {
        activeStrokePoints = emptyList()
        activeArrowStart = null
        activeArrowEnd = null
        draggingTextIndex = -1
    }

    LaunchedEffect(item.uri) {
        previewBitmap = withContext(Dispatchers.IO) {
            loadOrientedBitmap(context, item.uri, maxDim = 1600)
        }
    }

    fun dismissTextOverlay() {
        pendingTextPos = null
        editingTextIndex = -1
        draftText = ""
    }

    BackHandler {
        when {
            pendingTextPos != null -> dismissTextOverlay()
            !isSaving -> onClose()
        }
    }

    val colorMatrix = remember(
        edit.exposure,
        edit.brightness,
        edit.contrast,
        edit.saturation,
        edit.warmth,
        edit.filter
    ) {
        buildPhotoColorMatrix(edit)
    }

    // Oriented preview bitmap (rotated / flipped) so crop & markup coords always match what user sees
    val orientedPreview = remember(previewBitmap, edit.rotationDeg, edit.flipH) {
        val src = previewBitmap ?: return@remember null
        if (edit.rotationDeg % 360 == 0 && !edit.flipH) src
        else transformBitmap(src, edit.rotationDeg, edit.flipH)
    }

    // Seamless 256x256 organic film grain tile — allocated only when grain > 0
    val hasGrain = edit.grain > 0.005f
    val grainTileBitmap = remember(hasGrain, edit.grainColored) {
        if (hasGrain) generateGrainTileBitmap(size = 256, colored = edit.grainColored) else null
    }
    val grainShaderPaint = remember(grainTileBitmap) {
        grainTileBitmap?.let { tile ->
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = BitmapShader(tile, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
            }
        }
    }

    // Pre-rendered pixelated mosaic layer — allocated lazily only when mosaic tool or mosaic op is active
    val needsMosaicLayer = (activeTab == PhotoEditorTab.MARKUP && activeMarkupTool == MarkupTool.MOSAIC) ||
        edit.markupOps.any { it is MarkupOp.Stroke && it.tool == MarkupTool.MOSAIC }
    val mosaicPreviewBitmap = remember(orientedPreview, needsMosaicLayer) {
        val src = orientedPreview ?: return@remember null
        if (needsMosaicLayer) createPixelatedBitmap(src) else null
    }

    fun pushMarkupOp(op: MarkupOp) {
        edit = latestEdit.copy(markupOps = latestEdit.markupOps + op)
        if (redoStack.isNotEmpty()) redoStack = emptyList()
    }

    fun applyAspectPreset(aspect: CropAspect) {
        activeAspect = aspect
        val bmp = orientedPreview ?: return
        val ratio = aspect.ratio ?: return
        val imgRatio = bmp.width.toFloat() / bmp.height.coerceAtLeast(1).toFloat()
        val (wFrac, hFrac) = if (imgRatio > ratio) {
            (ratio / imgRatio).coerceIn(0.2f, 1f) to 1f
        } else {
            1f to (imgRatio / ratio).coerceIn(0.2f, 1f)
        }
        val left = (1f - wFrac) / 2f
        val top = (1f - hFrac) / 2f
        edit = edit.copy(
            cropLeft = left,
            cropTop = top,
            cropRight = left + wFrac,
            cropBottom = top + hFrac
        )
    }

    // Subtle spring entrance for preview image once decoded
    val previewAlpha by animateFloatAsState(
        targetValue = if (orientedPreview != null) 1f else 0f,
        animationSpec = tween(220),
        label = "previewAlpha"
    )
    val previewScale by animateFloatAsState(
        targetValue = if (orientedPreview != null) 1f else 0.96f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "previewScale"
    )

    val saveBtnBg by animateColorAsState(
        targetValue = if (edit.isEdited) Color(0xFFFFD60A) else Color.White.copy(alpha = 0.20f),
        animationSpec = tween(180),
        label = "saveBtnBg"
    )
    val saveBtnText by animateColorAsState(
        targetValue = if (edit.isEdited) Color.Black else Color.White.copy(alpha = 0.68f),
        animationSpec = tween(180),
        label = "saveBtnText"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Top Liquid Glass Toolbar: Batal · Reset · Simpan
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .bouncyClickable(pressedScale = 0.90f) { if (!isSaving) onClose() }
                        .liquidGlass(
                            hazeState = hazeState,
                            liquidGlassEnabled = liquidGlassEnabled,
                            reduceDynamicBlur = reduceDynamicBlur,
                            shape = CircleShape,
                            darkOverride = true
                        )
                        .padding(horizontal = 16.dp, vertical = 9.dp)
                ) {
                    Text(
                        text = "Batal",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                AnimatedVisibility(
                    visible = edit.isEdited,
                    enter = fadeIn(tween(160)) + scaleIn(
                        initialScale = 0.88f,
                        animationSpec = spring(dampingRatio = 0.78f, stiffness = 460f)
                    ),
                    exit = fadeOut(tween(120)) + scaleOut(targetScale = 0.88f)
                ) {
                    Box(
                        modifier = Modifier
                            .bouncyClickable(pressedScale = 0.90f) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                edit = PhotoEditState()
                                redoStack = emptyList()
                                activeStrokePoints = emptyList()
                                activeArrowStart = null
                                activeArrowEnd = null
                                draggingTextIndex = -1
                                dismissTextOverlay()
                                activeAspect = CropAspect.FREE
                            }
                            .liquidGlass(
                                hazeState = hazeState,
                                liquidGlassEnabled = liquidGlassEnabled,
                                reduceDynamicBlur = reduceDynamicBlur,
                                shape = CircleShape,
                                darkOverride = true
                            )
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "Reset",
                            color = Color(0xFFFFD60A),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .bouncyClickable(pressedScale = 0.90f) {
                            if (isSaving) return@bouncyClickable
                            isSaving = true
                            scope.launch {
                                val ok = saveEditedPhotoToGallery(context, item.uri, edit)
                                isSaving = false
                                if (ok) {
                                    Toast.makeText(context, "Foto tersimpan di Pictures/Framr", Toast.LENGTH_SHORT).show()
                                    onSaved()
                                } else {
                                    Toast.makeText(context, "Gagal menyimpan foto", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                        .clip(CircleShape)
                        .background(saveBtnBg)
                        .padding(horizontal = 18.dp, vertical = 9.dp)
                ) {
                    Text(
                        text = if (isSaving) "Menyimpan..." else "Simpan",
                        color = saveBtnText,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Center Live Photo Preview Canvas (Image + Grain + Vignette + Markup + Crop)
            var containerSize by remember { mutableStateOf(IntSize.Zero) }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp)
                    .hazeSource(hazeState)
                    .onSizeChanged { containerSize = it },
                contentAlignment = Alignment.Center
            ) {
                val bmp = orientedPreview
                if (bmp == null) {
                    CircularProgressIndicator(color = Color.White, strokeWidth = 2.5.dp)
                } else {
                    val composeColorMatrix = remember(colorMatrix) {
                        androidx.compose.ui.graphics.ColorMatrix(colorMatrix.array)
                    }
                    // Compute exact fitted image rect inside container for 1:1 crop & markup alignment
                    val cw = containerSize.width.toFloat().coerceAtLeast(1f)
                    val ch = containerSize.height.toFloat().coerceAtLeast(1f)
                    val imgAspect = bmp.width.toFloat() / bmp.height.coerceAtLeast(1).toFloat()
                    val contAspect = cw / ch
                    val fitW = if (imgAspect > contAspect) cw else ch * imgAspect
                    val fitH = if (imgAspect > contAspect) cw / imgAspect else ch
                    val imgLeftPx = (cw - fitW) / 2f
                    val imgTopPx = (ch - fitH) / 2f

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                alpha = previewAlpha
                                scaleX = previewScale
                                scaleY = previewScale
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = item.displayName,
                            contentScale = ContentScale.Fit,
                            colorFilter = ColorFilter.colorMatrix(composeColorMatrix),
                            modifier = Modifier.fillMaxSize()
                        )

                        // Live Film Grain / Noise overlay (scaled proportionally to match full-res export 1:1)
                        if (edit.grain > 0.005f && grainShaderPaint != null && fitW > 10f && fitH > 10f) {
                            val previewGrainMatrix = remember(fitW, fitH) {
                                val s = (maxOf(fitW, fitH) / 1080f).coerceIn(0.6f, 3.2f)
                                Matrix().apply { setScale(s, s) }
                            }
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawIntoCanvas { canvas ->
                                    val nc = canvas.nativeCanvas
                                    nc.save()
                                    nc.clipRect(imgLeftPx, imgTopPx, imgLeftPx + fitW, imgTopPx + fitH)
                                    grainShaderPaint.shader?.setLocalMatrix(previewGrainMatrix)
                                    grainShaderPaint.alpha = (edit.grain * 118f).roundToInt().coerceIn(0, 145)
                                    nc.drawRect(imgLeftPx, imgTopPx, imgLeftPx + fitW, imgTopPx + fitH, grainShaderPaint)
                                    nc.restore()
                                }
                            }
                        }

                        // Live Vignette preview overlay
                        if (edit.vignette > 0.01f && fitW > 10f && fitH > 10f) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val radius = (maxOf(fitW, fitH) * 0.72f).coerceAtLeast(1f)
                                drawRect(
                                    brush = androidx.compose.ui.graphics.Brush.radialGradient(
                                        0.45f to Color.Transparent,
                                        1.0f to Color.Black.copy(alpha = (edit.vignette * 0.78f).coerceIn(0f, 0.85f)),
                                        center = Offset(size.width / 2f, size.height / 2f),
                                        radius = radius
                                    ),
                                    topLeft = Offset(imgLeftPx, imgTopPx),
                                    size = Size(fitW, fitH)
                                )
                            }
                        }

                        // Live Markup layer (always visible across all tabs; interactive in MARKUP tab)
                        val hasLiveMarkup = edit.markupOps.isNotEmpty() ||
                            activeStrokePoints.isNotEmpty() ||
                            (activeArrowStart != null && activeArrowEnd != null) ||
                            activeTab == PhotoEditorTab.MARKUP

                        if (hasLiveMarkup && fitW > 10f && fitH > 10f) {
                            val currentWidthNorm = strokeWidthNormFor(activeMarkupTool, markupSize)
                            val markupGestureModifier = if (activeTab == PhotoEditorTab.MARKUP) {
                                Modifier
                                    .pointerInput(fitW, fitH, imgLeftPx, imgTopPx) {
                                        detectTapGestures { pos ->
                                            if (latestActiveTool != MarkupTool.TEXT) return@detectTapGestures
                                            if (pos.x !in imgLeftPx..(imgLeftPx + fitW) ||
                                                pos.y !in imgTopPx..(imgTopPx + fitH)
                                            ) return@detectTapGestures
                                            val nx = ((pos.x - imgLeftPx) / fitW).coerceIn(0.06f, 0.94f)
                                            val ny = ((pos.y - imgTopPx) / fitH).coerceIn(0.06f, 0.94f)
                                            // Check if user tapped an existing text label to edit it
                                            val hitIdx = latestEdit.markupOps.indexOfLast { op ->
                                                op is MarkupOp.TextLabel &&
                                                    hypot(
                                                        (op.position.x - nx) * fitW,
                                                        (op.position.y - ny) * fitH
                                                    ) < textTapRadiusPx
                                            }
                                            if (hitIdx >= 0) {
                                                val existing = latestEdit.markupOps[hitIdx] as MarkupOp.TextLabel
                                                editingTextIndex = hitIdx
                                                pendingTextPos = existing.position
                                                draftText = existing.text
                                                draftTextBg = existing.withBackground
                                                markupColor = Color(existing.colorArgb)
                                                markupSize = ((existing.sizeNorm - 0.036f) / 0.044f).coerceIn(0f, 1f)
                                            } else {
                                                editingTextIndex = -1
                                                pendingTextPos = Offset(nx, ny)
                                                draftText = ""
                                            }
                                        }
                                    }
                                    .pointerInput(fitW, fitH, imgLeftPx, imgTopPx) {
                                        detectDragGestures(
                                            onDragStart = { pos ->
                                                if (pos.x !in imgLeftPx..(imgLeftPx + fitW) ||
                                                    pos.y !in imgTopPx..(imgTopPx + fitH)
                                                ) return@detectDragGestures
                                                val norm = Offset(
                                                    ((pos.x - imgLeftPx) / fitW).coerceIn(0f, 1f),
                                                    ((pos.y - imgTopPx) / fitH).coerceIn(0f, 1f)
                                                )
                                                when (latestActiveTool) {
                                                    MarkupTool.PEN, MarkupTool.HIGHLIGHTER, MarkupTool.MOSAIC -> {
                                                        activeStrokePoints = listOf(norm)
                                                    }
                                                    MarkupTool.ARROW -> {
                                                        activeArrowStart = norm
                                                        activeArrowEnd = norm
                                                    }
                                                    MarkupTool.TEXT -> {
                                                        val hitIdx = latestEdit.markupOps.indexOfLast { op ->
                                                            op is MarkupOp.TextLabel &&
                                                                hypot(
                                                                    (op.position.x - norm.x) * fitW,
                                                                    (op.position.y - norm.y) * fitH
                                                                ) < textDragRadiusPx
                                                        }
                                                        draggingTextIndex = hitIdx
                                                    }
                                                }
                                            },
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                val pos = change.position
                                                val norm = Offset(
                                                    ((pos.x - imgLeftPx) / fitW).coerceIn(0f, 1f),
                                                    ((pos.y - imgTopPx) / fitH).coerceIn(0f, 1f)
                                                )
                                                when (latestActiveTool) {
                                                    MarkupTool.PEN, MarkupTool.HIGHLIGHTER, MarkupTool.MOSAIC -> {
                                                        val last = activeStrokePoints.lastOrNull()
                                                        if (last == null) {
                                                            activeStrokePoints = listOf(norm)
                                                        } else {
                                                            val dx = norm.x - last.x
                                                            val dy = norm.y - last.y
                                                            if (dx * dx + dy * dy >= 0.000012f) {
                                                                activeStrokePoints = activeStrokePoints + norm
                                                            }
                                                        }
                                                    }
                                                    MarkupTool.ARROW -> {
                                                        if (activeArrowStart != null) {
                                                            activeArrowEnd = norm
                                                        }
                                                    }
                                                    MarkupTool.TEXT -> {
                                                        val idx = draggingTextIndex
                                                        val curOps = latestEdit.markupOps
                                                        if (idx in curOps.indices) {
                                                            val target = curOps[idx]
                                                            if (target is MarkupOp.TextLabel) {
                                                                val updated = target.copy(
                                                                    position = Offset(
                                                                        (target.position.x + dragAmount.x / fitW).coerceIn(0.04f, 0.96f),
                                                                        (target.position.y + dragAmount.y / fitH).coerceIn(0.04f, 0.96f)
                                                                    )
                                                                )
                                                                val mutable = curOps.toMutableList()
                                                                mutable[idx] = updated
                                                                edit = latestEdit.copy(markupOps = mutable)
                                                            }
                                                        }
                                                    }
                                                }
                                            },
                                            onDragEnd = {
                                                val widthNorm = strokeWidthNormFor(latestActiveTool, latestMarkupSize)
                                                when (latestActiveTool) {
                                                    MarkupTool.PEN, MarkupTool.HIGHLIGHTER, MarkupTool.MOSAIC -> {
                                                        if (activeStrokePoints.isNotEmpty()) {
                                                            pushMarkupOp(
                                                                MarkupOp.Stroke(
                                                                    tool = latestActiveTool,
                                                                    points = activeStrokePoints,
                                                                    colorArgb = latestMarkupColor.toArgb(),
                                                                    widthNorm = widthNorm
                                                                )
                                                            )
                                                            activeStrokePoints = emptyList()
                                                        }
                                                    }
                                                    MarkupTool.ARROW -> {
                                                        val s = activeArrowStart
                                                        val e = activeArrowEnd
                                                        if (s != null && e != null && hypot(e.x - s.x, e.y - s.y) > 0.015f) {
                                                            pushMarkupOp(
                                                                MarkupOp.Arrow(
                                                                    start = s,
                                                                    end = e,
                                                                    colorArgb = latestMarkupColor.toArgb(),
                                                                    widthNorm = widthNorm
                                                                )
                                                            )
                                                        }
                                                        activeArrowStart = null
                                                        activeArrowEnd = null
                                                    }
                                                    MarkupTool.TEXT -> {
                                                        draggingTextIndex = -1
                                                    }
                                                }
                                            },
                                            onDragCancel = {
                                                activeStrokePoints = emptyList()
                                                activeArrowStart = null
                                                activeArrowEnd = null
                                                draggingTextIndex = -1
                                            }
                                        )
                                    }
                            } else {
                                Modifier
                            }

                            val mosaicColorFilter = remember(colorMatrix) {
                                ColorMatrixColorFilter(colorMatrix)
                            }
                            Canvas(modifier = Modifier.fillMaxSize().then(markupGestureModifier)) {
                                drawIntoCanvas { canvas ->
                                    val nc = canvas.nativeCanvas
                                    val previewOps = buildList {
                                        addAll(edit.markupOps)
                                        if (activeStrokePoints.isNotEmpty()) {
                                            add(
                                                MarkupOp.Stroke(
                                                    tool = activeMarkupTool,
                                                    points = activeStrokePoints,
                                                    colorArgb = markupColor.toArgb(),
                                                    widthNorm = currentWidthNorm
                                                )
                                            )
                                        }
                                        val s = activeArrowStart
                                        val e = activeArrowEnd
                                        if (s != null && e != null && hypot(e.x - s.x, e.y - s.y) > 0.008f) {
                                            add(
                                                MarkupOp.Arrow(
                                                    start = s,
                                                    end = e,
                                                    colorArgb = markupColor.toArgb(),
                                                    widthNorm = currentWidthNorm
                                                )
                                            )
                                        }
                                    }
                                    if (previewOps.isNotEmpty()) {
                                        drawMarkupOpsOnNativeCanvas(
                                            canvas = nc,
                                            ops = previewOps,
                                            imgLeft = imgLeftPx,
                                            imgTop = imgTopPx,
                                            imgWidth = fitW,
                                            imgHeight = fitH,
                                            mosaicBitmap = mosaicPreviewBitmap,
                                            mosaicColorFilter = mosaicColorFilter
                                        )
                                    }
                                }
                            }
                        }

                        // Subtle floating guide pill for Text tool (auto-hides smoothly)
                        androidx.compose.animation.AnimatedVisibility(
                            visible = activeTab == PhotoEditorTab.MARKUP && activeMarkupTool == MarkupTool.TEXT && pendingTextPos == null,
                            enter = fadeIn(tween(180)) + slideInVertically(initialOffsetY = { -it / 3 }),
                            exit = fadeOut(tween(140)),
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.62f))
                                    .border(0.5.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                                    .padding(horizontal = 12.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = "Ketuk untuk tambah/edit teks · Geser untuk pindah",
                                    color = Color.White.copy(alpha = 0.88f),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }

                        // Interactive iPhone-style Crop Box Overlay (shown in Crop tab)
                        if (activeTab == PhotoEditorTab.CROP && fitW > 20f && fitH > 20f) {
                            var dragMode by remember { mutableIntStateOf(0) } // 1=TL, 2=TR, 3=BL, 4=BR, 5=MOVE
                            Canvas(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .pointerInput(fitW, fitH, imgLeftPx, imgTopPx) {
                                        detectDragGestures(
                                            onDragStart = { pos ->
                                                val cur = latestEdit
                                                val l = imgLeftPx + cur.cropLeft * fitW
                                                val t = imgTopPx + cur.cropTop * fitH
                                                val r = imgLeftPx + cur.cropRight * fitW
                                                val b = imgTopPx + cur.cropBottom * fitH
                                                val touchSlop = cropTouchSlopPx
                                                dragMode = when {
                                                    (pos - Offset(l, t)).getDistance() < touchSlop -> 1
                                                    (pos - Offset(r, t)).getDistance() < touchSlop -> 2
                                                    (pos - Offset(l, b)).getDistance() < touchSlop -> 3
                                                    (pos - Offset(r, b)).getDistance() < touchSlop -> 4
                                                    pos.x in l..r && pos.y in t..b -> 5
                                                    else -> 0
                                                }
                                            },
                                            onDragEnd = { dragMode = 0 },
                                            onDragCancel = { dragMode = 0 },
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                val cur = latestEdit
                                                val dx = dragAmount.x / fitW
                                                val dy = dragAmount.y / fitH
                                                val minSpan = 0.15f
                                                when (dragMode) {
                                                    1 -> {
                                                        val nl = (cur.cropLeft + dx).coerceIn(0f, cur.cropRight - minSpan)
                                                        val nt = (cur.cropTop + dy).coerceIn(0f, cur.cropBottom - minSpan)
                                                        edit = cur.copy(cropLeft = nl, cropTop = nt)
                                                        activeAspect = CropAspect.FREE
                                                    }
                                                    2 -> {
                                                        val nr = (cur.cropRight + dx).coerceIn(cur.cropLeft + minSpan, 1f)
                                                        val nt = (cur.cropTop + dy).coerceIn(0f, cur.cropBottom - minSpan)
                                                        edit = cur.copy(cropRight = nr, cropTop = nt)
                                                        activeAspect = CropAspect.FREE
                                                    }
                                                    3 -> {
                                                        val nl = (cur.cropLeft + dx).coerceIn(0f, cur.cropRight - minSpan)
                                                        val nb = (cur.cropBottom + dy).coerceIn(cur.cropTop + minSpan, 1f)
                                                        edit = cur.copy(cropLeft = nl, cropBottom = nb)
                                                        activeAspect = CropAspect.FREE
                                                    }
                                                    4 -> {
                                                        val nr = (cur.cropRight + dx).coerceIn(cur.cropLeft + minSpan, 1f)
                                                        val nb = (cur.cropBottom + dy).coerceIn(cur.cropTop + minSpan, 1f)
                                                        edit = cur.copy(cropRight = nr, cropBottom = nb)
                                                        activeAspect = CropAspect.FREE
                                                    }
                                                    5 -> {
                                                        val w = cur.cropRight - cur.cropLeft
                                                        val h = cur.cropBottom - cur.cropTop
                                                        val nl = (cur.cropLeft + dx).coerceIn(0f, 1f - w)
                                                        val nt = (cur.cropTop + dy).coerceIn(0f, 1f - h)
                                                        edit = cur.copy(
                                                            cropLeft = nl,
                                                            cropTop = nt,
                                                            cropRight = nl + w,
                                                            cropBottom = nt + h
                                                        )
                                                    }
                                                }
                                            }
                                        )
                                    }
                            ) {
                                val l = imgLeftPx + edit.cropLeft * fitW
                                val t = imgTopPx + edit.cropTop * fitH
                                val r = imgLeftPx + edit.cropRight * fitW
                                val b = imgTopPx + edit.cropBottom * fitH
                                val scrim = Color.Black.copy(alpha = 0.56f)

                                // Dim outside crop area
                                drawRect(scrim, Offset(imgLeftPx, imgTopPx), Size(fitW, (t - imgTopPx).coerceAtLeast(0f)))
                                drawRect(scrim, Offset(imgLeftPx, b), Size(fitW, (imgTopPx + fitH - b).coerceAtLeast(0f)))
                                drawRect(scrim, Offset(imgLeftPx, t), Size((l - imgLeftPx).coerceAtLeast(0f), (b - t).coerceAtLeast(0f)))
                                drawRect(scrim, Offset(r, t), Size((imgLeftPx + fitW - r).coerceAtLeast(0f), (b - t).coerceAtLeast(0f)))

                                // Rule-of-thirds grid lines
                                val gridColor = Color.White.copy(alpha = 0.32f)
                                val cwCrop = r - l
                                val chCrop = b - t
                                drawLine(gridColor, Offset(l + cwCrop / 3f, t), Offset(l + cwCrop / 3f, b), strokeWidth = 1.dp.toPx())
                                drawLine(gridColor, Offset(l + cwCrop * 2f / 3f, t), Offset(l + cwCrop * 2f / 3f, b), strokeWidth = 1.dp.toPx())
                                drawLine(gridColor, Offset(l, t + chCrop / 3f), Offset(r, t + chCrop / 3f), strokeWidth = 1.dp.toPx())
                                drawLine(gridColor, Offset(l, t + chCrop * 2f / 3f), Offset(r, t + chCrop * 2f / 3f), strokeWidth = 1.dp.toPx())

                                // Outer crisp border
                                drawRect(
                                    color = Color.White.copy(alpha = 0.85f),
                                    topLeft = Offset(l, t),
                                    size = Size(cwCrop, chCrop),
                                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5.dp.toPx())
                                )

                                // Bold iPhone-style L-corner handles
                                val cornerLen = 18.dp.toPx()
                                val cornerStroke = 3.5.dp.toPx()
                                drawLine(Color.White, Offset(l, t), Offset(l + cornerLen, t), cornerStroke)
                                drawLine(Color.White, Offset(l, t), Offset(l, t + cornerLen), cornerStroke)
                                drawLine(Color.White, Offset(r, t), Offset(r - cornerLen, t), cornerStroke)
                                drawLine(Color.White, Offset(r, t), Offset(r, t + cornerLen), cornerStroke)
                                drawLine(Color.White, Offset(l, b), Offset(l + cornerLen, b), cornerStroke)
                                drawLine(Color.White, Offset(l, b), Offset(l, b - cornerLen), cornerStroke)
                                drawLine(Color.White, Offset(r, b), Offset(r - cornerLen, b), cornerStroke)
                                drawLine(Color.White, Offset(r, b), Offset(r, b - cornerLen), cornerStroke)
                            }
                        }
                    }
                }
            }

            // Bottom Control Panel (Refined dark deck with spring height morph + tab transitions)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color(0xFF131316).copy(alpha = 0.86f))
                        .border(0.5.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(22.dp))
                        .animateContentSize(
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = 420f
                            )
                        )
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    AnimatedContent(
                        targetState = activeTab,
                        transitionSpec = {
                            (fadeIn(tween(180)) + slideInVertically(
                                animationSpec = spring(dampingRatio = 0.86f, stiffness = 460f),
                                initialOffsetY = { it / 10 }
                            )) togetherWith fadeOut(tween(110))
                        },
                        label = "editorTabPanel"
                    ) { tab ->
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            when (tab) {
                                PhotoEditorTab.ADJUST -> {
                                    val currentRaw = when (activeAdjust) {
                                        AdjustParam.EXPOSURE -> edit.exposure
                                        AdjustParam.BRIGHTNESS -> edit.brightness
                                        AdjustParam.CONTRAST -> edit.contrast
                                        AdjustParam.SATURATION -> edit.saturation
                                        AdjustParam.WARMTH -> edit.warmth
                                        AdjustParam.VIGNETTE -> edit.vignette
                                        AdjustParam.GRAIN -> edit.grain
                                    }
                                    val sliderVal = if (activeAdjust.isBipolar) (currentRaw + 1f) / 2f else currentRaw
                                    val displayNum = (currentRaw * 100f).roundToInt()

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = activeAdjust.label,
                                                color = Color.White,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            AnimatedVisibility(
                                                visible = activeAdjust == AdjustParam.GRAIN,
                                                enter = fadeIn(tween(150)) + scaleIn(initialScale = 0.9f),
                                                exit = fadeOut(tween(100)) + scaleOut(targetScale = 0.9f)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .bouncyClickable(pressedScale = 0.92f) {
                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            edit = edit.copy(grainColored = !edit.grainColored)
                                                        }
                                                        .clip(CircleShape)
                                                        .background(Color.White.copy(alpha = 0.14f))
                                                        .border(0.5.dp, Color(0xFFFFD60A).copy(alpha = 0.5f), CircleShape)
                                                        .padding(horizontal = 10.dp, vertical = 3.dp)
                                                ) {
                                                    Text(
                                                        text = if (edit.grainColored) "Warna" else "Monokrom",
                                                        color = Color(0xFFFFD60A),
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Medium
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = if (displayNum > 0) "+$displayNum" else "$displayNum",
                                            color = if (displayNum != 0) Color(0xFFFFD60A) else Color.White.copy(alpha = 0.55f),
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }

                                    LiquidGlassSlider(
                                        value = sliderVal,
                                        onValueChange = { v ->
                                            val mapped = if (activeAdjust.isBipolar) (v * 2f - 1f) else v
                                            edit = when (activeAdjust) {
                                                AdjustParam.EXPOSURE -> edit.copy(exposure = mapped)
                                                AdjustParam.BRIGHTNESS -> edit.copy(brightness = mapped)
                                                AdjustParam.CONTRAST -> edit.copy(contrast = mapped)
                                                AdjustParam.SATURATION -> edit.copy(saturation = mapped)
                                                AdjustParam.WARMTH -> edit.copy(warmth = mapped)
                                                AdjustParam.VIGNETTE -> edit.copy(vignette = mapped)
                                                AdjustParam.GRAIN -> edit.copy(grain = mapped)
                                            }
                                        },
                                        liquidGlassEnabled = liquidGlassEnabled,
                                        reduceDynamicBlur = reduceDynamicBlur,
                                        activeColor = Color(0xFFFFD60A),
                                        trackColor = Color.White.copy(alpha = 0.22f),
                                        surfaceColor = Color(0xFF1C1C1E),
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        AdjustParam.entries.forEach { param ->
                                            val paramVal = when (param) {
                                                AdjustParam.EXPOSURE -> edit.exposure
                                                AdjustParam.BRIGHTNESS -> edit.brightness
                                                AdjustParam.CONTRAST -> edit.contrast
                                                AdjustParam.SATURATION -> edit.saturation
                                                AdjustParam.WARMTH -> edit.warmth
                                                AdjustParam.VIGNETTE -> edit.vignette
                                                AdjustParam.GRAIN -> edit.grain
                                            }
                                            val selected = activeAdjust == param
                                            val modified = abs(paramVal) > 0.01f
                                            val pillBg by animateColorAsState(
                                                targetValue = if (selected) Color.White.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.07f),
                                                animationSpec = tween(150),
                                                label = "adjPillBg"
                                            )
                                            val pillBorder by animateColorAsState(
                                                targetValue = if (modified) Color(0xFFFFD60A) else Color.White.copy(alpha = if (selected) 0.55f else 0.12f),
                                                animationSpec = tween(150),
                                                label = "adjPillBorder"
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .bouncyClickable(pressedScale = 0.93f) {
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        activeAdjust = param
                                                    }
                                                    .clip(CircleShape)
                                                    .background(pillBg)
                                                    .border(
                                                        width = if (selected) 1.dp else 0.5.dp,
                                                        color = pillBorder,
                                                        shape = CircleShape
                                                    )
                                                    .padding(horizontal = 13.dp, vertical = 7.dp)
                                            ) {
                                                Text(
                                                    text = param.label,
                                                    color = if (modified) Color(0xFFFFD60A) else Color.White,
                                                    fontSize = 12.sp,
                                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                                )
                                            }
                                        }
                                    }
                                }

                                PhotoEditorTab.FILTERS -> {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        PhotoFilterPreset.entries.forEach { preset ->
                                            val selected = edit.filter == preset
                                            val chipBg by animateColorAsState(
                                                targetValue = if (selected) Color(0xFFFFD60A) else Color.White.copy(alpha = 0.11f),
                                                animationSpec = tween(160),
                                                label = "filterBg"
                                            )
                                            val chipText by animateColorAsState(
                                                targetValue = if (selected) Color.Black else Color.White,
                                                animationSpec = tween(160),
                                                label = "filterText"
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .bouncyClickable(pressedScale = 0.92f) {
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        edit = edit.copy(filter = preset)
                                                    }
                                                    .clip(RoundedCornerShape(15.dp))
                                                    .background(chipBg)
                                                    .padding(horizontal = 16.dp, vertical = 11.dp)
                                            ) {
                                                Text(
                                                    text = preset.label,
                                                    color = chipText,
                                                    fontSize = 13.sp,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                                )
                                            }
                                        }
                                    }
                                }

                                PhotoEditorTab.MARKUP -> {
                                    // Row 1: Undo / Redo / Clear + Spring Color Swatches (or Privacy Mosaic hint)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            val canUndo = edit.markupOps.isNotEmpty()
                                            val canRedo = redoStack.isNotEmpty()
                                            Box(
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .bouncyClickable(pressedScale = if (canUndo) 0.88f else 1f) {
                                                        if (!canUndo) return@bouncyClickable
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        val last = edit.markupOps.lastOrNull() ?: return@bouncyClickable
                                                        edit = edit.copy(markupOps = edit.markupOps.dropLast(1))
                                                        redoStack = redoStack + last
                                                    }
                                                    .clip(CircleShape)
                                                    .background(Color.White.copy(alpha = if (canUndo) 0.16f else 0.06f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    Icons.Rounded.Undo,
                                                    contentDescription = "Urungkan",
                                                    tint = Color.White.copy(alpha = if (canUndo) 1f else 0.30f),
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .bouncyClickable(pressedScale = if (canRedo) 0.88f else 1f) {
                                                        if (!canRedo) return@bouncyClickable
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        val next = redoStack.lastOrNull() ?: return@bouncyClickable
                                                        redoStack = redoStack.dropLast(1)
                                                        edit = edit.copy(markupOps = edit.markupOps + next)
                                                    }
                                                    .clip(CircleShape)
                                                    .background(Color.White.copy(alpha = if (canRedo) 0.16f else 0.06f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    Icons.Rounded.Redo,
                                                    contentDescription = "Ulangi",
                                                    tint = Color.White.copy(alpha = if (canRedo) 1f else 0.30f),
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            AnimatedVisibility(
                                                visible = canUndo,
                                                enter = fadeIn(tween(150)) + scaleIn(initialScale = 0.8f),
                                                exit = fadeOut(tween(100)) + scaleOut(targetScale = 0.8f)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(34.dp)
                                                        .bouncyClickable(pressedScale = 0.88f) {
                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            edit = edit.copy(markupOps = emptyList())
                                                            redoStack = emptyList()
                                                        }
                                                        .clip(CircleShape)
                                                        .background(Color(0xFFFF453A).copy(alpha = 0.22f)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        Icons.Rounded.DeleteOutline,
                                                        contentDescription = "Hapus semua coretan",
                                                        tint = Color(0xFFFF6961),
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }

                                        AnimatedContent(
                                            targetState = activeMarkupTool == MarkupTool.MOSAIC,
                                            transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(100)) },
                                            label = "markupSwatchOrHint"
                                        ) { isMosaic ->
                                            if (isMosaic) {
                                                Text(
                                                    text = "Usap area untuk sensor mosaik",
                                                    color = Color.White.copy(alpha = 0.72f),
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Medium
                                                )
                                            } else {
                                                Row(
                                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    MARKUP_SWATCHES.forEach { swatch ->
                                                        val isSelected = markupColor == swatch
                                                        val swatchSize by animateDpAsState(
                                                            targetValue = if (isSelected) 26.dp else 21.dp,
                                                            animationSpec = spring(dampingRatio = 0.65f, stiffness = 500f),
                                                            label = "swatchSize"
                                                        )
                                                        Box(
                                                            modifier = Modifier
                                                                .size(swatchSize)
                                                                .bouncyClickable(pressedScale = 0.88f) {
                                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                    markupColor = swatch
                                                                }
                                                                .clip(CircleShape)
                                                                .background(swatch)
                                                                .border(
                                                                    width = if (isSelected) 2.5.dp else 1.dp,
                                                                    color = if (isSelected) Color(0xFFFFD60A) else Color.White.copy(alpha = 0.45f),
                                                                    shape = CircleShape
                                                                )
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    // Row 2: Brush / Text Size Slider with live animated preview dot
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = if (activeMarkupTool == MarkupTool.TEXT) "Ukuran Teks" else "Ukuran",
                                            color = Color.White.copy(alpha = 0.78f),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                        LiquidGlassSlider(
                                            value = markupSize,
                                            onValueChange = { markupSize = it },
                                            liquidGlassEnabled = liquidGlassEnabled,
                                            reduceDynamicBlur = reduceDynamicBlur,
                                            activeColor = Color(0xFFFFD60A),
                                            trackColor = Color.White.copy(alpha = 0.22f),
                                            surfaceColor = Color(0xFF1C1C1E),
                                            modifier = Modifier.weight(1f)
                                        )
                                        val dotDp by animateDpAsState(
                                            targetValue = (6f + markupSize * 12f).dp,
                                            animationSpec = spring(dampingRatio = 0.8f, stiffness = 520f),
                                            label = "brushDotSize"
                                        )
                                        Box(
                                            modifier = Modifier.size(20.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(dotDp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (activeMarkupTool == MarkupTool.MOSAIC) Color(0xFFFFD60A)
                                                        else markupColor
                                                    )
                                                    .border(0.5.dp, Color.White.copy(alpha = 0.5f), CircleShape)
                                            )
                                        }
                                    }

                                    // Row 3: Markup Tool Selector Pills
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        MarkupTool.entries.forEach { tool ->
                                            val selected = activeMarkupTool == tool
                                            val toolIcon = when (tool) {
                                                MarkupTool.PEN -> Icons.Rounded.Edit
                                                MarkupTool.HIGHLIGHTER -> Icons.Rounded.Brush
                                                MarkupTool.MOSAIC -> Icons.Rounded.GridOn
                                                MarkupTool.ARROW -> Icons.Rounded.NorthEast
                                                MarkupTool.TEXT -> Icons.Rounded.Title
                                            }
                                            val toolBg by animateColorAsState(
                                                targetValue = if (selected) Color(0xFFFFD60A) else Color.White.copy(alpha = 0.09f),
                                                animationSpec = tween(150),
                                                label = "toolBg"
                                            )
                                            val toolTint by animateColorAsState(
                                                targetValue = if (selected) Color.Black else Color.White,
                                                animationSpec = tween(150),
                                                label = "toolTint"
                                            )
                                            Row(
                                                modifier = Modifier
                                                    .bouncyClickable(pressedScale = 0.92f) {
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        activeMarkupTool = tool
                                                    }
                                                    .clip(CircleShape)
                                                    .background(toolBg)
                                                    .padding(horizontal = 13.dp, vertical = 7.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Icon(
                                                    imageVector = toolIcon,
                                                    contentDescription = tool.label,
                                                    tint = toolTint,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = tool.label,
                                                    color = toolTint,
                                                    fontSize = 12.sp,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                                )
                                            }
                                        }
                                    }
                                }

                                PhotoEditorTab.CROP -> {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .bouncyClickable(pressedScale = 0.90f) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    edit = edit.copy(
                                                        rotationDeg = (edit.rotationDeg + if (edit.flipH) 270 else 90) % 360,
                                                        cropLeft = 0f, cropTop = 0f, cropRight = 1f, cropBottom = 1f,
                                                        markupOps = rotateMarkupOps90Cw(edit.markupOps)
                                                    )
                                                    redoStack = emptyList()
                                                    activeAspect = CropAspect.FREE
                                                }
                                                .clip(CircleShape)
                                                .background(Color.White.copy(alpha = 0.12f))
                                                .border(0.5.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                                                .padding(horizontal = 16.dp, vertical = 9.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(Icons.Rounded.Rotate90DegreesCw, null, tint = Color.White, modifier = Modifier.size(18.dp))
                                                Text("Putar 90°", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                            }
                                        }

                                        Box(
                                            modifier = Modifier
                                                .bouncyClickable(pressedScale = 0.90f) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    edit = edit.copy(
                                                        flipH = !edit.flipH,
                                                        cropLeft = 1f - edit.cropRight,
                                                        cropRight = 1f - edit.cropLeft,
                                                        markupOps = flipMarkupOpsHorizontal(edit.markupOps)
                                                    )
                                                    redoStack = emptyList()
                                                }
                                                .clip(CircleShape)
                                                .background(Color.White.copy(alpha = 0.12f))
                                                .border(0.5.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                                                .padding(horizontal = 16.dp, vertical = 9.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(Icons.Rounded.Flip, null, tint = Color.White, modifier = Modifier.size(18.dp))
                                                Text("Balik", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        CropAspect.entries.forEach { aspect ->
                                            val selected = activeAspect == aspect
                                            val aspectBg by animateColorAsState(
                                                targetValue = if (selected) Color(0xFFFFD60A) else Color.White.copy(alpha = 0.10f),
                                                animationSpec = tween(150),
                                                label = "aspectBg"
                                            )
                                            val aspectText by animateColorAsState(
                                                targetValue = if (selected) Color.Black else Color.White,
                                                animationSpec = tween(150),
                                                label = "aspectText"
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .bouncyClickable(pressedScale = 0.92f) {
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        if (aspect == CropAspect.FREE) {
                                                            activeAspect = CropAspect.FREE
                                                            edit = edit.copy(cropLeft = 0f, cropTop = 0f, cropRight = 1f, cropBottom = 1f)
                                                        } else {
                                                            applyAspectPreset(aspect)
                                                        }
                                                    }
                                                    .clip(CircleShape)
                                                    .background(aspectBg)
                                                    .padding(horizontal = 14.dp, vertical = 7.dp)
                                            ) {
                                                Text(
                                                    text = aspect.label,
                                                    color = aspectText,
                                                    fontSize = 12.sp,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Bottom Mode Selector Pill (Liquid Glass, compact 4-tab layout)
                Row(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .shadow(14.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.5f))
                        .liquidGlass(
                            hazeState = hazeState,
                            liquidGlassEnabled = liquidGlassEnabled,
                            reduceDynamicBlur = reduceDynamicBlur,
                            shape = CircleShape,
                            darkOverride = true
                        )
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 6.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PhotoEditorTab.entries.forEach { tab ->
                        val selected = activeTab == tab
                        val tabIcon = when (tab) {
                            PhotoEditorTab.ADJUST -> Icons.Rounded.Tune
                            PhotoEditorTab.FILTERS -> Icons.Rounded.AutoFixHigh
                            PhotoEditorTab.MARKUP -> Icons.Rounded.Draw
                            PhotoEditorTab.CROP -> Icons.Rounded.Crop
                        }
                        val tabBg by animateColorAsState(
                            targetValue = if (selected) Color.White.copy(alpha = 0.22f) else Color.Transparent,
                            animationSpec = tween(160),
                            label = "tabBg"
                        )
                        val iconTint by animateColorAsState(
                            targetValue = if (selected) Color(0xFFFFD60A) else Color.White.copy(alpha = 0.72f),
                            animationSpec = tween(160),
                            label = "tabIconTint"
                        )
                        val labelColor by animateColorAsState(
                            targetValue = if (selected) Color.White else Color.White.copy(alpha = 0.72f),
                            animationSpec = tween(160),
                            label = "tabLabelColor"
                        )
                        Row(
                            modifier = Modifier
                                .bouncyClickable(pressedScale = 0.93f) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    activeTab = tab
                                }
                                .clip(CircleShape)
                                .background(tabBg)
                                .padding(horizontal = 11.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = tabIcon,
                                contentDescription = tab.label,
                                tint = iconTint,
                                modifier = Modifier.size(17.dp)
                            )
                            Text(
                                text = tab.label,
                                color = labelColor,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                            )
                        }
                    }
                }
            }
        }

        // Smooth Spring-Animated Text Callout Overlay (Add / Edit / Delete Text)
        AnimatedVisibility(
            visible = pendingTextPos != null,
            enter = fadeIn(tween(160)),
            exit = fadeOut(tween(120)),
            modifier = Modifier.fillMaxSize()
        ) {
            val isEditingExisting = editingTextIndex in edit.markupOps.indices
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.56f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { dismissTextOverlay() },
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color(0xFF1C1C1E))
                        .border(0.75.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(24.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {} // absorb clicks inside card
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isEditingExisting) "Edit Teks" else "Tambah Teks",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (isEditingExisting) {
                            Box(
                                modifier = Modifier
                                    .bouncyClickable(pressedScale = 0.90f) {
                                        val idx = editingTextIndex
                                        if (idx in edit.markupOps.indices) {
                                            val mutable = edit.markupOps.toMutableList()
                                            mutable.removeAt(idx)
                                            edit = edit.copy(markupOps = mutable)
                                            redoStack = emptyList()
                                        }
                                        dismissTextOverlay()
                                    }
                                    .clip(CircleShape)
                                    .background(Color(0xFFFF453A).copy(alpha = 0.20f))
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = "Hapus",
                                    color = Color(0xFFFF6961),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = draftText,
                        onValueChange = { if (it.length <= 60) draftText = it },
                        placeholder = { Text("Tulis catatan singkat...", color = Color.White.copy(alpha = 0.45f)) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Color(0xFFFFD60A),
                            unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
                            cursorColor = Color(0xFFFFD60A)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .bouncyClickable(pressedScale = 0.92f) { draftTextBg = !draftTextBg }
                                .clip(CircleShape)
                                .background(if (draftTextBg) Color(0xFFFFD60A).copy(alpha = 0.22f) else Color.White.copy(alpha = 0.08f))
                                .border(
                                    0.75.dp,
                                    if (draftTextBg) Color(0xFFFFD60A) else Color.White.copy(alpha = 0.2f),
                                    CircleShape
                                )
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = if (draftTextBg) "Latar: Aktif" else "Latar: Polos",
                                color = if (draftTextBg) Color(0xFFFFD60A) else Color.White.copy(alpha = 0.8f),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .bouncyClickable(pressedScale = 0.92f) { dismissTextOverlay() }
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.12f))
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text("Batal", color = Color.White, fontSize = 13.sp)
                            }
                            val canCommit = draftText.trim().isNotEmpty()
                            Box(
                                modifier = Modifier
                                    .bouncyClickable(pressedScale = if (canCommit) 0.92f else 1f) {
                                        val clean = draftText.trim()
                                        val pos = pendingTextPos ?: return@bouncyClickable
                                        if (clean.isEmpty()) return@bouncyClickable
                                        val idx = editingTextIndex
                                        if (idx in edit.markupOps.indices && edit.markupOps[idx] is MarkupOp.TextLabel) {
                                            val existing = edit.markupOps[idx] as MarkupOp.TextLabel
                                            val mutable = edit.markupOps.toMutableList()
                                            mutable[idx] = existing.copy(
                                                text = clean,
                                                colorArgb = markupColor.toArgb(),
                                                sizeNorm = strokeWidthNormFor(MarkupTool.TEXT, markupSize),
                                                withBackground = draftTextBg
                                            )
                                            edit = edit.copy(markupOps = mutable)
                                            redoStack = emptyList()
                                        } else {
                                            pushMarkupOp(
                                                MarkupOp.TextLabel(
                                                    position = pos,
                                                    text = clean,
                                                    colorArgb = markupColor.toArgb(),
                                                    sizeNorm = strokeWidthNormFor(MarkupTool.TEXT, markupSize),
                                                    withBackground = draftTextBg
                                                )
                                            )
                                        }
                                        dismissTextOverlay()
                                    }
                                    .clip(CircleShape)
                                    .background(if (canCommit) Color(0xFFFFD60A) else Color.White.copy(alpha = 0.16f))
                                    .padding(horizontal = 16.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = if (isEditingExisting) "Simpan" else "Tambah",
                                    color = if (canCommit) Color.Black else Color.White.copy(alpha = 0.45f),
                                    fontSize = 13.sp,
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

private fun strokeWidthNormFor(tool: MarkupTool, slider: Float): Float {
    val s = slider.coerceIn(0f, 1f)
    return when (tool) {
        MarkupTool.PEN -> 0.005f + s * 0.022f
        MarkupTool.HIGHLIGHTER -> 0.018f + s * 0.046f
        MarkupTool.MOSAIC -> 0.028f + s * 0.070f
        MarkupTool.ARROW -> 0.006f + s * 0.020f
        MarkupTool.TEXT -> 0.036f + s * 0.044f
    }
}

private fun rotatePoint90Cw(p: Offset): Offset = Offset(1f - p.y, p.x)

private fun rotateMarkupOps90Cw(ops: List<MarkupOp>): List<MarkupOp> = ops.map { op ->
    when (op) {
        is MarkupOp.Stroke -> op.copy(points = op.points.map(::rotatePoint90Cw))
        is MarkupOp.Arrow -> op.copy(start = rotatePoint90Cw(op.start), end = rotatePoint90Cw(op.end))
        is MarkupOp.TextLabel -> op.copy(position = rotatePoint90Cw(op.position))
    }
}

private fun flipPointH(p: Offset): Offset = Offset(1f - p.x, p.y)

private fun flipMarkupOpsHorizontal(ops: List<MarkupOp>): List<MarkupOp> = ops.map { op ->
    when (op) {
        is MarkupOp.Stroke -> op.copy(points = op.points.map(::flipPointH))
        is MarkupOp.Arrow -> op.copy(start = flipPointH(op.start), end = flipPointH(op.end))
        is MarkupOp.TextLabel -> op.copy(position = flipPointH(op.position))
    }
}

/**
 * Generates a deterministic, seamless tileable analog film grain texture (256x256).
 * Uses an Irwin-Hall bell-curve distribution (sum of 3 uniform samples) for organic
 * photographic grain instead of harsh digital static. Works identically on GPU preview
 * and CPU software Canvas export.
 */
private fun generateGrainTileBitmap(size: Int, colored: Boolean): Bitmap {
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val pixels = IntArray(size * size)
    var state = if (colored) 0x7A4D2B19 else 0x5F3759DF

    fun nextUnit(): Float {
        state = state xor (state shl 13)
        state = state xor (state ushr 17)
        state = state xor (state shl 5)
        return ((state ushr 8) and 0xFFFFFF).toFloat() / 16777216f
    }

    fun nextBell(): Float = (nextUnit() + nextUnit() + nextUnit()) / 1.5f - 1f

    for (i in pixels.indices) {
        if (!colored) {
            val n = nextBell()
            val alpha = (abs(n) * 235f).roundToInt().coerceIn(0, 255)
            val luma = if (n >= 0f) 255 else 0
            pixels[i] = (alpha shl 24) or (luma shl 16) or (luma shl 8) or luma
        } else {
            val nr = nextBell()
            val ng = nextBell()
            val nb = nextBell()
            val mag = maxOf(abs(nr), maxOf(abs(ng), abs(nb)))
            val alpha = (mag * 225f).roundToInt().coerceIn(0, 255)
            val r = if (nr >= 0f) 255 else 24
            val g = if (ng >= 0f) 255 else 24
            val b = if (nb >= 0f) 255 else 24
            pixels[i] = (alpha shl 24) or (r shl 16) or (g shl 8) or b
        }
    }
    bmp.setPixels(pixels, 0, size, 0, 0, size, size)
    return bmp
}

/**
 * Creates a crisp, hard-block pixelated mosaic copy of [src] using nearest-neighbor
 * upscaling (filter = false). Fast (<5ms), zero external deps, irreversible privacy censor.
 */
private fun createPixelatedBitmap(src: Bitmap): Bitmap {
    val w = src.width.coerceAtLeast(1)
    val h = src.height.coerceAtLeast(1)
    val blocksOnShortSide = 30f
    val scale = (blocksOnShortSide / minOf(w, h).toFloat()).coerceIn(0.015f, 0.25f)
    val smallW = (w * scale).roundToInt().coerceAtLeast(6)
    val smallH = (h * scale).roundToInt().coerceAtLeast(6)
    val tiny = Bitmap.createScaledBitmap(src, smallW, smallH, true)
    val mosaic = Bitmap.createScaledBitmap(tiny, w, h, false)
    if (tiny != mosaic && tiny != src) tiny.recycle()
    return mosaic
}

/**
 * Shared 1:1 markup renderer used by BOTH Compose live preview and full-res gallery export.
 * Guarantees exact pixel parity for Pen, Highlighter, Privacy Mosaic, Arrow, and Text.
 */
private fun drawMarkupOpsOnNativeCanvas(
    canvas: Canvas,
    ops: List<MarkupOp>,
    imgLeft: Float,
    imgTop: Float,
    imgWidth: Float,
    imgHeight: Float,
    mosaicBitmap: Bitmap?,
    mosaicColorFilter: ColorMatrixColorFilter?
) {
    if (ops.isEmpty() || imgWidth <= 1f || imgHeight <= 1f) return
    val refDim = minOf(imgWidth, imgHeight)
    val imgRect = RectF(imgLeft, imgTop, imgLeft + imgWidth, imgTop + imgHeight)

    canvas.save()
    canvas.clipRect(imgRect)

    val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    val mosaicStampPaint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
        xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        colorFilter = mosaicColorFilter
    }
    val path = AndroidPath()

    fun buildSmoothPath(points: List<Offset>) {
        path.reset()
        if (points.isEmpty()) return
        val firstX = imgLeft + points[0].x * imgWidth
        val firstY = imgTop + points[0].y * imgHeight
        path.moveTo(firstX, firstY)
        if (points.size == 1) {
            path.lineTo(firstX + 0.5f, firstY + 0.5f)
            return
        }
        for (i in 1 until points.size) {
            val prevX = imgLeft + points[i - 1].x * imgWidth
            val prevY = imgTop + points[i - 1].y * imgHeight
            val curX = imgLeft + points[i].x * imgWidth
            val curY = imgTop + points[i].y * imgHeight
            val midX = (prevX + curX) * 0.5f
            val midY = (prevY + curY) * 0.5f
            path.quadTo(prevX, prevY, midX, midY)
        }
        val last = points.last()
        path.lineTo(imgLeft + last.x * imgWidth, imgTop + last.y * imgHeight)
    }

    for (op in ops) {
        when (op) {
            is MarkupOp.Stroke -> {
                if (op.points.isEmpty()) continue
                val strokePx = (op.widthNorm * refDim).coerceAtLeast(2f)
                buildSmoothPath(op.points)

                when (op.tool) {
                    MarkupTool.MOSAIC -> {
                        if (mosaicBitmap != null && !mosaicBitmap.isRecycled) {
                            val layer = canvas.saveLayer(imgRect, null)
                            strokePaint.color = android.graphics.Color.WHITE
                            strokePaint.alpha = 255
                            strokePaint.strokeWidth = strokePx
                            canvas.drawPath(path, strokePaint)
                            canvas.drawBitmap(mosaicBitmap, null, imgRect, mosaicStampPaint)
                            canvas.restoreToCount(layer)
                        }
                    }
                    MarkupTool.HIGHLIGHTER -> {
                        strokePaint.color = op.colorArgb
                        strokePaint.alpha = 112
                        strokePaint.strokeWidth = strokePx
                        canvas.drawPath(path, strokePaint)
                    }
                    else -> {
                        strokePaint.color = op.colorArgb
                        strokePaint.alpha = 255
                        strokePaint.strokeWidth = strokePx
                        canvas.drawPath(path, strokePaint)
                    }
                }
            }

            is MarkupOp.Arrow -> {
                val sx = imgLeft + op.start.x * imgWidth
                val sy = imgTop + op.start.y * imgHeight
                val ex = imgLeft + op.end.x * imgWidth
                val ey = imgTop + op.end.y * imgHeight
                val len = hypot(ex - sx, ey - sy)
                if (len < 2f) continue

                val strokePx = (op.widthNorm * refDim).coerceAtLeast(3f)
                val headLen = (strokePx * 3.4f).coerceAtMost(len * 0.55f)
                val angle = atan2(ey - sy, ex - sx)
                val wingAngle = 0.52 // ~30 deg

                strokePaint.color = op.colorArgb
                strokePaint.alpha = 255
                strokePaint.strokeWidth = strokePx

                canvas.drawLine(sx, sy, ex, ey, strokePaint)

                val wx1 = ex - headLen * cos(angle - wingAngle).toFloat()
                val wy1 = ey - headLen * sin(angle - wingAngle).toFloat()
                val wx2 = ex - headLen * cos(angle + wingAngle).toFloat()
                val wy2 = ey - headLen * sin(angle + wingAngle).toFloat()
                canvas.drawLine(ex, ey, wx1, wy1, strokePaint)
                canvas.drawLine(ex, ey, wx2, wy2, strokePaint)
            }

            is MarkupOp.TextLabel -> {
                val cx = imgLeft + op.position.x * imgWidth
                val cy = imgTop + op.position.y * imgHeight
                val textSizePx = (op.sizeNorm * refDim).coerceAtLeast(18f)

                val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = op.colorArgb
                    textSize = textSizePx
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                    if (!op.withBackground) {
                        setShadowLayer(textSizePx * 0.14f, 0f, textSizePx * 0.06f, android.graphics.Color.argb(190, 0, 0, 0))
                    }
                }
                val fm = textPaint.fontMetrics
                val textW = textPaint.measureText(op.text)
                val textH = fm.descent - fm.ascent
                val baselineY = cy - (fm.ascent + fm.descent) * 0.5f

                if (op.withBackground) {
                    val padH = textSizePx * 0.48f
                    val padV = textSizePx * 0.24f
                    val pillRect = RectF(
                        cx - textW * 0.5f - padH,
                        cy - textH * 0.5f - padV,
                        cx + textW * 0.5f + padH,
                        cy + textH * 0.5f + padV
                    )
                    val isDarkText = android.graphics.Color.red(op.colorArgb) < 40 &&
                        android.graphics.Color.green(op.colorArgb) < 40 &&
                        android.graphics.Color.blue(op.colorArgb) < 40
                    fillPaint.color = if (isDarkText) {
                        android.graphics.Color.argb(228, 255, 255, 255)
                    } else {
                        android.graphics.Color.argb(196, 18, 18, 20)
                    }
                    val corner = textSizePx * 0.36f
                    canvas.drawRoundRect(pillRect, corner, corner, fillPaint)
                }

                canvas.drawText(op.text, cx, baselineY, textPaint)
            }
        }
    }

    canvas.restore()
}

private fun buildPhotoColorMatrix(edit: PhotoEditState): ColorMatrix {
    val result = ColorMatrix()

    // 1. Filter preset base
    when (edit.filter) {
        PhotoFilterPreset.ORIGINAL -> Unit
        PhotoFilterPreset.VIVID -> {
            val sat = ColorMatrix().apply { setSaturation(1.38f) }
            val con = contrastMatrix(1.12f, 4f)
            result.postConcat(sat)
            result.postConcat(con)
        }
        PhotoFilterPreset.WARM -> {
            result.postConcat(
                ColorMatrix(
                    floatArrayOf(
                        1.10f, 0f, 0f, 0f, 8f,
                        0f, 1.03f, 0f, 0f, 4f,
                        0f, 0f, 0.88f, 0f, -6f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }
        PhotoFilterPreset.COOL -> {
            result.postConcat(
                ColorMatrix(
                    floatArrayOf(
                        0.90f, 0f, 0f, 0f, -4f,
                        0f, 1.01f, 0f, 0f, 2f,
                        0f, 0f, 1.14f, 0f, 10f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }
        PhotoFilterPreset.DRAMATIC -> {
            val sat = ColorMatrix().apply { setSaturation(0.75f) }
            val con = contrastMatrix(1.28f, -10f)
            result.postConcat(sat)
            result.postConcat(con)
        }
        PhotoFilterPreset.MONO -> {
            val sat = ColorMatrix().apply { setSaturation(0f) }
            result.postConcat(sat)
        }
        PhotoFilterPreset.NOIR -> {
            val sat = ColorMatrix().apply { setSaturation(0f) }
            val con = contrastMatrix(1.36f, -16f)
            result.postConcat(sat)
            result.postConcat(con)
        }
        PhotoFilterPreset.FILM -> {
            val sat = ColorMatrix().apply { setSaturation(0.88f) }
            val filmTint = ColorMatrix(
                floatArrayOf(
                    1.06f, 0.02f, 0f, 0f, 10f,
                    0f, 1.02f, 0.02f, 0f, 8f,
                    0f, 0f, 0.94f, 0f, 14f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            result.postConcat(sat)
            result.postConcat(filmTint)
        }
    }

    // 2. Exposure (multiplicative gain)
    if (abs(edit.exposure) > 0.005f) {
        val gain = (1f + edit.exposure * 0.65f).coerceIn(0.35f, 1.85f)
        result.postConcat(
            ColorMatrix(
                floatArrayOf(
                    gain, 0f, 0f, 0f, 0f,
                    0f, gain, 0f, 0f, 0f,
                    0f, 0f, gain, 0f, 0f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
    }

    // 3. Contrast & Brightness
    if (abs(edit.contrast) > 0.005f || abs(edit.brightness) > 0.005f) {
        val c = (1f + edit.contrast * 0.75f).coerceIn(0.35f, 1.85f)
        val b = edit.brightness * 90f
        result.postConcat(contrastMatrix(c, b))
    }

    // 4. Saturation
    if (abs(edit.saturation) > 0.005f) {
        val s = (1f + edit.saturation).coerceIn(0f, 2f)
        val sat = ColorMatrix().apply { setSaturation(s) }
        result.postConcat(sat)
    }

    // 5. Warmth (R up / B down or vice versa)
    if (abs(edit.warmth) > 0.005f) {
        val w = edit.warmth
        result.postConcat(
            ColorMatrix(
                floatArrayOf(
                    1f + w * 0.16f, 0f, 0f, 0f, w * 14f,
                    0f, 1f + w * 0.03f, 0f, 0f, w * 3f,
                    0f, 0f, 1f - w * 0.16f, 0f, -w * 14f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
    }

    return result
}

private fun contrastMatrix(contrast: Float, brightnessOffset: Float): ColorMatrix {
    val translate = (-0.5f * contrast + 0.5f) * 255f + brightnessOffset
    return ColorMatrix(
        floatArrayOf(
            contrast, 0f, 0f, 0f, translate,
            0f, contrast, 0f, 0f, translate,
            0f, 0f, contrast, 0f, translate,
            0f, 0f, 0f, 1f, 0f
        )
    )
}

private fun transformBitmap(src: Bitmap, rotationDeg: Int, flipH: Boolean): Bitmap {
    val m = Matrix()
    if (rotationDeg % 360 != 0) m.postRotate(rotationDeg.toFloat())
    if (flipH) m.postScale(-1f, 1f)
    return Bitmap.createBitmap(src, 0, 0, src.width, src.height, m, true)
}

private fun loadOrientedBitmap(context: Context, uri: Uri, maxDim: Int): Bitmap? {
    return runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        val rawW = bounds.outWidth
        val rawH = bounds.outHeight
        if (rawW <= 0 || rawH <= 0) return null

        var sample = 1
        if (maxDim > 0) {
            while (rawW / sample > maxDim || rawH / sample > maxDim) {
                sample *= 2
            }
        }
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, opts)
        } ?: return null

        val exifOrientation = context.contentResolver.openInputStream(uri)?.use { stream ->
            ExifInterface(stream).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        } ?: ExifInterface.ORIENTATION_NORMAL

        val matrix = Matrix()
        when (exifOrientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> { matrix.postRotate(90f); matrix.postScale(-1f, 1f) }
            ExifInterface.ORIENTATION_TRANSVERSE -> { matrix.postRotate(270f); matrix.postScale(-1f, 1f) }
        }
        if (matrix.isIdentity) decoded
        else {
            val rotated = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
            if (rotated != decoded) decoded.recycle()
            rotated
        }
    }.getOrNull()
}

private suspend fun saveEditedPhotoToGallery(
    context: Context,
    sourceUri: Uri,
    edit: PhotoEditState
): Boolean = withContext(Dispatchers.IO) {
    runCatching {
        val base = loadOrientedBitmap(context, sourceUri, maxDim = 3840) ?: return@withContext false
        val oriented = if (edit.rotationDeg % 360 == 0 && !edit.flipH) base
        else {
            val t = transformBitmap(base, edit.rotationDeg, edit.flipH)
            if (t != base) base.recycle()
            t
        }

        // Step 1: Render ColorMatrix + Film Grain + Markup on full oriented canvas
        // so normalized markup coordinates align 1:1 with preview even when cropped.
        val fullCanvasBitmap = Bitmap.createBitmap(oriented.width, oriented.height, Bitmap.Config.ARGB_8888)
        val fullCanvas = Canvas(fullCanvasBitmap)
        val colorPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(buildPhotoColorMatrix(edit))
        }
        fullCanvas.drawBitmap(oriented, 0f, 0f, colorPaint)
        oriented.recycle()

        // Pre-build mosaic source BEFORE grain/vignette so mosaic blocks match preview 1:1
        val hasMosaic = edit.markupOps.any { it is MarkupOp.Stroke && it.tool == MarkupTool.MOSAIC }
        val mosaicFull = if (hasMosaic) createPixelatedBitmap(fullCanvasBitmap) else null

        // Step 2: Organic Film Grain / Noise (scaled proportionally to full-res dimensions)
        if (edit.grain > 0.005f) {
            val grainTile = generateGrainTileBitmap(size = 256, colored = edit.grainColored)
            try {
                val grainScale = (maxOf(fullCanvasBitmap.width, fullCanvasBitmap.height) / 1080f).coerceIn(0.6f, 3.2f)
                val shaderMatrix = Matrix().apply { setScale(grainScale, grainScale) }
                val grainShader = BitmapShader(grainTile, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT).apply {
                    setLocalMatrix(shaderMatrix)
                }
                val grainPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = grainShader
                    alpha = (edit.grain * 118f).roundToInt().coerceIn(0, 145)
                }
                fullCanvas.drawRect(0f, 0f, fullCanvasBitmap.width.toFloat(), fullCanvasBitmap.height.toFloat(), grainPaint)
            } finally {
                grainTile.recycle()
            }
        }

        // Step 3: Vignette (before crop for 1:1 WYSIWYG parity with live preview)
        if (edit.vignette > 0.01f) {
            val radius = (maxOf(fullCanvasBitmap.width, fullCanvasBitmap.height) * 0.72f).coerceAtLeast(1f)
            val vigPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    fullCanvasBitmap.width / 2f,
                    fullCanvasBitmap.height / 2f,
                    radius,
                    intArrayOf(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.argb((edit.vignette * 200f).roundToInt().coerceIn(0, 220), 0, 0, 0)
                    ),
                    floatArrayOf(0.45f, 1.0f),
                    Shader.TileMode.CLAMP
                )
            }
            fullCanvas.drawRect(0f, 0f, fullCanvasBitmap.width.toFloat(), fullCanvasBitmap.height.toFloat(), vigPaint)
        }

        // Step 4: Markup (Pen, Highlighter, Irreversible Privacy Mosaic, Arrow, Text)
        try {
            if (edit.markupOps.isNotEmpty()) {
                drawMarkupOpsOnNativeCanvas(
                    canvas = fullCanvas,
                    ops = edit.markupOps,
                    imgLeft = 0f,
                    imgTop = 0f,
                    imgWidth = fullCanvasBitmap.width.toFloat(),
                    imgHeight = fullCanvasBitmap.height.toFloat(),
                    mosaicBitmap = mosaicFull,
                    mosaicColorFilter = null
                )
            }
        } finally {
            mosaicFull?.recycle()
        }

        // Step 5: Apply Crop
        val cx = (edit.cropLeft * fullCanvasBitmap.width).roundToInt().coerceIn(0, fullCanvasBitmap.width - 1)
        val cy = (edit.cropTop * fullCanvasBitmap.height).roundToInt().coerceIn(0, fullCanvasBitmap.height - 1)
        val cw = ((edit.cropRight - edit.cropLeft) * fullCanvasBitmap.width).roundToInt().coerceIn(1, fullCanvasBitmap.width - cx)
        val ch = ((edit.cropBottom - edit.cropTop) * fullCanvasBitmap.height).roundToInt().coerceIn(1, fullCanvasBitmap.height - cy)

        val outBitmap = if (cx == 0 && cy == 0 && cw == fullCanvasBitmap.width && ch == fullCanvasBitmap.height) {
            fullCanvasBitmap
        } else {
            val cropped = Bitmap.createBitmap(fullCanvasBitmap, cx, cy, cw, ch)
            if (cropped != fullCanvasBitmap) fullCanvasBitmap.recycle()
            cropped
        }

        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(Date())
        val fileName = "Framr_Edit_$stamp.jpg"

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Framr")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val insertedUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                if (insertedUri != null) {
                    val compressed = resolver.openOutputStream(insertedUri)?.use { out ->
                        outBitmap.compress(Bitmap.CompressFormat.JPEG, 96, out)
                    } ?: false
                    if (compressed) {
                        values.clear()
                        values.put(MediaStore.Images.Media.IS_PENDING, 0)
                        resolver.update(insertedUri, values, null, null)
                        true
                    } else {
                        resolver.delete(insertedUri, null, null)
                        false
                    }
                } else false
            } else {
                val dir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                    "Framr"
                )
                if (!dir.exists()) dir.mkdirs()
                val outFile = File(dir, fileName)
                val compressed = FileOutputStream(outFile).use { out ->
                    outBitmap.compress(Bitmap.CompressFormat.JPEG, 96, out)
                }
                if (compressed) {
                    MediaScannerConnection.scanFile(context, arrayOf(outFile.absolutePath), arrayOf("image/jpeg"), null)
                    true
                } else {
                    outFile.delete()
                    false
                }
            }
        } finally {
            outBitmap.recycle()
        }
    }.getOrDefault(false)
}
