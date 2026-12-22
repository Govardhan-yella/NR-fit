package com.yourbrand.fitness.data.repository

import androidx.room.*
import com.yourbrand.fitness.data.model.DailyIntake

@Dao
interface DailyIntakeDao {

    @Query("SELECT * FROM daily_intakes WHERE date = :date")
    suspend fun getIntakeForDate(date: Long): DailyIntake?

    @Query("SELECT * FROM daily_intakes ORDER BY date DESC LIMIT :limit")
    suspend fun getRecentIntakes(limit: Int = 7): List<DailyIntake>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertIntake(intake: DailyIntake)

    @Update
    suspend fun updateIntake(intake: DailyIntake)

    @Query("DELETE FROM daily_intakes WHERE date = :date")
    suspend fun deleteIntakeForDate(date: Long)

    @Query("DELETE FROM daily_intakes")
    suspend fun deleteAllIntakes()
}