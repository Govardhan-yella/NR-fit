package com.yourbrand.fitness.ui.calories

import android.animation.ValueAnimator
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.PathInterpolator
import android.widget.ImageView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.yourbrand.fitness.MainActivity
import com.yourbrand.fitness.R
import com.yourbrand.fitness.data.model.DailyIntake
import com.yourbrand.fitness.data.model.FoodLog
import com.yourbrand.fitness.data.model.NutritionItem
import com.yourbrand.fitness.data.repository.AppDatabase
import com.yourbrand.fitness.data.repository.FitnessRepository
import com.yourbrand.fitness.databinding.FragmentCaloriesBinding
import com.yourbrand.fitness.ui.calories.QuickAddMealBottomSheet
import com.yourbrand.fitness.ui.calories.RecentScansBottomSheet
import com.yourbrand.fitness.ui.calories.TdeeCalculatorBottomSheet
import com.yourbrand.fitness.ui.components.MacroRingView
import com.yourbrand.fitness.util.DateTimeUtils
import com.yourbrand.fitness.util.UndoFeedback
import com.yourbrand.fitness.util.showUndo
import kotlinx.coroutines.launch

class CaloriesFragment : Fragment() {

    private var _binding: FragmentCaloriesBinding? = null
    private val binding get() = _binding!!
    private lateinit var repository: FitnessRepository
    private lateinit var foodLogAdapter: FoodLogAdapter

    private var allFoodLogs: List<FoodLog> = emptyList()
    private var cachedNutritionItems: Map<String, NutritionItem> = emptyMap()
    private var selectedMealFilter: String? = null
    private var waterAnimator: ValueAnimator? = null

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

        // Fragment entrance animation: fade in + slide up
        binding.root.alpha = 0f
        binding.root.translationY = 24f
        binding.root.animate()
            .alpha(1f)
            .translationY(0f)
            .setDuration(requireContext().resources.getInteger(R.integer.duration_medium).toLong())
            .start()

        foodLogAdapter = FoodLogAdapter { foodLog ->
            deleteFoodLog(foodLog)
        }
        binding.recyclerViewFoodLog.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerViewFoodLog.adapter = foodLogAdapter

        setupFilterChips()
        setupActionButtons()

