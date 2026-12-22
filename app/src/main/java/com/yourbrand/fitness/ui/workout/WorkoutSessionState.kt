package com.yourbrand.fitness.ui.workout

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData

data class ActiveWorkoutStatus(
    val programId: String = "",
    val programName: String = "",
    val setsCompleted: Int = 0,
    val restSecondsRemaining: Int = 0,
    val isPaused: Boolean = false,
    val isActive: Boolean = false
)

/**
 * Shared session state so the persistent in-app workout pill stays synced across tabs.
 */
object WorkoutSessionState {
    private val _status = MutableLiveData(ActiveWorkoutStatus())
    val status: LiveData<ActiveWorkoutStatus> = _status

    fun start(programId: String, programName: String) {
        val current = _status.value ?: ActiveWorkoutStatus()
        if (current.isActive && current.programId == programId) return
        _status.value = ActiveWorkoutStatus(
            programId = programId,
            programName = programName,
            setsCompleted = 0,
            restSecondsRemaining = 0,
            isPaused = false,
            isActive = true
        )
    }

    fun incrementSets(addedSets: Int) {
        val current = _status.value ?: return
        if (!current.isActive) return
        _status.value = current.copy(setsCompleted = current.setsCompleted + addedSets)
    }

    fun decrementSets(removedSets: Int) {
        val current = _status.value ?: return
        if (!current.isActive) return
        _status.value = current.copy(setsCompleted = (current.setsCompleted - removedSets).coerceAtLeast(0))
    }

    fun updateRest(seconds: Int) {
        val current = _status.value ?: return
        if (!current.isActive) return
        _status.value = current.copy(restSecondsRemaining = seconds.coerceAtLeast(0))
    }

    fun setPaused(paused: Boolean) {
        val current = _status.value ?: return
        if (!current.isActive) return
        _status.value = current.copy(isPaused = paused)
    }

    fun finish() {
        _status.value = ActiveWorkoutStatus()
    }
}
