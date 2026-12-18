package com.app.framr.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Rect
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.LruCache
import android.util.Patterns
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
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

data class OcrResult(
    val fullText: String,
    val blocks: List<OcrTextBlock>,
    val urls: List<String>,
    val phones: List<String>,
    val emails: List<String>
) {
    val hasText: Boolean get() = blocks.isNotEmpty() && fullText.isNotBlank()
}

object OcrHelper {
    private val cache = LruCache<String, OcrResult>(24)
    private val recognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    suspend fun recognizePhoto(context: Context, uri: Uri): OcrResult = withContext(Dispatchers.IO) {
        val key = "img:$uri"
        cache.get(key)?.let { return@withContext it }
        val result = runCatching {
            val image = InputImage.fromFilePath(context, uri)
            val w = image.width.coerceAtLeast(1).toFloat()
            val h = image.height.coerceAtLeast(1).toFloat()
            recognizeInputImage(image, w, h)
        }.getOrElse { emptyResult() }
        cache.put(key, result)
        result
    }

    suspend fun recognizeVideoFrame(context: Context, uri: Uri, positionMs: Long): OcrResult = withContext(Dispatchers.IO) {
        val bucketSec = (positionMs / 500L)
        val key = "vid:$uri@$bucketSec"
        cache.get(key)?.let { return@withContext it }
        var bmp: Bitmap? = null
        val retriever = MediaMetadataRetriever()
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
                recognizeInputImage(image, bmp.width.coerceAtLeast(1).toFloat(), bmp.height.coerceAtLeast(1).toFloat())
            }
        } catch (_: Throwable) {
            emptyResult()
        } finally {
            runCatching { retriever.release() }
            runCatching { bmp?.recycle() }
        }
        cache.put(key, result)
        result
    }

    private suspend fun recognizeInputImage(image: InputImage, imgW: Float, imgH: Float): OcrResult =
        suspendCancellableCoroutine { cont ->
            recognizer.process(image)
                .addOnSuccessListener { visionText ->
                    val blocks = ArrayList<OcrTextBlock>()
                    var nextId = 0
                    for (block in visionText.textBlocks) {
                        for (line in block.lines) {
                            val txt = line.text.trim()
                            val box: Rect = line.boundingBox ?: continue
                            if (txt.isEmpty()) continue
                            blocks.add(
                                OcrTextBlock(
                                    id = nextId++,
                                    text = txt,
                                    normLeft = (box.left / imgW).coerceIn(0f, 1f),
                                    normTop = (box.top / imgH).coerceIn(0f, 1f),
                                    normRight = (box.right / imgW).coerceIn(0f, 1f),
                                    normBottom = (box.bottom / imgH).coerceIn(0f, 1f)
                                )
                            )
                        }
                    }
                    val full = visionText.text.trim()
                    val urls = extractMatches(Patterns.WEB_URL.matcher(full)).distinct().take(3)
                    val emails = extractMatches(Patterns.EMAIL_ADDRESS.matcher(full)).distinct().take(3)
                    val phones = extractMatches(Patterns.PHONE.matcher(full))
                        .map { it.trim() }
                        .filter { it.count(Char::isDigit) >= 8 }
                        .distinct()
                        .take(3)
                    if (cont.isActive) {
                        cont.resume(OcrResult(full, blocks, urls, phones, emails))
                    }
                }
                .addOnFailureListener {
                    if (cont.isActive) cont.resume(emptyResult())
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

    private fun emptyResult() = OcrResult("", emptyList(), emptyList(), emptyList(), emptyList())
}
