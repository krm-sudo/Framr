package com.app.framr.data

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Process
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicLong

enum class HdTaskStatus {
    IDLE,
    RUNNING,
    COMPLETED,
    CANCELLED,
    INTERRUPTED,
    FAILED
}

data class HdTaskState(
    val status: HdTaskStatus = HdTaskStatus.IDLE,
    val itemUri: String = "",
    val itemName: String = "",
    val engineLabel: String = "",
    val scaleLabel: String = "",
    val formatLabel: String = "",
    val percent: Int = 0,
    val statusText: String = "",
    val outputWidth: Int = 0,
    val outputHeight: Int = 0,
    val outputBytes: Long = 0L,
    val updatedAtMs: Long = 0L,
    val isSaved: Boolean = false,
    val result: HdUpscaleResult? = null,
    val sourceItem: MediaItem? = null
)

/**
 * App-scoped HD Super-Resolution task manager.
 * - Survives leaving HdUpscaleOverlay so HD processing can finish cleanly in background.
 * - Supports instant cancellation from HdUpscaleOverlay or SettingsScreen.
 * - Persists latest job status so SettingsScreen ("Manajemen Proses HD") shows whether a job
 *   is running, completed, cancelled, or was interrupted when Android killed the app.
 */
object HdTaskManager {

    private const val PREFS_NAME = "framr_hd_task_state"
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val _state = MutableStateFlow(HdTaskState())
    val state: StateFlow<HdTaskState> = _state.asStateFlow()

    private val runSeq = AtomicLong(0L)

    @Volatile
    private var activeRunId: Long = 0L

    @Volatile
    private var activeJob: Job? = null

    fun initOnAppStart(context: Context) {
        val appCtx = context.applicationContext
        // Clear any stale progress notification, foreground service & obsolete 68 MB AI Pro model if present
        HdUpscaleForegroundService.stop(appCtx)
        HdNotificationHelper.cancelProgress(appCtx)
        AiSrModelManager.cleanupObsoleteModels(appCtx)

        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val rawStatus = prefs.getString("status", HdTaskStatus.IDLE.name) ?: HdTaskStatus.IDLE.name
        var parsed = runCatching { HdTaskStatus.valueOf(rawStatus) }.getOrDefault(HdTaskStatus.IDLE)
        val itemUri = prefs.getString("itemUri", "") ?: ""
        val itemName = prefs.getString("itemName", "") ?: ""
        val engineLabel = prefs.getString("engineLabel", "") ?: ""
        val scaleLabel = prefs.getString("scaleLabel", "") ?: ""
        val formatLabel = prefs.getString("formatLabel", "") ?: ""
        val percent = prefs.getInt("percent", 0)
        var statusText = prefs.getString("statusText", "") ?: ""
        val outputWidth = prefs.getInt("outputWidth", 0)
        val outputHeight = prefs.getInt("outputHeight", 0)
        val outputBytes = prefs.getLong("outputBytes", 0L)
        val updatedAtMs = prefs.getLong("updatedAtMs", 0L)
        val isSaved = prefs.getBoolean("isSaved", false)

        if (parsed == HdTaskStatus.RUNNING) {
            // Process was killed by OS while running in background
            parsed = HdTaskStatus.INTERRUPTED
            statusText = "Terhenti di $percent% saat aplikasi ditutup sistem"
            prefs.edit()
                .putString("status", parsed.name)
                .putString("statusText", statusText)
                .putLong("updatedAtMs", System.currentTimeMillis())
                .apply()
        }

        _state.value = HdTaskState(
            status = parsed,
            itemUri = itemUri,
            itemName = itemName,
            engineLabel = engineLabel,
            scaleLabel = scaleLabel,
            formatLabel = formatLabel,
            percent = percent,
            statusText = statusText,
            outputWidth = outputWidth,
            outputHeight = outputHeight,
            outputBytes = outputBytes,
            updatedAtMs = updatedAtMs,
            isSaved = isSaved
        )
    }

    private fun persist(context: Context, st: HdTaskState) {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString("status", st.status.name)
            .putString("itemUri", st.itemUri)
            .putString("itemName", st.itemName)
            .putString("engineLabel", st.engineLabel)
            .putString("scaleLabel", st.scaleLabel)
            .putString("formatLabel", st.formatLabel)
            .putInt("percent", st.percent)
            .putString("statusText", st.statusText)
            .putInt("outputWidth", st.outputWidth)
            .putInt("outputHeight", st.outputHeight)
            .putLong("outputBytes", st.outputBytes)
            .putLong("updatedAtMs", st.updatedAtMs)
            .putBoolean("isSaved", st.isSaved)
            .apply()
    }

