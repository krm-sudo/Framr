package com.app.framr.data

import android.content.Context
import android.os.Build
import android.os.Environment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Uninstall-safe, hidden Trash manager:
 * - Stores trashed photos/videos & metadata inside `/storage/emulated/0/.Framr/.trash/`
 *   with `.nomedia` markers so:
 *   1. File Managers hide it by default (only visible when "Show hidden files" is enabled).
 *   2. Android MediaStore & other gallery apps never scan or display trashed media.
 *   3. Uninstalling Framr NEVER deletes Trash photos — reinstalling Framr automatically
 *      reloads every item & metadata (plus auto-recovers any orphaned files).
 * - Automatically migrates legacy `getExternalFilesDir/.framr_trash` files on first run.
 */
object TrashManager {
    const val RETENTION_DAYS = 15
    private const val LEGACY_TRASH_DIR_NAME = ".framr_trash"
    private const val LEGACY_META_FILE = "framr_trash_meta.json"
    private const val ROOT_HIDDEN_DIR = ".Framr"
    private const val TRASH_HIDDEN_DIR = ".trash"
    private const val META_HIDDEN_FILE = ".trash_meta.json"

    private val VIDEO_EXTS = setOf("mp4", "mkv", "webm", "mov", "3gp", "avi", "m4v")
    private val MEDIA_EXTS = VIDEO_EXTS + setOf("jpg", "jpeg", "png", "webp", "gif", "heic", "heif", "bmp", "avif")

    private fun canUsePersistentHiddenStorage(): Boolean {
        return try {
            val stateOk = Environment.getExternalStorageState() == Environment.MEDIA_MOUNTED
            val permOk = Build.VERSION.SDK_INT < Build.VERSION_CODES.R || Environment.isExternalStorageManager()
            stateOk && permOk
        } catch (_: Throwable) {
            false
        }
    }

    private fun ensureNomedia(dir: File) {
        if (!dir.exists()) dir.mkdirs()
        val nomedia = File(dir, ".nomedia")
        if (!nomedia.exists()) runCatching { nomedia.createNewFile() }
    }

    fun getTrashDir(context: Context): File {
        if (canUsePersistentHiddenStorage()) {
            val root = File(Environment.getExternalStorageDirectory(), ROOT_HIDDEN_DIR)
            ensureNomedia(root)
            val dir = File(root, TRASH_HIDDEN_DIR)
            ensureNomedia(dir)
            return dir
        }
        val base = context.getExternalFilesDir(null) ?: context.filesDir
        val dir = File(base, LEGACY_TRASH_DIR_NAME)
        ensureNomedia(dir)
        return dir
    }

    private fun metaFile(context: Context): File {
        return if (canUsePersistentHiddenStorage()) {
            File(getTrashDir(context), META_HIDDEN_FILE)
        } else {
            File(context.filesDir, LEGACY_META_FILE)
        }
    }

    private fun migrateLegacyIfNeeded(context: Context) {
        if (!canUsePersistentHiddenStorage()) return
        val legacyBase = context.getExternalFilesDir(null) ?: context.filesDir
        val legacyDir = File(legacyBase, LEGACY_TRASH_DIR_NAME)
        val legacyMeta = File(context.filesDir, LEGACY_META_FILE)
        if (!legacyDir.exists() && !legacyMeta.exists()) return

        val targetDir = getTrashDir(context)
        val targetMetaFile = File(targetDir, META_HIDDEN_FILE)

        val existingPersistent = parseMetaFile(targetMetaFile).first.toMutableList()
        val existingPaths = existingPersistent.map { it.trashPath }.toMutableSet()

        val legacyItems = parseMetaFile(legacyMeta).first
        var migratedAny = false

        for (item in legacyItems) {
            val src = File(item.trashPath)
            if (!src.exists() || !src.isFile) continue
            var dest = File(targetDir, src.name)
            if (dest.exists() && dest.absolutePath != src.absolutePath) {
                dest = File(targetDir, "${System.currentTimeMillis()}_${src.name}")
            }
            if (src.absolutePath == dest.absolutePath || moveFileSafely(src, dest)) {
                if (existingPaths.add(dest.absolutePath)) {
                    existingPersistent.add(item.copy(trashPath = dest.absolutePath))
                }
                migratedAny = true
            }
        }

        legacyDir.listFiles()?.forEach { f ->
            if (f.isFile && !f.name.startsWith(".")) {
                var dest = File(targetDir, f.name)
                if (dest.exists()) dest = File(targetDir, "${System.currentTimeMillis()}_${f.name}")
                if (moveFileSafely(f, dest)) {
                    if (existingPaths.add(dest.absolutePath)) {
                        existingPersistent.add(buildRecoveredTrashItem(dest))
                    }
                    migratedAny = true
                }
            }
        }

        if (migratedAny) {
            writeMetaFile(targetMetaFile, existingPersistent)
        }
        runCatching { legacyMeta.delete() }
        runCatching {
            if (legacyDir.listFiles().orEmpty().none { !it.name.startsWith(".") }) {
                legacyDir.deleteRecursively()
            }
        }
    }

