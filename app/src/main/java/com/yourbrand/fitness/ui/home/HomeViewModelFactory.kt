package com.yourbrand.fitness.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.yourbrand.fitness.data.repository.FitnessRepository

class HomeViewModelFactory(private val repositoryProvider: () -> FitnessRepository) :
    ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(HomeViewModel::class.java)) {
            return HomeViewModel(repositoryProvider()) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}