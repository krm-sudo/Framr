package com.fathan.framr.data

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

class TrashCleanupWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        TrashManager.cleanupExpired(applicationContext)
        return Result.success()
    }
}