    private fun buildRecoveredTrashItem(file: File): TrashedItem {
        val cleaned = file.name
            .replaceFirst(Regex("^\\d{10,}_"), "")
            .replace(Regex("_trash(?=\\.[^.]+$|$)"), "")
            .ifBlank { file.name }
        val ext = file.extension.lowercase()
        val isVid = ext in VIDEO_EXTS
        val defaultRestoreDir = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
            "Framr Restored"
        )
        return TrashedItem(
            trashPath = file.absolutePath,
            originalPath = File(defaultRestoreDir, cleaned).absolutePath,
            displayName = cleaned,
            isVideo = isVid,
            deletedAtMillis = file.lastModified().takeIf { it > 0L } ?: System.currentTimeMillis()
        )
    }

    private fun dedupeItems(items: List<TrashedItem>): List<TrashedItem> {
        val byPath = LinkedHashMap<String, TrashedItem>()
        for (item in items) {
            val prev = byPath[item.trashPath]
            if (prev == null) {
                byPath[item.trashPath] = item
            } else {
                val prevRecovered = prev.originalPath.contains("/Framr Restored/")
                val curRecovered = item.originalPath.contains("/Framr Restored/")
                if (prevRecovered && !curRecovered) {
                    byPath[item.trashPath] = item
                }
            }
        }
        return byPath.values.toList()
    }

    private fun parseMetaFile(file: File): Pair<List<TrashedItem>, Boolean> {
        if (!file.exists()) return emptyList<TrashedItem>() to false
        return runCatching {
            val arr = JSONArray(file.readText())
            val raw = mutableListOf<TrashedItem>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val tPath = o.getString("trashPath")
                if (File(tPath).exists()) {
                    raw.add(
                        TrashedItem(
                            trashPath = tPath,
                            originalPath = o.getString("originalPath"),
                            displayName = o.getString("displayName"),
                            isVideo = o.getBoolean("isVideo"),
                            deletedAtMillis = o.getLong("deletedAtMillis")
                        )
                    )
                }
            }
            val cleaned = dedupeItems(raw)
            val neededHeal = cleaned.size != arr.length()
            cleaned to neededHeal
        }.getOrDefault(emptyList<TrashedItem>() to false)
    }

    private fun writeMetaFile(file: File, items: List<TrashedItem>) {
        val unique = dedupeItems(items)
        val arr = JSONArray()
        unique.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("trashPath", item.trashPath)
                    put("originalPath", item.originalPath)
                    put("displayName", item.displayName)
                    put("isVideo", item.isVideo)
                    put("deletedAtMillis", item.deletedAtMillis)
                }
            )
        }
        runCatching { file.writeText(arr.toString()) }
    }

    fun loadTrashedItems(context: Context): List<TrashedItem> {
        migrateLegacyIfNeeded(context)
        val dir = getTrashDir(context)
        val mFile = metaFile(context)
        val (parsed, neededHeal) = parseMetaFile(mFile)
        val fromMeta = parsed.toMutableList()
        val knownPaths = fromMeta.map { it.trashPath }.toMutableSet()

        // Self-healing scan: recover any orphaned media files inside .Framr/.trash (e.g. after reinstall)
        var recoveredAny = false
        dir.listFiles()?.forEach { f ->
            if (f.isFile && !f.name.startsWith(".") && f.extension.lowercase() in MEDIA_EXTS) {
                if (knownPaths.add(f.absolutePath)) {
                    fromMeta.add(buildRecoveredTrashItem(f))
                    recoveredAny = true
                }
            }
        }
        val finalList = dedupeItems(fromMeta)
        if (recoveredAny || neededHeal) {
            writeMetaFile(mFile, finalList)
        }
        return finalList.sortedByDescending { it.deletedAtMillis }
    }

    private fun saveMeta(context: Context, items: List<TrashedItem>) {
        writeMetaFile(metaFile(context), items)
    }

    suspend fun moveToTrash(context: Context, item: MediaItem): Boolean = withContext(Dispatchers.IO) {
        val src = File(item.path)
        if (!src.exists()) return@withContext false
        val trashDir = getTrashDir(context)
        val baseName = src.nameWithoutExtension
        val ext = src.extension
        val trashedFileName = if (ext.isNotEmpty()) {
            "${System.currentTimeMillis()}_${baseName}_trash.$ext"
        } else {
            "${System.currentTimeMillis()}_${src.name}_trash"
        }
        val dest = File(trashDir, trashedFileName)
        if (!moveFileSafely(src, dest)) return@withContext false

        val current = loadTrashedItems(context).toMutableList()
        current.removeAll { it.trashPath == dest.absolutePath }
        current.add(
            TrashedItem(
                trashPath = dest.absolutePath,
                originalPath = src.absolutePath,
                displayName = item.displayName,
                isVideo = item.isVideo,
                deletedAtMillis = System.currentTimeMillis()
            )
        )
        saveMeta(context, current)
        // Immediately purge the old entry from Android's MediaStore so other galleries drop it right away.
        runCatching { context.contentResolver.delete(item.uri, null, null) }
        MediaRepository.rescanPaths(context, arrayOf(src.absolutePath))
        true
    }

    suspend fun restore(context: Context, item: TrashedItem): Boolean = withContext(Dispatchers.IO) {
        val src = File(item.trashPath)
        if (!src.exists()) return@withContext false
        var dest = File(item.originalPath)
        dest.parentFile?.mkdirs()
        if (dest.exists()) {
            dest = File(dest.parentFile, "restored_${System.currentTimeMillis()}_${dest.name}")
        }
        if (!moveFileSafely(src, dest)) return@withContext false

        val updated = loadTrashedItems(context).filterNot { it.trashPath == item.trashPath }
        saveMeta(context, updated)
        MediaRepository.rescanPaths(context, arrayOf(dest.absolutePath))
        true
    }

    suspend fun deletePermanently(context: Context, item: TrashedItem): Boolean = withContext(Dispatchers.IO) {
        runCatching { File(item.trashPath).delete() }
        val updated = loadTrashedItems(context).filterNot { it.trashPath == item.trashPath }
        saveMeta(context, updated)
        true
    }

    suspend fun emptyTrash(context: Context) = withContext(Dispatchers.IO) {
        loadTrashedItems(context).forEach { runCatching { File(it.trashPath).delete() } }
        saveMeta(context, emptyList())
    }

    fun cleanupExpired(context: Context) {
        val cutoff = System.currentTimeMillis() - (RETENTION_DAYS * 86_400_000L)
        val all = loadTrashedItems(context)
        val remaining = mutableListOf<TrashedItem>()
        all.forEach { item ->
            if (item.deletedAtMillis <= cutoff) {
                runCatching { File(item.trashPath).delete() }
            } else {
                remaining.add(item)
            }
        }
        saveMeta(context, remaining)
    }

    internal fun moveFileSafely(src: File, dest: File): Boolean {
        if (src.renameTo(dest)) return true
        return runCatching {
            src.copyTo(dest, overwrite = true)
            src.delete()
        }.getOrDefault(false)
    }
}
