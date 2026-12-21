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

data class AiModelDownloadState(
    val isDownloading: Boolean = false,
    val modelId: String = "",
    val modelLabel: String = "",
    val percent: Int = 0,
    val failed: Boolean = false,
    val completedVersion: Long = 0L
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

    private val _modelDownloadState = MutableStateFlow(AiModelDownloadState())
    val modelDownloadState: StateFlow<AiModelDownloadState> = _modelDownloadState.asStateFlow()

    @Volatile
    private var activeModelJob: Job? = null

    @Volatile
    private var isAppInForeground: Boolean = true

    @Volatile
    private var activeThumb: Bitmap? = null

    @Volatile
    private var activeIsEnglish: Boolean = false

    fun onAppForegroundChanged(context: Context, inForeground: Boolean) {
        val appCtx = context.applicationContext
        isAppInForeground = inForeground
        if (inForeground) {
            // User is actively inside Framr: hide background progress notification & release FGS cleanly
            // while keeping any running HD upscale or AI download coroutine alive in appScope!
            HdUpscaleForegroundService.stop(appCtx)
            HdNotificationHelper.cancelProgress(appCtx)
        } else {
            // User left Framr: if HD upscale or AI model download is active, promote to ForegroundService + show progress notification!
            val hd = _state.value
            val dl = _modelDownloadState.value
            when {
                hd.status == HdTaskStatus.RUNNING -> {
                    val statusMsg = hd.statusText.ifBlank {
                        if (activeIsEnglish) "Enhancing HD…" else "Meningkatkan HD…"
                    }
                    HdUpscaleForegroundService.start(
                        context = appCtx,
                        status = statusMsg,
                        isEnglish = activeIsEnglish,
                        percent = hd.percent
                    )
                    HdNotificationHelper.showProgress(
                        context = appCtx,
                        percent = hd.percent,
                        status = statusMsg,
                        previewThumb = activeThumb,
                        isEnglish = activeIsEnglish,
                        force = true
                    )
                }
                dl.isDownloading -> {
                    val dlTitle = if (activeIsEnglish) "Framr · Downloading AI Model" else "Framr · Mengunduh Model AI"
                    val dlStatus = if (activeIsEnglish) "Downloading ${dl.modelLabel}…" else "Mengunduh ${dl.modelLabel}…"
                    HdUpscaleForegroundService.start(
                        context = appCtx,
                        status = dlStatus,
                        isEnglish = activeIsEnglish,
                        customTitle = dlTitle,
                        percent = dl.percent
                    )
                    HdNotificationHelper.showProgress(
                        context = appCtx,
                        percent = dl.percent,
                        status = dlStatus,
                        previewThumb = null,
                        isEnglish = activeIsEnglish,
                        force = true,
                        customTitle = dlTitle
                    )
                }
            }
        }
    }

    fun startModelDownload(
        context: Context,
        model: AiSrModel,
        isEnglish: Boolean
    ) {
        if (_modelDownloadState.value.isDownloading) return
        val appCtx = context.applicationContext
        activeIsEnglish = isEnglish
        val label = if (isEnglish) model.sizeLabel else model.sizeLabel
        val displayLabel = "Real-ESRGAN ($label)"
        _modelDownloadState.value = AiModelDownloadState(
            isDownloading = true,
            modelId = model.name,
            modelLabel = displayLabel,
            percent = 0,
            failed = false,
            completedVersion = _modelDownloadState.value.completedVersion
        )
        val dlTitle = if (isEnglish) "Framr · Downloading AI Model" else "Framr · Mengunduh Model AI"
        val dlStatus = if (isEnglish) "Downloading $displayLabel…" else "Mengunduh $displayLabel…"
        if (!isAppInForeground) {
            HdUpscaleForegroundService.start(appCtx, dlStatus, isEnglish, customTitle = dlTitle, percent = 0)
            HdNotificationHelper.showProgress(appCtx, 0, dlStatus, isEnglish = isEnglish, force = true, customTitle = dlTitle)
        }
        activeModelJob = appScope.launch {
            try {
                val res = AiSrModelManager.downloadModel(appCtx, model) { pct, _, _ ->
                    val cur = _modelDownloadState.value
                    if (cur.isDownloading) {
                        _modelDownloadState.value = cur.copy(percent = pct)
                        if (!isAppInForeground) {
                            HdNotificationHelper.showProgress(
                                context = appCtx,
                                percent = pct,
                                status = dlStatus,
                                isEnglish = isEnglish,
                                customTitle = dlTitle
                            )
                        }
                    }
                }
                if (res.isSuccess) {
                    _modelDownloadState.value = AiModelDownloadState(
                        isDownloading = false,
                        modelId = model.name,
                        modelLabel = displayLabel,
                        percent = 100,
                        failed = false,
                        completedVersion = System.currentTimeMillis()
                    )
                    if (!isAppInForeground) {
                        HdNotificationHelper.showModelDownloadComplete(appCtx, displayLabel, isEnglish)
                    } else {
                        HdNotificationHelper.cancelProgress(appCtx)
                    }
                } else {
                    _modelDownloadState.value = _modelDownloadState.value.copy(
                        isDownloading = false,
                        failed = true
                    )
                    HdNotificationHelper.cancelProgress(appCtx)
                }
            } catch (_: Throwable) {
                _modelDownloadState.value = _modelDownloadState.value.copy(
                    isDownloading = false,
                    failed = true
                )
                HdNotificationHelper.cancelProgress(appCtx)
            } finally {
                if (_state.value.status != HdTaskStatus.RUNNING) {
                    HdUpscaleForegroundService.stop(appCtx)
                }
            }
        }
    }

    fun clearModelDownloadError() {
        val cur = _modelDownloadState.value
        if (cur.failed) {
            _modelDownloadState.value = cur.copy(failed = false)
        }
    }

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

        activeThumb = previewThumb
        activeIsEnglish = isEnglish
        // Only show progress notification / start ForegroundService when user leaves the app
        if (!isAppInForeground) {
            HdUpscaleForegroundService.start(appCtx, initialText, isEnglish, percent = 0)
            HdNotificationHelper.showProgress(
                context = appCtx,
                percent = 0,
                status = initialText,
                previewThumb = previewThumb,
                isEnglish = isEnglish,
                force = true
            )
        }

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
                                if (!isAppInForeground) {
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
                if (!isAppInForeground) {
                    HdNotificationHelper.showComplete(
                        context = appCtx,
                        scaleLabel = scale.label,
                        outputWidth = computed.outputWidth,
                        outputHeight = computed.outputHeight,
                        previewThumb = computed.enhancedPreview,
                        isEnglish = isEnglish
                    )
                } else {
                    HdNotificationHelper.cancelProgress(appCtx)
                }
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
                    activeThumb = null
                    if (!_modelDownloadState.value.isDownloading) {
                        HdUpscaleForegroundService.stop(appCtx)
                    }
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
