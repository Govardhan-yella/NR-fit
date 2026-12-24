package com.yourbrand.fitness.ui.progress

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yourbrand.fitness.data.model.BodyMeasurement
import com.yourbrand.fitness.data.repository.FitnessRepository
import kotlinx.coroutines.launch

class ProgressViewModel(private val repository: FitnessRepository) : ViewModel() {

    data class ProgressUiState(
        val weightHistory: List<BodyMeasurement> = emptyList(),
        val caloriePoints: List<Pair<Long, Float>> = emptyList(),
        val totalWorkouts: Int = 0,
        val intakeDays: Int = 0,
        val loaded: Boolean = false
    )

    private val _uiState = MutableLiveData(ProgressUiState())
    val uiState: LiveData<ProgressUiState> = _uiState

    private val _error = MutableLiveData<String?>()
    val error: LiveData<String?> = _error

    fun loadProgress() {
        viewModelScope.launch {
            try {
                val weightHistory = repository.getWeightHistory()
                val recentIntakes = repository.getRecentIntakes(30)
                val totalWorkouts = repository.getTotalWorkoutsCount()
                _uiState.postValue(
                    ProgressUiState(
                        weightHistory = weightHistory,
                        caloriePoints = recentIntakes.map { it.date to it.totalCalories },
                        totalWorkouts = totalWorkouts,
                        intakeDays = recentIntakes.size,
                        loaded = true
                    )
                )
                _error.postValue(null)
            } catch (e: Exception) {
                _error.postValue(e.message)
            }
        }
    }
}
