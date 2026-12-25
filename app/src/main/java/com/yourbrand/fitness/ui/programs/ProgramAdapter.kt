package com.yourbrand.fitness.ui.programs

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.yourbrand.fitness.R
import com.yourbrand.fitness.data.model.WorkoutProgram
import com.google.android.material.card.MaterialCardView
import com.google.android.material.chip.Chip

class ProgramAdapter(
    private val onProgramClick: (WorkoutProgram) -> Unit
) : ListAdapter<WorkoutProgram, ProgramAdapter.ProgramViewHolder>(DIFF_CALLBACK) {

    companion object {
        private val DIFF_CALLBACK = object : DiffUtil.ItemCallback<WorkoutProgram>() {
            override fun areItemsTheSame(oldItem: WorkoutProgram, newItem: WorkoutProgram): Boolean {
                return oldItem.id == newItem.id
            }

            override fun areContentsTheSame(oldItem: WorkoutProgram, newItem: WorkoutProgram): Boolean {
                return oldItem == newItem
            }
        }
    }

    inner class ProgramViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvProgramName: TextView = itemView.findViewById(R.id.tvProgramName)
        val tvDescription: TextView = itemView.findViewById(R.id.tvDescription)
        val tvDuration: TextView = itemView.findViewById(R.id.tvDuration)
        val chipDifficulty: Chip = itemView.findViewById(R.id.chipDifficulty)
        val chipPremium: Chip = itemView.findViewById(R.id.chipPremium)

        init {
            itemView.setOnClickListener {
                val position = bindingAdapterPosition
                if (position != RecyclerView.NO_POSITION) {
                    onProgramClick(getItem(position))
                }
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ProgramViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_program, parent, false)
        return ProgramViewHolder(view)
    }

    override fun onBindViewHolder(holder: ProgramViewHolder, position: Int) {
        val program = getItem(position)

        holder.tvProgramName.text = program.name
        holder.tvDescription.text = program.description.ifBlank { "No description available" }
        holder.tvDuration.text = holder.tvDuration.context.resources.getQuantityString(R.plurals.kt_duration_weeks, program.durationWeeks, program.durationWeeks)

        // Set difficulty
        val difficultyText = when (program.difficultyLevel) {
            1 -> "Beginner"
            2 -> "Novice"
            3 -> "Intermediate"
            4 -> "Advanced"
            5 -> "Expert"
            else -> "Unknown"
        }
        holder.chipDifficulty.text = difficultyText
        holder.chipDifficulty.chipBackgroundColor = when (program.difficultyLevel) {
            1 -> ColorStateList.valueOf(holder.itemView.context.getColor(R.color.green_500))
            2 -> ColorStateList.valueOf(holder.itemView.context.getColor(R.color.yellow_500))
            3 -> ColorStateList.valueOf(holder.itemView.context.getColor(R.color.orange_500))
            4 -> ColorStateList.valueOf(holder.itemView.context.getColor(R.color.red_500))
            5 -> ColorStateList.valueOf(holder.itemView.context.getColor(R.color.purple_500))
            else -> ColorStateList.valueOf(holder.itemView.context.getColor(R.color.blue_500))
        }

        // Set premium badge
        holder.chipPremium.visibility = if (program.isPremium) View.VISIBLE else View.GONE
    }
}