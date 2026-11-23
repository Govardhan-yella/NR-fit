package com.yourbrand.fitness.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "exercises")
data class Exercise(
    @PrimaryKey val id: String,
    val name: String,
    val muscleGroup: String,
    val equipment: String,
    val description: String = "",
    val videoUrl: String? = null,
    val imageResId: Int? = null
) {
    init {
        // Default values for flexibility
        if (description.isEmpty()) {
            description = "Perform this exercise with proper form"
        }
    }
}