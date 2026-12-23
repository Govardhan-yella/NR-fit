package com.yourbrand.fitness.util

/**
 * Pure nutrition calculations extracted from the TDEE bottom sheet so they can be
 * unit tested without Android framework dependencies.
 */
object TdeeCalculator {

    data class Input(
        val age: Int,
        val heightCm: Float,
        val weightKg: Float,
        val gender: String,
        val activityMultiplier: Float,
        val goal: String
    )

    data class Result(
        val bmr: Float,
        val tdee: Float,
        val targetCalories: Float,
        val proteinGrams: Int,
        val carbsGrams: Int,
        val fatGrams: Int
    )

    fun isValid(input: Input): Boolean =
        input.age in 10..100 && input.heightCm in 50f..300f && input.weightKg in 20f..500f

    fun calculate(input: Input): Result? {
        if (!isValid(input)) return null

        // Mifflin-St Jeor Equation
        val bmr = (10 * input.weightKg) + (6.25f * input.heightCm) - (5 * input.age) +
            if (input.gender.equals("male", ignoreCase = true)) 5f else -161f

        val tdee = bmr * input.activityMultiplier
        val targetCalories = when (input.goal) {
            "lose" -> tdee - 500f
            "gain" -> tdee + 500f
            else -> tdee
        }.coerceAtLeast(1200f)

        val (proteinRatio, carbRatio, fatRatio) = when (input.goal) {
            "lose" -> Triple(0.35f, 0.35f, 0.30f)
            "gain" -> Triple(0.30f, 0.45f, 0.25f)
            else -> Triple(0.30f, 0.40f, 0.30f)
        }

        return Result(
            bmr = bmr,
            tdee = tdee,
            targetCalories = targetCalories,
            proteinGrams = (targetCalories * proteinRatio / 4f).toInt(),
            carbsGrams = (targetCalories * carbRatio / 4f).toInt(),
            fatGrams = (targetCalories * fatRatio / 9f).toInt()
        )
    }
}
