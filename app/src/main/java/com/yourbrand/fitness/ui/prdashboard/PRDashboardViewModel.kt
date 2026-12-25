package com.yourbrand.fitness.ui.prdashboard

import java.util.Locale

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yourbrand.fitness.data.repository.FitnessRepository
import com.yourbrand.fitness.data.repository.WorkoutLogDao
import com.yourbrand.fitness.util.DateTimeUtils
import kotlinx.coroutines.launch

class PRDashboardViewModel(private val repository: FitnessRepository) : ViewModel() {

    data class Summary(
        val totalPRs: Int = 0,
        val totalVolume: Float = 0f
    )

    data class PRItem(
        val exerciseId: String,
        val exerciseName: String,
        val muscleGroup: String,
        val estimatedOneRM: Float,
        val bestWeight: Float,
        val bestReps: Int,
        val date: Long,
        val totalVolume: Float = 0f
    )

    private val _summary = MutableLiveData<Summary>()
    val summary: LiveData<Summary> = _summary

    private val _prs = MutableLiveData<List<PRItem>>()
    val prs: LiveData<List<PRItem>> = _prs

    private val _muscleGroups = MutableLiveData<List<String>>()
    val muscleGroups: LiveData<List<String>> = _muscleGroups

    private val _volumeProgression = MutableLiveData<List<Pair<String, Float>>>()
    val volumeProgression: LiveData<List<Pair<String, Float>>> = _volumeProgression

    private val _oneRMProgression = MutableLiveData<List<Pair<String, Float>>>()
    val oneRMProgression: LiveData<List<Pair<String, Float>>> = _oneRMProgression

    private val _weeklyFrequency = MutableLiveData<List<Pair<String, Int>>>()
    val weeklyFrequency: LiveData<List<Pair<String, Int>>> = _weeklyFrequency

    // Cache of exerciseId -> (name, muscleGroup), used to join ExercisePRSummary rows
    private var exerciseLookup: Map<String, Pair<String, String>> = emptyMap()

    init {
        loadData()
    }

    fun refresh() {
        loadData()
    }

    private fun prItemFrom(summary: WorkoutLogDao.ExercisePRSummary, date: Long): PRItem? {
        val exercise = exerciseLookup[summary.exerciseId] ?: return null
        return PRItem(
            exerciseId = summary.exerciseId,
            exerciseName = exercise.first,
            muscleGroup = exercise.second,
            estimatedOneRM = summary.max_1rm,
            bestWeight = summary.max_weight,
            bestReps = summary.max_reps,
            date = date,
            totalVolume = summary.total_volume
        )
    }

    private suspend fun buildPrItems(muscleGroup: String?): List<PRItem> {
        val prs = repository.getAllExercisePRs()
        if (exerciseLookup.isEmpty()) {
            exerciseLookup = repository.getAllExercises()
                .associate { it.id to (it.name to it.muscleGroup) }
        }

        val items = mutableListOf<PRItem>()
        for (pr in prs) {
            val date = repository.getExercisePR(pr.exerciseId)?.pr_date ?: continue
            val item = prItemFrom(pr, date) ?: continue
            if (muscleGroup == null || item.muscleGroup.equals(muscleGroup, ignoreCase = true)) {
                items.add(item)
            }
        }
        return items.sortedByDescending { it.date }
    }

    private fun loadData() {
        viewModelScope.launch {
            // Load exercise lookup once
            exerciseLookup = repository.getAllExercises()
                .associate { it.id to (it.name to it.muscleGroup) }

            // Load PRs
            val prItems = buildPrItems(null)
            _prs.postValue(prItems)

            // Summary: one PR per exercise with a recorded 1RM
            _summary.postValue(
                Summary(
                    totalPRs = prItems.size,
                    totalVolume = repository.getAllExercisePRs().sumOf { it.max_weight.toDouble() }.toFloat()
                )
            )

            // Distinct muscle groups from the exercise catalog
            _muscleGroups.postValue(
                repository.getAllExercises().map { it.muscleGroup }.distinct().sorted()
            )

            // Volume progression (last 12 weeks) aggregated across muscle groups,
            // bucketed by calendar week
            val twelveWeeksAgo = DateTimeUtils.getTodayStartTimestamp() - 12L * 7 * 24 * 60 * 60 * 1000
            val weekly = repository.getWeeklyVolumeByMuscleGroup(twelveWeeksAgo)
            val volumeByWeek = weekly
                .groupBy { weekStartOf(it.workoutDate) }
                .map { (week, rows) -> week to rows.sumOf { it.total_volume.toDouble() }.toFloat() }
                .sortedBy { it.first }
            _volumeProgression.postValue(
                volumeByWeek.map { (week, volume) -> formatWeekLabel(week) to volume }
            )

            // Weekly frequency: distinct workout days per calendar week
            val sessionDays = weekly.map { it.workoutDate }.distinct()
            _weeklyFrequency.postValue(
                volumeByWeek.map { (week, _) ->
                    formatWeekLabel(week) to sessionDays.count { weekStartOf(it) == week }
                }
            )

            // Default 1RM progression: first PR item
            _oneRMProgression.postValue(emptyList())
            prItems.firstOrNull()?.let {
                loadOneRMProgression(it.exerciseId)
            }
        }
    }

    private fun weekStartOf(timestamp: Long): Long {
        val calendar = java.util.Calendar.getInstance()
        calendar.timeInMillis = timestamp
        calendar.set(java.util.Calendar.HOUR_OF_DAY, 0)
        calendar.set(java.util.Calendar.MINUTE, 0)
        calendar.set(java.util.Calendar.SECOND, 0)
        calendar.set(java.util.Calendar.MILLISECOND, 0)
        calendar.set(java.util.Calendar.DAY_OF_WEEK, calendar.firstDayOfWeek)
        return calendar.timeInMillis
    }

    private fun formatWeekLabel(weekStart: Long): String {
        val calendar = java.util.Calendar.getInstance()
        calendar.timeInMillis = weekStart
        val day = calendar.get(java.util.Calendar.DAY_OF_MONTH)
        val month = calendar.get(java.util.Calendar.MONTH) + 1
        return String.format(Locale.ROOT, "%d/%d", day, month)
    }

    fun filterByMuscleGroup(muscleGroup: String?) {
        viewModelScope.launch {
            _prs.postValue(buildPrItems(muscleGroup))
        }
    }

    fun loadOneRMProgression(exerciseId: String) {
        viewModelScope.launch {
            val progression = repository.getEstimated1RMProgression(exerciseId)
            _oneRMProgression.postValue(
                progression.map { point ->
                    formatWeekLabel(point.workoutDate) to point.estimated_1rm
                }
            )
        }
    }
}
