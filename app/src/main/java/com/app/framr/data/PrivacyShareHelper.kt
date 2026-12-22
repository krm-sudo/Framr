package com.app.framr.data

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Handles privacy-aware photo/video sharing (optional EXIF/GPS stripping) and direct explicit
 * dispatch to Quick Share or installed social media apps without passing through Android's
 * system chooser sheet.
 */
object PrivacyShareHelper {

    suspend fun shareWithoutMetadata(context: Context, item: MediaItem): Boolean =
        shareWithChooser(context, listOf(item), stripMetadata = true)

    suspend fun shareMultipleWithoutMetadata(context: Context, items: List<MediaItem>): Boolean =
        shareWithChooser(context, items, stripMetadata = true)

    suspend fun shareWithChooser(
        context: Context,
        items: List<MediaItem>,
        stripMetadata: Boolean,
        chooserTitle: String = if (stripMetadata) "Bagikan Tanpa Lokasi" else "Bagikan"
    ): Boolean = withContext(Dispatchers.IO) {
        if (items.isEmpty()) return@withContext false
        runCatching {
            val prepared = prepareShareUris(context, items, stripMetadata)
            if (prepared.uris.isEmpty()) return@runCatching false
            val sendIntent = buildSendIntent(prepared.uris, prepared.mimeType)
            withContext(Dispatchers.Main) {
                context.startActivity(Intent.createChooser(sendIntent, chooserTitle))
            }
            true
        }.getOrDefault(false)
    }

    /**
     * Launches a direct explicit Intent into the chosen app (Quick Share or a social app),
     * bypassing Android's system chooser completely while respecting the stripMetadata option.
     */
    suspend fun shareToTarget(
        context: Context,
        items: List<MediaItem>,
        stripMetadata: Boolean,
        targetPackage: String,
        targetActivity: String? = null
    ): Boolean = withContext(Dispatchers.IO) {
        if (items.isEmpty()) return@withContext false
        runCatching {
            val prepared = prepareShareUris(context, items, stripMetadata)
            if (prepared.uris.isEmpty()) return@runCatching false

            // Explicitly grant URI read permission to the destination package (essential for Android 11-15+)
            prepared.uris.forEach { uri ->
                runCatching {
                    context.grantUriPermission(
                        targetPackage,
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                }
            }

            val explicitIntent = buildSendIntent(prepared.uris, prepared.mimeType).apply {
                if (!targetActivity.isNullOrBlank()) {
                    component = ComponentName(targetPackage, targetActivity)
                } else {
                    setPackage(targetPackage)
                }
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }

            withContext(Dispatchers.Main) {
                runCatching {
                    context.startActivity(explicitIntent)
                }.recoverCatching {
                    // Fallback to package-level explicit intent if specific activity rejected multi-share
                    val pkgIntent = buildSendIntent(prepared.uris, prepared.mimeType).apply {
                        setPackage(targetPackage)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(pkgIntent)
                }.getOrThrow()
            }
            true
        }.getOrDefault(false)
    }

    /**
     * Copies the selected photo/video FileProvider URI to the system clipboard ("Salin Foto").
     */
    suspend fun copyToClipboard(
        context: Context,
        item: MediaItem,
        stripMetadata: Boolean
    ): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val prepared = prepareShareUris(context, listOf(item), stripMetadata)
            val uri = prepared.uris.firstOrNull() ?: return@runCatching false
            withContext(Dispatchers.Main) {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    ?: return@withContext
                val clip = ClipData.newUri(context.contentResolver, item.displayName, uri)
                cm.setPrimaryClip(clip)
            }
            true
        }.getOrDefault(false)
    }

    private data class PreparedShare(
        val uris: ArrayList<Uri>,
        val mimeType: String
    )

    private fun prepareShareUris(
        context: Context,
        items: List<MediaItem>,
        stripMetadata: Boolean
    ): PreparedShare {
        val uris = ArrayList<Uri>(items.size)
        var hasImage = false
        var hasVideo = false
        for (item in items) {
            if (item.isVideo) hasVideo = true else hasImage = true
            val file = if (!item.isVideo && stripMetadata) {
                createStrippedImageFile(context, item) ?: File(item.path).takeIf { it.exists() }
            } else {
                File(item.path).takeIf { it.exists() }
            }
            if (file != null) {
                runCatching {
                    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                }.getOrNull()?.let { uris.add(it) }
            }
        }
        val mimeType = when {
            hasImage && hasVideo -> "*/*"
            hasVideo -> if (items.size == 1) items.first().mimeType.ifBlank { "video/*" } else "video/*"
            stripMetadata -> "image/jpeg"
            items.size == 1 -> items.first().mimeType.ifBlank { "image/*" }
            else -> "image/*"
        }
        return PreparedShare(uris, mimeType)
    }

    private fun buildSendIntent(uris: ArrayList<Uri>, mimeType: String): Intent {
        return if (uris.size == 1) {
            Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uris.first())
                clipData = ClipData.newRawUri("media", uris.first())
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } else {
            val clip = ClipData.newRawUri("media", uris.first()).apply {
                for (i in 1 until uris.size) {
                    addItem(ClipData.Item(uris[i]))
                }
            }
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = mimeType
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                clipData = clip
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
    }

    private fun createStrippedImageFile(context: Context, item: MediaItem): File? {
        val src = File(item.path)
        if (!src.exists()) return null

        val outDir = File(context.cacheDir, "privacy_share").apply {
            if (!exists()) mkdirs()
            listFiles()?.forEach { old ->
                if (System.currentTimeMillis() - old.lastModified() > 3_600_000L) {
                    old.delete()
                }
            }
        }

        val rotation = readExifRotation(src.absolutePath)
        val decoded = BitmapFactory.decodeFile(src.absolutePath) ?: return null
        val oriented = if (rotation != 0f) {
            val matrix = Matrix().apply { postRotate(rotation) }
            Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true).also {
                if (it !== decoded) decoded.recycle()
            }
        } else {
            decoded
        }

        val safeBase = src.nameWithoutExtension
            .filter { it.isLetterOrDigit() || it == '_' || it == '-' }
            .ifBlank { "framr_photo" }
        val outFile = File(outDir, "${safeBase}_${System.nanoTime() % 100000}_clean.jpg")
        FileOutputStream(outFile).use { fos ->
            oriented.compress(Bitmap.CompressFormat.JPEG, 92, fos)
        }
        oriented.recycle()
        return outFile
    }

    private fun readExifRotation(path: String): Float = runCatching {
        when (ExifInterface(path).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
    }.getOrDefault(0f)
}
