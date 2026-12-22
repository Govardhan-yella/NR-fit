package com.yourbrand.fitness.ui.calories

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.button.MaterialButton
import com.yourbrand.fitness.R
import com.yourbrand.fitness.data.model.FoodLog
import com.yourbrand.fitness.data.repository.AppDatabase
import com.yourbrand.fitness.data.repository.FitnessRepository
import com.yourbrand.fitness.util.UndoActions
import com.yourbrand.fitness.util.showUndo
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class RecentScansBottomSheet : BottomSheetDialogFragment() {

    private var _binding: com.yourbrand.fitness.databinding.BottomSheetRecentScansBinding? = null
    private val binding get() = _binding!!
    private var repository: FitnessRepository? = null
    private val recentItems = mutableListOf<RecentItem>()
    private var adapter: RecentAdapter? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = com.yourbrand.fitness.databinding.BottomSheetRecentScansBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.recyclerRecentScans.layoutManager = LinearLayoutManager(requireContext())
        adapter = RecentAdapter(recentItems) { item ->
            reAddItem(item)
        }
        binding.recyclerRecentScans.adapter = adapter

        viewLifecycleOwner.lifecycleScope.launch {
            repository = FitnessRepository.getInstance(AppDatabase.getInstance(requireContext()))
            loadRecentItems()
        }
    }

    private suspend fun loadRecentItems() {
        try {
            val repo = repository ?: return
            val today = com.yourbrand.fitness.util.DateTimeUtils.getTodayStartTimestamp()
            val endOfDay = today + 86_400_000L
            val foodLogs = repo.getFoodsForDay(today, endOfDay)

            val items = mutableListOf<RecentItem>()
            for (log in foodLogs.sortedByDescending { it.loggedAt }.take(30)) {
                val nutritionItem = repo.getNutritionItem(log.nutritionItemId) ?: continue
                items.add(
                    RecentItem(
                        name = nutritionItem.name,
                        calories = (nutritionItem.calories * log.quantity).toInt(),
                        protein = nutritionItem.protein * log.quantity,
                        carbs = nutritionItem.carbs * log.quantity,
                        fat = nutritionItem.fat * log.quantity,
                        mealType = log.mealType,
                        quantity = log.quantity,
                        servingSize = nutritionItem.servingSize,
                        servingUnit = nutritionItem.servingUnit,
                        loggedAt = log.loggedAt
                    )
                )
            }

            recentItems.clear()
            recentItems.addAll(items)
            adapter?.notifyDataSetChanged()

            binding.tvEmptyState.visibility = if (recentItems.isEmpty()) View.VISIBLE else View.GONE
            binding.recyclerRecentScans.visibility = if (recentItems.isEmpty()) View.GONE else View.VISIBLE
        } catch (e: Exception) {
            binding.tvEmptyState.visibility = View.VISIBLE
            binding.tvEmptyState.text = "Error loading history"
        }
    }

    private fun reAddItem(item: RecentItem) {
        viewLifecycleOwner.lifecycleScope.launch {
            val repo = repository ?: return@launch
            try {
                // Store macros per quantity==1 serving; the log's quantity scales intake
                val itemId = "RECENT_${item.name.replace(" ", "_").uppercase()}_${item.loggedAt}"
                val nutritionItem = com.yourbrand.fitness.data.model.NutritionItem(
                    id = itemId,
                    name = item.name,
                    servingSize = item.servingSize,
                    servingUnit = item.servingUnit,
                    calories = item.calories.toFloat(),
                    protein = item.protein,
                    carbs = item.carbs,
                    fat = item.fat
                )
                val foodLog = FoodLog(
                    nutritionItemId = nutritionItem.id,
                    mealType = item.mealType,
                    quantity = 1f
                )
                val added = UndoActions.logFood(
                    repository = repo,
                    item = nutritionItem,
                    foodLog = foodLog,
                    quantity = 1f,
                    newCatalogItem = nutritionItem
                )

                showUndo("${item.name} added again") { added.undo() }
                dismiss()
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    data class RecentItem(
        val name: String,
        val calories: Int,
        val protein: Float,
        val carbs: Float,
        val fat: Float,
        val mealType: String,
        val quantity: Float,
        val servingSize: Float,
        val servingUnit: String,
        val loggedAt: Long
    )

    class RecentAdapter(
        private val items: List<RecentItem>,
        private val onReAdd: (RecentItem) -> Unit
    ) : RecyclerView.Adapter<RecentAdapter.ViewHolder>() {

        inner class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val tvName: TextView = view.findViewById(R.id.tvScanName)
            val tvMacros: TextView = view.findViewById(R.id.tvScanMacros)
            val tvMealType: TextView = view.findViewById(R.id.tvScanMealType)
            val tvTime: TextView = view.findViewById(R.id.tvScanTime)
            val tvQuantity: TextView = view.findViewById(R.id.tvScanQuantity)
            val btnReAdd: MaterialButton = view.findViewById(R.id.btnScanReAdd)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context).inflate(R.layout.item_recent_scan, parent, false)
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val item = items[position]
            holder.tvName.text = item.name
            holder.tvMacros.text = "P:${item.protein.toInt()}g C:${item.carbs.toInt()}g F:${item.fat.toInt()}g | ${item.calories} kcal"
            holder.tvMealType.text = item.mealType.uppercase()
            holder.tvMealType.setBackgroundResource(
                when (item.mealType) {
                    FoodLog.MEAL_BREAKFAST -> R.drawable.chip_breakfast_bg
                    FoodLog.MEAL_LUNCH -> R.drawable.chip_lunch_bg
                    FoodLog.MEAL_DINNER -> R.drawable.chip_dinner_bg
                    else -> R.drawable.chip_snack_bg
                }
            )
            holder.tvTime.text = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(item.loggedAt))
            holder.tvQuantity.text = if (item.quantity == 1f) {
                "per ${item.servingSize.toInt()}${item.servingUnit}"
            } else {
                "${item.quantity}× ${item.servingSize.toInt()}${item.servingUnit}"
            }
            holder.btnReAdd.setOnClickListener { onReAdd(item) }
        }

        override fun getItemCount(): Int = items.size
    }
}
