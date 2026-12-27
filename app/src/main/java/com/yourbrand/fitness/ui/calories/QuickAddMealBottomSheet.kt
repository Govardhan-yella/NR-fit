package com.yourbrand.fitness.ui.calories

import com.yourbrand.fitness.FitnessApplication

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.yourbrand.fitness.R
import com.yourbrand.fitness.data.model.FoodLog
import com.yourbrand.fitness.data.model.NutritionItem
import com.yourbrand.fitness.databinding.BottomSheetQuickAddMealBinding
import com.yourbrand.fitness.di.ViewModelFactory
import com.yourbrand.fitness.util.showUndo
import kotlinx.coroutines.launch

class QuickAddMealBottomSheet : BottomSheetDialogFragment() {

    private var _binding: BottomSheetQuickAddMealBinding? = null
    private val binding get() = _binding!!
    private val viewModel: FoodEntryViewModel by viewModels {
        ViewModelFactory { FoodEntryViewModel(FitnessApplication.repository(requireContext())) }
    }
    private var selectedMealType = FoodLog.MEAL_SNACK
    private var customFoodDialog: androidx.appcompat.app.AlertDialog? = null
    private val pinnedPrefs by lazy {
        requireContext().getSharedPreferences("nrfit_quick_add_pins", Context.MODE_PRIVATE)
    }
    private val pinnedNames = mutableSetOf<String>()
    private lateinit var pinnedAdapter: QuickFoodAdapter
    private lateinit var commonAdapter: QuickFoodAdapter
    private val quickFoods = listOf(
        QuickFood("Banana", 105f, 1.3f, 27f, 0.4f, 1f, "medium"),
        QuickFood("Apple", 95f, 0.5f, 25f, 0.3f, 1f, "medium"),
        QuickFood("Egg (whole)", 78f, 6.3f, 0.6f, 5.3f, 1f, "large"),
        QuickFood("Egg Whites", 51f, 10.9f, 0.7f, 0.2f, 1f, "cup"),
        QuickFood("Chicken Breast", 165f, 31f, 0f, 3.6f, 100f, "g"),
        QuickFood("Salmon", 208f, 20f, 0f, 13f, 100f, "g"),
        QuickFood("Greek Yogurt (0%)", 59f, 10f, 3.6f, 0.4f, 100f, "g"),
        QuickFood("Cottage Cheese (2%)", 98f, 11f, 3.4f, 4.3f, 100f, "g"),
        QuickFood("Oats (dry)", 389f, 16.9f, 66f, 6.9f, 100f, "g"),
        QuickFood("Brown Rice (cooked)", 111f, 2.6f, 23f, 0.9f, 100f, "g"),
        QuickFood("Sweet Potato", 86f, 1.6f, 20f, 0.1f, 100f, "g"),
        QuickFood("Avocado", 160f, 2f, 8.5f, 14.7f, 100f, "g"),
        QuickFood("Almonds", 579f, 21f, 22f, 50f, 100f, "g"),
        QuickFood("Whey Protein", 120f, 24f, 3f, 1.5f, 30f, "g (1 scoop)"),
        QuickFood("Peanut Butter", 588f, 25f, 20f, 50f, 32f, "g (2 tbsp)"),
        QuickFood("Olive Oil", 884f, 0f, 0f, 100f, 14f, "g (1 tbsp)"),
        QuickFood("Broccoli", 34f, 2.8f, 6.6f, 0.4f, 100f, "g"),
        QuickFood("Spinach", 23f, 2.9f, 3.6f, 0.4f, 100f, "g"),
        QuickFood("Blueberries", 57f, 0.7f, 14.5f, 0.3f, 100f, "g"),
        QuickFood("White Bread", 265f, 9f, 49f, 3.2f, 1f, "slice"),
        QuickFood("Whole Wheat Bread", 247f, 13f, 41f, 4.2f, 1f, "slice"),
    )

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = BottomSheetQuickAddMealBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupMealTypeChips()
        setupQuickFoodList()
        setupCustomEntry()
    }

    private fun setupMealTypeChips() {
        binding.chipGroupMealType.setOnCheckedStateChangeListener { _, checkedIds ->
            selectedMealType = when (checkedIds.firstOrNull()) {
                R.id.chipQuickBreakfast -> FoodLog.MEAL_BREAKFAST
                R.id.chipQuickLunch -> FoodLog.MEAL_LUNCH
                R.id.chipQuickDinner -> FoodLog.MEAL_DINNER
                else -> FoodLog.MEAL_SNACK
            }
        }
    }

    private fun setupQuickFoodList() {
        pinnedNames.clear()
        pinnedNames.addAll(pinnedPrefs.getStringSet("pinned_foods", emptySet()).orEmpty())

        val onAdd: (QuickFood, Float) -> Unit = { food, quantity -> addQuickFood(food, quantity) }
        val onTogglePin: (QuickFood) -> Unit = { food -> togglePin(food) }
        val isPinned: (QuickFood) -> Boolean = { it.name in pinnedNames }

        pinnedAdapter = QuickFoodAdapter(isPinned, onAdd, onTogglePin)
        commonAdapter = QuickFoodAdapter(isPinned, onAdd, onTogglePin)

        binding.recyclerPinnedFoods.layoutManager = androidx.recyclerview.widget.LinearLayoutManager(requireContext())
        binding.recyclerPinnedFoods.adapter = pinnedAdapter
        binding.recyclerPinnedFoods.setHasFixedSize(true)

        binding.recyclerQuickFoods.layoutManager = androidx.recyclerview.widget.LinearLayoutManager(requireContext())
        binding.recyclerQuickFoods.adapter = commonAdapter
        binding.recyclerQuickFoods.setHasFixedSize(true)

        refreshQuickFoods()
    }

    private fun togglePin(food: QuickFood) {
        val added = pinnedNames.add(food.name)
        if (!added) pinnedNames.remove(food.name)
        pinnedPrefs.edit().putStringSet("pinned_foods", pinnedNames.toSet()).apply()
        refreshQuickFoods()
        Toast.makeText(
            requireContext(),
            if (added) "${food.name} pinned" else "${food.name} unpinned",
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun refreshQuickFoods() {
        val pinnedFoods = quickFoods.filter { it.name in pinnedNames }
        val commonFoods = quickFoods.filterNot { it.name in pinnedNames }
        val hasPinned = pinnedFoods.isNotEmpty()
        binding.tvPinnedHeader.visibility = if (hasPinned) View.VISIBLE else View.GONE
        binding.recyclerPinnedFoods.visibility = if (hasPinned) View.VISIBLE else View.GONE
        pinnedAdapter.submitList(pinnedFoods)
        commonAdapter.submitList(commonFoods)
    }

    private fun setupCustomEntry() {
        binding.btnCustomEntry.setOnClickListener {
            showCustomFoodDialog()
        }
    }

    private fun addQuickFood(food: QuickFood, quantity: Float) {
        lifecycleScope.launch {
            try {
                // Item stores macros per one base serving; FoodLog carries the multiplier
                val itemId = "QUICK_${food.name.replace(" ", "_").uppercase()}_${food.baseAmount.toInt()}"
                val existing = viewModel.getNutritionItem(itemId)
                val newCatalogItem: NutritionItem? = if (existing == null) {
                    NutritionItem(
                        id = itemId,
                        name = food.name,
                        servingSize = food.baseAmount,
                        servingUnit = food.unit,
                        calories = food.calories,
                        protein = food.protein,
                        carbs = food.carbs,
                        fat = food.fat
                    )
                } else null
                val item = existing ?: newCatalogItem!!

                val multiplier = quantity / food.baseAmount
                val foodLog = FoodLog(
                    nutritionItemId = item.id,
                    mealType = selectedMealType,
                    quantity = multiplier
                )
                val added = viewModel.logFood(
                    item = item,
                    foodLog = foodLog,
                    quantity = multiplier,
                    newCatalogItem = newCatalogItem
                )

                showUndo("${food.name} added to $selectedMealType") { added.undo() }
                dismiss()
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun showCustomFoodDialog() {
        val view = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_custom_food, null)
        val etName = view.findViewById<com.google.android.material.textfield.TextInputEditText>(R.id.etCustomFoodName)
        val etCalories = view.findViewById<com.google.android.material.textfield.TextInputEditText>(R.id.etCustomCalories)
        val etProtein = view.findViewById<com.google.android.material.textfield.TextInputEditText>(R.id.etCustomProtein)
        val etCarbs = view.findViewById<com.google.android.material.textfield.TextInputEditText>(R.id.etCustomCarbs)
        val etFat = view.findViewById<com.google.android.material.textfield.TextInputEditText>(R.id.etCustomFat)
        val etQuantity = view.findViewById<com.google.android.material.textfield.TextInputEditText>(R.id.etCustomQuantity)
        val etUnit = view.findViewById<com.google.android.material.textfield.TextInputEditText>(R.id.etCustomUnit)

        etQuantity.setText(getString(R.string.kt_quantity_default))
        etUnit.setText("g")

        view.findViewById<com.google.android.material.button.MaterialButton>(R.id.btnSave).setOnClickListener {
            val name = etName.text.toString().trim()
            val calories = etCalories.text.toString().toFloatOrNull() ?: 0f
            val protein = etProtein.text.toString().toFloatOrNull() ?: 0f
            val carbs = etCarbs.text.toString().toFloatOrNull() ?: 0f
            val fat = etFat.text.toString().toFloatOrNull() ?: 0f
            val quantity = etQuantity.text.toString().toFloatOrNull() ?: 100f
            val unit = etUnit.text.toString().trim().takeIf { it.isNotBlank() } ?: "g"

            if (name.isNotEmpty() && calories > 0) {
                addCustomFood(name, calories, protein, carbs, fat, quantity, unit)
            } else {
                Toast.makeText(requireContext(), "Name and calories required", Toast.LENGTH_SHORT).show()
            }
        }

        customFoodDialog = com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
            .setTitle("Custom Food Entry")
            .setView(view)
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun addCustomFood(name: String, calories: Float, protein: Float, carbs: Float, fat: Float, quantity: Float, unit: String) {
        lifecycleScope.launch {
            try {
                // Macros entered are for the given quantity; normalize to per-1-serving so
                // the FoodLog quantity multiplier keeps quantities consistent
                val nutritionItem = NutritionItem(
                    id = "CUSTOM_${name.replace(" ", "_").uppercase()}_${System.currentTimeMillis()}",
                    name = name,
                    servingSize = quantity,
                    servingUnit = unit,
                    calories = calories,
                    protein = protein,
                    carbs = carbs,
                    fat = fat
                )

                val foodLog = FoodLog(
                    nutritionItemId = nutritionItem.id,
                    mealType = selectedMealType,
                    quantity = 1f
                )
                val added = viewModel.logFood(
                    item = nutritionItem,
                    foodLog = foodLog,
                    quantity = 1f,
                    newCatalogItem = nutritionItem
                )

                showUndo("$name added to $selectedMealType") { added.undo() }
                customFoodDialog?.dismiss()
                customFoodDialog = null
                dismiss()
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    data class QuickFood(
        val name: String,
        val calories: Float,
        val protein: Float,
        val carbs: Float,
        val fat: Float,
        val baseAmount: Float,
        val unit: String
    )

    class QuickFoodAdapter(
        private val isPinned: (QuickFood) -> Boolean,
        private val onClick: (QuickFood, Float) -> Unit,
        private val onTogglePin: (QuickFood) -> Unit
    ) : androidx.recyclerview.widget.ListAdapter<QuickAddMealBottomSheet.QuickFood, QuickFoodAdapter.ViewHolder>(DIFF) {

        inner class ViewHolder(view: View) : androidx.recyclerview.widget.RecyclerView.ViewHolder(view) {
            val tvName: android.widget.TextView = view.findViewById(R.id.tvQuickFoodName)
            val tvMacros: android.widget.TextView = view.findViewById(R.id.tvQuickFoodMacros)
            val tvUnit: android.widget.TextView = view.findViewById(R.id.tvQuickFoodUnit)
            val btnAdd: com.google.android.material.button.MaterialButton = view.findViewById(R.id.btnQuickAdd)
            val btnPin: android.widget.ImageButton = view.findViewById(R.id.btnPinQuickFood)
            val etQuantity: com.google.android.material.textfield.TextInputEditText = view.findViewById(R.id.etQuickQuantity)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context).inflate(R.layout.item_quick_food, parent, false)
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val food = getItem(position)
            val pinned = isPinned(food)
            holder.tvName.text = food.name
            holder.tvMacros.text = holder.tvMacros.context.resources.getQuantityString(R.plurals.kt_macros_summary, food.calories.toInt(), food.protein.toInt(), food.carbs.toInt(), food.fat.toInt(), food.calories.toInt())
            holder.tvUnit.text = holder.tvUnit.context.getString(R.string.kt_unit_per, food.baseAmount.toInt(), food.unit)
            holder.etQuantity.setText(food.baseAmount.toString())

            holder.btnPin.setImageResource(
                if (pinned) R.drawable.ic_pin_filled_24 else R.drawable.ic_pin_24
            )
            holder.btnPin.contentDescription = holder.btnPin.context.getString(
                if (pinned) R.string.content_desc_unpin_food else R.string.content_desc_pin_food
            )
            androidx.core.widget.ImageViewCompat.setImageTintList(
                holder.btnPin,
                android.content.res.ColorStateList.valueOf(
                    androidx.core.content.ContextCompat.getColor(
                        holder.btnPin.context,
                        if (pinned) R.color.nr_primary else R.color.nr_on_surface_variant
                    )
                )
            )
            holder.btnPin.setOnClickListener { onTogglePin(food) }

            holder.btnAdd.setOnClickListener {
                val qty = holder.etQuantity.text.toString().toFloatOrNull() ?: food.baseAmount
                onClick(food, qty)
            }
        }

        companion object {
            private val DIFF = object : androidx.recyclerview.widget.DiffUtil.ItemCallback<QuickFood>() {
                override fun areItemsTheSame(oldItem: QuickFood, newItem: QuickFood): Boolean =
                    oldItem.name == newItem.name && oldItem.baseAmount == newItem.baseAmount

                override fun areContentsTheSame(oldItem: QuickFood, newItem: QuickFood): Boolean =
                    oldItem == newItem
            }
        }
    }
}