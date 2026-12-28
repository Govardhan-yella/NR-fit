package com.yourbrand.fitness.ui.calories

import java.util.Locale

import androidx.navigation.fragment.findNavController
import com.yourbrand.fitness.FitnessApplication

import android.animation.ValueAnimator
import android.content.res.ColorStateList
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.view.doOnLayout
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.yourbrand.fitness.MainActivity
import com.yourbrand.fitness.R
import com.yourbrand.fitness.appwidget.WidgetRefresh
import com.yourbrand.fitness.di.ViewModelFactory
import com.yourbrand.fitness.data.model.DailyIntake
import com.yourbrand.fitness.data.model.FoodLog
import com.yourbrand.fitness.data.model.NutritionItem
import com.yourbrand.fitness.data.model.WaterLog
import com.yourbrand.fitness.databinding.FragmentCaloriesBinding
import com.yourbrand.fitness.ui.calories.QuickAddMealBottomSheet
import com.yourbrand.fitness.ui.calories.RecentScansBottomSheet
import com.yourbrand.fitness.ui.calories.TdeeCalculatorBottomSheet
import com.yourbrand.fitness.ui.components.MacroRingView
import com.yourbrand.fitness.util.DateTimeUtils
import com.yourbrand.fitness.util.NRfitMotion
import com.yourbrand.fitness.util.showUndo
import com.google.android.material.card.MaterialCardView
import com.google.android.material.transition.MaterialSharedAxis
import kotlinx.coroutines.launch

class CaloriesFragment : Fragment() {

    private var _binding: FragmentCaloriesBinding? = null
    private val binding get() = _binding!!
    private val viewModel: CaloriesViewModel by viewModels {
        ViewModelFactory { CaloriesViewModel(FitnessApplication.repository(requireContext())) }
    }
    private lateinit var foodLogAdapter: FoodLogAdapter
    private lateinit var waterLogAdapter: WaterLogAdapter

    private var allFoodLogs: List<FoodLog> = emptyList()
    private var cachedNutritionItems: Map<String, NutritionItem> = emptyMap()
    private var waterLogs: List<WaterLog> = emptyList()
    private var selectedMealFilter: String? = null
    private var selectedSection: CalorieSection = CalorieSection.ALL
    private var counterShownCalories = 0f
    private var calorieCounter: ValueAnimator? = null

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

        waterLogAdapter = WaterLogAdapter { waterLog ->
            deleteWaterLog(waterLog)
        }
        binding.recyclerViewWaterLog.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerViewWaterLog.adapter = waterLogAdapter

        if (savedInstanceState == null) {
            NRfitMotion.enterStagger(
                binding.cardCalories,
                binding.cardProtein,
                binding.cardCarbs,
                binding.cardFat
            )
        }

        setupFilterChips()
        setupSectionFilters()
        setupActionButtons()
        alignGoalBadge(binding.ringProtein, binding.ivCheckProtein)
        alignGoalBadge(binding.ringCarbs, binding.ivCheckCarbs)
        alignGoalBadge(binding.ringFat, binding.ivCheckFat)

