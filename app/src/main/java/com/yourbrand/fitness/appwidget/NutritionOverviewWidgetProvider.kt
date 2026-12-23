package com.yourbrand.fitness.appwidget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.yourbrand.fitness.MainActivity
import com.yourbrand.fitness.R
import com.yourbrand.fitness.data.repository.AppDatabase
import com.yourbrand.fitness.data.repository.FitnessRepository
import com.yourbrand.fitness.util.DateTimeUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.math.max

class NutritionOverviewWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { updateWidget(context, appWidgetManager, it) }
    }

    companion object {
        fun refreshAll(context: Context) {
            val mgr = AppWidgetManager.getInstance(context)
            val ids = mgr.getAppWidgetIds(ComponentName(context, NutritionOverviewWidgetProvider::class.java))
            ids.forEach { updateWidget(context, mgr, it) }
        }

        private fun updateWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
            val views = RemoteViews(context.packageName, R.layout.widget_nutrition_overview)
            val openIntent = Intent(context, MainActivity::class.java).apply {
                putExtra(MainActivity.EXTRA_OPEN_TAB, R.id.calories)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pi = PendingIntent.getActivity(
                context, 201, openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widgetNutritionRoot, pi)

            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val repo = FitnessRepository.getInstance(AppDatabase.getInstance(context))
                    val intake = repo.getIntakeForDate(DateTimeUtils.getTodayStartTimestamp())
                    val calories = intake?.totalCalories?.toInt() ?: 0
                    val goal = intake?.goalCalories?.toInt() ?: 2000
                    val p = intake?.totalProtein?.toInt() ?: 0
                    val c = intake?.totalCarbs?.toInt() ?: 0
                    val f = intake?.totalFat?.toInt() ?: 0
                    views.setTextViewText(R.id.widgetCaloriesValue, "$calories / $goal kcal")
                    views.setTextViewText(R.id.widgetMacrosValue, "P ${p}g  C ${c}g  F ${f}g")
                    views.setTextViewText(R.id.widgetCaloriesRemaining, "${max(goal - calories, 0)} left")
                    appWidgetManager.updateAppWidget(appWidgetId, views)
                } catch (_: Exception) {
                    views.setTextViewText(R.id.widgetCaloriesValue, "Open NRfit")
                    appWidgetManager.updateAppWidget(appWidgetId, views)
                }
            }
        }
    }
}
