package com.yourbrand.fitness.ui.calories

import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import com.yourbrand.fitness.databinding.FragmentAddFoodManualBinding
import com.yourbrand.fitness.data.model.NutritionItem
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
            "Breakfast",
            "Lunch",
            "Dinner",
            "Snack",
            "Pre-Workout",
            "Post-Workout"
        )
        val adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, meals)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.spinnerMeal.adapter = adapter
    }

    private fun setupSaveButton() {
        binding.btnSaveFood.setOnClickListener {
            val foodItem = createFoodItem()
            // TODO: Save to database
            // TODO: Add to daily intake
            parentFragmentManager.popBackStack()
        }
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