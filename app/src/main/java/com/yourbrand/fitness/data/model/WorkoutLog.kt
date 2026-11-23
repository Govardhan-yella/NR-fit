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
    val timeSeconds: Int = 0
)