package com.yourbrand.fitness.ui.home

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yourbrand.fitness.data.model.DailyIntake
import com.yourbrand.fitness.data.model.ProgramPhaseEntity
import com.yourbrand.fitness.data.model.User
import com.yourbrand.fitness.data.model.WorkoutProgram
import com.yourbrand.fitness.data.repository.FitnessRepository
import com.yourbrand.fitness.data.repository.WorkoutLogDao
import com.yourbrand.fitness.util.DateTimeUtils
import kotlinx.coroutines.launch

data class MacroData(
    val proteinPercent: Float,
    val carbsPercent: Float,
    val fatPercent: Float,
    val calories: Float,
    val goalCalories: Float,
    val proteinGrams: Float,
    val goalProtein: Float,
    val carbsGrams: Float,
    val goalCarbs: Float,
    val fatGrams: Float,
    val goalFat: Float,
    val waterMl: Float
)

class HomeViewModel(private val repository: FitnessRepository) : ViewModel() {

    private val _user = MutableLiveData<User?>()
    val user: LiveData<User?> = _user

    private val _activeProgram = MutableLiveData<WorkoutProgram?>()
    val activeProgram: LiveData<WorkoutProgram?> = _activeProgram

    private val _activePhase = MutableLiveData<ProgramPhaseEntity?>()
    val activePhase: LiveData<ProgramPhaseEntity?> = _activePhase

    private val _totalWorkouts = MutableLiveData<Int>()
    val totalWorkouts: LiveData<Int> = _totalWorkouts

    private val _currentStreak = MutableLiveData<Int>()
    val currentStreak: LiveData<Int> = _currentStreak

    private val _topPR = MutableLiveData<WorkoutLogDao.ExercisePRSummary?>()
    val topPR: LiveData<WorkoutLogDao.ExercisePRSummary?> = _topPR

    private val _macroData = MutableLiveData<MacroData>()
    val macroData: LiveData<MacroData> = _macroData

    private val _dailyIntake = MutableLiveData<DailyIntake?>()
    val dailyIntake: LiveData<DailyIntake?> = _dailyIntake

    fun loadUserData() {
        viewModelScope.launch {
            val user = repository.getUser("default_user")
            _user.postValue(user)

            val today = DateTimeUtils.getTodayStartTimestamp()
            val intake = repository.getIntakeForDate(today) ?: DailyIntake(
                date = today,
                goalCalories = 2000f,
                goalProtein = 150f,
                goalCarbs = 250f,
                goalFat = 70f,
                waterIntakeMl = 0f
            )
            _dailyIntake.postValue(intake)
            postMacroData(intake)

            val programs = repository.getAllPrograms()
            val featuredProgram = programs.firstOrNull()
            _activeProgram.postValue(featuredProgram)
            if (featuredProgram != null) {
                val phase = repository.getPhaseForWeek(featuredProgram.id, featuredProgram.currentWeek)
                _activePhase.postValue(phase)
            } else {
                _activePhase.postValue(null)
            }

            _totalWorkouts.postValue(repository.getTotalWorkoutsCount())
            _currentStreak.postValue(repository.getCurrentStreak())
            _topPR.postValue(repository.getAllExercisePRs().maxByOrNull { it.max_1rm })
        }
    }

    /** Logs water (including an individual hydration entry) and returns its exact undo. */
    suspend fun addWater(deltaMl: Float): () -> Unit {
        val (updated, log) = repository.logWater(deltaMl)
        _dailyIntake.postValue(updated)
        postMacroData(updated)
        return {
            viewModelScope.launch {
                repository.deleteWaterLog(log)
                val reverted = repository.addWaterToTodayIntake(-deltaMl)
                _dailyIntake.postValue(reverted)
                postMacroData(reverted)
            }
        }
    }

    /** Saves the new weight and returns a reversible action for undo. */
    suspend fun updateWeight(newWeight: Float): () -> Unit {
        val currentUser = repository.getUser("default_user") ?: _user.value ?: User(
            id = "default_user",
            name = "NRfit Athlete",
            age = 28,
            heightCm = 175f,
            weightKg = newWeight,
            targetWeightKg = newWeight
        )
        val updated = currentUser.copy(weightKg = newWeight)
        val measurementId = repository.insertBodyMeasurement(
            com.yourbrand.fitness.data.model.BodyMeasurement(
                date = System.currentTimeMillis(),
                type = com.yourbrand.fitness.data.model.BodyMeasurement.MeasurementType.WEIGHT,
                value = newWeight
            )
        )
        repository.insertUser(updated)
        _user.postValue(updated)
        return {
            viewModelScope.launch {
                repository.insertUser(currentUser)
                repository.deleteBodyMeasurement(measurementId)
                _user.postValue(currentUser)
                loadUserData()
            }
        }
    }

    private fun postMacroData(intake: DailyIntake) {
        _macroData.postValue(
            MacroData(
                proteinPercent = intake.getProteinPercent().coerceIn(0f, 100f),
                carbsPercent = intake.getCarbsPercent().coerceIn(0f, 100f),
                fatPercent = intake.getFatPercent().coerceIn(0f, 100f),
                calories = intake.totalCalories,
                goalCalories = intake.goalCalories,
                proteinGrams = intake.totalProtein,
                goalProtein = intake.goalProtein,
                carbsGrams = intake.totalCarbs,
                goalCarbs = intake.goalCarbs,
                fatGrams = intake.totalFat,
                goalFat = intake.goalFat,
                waterMl = intake.waterIntakeMl
            )
        )
    }
}
