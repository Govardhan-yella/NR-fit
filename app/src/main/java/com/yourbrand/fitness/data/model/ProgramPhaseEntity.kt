package com.yourbrand.fitness.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "program_phases")
data class ProgramPhaseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val programId: String,
    val phase: ProgramPhase,
    val startWeek: Int,
    val endWeek: Int,
    val focus: String, // e.g., "Hypertrophy", "Strength", "Peaking", "Deload"
    val volumeMultiplier: Float = 1.0f,
    val intensityMultiplier: Float = 1.0f,
    val rpeTarget: Float = 7.0f
)