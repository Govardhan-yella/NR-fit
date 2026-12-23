package com.yourbrand.fitness.ui.calories

import androidx.navigation.fragment.findNavController
import com.yourbrand.fitness.FitnessApplication

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.yourbrand.fitness.R
import com.yourbrand.fitness.data.model.DailyIntake
import com.yourbrand.fitness.data.model.FoodLog
import com.yourbrand.fitness.data.model.NutritionItem
import com.yourbrand.fitness.databinding.FragmentAddFoodManualBinding
import com.yourbrand.fitness.util.DateTimeUtils
import com.yourbrand.fitness.util.UndoActions
import com.yourbrand.fitness.util.showUndo
import kotlinx.coroutines.launch
import java.util.UUID

class AddFoodManualFragment : Fragment() {

    private var _binding: FragmentAddFoodManualBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAddFoodManualBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupUnitSpinner()
        setupMealSpinner()
        setupSaveButton()
    }

    private fun setupUnitSpinner() {
        val units = listOf("g", "ml", "pieces", "cups", "tbsp", "tsp", "oz", "lb")
        val adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, units)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.spinnerUnit.adapter = adapter
    }

    private fun setupMealSpinner() {
        val meals = listOf(
            getString(R.string.meal_breakfast),
            getString(R.string.meal_lunch),
            getString(R.string.meal_dinner),
            getString(R.string.meal_snack),
            getString(R.string.meal_pre_workout),
            getString(R.string.meal_post_workout)
        )
        val adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, meals)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.spinnerMeal.adapter = adapter
    }

    private fun setupSaveButton() {
        binding.btnSaveFood.setOnClickListener {
            saveFoodItem()
        }
    }

    private fun saveFoodItem() {
        if (!validate()) {
            return
        }

        val foodItem = createFoodItem()

        lifecycleScope.launch {
            try {
                val database = FitnessApplication.container(requireContext()).database
                val repository = FitnessApplication.repository(requireContext())

                val existingItem = repository.searchNutritionItems(foodItem.name).firstOrNull { it.name.equals(foodItem.name, ignoreCase = true) }
                val itemToUse = existingItem ?: foodItem

                val mealType = binding.spinnerMeal.selectedItem.toString()
                val quantity = 1f
                val foodLog = FoodLog(
                    nutritionItemId = itemToUse.id,
                    mealType = mealType,
                    quantity = quantity,
                    loggedAt = System.currentTimeMillis()
                )
                val result = UndoActions.logFood(
                    repository = repository,
                    item = itemToUse,
                    foodLog = foodLog,
                    quantity = quantity,
                    newCatalogItem = if (existingItem == null) foodItem else null
                )

                showUndo("${itemToUse.name} logged") { result.undo() }
                findNavController().popBackStack()
            } catch (e: java.sql.SQLException) {
                Toast.makeText(requireContext(), "Database error: ${e.message}", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Unexpected error: ${e.message}", Toast.LENGTH_SHORT).show()
                android.util.Log.e("AddFoodManualFragment", "saveFoodItem failed", e)
            }
        }
    }

    /**
     * Inline validation for the manual food entry form.
     * Clears any previous TextInputLayout errors, then reports invalid fields
     * directly on their layout using the error state.
     *
     * @return true when all required fields are present and no numeric value is negative.
     */
    private fun validate(): Boolean {
        // Clear previous inline errors before re-validating
        listOf(
            binding.layoutFoodName,
            binding.layoutServingSize,
            binding.layoutCalories,
            binding.layoutProtein,
            binding.layoutCarbs,
            binding.layoutFat,
            binding.layoutFiber,
            binding.layoutSugar,
            binding.layoutSodium,
            binding.layoutCholesterol,
            binding.layoutCalcium,
            binding.layoutIron,
            binding.layoutVitaminA,
            binding.layoutVitaminC,
            binding.layoutPotassium,
            binding.layoutSaturatedFat,
            binding.layoutTransFat,
            binding.layoutAddedSugar
        ).forEach { it.error = null }

        var valid = true

        // Food name is required
        if (binding.etFoodName.text.toString().trim().isBlank()) {
            binding.layoutFoodName.error = getString(R.string.error_food_name_required)
            binding.etFoodName.requestFocus()
            valid = false
        }

        // Numeric values must not be negative
        val numericFields = mapOf(
            binding.layoutServingSize to binding.etServingSize.text.toString().toFloatOrNull(),
            binding.layoutCalories to binding.etCalories.text.toString().toFloatOrNull(),
            binding.layoutProtein to binding.etProtein.text.toString().toFloatOrNull(),
            binding.layoutCarbs to binding.etCarbs.text.toString().toFloatOrNull(),
            binding.layoutFat to binding.etFat.text.toString().toFloatOrNull(),
            binding.layoutFiber to binding.etFiber.text.toString().toFloatOrNull(),
            binding.layoutSugar to binding.etSugar.text.toString().toFloatOrNull(),
            binding.layoutSodium to binding.etSodium.text.toString().toFloatOrNull(),
            binding.layoutCholesterol to binding.etCholesterol.text.toString().toFloatOrNull(),
            binding.layoutCalcium to binding.etCalcium.text.toString().toFloatOrNull(),
            binding.layoutIron to binding.etIron.text.toString().toFloatOrNull(),
            binding.layoutVitaminA to binding.etVitaminA.text.toString().toFloatOrNull(),
            binding.layoutVitaminC to binding.etVitaminC.text.toString().toFloatOrNull(),
            binding.layoutPotassium to binding.etPotassium.text.toString().toFloatOrNull(),
            binding.layoutSaturatedFat to binding.etSaturatedFat.text.toString().toFloatOrNull(),
            binding.layoutTransFat to binding.etTransFat.text.toString().toFloatOrNull(),
            binding.layoutAddedSugar to binding.etAddedSugar.text.toString().toFloatOrNull()
        )

        numericFields.forEach { (layout, value) ->
            if (value != null && value < 0f) {
                layout.error = getString(R.string.error_value_negative)
                if (valid) {
                    layout.editText?.requestFocus()
                    valid = false
                }
            }
        }

        return valid
    }

    private fun createFoodItem(): NutritionItem {
        val name = binding.etFoodName.text.toString().trim()
        val servingSize = binding.etServingSize.text.toString().toFloatOrNull() ?: 0f
        val unit = binding.spinnerUnit.selectedItem.toString()

        return NutritionItem(
            id = UUID.randomUUID().toString(),
            name = name,
            servingSize = servingSize,
            servingUnit = unit,
            calories = binding.etCalories.text.toString().toFloatOrNull() ?: 0f,
            protein = binding.etProtein.text.toString().toFloatOrNull() ?: 0f,
            carbs = binding.etCarbs.text.toString().toFloatOrNull() ?: 0f,
            fat = binding.etFat.text.toString().toFloatOrNull() ?: 0f,
            fiber = binding.etFiber.text.toString().toFloatOrNull() ?: 0f,
            sugar = binding.etSugar.text.toString().toFloatOrNull() ?: 0f,
            sodium = binding.etSodium.text.toString().toFloatOrNull() ?: 0f,
            calcium = binding.etCalcium.text.toString().toFloatOrNull() ?: 0f,
            iron = binding.etIron.text.toString().toFloatOrNull() ?: 0f,
            vitaminA = binding.etVitaminA.text.toString().toFloatOrNull() ?: 0f,
            vitaminC = binding.etVitaminC.text.toString().toFloatOrNull() ?: 0f,
            potassium = binding.etPotassium.text.toString().toFloatOrNull() ?: 0f,
            cholesterol = binding.etCholesterol.text.toString().toFloatOrNull() ?: 0f,
            saturatedFat = binding.etSaturatedFat.text.toString().toFloatOrNull() ?: 0f,
            transFat = binding.etTransFat.text.toString().toFloatOrNull() ?: 0f,
            addedSugar = binding.etAddedSugar.text.toString().toFloatOrNull() ?: 0f
        )
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}