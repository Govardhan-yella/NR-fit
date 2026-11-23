package com.yourbrand.fitness.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "nutrition_items")
data class NutritionItem(
    @PrimaryKey val id: String, // barcode or auto-generated UUID
    val name: String,
    val servingSize: Float, // grams or ml
    val servingUnit: String, // "g", "ml", "pieces", "cups", etc.
    val calories: Float = 0f,
    val protein: Float = 0f, // grams
    val carbs: Float = 0f, // grams
    val fat: Float = 0f, // grams
    val fiber: Float = 0f, // grams
    val sugar: Float = 0f, // grams
    val sodium: Float = 0f, // mg
    val calcium: Float = 0f, // mg
    val iron: Float = 0f, // mg
    val vitaminA: Float = 0f, // mcg
    val vitaminC: Float = 0f, // mg
    val potassium: Float = 0f, // mg
    val cholesterol: Float = 0f, // mg
    val saturatedFat: Float = 0f, // grams
    val transFat: Float = 0f, // grams
    val addedSugar: Float = 0f, // grams
    val createdAt: Long = System.currentTimeMillis()
) {
    var quantity: Float = 1f // Multiplier for serving size
        get() = quantity
        set(value) {
            quantity = if (value > 0) value else 1f
        }

    val totalCalories: Float
        get() = calories * quantity

    val totalProtein: Float
        get() = protein * quantity

    val totalCarbs: Float
        get() = carbs * quantity

    val totalFat: Float
        get() = fat * quantity

    val totalFiber: Float
        get() = fiber * quantity

    val totalSugar: Float
        get() = sugar * quantity

    val totalSodium: Float
        get() = sodium * quantity

    val totalCalcium: Float
        get() = calcium * quantity

    val totalIron: Float
        get() = iron * quantity
}