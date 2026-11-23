package com.yourbrand.fitness.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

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
    val estimatedDurationMinutes: Int = 45
)

enum class DifficultyLevel(val value: Int, val displayName: String) {
    BEGINNER(1, "Beginner"),
    NOVICE(2, "Novice"),
    INTERMEDIATE(3, "Intermediate"),
    ADVANCED(4, "Advanced"),
    EXPERT(5, "Expert")
}