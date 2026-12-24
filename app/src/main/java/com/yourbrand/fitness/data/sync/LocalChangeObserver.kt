package com.yourbrand.fitness.data.sync

import android.content.Context
import androidx.room.InvalidationTracker
import androidx.room.RoomDatabase
import com.yourbrand.fitness.FitnessApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Watches Room tables for local writes made while offline, records each changed table
 * in the sync outbox, and asks WorkManager to drain it.
 */
class LocalChangeObserver(
    context: Context,
    database: RoomDatabase
) : InvalidationTracker.Observer(SyncManager.OBSERVED_TABLES) {

    private val appContext = context.applicationContext
    private val syncManager = SyncManager(appContext, FitnessApplication.container(appContext).database)
    private val scope = CoroutineScope(Dispatchers.IO)

    override fun onInvalidated(tables: Set<String>) {
        scope.launch {
            for (table in tables) {
                if (table in SyncManager.OBSERVED_TABLES) {
                    syncManager.recordChange(table)
                }
            }
        }
    }

    fun register(database: RoomDatabase) {
        database.invalidationTracker.addObserver(this)
    }
}
