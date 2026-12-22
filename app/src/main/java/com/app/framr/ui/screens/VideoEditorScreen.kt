package com.app.framr.ui.screens

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.view.LayoutInflater
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.Lifecycle
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem as ExoMediaItem
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.app.framr.R
import com.app.framr.data.MediaItem
import com.app.framr.ui.components.IosIcons
import com.app.framr.ui.components.bouncyClickable
import com.app.framr.ui.components.liquidGlass
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Simple, ultra-fast iOS 26 Liquid Glass Video Trimmer:
 * Live looping preview + 8-frame filmstrip with draggable Start/End handles + lossless MediaMuxer trim.
 */
@OptIn(UnstableApi::class)
@Composable
fun VideoEditorScreen(
    item: MediaItem,
    liquidGlassEnabled: Boolean,
    reduceDynamicBlur: Boolean,
    onClose: () -> Unit,
    onSaved: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val hazeState = remember { HazeState() }

    var durationMs by remember(item.uri) { mutableLongStateOf(item.durationMs.coerceAtLeast(1000L)) }
    var startFrac by remember(item.uri) { mutableFloatStateOf(0f) }
    var endFrac by remember(item.uri) { mutableFloatStateOf(1f) }
    var currentPosMs by remember(item.uri) { mutableLongStateOf(0L) }
    var isPlaying by remember(item.uri) { mutableStateOf(true) }
    var isTrimming by remember { mutableStateOf(false) }
    var thumbs by remember(item.uri) { mutableStateOf<List<Bitmap>>(emptyList()) }

    val player = remember(item.uri) {
        val audioAttrs = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .setAllowedCapturePolicy(C.ALLOW_CAPTURE_BY_ALL)
            .build()
        ExoPlayer.Builder(context)
            .setAudioAttributes(audioAttrs, true)
            .setVideoChangeFrameRateStrategy(C.VIDEO_CHANGE_FRAME_RATE_STRATEGY_OFF)
            .build().apply {
            setMediaItem(ExoMediaItem.fromUri(item.uri))
            repeatMode = Player.REPEAT_MODE_ONE
            prepare()
            playWhenReady = true
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, player) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                player.pause()
                isPlaying = false
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            player.pause()
            player.release()
        }
    }

    // Extract 8 lightweight filmstrip frames on background thread
    LaunchedEffect(item.uri) {
        val frames = withContext(Dispatchers.IO) {
            val list = mutableListOf<Bitmap>()
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, item.uri)
                val durStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                val dur = durStr?.toLongOrNull() ?: item.durationMs
                if (dur > 0L) durationMs = dur
                val count = 8
                for (i in 0 until count) {
                    val tUs = ((dur.coerceAtLeast(1000L) * i) / count) * 1000L
                    val raw = retriever.getFrameAtTime(tUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    if (raw != null) {
                        val scaled = Bitmap.createScaledBitmap(raw, 120, 120, true)
                        if (scaled != raw) raw.recycle()
                        list.add(scaled)
                    }
                }
            } catch (_: Throwable) {
            } finally {
                runCatching { retriever.release() }
            }
            list
        }
        thumbs = frames
    }

    val startMs = (startFrac * durationMs).toLong().coerceIn(0L, durationMs)
    val endMs = (endFrac * durationMs).toLong().coerceIn((startMs + 500L).coerceAtMost(durationMs), durationMs)
    val trimmedDurationMs = (endMs - startMs).coerceAtLeast(0L)
    val hasTrim = startFrac > 0.005f || endFrac < 0.995f

    // Loop playback strictly inside [startMs, endMs]
    LaunchedEffect(player, startMs, endMs) {
        while (true) {
            val d = player.duration
            if (d > 0L && d != durationMs) durationMs = d
            val pos = player.currentPosition.coerceAtLeast(0L)
            currentPosMs = pos
            isPlaying = player.isPlaying
            if (player.isPlaying && (pos < startMs || pos >= endMs)) {
                player.seekTo(startMs)
            }
            delay(80L)
        }
    }

    BackHandler {
        if (!isTrimming) onClose()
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
            // Top Liquid Glass Toolbar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .bouncyClickable(pressedScale = 0.90f) { if (!isTrimming) onClose() }
                        .liquidGlass(
                            hazeState = hazeState,
                            liquidGlassEnabled = liquidGlassEnabled,
                            reduceDynamicBlur = reduceDynamicBlur,
                            shape = CircleShape,
                            darkOverride = true
                        )
                        .padding(horizontal = 16.dp, vertical = 9.dp)
                ) {
                    Text("Batal", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                }

                Text(
                    text = "Potong Video",
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )

                Box(
                    modifier = Modifier
                        .bouncyClickable(pressedScale = 0.90f) {
                            if (isTrimming) return@bouncyClickable
                            player.pause()
                            isTrimming = true
                            scope.launch {
                                val ok = trimVideoLosslessToGallery(
                                    context = context,
                                    sourceUri = item.uri,
                                    startMs = startMs,
                                    endMs = endMs
                                )
                                isTrimming = false
                                if (ok) {
                                    Toast.makeText(context, "Video tersimpan di Movies/Framr", Toast.LENGTH_SHORT).show()
                                    onSaved()
                                } else {
                                    Toast.makeText(context, "Gagal memotong video", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                        .clip(CircleShape)
                        .background(if (hasTrim) Color(0xFFFFD60A) else Color.White.copy(alpha = 0.22f))
                        .padding(horizontal = 18.dp, vertical = 9.dp)
                ) {
                    Text(
                        text = if (isTrimming) "Memotong..." else "Simpan",
                        color = if (hasTrim) Color.Black else Color.White.copy(alpha = 0.72f),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Live Video Preview
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp)
                    .hazeSource(hazeState),
                contentAlignment = Alignment.Center
            ) {
                AndroidView(
                    factory = { ctx ->
                        (LayoutInflater.from(ctx).inflate(R.layout.framr_player_view, null, false) as PlayerView).apply {
                            this.player = player
                            useController = false
                        }
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(18.dp))
                )
            }

            // Trim Timeline & Controls Panel
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Time readout row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Mulai ${formatTrimTime(startMs)}",
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color(0xFFFFD60A).copy(alpha = 0.18f))
                            .border(0.75.dp, Color(0xFFFFD60A).copy(alpha = 0.6f), CircleShape)
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "Durasi ${formatTrimTime(trimmedDurationMs)}",
                            color = Color(0xFFFFD60A),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "Selesai ${formatTrimTime(endMs)}",
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                // Filmstrip + Draggable Start / End Handles
                var trackWidthPx by remember { mutableFloatStateOf(1f) }
                val handleWidthDp = 16.dp
                val handleWidthPx = with(density) { handleWidthDp.toPx() }
                val minGapFrac = (1000f / durationMs.coerceAtLeast(1000L).toFloat()).coerceIn(0.05f, 0.35f)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .onSizeChanged { trackWidthPx = it.width.toFloat().coerceAtLeast(1f) }
                ) {
                    // Filmstrip frames background
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = handleWidthDp / 2)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF1C1C1E))
                    ) {
                        if (thumbs.isNotEmpty()) {
                            thumbs.forEach { bmp ->
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                )
                            }
                        }
                    }

                    // Dimmed areas outside selected trim window
                    val usableW = (trackWidthPx - handleWidthPx).coerceAtLeast(1f)
                    val startX = startFrac * usableW
                    val endX = endFrac * usableW

                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .width(with(density) { (startX + handleWidthPx / 2f).toDp() })
                            .background(Color.Black.copy(alpha = 0.64f))
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .fillMaxHeight()
                            .width(with(density) { ((trackWidthPx - endX - handleWidthPx / 2f).coerceAtLeast(0f)).toDp() })
                            .background(Color.Black.copy(alpha = 0.64f))
                    )

                    // Yellow selection top & bottom border frame
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(startX.roundToInt(), 0) }
                            .width(with(density) { (endX - startX + handleWidthPx).coerceAtLeast(handleWidthPx).toDp() })
                            .fillMaxHeight()
                            .border(2.5.dp, Color(0xFFFFD60A), RoundedCornerShape(10.dp))
                    )

                    // Playhead white line
                    val playFrac = (currentPosMs.toFloat() / durationMs.coerceAtLeast(1L).toFloat()).coerceIn(startFrac, endFrac)
                    Box(
                        modifier = Modifier
                            .offset { IntOffset((playFrac * usableW + handleWidthPx / 2f).roundToInt(), 0) }
                            .width(2.5.dp)
                            .fillMaxHeight()
                            .background(Color.White, CircleShape)
                    )

                    // Left Start Trim Handle
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(startX.roundToInt(), 0) }
                            .width(handleWidthDp)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(topStart = 10.dp, bottomStart = 10.dp))
                            .background(Color(0xFFFFD60A))
                            .pointerInput(usableW, minGapFrac) {
                                detectHorizontalDragGestures { change, dragAmount ->
                                    change.consume()
                                    val next = (startFrac + dragAmount / usableW).coerceIn(0f, endFrac - minGapFrac)
                                    startFrac = next
                                    val seekPos = (next * durationMs).toLong()
                                    player.seekTo(seekPos)
                                    currentPosMs = seekPos
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .width(2.5.dp)
                                .height(20.dp)
                                .background(Color.Black.copy(alpha = 0.7f), CircleShape)
                        )
                    }

                    // Right End Trim Handle
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(endX.roundToInt(), 0) }
                            .width(handleWidthDp)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(topEnd = 10.dp, bottomEnd = 10.dp))
                            .background(Color(0xFFFFD60A))
                            .pointerInput(usableW, minGapFrac) {
                                detectHorizontalDragGestures { change, dragAmount ->
                                    change.consume()
                                    val next = (endFrac + dragAmount / usableW).coerceIn(startFrac + minGapFrac, 1f)
                                    endFrac = next
                                    val seekPos = (next * durationMs).toLong()
                                    player.seekTo(seekPos)
                                    currentPosMs = seekPos
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .width(2.5.dp)
                                .height(20.dp)
                                .background(Color.Black.copy(alpha = 0.7f), CircleShape)
                        )
                    }
                }

                // Bottom Play/Pause button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .bouncyClickable(pressedScale = 0.86f) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (player.isPlaying) {
                                    player.pause()
                                    isPlaying = false
                                } else {
                                    if (player.currentPosition < startMs || player.currentPosition >= endMs) {
                                        player.seekTo(startMs)
                                    }
                                    player.play()
                                    isPlaying = true
                                }
                            }
                            .liquidGlass(
                                hazeState = hazeState,
                                liquidGlassEnabled = liquidGlassEnabled,
                                reduceDynamicBlur = reduceDynamicBlur,
                                shape = CircleShape,
                                darkOverride = true
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isPlaying) IosIcons.PauseFill else IosIcons.PlayFill,
                            contentDescription = if (isPlaying) "Jeda" else "Putar",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun formatTrimTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return String.format(Locale.US, "%d:%02d", min, sec)
}

