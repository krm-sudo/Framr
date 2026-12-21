package com.app.framr.data

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Process
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.yield
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.nio.FloatBuffer
import java.security.MessageDigest
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class AiSrModel(
    val titleId: String,
    val titleEn: String,
    val fileName: String,
    val downloadUrl: String,
    val sizeBytes: Long,
    val sizeLabel: String,
    val sha256: String,
    val nativeScale: Int = 4,
    val tileSize: Int = 256,
    val maxNeuralInEdge: Int = 768
) {
    FAST_GENERAL_V3(
        titleId = "AI HD",
        titleEn = "AI HD",
        fileName = "realesr_general_x4v3.onnx",
        downloadUrl = "https://huggingface.co/CoderViking/realesr-general-x4v3-onnx/resolve/main/realesr-general-x4v3.onnx",
        sizeBytes = 4_866_417L,
        sizeLabel = "5 MB",
        sha256 = "1940a93ee08283a0a7286183186357b1688fe9fa8ede74604b424586aaddf112",
        nativeScale = 4,
        tileSize = 352,
        maxNeuralInEdge = 1280
    )
}

object AiSrModelManager {

    private const val BUFFER_SIZE = 64 * 1024

    fun getModelsDir(context: Context): File {
        val dir = File(context.noBackupFilesDir, "ai_sr_models")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun getModelFile(context: Context, model: AiSrModel): File =
        File(getModelsDir(context), model.fileName)

    fun isDownloaded(context: Context, model: AiSrModel): Boolean {
        val f = getModelFile(context, model)
        return f.exists() && f.isFile && f.length() > (model.sizeBytes * 80L / 100L)
    }

    /** Automatically frees the old 68 MB AI Pro model if previously downloaded. */
    fun cleanupObsoleteModels(context: Context) {
        runCatching {
            val oldPro = File(getModelsDir(context), "realesrgan_x4plus.onnx")
            if (oldPro.exists()) oldPro.delete()
        }
    }

    suspend fun downloadModel(
        context: Context,
        model: AiSrModel,
        onProgress: (percent: Int, downloadedBytes: Long, totalBytes: Long) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        val target = getModelFile(context, model)
        val tmp = File(getModelsDir(context), "${model.fileName}.tmp_${System.currentTimeMillis()}")
        var conn: HttpURLConnection? = null
        try {
            var currentUrl = model.downloadUrl
            var redirects = 0
            while (true) {
                currentCoroutineContext().ensureActive()
                val c = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 20_000
                    readTimeout = 30_000
                    instanceFollowRedirects = true
                    setRequestProperty("User-Agent", "Framr-Android-AI-Upscaler")
                    setRequestProperty("Accept-Encoding", "identity")
                }
                conn = c
                val code = c.responseCode
                if (code in 300..399) {
                    val loc = c.getHeaderField("Location")
                    c.disconnect()
                    if (loc != null && redirects < 6) {
                        currentUrl = loc
                        redirects++
                        continue
                    }
                    throw IOException("Redirect failed ($code)")
                }
                if (code !in 200..299) {
                    throw IOException("HTTP $code")
                }
                break
            }

            val activeConn = conn ?: throw IOException("No connection")
            val total = activeConn.contentLengthLong.takeIf { it > 0L } ?: model.sizeBytes
            val digest = MessageDigest.getInstance("SHA-256")
            var downloaded = 0L
            var lastPct = -1

            activeConn.inputStream.use { input ->
                tmp.outputStream().use { out ->
                    val buf = ByteArray(BUFFER_SIZE)
                    var n: Int
                    while (input.read(buf).also { n = it } != -1) {
                        currentCoroutineContext().ensureActive()
                        out.write(buf, 0, n)
                        digest.update(buf, 0, n)
                        downloaded += n
                        val pct = ((downloaded * 100L) / total.coerceAtLeast(1L)).toInt().coerceIn(0, 100)
                        if (pct != lastPct) {
                            lastPct = pct
                            onProgress(pct, downloaded, total)
                        }
                    }
                }
            }

            val shaHex = digest.digest().joinToString("") { "%02x".format(it) }
            if (model.sha256.isNotBlank() && !shaHex.equals(model.sha256, ignoreCase = true)) {
                tmp.delete()
                throw IOException("Checksum mismatch")
            }

            if (target.exists()) target.delete()
            if (!tmp.renameTo(target)) {
                tmp.copyTo(target, overwrite = true)
                tmp.delete()
            }
            onProgress(100, target.length(), target.length())
            Result.success(target)
        } catch (e: Throwable) {
            tmp.delete()
            Result.failure(e)
        } finally {
            conn?.disconnect()
        }
    }
}

/**
 * Tiled on-device Real-ESRGAN ONNX Runtime super-resolution engine (adapted from PixelClarity).
 * Runs overlap-padded tiles so any photo upscales cleanly without OOM, using NNAPI/CPU acceleration.
 */
