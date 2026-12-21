package com.app.framr.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.media.ExifInterface
import android.os.Environment
import android.os.StatFs
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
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
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Rotate90DegreesCw
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.size.Precision
import com.app.framr.data.AppLanguage
import com.app.framr.data.FramrNearbyEngine
import com.app.framr.data.FramrSettings
import com.app.framr.data.MediaItem
import com.app.framr.ui.components.IosIcons
import com.app.framr.ui.components.bouncyClickable
import com.app.framr.ui.i18n.LocalStrings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.NumberFormat
import java.util.Locale

private val ProfileIosBlue = Color(0xFF0A84FF)
private val ProfileIosGreen = Color(0xFF30D158)

private enum class ProfileSheetStep {
    MAIN,
    PICKER,
    ADJUST
}

/**
 * Circular iOS 26 profile avatar button / hero badge.
 * Displays the user's chosen local profile photo, or an Apple-style monogram circle when unset.
 */
@Composable
fun FramrProfileAvatar(
    name: String,
    avatarPath: String,
    avatarVersion: Long,
    size: Dp,
    modifier: Modifier = Modifier,
    borderColor: Color = Color.White.copy(alpha = 0.22f)
) {
    val context = LocalContext.current
    val hasPhoto by produceState(initialValue = false, avatarPath, avatarVersion) {
        value = if (avatarPath.isBlank()) {
            false
        } else {
            withContext(Dispatchers.IO) { File(avatarPath).exists() }
        }
    }
    val initials = remember(name) {
        val parts = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        when {
            parts.size >= 2 -> "${parts[0].first().uppercaseChar()}${parts[1].first().uppercaseChar()}"
            parts.size == 1 -> parts[0].take(2).uppercase(Locale.getDefault())
            else -> ""
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF5AC8FA), Color(0xFF007AFF))
                )
            )
            .border(1.dp, borderColor, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (hasPhoto) {
            val req = remember(avatarPath, avatarVersion) {
                ImageRequest.Builder(context)
                    .data(File(avatarPath))
                    .memoryCacheKey("framr_profile_avatar_$avatarVersion")
                    .diskCacheKey("framr_profile_avatar_$avatarVersion")
                    .size(512)
                    .precision(Precision.INEXACT)
                    .crossfade(true)
                    .build()
            }
            AsyncImage(
                model = req,
                contentDescription = name.ifBlank { "Profil" },
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else if (initials.isNotEmpty()) {
            Text(
                text = initials,
                color = Color.White,
                fontSize = (size.value * 0.37f).sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.3).sp,
                maxLines = 1
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.Person,
                contentDescription = "Profil",
                tint = Color.White,
                modifier = Modifier.size(size * 0.56f)
            )
        }
    }
}

/**
 * Decodes media item with full EXIF orientation, applies user's pan/zoom/rotate framing
 * inside the circular crop aperture, and saves a sharp 512x512 JPEG locally.
 */
