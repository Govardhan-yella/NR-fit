package com.yourbrand.fitness.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Durable outbox marker for a local table that changed while the device was offline.
 * The sync worker coalesces these into a single snapshot upload/backup.
 */
@Entity(tableName = "sync_operations", indices = [Index("tableName")])
data class SyncOperation(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val tableName: String,
    val operation: String = "SYNC",
    val createdAt: Long = System.currentTimeMillis(),
    val retryCount: Int = 0,
    val lastError: String? = null
)
