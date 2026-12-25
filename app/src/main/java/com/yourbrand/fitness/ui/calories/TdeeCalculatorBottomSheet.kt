package com.yourbrand.fitness.ui.calories

import com.yourbrand.fitness.FitnessApplication

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Spinner
import android.widget.Toast
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.yourbrand.fitness.R
import com.yourbrand.fitness.databinding.BottomSheetTdeeCalculatorBinding
import com.yourbrand.fitness.di.ViewModelFactory
import com.yourbrand.fitness.util.showUndo
import com.yourbrand.fitness.util.UndoFeedback
import kotlinx.coroutines.launch

class TdeeCalculatorBottomSheet : BottomSheetDialogFragment() {

    private var _binding: BottomSheetTdeeCalculatorBinding? = null
    private val binding get() = _binding!!
    private val viewModel: FoodEntryViewModel by viewModels {
        ViewModelFactory { FoodEntryViewModel(FitnessApplication.repository(requireContext())) }
    }
    private var selectedGender = "male"
    private var selectedActivityLevel = 1.55f
    private var selectedGoal = "maintain"
    private var calculatedTargets: Targets? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = com.yourbrand.fitness.databinding.BottomSheetTdeeCalculatorBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupSpinners()
        binding.btnCalculate.setOnClickListener { calculateTdee() }
        binding.btnSaveTargets.setOnClickListener { saveTargets() }

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val user = viewModel.getUser("default_user")
                if (user != null && _binding != null) {
                    binding.etAge.setText(user.age.toString())
                    binding.etHeight.setText(user.heightCm.toInt().toString())
                    binding.etWeight.setText(user.weightKg.toInt().toString())
                    selectedGender = user.gender.lowercase()
                    binding.spinnerGender.setSelection(if (selectedGender == "male") 0 else 1)
                }
            } catch (_: Exception) {
                // Keep defaults
            }
        }
    }

    private fun setupSpinners() {
        binding.spinnerGender.adapter = ArrayAdapter.createFromResource(
            requireContext(), R.array.gender_array, android.R.layout.simple_spinner_item
        ).also { it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item) }
        binding.spinnerGender.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                selectedGender = if (position == 0) "male" else "female"
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        binding.spinnerActivityLevel.adapter = ArrayAdapter.createFromResource(
            requireContext(), R.array.activity_level_array, android.R.layout.simple_spinner_item
        ).also { it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item) }
        binding.spinnerActivityLevel.setSelection(2) // Moderate
        binding.spinnerActivityLevel.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                selectedActivityLevel = when (position) {
                    0 -> 1.2f
                    1 -> 1.375f
                    2 -> 1.55f
                    3 -> 1.725f
                    else -> 1.9f
                }
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        binding.spinnerGoal.adapter = ArrayAdapter.createFromResource(
            requireContext(), R.array.goal_array, android.R.layout.simple_spinner_item
        ).also { it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item) }
        binding.spinnerGoal.setSelection(1) // Maintain
        binding.spinnerGoal.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                selectedGoal = when (position) {
                    0 -> "lose"
                    1 -> "maintain"
                    else -> "gain"
                }
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
    }

    private fun calculateTdee() {
        val age = binding.etAge.text.toString().toIntOrNull()
        val height = binding.etHeight.text.toString().toFloatOrNull()
        val weight = binding.etWeight.text.toString().toFloatOrNull()

        if (age == null || height == null || weight == null) {
            Toast.makeText(requireContext(), "Please fill in all fields", Toast.LENGTH_SHORT).show()
            return
        }
        if (age !in 10..100 || height !in 50f..300f || weight !in 20f..500f) {
            Toast.makeText(requireContext(), "Please enter realistic values", Toast.LENGTH_SHORT).show()
            return
        }

        val result = com.yourbrand.fitness.util.TdeeCalculator.calculate(
            com.yourbrand.fitness.util.TdeeCalculator.Input(
                age = age,
                heightCm = height,
                weightKg = weight,
                gender = selectedGender,
                activityMultiplier = selectedActivityLevel,
                goal = selectedGoal
            )
        ) ?: return

        val bmr = result.bmr
        val tdee = result.tdee
        val targetCalories = result.targetCalories
        val targetProtein = result.proteinGrams
        val targetCarbs = result.carbsGrams
        val targetFat = result.fatGrams

        binding.tvBmrValue.text = resources.getQuantityString(R.plurals.kt_kcal, bmr.toInt(), bmr.toInt())
        binding.tvTdeeValue.text = resources.getQuantityString(R.plurals.kt_kcal, tdee.toInt(), tdee.toInt())
        binding.tvTargetCaloriesValue.text = resources.getQuantityString(R.plurals.kt_kcal, targetCalories.toInt(), targetCalories.toInt())
        binding.tvTargetProteinValue.text = getString(R.string.kt_grams, targetProtein)
        binding.tvTargetCarbsValue.text = getString(R.string.kt_grams, targetCarbs)
        binding.tvTargetFatValue.text = getString(R.string.kt_grams, targetFat)

        binding.cardResults.visibility = View.VISIBLE
        binding.btnSaveTargets.visibility = View.VISIBLE

        calculatedTargets = Targets(
            calories = targetCalories.toInt(),
            protein = targetProtein,
            carbs = targetCarbs,
            fat = targetFat
        )
    }

    private fun saveTargets() {
        val targets = calculatedTargets ?: return

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val age = binding.etAge.text.toString().toIntOrNull()
                val height = binding.etHeight.text.toString().toFloatOrNull()
                val weight = binding.etWeight.text.toString().toFloatOrNull()
                val undo = viewModel.saveTdeeTargets(
                    calories = targets.calories.toFloat(),
                    protein = targets.protein.toFloat(),
                    carbs = targets.carbs.toFloat(),
                    fat = targets.fat.toFloat(),
                    age = age,
                    heightCm = height,
                    weightKg = weight,
                    gender = selectedGender
                )
                showUndo("Targets saved!") { undo() }
                dismiss()
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Error saving: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    data class Targets(
        val calories: Int,
        val protein: Int,
        val carbs: Int,
        val fat: Int
    )
}
