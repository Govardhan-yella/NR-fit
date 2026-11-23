package com.yourbrand.fitness.ui.home

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yourbrand.fitness.data.model.User
import com.yourbrand.fitness.data.repository.FitnessRepository
import kotlinx.coroutines.launch

class HomeViewModel(private val repository: FitnessRepository) : ViewModel() {

    private val _user = MutableLiveData<User?>()
    val user: LiveData<User?> = _user

    private val _nextWorkout = MutableLiveData<String?>()
    val nextWorkout: LiveData<String?> = _nextWorkout

    private val _totalWorkouts = MutableLiveData<Int>()
    val totalWorkouts: LiveData<Int> = _totalWorkouts

    private val _currentStreak = MutableLiveData<Int>()
    val currentStreak: LiveData<Int> = _currentStreak

    fun loadUserData() {
        viewModelScope.launch {
            val user = repository.getUser("default_user")
            _user.postValue(user)
            _totalWorkouts.postValue(0)
            _currentStreak.postValue(0)
        }
    }

    fun getNextWorkout() {
        viewModelScope.launch {
            // TODO: Get next scheduled workout from user's program progress
            _nextWorkout.postValue(null)
        }
    }

    fun updateWeight(newWeight: Float) {
        viewModelScope.launch {
            val currentUser = _user.value
            if (currentUser != null) {
                repository.updateUser(currentUser.copy(weightKg = newWeight))
                _user.postValue(currentUser.copy(weightKg = newWeight))
            }
        }
    }
}