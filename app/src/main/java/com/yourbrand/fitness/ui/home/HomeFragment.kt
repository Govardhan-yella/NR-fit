package com.yourbrand.fitness.ui.home

import java.util.Locale

import androidx.core.os.bundleOf
import androidx.navigation.fragment.findNavController
import com.yourbrand.fitness.FitnessApplication

import android.os.Bundle
import android.text.InputType
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.yourbrand.fitness.MainActivity
import com.yourbrand.fitness.R
import com.yourbrand.fitness.appwidget.WidgetRefresh
import com.yourbrand.fitness.databinding.FragmentHomeBinding
import com.yourbrand.fitness.util.NRfitMotion
import com.yourbrand.fitness.util.showUndo
import kotlinx.coroutines.launch
import kotlin.math.max

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    private var currentProgramId: String = "prog_stronglifts_5x5"
    private var currentProgramName: String = "StrongLifts 5x5"

    private val viewModel: HomeViewModel by viewModels {
        HomeViewModelFactory {
            FitnessApplication.repository(requireContext())
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Fragment entrance animation: fade in + slide up
        binding.root.alpha = 0f
        binding.root.translationY = 24f
        binding.root.animate()
            .alpha(1f)
            .translationY(0f)
            .setDuration(requireContext().resources.getInteger(R.integer.duration_medium).toLong())
            .start()

        setupClickListeners()
        observeViewModelData()
        viewModel.loadUserData()
    }

    override fun onResume() {
        super.onResume()
        viewModel.loadUserData()
    }

    private fun setupClickListeners() {
        val nav = activity as? MainActivity
        NRfitMotion.springPress(binding.btnWater250)
        NRfitMotion.springPress(binding.btnWater500)
        NRfitMotion.springPress(binding.btnStartTodayWorkout)

        binding.btnCommunityShortcut.setOnClickListener {
            findNavController().navigate(R.id.action_open_community)
        }

        binding.btnStartTodayWorkout.setOnClickListener {
            NRfitMotion.haptic(binding.btnStartTodayWorkout)
            findNavController().navigate(
                R.id.action_open_workout,
                bundleOf("programId" to currentProgramId, "programName" to currentProgramName)
            )
        }

        binding.btnOpenPrograms.setOnClickListener {
            nav?.selectTab(R.id.programs)
        }

        binding.fuelBentoCard.setOnClickListener {
            nav?.selectTab(R.id.calories)
        }

        binding.btnQuickScanFood.setOnClickListener {
            findNavController().navigate(R.id.action_open_scan_food)
        }

        binding.btnQuickAddFood.setOnClickListener {
            findNavController().navigate(R.id.action_open_add_food_manual)
        }

        binding.btnWater250.setOnClickListener {
            lifecycleScope.launch {
                val undo = viewModel.addWater(250f)
                showUndo("+250 ml logged") { undo(); refreshWidgets() }
                refreshWidgets()
            }
        }

        binding.btnWater500.setOnClickListener {
            lifecycleScope.launch {
                val undo = viewModel.addWater(500f)
                showUndo("+500 ml logged") { undo(); refreshWidgets() }
                refreshWidgets()
            }
        }

        binding.btnQuickLogWeight.setOnClickListener {
            showQuickWeightDialog()
        }

        binding.prPulseCard.setOnClickListener {
            findNavController().navigate(R.id.action_open_pr_dashboard)
        }

        binding.totalWorkoutsCard.setOnClickListener {
            nav?.selectTab(R.id.progress)
        }

        binding.btnTilePRs.setOnClickListener { findNavController().navigate(R.id.action_open_pr_dashboard) }
        binding.btnTilePeriodization.setOnClickListener { findNavController().navigate(R.id.action_open_periodization) }
        binding.btnTileBody.setOnClickListener { findNavController().navigate(R.id.action_open_body_measurement) }
        binding.btnTilePhotos.setOnClickListener { findNavController().navigate(R.id.action_open_progress_photo) }
    }

    private fun observeViewModelData() {
        viewModel.user.observe(viewLifecycleOwner) { user ->
            user?.let {
                val firstName = it.name.trim().split(" ").firstOrNull().orEmpty()
                binding.tvWelcome.text = if (firstName.isNotEmpty()) "Ready, $firstName" else "Ready to train"
                binding.textCurrentWeight.text = String.format(Locale.ROOT, "%.1f kg", it.weightKg)
                binding.textTargetWeight.text = String.format(Locale.ROOT, "Target: %.0f kg", it.targetWeightKg)
            }
        }

        viewModel.activeProgram.observe(viewLifecycleOwner) { program ->
            program?.let {
                currentProgramId = it.id
                currentProgramName = it.name
                binding.tvWorkoutName.text = it.name
                binding.tvWorkoutDetails.text = getString(R.string.kt_minutes_coach, it.estimatedDurationMinutes, it.coachName)
            }
        }

        viewModel.activePhase.observe(viewLifecycleOwner) { phase ->
            val week = viewModel.activeProgram.value?.currentWeek ?: 1
            binding.tvPhaseBadge.text = if (phase != null) {
                "${phase.phase.displayName} • Wk $week"
            } else {
                "Week $week"
            }
        }

        viewModel.totalWorkouts.observe(viewLifecycleOwner) { count ->
            binding.textTotalWorkouts.text = count.toString()
        }

        viewModel.currentStreak.observe(viewLifecycleOwner) { streak ->
            binding.textCurrentStreak.text = getString(R.string.kt_streak_days, streak)
        }

        viewModel.topPR.observe(viewLifecycleOwner) { pr ->
            binding.tvTopPRValue.text = if (pr != null) {
                String.format(Locale.ROOT, "%.0f kg", pr.max_1rm)
            } else {
                "Log a set"
            }
        }

        viewModel.macroData.observe(viewLifecycleOwner) { data ->
            binding.macroProteinRing.setProgress(data.proteinPercent / 100f, true)
            binding.macroCarbsRing.setProgress(data.carbsPercent / 100f, true)
            binding.macroFatsRing.setProgress(data.fatPercent / 100f, true)

            binding.tvCalories.text = String.format(Locale.ROOT, "%.0f / %.0f kcal", data.calories, data.goalCalories)
            val remaining = max(0f, data.goalCalories - data.calories)
            binding.tvCaloriesRemaining.text = String.format(Locale.ROOT, "%.0f left", remaining)
            binding.tvIntakeSummary.text = String.format(Locale.ROOT, 
                "P %.0f/%.0fg • C %.0f/%.0fg • F %.0f/%.0fg",
                data.proteinGrams, data.goalProtein,
                data.carbsGrams, data.goalCarbs,
                data.fatGrams, data.goalFat
            )

            binding.progressWidgetWater.max = 4000
            binding.progressWidgetWater.setProgressCompat(data.waterMl.toInt().coerceAtMost(4000), true)
            binding.tvWidgetWaterValue.text = String.format(Locale.ROOT, "%.1f / 4.0 L", data.waterMl / 1000f)
        }
    }

    private fun showQuickWeightDialog() {
        val current = viewModel.user.value?.weightKg
        val input = EditText(requireContext()).apply {
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            hint = "e.g., 74.5"
            if (current != null && current > 0f) setText(current.toString())
        }
        val container = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 24, 48, 0)
            addView(input)
        }
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Log Today's Weight (kg)")
            .setView(container)
            .setPositiveButton("Save") { _, _ ->
                val value = input.text.toString().toFloatOrNull()
                if (value != null && value in 20f..350f) {
                    lifecycleScope.launch {
                        val undo = viewModel.updateWeight(value)
                        showUndo("Weight saved", undo)
                    }
                } else {
                    Toast.makeText(requireContext(), "Enter a valid weight", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun refreshWidgets() {
        context?.applicationContext?.let { WidgetRefresh.refreshAll(it) }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
