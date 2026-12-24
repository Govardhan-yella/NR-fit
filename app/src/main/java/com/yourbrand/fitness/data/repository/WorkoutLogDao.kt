package com.yourbrand.fitness.data.repository

import androidx.room.*
import com.yourbrand.fitness.data.model.WorkoutLog
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkoutLogDao {

    @Query("SELECT * FROM workout_logs ORDER BY workoutDate, exerciseId, setNumber")
    suspend fun getAllLogs(): List<WorkoutLog>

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

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLogsReturningIds(logs: List<WorkoutLog>): List<Long>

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

    @Query("SELECT COUNT(DISTINCT workoutDate) FROM workout_logs")
    suspend fun getTotalWorkoutsCount(): Int

    @Query("SELECT DISTINCT workoutDate FROM workout_logs ORDER BY workoutDate DESC")
    suspend fun getDistinctWorkoutDates(): List<Long>

    // ===== PR Tracking & Analytics Queries =====

    // Estimated 1RM progression for an exercise (Epley formula)
    @Query("""
        SELECT workoutDate,
               MAX(weight * (1.0 + reps / 30.0)) as estimated_1rm
        FROM workout_logs
        WHERE exerciseId = :exerciseId
          AND weight > 0
          AND reps > 0
          AND isTimeBased = 0
          AND isWarmup = 0
        GROUP BY workoutDate
        ORDER BY workoutDate ASC
    """)
    suspend fun getEstimated1RMProgression(exerciseId: String): List<OneRMDataPoint>

    // Volume progression for an exercise (total volume per workout)
    @Query("""
        SELECT workoutDate,
               SUM(reps * weight) as total_volume
        FROM workout_logs
        WHERE exerciseId = :exerciseId
          AND weight > 0
          AND reps > 0
          AND isTimeBased = 0
          AND isWarmup = 0
        GROUP BY workoutDate
        ORDER BY workoutDate ASC
    """)
    suspend fun getVolumeProgression(exerciseId: String): List<VolumeDataPoint>

    // PR (Personal Record) for an exercise - max estimated 1RM ever
    @Query("""
        SELECT MAX(weight * (1.0 + reps / 30.0)) as max_1rm,
               workoutDate as pr_date,
               weight as pr_weight,
               reps as pr_reps
        FROM workout_logs
        WHERE exerciseId = :exerciseId
          AND weight > 0
          AND reps > 0
          AND isTimeBased = 0
          AND isWarmup = 0
    """)
    suspend fun getExercisePR(exerciseId: String): PRData?

    // All PRs across exercises (for PR dashboard)
    @Query("""
        SELECT exerciseId,
               MAX(weight * (1.0 + reps / 30.0)) as max_1rm,
               MAX(weight) as max_weight,
               MAX(reps) as max_reps,
               MAX(CASE WHEN reps = 1 THEN weight ELSE 0 END) as max_single,
               MAX(CASE WHEN reps BETWEEN 2 AND 5 THEN weight * (1.0 + reps / 30.0) ELSE 0 END) as max_strength,
               MAX(CASE WHEN reps BETWEEN 6 AND 12 THEN weight * (1.0 + reps / 30.0) ELSE 0 END) as max_hypertrophy,
               MAX(CASE WHEN reps > 12 THEN weight * (1.0 + reps / 30.0) ELSE 0 END) as max_endurance,
               SUM(reps * weight) as total_volume
        FROM workout_logs
        WHERE weight > 0
          AND reps > 0
          AND isTimeBased = 0
          AND isWarmup = 0
        GROUP BY exerciseId
    """)
    suspend fun getAllExercisePRs(): List<ExercisePRSummary>

    // Weekly volume per muscle group
    @Query("""
        SELECT wl.workoutDate,
               e.muscleGroup,
               SUM(wl.reps * wl.weight) as total_volume
        FROM workout_logs wl
        JOIN exercises e ON wl.exerciseId = e.id
        WHERE wl.weight > 0
          AND wl.reps > 0
          AND wl.isTimeBased = 0
          AND wl.isWarmup = 0
          AND wl.workoutDate >= :fromDate
        GROUP BY date(wl.workoutDate / 1000, 'unixepoch', 'weekday 0', '-6 days'), e.muscleGroup
        ORDER BY wl.workoutDate ASC
    """)
    suspend fun getWeeklyVolumeByMuscleGroup(fromDate: Long): List<WeeklyMuscleVolume>

    // Frequency per exercise (sessions per week)
    @Query("""
        SELECT exerciseId,
               COUNT(DISTINCT date(workoutDate / 1000, 'unixepoch')) as sessions_count,
               COUNT(*) as total_sets,
               SUM(reps * weight) as total_volume
        FROM workout_logs
        WHERE weight > 0
          AND reps > 0
          AND isTimeBased = 0
          AND isWarmup = 0
          AND workoutDate >= :fromDate
        GROUP BY exerciseId
    """)
    suspend fun getExerciseFrequencyStats(fromDate: Long): List<ExerciseFrequencyStat>

    // RPE progression for an exercise
    @Query("""
        SELECT workoutDate, AVG(rpe) as avg_rpe, MAX(rpe) as max_rpe
        FROM workout_logs
        WHERE exerciseId = :exerciseId
          AND rpe IS NOT NULL
          AND isWarmup = 0
        GROUP BY workoutDate
        ORDER BY workoutDate ASC
    """)
    suspend fun getRPEProgression(exerciseId: String): List<RPEDataPoint>

    // Last workout date per exercise
    @Query("""
        SELECT exerciseId, MAX(workoutDate) as last_workout_date
        FROM workout_logs
        WHERE isWarmup = 0
        GROUP BY exerciseId
    """)
    suspend fun getLastWorkoutDates(): List<LastWorkoutDate>

    // Total volume per program
    @Query("""
        SELECT programId,
               SUM(reps * weight) as total_volume,
               COUNT(DISTINCT workoutDate) as total_sessions,
               COUNT(*) as total_sets
        FROM workout_logs
        WHERE weight > 0
          AND reps > 0
          AND isTimeBased = 0
          AND isWarmup = 0
        GROUP BY programId
    """)
    suspend fun getProgramVolumeStats(): List<ProgramVolumeStat>

    // Data classes for query results
    data class OneRMDataPoint(
        val workoutDate: Long,
        val estimated_1rm: Float
    )

    data class VolumeDataPoint(
        val workoutDate: Long,
        val total_volume: Float
    )

    data class PRData(
        val max_1rm: Float,
        val pr_date: Long,
        val pr_weight: Float,
        val pr_reps: Int
    )

    data class ExercisePRSummary(
        val exerciseId: String,
        val max_1rm: Float,
        val max_weight: Float,
        val max_reps: Int,
        val max_single: Float,
        val max_strength: Float,
        val max_hypertrophy: Float,
        val max_endurance: Float,
        val total_volume: Float
    )

    data class WeeklyMuscleVolume(
        val workoutDate: Long,
        val muscleGroup: String,
        val total_volume: Float
    )

    data class ExerciseFrequencyStat(
        val exerciseId: String,
        val sessions_count: Int,
        val total_sets: Int,
        val total_volume: Float
    )

    data class RPEDataPoint(
        val workoutDate: Long,
        val avg_rpe: Float,
        val max_rpe: Float
    )

    data class LastWorkoutDate(
        val exerciseId: String,
        val last_workout_date: Long
    )

    data class ProgramVolumeStat(
        val programId: String,
        val total_volume: Float,
        val total_sessions: Int,
        val total_sets: Int
    )
}