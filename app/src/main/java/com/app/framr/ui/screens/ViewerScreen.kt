package com.app.framr.ui.screens

import android.app.WallpaperManager
import android.content.Intent
import android.graphics.BitmapFactory
import android.os.Environment
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBackIosNew
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.FileProvider
import androidx.media3.common.MediaItem as ExoMediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.app.framr.data.MediaItem
import com.app.framr.ui.components.liquidGlass
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ViewerScreen(
    item: MediaItem,
    isFavorite: Boolean,
    liquidGlassEnabled: Boolean,
    reduceDynamicBlur: Boolean,
    onClose: () -> Unit,
    onToggleFavorite: () -> Unit,
    onMoveToTrash: () -> Unit,
    folders: List<Pair<String, File>>,
    onMoveToFolder: (File) -> Unit,
    onHideToVault: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val hazeState = remember { HazeState() }

    var chromeVisible by remember { mutableStateOf(true) }
    var showInfo by remember { mutableStateOf(false) }
    var showWallpaperDialog by remember { mutableStateOf(false) }
    var showMoveDialog by remember { mutableStateOf(false) }

    var scale by remember { mutableFloatStateOf(1f) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    val animatedScale by animateFloatAsState(
        targetValue = scale * (1f - (dragOffsetY.coerceAtLeast(0f) / 1400f)).coerceIn(0.75f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "viewerScale"
    )
    val transformState = rememberTransformableState { zoomChange, _, _ ->
        scale = (scale * zoomChange).coerceIn(1f, 4f)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = (1f - (dragOffsetY.coerceAtLeast(0f) / 900f)).coerceIn(0.3f, 1f)))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(hazeState)
                .graphicsLayer {
                    scaleX = animatedScale
                    scaleY = animatedScale
                    translationY = dragOffsetY
                }
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = { chromeVisible = !chromeVisible },
                        onDoubleTap = { scale = if (scale > 1.2f) 1f else 2.4f }
                    )
                }
                .pointerInput(scale) {
                    if (scale <= 1.05f) {
                        detectVerticalDragGestures(
                            onDragEnd = {
                                if (dragOffsetY > 220f) onClose()
                                dragOffsetY = 0f
                            },
                            onDragCancel = { dragOffsetY = 0f },
                            onVerticalDrag = { _, dragAmount ->
                                dragOffsetY = (dragOffsetY + dragAmount).coerceAtLeast(0f)
                            }
                        )
                    }
                }
                .transformable(state = transformState)
        ) {
            if (item.isVideo) {
                VideoPlayerBox(item = item)
            } else {
                AsyncImage(
                    model = item.uri,
                    contentDescription = item.displayName,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        AnimatedVisibility(
            visible = chromeVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .liquidGlass(hazeState, liquidGlassEnabled = liquidGlassEnabled, reduceDynamicBlur = reduceDynamicBlur, shape = CircleShape, darkOverride = true),
                    contentAlignment = Alignment.Center
                ) {
                    IconButton(onClick = onClose) {
                        Icon(
                            Icons.Rounded.ArrowBackIosNew,
                            "Kembali",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .liquidGlass(hazeState, liquidGlassEnabled = liquidGlassEnabled, reduceDynamicBlur = reduceDynamicBlur, shape = CircleShape, darkOverride = true),
                    contentAlignment = Alignment.Center
                ) {
                    IconButton(onClick = { showInfo = true }) {
                        Icon(
                            Icons.Rounded.Info,
                            "Info",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = chromeVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            Row(
                modifier = Modifier
                    .liquidGlass(hazeState, liquidGlassEnabled = liquidGlassEnabled, reduceDynamicBlur = reduceDynamicBlur, shape = CircleShape, darkOverride = true)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = {
                    val file = File(item.path)
                    if (file.exists()) {
                        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = item.mimeType
                            putExtra(Intent.EXTRA_STREAM, uri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(Intent.createChooser(intent, "Bagikan"))
                    }
                }) {
                    Icon(Icons.Rounded.Share, "Bagikan", tint = Color.White)
                }

                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        "Favorit",
                        tint = if (isFavorite) Color(0xFFFF453A) else Color.White
                    )
                }

                if (!item.isVideo) {
                    IconButton(onClick = { showWallpaperDialog = true }) {
                        Icon(Icons.Rounded.Wallpaper, "Set Wallpaper", tint = Color.White)
                    }
                }

                IconButton(onClick = { showMoveDialog = true }) {
                    Icon(Icons.Rounded.DriveFileMove, "Pindah ke Folder", tint = Color.White)
                }

                IconButton(onClick = onHideToVault) {
                    Icon(Icons.Rounded.Lock, "Sembunyikan", tint = Color.White)
                }

                IconButton(onClick = onMoveToTrash) {
                    Icon(Icons.Rounded.DeleteOutline, "Hapus ke Trash", tint = Color.White)
                }
            }
        }
    }

    if (showInfo) {
        val dateStr = remember(item.dateModifiedSec) {
            SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("id", "ID"))
                .format(Date(item.dateModifiedSec * 1000L))
        }
        val sizeMb = String.format(Locale.US, "%.2f MB", item.sizeBytes / 1_048_576.0)
        AlertDialog(
            onDismissRequest = { showInfo = false },
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurface,
            shape = RoundedCornerShape(24.dp),
            title = { Text(item.displayName, fontWeight = FontWeight.SemiBold, fontSize = 16.sp) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Folder: ${item.bucketName}", fontSize = 13.sp)
                    Text("Resolusi: ${item.width} × ${item.height}", fontSize = 13.sp)
                    Text("Ukuran: $sizeMb", fontSize = 13.sp)
                    Text("Tanggal: $dateStr", fontSize = 13.sp)
                    Text("Lokasi: ${item.path}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            confirmButton = {
                TextButton(onClick = { showInfo = false }) { Text("Tutup") }
            }
        )
    }


    if (showMoveDialog) {
        var newFolderName by remember { mutableStateOf("") }
        var showNewFolderInput by remember { mutableStateOf(false) }
        val currentParent = remember(item.path) { File(item.path).parentFile?.absolutePath }

        AlertDialog(
            onDismissRequest = { showMoveDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurface,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Pindah ke Folder", fontWeight = FontWeight.SemiBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (showNewFolderInput) {
                        OutlinedTextField(
                            value = newFolderName,
                            onValueChange = { newFolderName = it },
                            label = { Text("Nama folder baru") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(onClick = { showNewFolderInput = false }) { Text("Batal") }
                            TextButton(
                                onClick = {
                                    val clean = newFolderName.trim().filter { it.isLetterOrDigit() || it == ' ' || it == '_' || it == '-' || it == '.' }.trim()
                                    if (clean.isNotEmpty()) {
                                        val dir = File(
                                            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                                            clean
                                        )
                                        showMoveDialog = false
                                        onMoveToFolder(dir)
                                    }
                                }
                            ) {
                                Text("Buat & Pindah")
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showNewFolderInput = true }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.CreateNewFolder, null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(12.dp))
                            Text("Buat Folder Baru", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                        LazyColumn(modifier = Modifier.heightIn(max = 280.dp)) {
                            items(folders, key = { it.second.absolutePath }) { (name, dir) ->
                                val isCurrent = dir.absolutePath == currentParent
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(enabled = !isCurrent) {
                                            showMoveDialog = false
                                            onMoveToFolder(dir)
                                        }
                                        .padding(vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Rounded.Folder,
                                        null,
                                        tint = if (isCurrent) MaterialTheme.colorScheme.onSurfaceVariant
                                        else MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = name,
                                            fontSize = 14.sp,
                                            fontWeight = if (isCurrent) FontWeight.Normal else FontWeight.Medium,
                                            color = if (isCurrent) MaterialTheme.colorScheme.onSurfaceVariant
                                            else MaterialTheme.colorScheme.onSurface
                                        )
                                        if (isCurrent) {
                                            Text(
                                                text = "Folder saat ini",
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showMoveDialog = false }) { Text("Tutup") }
            }
        )
    }

    if (showWallpaperDialog) {
        AlertDialog(
            onDismissRequest = { showWallpaperDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurface,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Jadikan Wallpaper", fontWeight = FontWeight.SemiBold) },
            text = {
                Column {
                    listOf(
                        "Layar Utama" to WallpaperManager.FLAG_SYSTEM,
                        "Layar Kunci" to WallpaperManager.FLAG_LOCK,
                        "Keduanya" to (WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK)
                    ).forEach { (label, flag) ->
                        TextButton(
                            onClick = {
                                showWallpaperDialog = false
                                scope.launch {
                                    val ok = withContext(Dispatchers.IO) {
                                        runCatching {
                                            val bmp = BitmapFactory.decodeFile(item.path) ?: return@runCatching false
                                            WallpaperManager.getInstance(context).setBitmap(bmp, null, true, flag)
                                            true
                                        }.getOrDefault(false)
                                    }
                                    Toast.makeText(
                                        context,
                                        if (ok) "Wallpaper diterapkan ($label)" else "Gagal menerapkan wallpaper",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(label)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showWallpaperDialog = false }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun VideoPlayerBox(item: MediaItem) {
    val context = LocalContext.current
    val player = remember(item.uri) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(ExoMediaItem.fromUri(item.uri))
            prepare()
            playWhenReady = true
        }
    }
    DisposableEffect(Unit) {
        onDispose { player.release() }
    }
    AndroidView(
        factory = {
            PlayerView(it).apply {
                this.player = player
                useController = true
            }
        },
        modifier = Modifier.fillMaxSize()
    )
}
