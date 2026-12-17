package com.app.framr.data

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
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
            val src = File(item.path)
            if (!src.exists()) return@runCatching false

            val outDir = File(context.cacheDir, "privacy_share").apply {
                if (!exists()) mkdirs()
                // Clean old cached share files to avoid bloating cache
                listFiles()?.forEach { old ->
                    if (System.currentTimeMillis() - old.lastModified() > 3_600_000L) {
                        old.delete()
                    }
                }
            }

            val rotation = readExifRotation(src.absolutePath)
            val decoded = BitmapFactory.decodeFile(src.absolutePath) ?: return@runCatching shareRawFallback(context, item)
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
            val outFile = File(outDir, "${safeBase}_clean.jpg")
            FileOutputStream(outFile).use { fos ->
                oriented.compress(Bitmap.CompressFormat.JPEG, 92, fos)
            }
            oriented.recycle()

            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
            withContext(Dispatchers.Main) {
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "image/jpeg"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(sendIntent, "Bagikan Bersih (Tanpa EXIF)"))
            }
            true
        }.getOrDefault(false)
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
