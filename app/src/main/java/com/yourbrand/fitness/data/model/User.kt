package com.yourbrand.fitness.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class User(
    @PrimaryKey val id: String, // email or generated UUID
    var name: String = "",
    var email: String = "",
    var gender: String = "male",
    var age: Int = 25,
    var heightCm: Float = 175f,
    var weightKg: Float = 75f,
    var targetWeightKg: Float = 75f,
    var createdAt: Long = System.currentTimeMillis()
) {
    var heightFt: Int
        get() = (heightCm / 30.48).toInt()
        set(value) {
            heightCm = (value * 30.48).toFloat()
        }

    var heightIn: Int
        get() = ((heightCm % 30.48) / 2.54).toInt()
        set(value) {
            heightCm = (heightFt * 30.48 + value * 2.54).toFloat()
        }
}