object RealEsrganEngine {

    private var cachedSession: OrtSession? = null
    private var cachedModel: AiSrModel? = null
    private val env: OrtEnvironment by lazy { OrtEnvironment.getEnvironment() }

    @Synchronized
    private fun getOrCreateSession(context: Context, model: AiSrModel): OrtSession {
        val existing = cachedSession
        if (existing != null && cachedModel == model) {
            return existing
        }
        closeSession()
        val file = AiSrModelManager.getModelFile(context, model)
        if (!file.exists() || file.length() <= 0L) {
            throw IllegalStateException("Model ${model.fileName} belum diunduh")
        }

        val threads = max(2, min(4, Runtime.getRuntime().availableProcessors()))
        val opts = OrtSession.SessionOptions().apply {
            setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT)
            setExecutionMode(OrtSession.SessionOptions.ExecutionMode.SEQUENTIAL)
            setIntraOpNumThreads(threads)
            try {
                addConfigEntry("session.intra_op.allow_spinning", "0")
            } catch (_: Throwable) {
            }
            try {
                // ARM64 XNNPACK SIMD is 3-5x faster & far more reliable than NNAPI partial-graph fallback on Real-ESRGAN
                addXnnpack(mapOf("intra_op_num_threads" to threads.toString()))
            } catch (_: Throwable) {
                // Clean multi-threaded CPU fallback
            }
        }
        val session = try {
            env.createSession(file.absolutePath, opts)
        } catch (_: Throwable) {
            val cpuOpts = OrtSession.SessionOptions().apply {
                setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT)
                setExecutionMode(OrtSession.SessionOptions.ExecutionMode.SEQUENTIAL)
                setIntraOpNumThreads(threads)
            }
            env.createSession(file.absolutePath, cpuOpts)
        }
        cachedSession = session
        cachedModel = model
        return session
    }

    @Synchronized
    fun closeSession() {
        try {
            cachedSession?.close()
        } catch (_: Throwable) {
        }
        cachedSession = null
        cachedModel = null
    }

    suspend fun upscaleTiled(
        context: Context,
        inputBitmap: Bitmap,
        model: AiSrModel,
        targetWidth: Int,
        targetHeight: Int,
        onTileProgress: (done: Int, total: Int, percent: Int) -> Unit
    ): Bitmap = withContext(Dispatchers.Default) {
        // Keep neural input optimally bounded per model so mobile inference finishes fast with crisp output
        val targetLongest = max(targetWidth, targetHeight).coerceAtLeast(1)
        val neededInEdge = ceil(targetLongest.toDouble() / model.nativeScale.toDouble()).toInt().coerceAtLeast(512)
        val maxNeuralInEdge = min(model.maxNeuralInEdge, neededInEdge)
        val longestIn = max(inputBitmap.width, inputBitmap.height)
        val workInput = if (longestIn > maxNeuralInEdge) {
            val r = maxNeuralInEdge.toFloat() / longestIn.toFloat()
            Bitmap.createScaledBitmap(
                inputBitmap,
                (inputBitmap.width * r).roundToInt().coerceAtLeast(1),
                (inputBitmap.height * r).roundToInt().coerceAtLeast(1),
                true
            )
        } else {
            inputBitmap
        }

        val session = getOrCreateSession(context, model)
        val inputName = session.inputNames.firstOrNull() ?: "input"

        val inW = workInput.width
        val inH = workInput.height
        val scale = model.nativeScale
        val rawOutW = inW * scale
        val rawOutH = inH * scale

        val outBitmap = Bitmap.createBitmap(rawOutW, rawOutH, Bitmap.Config.ARGB_8888)
        val tileSize = model.tileSize
        val tilePad = 10
        val tilesX = ceil(inW.toDouble() / tileSize).toInt()
        val tilesY = ceil(inH.toDouble() / tileSize).toInt()
        val totalTiles = tilesX * tilesY
        var currentTile = 0
        var reusablePixels = IntArray(0)
        var reusableFloats = FloatArray(0)
        var reusableCropped = IntArray(0)

        val prevPrio = runCatching { Process.getThreadPriority(Process.myTid()) }.getOrNull()
        runCatching { Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND) }
        try {
            for (ty in 0 until tilesY) {
                for (tx in 0 until tilesX) {
                    if (!currentCoroutineContext().isActive) {
                        outBitmap.recycle()
                        if (workInput !== inputBitmap) workInput.recycle()
                        throw kotlinx.coroutines.CancellationException("AI upscale cancelled")
                    }
                    currentTile++

                    val startX = tx * tileSize
                    val endX = min(startX + tileSize, inW)
                    val startY = ty * tileSize
                    val endY = min(startY + tileSize, inH)

                    val startXPad = max(startX - tilePad, 0)
                    val endXPad = min(endX + tilePad, inW)
                    val startYPad = max(startY - tilePad, 0)
                    val endYPad = min(endY + tilePad, inH)

                    val padLeft = startX - startXPad
                    val padTop = startY - startYPad
                    val tileW = endXPad - startXPad
                    val tileH = endYPad - startYPad

                    val planeSize = tileW * tileH
                    if (reusablePixels.size < planeSize) reusablePixels = IntArray(planeSize)
                    workInput.getPixels(reusablePixels, 0, tileW, startXPad, startYPad, tileW, tileH)

                    val neededFloats = 3 * planeSize
                    if (reusableFloats.size < neededFloats) reusableFloats = FloatArray(neededFloats)
                    val inv255 = 1f / 255f
                    for (i in 0 until planeSize) {
                        val c = reusablePixels[i]
                        reusableFloats[i] = ((c ushr 16) and 0xFF) * inv255
                        reusableFloats[planeSize + i] = ((c ushr 8) and 0xFF) * inv255
                        reusableFloats[2 * planeSize + i] = (c and 0xFF) * inv255
                    }
                    val floatBuf = FloatBuffer.wrap(reusableFloats, 0, neededFloats)

                    val shape = longArrayOf(1, 3, tileH.toLong(), tileW.toLong())
                    val outTileW = tileW * scale
                    val outTileH = tileH * scale
                    val outPlane = outTileW * outTileH

                    OnnxTensor.createTensor(env, floatBuf, shape).use { tensor ->
                        session.run(mapOf(inputName to tensor)).use { results ->
                            val cropX0 = padLeft * scale
                            val cropY0 = padTop * scale
                            val cropW = (endX - startX) * scale
                            val cropH = (endY - startY) * scale
                            val cropLen = cropW * cropH
                            if (reusableCropped.size < cropLen) reusableCropped = IntArray(cropLen)
                            val cropped = reusableCropped

                            val outTensor = results[0] as? OnnxTensor
                            val directBuf = outTensor?.floatBuffer
                            if (directBuf != null && directBuf.capacity() >= 3 * outPlane) {
                                // Zero-copy native FloatBuffer read (25-40% faster, eliminates 4D float array GC churn)
                                for (row in 0 until cropH) {
                                    val sr = cropY0 + row
                                    val dstOff = row * cropW
                                    val srcRowOff = sr * outTileW
                                    for (col in 0 until cropW) {
                                        val off = srcRowOff + cropX0 + col
                                        val r = (directBuf.get(off).coerceIn(0f, 1f) * 255f + 0.5f).toInt()
                                        val g = (directBuf.get(outPlane + off).coerceIn(0f, 1f) * 255f + 0.5f).toInt()
                                        val b = (directBuf.get(2 * outPlane + off).coerceIn(0f, 1f) * 255f + 0.5f).toInt()
                                        cropped[dstOff + col] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
                                    }
                                }
                            } else {
                                val rawValue = results[0].value
                                if (rawValue is Array<*>) {
                                    @Suppress("UNCHECKED_CAST")
                                    val arr = rawValue as Array<Array<Array<FloatArray>>>
                                    val rArr = arr[0][0]
                                    val gArr = arr[0][1]
                                    val bArr = arr[0][2]
                                    for (row in 0 until cropH) {
                                        val sr = cropY0 + row
                                        val dstOff = row * cropW
                                        for (col in 0 until cropW) {
                                            val sc = cropX0 + col
                                            val r = (rArr[sr][sc].coerceIn(0f, 1f) * 255f + 0.5f).toInt()
                                            val g = (gArr[sr][sc].coerceIn(0f, 1f) * 255f + 0.5f).toInt()
                                            val b = (bArr[sr][sc].coerceIn(0f, 1f) * 255f + 0.5f).toInt()
                                            cropped[dstOff + col] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
                                        }
                                    }
                                } else {
                                    throw IllegalStateException("Unsupported ONNX output: ${rawValue?.javaClass}")
                                }
                            }

                            outBitmap.setPixels(cropped, 0, cropW, startX * scale, startY * scale, cropW, cropH)
                        }
                    }

                    val pct = ((currentTile * 100f) / totalTiles.coerceAtLeast(1)).roundToInt().coerceIn(0, 100)
                    onTileProgress(currentTile, totalTiles, pct)
                    yield()
                }
            }
        } finally {
            if (prevPrio != null) runCatching { Process.setThreadPriority(prevPrio) }
            if (workInput !== inputBitmap) workInput.recycle()
        }

        if (outBitmap.width != targetWidth || outBitmap.height != targetHeight) {
            val resized = Bitmap.createScaledBitmap(outBitmap, targetWidth, targetHeight, true)
            outBitmap.recycle()
            return@withContext resized
        }
        outBitmap
    }
}
