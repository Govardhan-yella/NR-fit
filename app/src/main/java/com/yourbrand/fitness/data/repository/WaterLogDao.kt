package com.yourbrand.fitness.data.repository

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.yourbrand.fitness.data.model.WaterLog

@Dao
interface WaterLogDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWaterLog(log: WaterLog): Long

    @Query("SELECT * FROM water_logs ORDER BY loggedAt")
    suspend fun getAllWaterLogs(): List<WaterLog>

    @Query("SELECT * FROM water_logs WHERE date >= :startOfDay AND date < :endOfDay ORDER BY loggedAt DESC")
    suspend fun getWaterLogsForDay(startOfDay: Long, endOfDay: Long): List<WaterLog>

    @Query("DELETE FROM water_logs WHERE id = :id")
    suspend fun deleteWaterLog(id: Long)
}