    fun startTask(
        context: Context,
        item: MediaItem,
        scale: HdScale,
        preset: HdPreset,
        format: HdOutputFormat,
        engineMode: HdEngineMode,
        previewThumb: Bitmap?,
        isEnglish: Boolean,
        onCompleted: ((HdUpscaleResult) -> Unit)? = null,
        onFailed: (() -> Unit)? = null
    ) {
        val appCtx = context.applicationContext
        val previousJob = activeJob
        val myRunId = runSeq.incrementAndGet()
        activeRunId = myRunId
        previousJob?.cancel()
        activeJob = null

        val engineLabel = if (isEnglish) engineMode.labelEn else engineMode.labelId
        val initialText = if (engineMode.aiModel != null) {
            if (isEnglish) "Starting Real-ESRGAN AI…" else "Memulai AI Real-ESRGAN…"
        } else {
            if (isEnglish) "Enhancing HD…" else "Meningkatkan HD…"
        }

        val startState = HdTaskState(
            status = HdTaskStatus.RUNNING,
            itemUri = item.uri.toString(),
            itemName = item.displayName.ifBlank { "Foto" },
            engineLabel = engineLabel,
            scaleLabel = scale.label,
            formatLabel = format.label,
            percent = 0,
            statusText = initialText,
            updatedAtMs = System.currentTimeMillis(),
            isSaved = false,
            result = null,
            sourceItem = item
        )
        _state.value = startState
        persist(appCtx, startState)

        // Elevate process to foreground dataSync service + bounded PARTIAL_WAKE_LOCK
        // so Android keeps full performance CPU cores even when user switches apps or locks screen.
        HdUpscaleForegroundService.start(appCtx, initialText, isEnglish)
        HdNotificationHelper.showProgress(
            context = appCtx,
            percent = 0,
            status = initialText,
            previewThumb = previewThumb,
            isEnglish = isEnglish,
            force = true
        )

        activeJob = appScope.launch {
            val prevPriority = runCatching { Process.getThreadPriority(Process.myTid()) }.getOrNull()
            runCatching { Process.setThreadPriority(Process.THREAD_PRIORITY_DEFAULT) }
            try {
                // Wait for any cancelled native ONNX tile from a previous run to exit cleanly
                // so the shared OrtSession never contends and old cancellation never races this run.
                if (previousJob != null) {
                    runCatching { previousJob.join() }
                }
                if (activeRunId != myRunId) return@launch

                val targetCeiling = java.util.concurrent.atomic.AtomicInteger(12)
                val lastRealPct = java.util.concurrent.atomic.AtomicInteger(0)
                val lastEmitMs = java.util.concurrent.atomic.AtomicLong(System.currentTimeMillis())
                val smoothTicker = launch {
                    var displayed = 0
                    while (activeRunId == myRunId && _state.value.status == HdTaskStatus.RUNNING) {
                        kotlinx.coroutines.delay(140L)
                        val real = lastRealPct.get()
                        val ceiling = targetCeiling.get().coerceIn(real, 99)
                        val nextVal = when {
                            displayed < real -> (displayed + ((real - displayed + 2) / 3).coerceAtLeast(1)).coerceAtMost(99)
                            displayed < ceiling -> (displayed + 1).coerceAtMost(ceiling)
                            else -> displayed
                        }.coerceIn(displayed, 99)
                        if (nextVal > displayed) {
                            displayed = nextVal
                            val cur = _state.value
                            if (cur.status == HdTaskStatus.RUNNING && nextVal > cur.percent) {
                                val updated = cur.copy(
                                    percent = nextVal,
                                    statusText = "",
                                    updatedAtMs = System.currentTimeMillis()
                                )
                                _state.value = updated
                                HdNotificationHelper.showProgress(
                                    context = appCtx,
                                    percent = nextVal,
                                    status = "",
                                    previewThumb = previewThumb,
                                    isEnglish = isEnglish
                                )
                            }
                        }
                    }
                }
                val computed = try {
                    HdUpscaler.process(
                        context = appCtx,
                        item = item,
                        scale = scale,
                        preset = preset,
                        format = format,
                        engineMode = engineMode,
                        onProgress = { pct, _ ->
                            if (activeRunId != myRunId) return@process
                            val clamped = pct.coerceIn(0, 99)
                            val prevReal = lastRealPct.get()
                            if (clamped > prevReal) {
                                val stepDelta = (clamped - prevReal).coerceAtLeast(8)
                                lastRealPct.set(clamped)
                                targetCeiling.set((clamped + stepDelta).coerceAtMost(98))
                                lastEmitMs.set(System.currentTimeMillis())
                            }
                        }
                    )
                } finally {
                    smoothTicker.cancel()
                }
                if (activeRunId != myRunId) return@launch
                if (computed == null) {
                    throw IllegalStateException("HD upscale returned null")
                }
                val doneState = _state.value.copy(
                    status = HdTaskStatus.COMPLETED,
                    percent = 100,
                    statusText = if (isEnglish) "Ready to save" else "Selesai, siap disimpan",
                    outputWidth = computed.outputWidth,
                    outputHeight = computed.outputHeight,
                    outputBytes = computed.outputBytes,
                    updatedAtMs = System.currentTimeMillis(),
                    result = computed
                )
                _state.value = doneState
                persist(appCtx, doneState)
                HdNotificationHelper.showComplete(
                    context = appCtx,
                    scaleLabel = scale.label,
                    outputWidth = computed.outputWidth,
                    outputHeight = computed.outputHeight,
                    previewThumb = computed.enhancedPreview,
                    isEnglish = isEnglish
                )
                onCompleted?.invoke(computed)
            } catch (c: CancellationException) {
                // CRITICAL GUARD: Only update state/notification if THIS run is still the active run!
                // Prevents a delayed cancelled native ONNX tile from killing a newly started HD job.
                if (activeRunId == myRunId) {
                    HdNotificationHelper.cancelProgress(appCtx)
                    val cancelledState = _state.value.copy(
                        status = HdTaskStatus.CANCELLED,
                        statusText = if (isEnglish) "Cancelled by user" else "Dibatalkan oleh pengguna",
                        updatedAtMs = System.currentTimeMillis(),
                        result = null
                    )
                    _state.value = cancelledState
                    persist(appCtx, cancelledState)
                }
                throw c
            } catch (_: Throwable) {
                if (activeRunId == myRunId) {
                    HdNotificationHelper.cancelProgress(appCtx)
                    val failedState = _state.value.copy(
                        status = HdTaskStatus.FAILED,
                        statusText = if (isEnglish) "Processing failed" else "Proses gagal",
                        updatedAtMs = System.currentTimeMillis(),
                        result = null
                    )
                    _state.value = failedState
                    persist(appCtx, failedState)
                    onFailed?.invoke()
                }
            } finally {
                if (prevPriority != null) {
                    runCatching { Process.setThreadPriority(prevPriority) }
                }
                if (activeRunId == myRunId) {
                    HdUpscaleForegroundService.stop(appCtx)
                }
            }
        }
    }

