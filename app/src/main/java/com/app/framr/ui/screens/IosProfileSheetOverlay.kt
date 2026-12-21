package com.app.framr.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoLibrary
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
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

private suspend fun saveProfileAvatarFromMedia(
    context: Context,
    item: MediaItem
): Pair<String, Long>? = withContext(Dispatchers.IO) {
    runCatching {
        val optsBounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(item.uri)?.use {
            BitmapFactory.decodeStream(it, null, optsBounds)
        }
        val maxSide = maxOf(optsBounds.outWidth, optsBounds.outHeight).coerceAtLeast(1)
        var sample = 1
        while (maxSide / sample > 1024) sample *= 2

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

        val matrix = Matrix().apply {
            when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> postRotate(90f)
                ExifInterface.ORIENTATION_ROTATE_180 -> postRotate(180f)
                ExifInterface.ORIENTATION_ROTATE_270 -> postRotate(270f)
                ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> postScale(-1f, 1f)
                ExifInterface.ORIENTATION_FLIP_VERTICAL -> postScale(1f, -1f)
                ExifInterface.ORIENTATION_TRANSPOSE -> { postRotate(90f); postScale(-1f, 1f) }
                ExifInterface.ORIENTATION_TRANSVERSE -> { postRotate(270f); postScale(-1f, 1f) }
            }
        }
        val oriented = if (!matrix.isIdentity) {
            Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true).also {
                if (it !== decoded) decoded.recycle()
            }
        } else decoded

        val side = minOf(oriented.width, oriented.height)
        val x = ((oriented.width - side) / 2).coerceAtLeast(0)
        val y = ((oriented.height - side) / 2).coerceAtLeast(0)
        val square = Bitmap.createBitmap(oriented, x, y, side, side)
        if (square !== oriented) oriented.recycle()

        val scaled = if (side > 512) {
            Bitmap.createScaledBitmap(square, 512, 512, true).also {
                if (it !== square) square.recycle()
            }
        } else square

        val outFile = File(context.filesDir, "profile_avatar.jpg")
        FileOutputStream(outFile).use { fos ->
            scaled.compress(Bitmap.CompressFormat.JPEG, 90, fos)
        }
        scaled.recycle()
        outFile.absolutePath to System.currentTimeMillis()
    }.getOrNull()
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
 * Connects the user's local display name & avatar directly to Nearby Share (Berbagi).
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
    onOpenVault: () -> Unit,
    onOpenTrash: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val strings = LocalStrings.current
    val isId = strings.language == AppLanguage.INDONESIAN
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    var editingName by remember { mutableStateOf(false) }
    var nameDraft by remember(settings.profileName) { mutableStateOf(settings.profileName) }
    var pickingPhoto by remember { mutableStateOf(false) }

    LaunchedEffect(visible) {
        if (!visible) {
            editingName = false
            pickingPhoto = false
            nameDraft = settings.profileName
        }
    }

    if (visible) {
        BackHandler {
            when {
                pickingPhoto -> pickingPhoto = false
                editingName -> {
                    editingName = false
                    nameDraft = settings.profileName
                }
                else -> onDismiss()
            }
        }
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
    val photoPickerList = remember(mediaItems) {
        mediaItems.filter { !it.isVideo }.distinctBy { it.path }.take(120)
    }

    val sheetBg = if (isDark) Color(0xFF141416) else Color(0xFFF2F2F7)
    val groupBg = if (isDark) Color(0xFF1F1F23) else Color.White
    val dividerCol = if (isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.08f)
    val onBg = if (isDark) Color.White else Color(0xFF111113)
    val muted = if (isDark) Color(0xFF9E9EA4) else Color(0xFF6E6E73)
    val closeBg = if (isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.07f)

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
    val statsLabel = remember(photoStats, isId) {
        val (p, v, bytes) = photoStats
        val pText = if (isId) "${nf.format(p)} Foto" else "${nf.format(p)} Photos"
        val vText = if (isId) "${nf.format(v)} Video" else "${nf.format(v)} Videos"
        "$pText, $vText · ${formatProfileStorage(bytes)}"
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
                    .background(Color.Black.copy(alpha = 0.48f))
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
                animationSpec = spring(dampingRatio = 0.84f, stiffness = 360f)
            ) + fadeIn(tween(180)),
            exit = slideOutVertically(
                targetOffsetY = { it },
                animationSpec = tween(210, easing = FastOutLinearInEasing)
            ) + fadeOut(tween(160)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .fillMaxHeight(0.88f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
                    .background(sheetBg)
                    .imePadding()
                    .navigationBarsPadding()
            ) {
                // Top handle & Apple-style header row
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp, start = 16.dp, end = 16.dp, bottom = 6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .width(38.dp)
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(if (isDark) Color.White.copy(alpha = 0.22f) else Color.Black.copy(alpha = 0.16f))
                    )
                    if (pickingPhoto) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .padding(top = 12.dp)
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(closeBg)
                                .bouncyClickable(pressedScale = 0.88f) { pickingPhoto = false },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ArrowBack,
                                contentDescription = if (isId) "Kembali" else "Back",
                                tint = onBg,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = if (isId) "Pilih Foto Profil" else "Choose Profile Photo",
                            color = onBg,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(top = 12.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(top = 12.dp)
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(closeBg)
                            .bouncyClickable(pressedScale = 0.88f) { onDismiss() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = if (isId) "Tutup" else "Close",
                            tint = onBg,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                AnimatedContent(
                    targetState = pickingPhoto,
                    transitionSpec = {
                        (fadeIn(tween(200, easing = FastOutSlowInEasing)) +
                            slideInVertically(spring(dampingRatio = 0.86f, stiffness = 360f)) { it / 16 }) togetherWith
                            (fadeOut(tween(140, easing = FastOutLinearInEasing)))
                    },
                    label = "profileSheetBody",
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) { inPicker ->
                    if (inPicker) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            if (hasCustomAvatar) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 6.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(groupBg)
                                        .bouncyClickable(pressedScale = 0.97f) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            val oldPath = settings.profileAvatarPath
                                            scope.launch(Dispatchers.IO) {
                                                runCatching { File(oldPath).delete() }
                                            }
                                            onClearProfileAvatar()
                                            pickingPhoto = false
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
                                        text = if (isId) "Hapus Foto Profil (Pakai Inisial)" else "Remove Photo (Use Initials)",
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
                                        text = if (isId) "Belum ada foto di galeri" else "No photos in library",
                                        color = muted,
                                        fontSize = 14.sp
                                    )
                                }
                            } else {
                                LazyVerticalGrid(
                                    columns = GridCells.Fixed(3),
                                    contentPadding = PaddingValues(14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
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
                                                .clip(RoundedCornerShape(12.dp))
                                                .bouncyClickable(pressedScale = 0.93f) {
                                                    scope.launch {
                                                        val saved = saveProfileAvatarFromMedia(context, item)
                                                        if (saved != null) {
                                                            onSaveProfileAvatar(saved.first, saved.second)
                                                            pickingPhoto = false
                                                        }
                                                    }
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
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 18.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            // Centered Apple iOS 26 Photos Hero Avatar + Name + Stats
                            Box(
                                modifier = Modifier
                                    .size(94.dp)
                                    .bouncyClickable(pressedScale = 0.93f) { pickingPhoto = true },
                                contentAlignment = Alignment.Center
                            ) {
                                FramrProfileAvatar(
                                    name = effectiveName,
                                    avatarPath = settings.profileAvatarPath,
                                    avatarVersion = settings.profileAvatarVersion,
                                    size = 88.dp,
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

                            Spacer(Modifier.height(14.dp))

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
                                                text = if (isId) "Nama profil kamu" else "Your profile name",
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
                                        .padding(horizontal = 10.dp, vertical = 4.dp),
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
                                text = statsLabel,
                                color = muted,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Medium,
                                textAlign = TextAlign.Center
                            )

                            Spacer(Modifier.height(22.dp))

                            // Section 1: Identitas Berbagi Terdekat
                            ProfileSectionLabel(
                                text = if (isId) "IDENTITAS BERBAGI TERDEKAT" else "NEARBY SHARE IDENTITY",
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
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 52.dp),
                                    color = dividerCol
                                )
                                ProfileActionRow(
                                    icon = Icons.Rounded.PhotoLibrary,
                                    iconTint = ProfileIosGreen,
                                    title = if (isId) "Foto Profil" else "Profile Photo",
                                    trailingText = if (hasCustomAvatar) {
                                        if (isId) "Ubah" else "Edit"
                                    } else {
                                        if (isId) "Pilih" else "Choose"
                                    },
                                    onBg = onBg,
                                    muted = muted,
                                    onClick = { pickingPhoto = true }
                                )
                            }

                            Spacer(Modifier.height(20.dp))

                            // Section 2: Tampilan Cepat (iOS 26 Photos View Options)
                            ProfileSectionLabel(
                                text = if (isId) "OPSI TAMPILAN" else "VIEW OPTIONS",
                                color = muted
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(groupBg)
                            ) {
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

                            Spacer(Modifier.height(20.dp))

                            // Section 3: Pintasan Utilitas (Brankas & Baru Dihapus)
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
                                    trailingText = if (trashCount > 0) trashCount.toString() else null,
                                    onBg = onBg,
                                    muted = muted,
                                    onClick = {
                                        onDismiss()
                                        onOpenTrash()
                                    }
                                )
                            }

                            Spacer(Modifier.height(28.dp))
                        }
                    }
                }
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
        letterSpacing = 0.4.sp,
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
            .bouncyClickable(pressedScale = 0.98f, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp),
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
            color = onBg,
            fontSize = 15.5.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )
        if (!trailingText.isNullOrBlank()) {
            Text(
                text = trailingText,
                color = muted,
                fontSize = 14.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(end = 4.dp)
            )
        }
        Icon(
            imageVector = Icons.Rounded.KeyboardArrowRight,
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
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            color = onBg,
            fontSize = 15.5.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = ProfileIosGreen
            )
        )
    }
}
