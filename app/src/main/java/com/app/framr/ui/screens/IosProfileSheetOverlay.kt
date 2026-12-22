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
import androidx.compose.animation.SizeTransform
import com.app.framr.ui.components.LocalLiquidBackdrop
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.heightIn
import androidx.compose.animation.animateContentSize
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
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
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
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Rotate90DegreesCw
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.SolidColor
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Velocity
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
import com.app.framr.ui.components.GlassCircleButton
import com.app.framr.ui.components.IosIcons
import com.app.framr.ui.components.bouncyClickable
import com.app.framr.ui.components.liquidElasticInteractive
import com.app.framr.ui.components.liquidGlass
import com.app.framr.ui.i18n.LocalStrings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.NumberFormat
import java.util.Locale

private val ProfileIosBlue = Color(0xFF0A84FF)

private enum class ProfileSheetStep {
    MAIN,
    EDIT_PROFILE,
    PICKER,
    ADJUST
}

/**
 * Circular iOS 26 profile avatar button / hero badge.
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
        val cleanWords = name.trim()
            .split(Regex("\\s+"))
            .map { w -> w.filter { it.isLetter() } }
            .filter { it.isNotBlank() }
        when {
            cleanWords.size >= 2 -> "${cleanWords[0].first().uppercaseChar()}${cleanWords[1].first().uppercaseChar()}"
            cleanWords.size == 1 -> cleanWords[0].take(2).uppercase(Locale.getDefault())
            else -> name.filter { it.isLetterOrDigit() }.take(2).uppercase(Locale.getDefault())
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFFB4BAC6), Color(0xFF868D9A))
                )
            )
            .border(0.8.dp, borderColor, CircleShape),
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
            // Authentic Apple iOS person.crop.circle.fill proportioned head & full-bleed curved shoulders
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = this.size.width
                val h = this.size.height
                val glyphColor = Color.White.copy(alpha = 0.94f)
                // Head circle
                drawCircle(
                    color = glyphColor,
                    radius = w * 0.195f,
                    center = Offset(w * 0.5f, h * 0.365f)
                )
                // Full-bleed curved shoulders anchored cleanly at the bottom arc
                drawOval(
                    color = glyphColor,
                    topLeft = Offset(w * 0.14f, h * 0.625f),
                    size = androidx.compose.ui.geometry.Size(w * 0.72f, h * 0.56f)
                )
            }
        }
    }
}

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
 * Apple iOS 26 Photos Profile Sheet built 100% with Framr's native design system:
 * - Real GlassCircleButton (Kyant0 Liquid Glass + liquidElasticInteractive)
 * - Real BouncyIosToggle & BouncySegmentedRow from SettingsScreen
 * - Real IosIcons (SF Symbols) matching Setelan & Pustaka
 * - Jelly bouncy spring entrance & swipe-down dismiss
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

    var nameDraft by remember(settings.profileName) { mutableStateOf(settings.profileName) }
    var step by remember { mutableStateOf(ProfileSheetStep.MAIN) }
    var pendingCropItem by remember { mutableStateOf<MediaItem?>(null) }
    var isMainExpanded by remember { mutableStateOf(false) }
    val mainScrollState = rememberScrollState()

    val dragOffsetY = remember { Animatable(0f) }
    val dismissThresholdPx = with(density) { 96.dp.toPx() }
    val expandThresholdPx = with(density) { 44.dp.toPx() }

    LaunchedEffect(visible) {
        dragOffsetY.snapTo(0f)
        if (!visible) {
            step = ProfileSheetStep.MAIN
            pendingCropItem = null
            isMainExpanded = false
            nameDraft = settings.profileName
        }
    }
    LaunchedEffect(step) {
        if (step != ProfileSheetStep.MAIN) {
            isMainExpanded = false
        }
    }

    fun openEditProfile() {
        nameDraft = settings.profileName.ifBlank { FramrNearbyEngine.deviceAlias }
        step = ProfileSheetStep.EDIT_PROFILE
    }

    fun stepBackOrDismiss() {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        when (step) {
            ProfileSheetStep.ADJUST -> {
                pendingCropItem = null
                step = ProfileSheetStep.PICKER
            }
            ProfileSheetStep.PICKER -> {
                step = ProfileSheetStep.EDIT_PROFILE
            }
            ProfileSheetStep.EDIT_PROFILE -> {
                nameDraft = settings.profileName
                step = ProfileSheetStep.MAIN
            }
            ProfileSheetStep.MAIN -> {
                onDismiss()
            }
        }
    }

    if (visible) {
        BackHandler { stepBackOrDismiss() }
    }

    val photoStats = remember(visible, mediaItems) {
        if (!visible) {
            Triple(0, 0, 0L)
        } else {
            var photos = 0
            var videos = 0
            var totalBytes = 0L
            for (item in mediaItems) {
                if (item.isVideo) videos++ else photos++
                totalBytes += item.sizeBytes.coerceAtLeast(0L)
            }
            Triple(photos, videos, totalBytes)
        }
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
    val photoPickerList = remember(visible, step, mediaItems) {
        if (!visible || step != ProfileSheetStep.PICKER) {
            emptyList()
        } else {
            mediaItems.asSequence().filter { !it.isVideo }.distinctBy { it.path }.take(150).toList()
        }
    }

    // Match SettingsScreen exact iOS 26 dark/light palette
    val sheetBg = if (isDark) Color(0xFF101012) else Color(0xFFF2F2F7)
    val cardBg = if (isDark) Color(0xFF1C1C1E) else Color.White
    val cardBorder = if (isDark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.05f)
    val dividerCol = if (isDark) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.08f)
    val onBg = MaterialTheme.colorScheme.onBackground
    val muted = MaterialTheme.colorScheme.onSurfaceVariant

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

    CompositionLocalProvider(LocalLiquidBackdrop provides null) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(92f)
    ) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(240)),
            exit = fadeOut(tween(190)),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.52f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onDismiss() }
            )
        }

        // Silky, weighted iOS 26 liquid sheet presentation (imePadding OUTSIDE sheetBg -> zero hollow gap above keyboard!)
        AnimatedVisibility(
            visible = visible,
            enter = slideInVertically(
                initialOffsetY = { it },
                animationSpec = spring(dampingRatio = 0.80f, stiffness = 210f)
            ) + fadeIn(tween(220)),
            exit = slideOutVertically(
                targetOffsetY = { it },
                animationSpec = tween(240, easing = FastOutSlowInEasing)
            ) + fadeOut(tween(180)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .imePadding()
                .wrapContentHeight()
        ) {
            val isExpandedStep = step == ProfileSheetStep.PICKER || step == ProfileSheetStep.ADJUST
            val mainHeightFraction by animateFloatAsState(
                targetValue = if (isMainExpanded) 0.96f else 0.76f,
                animationSpec = spring(dampingRatio = 0.84f, stiffness = 240f),
                label = "profileMainDetent"
            )
            val sheetModifier = when {
                isExpandedStep -> Modifier.fillMaxHeight(0.88f)
                step == ProfileSheetStep.MAIN -> Modifier.fillMaxHeight(mainHeightFraction)
                else -> Modifier.wrapContentHeight()
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(sheetModifier)
                    .graphicsLayer {
                        translationY = dragOffsetY.value.coerceAtLeast(0f)
                    }
                    .clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
                    .background(sheetBg)
                    .border(
                        0.6.dp,
                        if (isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.06f),
                        RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
                    )
                    .navigationBarsPadding()
            ) {
                // 2-detent iOS 26 draggable handle (swipe UP expands sheet, swipe DOWN collapses/dismisses)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(step, isMainExpanded) {
                            var upwardDragAccum = 0f
                            detectVerticalDragGestures(
                                onDragStart = { upwardDragAccum = 0f },
                                onVerticalDrag = { _, dragAmount ->
                                    if (step == ProfileSheetStep.MAIN && !isMainExpanded && dragAmount < 0f && dragOffsetY.value <= 1f) {
                                        upwardDragAccum += -dragAmount
                                    } else {
                                        val next = (dragOffsetY.value + dragAmount).coerceAtLeast(0f)
                                        scope.launch { dragOffsetY.snapTo(next) }
                                    }
                                },
                                onDragEnd = {
                                    when {
                                        step == ProfileSheetStep.MAIN && !isMainExpanded && upwardDragAccum > expandThresholdPx -> {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            isMainExpanded = true
                                        }
                                        dragOffsetY.value > dismissThresholdPx -> {
                                            if (step == ProfileSheetStep.MAIN && isMainExpanded) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                isMainExpanded = false
                                                scope.launch {
                                                    dragOffsetY.animateTo(0f, spring(dampingRatio = 0.80f, stiffness = 250f))
                                                }
                                            } else {
                                                onDismiss()
                                            }
                                        }
                                        else -> {
                                            scope.launch {
                                                dragOffsetY.animateTo(
                                                    0f,
                                                    spring(dampingRatio = 0.78f, stiffness = 250f)
                                                )
                                            }
                                        }
                                    }
                                    upwardDragAccum = 0f
                                },
                                onDragCancel = {
                                    upwardDragAccum = 0f
                                    scope.launch {
                                        dragOffsetY.animateTo(
                                            0f,
                                            spring(dampingRatio = 0.78f, stiffness = 250f)
                                        )
                                    }
                                }
                            )
                        }
                        .padding(top = 10.dp, start = 18.dp, end = 18.dp, bottom = 8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .width(40.dp)
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(if (isDark) Color.White.copy(alpha = 0.24f) else Color.Black.copy(alpha = 0.16f))
                    )

                    androidx.compose.animation.AnimatedVisibility(
                        visible = step != ProfileSheetStep.MAIN,
                        enter = fadeIn(tween(180)) + scaleIn(
                            initialScale = 0.90f,
                            animationSpec = spring(dampingRatio = 0.62f, stiffness = 400f)
                        ),
                        exit = fadeOut(tween(120)),
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(top = 14.dp)
                    ) {
                        Text(
                            text = when (step) {
                                ProfileSheetStep.EDIT_PROFILE -> if (isId) "Edit Profil" else "Edit Profile"
                                ProfileSheetStep.PICKER -> if (isId) "Pilih Foto" else "Choose Photo"
                                ProfileSheetStep.ADJUST -> if (isId) "Sesuaikan Foto" else "Adjust Photo"
                                ProfileSheetStep.MAIN -> ""
                            },
                            color = onBg,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    // Real Framr GlassCircleButton: morphs X -> Down Arrow when sheet is expanded!
                    val isSubStep = step != ProfileSheetStep.MAIN
                    val showCollapseArrow = !isSubStep && isMainExpanded
                    GlassCircleButton(
                        icon = when {
                            isSubStep -> IosIcons.ChevronLeft
                            showCollapseArrow -> Icons.Rounded.KeyboardArrowDown
                            else -> Icons.Rounded.Close
                        },
                        contentDescription = when {
                            isSubStep -> if (isId) "Kembali" else "Back"
                            showCollapseArrow -> if (isId) "Kecilkan" else "Collapse"
                            else -> if (isId) "Tutup" else "Close"
                        },
                        hazeState = null,
                        liquidGlassEnabled = settings.liquidGlassEnabled,
                        reduceDynamicBlur = settings.reduceDynamicBlur,
                        onClick = {
                            if (showCollapseArrow) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                isMainExpanded = false
                                scope.launch { mainScrollState.animateScrollTo(0) }
                            } else {
                                stepBackOrDismiss()
                            }
                        },
                        size = 44.dp,
                        iconSize = if (isSubStep || showCollapseArrow) 24.dp else 21.dp,
                        iconTintOverride = ProfileIosBlue,
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(top = 10.dp)
                    )
                }

                AnimatedContent(
                    targetState = step,
                    transitionSpec = {
                        ((fadeIn(tween(180)) +
                            slideInVertically(spring(dampingRatio = 0.84f, stiffness = 240f)) { it / 18 }) togetherWith
                            (fadeOut(tween(130)) +
                                slideOutVertically(tween(130)) { -it / 22 }))
                            .using(
                                SizeTransform(clip = true) { _, _ ->
                                    spring(dampingRatio = 0.86f, stiffness = 260f)
                                }
                            )
                    },
                    label = "profileSheetBody",
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (isExpandedStep || step == ProfileSheetStep.MAIN) Modifier.weight(1f) else Modifier.wrapContentHeight())
                ) { activeStep ->
                    when (activeStep) {
                        ProfileSheetStep.ADJUST -> {
                            val cropItem = pendingCropItem
                            if (cropItem != null) {
                                ProfilePhotoCropStep(
                                    item = cropItem,
                                    isId = isId,
                                    liquidGlassEnabled = settings.liquidGlassEnabled,
                                    reduceDynamicBlur = settings.reduceDynamicBlur,
                                    onBg = onBg,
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
                                                step = ProfileSheetStep.EDIT_PROFILE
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
                                            .clip(RoundedCornerShape(22.dp))
                                            .background(cardBg)
                                            .border(0.5.dp, cardBorder, RoundedCornerShape(22.dp))
                                            .bouncyClickable(pressedScale = 0.96f) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                val oldPath = settings.profileAvatarPath
                                                scope.launch(Dispatchers.IO) {
                                                    runCatching { File(oldPath).delete() }
                                                }
                                                onClearProfileAvatar()
                                                step = ProfileSheetStep.EDIT_PROFILE
                                            }
                                            .padding(horizontal = 16.dp, vertical = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Icon(
                                            imageVector = IosIcons.Trash,
                                            contentDescription = null,
                                            tint = Color(0xFFFF453A),
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = if (isId) "Hapus Foto" else "Remove Photo",
                                            color = Color(0xFFFF453A),
                                            fontSize = 15.5.sp,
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
                                        items(photoPickerList, key = { "avatar_pick_${it.path}" }, contentType = { "avatar_pick" }) { item ->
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
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .bouncyClickable(pressedScale = 0.92f) {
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

                        ProfileSheetStep.EDIT_PROFILE -> {
                            val inputFill = if (isDark) Color(0xFF2C2C2E) else Color(0xFFE5E5EA)
                            val badgeFill = if (isDark) Color(0xFF1C1C1E) else Color.White
                            val badgeBorder = if (isDark) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.10f)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .wrapContentHeight()
                                    .verticalScroll(rememberScrollState())
                                    .padding(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                // Compact Hero Avatar with dark pencil badge -> opens photo picker & cropper
                                Box(
                                    modifier = Modifier
                                        .size(96.dp)
                                        .liquidElasticInteractive(maxDragDp = 5.dp) {
                                            step = ProfileSheetStep.PICKER
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    FramrProfileAvatar(
                                        name = nameDraft.ifBlank { effectiveName },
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
                                            .background(badgeFill)
                                            .border(1.2.dp, badgeBorder, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Edit,
                                            contentDescription = if (isId) "Ubah Foto" else "Change Photo",
                                            tint = onBg,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }

                                Spacer(Modifier.height(12.dp))

                                // Compact photo action pills (dense iOS 26 style)
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .liquidElasticInteractive(maxDragDp = 4.dp) {
                                                step = ProfileSheetStep.PICKER
                                            }
                                            .liquidGlass(
                                                hazeState = null,
                                                liquidGlassEnabled = settings.liquidGlassEnabled,
                                                reduceDynamicBlur = true,
                                                shape = CircleShape
                                            )
                                            .padding(horizontal = 16.dp, vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (isId) "Pilih Foto" else "Choose Photo",
                                            color = ProfileIosBlue,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    if (hasCustomAvatar) {
                                        Box(
                                            modifier = Modifier
                                                .liquidElasticInteractive(maxDragDp = 4.dp) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    val oldPath = settings.profileAvatarPath
                                                    scope.launch(Dispatchers.IO) {
                                                        runCatching { File(oldPath).delete() }
                                                    }
                                                    onClearProfileAvatar()
                                                }
                                                .liquidGlass(
                                                    hazeState = null,
                                                    liquidGlassEnabled = settings.liquidGlassEnabled,
                                                    reduceDynamicBlur = true,
                                                    shape = CircleShape
                                                )
                                                .padding(horizontal = 16.dp, vertical = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = if (isId) "Hapus Profil" else "Remove Photo",
                                                color = Color(0xFFFF453A),
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }

                                Spacer(Modifier.height(18.dp))

                                // Clean iOS 26 grouped input field (compact & crisp)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(inputFill)
                                        .padding(horizontal = 16.dp),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    if (nameDraft.isEmpty()) {
                                        Text(
                                            text = if (isId) "Nama perangkat" else "Device name",
                                            color = muted,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                    BasicTextField(
                                        value = nameDraft,
                                        onValueChange = { if (it.length <= 28) nameDraft = it },
                                        singleLine = true,
                                        textStyle = TextStyle(
                                            color = onBg,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        cursorBrush = SolidColor(ProfileIosBlue),
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                        keyboardActions = KeyboardActions(
                                            onDone = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onSaveProfileName(nameDraft.trim())
                                                step = ProfileSheetStep.MAIN
                                            }
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }

                                Spacer(Modifier.height(16.dp))

                                // Full-width rounded pill Simpan button
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .liquidElasticInteractive(maxDragDp = 5.dp) {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onSaveProfileName(nameDraft.trim())
                                            step = ProfileSheetStep.MAIN
                                        }
                                        .clip(CircleShape)
                                        .background(ProfileIosBlue),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (isId) "Simpan" else "Save",
                                        color = Color.White,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        ProfileSheetStep.MAIN -> {
                            val badgeFill = if (isDark) Color(0xFF1C1C1E) else Color.White
                            val badgeBorder = if (isDark) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.10f)
                            var lockScrollUntilRelease by remember { mutableStateOf(false) }
                            LaunchedEffect(isMainExpanded) {
                                mainScrollState.animateScrollTo(0)
                            }
                            val detentNestedScroll = remember(mainScrollState) {
                                object : NestedScrollConnection {
                                    private var upAccum = 0f
                                    private var downAccum = 0f
                                    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                                        if (source != NestedScrollSource.UserInput) return Offset.Zero
                                        // Consume remainder of the same upward swipe so avatar NEVER scrolls/clips!
                                        if (lockScrollUntilRelease && available.y < 0f) {
                                            return Offset(0f, available.y)
                                        }
                                        // Swipe UP when compact -> expand sheet itself instead of scrolling content!
                                        if (!isMainExpanded && available.y < 0f) {
                                            upAccum += -available.y
                                            if (upAccum > expandThresholdPx * 0.55f) {
                                                upAccum = 0f
                                                lockScrollUntilRelease = true
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                isMainExpanded = true
                                            }
                                            return Offset(0f, available.y)
                                        }
                                        // Swipe DOWN at top when expanded -> return smoothly to initial compact detent
                                        if (isMainExpanded && mainScrollState.value == 0 && available.y > 0f) {
                                            downAccum += available.y
                                            if (downAccum > expandThresholdPx) {
                                                downAccum = 0f
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                isMainExpanded = false
                                            }
                                            return Offset(0f, available.y)
                                        }
                                        // Swipe DOWN at top when compact -> dismiss sheet
                                        if (!isMainExpanded && mainScrollState.value == 0 && available.y > 0f) {
                                            downAccum += available.y
                                            if (downAccum > dismissThresholdPx) {
                                                downAccum = 0f
                                                onDismiss()
                                            }
                                            return Offset(0f, available.y)
                                        }
                                        upAccum = 0f
                                        downAccum = 0f
                                        return Offset.Zero
                                    }

                                    override suspend fun onPreFling(available: Velocity): Velocity {
                                        upAccum = 0f
                                        downAccum = 0f
                                        if (lockScrollUntilRelease || !isMainExpanded) {
                                            lockScrollUntilRelease = false
                                            return available
                                        }
                                        return Velocity.Zero
                                    }
                                }
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .nestedScroll(detentNestedScroll)
                                    .verticalScroll(mainScrollState)
                                    .padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                // Hero Avatar (tap opens clean Edit Profil view)
                                Box(
                                    modifier = Modifier
                                        .size(96.dp)
                                        .liquidElasticInteractive(maxDragDp = 6.dp) {
                                            openEditProfile()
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
                                            .background(badgeFill)
                                            .border(1.2.dp, badgeBorder, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Edit,
                                            contentDescription = if (isId) "Edit Profil" else "Edit Profile",
                                            tint = onBg,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }

                                Spacer(Modifier.height(12.dp))

                                Text(
                                    text = effectiveName,
                                    color = onBg,
                                    fontSize = 23.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = (-0.4).sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )

                                Spacer(Modifier.height(8.dp))

                                // Clean iOS 26 Liquid Glass "Edit profil" pill
                                Box(
                                    modifier = Modifier
                                        .liquidElasticInteractive(maxDragDp = 5.dp) {
                                            openEditProfile()
                                        }
                                        .liquidGlass(
                                            hazeState = null,
                                            shape = CircleShape,
                                            liquidGlassEnabled = settings.liquidGlassEnabled,
                                            reduceDynamicBlur = settings.reduceDynamicBlur
                                        )
                                        .padding(horizontal = 16.dp, vertical = 7.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (isId) "Edit profil" else "Edit profile",
                                        color = ProfileIosBlue,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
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
                                    animationSpec = spring(dampingRatio = 0.68f, stiffness = 240f),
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

                                // Section 1: Berbagi Terdekat (matches SettingsCard 22.dp geometry)
                                ProfileSectionLabel(
                                    text = "FRDROP",
                                    color = muted
                                )
                                ProfileCard(cardBg = cardBg, cardBorder = cardBorder) {
                                    ProfileActionRow(
                                        icon = Icons.Rounded.WifiTethering,
                                        iconTint = onBg,
                                        title = if (isId) "Nama Perangkat" else "Device Name",
                                        trailingText = effectiveName,
                                        onBg = onBg,
                                        muted = muted,
                                        onClick = { openEditProfile() }
                                    )
                                }

                                Spacer(Modifier.height(18.dp))

                                // Section 2: Tampilan (uses Framr's EXACT BouncySegmentedRow + BouncyIosToggle!)
                                ProfileSectionLabel(
                                    text = if (isId) "TAMPILAN" else "DISPLAY",
                                    color = muted
                                )
                                ProfileCard(cardBg = cardBg, cardBorder = cardBorder) {
                                    if (onGridColumnsChange != null) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = if (isId) "Kolom Grid" else "Grid Columns",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Medium,
                                                color = onBg
                                            )
                                            BouncySegmentedRow(
                                                options = listOf(3 to "3", 4 to "4", 5 to "5"),
                                                selected = settings.gridColumns.coerceIn(3, 5),
                                                onSelect = onGridColumnsChange,
                                                modifier = Modifier.width(148.dp),
                                                height = 34.dp
                                            )
                                        }
                                        HorizontalDivider(
                                            thickness = 0.5.dp,
                                            color = dividerCol,
                                            modifier = Modifier.padding(start = 16.dp, end = 16.dp)
                                        )
                                    }
                                    ProfileSwitchRow(
                                        title = "Liquid Glass",
                                        checked = settings.liquidGlassEnabled,
                                        onBg = onBg,
                                        onCheckedChange = onToggleLiquidGlass
                                    )
                                    HorizontalDivider(
                                        thickness = 0.5.dp,
                                        color = dividerCol,
                                        modifier = Modifier.padding(start = 16.dp, end = 16.dp)
                                    )
                                    ProfileSwitchRow(
                                        title = if (isId) "Kurangi Animasi" else "Reduce Motion",
                                        checked = settings.reduceAnimation,
                                        onBg = onBg,
                                        onCheckedChange = onToggleReduceAnimation
                                    )
                                }

                                Spacer(Modifier.height(18.dp))

                                // Section 3: Utilitas (uses Framr's EXACT SF-Symbol IosIcons!)
                                ProfileSectionLabel(
                                    text = if (isId) "UTILITAS" else "UTILITIES",
                                    color = muted
                                )
                                ProfileCard(cardBg = cardBg, cardBorder = cardBorder) {
                                    ProfileActionRow(
                                        icon = IosIcons.Lock,
                                        iconTint = onBg,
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
                                        thickness = 0.5.dp,
                                        color = dividerCol,
                                        modifier = Modifier.padding(start = 52.dp, end = 16.dp)
                                    )
                                    ProfileActionRow(
                                        icon = IosIcons.Trash,
                                        iconTint = onBg,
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
                                            thickness = 0.5.dp,
                                            color = dividerCol,
                                            modifier = Modifier.padding(start = 52.dp, end = 16.dp)
                                        )
                                        ProfileActionRow(
                                            icon = IosIcons.Settings,
                                            iconTint = onBg,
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
}

@Composable
private fun ProfilePhotoCropStep(
    item: MediaItem,
    isId: Boolean,
    liquidGlassEnabled: Boolean,
    reduceDynamicBlur: Boolean,
    onBg: Color,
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
    var imgRatio by remember(item.uri) {
        mutableFloatStateOf(
            if (item.width > 0 && item.height > 0) {
                (item.width.toFloat() / item.height.toFloat()).coerceIn(0.2f, 5f)
            } else 1f
        )
    }

    val animatedRotation by animateFloatAsState(
        targetValue = rotationDeg.toFloat(),
        animationSpec = spring(dampingRatio = 0.60f, stiffness = 340f),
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

            // Preserve FULL un-cropped aspect ratio (9:16, 16:9, 3:4, etc.) so user can pan to ANY region!
            // Shorter side matches cropSideDp (identical to saveCroppedProfileAvatar baseScale).
            val baseDisplayWDp = if (imgRatio >= 1f) cropSideDp * imgRatio else cropSideDp
            val baseDisplayHDp = if (imgRatio >= 1f) cropSideDp else cropSideDp / imgRatio
            val baseDisplayWPx = with(density) { baseDisplayWDp.toPx() }
            val baseDisplayHPx = with(density) { baseDisplayHDp.toPx() }
            val isQuarterRot = (rotationDeg % 180) != 0

            // Re-clamp pan offsets cleanly whenever aspect ratio or 90-degree rotation updates
            LaunchedEffect(imgRatio, rotationDeg, cropSidePx) {
                val effW = (if (isQuarterRot) baseDisplayHPx else baseDisplayWPx) * zoom
                val effH = (if (isQuarterRot) baseDisplayWPx else baseDisplayHPx) * zoom
                val maxX = ((effW - cropSidePx) / 2f).coerceAtLeast(0f)
                val maxY = ((effH - cropSidePx) / 2f).coerceAtLeast(0f)
                offsetX = offsetX.coerceIn(-maxX, maxX)
                offsetY = offsetY.coerceIn(-maxY, maxY)
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(item.uri, cropSidePx, imgRatio, rotationDeg) {
                        detectTransformGestures { _, pan, gestureZoom, _ ->
                            val newZoom = (zoom * gestureZoom).coerceIn(1f, 4f)
                            val effW = (if (isQuarterRot) baseDisplayHPx else baseDisplayWPx) * newZoom
                            val effH = (if (isQuarterRot) baseDisplayWPx else baseDisplayHPx) * newZoom
                            val maxPanX = ((effW - cropSidePx) / 2f).coerceAtLeast(0f)
                            val maxPanY = ((effH - cropSidePx) / 2f).coerceAtLeast(0f)
                            zoom = newZoom
                            offsetX = (offsetX + pan.x).coerceIn(-maxPanX, maxPanX)
                            offsetY = (offsetY + pan.y).coerceIn(-maxPanY, maxPanY)
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = req,
                    contentDescription = item.displayName,
                    contentScale = ContentScale.Fit,
                    onSuccess = { success ->
                        val sz = success.painter.intrinsicSize
                        if (sz.width > 0f && sz.height > 0f) {
                            imgRatio = (sz.width / sz.height).coerceIn(0.2f, 5f)
                        }
                    },
                    modifier = Modifier
                        .requiredSize(width = baseDisplayWDp, height = baseDisplayHDp)
                        .graphicsLayer {
                            scaleX = zoom
                            scaleY = zoom
                            translationX = offsetX
                            translationY = offsetY
                            rotationZ = animatedRotation
                        }
                )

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

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .height(44.dp)
                    .liquidElasticInteractive(maxDragDp = 7.dp) {
                        if (!saving) onCancel()
                    }
                    .liquidGlass(
                        hazeState = null,
                        liquidGlassEnabled = liquidGlassEnabled,
                        reduceDynamicBlur = reduceDynamicBlur,
                        shape = CircleShape
                    )
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isId) "Batal" else "Cancel",
                    color = onBg,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            GlassCircleButton(
                icon = Icons.Rounded.Rotate90DegreesCw,
                contentDescription = if (isId) "Putar" else "Rotate",
                hazeState = null,
                liquidGlassEnabled = liquidGlassEnabled,
                reduceDynamicBlur = reduceDynamicBlur,
                onClick = {
                    if (!saving) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        rotationDeg = (rotationDeg + 90) % 360
                    }
                },
                size = 44.dp,
                iconSize = 22.dp
            )

            Box(
                modifier = Modifier
                    .height(44.dp)
                    .liquidElasticInteractive(maxDragDp = 7.dp) {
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
                    .clip(CircleShape)
                    .background(if (saving) ProfileIosBlue.copy(alpha = 0.55f) else ProfileIosBlue)
                    .padding(horizontal = 22.dp),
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
private fun ProfileCard(
    cardBg: Color,
    cardBorder: Color,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(cardBg)
            .border(0.5.dp, cardBorder, RoundedCornerShape(22.dp))
    ) {
        content()
    }
}

@Composable
private fun ProfileSectionLabel(
    text: String,
    color: Color
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = color,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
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
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.width(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Medium,
            color = onBg,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (!trailingText.isNullOrBlank()) {
            Text(
                text = trailingText,
                style = MaterialTheme.typography.bodyMedium,
                color = muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.width(4.dp))
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = muted.copy(alpha = 0.7f),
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
    val rowInteraction = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = rowInteraction,
                indication = null
            ) { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Medium,
            color = onBg,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.width(12.dp))
        BouncyIosToggle(
            checked = checked,
            onCheckedChange = onCheckedChange,
            interactionSource = rowInteraction
        )
    }
}
