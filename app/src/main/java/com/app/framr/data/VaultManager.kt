package com.app.framr.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

object VaultManager {
    private const val VAULT_DIR = "framr_vault"
    private const val META_FILE = "framr_vault_meta.json"

    private fun vaultDir(context: Context): File {
        val dir = File(context.filesDir, VAULT_DIR)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun metaFile(context: Context): File = File(context.filesDir, META_FILE)

    fun loadVaultItems(context: Context): List<VaultItem> {
        val file = metaFile(context)
        if (!file.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(file.readText())
            val list = mutableListOf<VaultItem>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val vPath = o.getString("vaultPath")
                if (File(vPath).exists()) {
                    list.add(
                        VaultItem(
                            vaultPath = vPath,
                            originalPath = o.getString("originalPath"),
                            displayName = o.getString("displayName"),
                            isVideo = o.getBoolean("isVideo"),
                            hiddenAtMillis = o.getLong("hiddenAtMillis")
                        )
                    )
                }
            }
            list.sortedByDescending { it.hiddenAtMillis }
        }.getOrDefault(emptyList())
    }

    private fun saveMeta(context: Context, items: List<VaultItem>) {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("vaultPath", item.vaultPath)
                    put("originalPath", item.originalPath)
                    put("displayName", item.displayName)
                    put("isVideo", item.isVideo)
                    put("hiddenAtMillis", item.hiddenAtMillis)
                }
            )
        }
        metaFile(context).writeText(arr.toString())
    }

    suspend fun hideItem(context: Context, item: MediaItem): Boolean = withContext(Dispatchers.IO) {
        val src = File(item.path)
        if (!src.exists()) return@withContext false
        val dest = File(vaultDir(context), "${System.currentTimeMillis()}_${src.name}")
        if (!TrashManager.moveFileSafely(src, dest)) return@withContext false

        val current = loadVaultItems(context).toMutableList()
        current.add(
            VaultItem(
                vaultPath = dest.absolutePath,
                originalPath = src.absolutePath,
                displayName = item.displayName,
                isVideo = item.isVideo,
                hiddenAtMillis = System.currentTimeMillis()
            )
        )
        saveMeta(context, current)
        MediaRepository.rescanPaths(context, arrayOf(src.absolutePath))
        true
    }

    suspend fun unhideItem(context: Context, item: VaultItem): Boolean = withContext(Dispatchers.IO) {
        val src = File(item.vaultPath)
        if (!src.exists()) return@withContext false
        var dest = File(item.originalPath)
        dest.parentFile?.mkdirs()
        if (dest.exists()) {
            dest = File(dest.parentFile, "unhidden_${System.currentTimeMillis()}_${dest.name}")
        }
        if (!TrashManager.moveFileSafely(src, dest)) return@withContext false

        val updated = loadVaultItems(context).filterNot { it.vaultPath == item.vaultPath }
        saveMeta(context, updated)
        MediaRepository.rescanPaths(context, arrayOf(dest.absolutePath))
        true
    }

    suspend fun deleteItem(context: Context, item: VaultItem): Boolean = withContext(Dispatchers.IO) {
        val src = File(item.vaultPath)
        val deleted = if (src.exists()) src.delete() else true
        val updated = loadVaultItems(context).filterNot { it.vaultPath == item.vaultPath }
        saveMeta(context, updated)
        deleted
    }

    fun toMediaItem(item: VaultItem): MediaItem {
        val file = File(item.vaultPath)
        val ext = file.extension.lowercase()
        val mime = if (item.isVideo) {
            when (ext) {
                "webm" -> "video/webm"
                "mkv" -> "video/x-matroska"
                "mov" -> "video/quicktime"
                else -> "video/mp4"
            }
        } else {
            when (ext) {
                "png" -> "image/png"
                "webp" -> "image/webp"
                "gif" -> "image/gif"
                "heic", "heif" -> "image/heic"
                else -> "image/jpeg"
            }
        }
        return MediaItem(
            id = item.vaultPath.hashCode().toLong(),
            uri = Uri.fromFile(file),
            path = item.vaultPath,
            displayName = item.displayName,
            bucketName = "Brankas Privat",
            mimeType = mime,
            isVideo = item.isVideo,
            durationMs = 0L,
            sizeBytes = if (file.exists()) file.length() else 0L,
            width = 0,
            height = 0,
            dateModifiedSec = (if (file.exists()) file.lastModified() else item.hiddenAtMillis) / 1000L
        )
    }
}
