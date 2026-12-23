package com.yourbrand.fitness.ui.profile

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yourbrand.fitness.data.model.User
import com.yourbrand.fitness.data.repository.FitnessRepository
import kotlinx.coroutines.launch

class ProfileViewModel(private val repository: FitnessRepository) : ViewModel() {

    companion object {
        const val DEFAULT_USER_ID = "default_user"
    }

    private val _user = MutableLiveData<User?>()
    val user: LiveData<User?> = _user

    private val _error = MutableLiveData<String?>()
    val error: LiveData<String?> = _error

    fun loadUser() {
        viewModelScope.launch {
            try {
                val found = repository.getUser(DEFAULT_USER_ID)
                _user.postValue(found ?: createDefaultUser())
                _error.postValue(null)
            } catch (e: Exception) {
                _error.postValue(e.message)
            }
        }
    }

    private suspend fun createDefaultUser(): User {
        val user = User(
            id = DEFAULT_USER_ID,
            name = "NRfit Athlete",
            age = 30,
            heightCm = 175f,
            weightKg = 75f,
            targetWeightKg = 70f
        )
        repository.insertUser(user)
        return user
    }
}
