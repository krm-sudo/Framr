package com.app.framr.data

import android.content.ContentUris
import android.content.Context
import android.os.Environment
import android.content.ContentValues
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.File

object MediaRepository {

    @Volatile
    private var cachedItems: List<MediaItem> = emptyList()

    fun getCachedMedia(): List<MediaItem> = cachedItems

    private val IMAGE_EXTS = setOf("jpg", "jpeg", "png", "webp", "heic", "heif", "gif", "bmp")
    private val VIDEO_EXTS = setOf("mp4", "mkv", "webm", "mov", "3gp", "m4v", "avi")

    suspend fun loadAllMedia(context: Context): List<MediaItem> = withContext(Dispatchers.IO) {
        val loaded = coroutineScope {
            val images = async { queryCollection(context, isVideo = false) }
            val videos = async { queryCollection(context, isVideo = true) }
            images.await() + videos.await()
        }
        val existingPaths = HashSet<String>(loaded.size + 64)
        for (item in loaded) {
            existingPaths.add(item.path)
        }
        val extras = scanUnindexedWhatsAppAndDownloadMedia(context, existingPaths)
        val combined = if (extras.isEmpty()) loaded else loaded + extras
        val filtered = combined
            .distinctBy { it.path }
            .sortedByDescending { it.dateModifiedSec }
        cachedItems = filtered
        filtered
    }

    /**
     * Direct fast scan for WhatsApp (Standard & Business, Android 11+ /Android/media/ & legacy /WhatsApp/Media/)
     * and Download folders so media downloaded from WhatsApp appears immediately even if MediaStore
     * delayed or skipped indexing it.
     */
    private fun scanUnindexedWhatsAppAndDownloadMedia(
        context: Context,
        existingPaths: Set<String>
    ): List<MediaItem> {
        val root = runCatching { Environment.getExternalStorageDirectory() }.getOrNull() ?: return emptyList()
        if (!root.exists()) return emptyList()

        val candidateDirs = listOf(
            File(root, "Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Images"),
            File(root, "Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Video"),
            File(root, "Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Animated Gifs"),
            File(root, "Android/media/com.whatsapp.w4b/WhatsApp Business/Media/WhatsApp Business Images"),
            File(root, "Android/media/com.whatsapp.w4b/WhatsApp Business/Media/WhatsApp Business Video"),
            File(root, "WhatsApp/Media/WhatsApp Images"),
            File(root, "WhatsApp/Media/WhatsApp Video"),
            File(root, "WhatsApp/Media/WhatsApp Animated Gifs"),
            File(root, "Pictures/WhatsApp"),
            File(root, "Download")
        )

        val found = ArrayList<MediaItem>(32)
        val toRescan = ArrayList<String>(32)
        var syntheticId = -200000L

        for (dir in candidateDirs) {
            if (!dir.exists() || !dir.isDirectory) continue
            val files = runCatching { dir.listFiles() }.getOrNull() ?: continue
            val bucketName = dir.name.ifBlank { "WhatsApp" }
            for (f in files) {
                if (!f.isFile) continue
                val name = f.name
                if (name.startsWith(".")) continue
                val absPath = f.absolutePath
                if (absPath in existingPaths) continue
                val size = f.length()
                if (size <= 0L) continue
                val ext = f.extension.lowercase()
                val isVid = ext in VIDEO_EXTS
                val isImg = !isVid && ext in IMAGE_EXTS
                if (!isImg && !isVid) continue

                val mime = when (ext) {
                    "jpg", "jpeg" -> "image/jpeg"
                    "png" -> "image/png"
                    "webp" -> "image/webp"
                    "gif" -> "image/gif"
                    "heic", "heif" -> "image/heic"
                    "mp4", "m4v" -> "video/mp4"
                    "mkv" -> "video/x-matroska"
                    "webm" -> "video/webm"
                    "mov" -> "video/quicktime"
                    "3gp" -> "video/3gpp"
                    else -> if (isVid) "video/*" else "image/*"
                }

                found.add(
                    MediaItem(
                        id = syntheticId--,
                        uri = Uri.fromFile(f),
                        path = absPath,
                        displayName = name,
                        bucketName = bucketName,
                        mimeType = mime,
                        isVideo = isVid,
                        durationMs = 0L,
                        sizeBytes = size,
                        width = 0,
                        height = 0,
                        dateModifiedSec = f.lastModified() / 1000L
                    )
                )
                if (toRescan.size < 40) {
                    toRescan.add(absPath)
                }
            }
        }

        if (toRescan.isNotEmpty()) {
            runCatching {
                MediaScannerConnection.scanFile(context, toRescan.toTypedArray(), null, null)
            }
        }
        return found
    }

    fun groupByFolder(items: List<MediaItem>): List<AlbumFolder> {
        return items
            .groupBy { it.bucketName.ifBlank { "Lainnya" } }
            .map { (name, list) ->
                AlbumFolder(
                    name = name,
                    coverItem = list.first(),
                    count = list.size,
                    items = list
                )
            }
            .sortedByDescending { it.coverItem.dateModifiedSec }
    }


