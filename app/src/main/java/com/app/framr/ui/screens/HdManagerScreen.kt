package com.app.framr.ui.screens

import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.app.framr.data.AppLanguage
import com.app.framr.data.HdTaskManager
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.offset
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntSize
import com.app.framr.data.HdSourceRegistry
import kotlin.math.roundToInt
import com.app.framr.data.HdTaskStatus
import com.app.framr.data.MediaItem
import com.app.framr.ui.components.GlassCircleButton
import com.app.framr.ui.components.IosIcons
import com.app.framr.ui.components.LocalLiquidBackdrop
import com.app.framr.ui.components.bouncyClickable
import com.app.framr.ui.components.liquidGlass
import com.app.framr.ui.i18n.LocalStrings
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class HdHistoryItem(
    val file: File,
    val path: String,
    val name: String,
    val sizeBytes: Long,
    val lastModifiedMs: Long
) {
    fun toMediaItem(): MediaItem = MediaItem(
        id = path.hashCode().toLong(),
        uri = Uri.fromFile(file),
        path = path,
        displayName = name,
        bucketName = "Framr HD",
        mimeType = if (name.endsWith(".png", ignoreCase = true)) "image/png" else "image/jpeg",
        isVideo = false,
        durationMs = 0L,
        sizeBytes = sizeBytes,
        width = 0,
        height = 0,
        dateModifiedSec = lastModifiedMs / 1000L
    )
}

object HdHistoryRepository {
    private val IMAGE_EXTS = setOf("jpg", "jpeg", "png", "webp")

    suspend fun loadSavedHdFiles(): List<HdHistoryItem> = withContext(Dispatchers.IO) {
        val hdDir = runCatching {
            val picDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
            File(picDir, "Framr HD")
        }.getOrNull() ?: return@withContext emptyList()
        if (!hdDir.exists() || !hdDir.isDirectory) return@withContext emptyList()
        val files = runCatching { hdDir.listFiles() }.getOrNull().orEmpty()
        files.asSequence()
            .filter { it.isFile && !it.name.startsWith(".") && it.extension.lowercase() in IMAGE_EXTS && it.length() > 0L }
            .map { f ->
                HdHistoryItem(
                    file = f,
                    path = f.absolutePath,
                    name = f.name,
                    sizeBytes = f.length(),
                    lastModifiedMs = f.lastModified()
                )
            }
            .sortedByDescending { it.lastModifiedMs }
            .toList()
    }

