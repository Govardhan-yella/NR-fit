package com.yourbrand.fitness.data.sync

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.yourbrand.fitness.FitnessApplication

/** WorkManager worker that drains the offline outbox and writes a durable backup snapshot. */
class SyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val database = FitnessApplication.container(applicationContext).database
        val manager = SyncManager(applicationContext, database)
        return if (manager.syncOnce()) Result.success() else Result.retry()
    }
}
