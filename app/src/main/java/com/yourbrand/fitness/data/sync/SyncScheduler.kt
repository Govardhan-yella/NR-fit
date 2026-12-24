package com.yourbrand.fitness.data.sync

import android.content.Context
import com.yourbrand.fitness.FitnessApplication
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

object SyncScheduler {
    private const val PERIODIC_SYNC = "nrfit_periodic_sync"
    private const val IMMEDIATE_SYNC = "nrfit_immediate_sync"

    /** Periodic safety net: runs even if an invalidation event was missed. */
    fun ensurePeriodic(context: Context) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = PeriodicWorkRequestBuilder<SyncWorker>(12, TimeUnit.HOURS)
            .setConstraints(constraints)
            .build()
        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork(PERIODIC_SYNC, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    /** Enqueue an immediate drain; local-only backups work offline, remote sync waits for network. */
    fun enqueueImmediate(context: Context) {
        val manager = SyncManager(context, FitnessApplication.container(context).database)
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(
                if (manager.isRemoteConfigured()) NetworkType.CONNECTED else NetworkType.NOT_REQUIRED
            )
            .build()
        val request = OneTimeWorkRequestBuilder<SyncWorker>()
            .setConstraints(constraints)
            .build()
        // REPLACE ensures changes made while a previous sync is running still get drained;
        // syncOnce() is idempotent because it snapshots the full current database.
        WorkManager.getInstance(context)
            .enqueueUniqueWork(IMMEDIATE_SYNC, ExistingWorkPolicy.REPLACE, request)
    }
}
