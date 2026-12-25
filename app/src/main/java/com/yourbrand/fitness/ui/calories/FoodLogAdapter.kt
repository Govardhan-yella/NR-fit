package com.yourbrand.fitness.ui.calories

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.yourbrand.fitness.R
import com.yourbrand.fitness.data.model.FoodLog
import com.yourbrand.fitness.data.model.NutritionItem

class FoodLogAdapter(
    private val onDeleteClick: (FoodLog) -> Unit
) : ListAdapter<FoodLogAdapter.FoodLogRow, FoodLogAdapter.FoodLogViewHolder>(DIFF) {

    data class FoodLogRow(
        val foodLog: FoodLog,
        val nutritionItem: NutritionItem?,
        val highlight: CalorieSection
    )

    inner class FoodLogViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val ivFoodIcon: ImageView = itemView.findViewById(R.id.ivFoodIcon)
        val tvFoodName: TextView = itemView.findViewById(R.id.tvFoodName)
        val tvMealType: TextView = itemView.findViewById(R.id.tvMealType)
        val tvCalories: TextView = itemView.findViewById(R.id.tvCalories)
        val tvProtein: TextView = itemView.findViewById(R.id.tvProtein)
        val tvCarbs: TextView = itemView.findViewById(R.id.tvCarbs)
        val tvFat: TextView = itemView.findViewById(R.id.tvFat)
        val btnDeleteFood: ImageView = itemView.findViewById(R.id.btnDeleteFood)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FoodLogViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_food_log, parent, false)
        return FoodLogViewHolder(view)
    }

    override fun onBindViewHolder(holder: FoodLogViewHolder, position: Int) {
        val row = getItem(position)
        val foodLog = row.foodLog
        val nutritionItem = row.nutritionItem

        val mealLabel = foodLog.mealType.lowercase().replaceFirstChar { it.uppercase() }

        if (nutritionItem != null) {
            holder.tvFoodName.text = nutritionItem.name
            holder.tvMealType.text = mealLabel

            val calories = (nutritionItem.calories * foodLog.quantity).toInt()
            val protein = (nutritionItem.protein * foodLog.quantity).toInt()
            val carbs = (nutritionItem.carbs * foodLog.quantity).toInt()
            val fat = (nutritionItem.fat * foodLog.quantity).toInt()

            holder.tvCalories.text = holder.tvCalories.context.resources.getQuantityString(R.plurals.kt_kcal, calories, calories)
            holder.tvProtein.text = holder.tvProtein.context.getString(R.string.kt_macro_p, protein)
            holder.tvCarbs.text = holder.tvCarbs.context.getString(R.string.kt_macro_c, carbs)
            holder.tvFat.text = holder.tvFat.context.getString(R.string.kt_macro_f, fat)
            applyMacroHighlight(holder, row.highlight)
            setFoodIcon(holder.ivFoodIcon, nutritionItem)
        } else {
            holder.tvFoodName.text = holder.tvFoodName.context.getString(R.string.kt_unknown_food)
            holder.tvMealType.text = mealLabel
            holder.tvCalories.text = holder.tvCalories.context.resources.getQuantityString(R.plurals.kt_kcal, 0, 0)
            holder.tvProtein.text = holder.tvProtein.context.getString(R.string.kt_macro_p, 0)
            holder.tvCarbs.text = holder.tvCarbs.context.getString(R.string.kt_macro_c, 0)
            holder.tvFat.text = holder.tvFat.context.getString(R.string.kt_macro_f, 0)
            applyMacroHighlight(holder, row.highlight)
        }

        holder.btnDeleteFood.setOnClickListener { onDeleteClick(foodLog) }
    }

    private fun applyMacroHighlight(holder: FoodLogViewHolder, section: CalorieSection) {
        val macros = listOf(holder.tvProtein, holder.tvCarbs, holder.tvFat)
        if (section == CalorieSection.ALL) {
            macros.forEach {
                it.alpha = 1f
                it.typeface = android.graphics.Typeface.DEFAULT
            }
            return
        }
        val active = when (section) {
            CalorieSection.PROTEIN -> holder.tvProtein
            CalorieSection.CARBS -> holder.tvCarbs
            CalorieSection.FAT -> holder.tvFat
            else -> null
        }
        macros.forEach {
            it.alpha = if (it == active) 1f else 0.45f
            it.typeface = if (it == active) android.graphics.Typeface.DEFAULT_BOLD else android.graphics.Typeface.DEFAULT
        }
    }

    private fun setFoodIcon(imageView: ImageView, item: NutritionItem) {
        val iconRes = when {
            item.protein >= item.carbs && item.protein >= item.fat -> R.drawable.ic_protein_small
            item.carbs >= item.protein && item.carbs >= item.fat -> R.drawable.ic_carbs_small
            else -> R.drawable.ic_fat_small
        }
        imageView.setImageResource(iconRes)
    }

    fun submitList(
        foodLogs: List<FoodLog>,
        nutritionItems: Map<String, NutritionItem>,
        highlight: CalorieSection = CalorieSection.ALL
    ) {
        submitList(foodLogs.map { FoodLogRow(it, nutritionItems[it.nutritionItemId], highlight) })
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<FoodLogRow>() {
            override fun areItemsTheSame(oldItem: FoodLogRow, newItem: FoodLogRow): Boolean =
                oldItem.foodLog.id == newItem.foodLog.id

            override fun areContentsTheSame(oldItem: FoodLogRow, newItem: FoodLogRow): Boolean =
                oldItem == newItem
        }
    }
}
