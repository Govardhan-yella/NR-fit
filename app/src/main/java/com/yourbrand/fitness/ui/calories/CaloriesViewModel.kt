package com.yourbrand.fitness.ui.calories

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yourbrand.fitness.data.model.DailyIntake
import com.yourbrand.fitness.data.model.FoodLog
import com.yourbrand.fitness.data.model.NutritionItem
import com.yourbrand.fitness.data.model.WaterLog
import com.yourbrand.fitness.data.repository.FitnessRepository
import com.yourbrand.fitness.util.DateTimeUtils
import com.yourbrand.fitness.util.UndoFeedback
import kotlinx.coroutines.launch

class CaloriesViewModel(private val repository: FitnessRepository) : ViewModel() {

    private val _dailyIntake = MutableLiveData<DailyIntake>()
    val dailyIntake: LiveData<DailyIntake> = _dailyIntake

    private val _foodLogs = MutableLiveData<List<FoodLog>>(emptyList())
    val foodLogs: LiveData<List<FoodLog>> = _foodLogs

    private val _nutritionItems = MutableLiveData<Map<String, NutritionItem>>(emptyMap())
    val nutritionItems: LiveData<Map<String, NutritionItem>> = _nutritionItems

    private val _waterLogs = MutableLiveData<List<WaterLog>>(emptyList())
    val waterLogs: LiveData<List<WaterLog>> = _waterLogs

    private val _error = MutableLiveData<String?>()
    val error: LiveData<String?> = _error

    fun refresh() {
        viewModelScope.launch {
            try {
                val today = DateTimeUtils.getTodayStartTimestamp()
                val endOfDay = today + 86_400_000L
                val intake = repository.getIntakeForDate(today) ?: DailyIntake(
                    date = today,
                    goalCalories = 2000f,
                    goalProtein = 150f,
                    goalCarbs = 250f,
                    goalFat = 70f,
                    waterIntakeMl = 0f
                )
                val logs = repository.getFoodsForDay(today, endOfDay)
                val items = mutableMapOf<String, NutritionItem>()
                for (log in logs) {
                    if (!items.containsKey(log.nutritionItemId)) {
                        repository.getNutritionItem(log.nutritionItemId)?.let {
                            items[log.nutritionItemId] = it
                        }
                    }
                }
                _dailyIntake.postValue(intake)
                _foodLogs.postValue(logs)
                _nutritionItems.postValue(items)
                _waterLogs.postValue(repository.getWaterLogsForDay(today, endOfDay))
                _error.postValue(null)
            } catch (e: Exception) {
                _error.postValue(e.message)
            }
        }
    }

    suspend fun deleteFoodLog(foodLog: FoodLog): Pair<DailyIntake, suspend () -> Unit> {
        val previousIntake = repository.getIntakeForDate(DateTimeUtils.getTodayStartTimestamp())
        val nutritionItem = repository.getNutritionItem(foodLog.nutritionItemId)
        if (nutritionItem != null) {
            repository.subtractNutritionFromTodayIntake(nutritionItem, foodLog.quantity)
        }
        repository.deleteFoodLog(foodLog)
        val updated = repository.getIntakeForDate(DateTimeUtils.getTodayStartTimestamp())
            ?: DailyIntake(DateTimeUtils.getTodayStartTimestamp(), 2000f, 150f, 250f, 70f, 0f)
        return updated to {
            repository.insertFoodLog(foodLog)
            UndoFeedback.restoreIntake(repository, previousIntake)
        }
    }

    suspend fun deleteWaterLog(waterLog: WaterLog): Pair<DailyIntake, suspend () -> Unit> {
        val previousIntake = repository.getIntakeForDate(DateTimeUtils.getTodayStartTimestamp())
        repository.deleteWaterLog(waterLog)
        val updated = repository.addWaterToTodayIntake(-waterLog.amountMl)
        return updated to {
            repository.restoreWaterLog(waterLog)
            UndoFeedback.restoreIntake(repository, previousIntake)
        }
    }

    suspend fun logWater(deltaMl: Float): Pair<DailyIntake, suspend () -> Unit> {
        val (updated, log) = repository.logWater(deltaMl)
        return updated to {
            repository.deleteWaterLog(log)
            repository.addWaterToTodayIntake(-deltaMl)
        }
    }
}
