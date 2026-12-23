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
import com.yourbrand.fitness.ui.workout.WorkoutSessionState

class ActiveWorkoutWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { updateWidget(context, appWidgetManager, it) }
    }

    companion object {
        fun refreshAll(context: Context) {
            val mgr = AppWidgetManager.getInstance(context)
            val ids = mgr.getAppWidgetIds(ComponentName(context, ActiveWorkoutWidgetProvider::class.java))
            ids.forEach { updateWidget(context, mgr, it) }
        }

        private fun updateWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
            val views = RemoteViews(context.packageName, R.layout.widget_active_workout)
            val status = WorkoutSessionState.status.value
            val openTab = if (status?.isActive == true) R.id.programs else R.id.programs
            val intent = Intent(context, MainActivity::class.java).apply {
                putExtra(MainActivity.EXTRA_OPEN_TAB, openTab)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pi = PendingIntent.getActivity(
                context, 401, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widgetActiveRoot, pi)

            if (status?.isActive == true) {
                views.setTextViewText(R.id.widgetActiveTitle, status.programName.ifBlank { "Active session" })
                val rest = if (status.restSecondsRemaining > 0) " • Rest ${status.restSecondsRemaining}s" else ""
                val paused = if (status.isPaused) " • Paused" else ""
                views.setTextViewText(R.id.widgetActiveStatus, "${status.setsCompleted} sets logged$rest$paused")
            } else {
                views.setTextViewText(R.id.widgetActiveTitle, "No active session")
                views.setTextViewText(R.id.widgetActiveStatus, "Tap to open Programs")
            }
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
