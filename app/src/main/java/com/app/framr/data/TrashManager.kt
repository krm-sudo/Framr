package com.app.framr.data

import android.content.Context
import android.os.Environment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

object TrashManager {
    const val RETENTION_DAYS = 15
    private const val TRASH_DIR_NAME = ".framr_trash"
    private const val META_FILE = "framr_trash_meta.json"

    fun getTrashDir(context: Context): File {
        // Store trash inside app-private external storage so Android MediaStore, Google Gallery,
        // WhatsApp, and every other gallery app cannot scan or detect trashed photos/videos.
        val base = context.getExternalFilesDir(null) ?: context.filesDir
        val dir = File(base, TRASH_DIR_NAME)
        if (!dir.exists()) dir.mkdirs()
        val nomedia = File(dir, ".nomedia")
        if (!nomedia.exists()) runCatching { nomedia.createNewFile() }
        return dir
    }

    private fun metaFile(context: Context): File = File(context.filesDir, META_FILE)

    fun loadTrashedItems(context: Context): List<TrashedItem> {
        val file = metaFile(context)
        if (!file.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(file.readText())
            val list = mutableListOf<TrashedItem>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val tPath = o.getString("trashPath")
                if (File(tPath).exists()) {
                    list.add(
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
            list.sortedByDescending { it.deletedAtMillis }
        }.getOrDefault(emptyList())
    }

    private fun saveMeta(context: Context, items: List<TrashedItem>) {
        val arr = JSONArray()
        items.forEach { item ->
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
        metaFile(context).writeText(arr.toString())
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