private suspend fun saveCroppedProfileAvatar(
    context: Context,
    item: MediaItem,
    zoom: Float,
    offsetXFraction: Float,
    offsetYFraction: Float,
    userRotationDeg: Int
): Pair<String, Long>? = withContext(Dispatchers.IO) {
    runCatching {
        val optsBounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(item.uri)?.use {
            BitmapFactory.decodeStream(it, null, optsBounds)
        }
        val maxSide = maxOf(optsBounds.outWidth, optsBounds.outHeight).coerceAtLeast(1)
        var sample = 1
        while (maxSide / sample > 1440) sample *= 2

        val orientation = context.contentResolver.openInputStream(item.uri)?.use {
            runCatching {
                ExifInterface(it).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
        } ?: ExifInterface.ORIENTATION_NORMAL

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
        val decoded = context.contentResolver.openInputStream(item.uri)?.use {
            BitmapFactory.decodeStream(it, null, decodeOpts)
        } ?: return@runCatching null

        val exifMatrix = Matrix().apply {
            when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> postRotate(90f)
                ExifInterface.ORIENTATION_ROTATE_180 -> postRotate(180f)
                ExifInterface.ORIENTATION_ROTATE_270 -> postRotate(270f)
                ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> postScale(-1f, 1f)
                ExifInterface.ORIENTATION_FLIP_VERTICAL -> postScale(1f, -1f)
                ExifInterface.ORIENTATION_TRANSPOSE -> { postRotate(90f); postScale(-1f, 1f) }
                ExifInterface.ORIENTATION_TRANSVERSE -> { postRotate(270f); postScale(-1f, 1f) }
            }
            if (userRotationDeg % 360 != 0) {
                postRotate((userRotationDeg % 360).toFloat())
            }
        }
        val oriented = if (!exifMatrix.isIdentity) {
            Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, exifMatrix, true).also {
                if (it !== decoded) decoded.recycle()
            }
        } else decoded

        val outSize = 512
        val result = Bitmap.createBitmap(outSize, outSize, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        val srcW = oriented.width.toFloat().coerceAtLeast(1f)
        val srcH = oriented.height.toFloat().coerceAtLeast(1f)
        // CenterCrop base scale to fill the 512x512 output square
        val baseScale = maxOf(outSize / srcW, outSize / srcH)
        val totalScale = baseScale * zoom.coerceIn(1f, 4f)

        val drawMatrix = Matrix().apply {
            postTranslate(-srcW / 2f, -srcH / 2f)
            postScale(totalScale, totalScale)
            postTranslate(
                outSize / 2f + offsetXFraction * outSize,
                outSize / 2f + offsetYFraction * outSize
            )
        }
        canvas.drawBitmap(oriented, drawMatrix, paint)
        oriented.recycle()

        val outFile = File(context.filesDir, "profile_avatar.jpg")
        FileOutputStream(outFile).use { fos ->
            result.compress(Bitmap.CompressFormat.JPEG, 92, fos)
        }
        result.recycle()
        outFile.absolutePath to System.currentTimeMillis()
    }.getOrNull()
}

private data class DeviceStorageInfo(
    val usedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val freeBytes: Long = 0L
) {
    val usedFraction: Float
        get() = if (totalBytes > 0L) (usedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0.04f, 1f) else 0.25f
}

private fun formatProfileStorage(bytes: Long): String {
    if (bytes <= 0L) return "0 MB"
    val gb = bytes / (1024.0 * 1024.0 * 1024.0)
    return if (gb >= 1.0) {
        String.format(Locale.getDefault(), "%.1f GB", gb)
    } else {
        val mb = (bytes / (1024.0 * 1024.0)).coerceAtLeast(0.1)
        String.format(Locale.getDefault(), "%.0f MB", mb)
    }
}

/**
 * Apple iOS 26 Photos-style Profile & Account Sheet for Framr.
 * Features bouncy spring physics, swipe-down to dismiss, a morphing top-right X <-> Back glass button,
 * live local storage bar, and an interactive pan/zoom/rotate profile photo adjuster.
 */
