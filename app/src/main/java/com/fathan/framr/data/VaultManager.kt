package com.fathan.framr.data

import android.content.Context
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
}