        lifecycleScope.launch {
            val database = AppDatabase.getInstance(requireContext())
            repository = FitnessRepository.getInstance(database)
            loadDailyData()
            loadFoodLog()
        }
    }

    override fun onResume() {
        super.onResume()
        if (::repository.isInitialized) {
            loadDailyData()
            loadFoodLog()
        }
    }

    private fun setupFilterChips() {
        binding.chipGroupMealFilter.setOnCheckedStateChangeListener { _, checkedIds ->
            selectedMealFilter = when (checkedIds.firstOrNull()) {
                R.id.chipFilterBreakfast -> FoodLog.MEAL_BREAKFAST
                R.id.chipFilterLunch -> FoodLog.MEAL_LUNCH
                R.id.chipFilterDinner -> FoodLog.MEAL_DINNER
                R.id.chipFilterSnack -> FoodLog.MEAL_SNACK
                else -> null
            }
            applyFoodLogFilter()
        }
    }

    private fun loadDailyData() {
        lifecycleScope.launch {
            try {
                val today = DateTimeUtils.getTodayStartTimestamp()
                val intake = repository.getIntakeForDate(today) ?: DailyIntake(
                    date = today,
                    goalCalories = 2000f,
                    goalProtein = 150f,
                    goalCarbs = 250f,
                    goalFat = 70f,
                    waterIntakeMl = 0f
                )
                setupCaloriesUI(intake)
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Error loading data: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun loadFoodLog() {
        lifecycleScope.launch {
            try {
                val today = DateTimeUtils.getTodayStartTimestamp()
                val endOfDay = today + 86400000L
                val foodLogs = repository.getFoodsForDay(today, endOfDay)

                val nutritionItems = mutableMapOf<String, NutritionItem>()
                for (log in foodLogs) {
                    if (!nutritionItems.containsKey(log.nutritionItemId)) {
                        repository.getNutritionItem(log.nutritionItemId)?.let {
                            nutritionItems[log.nutritionItemId] = it
                        }
                    }
                }
                allFoodLogs = foodLogs
                cachedNutritionItems = nutritionItems
                applyFoodLogFilter()
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Error loading food log: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun applyFoodLogFilter() {
        val filtered = if (selectedMealFilter == null) {
            allFoodLogs
        } else {
            allFoodLogs.filter { it.mealType.equals(selectedMealFilter, ignoreCase = true) }
        }
        foodLogAdapter.submitList(filtered, cachedNutritionItems)
        binding.recyclerViewFoodLog.post {
            val rv = binding.recyclerViewFoodLog
            for (i in 0 until rv.childCount) {
                rv.getChildAt(i)?.apply {
                    alpha = 0f
                    translationY = 24f
                    animate()
                        .alpha(1f)
                        .translationY(0f)
                        .setDuration(requireContext().resources.getInteger(R.integer.duration_medium).toLong())
                        .setStartDelay((i * 60).toLong())
                        .start()
                }
            }
        }
        binding.tvEmptyFoodLog.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun deleteFoodLog(foodLog: FoodLog) {
        lifecycleScope.launch {
            try {
                val previousIntake = repository.getIntakeForDate(DateTimeUtils.getTodayStartTimestamp())
                val nutritionItem = repository.getNutritionItem(foodLog.nutritionItemId)
                if (nutritionItem != null) {
                    repository.subtractNutritionFromTodayIntake(nutritionItem, foodLog.quantity)
                }
                repository.deleteFoodLog(foodLog)
                loadFoodLog()
                loadDailyData()
                showUndo("Food deleted") {
                    repository.insertFoodLog(foodLog)
                    UndoFeedback.restoreIntake(repository, previousIntake)
                    loadFoodLog()
                    loadDailyData()
                }
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Error deleting food: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun setupCaloriesUI(dailyIntake: DailyIntake) {
        val goalCal = dailyIntake.goalCalories.toInt().coerceAtLeast(1)
        val calPct = ((dailyIntake.totalCalories / goalCal) * 100).toInt()
        binding.progressCalories.max = goalCal
        binding.progressCalories.progress = dailyIntake.totalCalories.toInt().coerceAtMost(goalCal)
        binding.tvCaloriesText.text = "${dailyIntake.totalCalories.toInt()} / $goalCal kcal"
        binding.tvCaloriesUnit.text = "$calPct% of goal"

        val goalP = dailyIntake.goalProtein.toInt().coerceAtLeast(1)
        val proteinPct = (dailyIntake.totalProtein / goalP).coerceIn(0f, 1f)
        bindMacroRing(binding.ringProtein, binding.ivCheckProtein, proteinPct)
        binding.tvProteinValue.text = "${dailyIntake.totalProtein.toInt()} / $goalP g"

        val goalC = dailyIntake.goalCarbs.toInt().coerceAtLeast(1)
        val carbsPct = (dailyIntake.totalCarbs / goalC).coerceIn(0f, 1f)
        bindMacroRing(binding.ringCarbs, binding.ivCheckCarbs, carbsPct)
        binding.tvCarbsValue.text = "${dailyIntake.totalCarbs.toInt()} / $goalC g"

        val goalF = dailyIntake.goalFat.toInt().coerceAtLeast(1)
        val fatPct = (dailyIntake.totalFat / goalF).coerceIn(0f, 1f)
        bindMacroRing(binding.ringFat, binding.ivCheckFat, fatPct)
        binding.tvFatValue.text = "${dailyIntake.totalFat.toInt()} / $goalF g"

        val waterGoalMl = 4000
        binding.progressWater.max = waterGoalMl
        bindWaterProgress(dailyIntake.waterIntakeMl)
        binding.tvWaterIntake.text = String.format("%.1f L / 4.0 L", dailyIntake.waterIntakeMl / 1000f)
    }

    /**
     * Binds a macro ring + its goal-met checkmark overlay.
     * When progress reaches 100% the checkmark is shown and the ring celebrates
     * via [MacroRingView.setProgressWithCelebration].
     */
    private fun bindMacroRing(ring: MacroRingView, checkView: ImageView, progress: Float) {
        val met = progress >= 1f
        checkView.visibility = if (met) View.VISIBLE else View.GONE
        ring.setProgressWithCelebration(progress) {
            checkView.visibility = if (progress >= 1f) View.VISIBLE else View.GONE
        }
    }

    /**
     * Smoothly fills the water progress bar to [waterIntakeMl] using an expressive
     * easing curve, cancelling any in-flight water animation first.
     */
    private fun bindWaterProgress(waterIntakeMl: Float) {
        val target = waterIntakeMl.toInt().coerceIn(0, binding.progressWater.max)
        waterAnimator?.cancel()
        waterAnimator = ValueAnimator.ofInt(binding.progressWater.progress, target).apply {
            duration = 700
            interpolator = PathInterpolator(0.05f, 0.7f, 0.1f, 1.0f)
            addUpdateListener { anim ->
                binding.progressWater.progress = anim.animatedValue as Int
            }
            start()
        }
    }

    private fun setupActionButtons() {
        binding.btnAddFood.setOnClickListener {
            QuickAddMealBottomSheet().show(childFragmentManager, "quick_add_meal")
        }
        binding.btnCameraScan.setOnClickListener {
            val nav = activity as? MainActivity
            nav?.openFragment(ScanFoodFragment())
        }
        binding.btnAiMealSnap.setOnClickListener {
            val nav = activity as? MainActivity
            nav?.openFragment(AiMealSnapFragment())
        }
        binding.btnQuickWater250.setOnClickListener { logWater(250f) }
        binding.btnQuickWater500.setOnClickListener { logWater(500f) }

        // New widget buttons
        binding.btnQuickAddMeal?.setOnClickListener {
            QuickAddMealBottomSheet().show(childFragmentManager, "quick_add_meal")
        }
        binding.btnRecentScans?.setOnClickListener {
            RecentScansBottomSheet().show(childFragmentManager, "recent_scans")
        }
        binding.btnTdeeCalculator?.setOnClickListener {
            TdeeCalculatorBottomSheet().show(childFragmentManager, "tdee_calculator")
        }
    }

    private fun logWater(deltaMl: Float) {
        lifecycleScope.launch {
            val updated = repository.addWaterToTodayIntake(deltaMl)
            setupCaloriesUI(updated)
            showUndo("+${deltaMl.toInt()} ml logged") {
                val reverted = repository.addWaterToTodayIntake(-deltaMl)
                setupCaloriesUI(reverted)
            }
        }
    }

    override fun onDestroyView() {
        waterAnimator?.cancel()
        super.onDestroyView()
        _binding = null
    }
}
