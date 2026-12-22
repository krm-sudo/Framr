package com.app.framr.data

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.coroutines.coroutineContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

enum class HdEngineMode(val labelId: String, val labelEn: String, val aiModel: AiSrModel?) {
    AI_FAST("AI HD", "AI HD", AiSrModel.FAST_GENERAL_V3),
    INSTANT("Instan", "Instant", null)
}

enum class HdScale(val factor: Int, val label: String) {
    X2(2, "2× HD"),
    X4(4, "4× Ultra HD")
}

enum class HdPreset(
    val labelId: String,
    val labelEn: String,
    val denoiseStrength: Float,
    val sharpAmount: Float,
    val clarityAmount: Float,
    val sharpThreshold: Int,
    val saturationBoost: Float,
    val detailRestore: Float
) {
    SOFT(
        labelId = "Halus",
        labelEn = "Soft",
        denoiseStrength = 0.36f,
        sharpAmount = 0.22f,
        clarityAmount = 0.06f,
        sharpThreshold = 5,
        saturationBoost = 1.01f,
        detailRestore = 0.0f
    ),
    BALANCED(
        labelId = "Seimbang",
        labelEn = "Balanced",
        denoiseStrength = 0.22f,
        sharpAmount = 0.36f,
        clarityAmount = 0.10f,
        sharpThreshold = 4,
        saturationBoost = 1.02f,
        detailRestore = 0.08f
    ),
    CRISP(
        labelId = "Tajam",
        labelEn = "Crisp",
        denoiseStrength = 0.14f,
        sharpAmount = 0.50f,
        clarityAmount = 0.16f,
        sharpThreshold = 3,
        saturationBoost = 1.03f,
        detailRestore = 0.14f
    )
}

enum class HdOutputFormat(val label: String, val extension: String, val mimeType: String) {
    JPEG_HQ("JPG", "jpg", "image/jpeg"),
    WEBP_HQ("WebP", "webp", "image/webp"),
    PNG_LOSSLESS("PNG", "png", "image/png");

    fun next(): HdOutputFormat = when (this) {
        JPEG_HQ -> WEBP_HQ
        WEBP_HQ -> PNG_LOSSLESS
        PNG_LOSSLESS -> JPEG_HQ
    }
}

data class HdUpscaleResult(
    val originalPreview: Bitmap,
    val enhancedPreview: Bitmap,
    val encodedBytes: ByteArray,
    val originalWidth: Int,
    val originalHeight: Int,
    val outputWidth: Int,
    val outputHeight: Int,
    val originalBytes: Long,
    val outputBytes: Long,
    val format: HdOutputFormat
)

fun HdUpscaleResult.reencodeToFormat(newFormat: HdOutputFormat): HdUpscaleResult {
    if (this.format == newFormat) return this
    val decoded = BitmapFactory.decodeByteArray(this.encodedBytes, 0, this.encodedBytes.size)
        ?: return this
    return try {
        val baos = ByteArrayOutputStream(max(256 * 1024, this.encodedBytes.size))
        when (newFormat) {
            HdOutputFormat.JPEG_HQ -> decoded.compress(Bitmap.CompressFormat.JPEG, 98, baos)
            HdOutputFormat.WEBP_HQ -> {
                val webpFmt = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    Bitmap.CompressFormat.WEBP_LOSSY
                } else {
                    @Suppress("DEPRECATION")
                    Bitmap.CompressFormat.WEBP
                }
                decoded.compress(webpFmt, 96, baos)
            }
            HdOutputFormat.PNG_LOSSLESS -> decoded.compress(Bitmap.CompressFormat.PNG, 100, baos)
        }
        val bytes = baos.toByteArray()
        this.copy(
            encodedBytes = bytes,
            outputBytes = bytes.size.toLong(),
            format = newFormat
        )
    } finally {
        decoded.recycle()
    }
}

/**
 * 100% offline, zero-dependency HD Photo Upscaler & Detail Enhancer for Framr.
 *
 * Pipeline:
 * 1. EXIF-aware full-resolution decode.
 * 2. Edge-preserving 3x3 bilateral denoise (removes WhatsApp/JPEG block artifacts without blurring edges).
 * 3. True separable Lanczos-3 resampling (2x / 4x, OOM-capped at 4096px longest edge).
 * 4. Multi-band adaptive Unsharp Mask + Local Micro-Contrast (Clarity) + subtle vibrancy lift.
 * 5. High-bitrate encode (JPEG 98% or lossless PNG) so both visual clarity and file size genuinely increase.
 */
object HdUpscaler {

    private const val MAX_OUTPUT_EDGE = 4096
    private const val MAX_PREVIEW_EDGE = 1440

