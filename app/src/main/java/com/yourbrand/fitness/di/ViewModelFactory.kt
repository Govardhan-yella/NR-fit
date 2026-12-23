package com.yourbrand.fitness.di

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider

/** Small factory helper to create ViewModels with their repository dependency. */
class ViewModelFactory<VM : ViewModel>(private val creator: () -> VM) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = creator() as T
}
