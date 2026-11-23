package com.yourbrand.fitness.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "completed_programs")
data class CompletedProgram(
    @PrimaryKey val programId: String,
    val completionDate: Long = System.currentTimeMillis(),
    val totalWorkouts: Int = 0
)