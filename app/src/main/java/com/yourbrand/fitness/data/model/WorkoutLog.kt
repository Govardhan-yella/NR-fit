package com.yourbrand.fitness.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "workout_logs")
data class WorkoutLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val programId: String,
    val workoutDate: Long, // Unix timestamp
    val exerciseId: String,
    val setNumber: Int,
    val reps: Int,
    val weight: Float,
    val isTimeBased: Boolean = false,
    val timeSeconds: Int = 0,
    // Extended tracking fields
    val rpe: Float? = null, // Rate of Perceived Exertion (1-10)
    val restTimeSeconds: Int = 0, // Rest time before this set
    val tempo: String? = null, // e.g., "3-1-1-0" (eccentric-pause-concentric-pause)
    val notes: String? = null, // Per-set notes
    val isWarmup: Boolean = false, // Warm-up set vs working set
    val distanceMeters: Float? = null, // For cardio
    val heartRateBpm: Int? = null // For cardio
) {
    // Computed 1RM estimates (Epley formula)
    val estimatedOneRM: Float?
        get() = if (weight > 0 && reps > 0 && !isTimeBased && !isWarmup) {
            weight * (1f + reps / 30f)
        } else null

    // Brzycki formula alternative
    val estimatedOneRMBrzycki: Float?
        get() = if (weight > 0 && reps > 0 && !isTimeBased && !isWarmup) {
            weight * (36f / (37f - reps))
        } else null

    val volumeLoad: Float
        get() = if (isTimeBased) timeSeconds * weight else reps * weight
}