    suspend fun deleteHdFiles(context: Context, paths: Collection<String>): Int = withContext(Dispatchers.IO) {
        var deleted = 0
        val deletedPaths = ArrayList<String>(paths.size)
        for (p in paths) {
            val f = File(p)
            val ok = if (f.exists()) f.delete() else true
            if (ok) {
                deleted++
                deletedPaths.add(p)
                runCatching {
                    context.contentResolver.delete(
                        MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                        "${MediaStore.MediaColumns.DATA} = ?",
                        arrayOf(p)
                    )
                }
            }
        }
        if (deletedPaths.isNotEmpty()) {
            runCatching {
                MediaScannerConnection.scanFile(context, deletedPaths.toTypedArray(), null, null)
            }
        }
        deleted
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HdManagerScreen(
    hazeState: HazeState,
    liquidGlassEnabled: Boolean,
    reduceDynamicBlur: Boolean,
    allMediaItems: List<MediaItem> = emptyList(),
    onOpenItem: (MediaItem) -> Unit,
    onMediaChanged: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val strings = LocalStrings.current
    val isId = strings.language == AppLanguage.INDONESIAN

    val bg = MaterialTheme.colorScheme.background
    val isDark = bg.luminance() < 0.5f
    val onBg = MaterialTheme.colorScheme.onBackground
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val cardBg = if (isDark) Color(0xFF1C1C1E) else Color.White
    val iosBlue = if (isDark) Color(0xFF0A84FF) else Color(0xFF007AFF)
    val iosRed = Color(0xFFFF453A)

    val hdBackdrop = rememberLayerBackdrop {
        drawRect(bg)
        drawContent()
    }
    val hdTask by HdTaskManager.state.collectAsState()
    var historyItems by remember { mutableStateOf<List<HdHistoryItem>>(emptyList()) }
    var isLoadingHistory by remember { mutableStateOf(true) }
    var isSelectionMode by remember { mutableStateOf(false) }
    var selectedPaths by remember { mutableStateOf<Set<String>>(emptySet()) }
    var isSavingPending by remember { mutableStateOf(false) }
    var comparingItem by remember { mutableStateOf<HdHistoryItem?>(null) }

    val dateFormatter = remember { SimpleDateFormat("d MMM yyyy · HH:mm", Locale("id", "ID")) }

    suspend fun refreshHistory() {
        historyItems = HdHistoryRepository.loadSavedHdFiles()
        isLoadingHistory = false
        selectedPaths = selectedPaths.filter { p -> historyItems.any { it.path == p } }.toSet()
        if (historyItems.isEmpty()) isSelectionMode = false
    }

    LaunchedEffect(hdTask.status, hdTask.isSaved) {
        refreshHistory()
    }

    BackHandler(enabled = true) {
        if (isSelectionMode) {
            isSelectionMode = false
            selectedPaths = emptySet()
        } else {
            onBack()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bg)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(hdBackdrop)
                .statusBarsPadding(),
            contentPadding = PaddingValues(
                top = 68.dp,
                bottom = 128.dp,
                start = 16.dp,
                end = 16.dp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "header") {
                Column(modifier = Modifier.padding(bottom = 4.dp)) {
                    Text(
                        text = if (isId) "Manajemen Proses HD" else "HD Process Manager",
                        color = onBg,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.6).sp
                    )
                    Spacer(Modifier.height(4.dp))
                    val totalSizeMb = historyItems.sumOf { it.sizeBytes } / 1_048_576.0
                    Text(
                        text = if (isId) {
                            "${historyItems.size} hasil foto HD · ${String.format(Locale.US, "%.1f", totalSizeMb)} MB di Pictures/Framr HD"
                        } else {
                            "${historyItems.size} HD results · ${String.format(Locale.US, "%.1f", totalSizeMb)} MB in Pictures/Framr HD"
                        },
                        color = muted,
                        fontSize = 13.sp
                    )
                }
            }

            // Active / Pending Background HD Task Card (with real photo preview!)
            if (hdTask.status == HdTaskStatus.RUNNING || (hdTask.status == HdTaskStatus.COMPLETED && !hdTask.isSaved)) {
                item(key = "active_hd_task") {
                    val isRunning = hdTask.status == HdTaskStatus.RUNNING
                    val accent = if (isRunning) iosBlue else Color(0xFF30D158)
                    val completedRes = hdTask.result
                    val completedBmp = remember(completedRes) {
                        completedRes?.enhancedPreview?.takeIf { !it.isRecycled }?.asImageBitmap()
                    }
                    val sourceThumbReq = remember(hdTask.itemUri) {
                        if (hdTask.itemUri.isNotBlank()) {
                            ImageRequest.Builder(context)
                                .data(Uri.parse(hdTask.itemUri))
                                .size(240)
                                .allowRgb565(true)
                                .crossfade(false)
                                .build()
                        } else null
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(cardBg)
                            .border(
                                1.dp,
                                accent.copy(alpha = if (isDark) 0.38f else 0.28f),
                                RoundedCornerShape(22.dp)
                            )
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Large visual preview of the completed HD result photo so user knows immediately which photo it is!
                        if (!isRunning && completedBmp != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(210.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color.Black.copy(alpha = 0.85f))
                            ) {
                                Image(
                                    bitmap = completedBmp,
                                    contentDescription = hdTask.itemName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(10.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.68f))
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    val sizeMb = if (hdTask.outputBytes >= 1_048_576L) {
                                        String.format(Locale.US, "%.2f MB", hdTask.outputBytes / 1_048_576.0)
                                    } else {
                                        "${(hdTask.outputBytes / 1024L).coerceAtLeast(1L)} KB"
                                    }
                                    Text(
                                        text = "${hdTask.scaleLabel.ifBlank { "HD" }} · ${hdTask.outputWidth}×${hdTask.outputHeight} · $sizeMb",
                                        color = Color.White,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                if (isRunning && sourceThumbReq != null) {
                                    AsyncImage(
                                        model = sourceThumbReq,
                                        contentDescription = hdTask.itemName,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (isDark) Color(0xFF2C2C2E) else Color(0xFFE5E5EA))
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Outlined.AutoAwesome,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = hdTask.itemName.ifBlank { if (isId) "Memproses Foto HD" else "Processing HD Photo" },
                                        color = onBg,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = hdTask.statusText.ifBlank {
                                            if (isRunning) "${hdTask.percent}%" else if (isId) "Selesai, siap disimpan" else "Ready to save"
                                        },
                                        color = muted,
                                        fontSize = 12.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(accent.copy(alpha = 0.16f))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = if (isRunning) "${hdTask.percent}%" else if (isId) "Selesai" else "Done",
                                    color = accent,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        if (isRunning) {
                            LinearProgressIndicator(
                                progress = { (hdTask.percent / 100f).coerceIn(0f, 1f) },
                                color = iosBlue,
                                trackColor = onBg.copy(alpha = 0.12f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(CircleShape)
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(iosRed.copy(alpha = 0.16f))
                                    .bouncyClickable(pressedScale = 0.96f) {
                                        HdTaskManager.cancelTask(context, !isId)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (isId) "Batalkan Proses HD" else "Cancel HD Process",
                                    color = iosRed,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(iosBlue)
                                    .bouncyClickable(pressedScale = 0.96f) {
                                        if (isSavingPending) return@bouncyClickable
                                        isSavingPending = true
                                        scope.launch {
                                            val ok = HdTaskManager.saveCompletedToGallery(context, !isId) != null
                                            isSavingPending = false
                                            if (ok) {
                                                refreshHistory()
                                                onMediaChanged()
                                            }
                                            Toast.makeText(
                                                context,
                                                if (ok) (if (isId) "Tersimpan ke Pictures/Framr HD" else "Saved to Pictures/Framr HD")
                                                else (if (isId) "Gagal menyimpan hasil HD" else "Failed to save HD result"),
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (isSavingPending) {
                                        if (isId) "Menyimpan..." else "Saving..."
                                    } else {
                                        if (isId) "Simpan Hasil HD ke Galeri" else "Save HD Result to Gallery"
                                    },
                                    color = Color.White,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            if (isSelectionMode && historyItems.isNotEmpty()) {
                item(key = "select_all_row") {
                    val allSelected = selectedPaths.size == historyItems.size
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isId) "${selectedPaths.size} dipilih" else "${selectedPaths.size} selected",
                            color = muted,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = if (allSelected) {
                                if (isId) "Batal Pilih Semua" else "Deselect All"
                            } else {
                                if (isId) "Pilih Semua" else "Select All"
                            },
                            color = iosBlue,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.bouncyClickable(pressedScale = 0.94f) {
                                selectedPaths = if (allSelected) emptySet() else historyItems.map { it.path }.toSet()
                            }
                        )
                    }
                }
            }

            if (!isLoadingHistory && historyItems.isEmpty()) {
                item(key = "empty_hd_history") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 56.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            tint = muted.copy(alpha = 0.55f),
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = if (isId) "Belum ada riwayat foto HD" else "No HD photos yet",
                            color = onBg,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (isId) {
                                "Foto yang sudah kamu simpan dari AI HD akan tampil sebagai galeri di sini."
                            } else {
                                "Photos you save from AI HD will appear in a visual gallery here."
                            },
                            color = muted,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(horizontal = 24.dp),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            } else {
                // Visual 2-column HD Photo Gallery Grid (easy to scan even with dozens of HD photos!)
                val rows = historyItems.chunked(2)
                items(
                    items = rows,
                    key = { row -> row.joinToString("|") { it.path } }
                ) { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        for (hdItem in rowItems) {
                            val isSelected = hdItem.path in selectedPaths
                            val sizeText = if (hdItem.sizeBytes >= 1_048_576L) {
                                String.format(Locale.US, "%.2f MB", hdItem.sizeBytes / 1_048_576.0)
                            } else {
                                "${(hdItem.sizeBytes / 1024L).coerceAtLeast(1L)} KB"
                            }
                            val dateText = remember(hdItem.lastModifiedMs) {
                                dateFormatter.format(Date(hdItem.lastModifiedMs))
                            }
                            val req = remember(hdItem.path) {
                                ImageRequest.Builder(context)
                                    .data(hdItem.file)
                                    .size(420)
                                    .allowRgb565(true)
                                    .crossfade(false)
                                    .build()
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(0.88f)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(if (isDark) Color(0xFF2C2C2E) else Color(0xFFE5E5EA))
                                    .border(
                                        width = if (isSelected) 2.2.dp else 0.5.dp,
                                        color = if (isSelected) iosBlue else onBg.copy(alpha = if (isDark) 0.12f else 0.08f),
                                        shape = RoundedCornerShape(18.dp)
                                    )
                                    .combinedClickable(
                                        onClick = {
                                            if (isSelectionMode) {
                                                selectedPaths = if (isSelected) selectedPaths - hdItem.path else selectedPaths + hdItem.path
                                            } else {
                                                comparingItem = hdItem
                                            }
                                        },
                                        onLongClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            isSelectionMode = true
                                            selectedPaths = selectedPaths + hdItem.path
                                        }
                                    )
                            ) {
                                AsyncImage(
                                    model = req,
                                    contentDescription = hdItem.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )

                                // Soft bottom scrim with crisp size + date overlay
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .fillMaxWidth()
                                        .background(
                                            Brush.verticalGradient(
                                                0.0f to Color.Transparent,
                                                1.0f to Color.Black.copy(alpha = 0.72f)
                                            )
                                        )
                                        .padding(horizontal = 10.dp, vertical = 8.dp)
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                        Text(
                                            text = sizeText,
                                            color = Color.White,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = dateText,
                                            color = Color.White.copy(alpha = 0.80f),
                                            fontSize = 10.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                if (isSelectionMode) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(8.dp)
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(if (isSelected) Color.White else Color.Black.copy(alpha = 0.42f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                            contentDescription = null,
                                            tint = if (isSelected) iosBlue else Color.White,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }
                            }
                        }
                        if (rowItems.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // Floating iOS Liquid Glass Back Button + Select Pill (uses sibling hdBackdrop to prevent recursive RenderNode crash!)
        CompositionLocalProvider(LocalLiquidBackdrop provides hdBackdrop) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassCircleButton(
                    icon = IosIcons.ChevronLeft,
                    contentDescription = strings.back,
                    hazeState = hazeState,
                    liquidGlassEnabled = liquidGlassEnabled,
                    reduceDynamicBlur = reduceDynamicBlur,
                    darkOverride = isDark,
                    size = 48.dp,
                    iconSize = 24.dp,
                    onClick = {
                        if (isSelectionMode) {
                            isSelectionMode = false
                            selectedPaths = emptySet()
                        } else {
                            onBack()
                        }
                    }
                )

                if (historyItems.isNotEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        androidx.compose.animation.AnimatedVisibility(
                            visible = isSelectionMode && selectedPaths.isNotEmpty(),
                            enter = fadeIn() + androidx.compose.animation.scaleIn(
                                initialScale = 0.82f,
                                animationSpec = spring(dampingRatio = 0.62f, stiffness = 360f)
                            ),
                            exit = fadeOut() + androidx.compose.animation.scaleOut(targetScale = 0.85f)
                        ) {
                            Row(
                                modifier = Modifier
                                    .height(42.dp)
                                    .shadow(
                                        elevation = if (isDark) 12.dp else 4.dp,
                                        shape = CircleShape,
                                        ambientColor = iosRed.copy(alpha = 0.35f)
                                    )
                                    .clip(CircleShape)
                                    .background(iosRed)
                                    .bouncyClickable(pressedScale = 0.92f) {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        val toDelete = selectedPaths.toList()
                                        scope.launch {
                                            val deletedCount = HdHistoryRepository.deleteHdFiles(context, toDelete)
                                            toDelete.forEach { p -> HdSourceRegistry.remove(context, File(p).name) }
                                            isSelectionMode = false
                                            selectedPaths = emptySet()
                                            refreshHistory()
                                            onMediaChanged()
                                            Toast.makeText(
                                                context,
                                                if (isId) "$deletedCount foto HD dihapus" else "$deletedCount HD photos deleted",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                    .padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(17.dp)
                                )
                                Text(
                                    text = if (isId) "Hapus (${selectedPaths.size})" else "Delete (${selectedPaths.size})",
                                    color = Color.White,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .height(42.dp)
                                .shadow(
                                    elevation = if (isDark) 14.dp else 4.dp,
                                    shape = CircleShape,
                                    ambientColor = Color.Black.copy(alpha = if (isDark) 0.45f else 0.10f)
                                )
                                .liquidGlass(
                                    hazeState = hazeState,
                                    liquidGlassEnabled = liquidGlassEnabled,
                                    reduceDynamicBlur = reduceDynamicBlur,
                                    shape = CircleShape,
                                    darkOverride = isDark,
                                    elevatedPopover = !isDark
                                )
                                .bouncyClickable(pressedScale = 0.92f) {
                                    if (isSelectionMode) {
                                        isSelectionMode = false
                                        selectedPaths = emptySet()
                                    } else {
                                        isSelectionMode = true
                                    }
                                }
                                .padding(horizontal = 18.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isSelectionMode) {
                                    if (isId) "Selesai" else "Done"
                                } else {
                                    if (isId) "Pilih" else "Select"
                                },
                                color = onBg,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        val activeCompare = comparingItem
        if (activeCompare != null) {
            HdBeforeAfterOverlay(
                hdItem = activeCompare,
                allMediaItems = allMediaItems,
                hazeState = hazeState,
                liquidGlassEnabled = liquidGlassEnabled,
                reduceDynamicBlur = reduceDynamicBlur,
                isId = isId,
                onOpenFullViewer = {
                    comparingItem = null
                    onOpenItem(activeCompare.toMediaItem())
                },
                onClose = { comparingItem = null }
            )
        }
    }
}

@Composable
private fun HdBeforeAfterOverlay(
    hdItem: HdHistoryItem,
    allMediaItems: List<MediaItem>,
    hazeState: HazeState,
    liquidGlassEnabled: Boolean,
    reduceDynamicBlur: Boolean,
    isId: Boolean,
    onOpenFullViewer: () -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val originalFile = remember(hdItem.path, allMediaItems) {
        val recorded = HdSourceRegistry.findSourcePath(context, hdItem.name)
        val fromRegistry = recorded?.let { File(it) }?.takeIf { it.exists() && it.isFile }
        if (fromRegistry != null) {
            fromRegistry
        } else {
            // Fallback stem matching for HD files saved before vc135
            val stem = hdItem.name.substringBefore("_HD_", "").trim()
            if (stem.isNotEmpty()) {
                allMediaItems.firstOrNull { item ->
                    !item.isVideo &&
                        !item.path.contains("/Framr HD/", ignoreCase = true) &&
                        item.displayName.substringBeforeLast('.')
                            .replace(Regex("[^A-Za-z0-9_\\-]"), "_")
                            .startsWith(stem, ignoreCase = true) &&
                        File(item.path).exists()
                }?.let { File(it.path) }
            } else {
                null
            }
        }
    }

    var splitFraction by remember(hdItem.path) { mutableFloatStateOf(0.5f) }
    var lensMode by remember(hdItem.path) { mutableStateOf(false) }
    var lensPos by remember(hdItem.path) { mutableStateOf<Offset?>(null) }
    var stageSize by remember { mutableStateOf(IntSize.Zero) }

    BackHandler(enabled = true) { onClose() }

    val afterReq = remember(hdItem.path) {
        ImageRequest.Builder(context)
            .data(hdItem.file)
            .crossfade(false)
            .build()
    }
    val beforeReq = remember(originalFile?.absolutePath) {
        originalFile?.let {
            ImageRequest.Builder(context)
                .data(it)
                .crossfade(false)
                .build()
        }
    }

    val compareBackdrop = rememberLayerBackdrop {
        drawRect(Color.Black)
        drawContent()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // Comparison canvas (recorded into compareBackdrop so top glass buttons refract the photo)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(compareBackdrop)
                .onSizeChanged { stageSize = it }
                .then(
                    if (beforeReq != null) {
                        if (lensMode) {
                            Modifier
                                .pointerInput(hdItem.path, lensMode) {
                                    detectDragGestures(
                                        onDragStart = { start -> lensPos = start },
                                        onDrag = { change, _ ->
                                            change.consume()
                                            lensPos = Offset(
                                                change.position.x.coerceIn(0f, stageSize.width.toFloat().coerceAtLeast(1f)),
                                                change.position.y.coerceIn(0f, stageSize.height.toFloat().coerceAtLeast(1f))
                                            )
                                        }
                                    )
                                }
                                .pointerInput(hdItem.path, lensMode) {
                                    detectTapGestures { offset ->
                                        lensPos = offset
                                    }
                                }
                        } else {
                            Modifier
                                .pointerInput(hdItem.path, lensMode) {
                                    detectHorizontalDragGestures { _, dragAmount ->
                                        val w = stageSize.width.toFloat().coerceAtLeast(1f)
                                        splitFraction = (splitFraction + dragAmount / w).coerceIn(0.03f, 0.97f)
                                    }
                                }
                                .pointerInput(hdItem.path, lensMode) {
                                    detectTapGestures { offset ->
                                        val w = stageSize.width.toFloat().coerceAtLeast(1f)
                                        splitFraction = (offset.x / w).coerceIn(0.03f, 0.97f)
                                    }
                                }
                        }
                    } else {
                        Modifier
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            // AFTER (HD result) full layer
            AsyncImage(
                model = afterReq,
                contentDescription = "HD After",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )

            // BEFORE / AFTER Slider or Upscayl-style 4x Split Magnifier Lens
            if (beforeReq != null && !lensMode) {
                AsyncImage(
                    model = beforeReq,
                    contentDescription = "Original Before",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .drawWithContent {
                            clipRect(right = size.width * splitFraction) {
                                this@drawWithContent.drawContent()
                            }
                        }
                )

                // Crisp vertical split line (reads splitFraction strictly in placement phase -> 0 recompositions!)
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset { IntOffset((stageSize.width * splitFraction).roundToInt() - 1, 0) }
                        .width(2.dp)
                        .fillMaxSize()
                        .background(Color.White.copy(alpha = 0.92f))
                )

                // Draggable circular glass handle (placement-phase only -> locked 120fps)
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .offset { IntOffset((stageSize.width * splitFraction).roundToInt() - 22.dp.roundToPx(), 0) }
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.52f))
                        .border(1.4.dp, Color.White.copy(alpha = 0.9f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Code,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            } else if (beforeReq != null && lensMode && stageSize.width > 0 && stageSize.height > 0) {
                val activeLens = lensPos ?: Offset(stageSize.width * 0.5f, stageSize.height * 0.5f)
                val zoom = 4f
                val loupeDp = 160.dp
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset {
                            val halfPx = (loupeDp.toPx() * 0.5f).roundToInt()
                            val liftPx = 56.dp.roundToPx()
                            val lx = (activeLens.x.roundToInt() - halfPx).coerceIn(8, (stageSize.width - halfPx * 2 - 8).coerceAtLeast(8))
                            val ly = (activeLens.y.roundToInt() - halfPx - liftPx).coerceIn(84.dp.roundToPx(), (stageSize.height - halfPx * 2 - 84.dp.roundToPx()).coerceAtLeast(84.dp.roundToPx()))
                            IntOffset(lx, ly)
                        }
                        .size(loupeDp)
                        .clip(CircleShape)
                        .background(Color.Black)
                        .border(2.dp, Color.White.copy(alpha = 0.92f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    val density = LocalDensity.current
                    val stageWdp = with(density) { stageSize.width.toDp() }
                    val stageHdp = with(density) { stageSize.height.toDp() }
                    val shiftX = (stageSize.width * 0.5f - activeLens.x) * zoom
                    val shiftY = (stageSize.height * 0.5f - activeLens.y) * zoom
                    // Right half = HD 4x (exact stage aspect ratio, zero distortion!)
                    AsyncImage(
                        model = afterReq,
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .requiredSize(stageWdp, stageHdp)
                            .graphicsLayer {
                                scaleX = zoom
                                scaleY = zoom
                                translationX = shiftX
                                translationY = shiftY
                            }
                    )
                    // Left half = Original 4x clipped cleanly at loupe center
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .drawWithContent {
                                clipRect(right = size.width * 0.5f) {
                                    this@drawWithContent.drawContent()
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        AsyncImage(
                            model = beforeReq,
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .requiredSize(stageWdp, stageHdp)
                                .graphicsLayer {
                                    scaleX = zoom
                                    scaleY = zoom
                                    translationX = shiftX
                                    translationY = shiftY
                                }
                        )
                    }
                    // Crisp center hairline dividing Before | After inside the 4x lens
                    Box(
                        modifier = Modifier
                            .width(1.5.dp)
                            .fillMaxSize()
                            .background(Color.White.copy(alpha = 0.9f))
                    )
                }
            }
        }

        // Top floating bar (bound to compareBackdrop for live refraction over the compared photo)
        CompositionLocalProvider(LocalLiquidBackdrop provides compareBackdrop) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GlassCircleButton(
                    icon = IosIcons.ChevronLeft,
                    contentDescription = if (isId) "Tutup" else "Close",
                    hazeState = hazeState,
                    liquidGlassEnabled = liquidGlassEnabled,
                    reduceDynamicBlur = reduceDynamicBlur,
                    darkOverride = true,
                    onClick = onClose
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(50))
                        .background(Color.Black.copy(alpha = 0.56f))
                        .border(0.8.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(50))
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (beforeReq != null) {
                            if (lensMode) {
                                if (isId) "Geser Lensa 4× · Kiri Asli | Kanan HD" else "Drag 4× Lens · Left Orig | Right HD"
                            } else {
                                if (isId) "Geser untuk Before / After" else "Drag for Before / After"
                            }
                        } else {
                            if (isId) "Hasil HD (foto asli tidak ditemukan)" else "HD Result (original not found)"
                        },
                        color = Color.White,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                GlassCircleButton(
                    icon = Icons.Rounded.OpenInFull,
                    contentDescription = if (isId) "Buka di Viewer" else "Open in Viewer",
                    hazeState = hazeState,
                    liquidGlassEnabled = liquidGlassEnabled,
                    reduceDynamicBlur = reduceDynamicBlur,
                    darkOverride = true,
                    onClick = onOpenFullViewer
                )
            }
        }

        // Bottom Before / After badges
        if (beforeReq != null) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color.Black.copy(alpha = 0.56f))
                        .border(0.8.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(50))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = if (isId) "SEBELUM" else "BEFORE",
                        color = Color.White.copy(alpha = 0.9f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (lensMode) Color(0xFF0A84FF).copy(alpha = 0.90f) else Color.Black.copy(alpha = 0.62f))
                        .border(0.9.dp, Color.White.copy(alpha = 0.30f), RoundedCornerShape(50))
                        .bouncyClickable(pressedScale = 0.92f) {
                            lensMode = !lensMode
                            if (lensMode && lensPos == null && stageSize.width > 0) {
                                lensPos = Offset(stageSize.width * 0.5f, stageSize.height * 0.5f)
                            }
                        }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ZoomIn,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (lensMode) {
                            if (isId) "Lensa 4×" else "4× Lens"
                        } else {
                            if (isId) "Mode Lensa" else "Lens Mode"
                        },
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFF0A84FF).copy(alpha = 0.85f))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = if (isId) "SESUDAH HD" else "AFTER HD",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