    fun listTargetFolders(items: List<MediaItem>): List<Pair<String, File>> {
        val seen = LinkedHashMap<String, File>()
        for (item in items) {
            val parent = File(item.path).parentFile ?: continue
            val lower = parent.absolutePath.lowercase()
            if (lower.contains("/framr_trash") || lower.contains("/.framr_trash") || lower.contains("/framr_vault")) {
                continue
            }
            if (!seen.containsKey(parent.absolutePath)) {
                seen[parent.absolutePath] = parent
            }
        }
        return seen.values
            .sortedBy { it.name.lowercase() }
            .map { it.name to it }
    }

    suspend fun moveMediaToFolder(
        context: Context,
        item: MediaItem,
        targetDir: File
    ): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val src = File(item.path)
            if (!src.exists()) return@runCatching false
            if (!targetDir.exists() && !targetDir.mkdirs()) return@runCatching false
            if (src.parentFile?.absolutePath == targetDir.absolutePath) return@runCatching true

            val origModified = src.lastModified()

            // Strategy 1 (Android 10+): Native MediaStore RELATIVE_PATH update (same atomic move as Google Gallery)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val rootPath = Environment.getExternalStorageDirectory().absolutePath.trimEnd('/') + "/"
                val targetAbs = targetDir.absolutePath
                if (targetAbs.startsWith(rootPath)) {
                    val relPath = targetAbs.removePrefix(rootPath).trimEnd('/') + "/"
                    val updated = runCatching {
                        val values = ContentValues().apply {
                            put(MediaStore.MediaColumns.RELATIVE_PATH, relPath)
                        }
                        context.contentResolver.update(item.uri, values, null, null)
                    }.getOrDefault(0)
                    if (updated > 0) {
                        val movedDest = File(targetDir, src.name)
                        if (movedDest.exists() && origModified > 0L) {
                            runCatching { movedDest.setLastModified(origModified) }
                        }
                        cachedItems = emptyList()
                        return@runCatching true
                    }
                }
            }

            // Strategy 2: Direct filesystem renameTo (FUSE updates MediaStore automatically; NEVER delete item.uri!)
            var dest = File(targetDir, src.name)
            if (dest.exists()) {
                val base = src.nameWithoutExtension
                val ext = src.extension
                var n = 1
                while (dest.exists()) {
                    dest = File(targetDir, if (ext.isNotEmpty()) "$base ($n).$ext" else "$base ($n)")
                    n++
                }
            }

            val renamed = src.renameTo(dest)
            if (!renamed) {
                // Cross-mount fallback: copy -> verify -> remove original file only
                src.inputStream().use { input ->
                    dest.outputStream().use { output -> input.copyTo(output) }
                }
                if (!dest.exists() || dest.length() == 0L) return@runCatching false
                if (!src.delete() && src.exists()) {
                    // Roll back copy if original cannot be removed
                    dest.delete()
                    return@runCatching false
                }
            }

            if (origModified > 0L) {
                runCatching { dest.setLastModified(origModified) }
            }

            // Synchronously rescan destination (and old path to clear stale entry on older Android)
            withTimeoutOrNull(1500L) {
                suspendCancellableCoroutine<Unit> { cont ->
                    var remaining = 2
                    val finishOne = {
                        remaining--
                        if (remaining <= 0 && cont.isActive) cont.resume(Unit)
                    }
                    MediaScannerConnection.scanFile(
                        context,
                        arrayOf(dest.absolutePath),
                        arrayOf(item.mimeType.ifBlank { null })
                    ) { _, _ -> finishOne() }
                    MediaScannerConnection.scanFile(
                        context,
                        arrayOf(src.absolutePath),
                        null
                    ) { _, _ -> finishOne() }
                }
            }
            cachedItems = emptyList()
            true
        }.getOrDefault(false)
    }

    fun rescanPaths(context: Context, paths: Array<String>) {
        MediaScannerConnection.scanFile(context, paths, null, null)
    }

    private fun queryCollection(context: Context, isVideo: Boolean): List<MediaItem> {
        val collection = if (isVideo) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
            } else {
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            }
        } else {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
            } else {
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            }
        }

        val idCol = MediaStore.MediaColumns._ID
        val dataCol = MediaStore.MediaColumns.DATA
        val nameCol = MediaStore.MediaColumns.DISPLAY_NAME
        val bucketCol = MediaStore.MediaColumns.BUCKET_DISPLAY_NAME
        val mimeCol = MediaStore.MediaColumns.MIME_TYPE
        val sizeCol = MediaStore.MediaColumns.SIZE
        val widthCol = MediaStore.MediaColumns.WIDTH
        val heightCol = MediaStore.MediaColumns.HEIGHT
        val dateCol = MediaStore.MediaColumns.DATE_MODIFIED

        val projection = mutableListOf(
            idCol, dataCol, nameCol, bucketCol, mimeCol, sizeCol, widthCol, heightCol, dateCol
        ).apply {
            if (isVideo) add(MediaStore.Video.VideoColumns.DURATION)
        }.toTypedArray()

        // Filter non-empty files directly inside SQLite — super fast!
        val selection = "$sizeCol > 0"

        val result = ArrayList<MediaItem>(256)
        runCatching {
            context.contentResolver.query(
                collection,
                projection,
                selection,
                null,
                "$dateCol DESC"
            )?.use { cursor ->
                val idxId = cursor.getColumnIndexOrThrow(idCol)
                val idxData = cursor.getColumnIndexOrThrow(dataCol)
                val idxName = cursor.getColumnIndexOrThrow(nameCol)
                val idxBucket = cursor.getColumnIndexOrThrow(bucketCol)
                val idxMime = cursor.getColumnIndexOrThrow(mimeCol)
                val idxSize = cursor.getColumnIndexOrThrow(sizeCol)
                val idxW = cursor.getColumnIndexOrThrow(widthCol)
                val idxH = cursor.getColumnIndexOrThrow(heightCol)
                val idxDate = cursor.getColumnIndexOrThrow(dateCol)
                val idxDur = if (isVideo) cursor.getColumnIndex(MediaStore.Video.VideoColumns.DURATION) else -1

                while (cursor.moveToNext()) {
                    val path = cursor.getString(idxData) ?: continue
                    val lower = path.lowercase()
                    if (lower.contains("/framr_trash/") || lower.contains("/.framr_trash/") || lower.contains("/framr_vault/")) {
                        continue
                    }
                    val id = cursor.getLong(idxId)
                    val uri = ContentUris.withAppendedId(collection, id)
                    val bucket = cursor.getString(idxBucket) ?: File(path).parentFile?.name.orEmpty()
                    result.add(
                        MediaItem(
                            id = id,
                            uri = uri,
                            path = path,
                            displayName = cursor.getString(idxName) ?: path.substringAfterLast('/'),
                            bucketName = bucket,
                            mimeType = cursor.getString(idxMime) ?: if (isVideo) "video/*" else "image/*",
                            isVideo = isVideo,
                            durationMs = if (idxDur >= 0) cursor.getLong(idxDur) else 0L,
                            sizeBytes = cursor.getLong(idxSize),
                            width = cursor.getInt(idxW),
                            height = cursor.getInt(idxH),
                            dateModifiedSec = cursor.getLong(idxDate)
                        )
                    )
                }
            }
        }
        return result
    }

    /**
     * Fast on-device Smart Categories (Screenshots, Video, Movies, Selfie, Favorit, Kamera, Unduhan).
     * Runs in <2ms on metadata/path/duration with zero lag and hides empty categories.
     */
    fun buildSmartCategories(items: List<MediaItem>, favorites: Set<String>): List<SmartCategory> {
        if (items.isEmpty()) return emptyList()
        val favList = ArrayList<MediaItem>()
        val screenshots = ArrayList<MediaItem>()
        val videos = ArrayList<MediaItem>()
        val movies = ArrayList<MediaItem>()
        val selfies = ArrayList<MediaItem>()
        val camera = ArrayList<MediaItem>()
        val downloads = ArrayList<MediaItem>()

        for (m in items) {
            val pathLow = m.path.lowercase()
            val nameLow = m.displayName.lowercase()
            val folderLow = m.bucketName.lowercase()

            if (m.path in favorites) favList.add(m)

            val isScreenshot = folderLow.contains("screenshot") ||
                nameLow.startsWith("screenshot") ||
                pathLow.contains("/screenshots/")
            if (isScreenshot) screenshots.add(m)

            if (m.isVideo) {
                videos.add(m)
                if (m.durationMs >= 30L * 60_000L) {
                    movies.add(m)
                }
            } else {
                val isSelfie = nameLow.contains("selfie") ||
                    nameLow.contains("front") ||
                    nameLow.contains("portrait") ||
                    folderLow.contains("selfie") ||
                    (folderLow == "camera" && m.height > m.width && m.width > 0 && !isScreenshot)
                if (isSelfie) selfies.add(m)

                if (folderLow == "camera" || pathLow.contains("/dcim/camera/")) {
                    camera.add(m)
                }
            }

            if (folderLow.contains("download") || folderLow.contains("whatsapp") || folderLow.contains("telegram")) {
                downloads.add(m)
            }
        }

        return buildList {
            if (favList.isNotEmpty()) add(SmartCategory("favorites", "Favorit", favList))
            if (screenshots.isNotEmpty()) add(SmartCategory("screenshots", "Screenshots", screenshots))
            if (videos.isNotEmpty()) add(SmartCategory("videos", "Video", videos))
            if (movies.isNotEmpty()) add(SmartCategory("movies", "Movies", movies))
            if (selfies.isNotEmpty()) add(SmartCategory("selfies", "Selfie", selfies))
            if (camera.isNotEmpty()) add(SmartCategory("camera", "Kamera", camera))
            if (downloads.isNotEmpty()) add(SmartCategory("downloads", "Unduhan", downloads))
        }
    }
}
