package com.yourbrand.fitness.data.repository

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.yourbrand.fitness.data.model.SyncOperation

@Dao
interface SyncOperationDao {

    @Query("SELECT * FROM sync_operations ORDER BY createdAt ASC")
    suspend fun getAll(): List<SyncOperation>

    @Query("SELECT COUNT(*) FROM sync_operations")
    suspend fun count(): Int

    @Insert
    suspend fun insert(operation: SyncOperation): Long

    @Insert
    suspend fun insertAll(operations: List<SyncOperation>)

    @Query("DELETE FROM sync_operations WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)

    @Query("UPDATE sync_operations SET retryCount = retryCount + 1, lastError = :error WHERE id = :id")
    suspend fun markFailure(id: Long, error: String)

    @Query("DELETE FROM sync_operations")
    suspend fun clearAll()
}
