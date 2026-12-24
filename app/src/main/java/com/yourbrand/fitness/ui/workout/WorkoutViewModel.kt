package com.yourbrand.fitness.ui.workout

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yourbrand.fitness.data.model.Exercise
import com.yourbrand.fitness.data.model.WorkoutLog
import com.yourbrand.fitness.data.repository.FitnessRepository
import kotlinx.coroutines.launch

class WorkoutViewModel(private val repository: FitnessRepository) : ViewModel() {

    data class ExercisesUiState(
        val exercises: List<Exercise> = emptyList(),
        val hints: Map<String, String> = emptyMap(),
        val loaded: Boolean = false
    )

    data class LogResult(
        val savedLogs: List<WorkoutLog>,
        val bestNewOneRM: Float,
        val previousBest: Float,
        val exerciseName: String,
        val setCount: Int
    )

    private val _exercisesState = MutableLiveData(ExercisesUiState())
    val exercisesState: LiveData<ExercisesUiState> = _exercisesState

    private val _error = MutableLiveData<String?>()
    val error: LiveData<String?> = _error

    fun loadExercises() {
        viewModelScope.launch {
            try {
                val exercises = repository.getAllExercises()
                val hints = mutableMapOf<String, String>()
                for (ex in exercises) {
                    val recent = repository.getRecentLogsForExercise(ex.id, 1).firstOrNull()
                    if (recent != null && recent.weight > 0f) {
                        hints[ex.id] = "Prev: ${recent.weight.toInt()}kg × ${recent.reps}"
                    }
                }
                _exercisesState.postValue(ExercisesUiState(exercises = exercises, hints = hints, loaded = true))
                _error.postValue(null)
            } catch (e: Exception) {
                _error.postValue(e.message)
            }
        }
    }

    suspend fun logExercise(
        exercise: Exercise,
        sets: List<WorkoutFragment.SetLog>,
        programId: String
    ): LogResult {
        val previousBest = repository.getExercisePR(exercise.id)?.max_1rm ?: 0f
        val workoutDate = System.currentTimeMillis()
        val logs = sets.map { set ->
            WorkoutLog(
                id = 0,
                programId = programId,
                workoutDate = workoutDate,
                exerciseId = exercise.id,
                setNumber = set.setNumber,
                reps = set.reps,
                weight = set.weight,
                isWarmup = set.isWarmup,
                notes = set.setTypeNote
            )
        }
        val savedLogs = repository.insertWorkoutLogsReturningIds(logs)
        val bestNewOneRM = savedLogs.mapNotNull { it.estimatedOneRM }.maxOrNull() ?: 0f
        return LogResult(
            savedLogs = savedLogs,
            bestNewOneRM = bestNewOneRM,
            previousBest = previousBest,
            exerciseName = exercise.name,
            setCount = sets.size
        )
    }

    suspend fun undoLoggedSets(savedLogs: List<WorkoutLog>) {
        repository.deleteWorkoutLogs(savedLogs)
    }
}
