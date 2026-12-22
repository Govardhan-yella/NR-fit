package com.yourbrand.fitness.ui.calories

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Spinner
import android.widget.Toast
import androidx.lifecycle.lifecycleScope
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.textfield.TextInputEditText
import com.yourbrand.fitness.R
import com.yourbrand.fitness.data.repository.AppDatabase
import com.yourbrand.fitness.data.repository.FitnessRepository
import com.yourbrand.fitness.util.UndoFeedback
import com.yourbrand.fitness.util.showUndo
import kotlinx.coroutines.launch

class TdeeCalculatorBottomSheet : BottomSheetDialogFragment() {

    private var _binding: com.yourbrand.fitness.databinding.BottomSheetTdeeCalculatorBinding? = null
    private val binding get() = _binding!!
    private var repository: FitnessRepository? = null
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
            repository = FitnessRepository.getInstance(AppDatabase.getInstance(requireContext()))
            loadUserProfile()
        }
    }

    private fun loadUserProfile() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val user = repository?.getUser("default_user")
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

        // Mifflin-St Jeor Equation
        val bmr = if (selectedGender == "male") {
            (10 * weight) + (6.25f * height) - (5 * age) + 5f
        } else {
            (10 * weight) + (6.25f * height) - (5 * age) - 161f
        }

        val tdee = bmr * selectedActivityLevel

        val targetCalories = when (selectedGoal) {
            "lose" -> tdee - 500f
            "gain" -> tdee + 500f
            else -> tdee
        }.coerceAtLeast(1200f)

        val (proteinRatio, carbRatio, fatRatio) = when (selectedGoal) {
            "lose" -> Triple(0.35f, 0.35f, 0.30f)
            "gain" -> Triple(0.30f, 0.45f, 0.25f)
            else -> Triple(0.30f, 0.40f, 0.30f)
        }

        val targetProtein = (targetCalories * proteinRatio / 4f).toInt()
        val targetCarbs = (targetCalories * carbRatio / 4f).toInt()
        val targetFat = (targetCalories * fatRatio / 9f).toInt()

        binding.tvBmrValue.text = "${bmr.toInt()} kcal"
        binding.tvTdeeValue.text = "${tdee.toInt()} kcal"
        binding.tvTargetCaloriesValue.text = "${targetCalories.toInt()} kcal"
        binding.tvTargetProteinValue.text = "${targetProtein}g"
        binding.tvTargetCarbsValue.text = "${targetCarbs}g"
        binding.tvTargetFatValue.text = "${targetFat}g"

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
            val repo = repository ?: return@launch
            try {
                val previousIntake = repo.getIntakeForDate(
                    com.yourbrand.fitness.util.DateTimeUtils.getTodayStartTimestamp()
                )
                val existing = repo.getUser("default_user")
                repo.updateTodayGoals(
                    calories = targets.calories.toFloat(),
                    protein = targets.protein.toFloat(),
                    carbs = targets.carbs.toFloat(),
                    fat = targets.fat.toFloat()
                )

                // Persist profile stats back to the user record
                val age = binding.etAge.text.toString().toIntOrNull()
                val height = binding.etHeight.text.toString().toFloatOrNull()
                val weight = binding.etWeight.text.toString().toFloatOrNull()
                if (existing != null && age != null && height != null && weight != null) {
                    repo.updateUser(
                        existing.copy(
                            age = age,
                            heightCm = height,
                            weightKg = weight,
                            gender = selectedGender
                        )
                    )
                }

                showUndo("Targets saved!") {
                    UndoFeedback.restoreIntake(repo, previousIntake)
                    if (existing != null) repo.updateUser(existing)
                }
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
