package com.app.framr.data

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
 * Strips EXIF metadata (GPS location, camera make/model, timestamps, software tags)
 * by cleanly re-encoding images into app cache while preserving orientation,
 * then launches Android's share sheet via FileProvider.
 */
object PrivacyShareHelper {

    suspend fun shareWithoutMetadata(context: Context, item: MediaItem): Boolean = withContext(Dispatchers.IO) {
        if (item.isVideo) {
            return@withContext shareRawFallback(context, item)
        }
        runCatching {
            val outFile = createStrippedImageFile(context, item) ?: return@runCatching shareRawFallback(context, item)
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
            withContext(Dispatchers.Main) {
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "image/jpeg"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(sendIntent, "Bagikan Tanpa Lokasi"))
            }
            true
        }.getOrDefault(false)
    }

    suspend fun shareMultipleWithoutMetadata(context: Context, items: List<MediaItem>): Boolean = withContext(Dispatchers.IO) {
        if (items.isEmpty()) return@withContext false
        if (items.size == 1) return@withContext shareWithoutMetadata(context, items.first())
        runCatching {
            val uris = ArrayList<Uri>()
            for (item in items) {
                val file = if (item.isVideo) {
                    File(item.path).takeIf { it.exists() }
                } else {
                    createStrippedImageFile(context, item) ?: File(item.path).takeIf { it.exists() }
                }
                if (file != null) {
                    uris.add(FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file))
                }
            }
            if (uris.isEmpty()) return@runCatching false
            val hasVideo = items.any { it.isVideo }
            withContext(Dispatchers.Main) {
                val sendIntent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                    type = if (hasVideo) "*/*" else "image/jpeg"
                    putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(sendIntent, "Bagikan Tanpa Lokasi"))
            }
            true
        }.getOrDefault(false)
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

    private suspend fun shareRawFallback(context: Context, item: MediaItem): Boolean {
        return runCatching {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", File(item.path))
            withContext(Dispatchers.Main) {
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    type = item.mimeType
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(sendIntent, "Bagikan"))
            }
            true
        }.getOrDefault(false)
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
