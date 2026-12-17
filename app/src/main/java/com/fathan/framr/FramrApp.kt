package com.fathan.framr

import android.app.Application
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.decode.VideoFrameDecoder
import com.fathan.framr.data.TrashCleanupWorker
import java.util.concurrent.TimeUnit

class FramrApp : Application(), ImageLoaderFactory {

    override fun onCreate() {
        super.onCreate()
        scheduleTrashCleanup()
    }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .components {
                add(VideoFrameDecoder.Factory())
            }
            .crossfade(true)
            .build()
    }

    private fun scheduleTrashCleanup() {
        val request = PeriodicWorkRequestBuilder<TrashCleanupWorker>(1, TimeUnit.DAYS).build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "framr_trash_cleanup",
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }
}
