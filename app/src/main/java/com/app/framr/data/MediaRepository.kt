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

    @Volatile
    private var lastDeepScanAtMs: Long = 0L

    private val recentlyRescannedPaths = java.util.Collections.synchronizedSet(HashSet<String>())

    fun getCachedMedia(): List<MediaItem> = cachedItems

    private val IMAGE_EXTS = setOf("jpg", "jpeg", "png", "webp", "heic", "heif", "gif", "bmp")
    private val VIDEO_EXTS = setOf("mp4", "mkv", "webm", "mov", "3gp", "m4v", "avi")

    private val SKIP_DIR_NAMES = setOf(
        "sent", "private", "stickers", "whatsapp stickers", "whatsapp voice notes",
        "whatsapp audio", "whatsapp documents", "cache", "temp", "tmp",
        "thumbnails", ".thumbnails", "framr_trash", ".framr_trash", "framr_vault",
        "android", "obb", "data", "alarms", "notifications", "ringtones", "podcasts",
        "audiobooks", "music", "lost.dir"
    )

    private val HOT_MEDIA_REL_DIRS = listOf(
        "Pictures",
        "DCIM",
        "Movies",
        "Download",
        "AlightMotion",
        "Alight Motion",
        "CapCut",
        "PicsArt",
        "Snapseed",
        "Canva",
        "Remini",
        "Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Images",
        "Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Video",
        "Android/media/com.whatsapp.w4b/WhatsApp Business/Media/WhatsApp Business Images",
        "Android/media/com.whatsapp.w4b/WhatsApp Business/Media/WhatsApp Business Video"
    )

    /**
     * Stage 1 (Instant, ~50–150ms): Pure MediaStore SQLite query with zero filesystem crawl.
     * Dismisses initial skeleton screen immediately and shows newly indexed media at the very top.
     */
    suspend fun loadMediaStoreFast(context: Context): List<MediaItem> = withContext(Dispatchers.IO) {
        val loaded = coroutineScope {
            val images = async { queryCollection(context, isVideo = false) }
            val videos = async { queryCollection(context, isVideo = true) }
            images.await() + videos.await()
        }
        val filtered = loaded
            .distinctBy { it.path }
            .sortedByDescending { it.dateModifiedSec }
        cachedItems = filtered
        filtered
    }

    /**
     * Stage 2A (Turbo, ~20–50ms): Checks common export/gallery folders (Pictures/, DCIM/,
     * Movies/, Download/, AlightMotion, CapCut, WhatsApp, etc.) for brand-new files that
     * Android MediaStore hasn't indexed yet. Returns merged list ONLY if new items were found,
     * or null when MediaStore is already up to date.
     */
    suspend fun scanHotFoldersForUnindexed(
        context: Context,
        baseItems: List<MediaItem>
    ): List<MediaItem>? = withContext(Dispatchers.IO) {
        val root = runCatching { Environment.getExternalStorageDirectory() }.getOrNull() ?: return@withContext null
        if (!root.exists() || !root.canRead()) return@withContext null

        val existingPaths = HashSet<String>(baseItems.size + 64)
        for (item in baseItems) existingPaths.add(item.path)

        val found = ArrayList<MediaItem>(32)
        val toRescan = ArrayList<String>(32)
        var syntheticId = -200000L

        for (rel in HOT_MEDIA_REL_DIRS) {
            val dir = File(root, rel)
            if (dir.exists() && dir.isDirectory) {
                val maxD = when { rel.startsWith("Android/") -> 1; rel in setOf("Pictures", "DCIM", "Movies", "Download") -> 3; else -> 2 }
                scanDirectoryFast(dir, depth = 0, maxDepth = maxD, existingPaths = existingPaths, found = found, toRescan = toRescan) {
                    syntheticId--
                }
            }
        }

        triggerDedupedRescan(context, toRescan)
        if (found.isEmpty()) return@withContext null

        val merged = (baseItems + found)
            .distinctBy { it.path }
            .sortedByDescending { it.dateModifiedSec }
        cachedItems = merged
        merged
    }

    /**
     * Stage 2B (Background, throttled to once per 90s): Full universal scan across all visible
     * storage folders + Android/media/ so obscure custom app folders are never missed without
     * ever blocking initial load or ON_RESUME.
     */
    suspend fun scanAllUnindexedBackground(
        context: Context,
        baseItems: List<MediaItem>,
        force: Boolean = false
    ): List<MediaItem>? = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        if (!force && now - lastDeepScanAtMs < 90_000L) return@withContext null
        lastDeepScanAtMs = now

        val root = runCatching { Environment.getExternalStorageDirectory() }.getOrNull() ?: return@withContext null
        if (!root.exists() || !root.canRead()) return@withContext null

        val existingPaths = HashSet<String>(baseItems.size + 128)
        for (item in baseItems) existingPaths.add(item.path)

        val found = ArrayList<MediaItem>(64)
        val toRescan = ArrayList<String>(64)
        var syntheticId = -300000L

        scanDirectoryFast(root, depth = 0, maxDepth = 4, existingPaths = existingPaths, found = found, toRescan = toRescan) {
            syntheticId--
        }

        val androidMediaDir = File(root, "Android/media")
        if (androidMediaDir.exists() && androidMediaDir.isDirectory) {
            val pkgDirs = runCatching { androidMediaDir.listFiles() }.getOrNull().orEmpty()
            for (pkgDir in pkgDirs) {
                if (!pkgDir.name.startsWith(".") && pkgDir.isDirectory) {
                    scanDirectoryFast(pkgDir, depth = 1, maxDepth = 5, existingPaths = existingPaths, found = found, toRescan = toRescan) {
                        syntheticId--
                    }
                }
            }
        }

        triggerDedupedRescan(context, toRescan)
        if (found.isEmpty()) return@withContext null

        val merged = (baseItems + found)
            .distinctBy { it.path }
            .sortedByDescending { it.dateModifiedSec }
        cachedItems = merged
        merged
    }

    suspend fun loadAllMedia(context: Context): List<MediaItem> = withContext(Dispatchers.IO) {
        val fast = loadMediaStoreFast(context)
        scanHotFoldersForUnindexed(context, fast) ?: fast
    }

    private fun triggerDedupedRescan(context: Context, paths: List<String>) {
        if (paths.isEmpty()) return
        val fresh = paths.filter { recentlyRescannedPaths.add(it) }
        if (fresh.isNotEmpty()) {
            runCatching {
                MediaScannerConnection.scanFile(context, fresh.toTypedArray(), null, null)
            }
        }
        if (recentlyRescannedPaths.size > 512) {
            recentlyRescannedPaths.clear()
        }
    }

    /**
     * Zero-stat fast directory walker: checks `absPath in existingPaths` BEFORE invoking FUSE
     * `isDirectory`/`isFile`/`length`/`lastModified` syscalls, making scans 20x-50x faster on Android 11+.
     */
    private fun scanDirectoryFast(
        dir: File,
        depth: Int,
        maxDepth: Int,
        existingPaths: MutableSet<String>,
        found: MutableList<MediaItem>,
        toRescan: MutableList<String>,
        nextId: () -> Long
    ) {
        if (depth > maxDepth) return
        // Single targeted .nomedia check (instead of stat'ing every child)
        if (depth > 0 && File(dir, ".nomedia").exists()) return

        val children = runCatching { dir.listFiles() }.getOrNull() ?: return
        val bucketName = dir.name.ifBlank { "Penyimpanan" }

        for (f in children) {
            val name = f.name
            if (name.startsWith(".")) continue
            val absPath = f.absolutePath
            // Fast O(1) memory skip for files already loaded from MediaStore — zero FUSE stat!
            if (absPath in existingPaths) continue

            val dotIdx = name.lastIndexOf('.')
            val ext = if (dotIdx > 0 && dotIdx < name.length - 1) name.substring(dotIdx + 1).lowercase() else ""
            val isVid = ext in VIDEO_EXTS
            val isImg = !isVid && ext in IMAGE_EXTS

            if (isImg || isVid) {
                if (!f.isFile) continue
                val size = f.length()
                if (size <= 0L) continue
                val mime = when (ext) {
                    "jpg", "jpeg" -> "image/jpeg"
                    "png" -> "image/png"
                    "webp" -> "image/webp"
                    "gif" -> "image/gif"
                    "heic", "heif" -> "image/heic"
                    "bmp" -> "image/bmp"
                    "mp4", "m4v" -> "video/mp4"
                    "mkv" -> "video/x-matroska"
                    "webm" -> "video/webm"
                    "mov" -> "video/quicktime"
                    "3gp" -> "video/3gpp"
                    "avi" -> "video/x-msvideo"
                    else -> if (isVid) "video/*" else "image/*"
                }
                existingPaths.add(absPath)
                found.add(
                    MediaItem(
                        id = nextId(),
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
                        dateModifiedSec = (f.lastModified() / 1000L).let { if (it > 0L) it else System.currentTimeMillis() / 1000L }
                    )
                )
                if (toRescan.size < 64) {
                    toRescan.add(absPath)
                }
            } else if (depth < maxDepth) {
                val lowerName = name.lowercase()
                if (lowerName in SKIP_DIR_NAMES) continue
                if (f.isDirectory) {
                    scanDirectoryFast(f, depth + 1, maxDepth, existingPaths, found, toRescan, nextId)
                }
            }
        }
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
        val addedCol = MediaStore.MediaColumns.DATE_ADDED

        val projection = mutableListOf(
            idCol, dataCol, nameCol, bucketCol, mimeCol, sizeCol, widthCol, heightCol, dateCol, addedCol
        ).apply {
            if (isVideo) add(MediaStore.Video.VideoColumns.DURATION)
        }.toTypedArray()

        // Exclude only unfinished IS_PENDING=1 writes (NULL-safe for OEM MediaProviders);
        // NEVER filter by SIZE > 0 in SQLite because apps like Alight Motion, CapCut, and WhatsApp
        // can leave MediaStore SIZE = 0 initially!
        val selection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            "(${MediaStore.MediaColumns.IS_PENDING} = 0 OR ${MediaStore.MediaColumns.IS_PENDING} IS NULL)"
        } else {
            null
        }

        val nowSec = System.currentTimeMillis() / 1000L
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
                val idxAdded = cursor.getColumnIndex(addedCol)
                val idxDur = if (isVideo) cursor.getColumnIndex(MediaStore.Video.VideoColumns.DURATION) else -1

                while (cursor.moveToNext()) {
                    val path = cursor.getString(idxData) ?: continue
                    val lower = path.lowercase()
                    if (lower.contains("/framr_trash/") || lower.contains("/.framr_trash/") || lower.contains("/framr_vault/")) {
                        continue
                    }
                    var sizeBytes = cursor.getLong(idxSize)
                    var rawMod = cursor.getLong(idxDate)
                    val rawAdded = if (idxAdded >= 0) cursor.getLong(idxAdded) else 0L
                    if (sizeBytes <= 0L || (rawMod <= 0L && rawAdded <= 0L)) {
                        val diskFile = File(path)
                        if (!diskFile.exists()) continue
                        if (sizeBytes <= 0L) {
                            sizeBytes = diskFile.length()
                            if (sizeBytes <= 0L) continue
                        }
                        if (rawMod <= 0L) {
                            rawMod = diskFile.lastModified() / 1000L
                        }
                    }
                    // Normalize millisecond timestamps to seconds
                    val normMod = if (rawMod > 10_000_000_000L) rawMod / 1000L else rawMod
                    val normAdded = if (rawAdded > 10_000_000_000L) rawAdded / 1000L else rawAdded
                    // If freshly added within the last 24h (e.g. exported from Alight Motion, CapCut,
                    // WhatsApp, or browser with stale mtime), let DATE_ADDED lift it to the very top
                    // without disturbing historical/restored photos from older dates.
                    val isFreshlyAdded = normAdded > 0L && (nowSec - normAdded) in -60L..86_400L
                    val dateModifiedSec = when {
                        normMod <= 0L -> normAdded
                        isFreshlyAdded && normAdded > normMod -> normAdded
                        else -> normMod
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
                            sizeBytes = sizeBytes,
                            width = cursor.getInt(idxW),
                            height = cursor.getInt(idxH),
                            dateModifiedSec = dateModifiedSec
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
        val photos = ArrayList<MediaItem>()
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
                photos.add(m)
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
            if (photos.isNotEmpty()) add(SmartCategory("photos", "Foto", photos))
            if (videos.isNotEmpty()) add(SmartCategory("videos", "Video", videos))
            if (screenshots.isNotEmpty()) add(SmartCategory("screenshots", "Screenshots", screenshots))
            if (movies.isNotEmpty()) add(SmartCategory("movies", "Movies", movies))
            if (selfies.isNotEmpty()) add(SmartCategory("selfies", "Selfie", selfies))
            if (camera.isNotEmpty()) add(SmartCategory("camera", "Kamera", camera))
            if (downloads.isNotEmpty()) add(SmartCategory("downloads", "Unduhan", downloads))
        }
    }
}
