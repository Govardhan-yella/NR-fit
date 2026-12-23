package com.yourbrand.fitness.ui.home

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
import com.yourbrand.fitness.data.repository.AppDatabase
import com.yourbrand.fitness.data.repository.FitnessRepository
import com.yourbrand.fitness.databinding.FragmentHomeBinding
import com.yourbrand.fitness.ui.bodymeasurement.BodyMeasurementFragment
import com.yourbrand.fitness.ui.calories.AddFoodManualFragment
import com.yourbrand.fitness.ui.calories.ScanFoodFragment
import com.yourbrand.fitness.ui.community.CommunityFragment
import com.yourbrand.fitness.ui.periodization.PeriodizationFragment
import com.yourbrand.fitness.ui.prdashboard.PRDashboardFragment
import com.yourbrand.fitness.ui.progressphoto.ProgressPhotoFragment
import com.yourbrand.fitness.ui.workout.WorkoutFragment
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
            val database = AppDatabase.getInstance(requireContext())
            FitnessRepository.getInstance(database) // getInstance is suspend, but viewModels factory runs in coroutine context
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

        binding.btnCommunityShortcut.setOnClickListener {
            nav?.openFragment(CommunityFragment())
        }

        binding.btnStartTodayWorkout.setOnClickListener {
            nav?.openFragment(WorkoutFragment.newInstance(currentProgramId, currentProgramName))
        }

        binding.btnOpenPrograms.setOnClickListener {
            nav?.selectTab(R.id.programs)
        }

        binding.fuelBentoCard.setOnClickListener {
            nav?.selectTab(R.id.calories)
        }

        binding.btnQuickScanFood.setOnClickListener {
            nav?.openFragment(ScanFoodFragment())
        }

        binding.btnQuickAddFood.setOnClickListener {
            nav?.openFragment(AddFoodManualFragment())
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
            nav?.openFragment(PRDashboardFragment())
        }

        binding.totalWorkoutsCard.setOnClickListener {
            nav?.selectTab(R.id.progress)
        }

        binding.btnTilePRs.setOnClickListener { nav?.openFragment(PRDashboardFragment()) }
        binding.btnTilePeriodization.setOnClickListener { nav?.openFragment(PeriodizationFragment()) }
        binding.btnTileBody.setOnClickListener { nav?.openFragment(BodyMeasurementFragment()) }
        binding.btnTilePhotos.setOnClickListener { nav?.openFragment(ProgressPhotoFragment()) }
    }

    private fun observeViewModelData() {
        viewModel.user.observe(viewLifecycleOwner) { user ->
            user?.let {
                val firstName = it.name.trim().split(" ").firstOrNull().orEmpty()
                binding.tvWelcome.text = if (firstName.isNotEmpty()) "Ready, $firstName" else "Ready to train"
                binding.textCurrentWeight.text = String.format("%.1f kg", it.weightKg)
                binding.textTargetWeight.text = String.format("Target: %.0f kg", it.targetWeightKg)
            }
        }

        viewModel.activeProgram.observe(viewLifecycleOwner) { program ->
            program?.let {
                currentProgramId = it.id
                currentProgramName = it.name
                binding.tvWorkoutName.text = it.name
                binding.tvWorkoutDetails.text = "${it.estimatedDurationMinutes} min • ${it.coachName}"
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
            binding.textCurrentStreak.text = "${streak}d"
        }

        viewModel.topPR.observe(viewLifecycleOwner) { pr ->
            binding.tvTopPRValue.text = if (pr != null) {
                String.format("%.0f kg", pr.max_1rm)
            } else {
                "Log a set"
            }
        }

        viewModel.macroData.observe(viewLifecycleOwner) { data ->
            binding.macroProteinRing.setProgress(data.proteinPercent / 100f, true)
            binding.macroCarbsRing.setProgress(data.carbsPercent / 100f, true)
            binding.macroFatsRing.setProgress(data.fatPercent / 100f, true)

            binding.tvCalories.text = String.format("%.0f / %.0f kcal", data.calories, data.goalCalories)
            val remaining = max(0f, data.goalCalories - data.calories)
            binding.tvCaloriesRemaining.text = String.format("%.0f left", remaining)
            binding.tvIntakeSummary.text = String.format(
                "P %.0f/%.0fg • C %.0f/%.0fg • F %.0f/%.0fg",
                data.proteinGrams, data.goalProtein,
                data.carbsGrams, data.goalCarbs,
                data.fatGrams, data.goalFat
            )

            binding.progressWidgetWater.max = 4000
            binding.progressWidgetWater.progress = data.waterMl.toInt().coerceAtMost(4000)
            binding.tvWidgetWaterValue.text = String.format("%.1f / 4.0 L", data.waterMl / 1000f)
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
