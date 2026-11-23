package com.yourbrand.fitness.data.repository

import androidx.room.*
import com.yourbrand.fitness.data.model.WorkoutLog
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkoutLogDao {

    @Query("SELECT * FROM workout_logs WHERE programId = :programId ORDER BY workoutDate, exerciseId, setNumber")
    suspend fun getLogsForProgram(programId: String): List<WorkoutLog>

    @Query("SELECT * FROM workout_logs WHERE exerciseId = :exerciseId ORDER BY workoutDate DESC LIMIT :limit")
    suspend fun getRecentLogsForExercise(exerciseId: String, limit: Int = 10): List<WorkoutLog>

    @Query("SELECT * FROM workout_logs WHERE workoutDate >= :fromDate ORDER BY workoutDate DESC")
    suspend fun getLogsFromToDate(fromDate: Long): List<WorkoutLog>

    @Query("SELECT AVG(weight) FROM workout_logs WHERE exerciseId = :exerciseId AND weight > 0")
    suspend fun getAverageWeight(exerciseId: String): Float?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: WorkoutLog)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLogs(logs: List<WorkoutLog>)

    @Update
    suspend fun updateLog(log: WorkoutLog)

    @Delete
    suspend fun deleteLog(log: WorkoutLog)

    @Query("SELECT * FROM workout_logs WHERE programId = :programId AND workoutDate = :date")
    suspend fun getLogsForWorkout(programId: String, date: Long): List<WorkoutLog>

    @Query("SELECT COUNT(*) FROM workout_logs WHERE programId = :programId")
    suspend fun getTotalWorkouts(programId: String): Int

    @Query("DELETE FROM workout_logs")
    suspend fun deleteAllLogs()
}