/**
 * Lossless, ultra-fast MP4 stream-copy trimmer using Android SDK MediaExtractor + MediaMuxer.
 * Preserves original video quality, audio track, and rotation metadata with zero re-encoding delay.
 */
private suspend fun trimVideoLosslessToGallery(
    context: Context,
    sourceUri: Uri,
    startMs: Long,
    endMs: Long
): Boolean = withContext(Dispatchers.IO) {
    val tempOut = File(context.cacheDir, "framr_trim_${System.currentTimeMillis()}.mp4")
    val extractor = MediaExtractor()
    var muxer: MediaMuxer? = null
    try {
        extractor.setDataSource(context, sourceUri, null)
        val trackCount = extractor.trackCount
        muxer = MediaMuxer(tempOut.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)

        val indexMap = HashMap<Int, Int>(trackCount)
        var maxBufferSize = 1024 * 1024
        for (i in 0 until trackCount) {
            val format = extractor.getTrackFormat(i)
            val mime = format.getString(MediaFormat.KEY_MIME) ?: continue
            if (mime.startsWith("video/") || mime.startsWith("audio/")) {
                extractor.selectTrack(i)
                val dstIdx = muxer.addTrack(format)
                indexMap[i] = dstIdx
                if (format.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
                    maxBufferSize = maxOf(maxBufferSize, format.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE))
                }
            }
        }
        if (indexMap.isEmpty()) return@withContext false

        // Preserve video rotation hint
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, sourceUri)
            val rot = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull()
            if (rot != null && rot != 0) muxer.setOrientationHint(rot)
        } catch (_: Throwable) {
        } finally {
            runCatching { retriever.release() }
        }

        val startUs = (startMs * 1000L).coerceAtLeast(0L)
        val endUs = (endMs * 1000L).coerceAtLeast(startUs + 500_000L)
        extractor.seekTo(startUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)

        muxer.start()
        val buffer = ByteBuffer.allocate(maxBufferSize)
        val bufferInfo = MediaCodec.BufferInfo()
        val firstPtsByTrack = HashMap<Int, Long>()

        while (true) {
            bufferInfo.offset = 0
            bufferInfo.size = extractor.readSampleData(buffer, 0)
            if (bufferInfo.size < 0) break

            val sampleTimeUs = extractor.sampleTime
            if (sampleTimeUs > endUs) break

            val trackIndex = extractor.sampleTrackIndex
            val dstTrack = indexMap[trackIndex]
            if (dstTrack != null) {
                val basePts = firstPtsByTrack.getOrPut(dstTrack) { sampleTimeUs }
                bufferInfo.presentationTimeUs = (sampleTimeUs - basePts).coerceAtLeast(0L)
                bufferInfo.flags = extractor.sampleFlags
                muxer.writeSampleData(dstTrack, buffer, bufferInfo)
            }
            extractor.advance()
        }

        muxer.stop()
        muxer.release()
        muxer = null
        extractor.release()

        if (!tempOut.exists() || tempOut.length() == 0L) return@withContext false

        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val fileName = "Framr_Trim_$stamp.mp4"

        val saved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/Framr")
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val insertedUri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
            if (insertedUri != null) {
                resolver.openOutputStream(insertedUri)?.use { out ->
                    FileInputStream(tempOut).use { input -> input.copyTo(out) }
                }
                values.clear()
                values.put(MediaStore.Video.Media.IS_PENDING, 0)
                resolver.update(insertedUri, values, null, null)
                true
            } else false
        } else {
            val dir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES),
                "Framr"
            )
            if (!dir.exists()) dir.mkdirs()
            val outFile = File(dir, fileName)
            tempOut.copyTo(outFile, overwrite = true)
            MediaScannerConnection.scanFile(context, arrayOf(outFile.absolutePath), arrayOf("video/mp4"), null)
            true
        }
        saved
    } catch (_: Throwable) {
        false
    } finally {
        runCatching { muxer?.release() }
        runCatching { extractor.release() }
        runCatching { tempOut.delete() }
    }
}