        viewModel.dailyIntake.observe(viewLifecycleOwner) { intake ->
            setupCaloriesUI(intake)
        }
        viewModel.foodLogs.observe(viewLifecycleOwner) { logs ->
            allFoodLogs = logs
            applyFoodLogFilter()
        }
        viewModel.nutritionItems.observe(viewLifecycleOwner) { items ->
            cachedNutritionItems = items
            applyFoodLogFilter()
        }
        viewModel.waterLogs.observe(viewLifecycleOwner) { logs ->
            waterLogs = logs
            applyWaterLogFilter()
        }
        viewModel.error.observe(viewLifecycleOwner) { message ->
            if (!message.isNullOrBlank()) {
                Toast.makeText(requireContext(), "Error loading data: $message", Toast.LENGTH_SHORT).show()
            }
        }
        viewModel.refresh()
    }

    override fun onResume() {
        super.onResume()
        viewModel.refresh()
    }

    private fun setupSectionFilters() {
        binding.chipGroupSectionFilter.setOnCheckedStateChangeListener { _, checkedIds ->
            val section = when (checkedIds.firstOrNull()) {
                R.id.chipSectionProtein -> CalorieSection.PROTEIN
                R.id.chipSectionCarbs -> CalorieSection.CARBS
                R.id.chipSectionFat -> CalorieSection.FAT
                R.id.chipSectionHydration -> CalorieSection.HYDRATION
                else -> CalorieSection.ALL
            }
            selectSection(section)
        }

        binding.cardCalories.setOnClickListener { selectSection(CalorieSection.ALL) }
        binding.cardProtein.setOnClickListener { selectSection(CalorieSection.PROTEIN) }
        binding.cardCarbs.setOnClickListener { selectSection(CalorieSection.CARBS) }
        binding.cardFat.setOnClickListener { selectSection(CalorieSection.FAT) }
        binding.cardWater.setOnClickListener { selectSection(CalorieSection.HYDRATION) }
    }

    private fun selectSection(section: CalorieSection) {
        if (section != selectedSection) {
            NRfitMotion.haptic(binding.root)
            NRfitMotion.fadeThrough(binding.root)
        }
        selectedSection = section
        val chipId = when (section) {
            CalorieSection.PROTEIN -> R.id.chipSectionProtein
            CalorieSection.CARBS -> R.id.chipSectionCarbs
            CalorieSection.FAT -> R.id.chipSectionFat
            CalorieSection.HYDRATION -> R.id.chipSectionHydration
            CalorieSection.ALL -> R.id.chipSectionAll
        }
        binding.chipGroupSectionFilter.check(chipId)

        val activeColor = ContextCompat.getColor(requireContext(), R.color.nr_primary)
        val idleColor = ContextCompat.getColor(requireContext(), R.color.nr_stroke)
        val cards = listOf(
            binding.cardCalories to CalorieSection.ALL,
            binding.cardProtein to CalorieSection.PROTEIN,
            binding.cardCarbs to CalorieSection.CARBS,
            binding.cardFat to CalorieSection.FAT,
            binding.cardWater to CalorieSection.HYDRATION
        )
        cards.forEach { (card, cardSection) ->
            card.strokeColor = if (cardSection == section) activeColor else idleColor
        }

        binding.tvRecentFoodHeader.text = section.title
        val isHydration = section == CalorieSection.HYDRATION
        binding.scrollMealFilter.visibility = if (isHydration) View.GONE else View.VISIBLE
        binding.recyclerViewFoodLog.visibility = if (isHydration) View.GONE else View.VISIBLE
        binding.recyclerViewWaterLog.visibility = if (isHydration) View.VISIBLE else View.GONE
        binding.tvEmptyWaterLog.visibility = if (isHydration) {
            if (waterLogs.isEmpty()) View.VISIBLE else View.GONE
        } else View.GONE

        applyFoodLogFilter()
        applyWaterLogFilter()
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
            NRfitMotion.haptic(binding.chipGroupMealFilter)
            NRfitMotion.sharedAxis(binding.root, MaterialSharedAxis.X, true)
            applyFoodLogFilter()
        }
    }

    private fun macroAmount(log: FoodLog, macro: String): Float {
        val item = cachedNutritionItems[log.nutritionItemId] ?: return 0f
        return when (macro) {
            "protein" -> item.protein
            "carbs" -> item.carbs
            "fat" -> item.fat
            else -> 0f
        } * log.quantity
    }

    private fun applyWaterLogFilter() {
        waterLogAdapter.submitList(waterLogs)
        if (selectedSection == CalorieSection.HYDRATION) {
            binding.tvEmptyWaterLog.visibility = if (waterLogs.isEmpty()) View.VISIBLE else View.GONE
        }
    }

    private fun applyFoodLogFilter() {
        val mealFiltered = if (selectedMealFilter == null) {
            allFoodLogs
        } else {
            allFoodLogs.filter { it.mealType.equals(selectedMealFilter, ignoreCase = true) }
        }
        val macroKey = when (selectedSection) {
            CalorieSection.PROTEIN -> "protein"
            CalorieSection.CARBS -> "carbs"
            CalorieSection.FAT -> "fat"
            else -> null
        }
        val filtered = if (macroKey == null) {
            mealFiltered
        } else {
            mealFiltered.filter { macroAmount(it, macroKey) > 0f }
                .sortedByDescending { macroAmount(it, macroKey) }
        }
        foodLogAdapter.submitList(filtered, cachedNutritionItems, selectedSection)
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
        if (selectedSection == CalorieSection.HYDRATION) {
            binding.tvEmptyFoodLog.visibility = View.GONE
            return
        }
        binding.tvEmptyFoodLog.text = when (selectedSection) {
            CalorieSection.PROTEIN -> "No protein logs yet"
            CalorieSection.CARBS -> "No carb logs yet"
            CalorieSection.FAT -> "No fat logs yet"
            else -> getString(R.string.empty_food_log)
        }
        binding.tvEmptyFoodLog.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun deleteFoodLog(foodLog: FoodLog) {
        lifecycleScope.launch {
            try {
                val (updated, undo) = viewModel.deleteFoodLog(foodLog)
                setupCaloriesUI(updated)
                viewModel.refresh()
                refreshWidgets()
                showUndo("Food deleted") {
                    undo()
                    viewModel.refresh()
                    refreshWidgets()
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
        binding.progressCalories.setProgressCompat(dailyIntake.totalCalories.toInt().coerceAtMost(goalCal), true)
        calorieCounter?.cancel()
        calorieCounter = NRfitMotion.animateCounter(
            binding.tvCaloriesText,
            counterShownCalories,
            dailyIntake.totalCalories
        ) { shown ->
            resources.getQuantityString(R.plurals.kt_kcal_of_goal, goalCal, shown.toInt(), goalCal)
        }
        counterShownCalories = dailyIntake.totalCalories
        binding.tvCaloriesUnit.text = getString(R.string.kt_percent_of_goal, calPct)
        applyCalorieStatus(binding.tvCaloriesUnit, calPct)

        val goalP = dailyIntake.goalProtein.toInt().coerceAtLeast(1)
        val proteinRatio = dailyIntake.totalProtein / goalP
        bindMacroRing(binding.cardProtein, binding.ringProtein, binding.ivCheckProtein, proteinRatio.coerceIn(0f, 1f), proteinRatio)
        binding.tvProteinValue.text = getString(R.string.kt_amount_of_goal, dailyIntake.totalProtein.toInt(), goalP)

        val goalC = dailyIntake.goalCarbs.toInt().coerceAtLeast(1)
        val carbsRatio = dailyIntake.totalCarbs / goalC
        bindMacroRing(binding.cardCarbs, binding.ringCarbs, binding.ivCheckCarbs, carbsRatio.coerceIn(0f, 1f), carbsRatio)
        binding.tvCarbsValue.text = getString(R.string.kt_amount_of_goal, dailyIntake.totalCarbs.toInt(), goalC)

        val goalF = dailyIntake.goalFat.toInt().coerceAtLeast(1)
        val fatRatio = dailyIntake.totalFat / goalF
        bindMacroRing(binding.cardFat, binding.ringFat, binding.ivCheckFat, fatRatio.coerceIn(0f, 1f), fatRatio)
        binding.tvFatValue.text = getString(R.string.kt_amount_of_goal, dailyIntake.totalFat.toInt(), goalF)

        val waterGoalMl = 4000
        binding.progressWater.max = waterGoalMl
        bindWaterProgress(dailyIntake.waterIntakeMl)
        binding.tvWaterIntake.text = String.format(Locale.ROOT, "%.1f L / 4.0 L", dailyIntake.waterIntakeMl / 1000f)
    }

    /** Anchors the goal-met check badge onto the ring's upper-right arc instead of the card corner. */
    private fun alignGoalBadge(ring: MacroRingView, badge: ImageView) {
        // INVISIBLE keeps the badge out of sight until bound, but still laid out
        // (GONE views report 0 size/position and cannot be aligned).
        badge.visibility = View.INVISIBLE
        badge.doOnLayout {
            val parent = badge.parent as? View ?: return@doOnLayout
            val (rx, ry) = offsetWithin(ring, parent)
            val (cx, cy) = ring.goalBadgeCenter()
            badge.translationX = (rx + cx) - (badge.left + badge.width / 2f)
            badge.translationY = (ry + cy) - (badge.top + badge.height / 2f)
        }
    }

    private fun offsetWithin(view: View, ancestor: View): Pair<Float, Float> {
        var x = 0f
        var y = 0f
        var current: View = view
        while (current !== ancestor && current.parent is View) {
            x += current.x
            y += current.y
            current = current.parent as View
        }
        return x to y
    }

    /** Tints the goal chip with semantic success/warning containers. */
    private fun applyCalorieStatus(chip: TextView, percent: Int) {
        val ctx = requireContext()
        val (container, onContainer) = when {
            percent > 100 -> R.color.nr_warning_container to R.color.warning
            percent >= 95 -> R.color.nr_success_container to R.color.nr_success
            else -> R.color.nr_chip_background to R.color.nr_primary
        }
        chip.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(ctx, container))
        chip.setTextColor(ContextCompat.getColor(ctx, onContainer))
    }

    /**
     * Binds a macro card, ring, and its goal-met checkmark overlay.
     * Cards use semantic tonal containers: warning when over goal, success when
     * goal is met, and the default surface container otherwise. When progress
     * reaches 100% the ring celebrates via [MacroRingView.setProgressWithCelebration].
     */
    private fun bindMacroRing(
        card: MaterialCardView,
        ring: MacroRingView,
        checkView: ImageView,
        progress: Float,
        ratio: Float
    ) {
        val ctx = requireContext()
        val container = when {
            ratio > 1.05f -> R.color.nr_warning_container
            ratio >= 1f -> R.color.nr_success_container
            else -> R.color.nr_surface_container
        }
        card.setCardBackgroundColor(ContextCompat.getColor(ctx, container))
        val met = progress >= 1f
        checkView.visibility = if (met) View.VISIBLE else View.GONE
        ring.setProgressWithCelebration(progress) {
            checkView.visibility = if (progress >= 1f) View.VISIBLE else View.GONE
        }
    }

    /** Smoothly fills the water progress bar via Material's progress animation. */
    private fun bindWaterProgress(waterIntakeMl: Float) {
        val target = waterIntakeMl.toInt().coerceIn(0, binding.progressWater.max)
        binding.progressWater.setProgressCompat(target, true)
    }

    private fun setupActionButtons() {
        NRfitMotion.springPress(binding.btnAddFood)
        NRfitMotion.springPress(binding.btnQuickWater250)
        NRfitMotion.springPress(binding.btnQuickWater500)
        binding.btnAddFood.setOnClickListener {
            NRfitMotion.haptic(binding.btnAddFood)
            findNavController().navigate(R.id.action_open_add_food_manual)
        }
        binding.btnCameraScan.setOnClickListener {
            findNavController().navigate(R.id.action_open_scan_food)
        }
        binding.btnAiMealSnap.setOnClickListener {
            findNavController().navigate(R.id.action_open_ai_meal_snap)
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

    private fun deleteWaterLog(waterLog: WaterLog) {
        lifecycleScope.launch {
            try {
                val (updated, undo) = viewModel.deleteWaterLog(waterLog)
                setupCaloriesUI(updated)
                viewModel.refresh()
                refreshWidgets()
                showUndo("Water entry deleted") {
                    undo()
                    viewModel.refresh()
                    refreshWidgets()
                }
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Error deleting water: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun logWater(deltaMl: Float) {
        lifecycleScope.launch {
            val (updated, undo) = viewModel.logWater(deltaMl)
            setupCaloriesUI(updated)
            viewModel.refresh()
            refreshWidgets()
            showUndo("+${deltaMl.toInt()} ml logged") {
                undo()
                viewModel.refresh()
                refreshWidgets()
            }
        }
    }

    private fun refreshWidgets() {
        context?.applicationContext?.let { WidgetRefresh.refreshAll(it) }
    }

    override fun onDestroyView() {
        calorieCounter?.cancel()
        calorieCounter = null
        super.onDestroyView()
        _binding = null
    }
}