    suspend fun process(
        context: Context,
        item: MediaItem,
        scale: HdScale,
        preset: HdPreset,
        format: HdOutputFormat,
        engineMode: HdEngineMode = HdEngineMode.INSTANT,
        onProgress: (percent: Int, statusText: String) -> Unit = { _, _ -> }
    ): HdUpscaleResult? = withContext(Dispatchers.Default) {
        val source = decodeOrientedBitmap(context, item) ?: return@withContext null
        coroutineContext.ensureActive()

        val origW = source.width
        val origH = source.height
        val origBytes = resolveOriginalSize(context, item)

        // Compute target dimensions with 4K (4096px) OOM safety cap (handles >4096px camera photos safely!)
        val longest = max(origW, origH).coerceAtLeast(1)
        val rawTargetLongest = longest * scale.factor
        val effectiveScale = if (longest > MAX_OUTPUT_EDGE) {
            MAX_OUTPUT_EDGE.toFloat() / longest.toFloat()
        } else if (rawTargetLongest > MAX_OUTPUT_EDGE) {
            (MAX_OUTPUT_EDGE.toFloat() / longest.toFloat()).coerceAtLeast(1f)
        } else {
            scale.factor.toFloat()
        }

        val outW = (origW * effectiveScale).roundToInt().coerceIn(1, MAX_OUTPUT_EDGE)
        val outH = (origH * effectiveScale).roundToInt().coerceIn(1, MAX_OUTPUT_EDGE)

        val aiModel = engineMode.aiModel
        val targetLongestPx = max(outW, outH)
        // Skip downscaled neural pass on already high-res photos so authentic camera texture is never destroyed
        val needsMeaningfulUpscale = longest < (targetLongestPx * 0.82f)
        val fullEnhancedBitmap = if (aiModel != null && needsMeaningfulUpscale && AiSrModelManager.isDownloaded(context, aiModel)) {
            onProgress(1, "")
            val neuralBmp = RealEsrganEngine.upscaleTiled(
                context = context,
                inputBitmap = source,
                model = aiModel,
                targetWidth = outW,
                targetHeight = outH,
                onTileProgress = { _, _, pct ->
                    val mapped = 1 + ((pct * 87) / 100)
                    onProgress(mapped.coerceIn(1, 88), "")
                }
            )
            coroutineContext.ensureActive()
            fuseOriginalTexture(
                neuralBmp = neuralBmp,
                sourceBmp = source,
                width = outW,
                height = outH,
                restoreStrength = preset.detailRestore,
                crispFinish = preset == HdPreset.CRISP,
                onBandProgress = { frac ->
                    val p = (88 + (frac * 8f).toInt()).coerceIn(88, 96)
                    onProgress(p, "")
                }
            )
            neuralBmp
        } else {
            onProgress(18, "")
            val srcPixels = IntArray(origW * origH)
            source.getPixels(srcPixels, 0, origW, 0, 0, origW, origH)
            coroutineContext.ensureActive()

            val denoised = if (preset.denoiseStrength > 0.05f) {
                bilateralDenoise3x3(srcPixels, origW, origH, preset.denoiseStrength)
            } else {
                srcPixels
            }
            coroutineContext.ensureActive()

            onProgress(52, "")
            val upscaled = if (outW != origW || outH != origH) {
                lanczos3Resize(denoised, origW, origH, outW, outH)
            } else {
                denoised.copyOf()
            }
            coroutineContext.ensureActive()

            onProgress(82, "")
            val enhanced = enhanceDetailAndClarity(
                pixels = upscaled,
                width = outW,
                height = outH,
                sharpAmount = preset.sharpAmount,
                clarityAmount = preset.clarityAmount,
                threshold = preset.sharpThreshold,
                saturationBoost = preset.saturationBoost
            )
            coroutineContext.ensureActive()

            val bmp = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
            bmp.setPixels(enhanced, 0, outW, 0, 0, outW, outH)
            bmp
        }
        coroutineContext.ensureActive()
        onProgress(97, "")

        // Step 4: Encode to exact high-quality byte buffer so UI displays real output size
        val baos = ByteArrayOutputStream(max(256 * 1024, (origBytes * 2).toInt().coerceAtMost(8 * 1024 * 1024)))
        when (format) {
            HdOutputFormat.JPEG_HQ -> fullEnhancedBitmap.compress(Bitmap.CompressFormat.JPEG, 98, baos)
            HdOutputFormat.WEBP_HQ -> {
                val webpFmt = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    Bitmap.CompressFormat.WEBP_LOSSY
                } else {
                    @Suppress("DEPRECATION")
                    Bitmap.CompressFormat.WEBP
                }
                fullEnhancedBitmap.compress(webpFmt, 96, baos)
            }
            HdOutputFormat.PNG_LOSSLESS -> fullEnhancedBitmap.compress(Bitmap.CompressFormat.PNG, 100, baos)
        }
        val encodedBytes = baos.toByteArray()
        coroutineContext.ensureActive()

