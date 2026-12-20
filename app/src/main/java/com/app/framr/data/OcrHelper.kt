package com.app.framr.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.graphics.Rect
import android.media.ExifInterface
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.LruCache
import android.util.Patterns
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

data class OcrTextBlock(
    val id: Int,
    val text: String,
    val normLeft: Float,
    val normTop: Float,
    val normRight: Float,
    val normBottom: Float
)

data class OcrWord(
    val id: Int,
    val lineId: Int,
    val text: String,
    val normLeft: Float,
    val normTop: Float,
    val normRight: Float,
    val normBottom: Float
)

data class OcrResult(
    val fullText: String,
    val blocks: List<OcrTextBlock>,
    val words: List<OcrWord>,
    val urls: List<String>,
    val phones: List<String>,
    val emails: List<String>,
    val imageWidth: Int = 0,
    val imageHeight: Int = 0
) {
    val hasText: Boolean get() = (words.isNotEmpty() || blocks.isNotEmpty()) && fullText.isNotBlank()
}

object OcrHelper {
    private val cache = LruCache<String, OcrResult>(32)
    private val recognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    suspend fun recognizePhoto(context: Context, uri: Uri): OcrResult = withContext(Dispatchers.IO) {
        val key = "img:$uri"
        cache.get(key)?.let { return@withContext it }

        // Try up to 2 attempts (Play Services ML Kit can transiently fail on first cold-start init)
        var lastResult: OcrResult? = null
        var succeededWithoutError = false
        for (attempt in 0..1) {
            if (attempt > 0) delay(420L)
            var decodedBmp: Bitmap? = null
            try {
                decodedBmp = decodeBoundedBitmap(context, uri, maxDim = 1920)
                val (image, w, h) = if (decodedBmp != null) {
                    Triple(
                        InputImage.fromBitmap(decodedBmp, 0),
                        decodedBmp.width.coerceAtLeast(1).toFloat(),
                        decodedBmp.height.coerceAtLeast(1).toFloat()
                    )
                } else {
                    val fileImg = InputImage.fromFilePath(context, uri)
                    Triple(
                        fileImg,
                        fileImg.width.coerceAtLeast(1).toFloat(),
                        fileImg.height.coerceAtLeast(1).toFloat()
                    )
                }
                val res = recognizeInputImage(image, w, h)
                if (res != null) {
                    lastResult = res
                    succeededWithoutError = true
                    break
                }
            } catch (_: Throwable) {
                // Retry once on transient failure; never permanently cache a failure!
            } finally {
                runCatching { decodedBmp?.recycle() }
            }
        }

        val finalRes = lastResult ?: emptyResult()
        // Only cache verified successful runs (or results with detected text)
        if (succeededWithoutError) {
            cache.put(key, finalRes)
        }
        finalRes
    }

