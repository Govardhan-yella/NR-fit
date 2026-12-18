package com.yourbrand.fitness.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "progress_photos")
data class ProgressPhoto(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: Long, // Unix timestamp
    val filePath: String, // Local file path (MediaStore or app-specific storage)
    val caption: String? = null,
    val angle: PhotoAngle = PhotoAngle.FRONT,
    val weightKg: Float? = null, // Optional weight at time of photo
    val bodyFatPercent: Float? = null
) {
    enum class PhotoAngle(val displayName: String) {
        FRONT("Front"),
        BACK("Back"),
        LEFT("Left Side"),
        RIGHT("Right Side"),
        PROGRESS_COLLAGE("Progress Collage")
    }
}