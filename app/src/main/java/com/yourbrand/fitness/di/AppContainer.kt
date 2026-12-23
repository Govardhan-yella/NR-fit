package com.yourbrand.fitness.di

import android.content.Context
import com.yourbrand.fitness.data.repository.AppDatabase
import com.yourbrand.fitness.data.repository.FitnessRepository

/**
 * Single service locator for shared data dependencies.
 * UI layers obtain the repository through [FitnessApplication] instead of constructing
 * database/repository instances directly.
 */
class AppContainer(context: Context) {
    val database: AppDatabase by lazy { AppDatabase.getInstance(context) }
    val repository: FitnessRepository by lazy { FitnessRepository.getInstance(database) }
}
