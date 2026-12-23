package com.yourbrand.fitness.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TdeeCalculatorTest {

    @Test
    fun maleMaintenanceUsesMifflinStJeor() {
        val result = TdeeCalculator.calculate(
            TdeeCalculator.Input(
                age = 30,
                heightCm = 180f,
                weightKg = 80f,
                gender = "male",
                activityMultiplier = 1.55f,
                goal = "maintain"
            )
        )!!
        assertEquals(10 * 80f + 6.25f * 180f - 5 * 30f + 5f, result.bmr, 0.01f)
        assertEquals(result.bmr * 1.55f, result.tdee, 0.01f)
        assertEquals(result.tdee, result.targetCalories, 0.01f)
    }

    @Test
    fun femaleBmrUsesNegativeConstant() {
        val result = TdeeCalculator.calculate(
            TdeeCalculator.Input(25, 165f, 60f, "female", 1.2f, "maintain")
        )!!
        assertEquals(10 * 60f + 6.25f * 165f - 5 * 25f - 161f, result.bmr, 0.01f)
    }

    @Test
    fun loseGoalSubtracts500AndAdjustsMacroSplit() {
        val input = TdeeCalculator.Input(30, 180f, 80f, "male", 1.55f, "lose")
        val maintain = TdeeCalculator.calculate(input.copy(goal = "maintain"))!!
        val lose = TdeeCalculator.calculate(input)!!
        assertEquals(maintain.tdee - 500f, lose.targetCalories, 0.01f)
        assertEquals((lose.targetCalories * 0.35f / 4f).toInt(), lose.proteinGrams)
        assertEquals((lose.targetCalories * 0.35f / 4f).toInt(), lose.carbsGrams)
        assertEquals((lose.targetCalories * 0.30f / 9f).toInt(), lose.fatGrams)
    }

    @Test
    fun targetCaloriesAreAtLeast1200() {
        val result = TdeeCalculator.calculate(
            TdeeCalculator.Input(90, 150f, 45f, "female", 1.2f, "lose")
        )!!
        assertEquals(1200f, result.targetCalories, 0.01f)
    }

    @Test
    fun unrealisticInputsReturnNull() {
        assertNull(TdeeCalculator.calculate(TdeeCalculator.Input(5, 180f, 80f, "male", 1.2f, "maintain")))
        assertNull(TdeeCalculator.calculate(TdeeCalculator.Input(30, 20f, 80f, "male", 1.2f, "maintain")))
        assertNull(TdeeCalculator.calculate(TdeeCalculator.Input(30, 180f, 900f, "male", 1.2f, "maintain")))
    }
}
