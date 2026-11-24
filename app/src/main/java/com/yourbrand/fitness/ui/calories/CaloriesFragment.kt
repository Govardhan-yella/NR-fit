package com.yourbrand.fitness.ui.calories

import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ProgressBar
import android.widget.TextView
import com.google.android.material.card.MaterialCardView
import com.yourbrand.fitness.databinding.FragmentCaloriesBinding

class CaloriesFragment : Fragment() {

    private var _binding: FragmentCaloriesBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCaloriesBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupCaloriesUI()
    }

    private fun setupCaloriesUI() {
        // Macro tracker cards
        setupMacroCard(binding.cardCalories, binding.progressCalories, "Calories", 1800f, 2000f, "kcal")
        setupMacroCard(binding.cardProtein, binding.progressProtein, "Protein", 120f, 150f, "g")
        setupMacroCard(binding.cardCarbs, binding.progressCarbs, "Carbs", 200f, 250f, "g")
        setupMacroCard(binding.cardFat, binding.progressFat, "Fat", 65f, 80f, "g")

        // Water intake
        binding.tvWaterIntake.text = "2.5 L / 4.0 L"
        setupWaterProgress()
    }

    private fun setupWaterProgress() {
        val current = 2.5f
        val goal = 4.0f
        val percent = if (goal > 0) (current / goal) * 100 else 0f
        binding.progressWater.progress = percent.toInt().coerceAtMost(100)
    }

    private fun setupMacroCard(card: MaterialCardView,
                               progressBar: ProgressBar,
                               label: String, current: Float, goal: Float, unit: String) {
        val percent = if (goal > 0) (current / goal) * 100 else 0f
        progressBar.progress = percent.toInt().coerceAtMost(100)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}