package com.app.framr.data

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat

/**
 * Dedicated Foreground Service (`dataSync`) + bounded `PARTIAL_WAKE_LOCK` for HD Super-Resolution.
 * Keeps the process in Android's foreground CPU scheduling group even when the user switches apps
 * or turns off the screen, preventing OS background cgroup throttling / App Freezer slowdowns.
 * Always releases the WakeLock and stops itself immediately upon completion, cancellation, or error.
 */
class HdUpscaleForegroundService : Service() {

    private var wakeLock: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            releaseWakeLock()
            runCatching { ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE) }
            stopSelf()
            return START_NOT_STICKY
        }

        val status = intent?.getStringExtra(EXTRA_STATUS).orEmpty()
        val isEnglish = intent?.getBooleanExtra(EXTRA_IS_ENGLISH, false) ?: false
        val customTitle = intent?.getStringExtra(EXTRA_TITLE)
        val initialPercent = intent?.getIntExtra(EXTRA_PERCENT, 0) ?: 0

        val notif = HdNotificationHelper.buildProgressNotification(
            context = this,
            percent = initialPercent,
            status = status,
            previewThumb = null,
            isEnglish = isEnglish,
            ongoing = true,
            customTitle = customTitle
        )

        val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
        } else {
            0
        }

        val started = runCatching {
            ServiceCompat.startForeground(
                this,
                HdNotificationHelper.NOTIF_ID_PROGRESS,
                notif,
                fgsType
            )
            true
        }.getOrDefault(false)

        if (!started) {
            releaseWakeLock()
            stopSelf()
            return START_NOT_STICKY
        }

        acquireWakeLock()
        return START_NOT_STICKY
    }

    override fun onTimeout(startId: Int, fgsType: Int) {
        // Android 15+ (API 35) safety: cleanly tear down before OS enforces dataSync FGS timeout.
        releaseWakeLock()
        runCatching { ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE) }
        stopSelf()
    }

    override fun onDestroy() {
        releaseWakeLock()
        super.onDestroy()
    }

    private fun acquireWakeLock() {
        runCatching {
            val current = wakeLock
            if (current != null && current.isHeld) return
            val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
            val wl = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, WAKE_LOCK_TAG).apply {
                setReferenceCounted(false)
                // Hard 15-minute safety ceiling so WakeLock can never leak battery.
                acquire(15L * 60L * 1000L)
            }
            wakeLock = wl
        }
    }

    private fun releaseWakeLock() {
        runCatching {
            wakeLock?.let { wl ->
                if (wl.isHeld) wl.release()
            }
            wakeLock = null
        }
    }

    companion object {
        private const val ACTION_START = "com.app.framr.action.HD_FGS_START"
        private const val ACTION_STOP = "com.app.framr.action.HD_FGS_STOP"
        private const val EXTRA_STATUS = "extra_status"
        private const val EXTRA_IS_ENGLISH = "extra_is_english"
        private const val EXTRA_TITLE = "extra_title"
        private const val EXTRA_PERCENT = "extra_percent"
        private const val WAKE_LOCK_TAG = "Framr:HdUpscaleWakeLock"

        fun start(
            context: Context,
            status: String,
            isEnglish: Boolean,
            customTitle: String? = null,
            percent: Int = 0
        ) {
            val appCtx = context.applicationContext
            val intent = Intent(appCtx, HdUpscaleForegroundService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_STATUS, status)
                putExtra(EXTRA_IS_ENGLISH, isEnglish)
                if (!customTitle.isNullOrBlank()) putExtra(EXTRA_TITLE, customTitle)
                putExtra(EXTRA_PERCENT, percent)
            }
            runCatching {
                ContextCompat.startForegroundService(appCtx, intent)
            }
        }

        fun stop(context: Context) {
            val appCtx = context.applicationContext
            runCatching {
                appCtx.stopService(Intent(appCtx, HdUpscaleForegroundService::class.java))
            }
        }
    }
}