@Composable
fun IosProfileSheetOverlay(
    visible: Boolean,
    settings: FramrSettings,
    mediaItems: List<MediaItem>,
    trashCount: Int,
    onSaveProfileName: (String) -> Unit,
    onSaveProfileAvatar: (String, Long) -> Unit,
    onClearProfileAvatar: () -> Unit,
    onToggleLiquidGlass: (Boolean) -> Unit,
    onToggleReduceAnimation: (Boolean) -> Unit,
    onGridColumnsChange: ((Int) -> Unit)? = null,
    onOpenSettings: (() -> Unit)? = null,
    onOpenVault: () -> Unit,
    onOpenTrash: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val strings = LocalStrings.current
    val isId = strings.language == AppLanguage.INDONESIAN
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    var editingName by remember { mutableStateOf(false) }
    var nameDraft by remember(settings.profileName) { mutableStateOf(settings.profileName) }
    var step by remember { mutableStateOf(ProfileSheetStep.MAIN) }
    var pendingCropItem by remember { mutableStateOf<MediaItem?>(null) }

    val dragOffsetY = remember { Animatable(0f) }
    val dismissThresholdPx = with(density) { 120.dp.toPx() }

    LaunchedEffect(visible) {
        dragOffsetY.snapTo(0f)
        if (!visible) {
            editingName = false
            step = ProfileSheetStep.MAIN
            pendingCropItem = null
            nameDraft = settings.profileName
        }
    }

    fun stepBackOrDismiss() {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        when (step) {
            ProfileSheetStep.ADJUST -> {
                pendingCropItem = null
                step = ProfileSheetStep.PICKER
            }
            ProfileSheetStep.PICKER -> {
                step = ProfileSheetStep.MAIN
            }
            ProfileSheetStep.MAIN -> {
                if (editingName) {
                    editingName = false
                    nameDraft = settings.profileName
                } else {
                    onDismiss()
                }
            }
        }
    }

    if (visible) {
        BackHandler { stepBackOrDismiss() }
    }

    val photoStats = remember(mediaItems) {
        var photos = 0
        var videos = 0
        var totalBytes = 0L
        for (item in mediaItems) {
            if (item.isVideo) videos++ else photos++
            totalBytes += item.sizeBytes.coerceAtLeast(0L)
        }
        Triple(photos, videos, totalBytes)
    }
    val storageInfo by produceState(initialValue = DeviceStorageInfo(), visible) {
        if (visible) {
            value = withContext(Dispatchers.IO) {
                runCatching {
                    val stat = StatFs(Environment.getDataDirectory().path)
                    val total = stat.totalBytes
                    val avail = stat.availableBytes
                    DeviceStorageInfo(
                        usedBytes = (total - avail).coerceAtLeast(0L),
                        totalBytes = total,
                        freeBytes = avail
                    )
                }.getOrDefault(DeviceStorageInfo())
            }
        }
    }
    val photoPickerList = remember(mediaItems) {
        mediaItems.filter { !it.isVideo }.distinctBy { it.path }.take(150)
    }

    val sheetBg = if (isDark) Color(0xFF141416) else Color(0xFFF2F2F7)
    val groupBg = if (isDark) Color(0xFF1F1F23) else Color.White
    val dividerCol = if (isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.08f)
    val onBg = if (isDark) Color.White else Color(0xFF111113)
    val muted = if (isDark) Color(0xFF9E9EA4) else Color(0xFF6E6E73)
    val glassBtnBg = if (isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.06f)
    val glassBtnBorder = if (isDark) Color.White.copy(alpha = 0.18f) else Color.Black.copy(alpha = 0.08f)

    val effectiveName = settings.profileName.ifBlank { FramrNearbyEngine.deviceAlias }
    val hasCustomAvatar by produceState(
        initialValue = false,
        settings.profileAvatarPath,
        settings.profileAvatarVersion
    ) {
        value = if (settings.profileAvatarPath.isBlank()) {
            false
        } else {
            withContext(Dispatchers.IO) { File(settings.profileAvatarPath).exists() }
        }
    }
    val nf = remember { NumberFormat.getIntegerInstance() }
    val countLabel = remember(photoStats, isId) {
        val (p, v, _) = photoStats
        val pText = if (isId) "${nf.format(p)} Foto" else "${nf.format(p)} Photos"
        val vText = if (isId) "${nf.format(v)} Video" else "${nf.format(v)} Videos"
        "$pText, $vText"
    }
    val storageSubtitle = remember(photoStats, storageInfo, isId) {
        val galleryStr = formatProfileStorage(photoStats.third)
        if (storageInfo.totalBytes > 0L) {
            val freeStr = formatProfileStorage(storageInfo.freeBytes)
            if (isId) "$galleryStr galeri · $freeStr tersisa" else "$galleryStr library · $freeStr free"
        } else {
            galleryStr
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(92f)
    ) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(170)),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.50f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onDismiss() }
            )
        }

        AnimatedVisibility(
            visible = visible,
            enter = slideInVertically(
                initialOffsetY = { it },
                animationSpec = spring(dampingRatio = 0.74f, stiffness = 340f)
            ) + fadeIn(tween(160)),
            exit = slideOutVertically(
                targetOffsetY = { it },
                animationSpec = tween(200, easing = FastOutLinearInEasing)
            ) + fadeOut(tween(150)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .fillMaxHeight(0.90f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationY = dragOffsetY.value.coerceAtLeast(0f)
                    }
                    .clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
                    .background(sheetBg)
                    .imePadding()
                    .navigationBarsPadding()
            ) {
                // Swipe-down draggable handle & Apple-style morphing header
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(step) {
                            detectVerticalDragGestures(
                                onVerticalDrag = { _, dragAmount ->
                                    val next = (dragOffsetY.value + dragAmount).coerceAtLeast(0f)
                                    scope.launch { dragOffsetY.snapTo(next) }
                                },
                                onDragEnd = {
                                    if (dragOffsetY.value > dismissThresholdPx) {
                                        onDismiss()
                                    } else {
                                        scope.launch {
                                            dragOffsetY.animateTo(
                                                0f,
                                                spring(dampingRatio = 0.68f, stiffness = 380f)
                                            )
                                        }
                                    }
                                },
                                onDragCancel = {
                                    scope.launch {
                                        dragOffsetY.animateTo(
                                            0f,
                                            spring(dampingRatio = 0.68f, stiffness = 380f)
                                        )
                                    }
                                }
                            )
                        }
                        .padding(top = 10.dp, start = 18.dp, end = 18.dp, bottom = 8.dp)
                ) {
                    // Grab handle
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .width(40.dp)
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(if (isDark) Color.White.copy(alpha = 0.24f) else Color.Black.copy(alpha = 0.16f))
                    )

                    // Centered sub-page title when in PICKER or ADJUST
                    androidx.compose.animation.AnimatedVisibility(
                        visible = step != ProfileSheetStep.MAIN,
                        enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.94f),
                        exit = fadeOut(tween(120)),
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(top = 14.dp)
                    ) {
                        Text(
                            text = when (step) {
                                ProfileSheetStep.PICKER -> if (isId) "Pilih Foto" else "Choose Photo"
                                ProfileSheetStep.ADJUST -> if (isId) "Sesuaikan Foto" else "Adjust Photo"
                                ProfileSheetStep.MAIN -> ""
                            },
                            color = onBg,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    // Single Top-Right Liquid Glass Button: Blue X (MAIN) morphing smoothly to Blue iOS Back Chevron (sub-views)
                    val isSubStep = step != ProfileSheetStep.MAIN
                    val morphRotation by animateFloatAsState(
                        targetValue = if (isSubStep) 0f else 90f,
                        animationSpec = spring(dampingRatio = 0.68f, stiffness = 420f),
                        label = "profileTopBtnMorph"
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(top = 12.dp)
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(glassBtnBg)
                            .border(0.8.dp, glassBtnBorder, CircleShape)
                            .bouncyClickable(pressedScale = 0.86f) { stepBackOrDismiss() },
                        contentAlignment = Alignment.Center
                    ) {
                        AnimatedContent(
                            targetState = isSubStep,
                            transitionSpec = {
                                (fadeIn(tween(160)) + scaleIn(
                                    initialScale = 0.72f,
                                    animationSpec = spring(dampingRatio = 0.68f, stiffness = 460f)
                                )) togetherWith (fadeOut(tween(110)) + scaleOut(targetScale = 0.72f))
                            },
                            label = "profileCloseBackIcon"
                        ) { showBack ->
                            Icon(
                                imageVector = if (showBack) IosIcons.ChevronLeft else Icons.Rounded.Close,
                                contentDescription = if (showBack) {
                                    if (isId) "Kembali" else "Back"
                                } else {
                                    if (isId) "Tutup" else "Close"
                                },
                                tint = ProfileIosBlue,
                                modifier = Modifier
                                    .size(if (showBack) 22.dp else 21.dp)
                                    .graphicsLayer {
                                        rotationZ = if (showBack) 0f else (morphRotation - 90f)
                                    }
                            )
                        }
                    }
                }

                AnimatedContent(
                    targetState = step,
                    transitionSpec = {
                        (fadeIn(tween(190, easing = FastOutSlowInEasing)) +
                            slideInVertically(spring(dampingRatio = 0.78f, stiffness = 360f)) { it / 16 }) togetherWith
                            fadeOut(tween(130, easing = FastOutLinearInEasing))
                    },
                    label = "profileSheetBody",
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) { activeStep ->
                    when (activeStep) {
                        ProfileSheetStep.ADJUST -> {
                            val cropItem = pendingCropItem
                            if (cropItem != null) {
                                ProfilePhotoCropStep(
                                    item = cropItem,
                                    isId = isId,
                                    isDark = isDark,
                                    onBg = onBg,
                                    muted = muted,
                                    glassBtnBg = glassBtnBg,
                                    onCancel = {
                                        pendingCropItem = null
                                        step = ProfileSheetStep.PICKER
                                    },
                                    onConfirm = { zoom, offXFrac, offYFrac, rotDeg ->
                                        scope.launch {
                                            val saved = saveCroppedProfileAvatar(
                                                context = context,
                                                item = cropItem,
                                                zoom = zoom,
                                                offsetXFraction = offXFrac,
                                                offsetYFraction = offYFrac,
                                                userRotationDeg = rotDeg
                                            )
                                            if (saved != null) {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                onSaveProfileAvatar(saved.first, saved.second)
                                                pendingCropItem = null
                                                step = ProfileSheetStep.MAIN
                                            }
                                        }
                                    }
                                )
                            }
                        }

                        ProfileSheetStep.PICKER -> {
                            Column(modifier = Modifier.fillMaxSize()) {
                                if (hasCustomAvatar) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 6.dp)
                                            .clip(RoundedCornerShape(15.dp))
                                            .background(groupBg)
                                            .bouncyClickable(pressedScale = 0.97f) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                val oldPath = settings.profileAvatarPath
                                                scope.launch(Dispatchers.IO) {
                                                    runCatching { File(oldPath).delete() }
                                                }
                                                onClearProfileAvatar()
                                                step = ProfileSheetStep.MAIN
                                            }
                                            .padding(horizontal = 16.dp, vertical = 13.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = null,
                                            tint = Color(0xFFFF453A),
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = if (isId) "Hapus Foto" else "Remove Photo",
                                            color = Color(0xFFFF453A),
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                                if (photoPickerList.isEmpty()) {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (isId) "Belum ada foto" else "No photos yet",
                                            color = muted,
                                            fontSize = 14.sp
                                        )
                                    }
                                } else {
                                    LazyVerticalGrid(
                                        columns = GridCells.Fixed(3),
                                        contentPadding = PaddingValues(14.dp),
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        verticalArrangement = Arrangement.spacedBy(5.dp),
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        items(photoPickerList, key = { "avatar_pick_${it.path}" }) { item ->
                                            val req = remember(item.uri) {
                                                ImageRequest.Builder(context)
                                                    .data(item.uri)
                                                    .size(320)
                                                    .precision(Precision.INEXACT)
                                                    .allowRgb565(true)
                                                    .memoryCachePolicy(CachePolicy.ENABLED)
                                                    .diskCachePolicy(CachePolicy.ENABLED)
                                                    .build()
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .aspectRatio(1f)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .bouncyClickable(pressedScale = 0.93f) {
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        pendingCropItem = item
                                                        step = ProfileSheetStep.ADJUST
                                                    }
                                            ) {
                                                AsyncImage(
                                                    model = req,
                                                    contentDescription = item.displayName,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        ProfileSheetStep.MAIN -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = 18.dp, vertical = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                // Hero Avatar (tap directly to choose/adjust photo — no redundant row below)
                                Box(
                                    modifier = Modifier
                                        .size(96.dp)
                                        .bouncyClickable(pressedScale = 0.92f) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            step = ProfileSheetStep.PICKER
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    FramrProfileAvatar(
                                        name = effectiveName,
                                        avatarPath = settings.profileAvatarPath,
                                        avatarVersion = settings.profileAvatarVersion,
                                        size = 90.dp,
                                        borderColor = if (isDark) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.08f)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(ProfileIosBlue)
                                            .border(2.dp, sheetBg, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CameraAlt,
                                            contentDescription = if (isId) "Ubah Foto" else "Change Photo",
                                            tint = Color.White,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }

                                Spacer(Modifier.height(12.dp))

                                if (editingName) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = nameDraft,
                                            onValueChange = { if (it.length <= 28) nameDraft = it },
                                            singleLine = true,
                                            placeholder = {
                                                Text(
                                                    text = if (isId) "Nama perangkat" else "Device name",
                                                    color = muted
                                                )
                                            },
                                            shape = RoundedCornerShape(14.dp),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedBorderColor = ProfileIosBlue,
                                                unfocusedBorderColor = dividerCol,
                                                focusedTextColor = onBg,
                                                unfocusedTextColor = onBg
                                            ),
                                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                            keyboardActions = KeyboardActions(
                                                onDone = {
                                                    onSaveProfileName(nameDraft.trim())
                                                    editingName = false
                                                }
                                            ),
                                            modifier = Modifier.weight(1f)
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(CircleShape)
                                                .background(ProfileIosBlue)
                                                .bouncyClickable(pressedScale = 0.90f) {
                                                    onSaveProfileName(nameDraft.trim())
                                                    editingName = false
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = if (isId) "Simpan" else "Save",
                                                tint = Color.White,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .bouncyClickable(pressedScale = 0.96f) {
                                                nameDraft = settings.profileName
                                                editingName = true
                                            }
                                            .padding(horizontal = 10.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = effectiveName,
                                            color = onBg,
                                            fontSize = 23.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = (-0.4).sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.Edit,
                                            contentDescription = if (isId) "Ubah nama" else "Edit name",
                                            tint = muted,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }

                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = countLabel,
                                    color = onBg.copy(alpha = 0.86f),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center
                                )

                                // Apple-style blue storage progress bar line
                                Spacer(Modifier.height(10.dp))
                                val barProgress by animateFloatAsState(
                                    targetValue = storageInfo.usedFraction,
                                    animationSpec = spring(dampingRatio = 0.80f, stiffness = 240f),
                                    label = "storageBarFill"
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.76f)
                                        .height(4.5.dp)
                                        .clip(CircleShape)
                                        .background(if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.10f))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(barProgress)
                                            .fillMaxHeight()
                                            .clip(CircleShape)
                                            .background(ProfileIosBlue)
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = storageSubtitle,
                                    color = muted,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    textAlign = TextAlign.Center
                                )

                                Spacer(Modifier.height(22.dp))

                                // Section 1: Identitas Berbagi (compact single row, no redundant Foto Profil)
                                ProfileSectionLabel(
                                    text = if (isId) "BERBAGI TERDEKAT" else "NEARBY SHARE",
                                    color = muted
                                )
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(groupBg)
                                ) {
                                    ProfileActionRow(
                                        icon = Icons.Rounded.WifiTethering,
                                        iconTint = ProfileIosBlue,
                                        title = if (isId) "Nama Perangkat" else "Device Name",
                                        trailingText = effectiveName,
                                        onBg = onBg,
                                        muted = muted,
                                        onClick = {
                                            nameDraft = settings.profileName
                                            editingName = true
                                        }
                                    )
                                }

                                Spacer(Modifier.height(18.dp))

                                // Section 2: Tampilan Cepat (useful grid density + visual options)
                                ProfileSectionLabel(
                                    text = if (isId) "TAMPILAN" else "DISPLAY",
                                    color = muted
                                )
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(groupBg)
                                ) {
                                    if (onGridColumnsChange != null) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 11.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = if (isId) "Kolom Grid" else "Grid Columns",
                                                color = onBg,
                                                fontSize = 15.5.sp,
                                                fontWeight = FontWeight.Medium
                                            )
                                            Row(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(glassBtnBg)
                                                    .padding(2.5.dp),
                                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                listOf(3, 4, 5).forEach { col ->
                                                    val active = settings.gridColumns == col
                                                    Box(
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(8.dp))
                                                            .background(if (active) ProfileIosBlue else Color.Transparent)
                                                            .bouncyClickable(pressedScale = 0.90f) {
                                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                onGridColumnsChange(col)
                                                            }
                                                            .padding(horizontal = 12.dp, vertical = 5.dp),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Text(
                                                            text = "$col",
                                                            color = if (active) Color.White else muted,
                                                            fontSize = 13.5.sp,
                                                            fontWeight = FontWeight.SemiBold
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        HorizontalDivider(
                                            modifier = Modifier.padding(start = 16.dp),
                                            color = dividerCol
                                        )
                                    }
                                    ProfileSwitchRow(
                                        title = "Liquid Glass",
                                        checked = settings.liquidGlassEnabled,
                                        onBg = onBg,
                                        onCheckedChange = onToggleLiquidGlass
                                    )
                                    HorizontalDivider(
                                        modifier = Modifier.padding(start = 16.dp),
                                        color = dividerCol
                                    )
                                    ProfileSwitchRow(
                                        title = if (isId) "Kurangi Animasi" else "Reduce Motion",
                                        checked = settings.reduceAnimation,
                                        onBg = onBg,
                                        onCheckedChange = onToggleReduceAnimation
                                    )
                                }

                                Spacer(Modifier.height(18.dp))

                                // Section 3: Utilitas & Setelan
                                ProfileSectionLabel(
                                    text = if (isId) "UTILITAS" else "UTILITIES",
                                    color = muted
                                )
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(groupBg)
                                ) {
                                    ProfileActionRow(
                                        icon = Icons.Rounded.Lock,
                                        iconTint = Color(0xFFAF52DE),
                                        title = if (isId) "Brankas Pribadi" else "Private Vault",
                                        trailingText = null,
                                        onBg = onBg,
                                        muted = muted,
                                        onClick = {
                                            onDismiss()
                                            onOpenVault()
                                        }
                                    )
                                    HorizontalDivider(
                                        modifier = Modifier.padding(start = 52.dp),
                                        color = dividerCol
                                    )
                                    ProfileActionRow(
                                        icon = Icons.Rounded.DeleteOutline,
                                        iconTint = Color(0xFFFF453A),
                                        title = if (isId) "Baru Dihapus" else "Recently Deleted",
                                        trailingText = if (trashCount > 0) "$trashCount" else null,
                                        onBg = onBg,
                                        muted = muted,
                                        onClick = {
                                            onDismiss()
                                            onOpenTrash()
                                        }
                                    )
                                    if (onOpenSettings != null) {
                                        HorizontalDivider(
                                            modifier = Modifier.padding(start = 52.dp),
                                            color = dividerCol
                                        )
                                        ProfileActionRow(
                                            icon = Icons.Rounded.Settings,
                                            iconTint = muted,
                                            title = if (isId) "Setelan" else "Settings",
                                            trailingText = null,
                                            onBg = onBg,
                                            muted = muted,
                                            onClick = {
                                                onDismiss()
                                                onOpenSettings()
                                            }
                                        )
                                    }
                                }

                                Spacer(Modifier.height(26.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Interactive iOS-style Profile Photo Crop & Adjust stage:
 * Pan/drag + pinch-to-zoom (1x..4x) + 90-degree rotate + circular/3x3 crop guide.
 */
@Composable
private fun ProfilePhotoCropStep(
    item: MediaItem,
    isId: Boolean,
    isDark: Boolean,
    onBg: Color,
    muted: Color,
    glassBtnBg: Color,
    onCancel: () -> Unit,
    onConfirm: (zoom: Float, offsetXFraction: Float, offsetYFraction: Float, rotationDeg: Int) -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    var zoom by remember(item.uri) { mutableFloatStateOf(1f) }
    var offsetX by remember(item.uri) { mutableFloatStateOf(0f) }
    var offsetY by remember(item.uri) { mutableFloatStateOf(0f) }
    var rotationDeg by remember(item.uri) { mutableIntStateOf(0) }
    var saving by remember(item.uri) { mutableStateOf(false) }
    var latestCropSidePx by remember(item.uri) { mutableFloatStateOf(1f) }

    val animatedRotation by animateFloatAsState(
        targetValue = rotationDeg.toFloat(),
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 360f),
        label = "cropRotateAnim"
    )

    val req = remember(item.uri) {
        ImageRequest.Builder(context)
            .data(item.uri)
            .size(1080)
            .precision(Precision.INEXACT)
            .crossfade(true)
            .build()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(24.dp))
                .background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            val cropSideDp = minOf(maxWidth, maxHeight) * 0.86f
            val cropSidePx = with(density) { cropSideDp.toPx().coerceAtLeast(1f) }
            LaunchedEffect(cropSidePx) { latestCropSidePx = cropSidePx }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(item.uri, cropSidePx) {
                        detectTransformGestures { _, pan, gestureZoom, _ ->
                            val newZoom = (zoom * gestureZoom).coerceIn(1f, 4f)
                            val maxPan = (cropSidePx * (newZoom - 1f) * 0.65f).coerceAtLeast(cropSidePx * 0.25f)
                            zoom = newZoom
                            offsetX = (offsetX + pan.x).coerceIn(-maxPan, maxPan)
                            offsetY = (offsetY + pan.y).coerceIn(-maxPan, maxPan)
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = req,
                    contentDescription = item.displayName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(cropSideDp)
                        .graphicsLayer {
                            scaleX = zoom
                            scaleY = zoom
                            translationX = offsetX
                            translationY = offsetY
                            rotationZ = animatedRotation
                        }
                )

                // Darkened outside mask + circular crop aperture + 3x3 Rule-of-Thirds grid
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val left = (size.width - cropSidePx) / 2f
                    val top = (size.height - cropSidePx) / 2f
                    val circleRect = Rect(left, top, left + cropSidePx, top + cropSidePx)

                    val maskPath = Path().apply {
                        fillType = PathFillType.EvenOdd
                        addRect(Rect(0f, 0f, size.width, size.height))
                        addOval(circleRect)
                    }
                    drawPath(maskPath, color = Color.Black.copy(alpha = 0.64f))

                    // Subtle 3x3 Rule-of-Thirds lines inside square bounds
                    val gridColor = Color.White.copy(alpha = 0.24f)
                    val third = cropSidePx / 3f
                    for (i in 1..2) {
                        drawLine(
                            color = gridColor,
                            start = Offset(left + third * i, top),
                            end = Offset(left + third * i, top + cropSidePx),
                            strokeWidth = 1f
                        )
                        drawLine(
                            color = gridColor,
                            start = Offset(left, top + third * i),
                            end = Offset(left + cropSidePx, top + third * i),
                            strokeWidth = 1f
                        )
                    }

                    // Crisp white circular aperture border
                    drawCircle(
                        color = Color.White.copy(alpha = 0.90f),
                        radius = cropSidePx / 2f,
                        center = Offset(size.width / 2f, size.height / 2f),
                        style = Stroke(width = 2.dp.toPx())
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // Bottom controls: Batal | Rotate 90° | Selesai
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(glassBtnBg)
                    .bouncyClickable(pressedScale = 0.92f) {
                        if (!saving) onCancel()
                    }
                    .padding(horizontal = 20.dp, vertical = 11.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isId) "Batal" else "Cancel",
                    color = onBg,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(glassBtnBg)
                    .bouncyClickable(pressedScale = 0.88f) {
                        if (!saving) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            rotationDeg = (rotationDeg + 90) % 360
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Rotate90DegreesCw,
                    contentDescription = if (isId) "Putar" else "Rotate",
                    tint = onBg,
                    modifier = Modifier.size(22.dp)
                )
            }

            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (saving) ProfileIosBlue.copy(alpha = 0.55f) else ProfileIosBlue)
                    .bouncyClickable(pressedScale = 0.92f) {
                        if (!saving) {
                            saving = true
                            val denom = latestCropSidePx.coerceAtLeast(1f)
                            onConfirm(
                                zoom,
                                offsetX / denom,
                                offsetY / denom,
                                rotationDeg
                            )
                        }
                    }
                    .padding(horizontal = 22.dp, vertical = 11.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (saving) {
                        if (isId) "Menyimpan..." else "Saving..."
                    } else {
                        if (isId) "Selesai" else "Done"
                    },
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun ProfileSectionLabel(
    text: String,
    color: Color
) {
    Text(
        text = text,
        color = color,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.5.sp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, bottom = 7.dp)
    )
}

@Composable
private fun ProfileActionRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    trailingText: String?,
    onBg: Color,
    muted: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .bouncyClickable(pressedScale = 0.985f, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = title,
            color = onBg,
            fontSize = 15.5.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (!trailingText.isNullOrBlank()) {
            Text(
                text = trailingText,
                color = muted,
                fontSize = 14.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = Icons.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = muted.copy(alpha = 0.65f),
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun ProfileSwitchRow(
    title: String,
    checked: Boolean,
    onBg: Color,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            color = onBg,
            fontSize = 15.5.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = ProfileIosGreen,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = onBg.copy(alpha = 0.16f),
                uncheckedBorderColor = Color.Transparent
            )
        )
    }
}
