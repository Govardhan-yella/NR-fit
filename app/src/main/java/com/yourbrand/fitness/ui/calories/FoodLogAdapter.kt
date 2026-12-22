package com.yourbrand.fitness.ui.calories

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.yourbrand.fitness.R
import com.yourbrand.fitness.data.model.FoodLog
import com.yourbrand.fitness.data.model.NutritionItem

class FoodLogAdapter(
    private val onDeleteClick: (FoodLog) -> Unit
) : RecyclerView.Adapter<FoodLogAdapter.FoodLogViewHolder>() {

    private var foodLogs: List<FoodLog> = emptyList()
    private var nutritionItems: Map<String, NutritionItem> = emptyMap()
    private var highlight: CalorieSection = CalorieSection.ALL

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
        val foodLog = foodLogs[position]
        val nutritionItem = nutritionItems[foodLog.nutritionItemId]

        if (nutritionItem != null) {
            // Set food name
            holder.tvFoodName.text = nutritionItem.name

            // Set meal type
            holder.tvMealType.text = foodLog.mealType

            // Calculate nutrition values based on quantity
            val calories = (nutritionItem.calories * foodLog.quantity).toInt()
            val protein = (nutritionItem.protein * foodLog.quantity).toInt()
            val carbs = (nutritionItem.carbs * foodLog.quantity).toInt()
            val fat = (nutritionItem.fat * foodLog.quantity).toInt()

            // Set calories
            holder.tvCalories.text = "${calories} kcal"

            // Set macros
            holder.tvProtein.text = "${protein}g P"
            holder.tvCarbs.text = "${carbs}g C"
            holder.tvFat.text = "${fat}g F"
            applyMacroHighlight(holder, highlight)

            // Set food icon based on dominant macro
            setFoodIcon(holder.ivFoodIcon, nutritionItem)

            // Set delete button click listener
            holder.btnDeleteFood.setOnClickListener {
                onDeleteClick(foodLog)
            }
        } else {
            // Fallback if nutrition item not found
            holder.tvFoodName.text = "Unknown Food"
            holder.tvMealType.text = foodLog.mealType
            holder.tvCalories.text = "0 kcal"
            holder.tvProtein.text = "0g P"
            holder.tvCarbs.text = "0g C"
            holder.tvFat.text = "0g F"
        }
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
        // Determine icon based on dominant macro
        val iconRes = when {
            item.protein >= item.carbs && item.protein >= item.fat -> R.drawable.ic_protein_small
            item.carbs >= item.protein && item.carbs >= item.fat -> R.drawable.ic_carbs_small
            else -> R.drawable.ic_fat_small
        }
        imageView.setImageResource(iconRes)
    }

    override fun getItemCount(): Int = foodLogs.size

    fun submitList(
        foodLogs: List<FoodLog>,
        nutritionItems: Map<String, NutritionItem>,
        highlight: CalorieSection = CalorieSection.ALL
    ) {
        this.foodLogs = foodLogs
        this.nutritionItems = nutritionItems
        this.highlight = highlight
        notifyDataSetChanged()
    }
}