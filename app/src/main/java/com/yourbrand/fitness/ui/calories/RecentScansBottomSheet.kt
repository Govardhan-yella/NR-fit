package com.yourbrand.fitness.ui.calories

import com.yourbrand.fitness.FitnessApplication

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.button.MaterialButton
import com.yourbrand.fitness.R
import com.yourbrand.fitness.data.model.FoodLog
import com.yourbrand.fitness.data.model.NutritionItem
import com.yourbrand.fitness.databinding.BottomSheetRecentScansBinding
import com.yourbrand.fitness.di.ViewModelFactory
import com.yourbrand.fitness.util.showUndo
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class RecentScansBottomSheet : BottomSheetDialogFragment() {

    private var _binding: BottomSheetRecentScansBinding? = null
    private val binding get() = _binding!!
    private val viewModel: FoodEntryViewModel by viewModels {
        ViewModelFactory { FoodEntryViewModel(FitnessApplication.repository(requireContext())) }
    }
    private var recentItems: List<RecentItem> = emptyList()
    private var adapter: RecentAdapter? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = BottomSheetRecentScansBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.recyclerRecentScans.layoutManager = LinearLayoutManager(requireContext())
        adapter = RecentAdapter { item ->
            reAddItem(item)
        }
        binding.recyclerRecentScans.adapter = adapter

        viewLifecycleOwner.lifecycleScope.launch {
            loadRecentItems()
        }
    }

    private suspend fun loadRecentItems() {
        try {
            val items = viewModel.getRecentFoodEntries().map {
                RecentItem(
                    name = it.name,
                    calories = it.calories,
                    protein = it.protein,
                    carbs = it.carbs,
                    fat = it.fat,
                    mealType = it.mealType,
                    quantity = it.quantity,
                    servingSize = it.servingSize,
                    servingUnit = it.servingUnit,
                    loggedAt = it.loggedAt
                )
            }

            recentItems = items
            adapter?.submitList(items)

            binding.tvEmptyState.visibility = if (recentItems.isEmpty()) View.VISIBLE else View.GONE
            binding.recyclerRecentScans.visibility = if (recentItems.isEmpty()) View.GONE else View.VISIBLE
        } catch (e: Exception) {
            binding.tvEmptyState.visibility = View.VISIBLE
            binding.tvEmptyState.text = getString(R.string.kt_error_loading_history)
        }
    }

    private fun reAddItem(item: RecentItem) {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                // Store macros per quantity==1 serving; the log's quantity scales intake
                val itemId = "RECENT_${item.name.replace(" ", "_").uppercase()}_${item.loggedAt}"
                val nutritionItem = NutritionItem(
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
                val added = viewModel.logFood(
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
        private val onReAdd: (RecentItem) -> Unit
    ) : ListAdapter<RecentScansBottomSheet.RecentItem, RecentAdapter.ViewHolder>(DIFF) {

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
            val item = getItem(position)
            holder.tvName.text = item.name
            holder.tvMacros.text = holder.tvMacros.context.resources.getQuantityString(R.plurals.kt_macros_summary, item.calories, item.protein.toInt(), item.carbs.toInt(), item.fat.toInt(), item.calories)
            holder.tvMealType.text = item.mealType.lowercase().replaceFirstChar { it.uppercase() }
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

        companion object {
            private val DIFF = object : DiffUtil.ItemCallback<RecentItem>() {
                override fun areItemsTheSame(oldItem: RecentItem, newItem: RecentItem): Boolean =
                    oldItem.name == newItem.name && oldItem.loggedAt == newItem.loggedAt

                override fun areContentsTheSame(oldItem: RecentItem, newItem: RecentItem): Boolean =
                    oldItem == newItem
            }
        }
    }
}
