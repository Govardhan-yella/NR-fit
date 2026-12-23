package com.yourbrand.fitness.ui.programs

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yourbrand.fitness.data.model.WorkoutProgram
import com.yourbrand.fitness.data.repository.FitnessRepository
import kotlinx.coroutines.launch

class ProgramListViewModel(private val repository: FitnessRepository) : ViewModel() {

    private val _programs = MutableLiveData<List<WorkoutProgram>>(emptyList())
    val programs: LiveData<List<WorkoutProgram>> = _programs

    private val _error = MutableLiveData<String?>()
    val error: LiveData<String?> = _error

    fun loadPrograms() {
        viewModelScope.launch {
            try {
                _programs.postValue(repository.getAllPrograms())
                _error.postValue(null)
            } catch (e: Exception) {
                _error.postValue(e.message)
            }
        }
    }
}
