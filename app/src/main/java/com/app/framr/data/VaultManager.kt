package com.app.framr.data

import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Uninstall-safe, hidden Private Vault manager:
 * - Stores hidden photos/videos & metadata inside `/storage/emulated/0/.Framr/.vault/`
 *   with `.nomedia` markers so:
 *   1. File Managers hide it by default (only visible when "Show hidden files" is enabled).
 *   2. Android MediaStore & other gallery apps never scan or display Vault media.
 *   3. Uninstalling Framr NEVER deletes Vault photos — reinstalling Framr automatically
 *      reloads every photo & metadata (plus auto-recovers any orphaned files).
 * - Automatically migrates legacy `context.filesDir/framr_vault` files on first run.
 */
object VaultManager {
    private const val LEGACY_VAULT_DIR = "framr_vault"
    private const val LEGACY_META_FILE = "framr_vault_meta.json"
    private const val ROOT_HIDDEN_DIR = ".Framr"
    private const val VAULT_HIDDEN_DIR = ".vault"
    private const val META_HIDDEN_FILE = ".vault_meta.json"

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

    fun vaultDir(context: Context): File {
        if (canUsePersistentHiddenStorage()) {
            val root = File(Environment.getExternalStorageDirectory(), ROOT_HIDDEN_DIR)
            ensureNomedia(root)
            val dir = File(root, VAULT_HIDDEN_DIR)
            ensureNomedia(dir)
            return dir
        }
        val fallback = File(context.filesDir, LEGACY_VAULT_DIR)
        ensureNomedia(fallback)
        return fallback
    }

    private fun metaFile(context: Context): File {
        return if (canUsePersistentHiddenStorage()) {
            File(vaultDir(context), META_HIDDEN_FILE)
        } else {
            File(context.filesDir, LEGACY_META_FILE)
        }
    }

    /**
     * One-time seamless migration of any legacy app-private Vault files into the persistent
     * hidden `/storage/emulated/0/.Framr/.vault/` folder so they survive uninstalls.
     */
    private fun migrateLegacyIfNeeded(context: Context) {
        if (!canUsePersistentHiddenStorage()) return
        val legacyDir = File(context.filesDir, LEGACY_VAULT_DIR)
        val legacyMeta = File(context.filesDir, LEGACY_META_FILE)
        if (!legacyDir.exists() && !legacyMeta.exists()) return

        val targetDir = vaultDir(context)
        val targetMetaFile = File(targetDir, META_HIDDEN_FILE)

        val existingPersistent = parseMetaFile(targetMetaFile).first.toMutableList()
        val existingPaths = existingPersistent.map { it.vaultPath }.toMutableSet()

        val legacyItems = parseMetaFile(legacyMeta).first
        var migratedAny = false

        for (item in legacyItems) {
            val src = File(item.vaultPath)
            if (!src.exists() || !src.isFile) continue
            var dest = File(targetDir, src.name)
            if (dest.exists() && dest.absolutePath != src.absolutePath) {
                dest = File(targetDir, "${System.currentTimeMillis()}_${src.name}")
            }
            if (src.absolutePath == dest.absolutePath || TrashManager.moveFileSafely(src, dest)) {
                if (existingPaths.add(dest.absolutePath)) {
                    existingPersistent.add(item.copy(vaultPath = dest.absolutePath))
                }
                migratedAny = true
            }
        }

        // Also rescue any unindexed files sitting inside legacyDir
        legacyDir.listFiles()?.forEach { f ->
            if (f.isFile && !f.name.startsWith(".")) {
                var dest = File(targetDir, f.name)
                if (dest.exists()) dest = File(targetDir, "${System.currentTimeMillis()}_${f.name}")
                if (TrashManager.moveFileSafely(f, dest)) {
                    if (existingPaths.add(dest.absolutePath)) {
                        existingPersistent.add(buildRecoveredVaultItem(dest))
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

    private fun buildRecoveredVaultItem(file: File): VaultItem {
        val rawName = file.name.replaceFirst(Regex("^\\d{10,}_"), "").ifBlank { file.name }
        val ext = file.extension.lowercase()
        val isVid = ext in VIDEO_EXTS
        val defaultRestoreDir = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
            "Framr Restored"
        )
        return VaultItem(
            vaultPath = file.absolutePath,
            originalPath = File(defaultRestoreDir, rawName).absolutePath,
            displayName = rawName,
            isVideo = isVid,
            hiddenAtMillis = file.lastModified().takeIf { it > 0L } ?: System.currentTimeMillis()
        )
    }

    private fun dedupeItems(items: List<VaultItem>): List<VaultItem> {
        val byPath = LinkedHashMap<String, VaultItem>()
        for (item in items) {
            val prev = byPath[item.vaultPath]
            if (prev == null) {
                byPath[item.vaultPath] = item
            } else {
                val prevRecovered = prev.originalPath.contains("/Framr Restored/")
                val curRecovered = item.originalPath.contains("/Framr Restored/")
                if (prevRecovered && !curRecovered) {
                    byPath[item.vaultPath] = item
                }
            }
        }
        return byPath.values.toList()
    }

    private fun parseMetaFile(file: File): Pair<List<VaultItem>, Boolean> {
        if (!file.exists()) return emptyList<VaultItem>() to false
        return runCatching {
            val arr = JSONArray(file.readText())
            val raw = mutableListOf<VaultItem>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val vPath = o.getString("vaultPath")
                if (File(vPath).exists()) {
                    raw.add(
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
            val cleaned = dedupeItems(raw)
            val neededHeal = cleaned.size != arr.length()
            cleaned to neededHeal
        }.getOrDefault(emptyList<VaultItem>() to false)
    }

    private fun writeMetaFile(file: File, items: List<VaultItem>) {
        val unique = dedupeItems(items)
        val arr = JSONArray()
        unique.forEach { item ->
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
        runCatching { file.writeText(arr.toString()) }
    }

    fun loadVaultItems(context: Context): List<VaultItem> {
        migrateLegacyIfNeeded(context)
        val dir = vaultDir(context)
        val mFile = metaFile(context)
        val (parsed, neededHeal) = parseMetaFile(mFile)
        val fromMeta = parsed.toMutableList()
        val knownPaths = fromMeta.map { it.vaultPath }.toMutableSet()

        // Self-healing scan: recover any orphaned media files inside .Framr/.vault (e.g. after reinstall)
        var recoveredAny = false
        dir.listFiles()?.forEach { f ->
            if (f.isFile && !f.name.startsWith(".") && f.extension.lowercase() in MEDIA_EXTS) {
                if (knownPaths.add(f.absolutePath)) {
                    fromMeta.add(buildRecoveredVaultItem(f))
                    recoveredAny = true
                }
            }
        }
        val finalList = dedupeItems(fromMeta)
        if (recoveredAny || neededHeal) {
            writeMetaFile(mFile, finalList)
        }
        return finalList.sortedByDescending { it.hiddenAtMillis }
    }

    private fun saveMeta(context: Context, items: List<VaultItem>) {
        writeMetaFile(metaFile(context), items)
    }

    suspend fun hideItem(context: Context, item: MediaItem): Boolean = withContext(Dispatchers.IO) {
        val src = File(item.path)
        if (!src.exists()) return@withContext false
        val dest = File(vaultDir(context), "${System.currentTimeMillis()}_${src.name}")
        if (!TrashManager.moveFileSafely(src, dest)) return@withContext false

        val current = loadVaultItems(context).toMutableList()
        current.removeAll { it.vaultPath == dest.absolutePath }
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
        runCatching { context.contentResolver.delete(item.uri, null, null) }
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