    fun cancelTask(context: Context, isEnglish: Boolean = false) {
        val appCtx = context.applicationContext
        // Bump activeRunId first so the cancelling coroutine cannot emit stale progress/state
        activeRunId = runSeq.incrementAndGet()
        activeJob?.cancel()
        // Keep activeJob referenced until next startTask() joins it cleanly so native ONNX tiles never overlap
        HdUpscaleForegroundService.stop(appCtx)
        HdNotificationHelper.cancelProgress(appCtx)
        val cur = _state.value
        if (cur.status == HdTaskStatus.RUNNING) {
            val cancelled = cur.copy(
                status = HdTaskStatus.CANCELLED,
                statusText = if (isEnglish) "Cancelled by user" else "Dibatalkan oleh pengguna",
                updatedAtMs = System.currentTimeMillis(),
                result = null
            )
            _state.value = cancelled
            persist(appCtx, cancelled)
        }
    }

    fun markSaved(context: Context, isEnglish: Boolean = false) {
        val appCtx = context.applicationContext
        val cur = _state.value
        if (cur.status == HdTaskStatus.COMPLETED) {
            val saved = cur.copy(
                isSaved = true,
                statusText = if (isEnglish) "Saved to Pictures/Framr HD" else "Tersimpan di Pictures/Framr HD",
                updatedAtMs = System.currentTimeMillis()
            )
            _state.value = saved
            persist(appCtx, saved)
        }
    }

    suspend fun saveCompletedToGallery(context: Context, isEnglish: Boolean = false): Uri? {
        val cur = _state.value
        val item = cur.sourceItem ?: return null
        val res = cur.result ?: return null
        val savedUri = HdUpscaler.saveToGallery(context.applicationContext, item, res)
        if (savedUri != null) {
            markSaved(context, isEnglish)
        }
        return savedUri
    }

    fun clearHistory(context: Context) {
        val appCtx = context.applicationContext
        if (_state.value.status == HdTaskStatus.RUNNING) return
        HdNotificationHelper.cancelProgress(appCtx)
        val empty = HdTaskState()
        _state.value = empty
        persist(appCtx, empty)
    }
}
