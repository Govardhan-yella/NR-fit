package com.yourbrand.fitness.util

import android.util.Log
import android.view.View
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.google.android.material.snackbar.BaseTransientBottomBar
import com.google.android.material.snackbar.Snackbar
import com.yourbrand.fitness.R
import com.yourbrand.fitness.appwidget.WidgetRefresh
import com.yourbrand.fitness.data.model.DailyIntake
import com.yourbrand.fitness.data.model.FoodLog
import com.yourbrand.fitness.data.model.NutritionItem
import com.yourbrand.fitness.data.repository.FitnessRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Shows a themed Snackbar with an UNDO action for data-changing actions.
 * The snackbar is anchored above the bottom navigation when available.
 */
object UndoFeedback {
    private val undoScope = CoroutineScope(Dispatchers.Main.immediate + SupervisorJob())

    fun show(
        view: View,
        message: String,
        onUndo: () -> Unit,
        @BaseTransientBottomBar.Duration duration: Int = Snackbar.LENGTH_LONG
    ) {
        val context = view.context
        WidgetRefresh.refreshAll(context.applicationContext)
        val snackbar = Snackbar.make(view, message, duration)
        snackbar.setAction("UNDO") {
            NRfitMotion.haptic(view)
            onUndo()
            WidgetRefresh.refreshAll(context.applicationContext)
        }
        snackbar.setActionTextColor(ContextCompat.getColor(context, R.color.nr_primary))
        snackbar.setBackgroundTint(ContextCompat.getColor(context, R.color.nr_on_surface))
        snackbar.setTextColor(ContextCompat.getColor(context, R.color.nr_surface))
        val nav = view.rootView.findViewById<View?>(R.id.bottom_nav)
        if (nav != null && nav.isShown) {
            snackbar.anchorView = nav
        }
        snackbar.show()
    }

    /** Shows an undo snackbar hosted by the activity so it survives fragment navigation/dismissal. */
    fun showUndo(fragment: Fragment, message: String, undo: suspend () -> Unit) {
        val host = fragment.activity?.findViewById<View>(R.id.coordinator) ?: fragment.requireView()
        show(host, message, onUndo = {
            undoScope.launch {
                try {
                    undo()
                } catch (e: Exception) {
                    Log.e("UndoFeedback", "Undo failed: $message", e)
                }
            }
        })
    }

    /** Restores an exact daily intake snapshot, or deletes today's row if none existed. */
    suspend fun restoreIntake(repository: FitnessRepository, previousIntake: DailyIntake?) {
        if (previousIntake != null) {
            repository.insertDailyIntake(previousIntake)
        } else {
            repository.deleteTodayIntake()
        }
    }
}

/** Convenience extension so any Fragment can offer undo on a data change. */
fun Fragment.showUndo(message: String, undo: suspend () -> Unit) =
    UndoFeedback.showUndo(this, message, undo)

/** Shared insert + exact undo snapshot for every "add food" entry point. */
object UndoActions {
    data class FoodAddResult(val foodLog: FoodLog, val undo: suspend () -> Unit)

    suspend fun logFood(
        repository: FitnessRepository,
        item: NutritionItem,
        foodLog: FoodLog,
        quantity: Float,
        newCatalogItem: NutritionItem? = null
    ): FoodAddResult {
        val previousIntake = repository.getIntakeForDate(DateTimeUtils.getTodayStartTimestamp())
        if (newCatalogItem != null) {
            repository.insertNutritionItem(newCatalogItem)
        }
        val savedLog = repository.insertFoodLogReturningId(foodLog)
        repository.addNutritionToTodayIntake(item, quantity)
        return FoodAddResult(savedLog) {
            repository.deleteFoodLog(savedLog)
            if (newCatalogItem != null) {
                repository.deleteNutritionItem(newCatalogItem)
            }
            UndoFeedback.restoreIntake(repository, previousIntake)
        }
    }
}