    private fun decodeBoundedBitmap(context: Context, uri: Uri, maxDim: Int): Bitmap? {
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            var sampleSize = 1
            while (bounds.outWidth / sampleSize > maxDim || bounds.outHeight / sampleSize > maxDim) {
                sampleSize *= 2
            }
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val rawBmp = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, opts)
            } ?: return null

            val orientation = runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    ExifInterface(stream).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL
                    )
                }
            }.getOrNull() ?: ExifInterface.ORIENTATION_NORMAL

            if (orientation == ExifInterface.ORIENTATION_NORMAL || orientation == ExifInterface.ORIENTATION_UNDEFINED) {
                rawBmp
            } else {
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
                }
                val rotated = Bitmap.createBitmap(rawBmp, 0, 0, rawBmp.width, rawBmp.height, matrix, true)
                if (rotated !== rawBmp) rawBmp.recycle()
                rotated
            }
        }.getOrNull()
    }

    suspend fun recognizeVideoFrame(context: Context, uri: Uri, positionMs: Long): OcrResult = withContext(Dispatchers.IO) {
        val bucketSec = (positionMs / 500L)
        val key = "vid:$uri@$bucketSec"
        cache.get(key)?.let { return@withContext it }
        var bmp: Bitmap? = null
        val retriever = MediaMetadataRetriever()
        var succeeded = false
        val result = try {
            retriever.setDataSource(context, uri)
            bmp = retriever.getFrameAtTime(
                positionMs.coerceAtLeast(0L) * 1000L,
                MediaMetadataRetriever.OPTION_CLOSEST_SYNC
            )
            if (bmp == null) {
                emptyResult()
            } else {
                val image = InputImage.fromBitmap(bmp, 0)
                val res = recognizeInputImage(
                    image,
                    bmp.width.coerceAtLeast(1).toFloat(),
                    bmp.height.coerceAtLeast(1).toFloat()
                )
                if (res != null) {
                    succeeded = true
                    res
                } else emptyResult()
            }
        } catch (_: Throwable) {
            emptyResult()
        } finally {
            runCatching { retriever.release() }
            runCatching { bmp?.recycle() }
        }
        if (succeeded) {
            cache.put(key, result)
        }
        result
    }

    /** Returns null on ML Kit error so callers know to retry instead of caching an empty failure. */
    private suspend fun recognizeInputImage(image: InputImage, imgW: Float, imgH: Float): OcrResult? =
        suspendCancellableCoroutine { cont ->
            recognizer.process(image)
                .addOnSuccessListener { visionText ->
                    val blocks = ArrayList<OcrTextBlock>()
                    val rawWords = ArrayList<OcrWord>()
                    var nextLineId = 0
                    var nextWordId = 0
                    for (block in visionText.textBlocks) {
                        for (line in block.lines) {
                            val txt = line.text.trim()
                            val box: Rect = line.boundingBox ?: continue
                            if (txt.isEmpty()) continue
                            val lineId = nextLineId++
                            blocks.add(
                                OcrTextBlock(
                                    id = lineId,
                                    text = txt,
                                    normLeft = (box.left / imgW).coerceIn(0f, 1f),
                                    normTop = (box.top / imgH).coerceIn(0f, 1f),
                                    normRight = (box.right / imgW).coerceIn(0f, 1f),
                                    normBottom = (box.bottom / imgH).coerceIn(0f, 1f)
                                )
                            )
                            val elems = line.elements
                            if (elems.isNotEmpty()) {
                                for (el in elems) {
                                    val wTxt = el.text.trim()
                                    val wBox = el.boundingBox ?: continue
                                    if (wTxt.isEmpty()) continue
                                    rawWords.add(
                                        OcrWord(
                                            id = nextWordId++,
                                            lineId = lineId,
                                            text = wTxt,
                                            normLeft = (wBox.left / imgW).coerceIn(0f, 1f),
                                            normTop = (wBox.top / imgH).coerceIn(0f, 1f),
                                            normRight = (wBox.right / imgW).coerceIn(0f, 1f),
                                            normBottom = (wBox.bottom / imgH).coerceIn(0f, 1f)
                                        )
                                    )
                                }
                            } else {
                                rawWords.add(
                                    OcrWord(
                                        id = nextWordId++,
                                        lineId = lineId,
                                        text = txt,
                                        normLeft = (box.left / imgW).coerceIn(0f, 1f),
                                        normTop = (box.top / imgH).coerceIn(0f, 1f),
                                        normRight = (box.right / imgW).coerceIn(0f, 1f),
                                        normBottom = (box.bottom / imgH).coerceIn(0f, 1f)
                                    )
                                )
                            }
                        }
                    }
                    // Normalize reading order (top-to-bottom by line, left-to-right within line)
                    val words = rawWords.mapIndexed { idx, w -> w.copy(id = idx) }
                    val full = visionText.text.trim()
                    val urls = extractMatches(Patterns.WEB_URL.matcher(full)).distinct().take(3)
                    val emails = extractMatches(Patterns.EMAIL_ADDRESS.matcher(full)).distinct().take(3)
                    val phones = extractMatches(Patterns.PHONE.matcher(full))
                        .map { it.trim() }
                        .filter { it.count(Char::isDigit) >= 8 }
                        .distinct()
                        .take(3)
                    if (cont.isActive) {
                        cont.resume(OcrResult(full, blocks, words, urls, phones, emails, imgW.toInt(), imgH.toInt()))
                    }
                }
                .addOnFailureListener {
                    if (cont.isActive) cont.resume(null)
                }
        }

    private fun extractMatches(matcher: java.util.regex.Matcher): List<String> {
        val out = ArrayList<String>()
        while (matcher.find()) {
            val s = matcher.group()?.trim()
            if (!s.isNullOrEmpty()) out.add(s)
        }
        return out
    }

    private fun emptyResult() = OcrResult("", emptyList(), emptyList(), emptyList(), emptyList(), emptyList())
}
