package com.yourbrand.fitness

import android.app.Application
import android.content.Context
import com.yourbrand.fitness.data.repository.FitnessRepository
import com.yourbrand.fitness.di.AppContainer

class FitnessApplication : Application() {

    val container: AppContainer by lazy { AppContainer(this) }

    override fun onCreate() {
        super.onCreate()
        MainActivity.applySavedTheme(this)
    }

    companion object {
        fun container(context: Context): AppContainer =
            (context.applicationContext as? FitnessApplication)?.container
                ?: AppContainer(context.applicationContext)

        fun repository(context: Context): FitnessRepository = container(context).repository
    }
}
