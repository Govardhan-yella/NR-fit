package com.yourbrand.fitness.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.yourbrand.fitness.R

@Entity(tableName = "workout_programs")
data class WorkoutProgram(
    @PrimaryKey val id: String,
    val name: String,
    val coachName: String,
    val difficultyLevel: Int, // 1-5
    val durationWeeks: Int,
    val iconResId: Int,
    val description: String = "",
    val isPremium: Boolean = false,
    val estimatedDurationMinutes: Int = 45,
    // Periodization fields
    val periodizationType: PeriodizationType = PeriodizationType.LINEAR,
    val currentPhase: ProgramPhase = ProgramPhase.ACCUMULATION,
    val currentWeek: Int = 1,
    val deloadEveryNWeeks: Int = 4, // 0 = no auto-deload
    val progressionScheme: ProgressionScheme = ProgressionScheme.LINEAR
) {
    val totalPhases: Int
        get() = when (periodizationType) {
            PeriodizationType.LINEAR -> 3 // Accumulation, Intensification, Realization
            PeriodizationType.UNDULATING -> durationWeeks // Weekly undulation
            PeriodizationType.BLOCK -> 3 // Accumulation, Transmutation, Realization
            PeriodizationType.CONJUGATE -> 4 // ME/DE/Accessory/Deload rotation
            PeriodizationType.NONE -> 1
        }
}

enum class PeriodizationType(val displayName: String) {
    NONE("None"),
    LINEAR("Linear Periodization"),
    UNDULATING("Undulating Periodization"),
    BLOCK("Block Periodization"),
    CONJUGATE("Conjugate/Westside")
}

enum class ProgramPhase(val displayName: String, val colorRes: Int) {
    ACCUMULATION("Accumulation", R.color.green_500),
    INTENSIFICATION("Intensification", R.color.blue_500),
    REALIZATION("Realization/Peak", R.color.orange_500),
    DELOD("Deload", R.color.yellow_500),
    TRANSMUTATION("Transmutation", R.color.purple_500),
    DELOD_ACCESSORY("Deload Accessory", R.color.gray)
}

enum class ProgressionScheme(val displayName: String) {
    LINEAR("Linear (add weight each week)"),
    DOUBLE_PROGRESSION("Double Progression (reps then weight)"),
    RPE_BASED("RPE-Based Autoregulation"),
    PERCENTAGE_BASED("Percentage-Based (1RM %)"),
    WAVE_LOADING("Wave Loading")
}

enum class DifficultyLevel(val value: Int, val displayName: String) {
    BEGINNER(1, "Beginner"),
    NOVICE(2, "Novice"),
    INTERMEDIATE(3, "Intermediate"),
    ADVANCED(4, "Advanced"),
    EXPERT(5, "Expert")
}