package com.yourbrand.fitness.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "food_logs")
data class FoodLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nutritionItemId: String,
    val mealType: String, // "Breakfast", "Lunch", "Dinner", "Snack"
    val quantity: Float,
    val loggedAt: Long = System.currentTimeMillis()
) {
    companion object {
        const val MEAL_BREAKFAST = "Breakfast"
        const val MEAL_LUNCH = "Lunch"
        const val MEAL_DINNER = "Dinner"
        const val MEAL_SNACK = "Snack"
    }
}