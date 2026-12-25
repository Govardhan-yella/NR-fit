package com.yourbrand.fitness.ui.workout

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.yourbrand.fitness.R
import com.yourbrand.fitness.data.model.Exercise

class WorkoutExerciseAdapter(
    private val exercises: List<Exercise>,
    private val previousHints: Map<String, String> = emptyMap(),
    private val onExerciseComplete: (Exercise, List<WorkoutFragment.SetLog>) -> Unit
) : RecyclerView.Adapter<WorkoutExerciseAdapter.ExerciseViewHolder>() {

    private val setTypes = listOf("Normal", "Warmup", "Drop")

    inner class ExerciseViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvExerciseName: TextView = itemView.findViewById(R.id.tvExerciseName)
        val tvMuscleGroup: TextView = itemView.findViewById(R.id.tvMuscleGroup)
        val tvPreviousHint: TextView = itemView.findViewById(R.id.tvPreviousHint)
        val btnSet1Type: TextView = itemView.findViewById(R.id.btnSet1Type)
        val btnSet2Type: TextView = itemView.findViewById(R.id.btnSet2Type)
        val btnSet3Type: TextView = itemView.findViewById(R.id.btnSet3Type)
        val etSet1Reps: TextInputEditText = itemView.findViewById(R.id.etSet1Reps)
        val etSet1Weight: TextInputEditText = itemView.findViewById(R.id.etSet1Weight)
        val etSet2Reps: TextInputEditText = itemView.findViewById(R.id.etSet2Reps)
        val etSet2Weight: TextInputEditText = itemView.findViewById(R.id.etSet2Weight)
        val etSet3Reps: TextInputEditText = itemView.findViewById(R.id.etSet3Reps)
        val etSet3Weight: TextInputEditText = itemView.findViewById(R.id.etSet3Weight)
        val btnComplete: MaterialButton = itemView.findViewById(R.id.btnCompleteSet)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ExerciseViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_exercise_set, parent, false)
        return ExerciseViewHolder(view)
    }

    override fun onBindViewHolder(holder: ExerciseViewHolder, position: Int) {
        val exercise = exercises[position]

        holder.tvExerciseName.text = exercise.name
        holder.tvMuscleGroup.text = holder.tvMuscleGroup.context.getString(R.string.kt_muscle_equipment, exercise.muscleGroup, exercise.equipment)
        holder.tvPreviousHint.text = previousHints[exercise.id] ?: "First time"

        setupSetTypeToggle(holder.btnSet1Type)
        setupSetTypeToggle(holder.btnSet2Type)
        setupSetTypeToggle(holder.btnSet3Type)

        holder.etSet1Reps.setText("")
        holder.etSet1Weight.setText("")
        holder.etSet2Reps.setText("")
        holder.etSet2Weight.setText("")
        holder.etSet3Reps.setText("")
        holder.etSet3Weight.setText("")
        holder.btnComplete.text = holder.btnComplete.context.getString(R.string.ui_log_sets_start_rest)

        holder.btnComplete.setOnClickListener {
            val sets = mutableListOf<WorkoutFragment.SetLog>()
            collectSet(1, holder.btnSet1Type.text.toString(), holder.etSet1Reps, holder.etSet1Weight, sets)
            collectSet(2, holder.btnSet2Type.text.toString(), holder.etSet2Reps, holder.etSet2Weight, sets)
            collectSet(3, holder.btnSet3Type.text.toString(), holder.etSet3Reps, holder.etSet3Weight, sets)

            if (sets.isNotEmpty()) {
                holder.btnComplete.text = holder.btnComplete.context.resources.getQuantityString(R.plurals.kt_logged_sets, sets.size, sets.size)
            }
            onExerciseComplete(exercise, sets)
        }
    }

    private fun setupSetTypeToggle(view: TextView) {
        view.text = setTypes[0]
        view.setTextColor(ContextCompat.getColor(view.context, R.color.nr_on_surface_variant))
        view.setOnClickListener {
            val currentIdx = setTypes.indexOf(view.text.toString()).coerceAtLeast(0)
            val next = setTypes[(currentIdx + 1) % setTypes.size]
            view.text = next
            val colorRes = when (next) {
                "Warmup" -> R.color.warning
                "Drop" -> R.color.nr_primary
                else -> R.color.nr_on_surface_variant
            }
            view.setTextColor(ContextCompat.getColor(view.context, colorRes))
        }
    }

    private fun collectSet(
        setNumber: Int,
        setType: String,
        etReps: TextInputEditText,
        etWeight: TextInputEditText,
        out: MutableList<WorkoutFragment.SetLog>
    ) {
        val reps = etReps.text.toString().toIntOrNull() ?: 0
        val weight = etWeight.text.toString().toFloatOrNull() ?: 0f
        if (reps > 0 || weight > 0f) {
            out.add(
                WorkoutFragment.SetLog(
                    setNumber = setNumber,
                    reps = reps,
                    weight = weight,
                    isWarmup = setType == "Warmup",
                    setTypeNote = if (setType == "Drop") "Drop Set" else null
                )
            )
        }
    }

    override fun getItemCount(): Int = exercises.size
}
