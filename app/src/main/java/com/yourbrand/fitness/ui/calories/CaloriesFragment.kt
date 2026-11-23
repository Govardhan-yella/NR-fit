package com.yourbrand.fitness.ui.calories

import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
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
        setupCameraCapture()
    }

    private fun setupCaloriesUI() {
        // Macro tracker cards
        setupMacroCard(binding.cardCalories, "Calories", 1800f, 2000f, "kcal")
        setupMacroCard(binding.cardProtein, "Protein", 120f, 150f, "g")
        setupMacroCard(binding.cardCarbs, "Carbs", 200f, 250f, "g")
        setupMacroCard(binding.cardFat, "Fat", 60f, 70f, "g")

        // Water intake
        binding.tvWaterIntake.text = "2.5 L / ${2.5 + 1.5} L"

        // Quick add buttons
        binding.btnAddFood.setOnClickListener {
            // TODO: Open food search/add screen
        }

        binding.btnCameraScan.setOnClickListener {
            // TODO: Open camera for image-based food recognition
        }
    }

    private fun setupMacroCard(card: com.google.android.material.card.MaterialCardView,
                               label: String, current: Float, goal: Float, unit: String) {
        val percent = if (goal > 0) (current / goal) * 100 else 0f
        val progressBar = card.findViewById<com.google.android.material.progressindicator.LinearProgressIndicator>(0)
        val progressText = card.findViewById<android.widget.TextView>(0)

        if (progressBar != null && progressText != null) {
            progressBar.progress = percent.toInt().coerceAtMost(100)
            progressText.text = "${currenttoInt()} / ${goaltoInt()} ${unit}"
        }
    }

    private fun Float.toInt() = this.toInt()

    private fun setupCameraCapture() {
        binding.btnCameraScan.setOnClickListener {
            // Open camera for food scanning
            // This would integrate with ML Kit or a food recognition API
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}