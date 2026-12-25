package com.yourbrand.fitness.appwidget

import java.util.Locale

import com.yourbrand.fitness.FitnessApplication

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.Log
import android.widget.RemoteViews
import com.yourbrand.fitness.MainActivity
import com.yourbrand.fitness.R
import com.yourbrand.fitness.util.DateTimeUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class QuickWaterWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { updateWidget(context, appWidgetManager, it) }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_ADD_250, ACTION_ADD_500 -> {
                Log.d("QuickWaterWidget", "action=${intent.action}")
                val delta = if (intent.action == ACTION_ADD_500) 500f else 250f
                val pending = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val repo = FitnessApplication.repository(context)
                        repo.logWater(delta)
                        refreshAll(context)
                        NutritionOverviewWidgetProvider.refreshAll(context)
                    } finally {
                        pending.finish()
                    }
                }
            }
        }
    }

    companion object {
        private const val ACTION_ADD_250 = "com.yourbrand.fitness.widget.ADD_WATER_250"
        private const val ACTION_ADD_500 = "com.yourbrand.fitness.widget.ADD_WATER_500"

        fun refreshAll(context: Context) {
            val mgr = AppWidgetManager.getInstance(context)
            val ids = mgr.getAppWidgetIds(ComponentName(context, QuickWaterWidgetProvider::class.java))
            ids.forEach { updateWidget(context, mgr, it) }
        }

        private fun updateWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
            val views = RemoteViews(context.packageName, R.layout.widget_quick_water)
            val openIntent = Intent(context, MainActivity::class.java).apply {
                putExtra(MainActivity.EXTRA_OPEN_TAB, R.id.calories)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openPi = PendingIntent.getActivity(
                context, 100, openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widgetWaterRoot, openPi)
            views.setOnClickPendingIntent(R.id.widgetWaterValue, openPi)
            views.setOnClickPendingIntent(R.id.widgetBtnWater250, actionPendingIntent(context, ACTION_ADD_250, 101))
            views.setOnClickPendingIntent(R.id.widgetBtnWater500, actionPendingIntent(context, ACTION_ADD_500, 102))

            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val repo = FitnessApplication.repository(context)
                    val intake = repo.getIntakeForDate(DateTimeUtils.getTodayStartTimestamp())
                    val waterL = ((intake?.waterIntakeMl ?: 0f) / 1000f)
                    val goalL = 4.0f
                    views.setTextViewText(R.id.widgetWaterValue, String.format(Locale.ROOT, "%.1f / %.1f L", waterL, goalL))
                    appWidgetManager.updateAppWidget(appWidgetId, views)
                } catch (_: Exception) {
                    views.setTextViewText(R.id.widgetWaterValue, "Open app")
                    appWidgetManager.updateAppWidget(appWidgetId, views)
                }
            }
        }

        private fun actionPendingIntent(context: Context, action: String, requestCode: Int): PendingIntent {
            val intent = Intent(context, QuickWaterWidgetProvider::class.java).apply { this.action = action }
            return PendingIntent.getBroadcast(
                context, requestCode, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

    }
}
