package com.app.framr.data

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.app.framr.MainActivity
import com.app.framr.R

/**
 * iPhone Live-Activity-inspired notification helper for AI HD Super-Resolution.
 * Streams throttled silent progress updates while running in foreground/background
 * and delivers a crisp thumbnail completion alert once HD enhancement finishes.
 */
object HdNotificationHelper {

    private const val CHANNEL_PROGRESS = "framr_hd_progress"
    private const val CHANNEL_COMPLETE = "framr_hd_complete"
    internal const val NOTIF_ID_PROGRESS = 7401
    private const val NOTIF_ID_COMPLETE = 7402
    private const val APPLE_BLUE = 0xFF0A84FF.toInt()

    @Volatile
    private var lastUpdateMs: Long = 0L

    fun hasPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    private fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val mgr = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        if (mgr.getNotificationChannel(CHANNEL_PROGRESS) == null) {
            val ch = NotificationChannel(
                CHANNEL_PROGRESS,
                "Progres Tingkatkan HD",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Menampilkan progres peningkatan foto HD di latar belakang"
                setShowBadge(false)
                enableVibration(false)
                setSound(null, null)
            }
            mgr.createNotificationChannel(ch)
        }

        if (mgr.getNotificationChannel(CHANNEL_COMPLETE) == null) {
            val ch = NotificationChannel(
                CHANNEL_COMPLETE,
                "Foto HD Selesai",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Pemberitahuan saat foto HD selesai diproses"
                setShowBadge(true)
            }
            mgr.createNotificationChannel(ch)
        }
    }

    private fun openAppIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0
        return PendingIntent.getActivity(context, 7400, intent, flags)
    }

    fun buildProgressNotification(
        context: Context,
        percent: Int,
        status: String,
        previewThumb: Bitmap? = null,
        isEnglish: Boolean = false,
        ongoing: Boolean = true,
        customTitle: String? = null
    ): Notification {
        ensureChannels(context)
        val clamped = percent.coerceIn(0, 100)
        val title = customTitle?.takeIf { it.isNotBlank() }
            ?: if (isEnglish) "Framr · Enhancing HD" else "Framr · Tingkatkan HD"
        val sub = if (clamped > 0) "$clamped%" else if (isEnglish) "Starting" else "Memulai"

        val builder = NotificationCompat.Builder(context, CHANNEL_PROGRESS)
            .setSmallIcon(R.drawable.ic_notif_hd)
            .setColor(APPLE_BLUE)
            .setContentTitle(title)
            .setContentText(status.ifBlank { if (isEnglish) "Processing AI Super-Resolution…" else "Memproses AI Super-Resolution…" })
            .setSubText(sub)
            .setOngoing(ongoing)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setProgress(100, clamped, clamped <= 0)
            .setContentIntent(openAppIntent(context))
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)

        if (previewThumb != null && !previewThumb.isRecycled) {
            builder.setLargeIcon(previewThumb)
        }
        return builder.build()
    }

    fun showProgress(
        context: Context,
        percent: Int,
        status: String,
        previewThumb: Bitmap? = null,
        isEnglish: Boolean = false,
        force: Boolean = false,
        customTitle: String? = null
    ) {
        if (!hasPermission(context)) return
        val now = System.currentTimeMillis()
        if (!force && percent in 1..99 && now - lastUpdateMs < 260L) return
        lastUpdateMs = now

        val notif = buildProgressNotification(
            context = context,
            percent = percent,
            status = status,
            previewThumb = previewThumb,
            isEnglish = isEnglish,
            ongoing = true,
            customTitle = customTitle
        )

        try {
            NotificationManagerCompat.from(context).notify(NOTIF_ID_PROGRESS, notif)
        } catch (_: SecurityException) {
            // Ignored safely if permission revoked at runtime
        }
    }

    fun showComplete(
        context: Context,
        scaleLabel: String,
        outputWidth: Int,
        outputHeight: Int,
        previewThumb: Bitmap? = null,
        isEnglish: Boolean = false
    ) {
        cancelProgress(context)
        if (!hasPermission(context)) return
        ensureChannels(context)

        val title = if (isEnglish) "HD Photo Ready" else "Foto HD Selesai"
        val body = if (isEnglish) {
            "$scaleLabel · ${outputWidth}×${outputHeight} ready to review & save"
        } else {
            "$scaleLabel · ${outputWidth}×${outputHeight} siap dilihat & disimpan"
        }

        val builder = NotificationCompat.Builder(context, CHANNEL_COMPLETE)
            .setSmallIcon(R.drawable.ic_notif_hd)
            .setColor(APPLE_BLUE)
            .setContentTitle(title)
            .setContentText(body)
            .setSubText("Framr AI")
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setContentIntent(openAppIntent(context))

        if (previewThumb != null && !previewThumb.isRecycled) {
            builder.setLargeIcon(previewThumb)
            builder.setStyle(
                NotificationCompat.BigPictureStyle()
                    .bigPicture(previewThumb)
                    .bigLargeIcon(null as Bitmap?)
                    .setSummaryText(body)
            )
        }

        try {
            NotificationManagerCompat.from(context).notify(NOTIF_ID_COMPLETE, builder.build())
        } catch (_: SecurityException) {
            // Ignored safely
        }
    }

    fun showModelDownloadComplete(
        context: Context,
        modelLabel: String,
        isEnglish: Boolean = false
    ) {
        cancelProgress(context)
        if (!hasPermission(context)) return
        ensureChannels(context)

        val title = if (isEnglish) "AI Model Ready" else "Model AI Siap"
        val body = if (isEnglish) {
            "$modelLabel downloaded and ready to enhance HD photos"
        } else {
            "$modelLabel selesai diunduh dan siap meningkatkan foto HD"
        }

        val builder = NotificationCompat.Builder(context, CHANNEL_COMPLETE)
            .setSmallIcon(R.drawable.ic_notif_hd)
            .setColor(APPLE_BLUE)
            .setContentTitle(title)
            .setContentText(body)
            .setSubText("Framr AI")
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setContentIntent(openAppIntent(context))

        try {
            NotificationManagerCompat.from(context).notify(NOTIF_ID_COMPLETE, builder.build())
        } catch (_: SecurityException) {
            // Ignored safely
        }
    }

    fun cancelProgress(context: Context) {
        try {
            NotificationManagerCompat.from(context).cancel(NOTIF_ID_PROGRESS)
        } catch (_: Throwable) {
            // Ignored safely
        }
    }
}
