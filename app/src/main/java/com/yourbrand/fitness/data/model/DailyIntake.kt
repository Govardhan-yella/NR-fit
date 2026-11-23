package com.yourbrand.fitness.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "daily_intakes")
data class DailyIntake(
    @PrimaryKey val date: Long, // Start of day timestamp (midnight)
    var totalCalories: Float = 0f,
    var totalProtein: Float = 0f,
    var totalCarbs: Float = 0f,
    var totalFat: Float = 0f,
    var totalFiber: Float = 0f,
    var totalSugars: Float = 0f,
    var totalSodium: Float = 0f,
    var goalCalories: Float = 2000f,
    var goalProtein: Float = 150f,
    var goalCarbs: Float = 250f,
    var goalFat: Float = 70f,
    var waterIntakeMl: Float = 0f
) {
    var breakfastId: Long? = null
    var lunchId: Long? = null
    var dinnerId: Long? = null
    var snackId: Long? = null

    fun getProteinPercent(): Float = if (goalProtein > 0) (totalProtein / goalProtein) * 100 else 0f
    fun getCarbsPercent(): Float = if (goalCarbs > 0) (totalCarbs / goalCarbs) * 100 else 0f
    fun getFatPercent(): Float = if (goalFat > 0) (totalFat / goalFat) * 100 else 0f
    fun getCaloriesPercent(): Float = if (goalCalories > 0) (totalCalories / goalCalories) * 100 else 0f
}