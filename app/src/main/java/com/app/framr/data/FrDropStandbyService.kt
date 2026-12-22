package com.app.framr.data

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.bluetooth.BluetoothAdapter
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.location.LocationManager
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.app.framr.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * On-demand Foreground Service for FrDrop Standby Mode:
 * - Only runs while Mode Standby is ON.
 * - Fixed 10-minute idle auto-off timer (resets on any incoming prompt / transfer activity).
 * - Watches Bluetooth, Wi-Fi, and Location in real time via BroadcastReceiver; automatically
 *   turns Mode Standby OFF if any required radio/location is switched off.
 * - Shows ephemeral Dynamic Island overlay (when permitted) OR interactive heads-up notification
 *   (Tolak / Terima) when a transfer arrives while the user is outside Framr.
 */
class FrDropStandbyService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val idleHandler = Handler(Looper.getMainLooper())
    private var stateJob: Job? = null
    private var receiverRegistered = false
    private var lastHandledPhase: NearbyTransferPhase = NearbyTransferPhase.IDLE
    private var lastHandledPromptId: String? = null

    private var autoResumeRunnable: Runnable? = null

    private val idleTimeoutRunnable = Runnable {
        disableStandbyAndStop(reason = "timeout")
    }

    private fun scheduleAutoResumeReceiving(delayMs: Long) {
        autoResumeRunnable?.let { idleHandler.removeCallbacks(it) }
        val r = Runnable {
            autoResumeRunnable = null
            if (!isRunning) return@Runnable
            if (!FramrNearbyEngine.checkReadiness(this).isReady) return@Runnable
            val cur = FramrNearbyEngine.state.value
            val isTerminal = cur.phase == NearbyTransferPhase.COMPLETED ||
                cur.phase == NearbyTransferPhase.REJECTED ||
                cur.phase == NearbyTransferPhase.ERROR ||
                cur.phase == NearbyTransferPhase.IDLE
            if (isTerminal && cur.incomingPrompt == null) {
                FramrNearbyEngine.stopAll(this)
                FramrNearbyEngine.startReceiving(this) {}
            }
        }
        autoResumeRunnable = r
        idleHandler.postDelayed(r, delayMs)
    }

    private val radioReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val ready = FramrNearbyEngine.checkReadiness(this@FrDropStandbyService).isReady
            if (!ready) {
                disableStandbyAndStop(reason = "radio_off")
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureChannels()
        registerRadioReceiver()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                disableStandbyAndStop(reason = "manual")
                return START_NOT_STICKY
            }
            ACTION_ACCEPT -> {
                resetIdleTimer()
                FramrNearbyEngine.acceptIncomingConnection(this)
                cancelIncomingNotification()
                return START_NOT_STICKY
            }
            ACTION_REJECT -> {
                resetIdleTimer()
                FramrNearbyEngine.rejectIncomingConnection(this)
                cancelIncomingNotification()
                FrDropOverlayManager.showTerminal(this, "Transfer ditolak", isSuccess = false)
                return START_NOT_STICKY
            }
        }

        intent?.getIntExtra(EXTRA_TIMEOUT_MINUTES, timeoutMinutes)?.let {
            timeoutMinutes = it.coerceIn(5, 15)
        }
        if (!FramrNearbyEngine.checkReadiness(this).isReady) {
            disableStandbyAndStop(reason = "not_ready")
            return START_NOT_STICKY
        }

        val notif = buildStandbyNotification()
        val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE
        } else {
            0
        }

        val started = runCatching {
            ServiceCompat.startForeground(this, NOTIF_ID_STANDBY, notif, fgsType)
            true
        }.getOrDefault(false)

        if (!started) {
            stopSelf()
            return START_NOT_STICKY
        }

        isRunning = true
        resetIdleTimer()

        val cur = FramrNearbyEngine.state.value
        val busy = cur.incomingPrompt != null ||
            cur.phase == NearbyTransferPhase.CONNECTING ||
            cur.phase == NearbyTransferPhase.WAITING_APPROVAL ||
            cur.phase == NearbyTransferPhase.TRANSFERRING
        if (!busy && cur.role != NearbyRole.RECEIVER) {
            FramrNearbyEngine.startReceiving(this) {}
        }

        observeNearbyState()
        return START_NOT_STICKY
    }

    private fun observeNearbyState() {
        if (stateJob != null) return
        stateJob = scope.launch {
            FramrNearbyEngine.state.collectLatest { st ->
                val prompt = st.incomingPrompt
                if (prompt != null) {
                    autoResumeRunnable?.let { idleHandler.removeCallbacks(it) }
                    autoResumeRunnable = null
                    resetIdleTimer()
                    if (prompt.endpointId != lastHandledPromptId) {
                        lastHandledPromptId = prompt.endpointId
                        if (!isAppInForeground) {
                            if (FrDropOverlayManager.canShowOverlay(this@FrDropStandbyService)) {
                                FrDropOverlayManager.showIncomingPrompt(this@FrDropStandbyService, prompt)
                            } else {
                                showIncomingNotification(prompt)
                            }
                        }
                    }
                    return@collectLatest
                } else {
                    lastHandledPromptId = null
                    cancelIncomingNotification()
                }

                when (st.phase) {
                    NearbyTransferPhase.CONNECTING,
                    NearbyTransferPhase.WAITING_APPROVAL,
                    NearbyTransferPhase.TRANSFERRING -> {
                        resetIdleTimer()
                        if (!isAppInForeground && FrDropOverlayManager.canShowOverlay(this@FrDropStandbyService)) {
                            FrDropOverlayManager.showProgress(this@FrDropStandbyService, st)
                        }
                    }
                    NearbyTransferPhase.COMPLETED -> {
                        if (lastHandledPhase != NearbyTransferPhase.COMPLETED) {
                            resetIdleTimer()
                            if (!isAppInForeground && FrDropOverlayManager.canShowOverlay(this@FrDropStandbyService)) {
                                FrDropOverlayManager.showTerminal(
                                    this@FrDropStandbyService,
                                    "Tersimpan di Galeri",
                                    isSuccess = true
                                )
                            }
                            if (st.role == NearbyRole.RECEIVER || st.role == NearbyRole.IDLE) {
                                scheduleAutoResumeReceiving(2050L)
                            }
                        }
                    }
                    NearbyTransferPhase.REJECTED -> {
                        if (lastHandledPhase != NearbyTransferPhase.REJECTED) {
                            if (!isAppInForeground && FrDropOverlayManager.canShowOverlay(this@FrDropStandbyService)) {
                                FrDropOverlayManager.showTerminal(
                                    this@FrDropStandbyService,
                                    "Transfer ditolak",
                                    isSuccess = false
                                )
                            }
                            if (st.role == NearbyRole.RECEIVER || st.role == NearbyRole.IDLE) {
                                scheduleAutoResumeReceiving(1500L)
                            }
                        }
                    }
                    NearbyTransferPhase.ERROR -> {
                        if (lastHandledPhase != NearbyTransferPhase.ERROR) {
                            if (!isAppInForeground && FrDropOverlayManager.canShowOverlay(this@FrDropStandbyService)) {
                                FrDropOverlayManager.showTerminal(
                                    this@FrDropStandbyService,
                                    "Transfer gagal",
                                    isSuccess = false
                                )
                            }
                            if (st.role == NearbyRole.RECEIVER || st.role == NearbyRole.IDLE) {
                                scheduleAutoResumeReceiving(1600L)
                            }
                        }
                    }
                    else -> Unit
                }
                lastHandledPhase = st.phase
            }
        }
    }

    private fun resetIdleTimer() {
        idleHandler.removeCallbacks(idleTimeoutRunnable)
        idleHandler.postDelayed(idleTimeoutRunnable, timeoutMinutes * 60_000L)
    }

    private fun disableStandbyAndStop(reason: String) {
        autoResumeRunnable?.let { idleHandler.removeCallbacks(it) }
        autoResumeRunnable = null
        idleHandler.removeCallbacks(idleTimeoutRunnable)
        cancelIncomingNotification()
        FrDropOverlayManager.dismiss(this)
        val cur = FramrNearbyEngine.state.value
        val busy = cur.phase == NearbyTransferPhase.TRANSFERRING
        if (!busy && cur.phase != NearbyTransferPhase.IDLE) {
            FramrNearbyEngine.stopAll(this)
        }
        val prefs = AppPreferences(applicationContext)
        CoroutineScope(Dispatchers.IO).launch {
            runCatching { prefs.setFrDropStandbyEnabled(false) }
        }
        isRunning = false
        runCatching { ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE) }
        stopSelf()
    }

    private fun registerRadioReceiver() {
        if (receiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
            addAction(WifiManager.WIFI_STATE_CHANGED_ACTION)
            addAction(LocationManager.PROVIDERS_CHANGED_ACTION)
        }
        runCatching {
            ContextCompat.registerReceiver(
                this,
                radioReceiver,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
            receiverRegistered = true
        }
    }

    private fun ensureChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val standby = NotificationChannel(
            CHANNEL_STANDBY,
            "FrDrop Standby",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Menjaga FrDrop siap menerima sementara (mati otomatis 10 menit)."
            setShowBadge(false)
        }
        val incoming = NotificationChannel(
            CHANNEL_INCOMING,
            "Permintaan FrDrop Masuk",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Notifikasi Tolak/Terima saat ada file FrDrop masuk di luar aplikasi."
        }
        nm.createNotificationChannel(standby)
        nm.createNotificationChannel(incoming)
    }

    private fun buildStandbyNotification(): Notification {
        val openPi = PendingIntent.getActivity(
            this,
            101,
            Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopPi = PendingIntent.getService(
            this,
            102,
            Intent(this, FrDropStandbyService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_STANDBY)
            .setSmallIcon(android.R.drawable.stat_sys_data_bluetooth)
            .setContentTitle("FrDrop Standby aktif")
            .setContentText("Mati otomatis dalam $timeoutMinutes menit jika tidak dipakai")
            .setOngoing(true)
            .setSilent(true)
            .setContentIntent(openPi)
            .addAction(0, "Matikan", stopPi)
            .build()
    }

    private fun showIncomingNotification(prompt: IncomingConnectionPrompt) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val acceptPi = PendingIntent.getService(
            this,
            201,
            Intent(this, FrDropStandbyService::class.java).apply { action = ACTION_ACCEPT },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val rejectPi = PendingIntent.getService(
            this,
            202,
            Intent(this, FrDropStandbyService::class.java).apply { action = ACTION_REJECT },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val countLabel = if (prompt.itemCount > 0) "${prompt.itemCount} item" else "media"
        val notif = NotificationCompat.Builder(this, CHANNEL_INCOMING)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle("FrDrop dari ${prompt.peerName}")
            .setContentText("Ingin mengirim $countLabel · Kode ${prompt.authDigits}")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setAutoCancel(true)
            .addAction(0, "Tolak", rejectPi)
            .addAction(0, "Terima", acceptPi)
            .build()
        runCatching { nm.notify(NOTIF_ID_INCOMING, notif) }
    }

    private fun cancelIncomingNotification() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        runCatching { nm.cancel(NOTIF_ID_INCOMING) }
    }

    override fun onDestroy() {
        isRunning = false
        autoResumeRunnable?.let { idleHandler.removeCallbacks(it) }
        autoResumeRunnable = null
        idleHandler.removeCallbacks(idleTimeoutRunnable)
        stateJob?.cancel()
        scope.cancel()
        if (receiverRegistered) {
            runCatching { unregisterReceiver(radioReceiver) }
            receiverRegistered = false
        }
        cancelIncomingNotification()
        FrDropOverlayManager.dismiss(this)
        super.onDestroy()
    }

    companion object {
        const val IDLE_TIMEOUT_MS = 10L * 60L * 1000L
        private const val CHANNEL_STANDBY = "frdrop_standby_channel"
        private const val CHANNEL_INCOMING = "frdrop_incoming_channel"
        private const val NOTIF_ID_STANDBY = 4401
        private const val NOTIF_ID_INCOMING = 4402
        private const val ACTION_START = "com.app.framr.action.FRDROP_STANDBY_START"
        private const val ACTION_STOP = "com.app.framr.action.FRDROP_STANDBY_STOP"
        private const val ACTION_ACCEPT = "com.app.framr.action.FRDROP_STANDBY_ACCEPT"
        private const val ACTION_REJECT = "com.app.framr.action.FRDROP_STANDBY_REJECT"
        private const val EXTRA_TIMEOUT_MINUTES = "extra_timeout_minutes"

        @Volatile
        var timeoutMinutes: Int = 10

        @Volatile
        var isRunning: Boolean = false
            private set

        @Volatile
        var isAppInForeground: Boolean = true

        fun start(context: Context, minutes: Int = timeoutMinutes) {
            val appCtx = context.applicationContext
            if (!FramrNearbyEngine.checkReadiness(appCtx).isReady) return
            timeoutMinutes = minutes.coerceIn(5, 15)
            val intent = Intent(appCtx, FrDropStandbyService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_TIMEOUT_MINUTES, timeoutMinutes)
            }
            runCatching {
                ContextCompat.startForegroundService(appCtx, intent)
            }
        }

        fun stop(context: Context) {
            val appCtx = context.applicationContext
            if (!isRunning) return
            runCatching {
                appCtx.stopService(Intent(appCtx, FrDropStandbyService::class.java))
            }
        }
    }
}