        // Build smooth display-sized before/after bitmaps for 60/120fps Before/After slider
        val origPreview = downscaleForPreview(source, MAX_PREVIEW_EDGE)
        val enhPreview = downscaleForPreview(fullEnhancedBitmap, MAX_PREVIEW_EDGE)

        if (origPreview !== source) source.recycle()
        if (enhPreview !== fullEnhancedBitmap) fullEnhancedBitmap.recycle()

        HdUpscaleResult(
            originalPreview = origPreview,
            enhancedPreview = enhPreview,
            encodedBytes = encodedBytes,
            originalWidth = origW,
            originalHeight = origH,
            outputWidth = outW,
            outputHeight = outH,
            originalBytes = origBytes,
            outputBytes = encodedBytes.size.toLong(),
            format = format
        )
    }

    suspend fun saveToGallery(
        context: Context,
        sourceItem: MediaItem,
        result: HdUpscaleResult
    ): Uri? = withContext(Dispatchers.IO) {
        val baseName = sourceItem.displayName
            .substringBeforeLast('.')
            .replace(Regex("[^A-Za-z0-9_\\-]"), "_")
            .take(36)
            .ifBlank { "FRAMR" }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val fileName = "${baseName}_HD_${stamp}.${result.format.extension}"

        return@withContext try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, result.format.mimeType)
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Framr HD")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: return@withContext null
                resolver.openOutputStream(uri)?.use { out ->
                    out.write(result.encodedBytes)
                    out.flush()
                }
                if (result.format == HdOutputFormat.JPEG_HQ) {
                    copyExifMetadataToUri(context, sourceItem, uri)
                }
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                HdSourceRegistry.record(context, fileName, sourceItem.path)
                uri
            } else {
                @Suppress("DEPRECATION")
                val dir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                    "Framr HD"
                )
                if (!dir.exists()) dir.mkdirs()
                val outFile = File(dir, fileName)
                FileOutputStream(outFile).use { out ->
                    out.write(result.encodedBytes)
                    out.flush()
                }
                if (result.format == HdOutputFormat.JPEG_HQ) {
                    copyExifMetadataToFile(context, sourceItem, outFile)
                }
                MediaScannerConnection.scanFile(
                    context,
                    arrayOf(outFile.absolutePath),
                    arrayOf(result.format.mimeType),
                    null
                )
                HdSourceRegistry.record(context, fileName, sourceItem.path)
                Uri.fromFile(outFile)
            }
        } catch (_: Throwable) {
            null
        }
    }


    private val PRESERVED_EXIF_TAGS = arrayOf(
        ExifInterface.TAG_DATETIME,
        ExifInterface.TAG_DATETIME_ORIGINAL,
        ExifInterface.TAG_DATETIME_DIGITIZED,
        ExifInterface.TAG_MAKE,
        ExifInterface.TAG_MODEL,
        ExifInterface.TAG_F_NUMBER,
        ExifInterface.TAG_EXPOSURE_TIME,
        ExifInterface.TAG_ISO_SPEED_RATINGS,
        ExifInterface.TAG_FOCAL_LENGTH,
        ExifInterface.TAG_WHITE_BALANCE,
        ExifInterface.TAG_GPS_LATITUDE,
        ExifInterface.TAG_GPS_LATITUDE_REF,
        ExifInterface.TAG_GPS_LONGITUDE,
        ExifInterface.TAG_GPS_LONGITUDE_REF
    )

    private fun readSourceExif(context: Context, sourceItem: MediaItem): ExifInterface? {
        return runCatching {
            val f = File(sourceItem.path)
            if (f.exists() && f.canRead()) {
                ExifInterface(f.absolutePath)
            } else {
                context.contentResolver.openInputStream(sourceItem.uri)?.use { ExifInterface(it) }
            }
        }.getOrNull()
    }

    private fun copyExifMetadataToUri(context: Context, sourceItem: MediaItem, destUri: Uri) {
        runCatching {
            val src = readSourceExif(context, sourceItem) ?: return
            context.contentResolver.openFileDescriptor(destUri, "rw")?.use { pfd ->
                val dst = ExifInterface(pfd.fileDescriptor)
                for (tag in PRESERVED_EXIF_TAGS) {
                    val v = src.getAttribute(tag)
                    if (!v.isNullOrBlank()) dst.setAttribute(tag, v)
                }
                dst.setAttribute(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL.toString())
                dst.saveAttributes()
            }
        }
    }

    private fun copyExifMetadataToFile(context: Context, sourceItem: MediaItem, destFile: File) {
        runCatching {
            val src = readSourceExif(context, sourceItem) ?: return
            val dst = ExifInterface(destFile.absolutePath)
            for (tag in PRESERVED_EXIF_TAGS) {
                val v = src.getAttribute(tag)
                if (!v.isNullOrBlank()) dst.setAttribute(tag, v)
            }
            dst.setAttribute(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL.toString())
            dst.saveAttributes()
        }
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0L) return "0 KB"
        val kb = bytes / 1024.0
        if (kb < 1024.0) return String.format(Locale.US, "%.0f KB", kb)
        val mb = kb / 1024.0
        return String.format(Locale.US, "%.2f MB", mb)
    }

    private fun resolveOriginalSize(context: Context, item: MediaItem): Long {
        if (item.sizeBytes > 0L) return item.sizeBytes
        val f = File(item.path)
        if (f.exists()) return f.length()
        return try {
            context.contentResolver.openAssetFileDescriptor(item.uri, "r")?.use { it.length } ?: 0L
        } catch (_: Throwable) {
            0L
        }
    }

    private fun decodeOrientedBitmap(context: Context, item: MediaItem): Bitmap? {
        // First read bounds to avoid OOM on gigantic 50MP+ originals
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        val file = File(item.path)
        val useFile = file.exists() && file.canRead()
        try {
            if (useFile) {
                BitmapFactory.decodeFile(file.absolutePath, boundsOpts)
            } else {
                context.contentResolver.openInputStream(item.uri)?.use {
                    BitmapFactory.decodeStream(it, null, boundsOpts)
                }
            }
        } catch (_: Throwable) {
            return null
        }

        val rawW = boundsOpts.outWidth
        val rawH = boundsOpts.outHeight
        if (rawW <= 0 || rawH <= 0) return null

        var sample = 1
        val maxSrc = MAX_OUTPUT_EDGE
        while ((rawW / sample) > maxSrc || (rawH / sample) > maxSrc) {
            sample *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }

        val rawBitmap = try {
            if (useFile) {
                BitmapFactory.decodeFile(file.absolutePath, decodeOpts)
            } else {
                context.contentResolver.openInputStream(item.uri)?.use {
                    BitmapFactory.decodeStream(it, null, decodeOpts)
                }
            }
        } catch (_: Throwable) {
            null
        } ?: return null

        val orientation = try {
            val exif = if (useFile) {
                ExifInterface(file.absolutePath)
            } else {
                context.contentResolver.openInputStream(item.uri)?.use { ExifInterface(it) }
            }
            exif?.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
                ?: ExifInterface.ORIENTATION_NORMAL
        } catch (_: Throwable) {
            ExifInterface.ORIENTATION_NORMAL
        }

        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.postScale(-1f, 1f)
            }
            else -> return rawBitmap
        }

        return try {
            val rotated = Bitmap.createBitmap(rawBitmap, 0, 0, rawBitmap.width, rawBitmap.height, matrix, true)
            if (rotated !== rawBitmap) rawBitmap.recycle()
            rotated
        } catch (_: Throwable) {
            rawBitmap
        }
    }

    private fun downscaleForPreview(src: Bitmap, maxEdge: Int): Bitmap {
        val longest = max(src.width, src.height)
        if (longest <= maxEdge) return src
        val ratio = maxEdge.toFloat() / longest.toFloat()
        val w = (src.width * ratio).roundToInt().coerceAtLeast(1)
        val h = (src.height * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(src, w, h, true)
    }

    /**
     * Memory-safe strip-based frequency-separated texture recovery (~8 MB peak buffer even at 4K).
     * Injects clamped high-frequency luminance detail from the original photo back into the
     * Real-ESRGAN output so skin, hair, fabric, and foliage stay natural and crisp instead of waxy.
     */
    private suspend fun fuseOriginalTexture(
        neuralBmp: Bitmap,
        sourceBmp: Bitmap,
        width: Int,
        height: Int,
        restoreStrength: Float,
        crispFinish: Boolean,
        onBandProgress: (Float) -> Unit = {}
    ) {
        if (restoreStrength <= 0.01f && !crispFinish) return
        val refBmp = if (sourceBmp.width != width || sourceBmp.height != height) {
            Bitmap.createScaledBitmap(sourceBmp, width, height, true)
        } else {
            sourceBmp
        }
        try {
            val stripRows = 256
            val pad = 2 // 5-tap Gaussian radius
            val maxBandRows = min(height, stripRows + pad * 2)
            val maxBandPixels = width * maxBandRows

            val neuralPx = IntArray(maxBandPixels)
            val refPx = IntArray(maxBandPixels)
            val origLuma = FloatArray(maxBandPixels)
            val origTemp = FloatArray(maxBandPixels)
            val neuralLuma = if (crispFinish) FloatArray(maxBandPixels) else FloatArray(0)
            val neuralTemp = if (crispFinish) FloatArray(maxBandPixels) else FloatArray(0)

            var yStart = 0
            while (yStart < height) {
                coroutineContext.ensureActive()
                val yEnd = min(yStart + stripRows, height)
                val bandTop = max(0, yStart - pad)
                val bandBottom = min(height, yEnd + pad)
                val bandH = bandBottom - bandTop
                val bandCount = width * bandH

                neuralBmp.getPixels(neuralPx, 0, width, 0, bandTop, width, bandH)
                refBmp.getPixels(refPx, 0, width, 0, bandTop, width, bandH)

                // Luminance + horizontal 5-tap Gaussian [1, 4, 6, 4, 1]/16
                for (r in 0 until bandH) {
                    val rowOff = r * width
                    for (x in 0 until width) {
                        val px = refPx[rowOff + x]
                        origLuma[rowOff + x] =
                            0.299f * ((px ushr 16) and 0xFF) +
                            0.587f * ((px ushr 8) and 0xFF) +
                            0.114f * (px and 0xFF)
                        if (crispFinish) {
                            val np = neuralPx[rowOff + x]
                            neuralLuma[rowOff + x] =
                                0.299f * ((np ushr 16) and 0xFF) +
                                0.587f * ((np ushr 8) and 0xFF) +
                                0.114f * (np and 0xFF)
                        }
                    }
                    for (x in 0 until width) {
                        val xm2 = (x - 2).coerceAtLeast(0)
                        val xm1 = (x - 1).coerceAtLeast(0)
                        val xp1 = (x + 1).coerceAtMost(width - 1)
                        val xp2 = (x + 2).coerceAtMost(width - 1)
                        origTemp[rowOff + x] = (
                            origLuma[rowOff + xm2] +
                            origLuma[rowOff + xm1] * 4f +
                            origLuma[rowOff + x] * 6f +
                            origLuma[rowOff + xp1] * 4f +
                            origLuma[rowOff + xp2]
                        ) * 0.0625f
                        if (crispFinish) {
                            neuralTemp[rowOff + x] = (
                                neuralLuma[rowOff + xm2] +
                                neuralLuma[rowOff + xm1] * 4f +
                                neuralLuma[rowOff + x] * 6f +
                                neuralLuma[rowOff + xp1] * 4f +
                                neuralLuma[rowOff + xp2]
                            ) * 0.0625f
                        }
                    }
                }

                // Vertical 5-tap Gaussian + blend only onto core rows [yStart..yEnd)
                val coreTop = yStart - bandTop
                val coreH = yEnd - yStart
                for (cy in 0 until coreH) {
                    val r = coreTop + cy
                    val ym2 = (r - 2).coerceAtLeast(0) * width
                    val ym1 = (r - 1).coerceAtLeast(0) * width
                    val y0 = r * width
                    val yp1 = (r + 1).coerceAtMost(bandH - 1) * width
                    val yp2 = (r + 2).coerceAtMost(bandH - 1) * width
                    for (x in 0 until width) {
                        val origBlur = (
                            origTemp[ym2 + x] +
                            origTemp[ym1 + x] * 4f +
                            origTemp[y0 + x] * 6f +
                            origTemp[yp1 + x] * 4f +
                            origTemp[yp2 + x]
                        ) * 0.0625f
                        val rawHf = origLuma[y0 + x] - origBlur
                        // Ignore low-amplitude JPEG compression grain so Real-ESRGAN stays clean & artifact-free
                        val hf = if (abs(rawHf) < 2.5f) 0f else rawHf.coerceIn(-14f, 14f)
                        var delta = hf * restoreStrength

                        if (crispFinish) {
                            val nBlur = (
                                neuralTemp[ym2 + x] +
                                neuralTemp[ym1 + x] * 4f +
                                neuralTemp[y0 + x] * 6f +
                                neuralTemp[yp1 + x] * 4f +
                                neuralTemp[yp2 + x]
                            ) * 0.0625f
                            val rawNHf = neuralLuma[y0 + x] - nBlur
                            val nHf = if (abs(rawNHf) < 2.5f) 0f else rawNHf.coerceIn(-12f, 12f)
                            delta += nHf * 0.07f
                        }

                        val px = neuralPx[y0 + x]
                        val nr = (((px ushr 16) and 0xFF) + delta).roundToInt().coerceIn(0, 255)
                        val ng = (((px ushr 8) and 0xFF) + delta).roundToInt().coerceIn(0, 255)
                        val nb = ((px and 0xFF) + delta).roundToInt().coerceIn(0, 255)
                        neuralPx[y0 + x] = (0xFF shl 24) or (nr shl 16) or (ng shl 8) or nb
                    }
                }

                neuralBmp.setPixels(neuralPx, coreTop * width, width, 0, yStart, width, coreH)
                yStart = yEnd
                onBandProgress(yEnd.toFloat() / height.toFloat().coerceAtLeast(1f))
            }
        } finally {
            if (refBmp !== sourceBmp) refBmp.recycle()
        }
    }

    /**
     * Fast 3x3 edge-preserving bilateral filter.
     * Smooths flat JPEG compression blocks while keeping high-contrast edges razor sharp.
     */
    private suspend fun bilateralDenoise3x3(
        src: IntArray,
        w: Int,
        h: Int,
        strength: Float
    ): IntArray {
        val out = IntArray(w * h)
        // Tight sigma targets only flat JPEG block noise while keeping pores, hair, and fabric intact
        val sigma = (6f + strength * 12f)
        val invTwoSigmaSq = 1f / (2f * sigma * sigma)

        // Precompute range lookup table for squared color difference (0..3*255*255)
        // Scaled down by 16 for compact 12KB LUT
        val lutSize = 12200
        val rangeLut = FloatArray(lutSize) { idx ->
            val diffSq = idx * 16f
            kotlin.math.exp(-diffSq * invTwoSigmaSq)
        }

        for (y in 0 until h) {
            if ((y and 63) == 0) coroutineContext.ensureActive()
            val yUp = if (y > 0) y - 1 else 0
            val yDn = if (y < h - 1) y + 1 else h - 1
            val row = y * w
            val rowUp = yUp * w
            val rowDn = yDn * w

            for (x in 0 until w) {
                val c = src[row + x]
                val a = c ushr 24
                val cr = (c ushr 16) and 0xFF
                val cg = (c ushr 8) and 0xFF
                val cb = c and 0xFF

                val xL = if (x > 0) x - 1 else 0
                val xR = if (x < w - 1) x + 1 else w - 1

                var sumR = cr * 2.0f
                var sumG = cg * 2.0f
                var sumB = cb * 2.0f
                var wSum = 2.0f

                // 8 neighbors: cardinal weight 1.0, diagonal weight 0.65
                fun accumulate(px: Int, spatialW: Float) {
                    val nr = (px ushr 16) and 0xFF
                    val ng = (px ushr 8) and 0xFF
                    val nb = px and 0xFF
                    val dr = nr - cr
                    val dg = ng - cg
                    val db = nb - cb
                    val dSqIdx = ((dr * dr + dg * dg + db * db) ushr 4).coerceAtMost(lutSize - 1)
                    val wt = spatialW * rangeLut[dSqIdx]
                    sumR += nr * wt
                    sumG += ng * wt
                    sumB += nb * wt
                    wSum += wt
                }

                accumulate(src[rowUp + x], 1.0f)
                accumulate(src[rowDn + x], 1.0f)
                accumulate(src[row + xL], 1.0f)
                accumulate(src[row + xR], 1.0f)
                accumulate(src[rowUp + xL], 0.65f)
                accumulate(src[rowUp + xR], 0.65f)
                accumulate(src[rowDn + xL], 0.65f)
                accumulate(src[rowDn + xR], 0.65f)

                val invW = 1f / wSum
                val fr = (cr + ((sumR * invW) - cr) * strength).roundToInt().coerceIn(0, 255)
                val fg = (cg + ((sumG * invW) - cg) * strength).roundToInt().coerceIn(0, 255)
                val fb = (cb + ((sumB * invW) - cb) * strength).roundToInt().coerceIn(0, 255)
                out[row + x] = (a shl 24) or (fr shl 16) or (fg shl 8) or fb
            }
        }
        return out
    }

    private fun lanczos3Kernel(x: Double): Double {
        val ax = abs(x)
        if (ax < 1e-7) return 1.0
        if (ax >= 3.0) return 0.0
        val pix = PI * ax
        return (sin(pix) / pix) * (sin(pix / 3.0) / (pix / 3.0))
    }

    /**
     * Separable 2-pass Lanczos-3 resampler (horizontal then vertical).
     * Produces crisp, ringing-controlled edges far superior to Android's bilinear createScaledBitmap.
     */
    private suspend fun lanczos3Resize(
        src: IntArray,
        srcW: Int,
        srcH: Int,
        dstW: Int,
        dstH: Int
    ): IntArray {
        val radius = 3.0

        // Precompute horizontal filter taps
        val scaleX = srcW.toDouble() / dstW.toDouble()
        val supportX = if (scaleX > 1.0) radius * scaleX else radius
        val maxTapsX = (ceil(supportX * 2.0).toInt() + 2).coerceAtLeast(6)
        val xStart = IntArray(dstW)
        val xCount = IntArray(dstW)
        val xWeights = FloatArray(dstW * maxTapsX)

        for (dx in 0 until dstW) {
            val center = (dx + 0.5) * scaleX - 0.5
            val left = floor(center - supportX).toInt().coerceIn(0, srcW - 1)
            val right = ceil(center + supportX).toInt().coerceIn(0, srcW - 1)
            val count = (right - left + 1).coerceAtMost(maxTapsX)
            xStart[dx] = left
            xCount[dx] = count

            val base = dx * maxTapsX
            var sum = 0.0
            val invScale = if (scaleX > 1.0) 1.0 / scaleX else 1.0
            for (i in 0 until count) {
                val sx = left + i
                val w = lanczos3Kernel((sx - center) * invScale)
                xWeights[base + i] = w.toFloat()
                sum += w
            }
            if (sum != 0.0) {
                val invSum = (1.0 / sum).toFloat()
                for (i in 0 until count) xWeights[base + i] *= invSum
            }
        }

        // Pass 1: Horizontal resize -> intermediate (dstW x srcH)
        val temp = IntArray(dstW * srcH)
        for (y in 0 until srcH) {
            if ((y and 63) == 0) coroutineContext.ensureActive()
            val srcRow = y * srcW
            val dstRow = y * dstW
            for (dx in 0 until dstW) {
                val start = xStart[dx]
                val count = xCount[dx]
                val wBase = dx * maxTapsX
                var r = 0f
                var g = 0f
                var b = 0f
                for (i in 0 until count) {
                    val px = src[srcRow + start + i]
                    val wt = xWeights[wBase + i]
                    r += ((px ushr 16) and 0xFF) * wt
                    g += ((px ushr 8) and 0xFF) * wt
                    b += (px and 0xFF) * wt
                }
                val ir = r.roundToInt().coerceIn(0, 255)
                val ig = g.roundToInt().coerceIn(0, 255)
                val ib = b.roundToInt().coerceIn(0, 255)
                temp[dstRow + dx] = (0xFF shl 24) or (ir shl 16) or (ig shl 8) or ib
            }
        }

        // Precompute vertical filter taps
        val scaleY = srcH.toDouble() / dstH.toDouble()
        val supportY = if (scaleY > 1.0) radius * scaleY else radius
        val maxTapsY = (ceil(supportY * 2.0).toInt() + 2).coerceAtLeast(6)
        val yStart = IntArray(dstH)
        val yCount = IntArray(dstH)
        val yWeights = FloatArray(dstH * maxTapsY)

        for (dy in 0 until dstH) {
            val center = (dy + 0.5) * scaleY - 0.5
            val top = floor(center - supportY).toInt().coerceIn(0, srcH - 1)
            val bottom = ceil(center + supportY).toInt().coerceIn(0, srcH - 1)
            val count = (bottom - top + 1).coerceAtMost(maxTapsY)
            yStart[dy] = top
            yCount[dy] = count

            val base = dy * maxTapsY
            var sum = 0.0
            val invScale = if (scaleY > 1.0) 1.0 / scaleY else 1.0
            for (i in 0 until count) {
                val sy = top + i
                val w = lanczos3Kernel((sy - center) * invScale)
                yWeights[base + i] = w.toFloat()
                sum += w
            }
            if (sum != 0.0) {
                val invSum = (1.0 / sum).toFloat()
                for (i in 0 until count) yWeights[base + i] *= invSum
            }
        }

        // Pass 2: Vertical resize -> output (dstW x dstH)
        val dst = IntArray(dstW * dstH)
        for (dy in 0 until dstH) {
            if ((dy and 63) == 0) coroutineContext.ensureActive()
            val start = yStart[dy]
            val count = yCount[dy]
            val wBase = dy * maxTapsY
            val dstRow = dy * dstW
            for (dx in 0 until dstW) {
                var r = 0f
                var g = 0f
                var b = 0f
                for (i in 0 until count) {
                    val px = temp[(start + i) * dstW + dx]
                    val wt = yWeights[wBase + i]
                    r += ((px ushr 16) and 0xFF) * wt
                    g += ((px ushr 8) and 0xFF) * wt
                    b += (px and 0xFF) * wt
                }
                val ir = r.roundToInt().coerceIn(0, 255)
                val ig = g.roundToInt().coerceIn(0, 255)
                val ib = b.roundToInt().coerceIn(0, 255)
                dst[dstRow + dx] = (0xFF shl 24) or (ir shl 16) or (ig shl 8) or ib
            }
        }

        return dst
    }

    /**
     * Multi-band adaptive Unsharp Mask + Local Micro-Contrast (Clarity) + Vibrancy.
     * Operates on luminance for halo-free crisp edges while preserving natural skin/sky tones.
     */
    private suspend fun enhanceDetailAndClarity(
        pixels: IntArray,
        width: Int,
        height: Int,
        sharpAmount: Float,
        clarityAmount: Float,
        threshold: Int,
        saturationBoost: Float
    ): IntArray {
        val total = width * height
        // Compute luminance channel (0..255)
        val luma = FloatArray(total)
        for (i in 0 until total) {
            val px = pixels[i]
            val r = (px ushr 16) and 0xFF
            val g = (px ushr 8) and 0xFF
            val b = px and 0xFF
            luma[i] = 0.299f * r + 0.587f * g + 0.114f * b
        }
        coroutineContext.ensureActive()

        // Band 1: Fine blur (radius ~1.5px, 5-tap separable [1, 4, 6, 4, 1]/16)
        val fineBlur = separableGaussian5(luma, width, height, stride = 1)
        coroutineContext.ensureActive()

        // Band 2: Medium blur for local micro-contrast / clarity (wider stride = 3)
        val clarityBlur = separableGaussian5(fineBlur, width, height, stride = 3)
        coroutineContext.ensureActive()

        val out = IntArray(total)
        val threshF = threshold.toFloat()

        for (i in 0 until total) {
            if ((i and 65535) == 0) coroutineContext.ensureActive()
            val px = pixels[i]
            val r = ((px ushr 16) and 0xFF).toFloat()
            val g = ((px ushr 8) and 0xFF).toFloat()
            val b = (px and 0xFF).toFloat()
            val y = luma[i]

            // Fine detail high-pass with soft-knee gate so subtle authentic texture stays crisp without halos
            val fineDiff = y - fineBlur[i]
            val absFine = abs(fineDiff)
            val gatedFine = if (absFine > threshF) {
                val sign = if (fineDiff >= 0f) 1f else -1f
                val excess = (absFine - threshF).coerceAtMost(38f)
                sign * excess * sharpAmount
            } else if (threshF > 0.5f && absFine > threshF * 0.45f) {
                val ramp = (absFine - threshF * 0.45f) / (threshF * 0.55f)
                fineDiff * (ramp * 0.35f * sharpAmount)
            } else {
                0f
            }

            // Local micro-contrast (clarity) gently lifts mid-scale texture pop
            val clarityDiff = (fineBlur[i] - clarityBlur[i]).coerceIn(-28f, 28f)
            val deltaLuma = gatedFine + clarityDiff * clarityAmount

            // Apply luminance boost + subtle saturation lift
            var nr = r + deltaLuma
            var ng = g + deltaLuma
            var nb = b + deltaLuma

            if (saturationBoost > 1.001f) {
                val newY = (y + deltaLuma).coerceIn(0f, 255f)
                nr = newY + (nr - newY) * saturationBoost
                ng = newY + (ng - newY) * saturationBoost
                nb = newY + (nb - newY) * saturationBoost
            }

            val ir = nr.roundToInt().coerceIn(0, 255)
            val ig = ng.roundToInt().coerceIn(0, 255)
            val ib = nb.roundToInt().coerceIn(0, 255)
            out[i] = (0xFF shl 24) or (ir shl 16) or (ig shl 8) or ib
        }
        return out
    }

    private suspend fun separableGaussian5(
        src: FloatArray,
        w: Int,
        h: Int,
        stride: Int
    ): FloatArray {
        val temp = FloatArray(w * h)
        val s1 = stride
        val s2 = stride * 2

        // Horizontal pass
        for (y in 0 until h) {
            if ((y and 127) == 0) coroutineContext.ensureActive()
            val row = y * w
            for (x in 0 until w) {
                val xm2 = (x - s2).coerceAtLeast(0)
                val xm1 = (x - s1).coerceAtLeast(0)
                val xp1 = (x + s1).coerceAtMost(w - 1)
                val xp2 = (x + s2).coerceAtMost(w - 1)
                temp[row + x] = (
                    src[row + xm2] +
                    src[row + xm1] * 4f +
                    src[row + x] * 6f +
                    src[row + xp1] * 4f +
                    src[row + xp2]
                ) * 0.0625f
            }
        }

        // Vertical pass
        val dst = FloatArray(w * h)
        for (y in 0 until h) {
            if ((y and 127) == 0) coroutineContext.ensureActive()
            val ym2 = (y - s2).coerceAtLeast(0) * w
            val ym1 = (y - s1).coerceAtLeast(0) * w
            val y0 = y * w
            val yp1 = (y + s1).coerceAtMost(h - 1) * w
            val yp2 = (y + s2).coerceAtMost(h - 1) * w
            for (x in 0 until w) {
                dst[y0 + x] = (
                    temp[ym2 + x] +
                    temp[ym1 + x] * 4f +
                    temp[y0 + x] * 6f +
                    temp[yp1 + x] * 4f +
                    temp[yp2 + x]
                ) * 0.0625f
            }
        }
        return dst
    }
}


/**
 * Lightweight persistent registry mapping saved HD filenames (in Pictures/Framr HD)
 * back to their original source photo path so Manajemen Proses HD can display
 * an interactive Before / After comparison anytime.
 */
object HdSourceRegistry {
    private const val PREFS_NAME = "framr_hd_sources"

    fun record(context: Context, hdFileName: String, sourcePath: String) {
        if (hdFileName.isBlank() || sourcePath.isBlank()) return
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(hdFileName, sourcePath)
            .apply()
    }

    fun findSourcePath(context: Context, hdFileName: String): String? {
        if (hdFileName.isBlank()) return null
        return context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(hdFileName, null)
    }

    fun remove(context: Context, hdFileName: String) {
        if (hdFileName.isBlank()) return
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(hdFileName)
            .apply()
    }
}
