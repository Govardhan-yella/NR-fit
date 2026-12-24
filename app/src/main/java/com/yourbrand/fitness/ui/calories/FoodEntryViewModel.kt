package com.yourbrand.fitness.ui.calories

import androidx.lifecycle.ViewModel
import com.yourbrand.fitness.data.model.FoodLog
import com.yourbrand.fitness.data.model.NutritionItem
import com.yourbrand.fitness.data.model.User
import com.yourbrand.fitness.data.repository.FitnessRepository
import com.yourbrand.fitness.util.DateTimeUtils
import com.yourbrand.fitness.util.UndoActions
import com.yourbrand.fitness.util.UndoFeedback

/** Data operations shared by the Calories sub-screens and bottom sheets. */
class FoodEntryViewModel(private val repository: FitnessRepository) : ViewModel() {

    data class RecentFoodEntry(
        val name: String,
        val calories: Int,
        val protein: Float,
        val carbs: Float,
        val fat: Float,
        val mealType: String,
        val quantity: Float,
        val servingSize: Float,
        val servingUnit: String,
        val loggedAt: Long
    )

    suspend fun searchNutritionItems(query: String): List<NutritionItem> =
        repository.searchNutritionItems(query)

    suspend fun getNutritionItem(itemId: String): NutritionItem? =
        repository.getNutritionItem(itemId)

    suspend fun getRecentFoodEntries(limit: Int = 30): List<RecentFoodEntry> {
        val repo = repository
        val today = DateTimeUtils.getTodayStartTimestamp()
        val endOfDay = today + 86_400_000L
        val foodLogs = repo.getFoodsForDay(today, endOfDay)

        val items = mutableListOf<RecentFoodEntry>()
        for (log in foodLogs.sortedByDescending { it.loggedAt }.take(limit)) {
            val nutritionItem = repo.getNutritionItem(log.nutritionItemId) ?: continue
            items.add(
                RecentFoodEntry(
                    name = nutritionItem.name,
                    calories = (nutritionItem.calories * log.quantity).toInt(),
                    protein = nutritionItem.protein * log.quantity,
                    carbs = nutritionItem.carbs * log.quantity,
                    fat = nutritionItem.fat * log.quantity,
                    mealType = log.mealType,
                    quantity = log.quantity,
                    servingSize = nutritionItem.servingSize,
                    servingUnit = nutritionItem.servingUnit,
                    loggedAt = log.loggedAt
                )
            )
        }
        return items
    }

    suspend fun logFood(
        item: NutritionItem,
        foodLog: FoodLog,
        quantity: Float,
        newCatalogItem: NutritionItem? = null
    ): UndoActions.FoodAddResult =
        UndoActions.logFood(repository, item, foodLog, quantity, newCatalogItem)

    suspend fun getUser(userId: String): User? = repository.getUser(userId)

    /** Saves TDEE goals and user profile stats; returns an undo closure restoring both. */
    suspend fun saveTdeeTargets(
        calories: Float,
        protein: Float,
        carbs: Float,
        fat: Float,
        age: Int?,
        heightCm: Float?,
        weightKg: Float?,
        gender: String
    ): suspend () -> Unit {
        val repo = repository
        val previousIntake = repo.getIntakeForDate(DateTimeUtils.getTodayStartTimestamp())
        val existing = repo.getUser("default_user")
        repo.updateTodayGoals(
            calories = calories,
            protein = protein,
            carbs = carbs,
            fat = fat
        )
        if (existing != null && age != null && heightCm != null && weightKg != null) {
            repo.updateUser(
                existing.copy(
                    age = age,
                    heightCm = heightCm,
                    weightKg = weightKg,
                    gender = gender
                )
            )
        }
        return {
            UndoFeedback.restoreIntake(repo, previousIntake)
            if (existing != null) repo.updateUser(existing)
        }
    }
}
