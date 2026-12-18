package com.app.framr.ui.screens

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.media.ExifInterface
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.Rotate90DegreesCw
import androidx.compose.material.icons.rounded.Tune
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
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
import kotlin.math.min
import kotlin.math.roundToInt

private enum class PhotoEditorTab(val label: String) {
    ADJUST("Sesuaikan"),
    FILTERS("Filter"),
    CROP("Potong")
}

private enum class AdjustParam(val label: String, val isBipolar: Boolean) {
    EXPOSURE("Eksposur", true),
    BRIGHTNESS("Kecerahan", true),
    CONTRAST("Kontras", true),
    SATURATION("Saturasi", true),
    WARMTH("Hangat", true),
    VIGNETTE("Vignette", false)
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

private enum class CropAspect(val label: String, val ratio: Float?) {
    FREE("Bebas", null),
    SQUARE("1:1", 1f),
    FOUR_THREE("4:3", 4f / 3f),
    SIXTEEN_NINE("16:9", 16f / 9f),
    NINE_SIXTEEN("9:16", 9f / 16f)
}

private data class PhotoEditState(
    val exposure: Float = 0f,     // -1f..1f
    val brightness: Float = 0f,   // -1f..1f
    val contrast: Float = 0f,     // -1f..1f
    val saturation: Float = 0f,   // -1f..1f
    val warmth: Float = 0f,       // -1f..1f
    val vignette: Float = 0f,     // 0f..1f
    val filter: PhotoFilterPreset = PhotoFilterPreset.ORIGINAL,
    val rotationDeg: Int = 0,     // 0, 90, 180, 270
    val flipH: Boolean = false,
    val cropLeft: Float = 0f,     // normalized 0..1 on oriented image
    val cropTop: Float = 0f,
    val cropRight: Float = 1f,
    val cropBottom: Float = 1f
) {
    val isEdited: Boolean
        get() = abs(exposure) > 0.005f ||
            abs(brightness) > 0.005f ||
            abs(contrast) > 0.005f ||
            abs(saturation) > 0.005f ||
            abs(warmth) > 0.005f ||
            vignette > 0.005f ||
            filter != PhotoFilterPreset.ORIGINAL ||
            rotationDeg % 360 != 0 ||
            flipH ||
            cropLeft > 0.005f ||
            cropTop > 0.005f ||
            cropRight < 0.995f ||
            cropBottom < 0.995f
}

/**
 * Clean, simple iPhone-style Photo Editor with iOS 26 Liquid Glass controls:
 * Adjust (Exposure/Brightness/Contrast/Saturation/Warmth/Vignette), Filters, and Visual Crop/Rotate/Flip.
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
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val hazeState = remember { HazeState() }

    var previewBitmap by remember(item.uri) { mutableStateOf<Bitmap?>(null) }
    var isSaving by remember { mutableStateOf(false) }
    var activeTab by remember { mutableStateOf(PhotoEditorTab.ADJUST) }
    var activeAdjust by remember { mutableStateOf(AdjustParam.EXPOSURE) }
    var activeAspect by remember { mutableStateOf(CropAspect.FREE) }
    var edit by remember(item.uri) { mutableStateOf(PhotoEditState()) }

    LaunchedEffect(item.uri) {
        previewBitmap = withContext(Dispatchers.IO) {
            loadOrientedBitmap(context, item.uri, maxDim = 1600)
        }
    }

    BackHandler {
        if (!isSaving) onClose()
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

    // Oriented preview bitmap (rotated / flipped) so crop coordinates always match what user sees
    val orientedPreview = remember(previewBitmap, edit.rotationDeg, edit.flipH) {
        val src = previewBitmap ?: return@remember null
        if (edit.rotationDeg % 360 == 0 && !edit.flipH) src
        else transformBitmap(src, edit.rotationDeg, edit.flipH)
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
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Box(
                        modifier = Modifier
                            .bouncyClickable(pressedScale = 0.90f) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                edit = PhotoEditState()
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
                        .background(if (edit.isEdited) Color(0xFFFFD60A) else Color.White.copy(alpha = 0.22f))
                        .padding(horizontal = 18.dp, vertical = 9.dp)
                ) {
                    Text(
                        text = if (isSaving) "Menyimpan..." else "Simpan",
                        color = if (edit.isEdited) Color.Black else Color.White.copy(alpha = 0.7f),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Center Live Photo Preview Canvas (with Crop Overlay in CROP tab)
            var containerSize by remember { mutableStateOf(IntSize.Zero) }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp)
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
                    // Compute exact fitted image rect inside container for accurate crop overlay
                    val cw = containerSize.width.toFloat().coerceAtLeast(1f)
                    val ch = containerSize.height.toFloat().coerceAtLeast(1f)
                    val imgAspect = bmp.width.toFloat() / bmp.height.coerceAtLeast(1).toFloat()
                    val contAspect = cw / ch
                    val fitW = if (imgAspect > contAspect) cw else ch * imgAspect
                    val fitH = if (imgAspect > contAspect) cw / imgAspect else ch
                    val imgLeftPx = (cw - fitW) / 2f
                    val imgTopPx = (ch - fitH) / 2f

                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = item.displayName,
                            contentScale = ContentScale.Fit,
                            colorFilter = ColorFilter.colorMatrix(composeColorMatrix),
                            modifier = Modifier.fillMaxSize()
                        )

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

                        // Interactive iPhone-style Crop Box Overlay (shown in Crop tab)
                        if (activeTab == PhotoEditorTab.CROP && fitW > 20f && fitH > 20f) {
                            var dragMode by remember { mutableIntStateOf(0) } // 1=TL, 2=TR, 3=BL, 4=BR, 5=MOVE
                            Canvas(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .pointerInput(fitW, fitH, imgLeftPx, imgTopPx, activeAspect) {
                                        detectDragGestures(
                                            onDragStart = { pos ->
                                                val l = imgLeftPx + edit.cropLeft * fitW
                                                val t = imgTopPx + edit.cropTop * fitH
                                                val r = imgLeftPx + edit.cropRight * fitW
                                                val b = imgTopPx + edit.cropBottom * fitH
                                                val touchSlop = 56f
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
                                                val dx = dragAmount.x / fitW
                                                val dy = dragAmount.y / fitH
                                                val minSpan = 0.15f
                                                when (dragMode) {
                                                    1 -> {
                                                        val nl = (edit.cropLeft + dx).coerceIn(0f, edit.cropRight - minSpan)
                                                        val nt = (edit.cropTop + dy).coerceIn(0f, edit.cropBottom - minSpan)
                                                        edit = edit.copy(cropLeft = nl, cropTop = nt)
                                                        activeAspect = CropAspect.FREE
                                                    }
                                                    2 -> {
                                                        val nr = (edit.cropRight + dx).coerceIn(edit.cropLeft + minSpan, 1f)
                                                        val nt = (edit.cropTop + dy).coerceIn(0f, edit.cropBottom - minSpan)
                                                        edit = edit.copy(cropRight = nr, cropTop = nt)
                                                        activeAspect = CropAspect.FREE
                                                    }
                                                    3 -> {
                                                        val nl = (edit.cropLeft + dx).coerceIn(0f, edit.cropRight - minSpan)
                                                        val nb = (edit.cropBottom + dy).coerceIn(edit.cropTop + minSpan, 1f)
                                                        edit = edit.copy(cropLeft = nl, cropBottom = nb)
                                                        activeAspect = CropAspect.FREE
                                                    }
                                                    4 -> {
                                                        val nr = (edit.cropRight + dx).coerceIn(edit.cropLeft + minSpan, 1f)
                                                        val nb = (edit.cropBottom + dy).coerceIn(edit.cropTop + minSpan, 1f)
                                                        edit = edit.copy(cropRight = nr, cropBottom = nb)
                                                        activeAspect = CropAspect.FREE
                                                    }
                                                    5 -> {
                                                        val w = edit.cropRight - edit.cropLeft
                                                        val h = edit.cropBottom - edit.cropTop
                                                        val nl = (edit.cropLeft + dx).coerceIn(0f, 1f - w)
                                                        val nt = (edit.cropTop + dy).coerceIn(0f, 1f - h)
                                                        edit = edit.copy(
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
                                // TL
                                drawLine(Color.White, Offset(l, t), Offset(l + cornerLen, t), cornerStroke)
                                drawLine(Color.White, Offset(l, t), Offset(l, t + cornerLen), cornerStroke)
                                // TR
                                drawLine(Color.White, Offset(r, t), Offset(r - cornerLen, t), cornerStroke)
                                drawLine(Color.White, Offset(r, t), Offset(r, t + cornerLen), cornerStroke)
                                // BL
                                drawLine(Color.White, Offset(l, b), Offset(l + cornerLen, b), cornerStroke)
                                drawLine(Color.White, Offset(l, b), Offset(l, b - cornerLen), cornerStroke)
                                // BR
                                drawLine(Color.White, Offset(r, b), Offset(r - cornerLen, b), cornerStroke)
                                drawLine(Color.White, Offset(r, b), Offset(r, b - cornerLen), cornerStroke)
                            }
                        }
                    }
                }
            }

            // Bottom Control Panel (Adjust / Filters / Crop)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (activeTab) {
                    PhotoEditorTab.ADJUST -> {
                        val currentRaw = when (activeAdjust) {
                            AdjustParam.EXPOSURE -> edit.exposure
                            AdjustParam.BRIGHTNESS -> edit.brightness
                            AdjustParam.CONTRAST -> edit.contrast
                            AdjustParam.SATURATION -> edit.saturation
                            AdjustParam.WARMTH -> edit.warmth
                            AdjustParam.VIGNETTE -> edit.vignette
                        }
                        val sliderVal = if (activeAdjust.isBipolar) (currentRaw + 1f) / 2f else currentRaw
                        val displayNum = (currentRaw * 100f).roundToInt()

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = activeAdjust.label,
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (displayNum > 0) "+$displayNum" else "$displayNum",
                                color = if (displayNum != 0) Color(0xFFFFD60A) else Color.White.copy(alpha = 0.6f),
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
                                }
                                val selected = activeAdjust == param
                                val modified = abs(paramVal) > 0.01f
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(
                                            if (selected) Color.White.copy(alpha = 0.22f)
                                            else Color.White.copy(alpha = 0.08f)
                                        )
                                        .border(
                                            width = if (selected) 1.dp else 0.5.dp,
                                            color = if (modified) Color(0xFFFFD60A) else Color.White.copy(alpha = if (selected) 0.55f else 0.14f),
                                            shape = CircleShape
                                        )
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            activeAdjust = param
                                        }
                                        .padding(horizontal = 14.dp, vertical = 8.dp)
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
                                Box(
                                    modifier = Modifier
                                        .bouncyClickable(pressedScale = 0.92f) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            edit = edit.copy(filter = preset)
                                        }
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(
                                            if (selected) Color(0xFFFFD60A)
                                            else Color.White.copy(alpha = 0.12f)
                                        )
                                        .padding(horizontal = 16.dp, vertical = 12.dp)
                                ) {
                                    Text(
                                        text = preset.label,
                                        color = if (selected) Color.Black else Color.White,
                                        fontSize = 13.sp,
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
                                            rotationDeg = (edit.rotationDeg + 90) % 360,
                                            cropLeft = 0f, cropTop = 0f, cropRight = 1f, cropBottom = 1f
                                        )
                                        activeAspect = CropAspect.FREE
                                    }
                                    .liquidGlass(
                                        hazeState = hazeState,
                                        liquidGlassEnabled = liquidGlassEnabled,
                                        reduceDynamicBlur = reduceDynamicBlur,
                                        shape = CircleShape,
                                        darkOverride = true
                                    )
                                    .padding(horizontal = 16.dp, vertical = 10.dp)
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
                                        edit = edit.copy(flipH = !edit.flipH)
                                    }
                                    .liquidGlass(
                                        hazeState = hazeState,
                                        liquidGlassEnabled = liquidGlassEnabled,
                                        reduceDynamicBlur = reduceDynamicBlur,
                                        shape = CircleShape,
                                        darkOverride = true
                                    )
                                    .padding(horizontal = 16.dp, vertical = 10.dp)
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
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (selected) Color(0xFFFFD60A) else Color.White.copy(alpha = 0.12f))
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            if (aspect == CropAspect.FREE) {
                                                activeAspect = CropAspect.FREE
                                                edit = edit.copy(cropLeft = 0f, cropTop = 0f, cropRight = 1f, cropBottom = 1f)
                                            } else {
                                                applyAspectPreset(aspect)
                                            }
                                        }
                                        .padding(horizontal = 14.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = aspect.label,
                                        color = if (selected) Color.Black else Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }

                // Bottom Mode Selector Pill (Liquid Glass)
                Row(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .shadow(16.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.5f))
                        .liquidGlass(
                            hazeState = hazeState,
                            liquidGlassEnabled = liquidGlassEnabled,
                            reduceDynamicBlur = reduceDynamicBlur,
                            shape = CircleShape,
                            darkOverride = true
                        )
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PhotoEditorTab.entries.forEach { tab ->
                        val selected = activeTab == tab
                        val tabIcon = when (tab) {
                            PhotoEditorTab.ADJUST -> Icons.Rounded.Tune
                            PhotoEditorTab.FILTERS -> Icons.Rounded.AutoFixHigh
                            PhotoEditorTab.CROP -> Icons.Rounded.Crop
                        }
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (selected) Color.White.copy(alpha = 0.22f) else Color.Transparent)
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    activeTab = tab
                                }
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = tabIcon,
                                contentDescription = tab.label,
                                tint = if (selected) Color(0xFFFFD60A) else Color.White.copy(alpha = 0.72f),
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = tab.label,
                                color = if (selected) Color.White else Color.White.copy(alpha = 0.72f),
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                            )
                        }
                    }
                }
            }
        }
    }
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
    if (flipH) m.postScale(-1f, 1f, src.width / 2f, src.height / 2f)
    if (rotationDeg % 360 != 0) m.postRotate(rotationDeg.toFloat())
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
            while (rawW / sample > maxDim * 2 || rawH / sample > maxDim * 2) {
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

        val cx = (edit.cropLeft * oriented.width).roundToInt().coerceIn(0, oriented.width - 1)
        val cy = (edit.cropTop * oriented.height).roundToInt().coerceIn(0, oriented.height - 1)
        val cw = ((edit.cropRight - edit.cropLeft) * oriented.width).roundToInt().coerceIn(1, oriented.width - cx)
        val ch = ((edit.cropBottom - edit.cropTop) * oriented.height).roundToInt().coerceIn(1, oriented.height - cy)

        val cropped = if (cx == 0 && cy == 0 && cw == oriented.width && ch == oriented.height) {
            oriented
        } else {
            val c = Bitmap.createBitmap(oriented, cx, cy, cw, ch)
            if (c != oriented) oriented.recycle()
            c
        }

        val outBitmap = Bitmap.createBitmap(cropped.width, cropped.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(outBitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(buildPhotoColorMatrix(edit))
        }
        canvas.drawBitmap(cropped, 0f, 0f, paint)
        cropped.recycle()

        if (edit.vignette > 0.01f) {
            val radius = (maxOf(outBitmap.width, outBitmap.height) * 0.72f).coerceAtLeast(1f)
            val vigPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    outBitmap.width / 2f,
                    outBitmap.height / 2f,
                    radius,
                    intArrayOf(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.argb((edit.vignette * 200f).roundToInt().coerceIn(0, 220), 0, 0, 0)
                    ),
                    floatArrayOf(0.45f, 1.0f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, outBitmap.width.toFloat(), outBitmap.height.toFloat(), vigPaint)
        }

        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val fileName = "Framr_Edit_$stamp.jpg"

        val ok = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Framr")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val insertedUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            if (insertedUri != null) {
                resolver.openOutputStream(insertedUri)?.use { out ->
                    outBitmap.compress(Bitmap.CompressFormat.JPEG, 96, out)
                }
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(insertedUri, values, null, null)
                true
            } else false
        } else {
            val dir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                "Framr"
            )
            if (!dir.exists()) dir.mkdirs()
            val outFile = File(dir, fileName)
            FileOutputStream(outFile).use { out ->
                outBitmap.compress(Bitmap.CompressFormat.JPEG, 96, out)
            }
            MediaScannerConnection.scanFile(context, arrayOf(outFile.absolutePath), arrayOf("image/jpeg"), null)
            true
        }
        outBitmap.recycle()
        ok
    }.getOrDefault(false)
}
