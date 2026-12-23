package com.yourbrand.fitness.appwidget

import android.content.Context

/** Refreshes all NRfit home-screen widgets after data or workout state changes. */
object WidgetRefresh {
    fun refreshAll(context: Context) {
        QuickWaterWidgetProvider.refreshAll(context)
        NutritionOverviewWidgetProvider.refreshAll(context)
        ActiveWorkoutWidgetProvider.refreshAll(context)
    }
}
