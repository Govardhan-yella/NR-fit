package com.yourbrand.fitness.ui.prdashboard

import java.util.Locale

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.github.mikephil.charting.charts.BarChart
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.components.Description
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.components.YAxis
import com.github.mikephil.charting.data.BarData
import com.github.mikephil.charting.data.BarDataSet
import com.github.mikephil.charting.data.BarEntry
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.github.mikephil.charting.formatter.ValueFormatter
import com.google.android.material.chip.Chip
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.yourbrand.fitness.FitnessApplication
import com.yourbrand.fitness.R
import com.yourbrand.fitness.databinding.FragmentPrDashboardBinding
import com.yourbrand.fitness.di.ViewModelFactory
import com.yourbrand.fitness.util.formatDate
import kotlinx.coroutines.launch

class PRDashboardFragment : Fragment() {

    private var _binding: FragmentPrDashboardBinding? = null
    private val binding get() = _binding!!
    private val viewModel: PRDashboardViewModel by viewModels {
        ViewModelFactory { PRDashboardViewModel(FitnessApplication.repository(requireContext())) }
    }

    private val prAdapter = PRAdapter()
    private var selectedMuscleGroup: String? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentPrDashboardBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupRecyclerView()
        setupListeners()
        observeData()
    }

    private fun setupRecyclerView() {
        binding.rvPRs.layoutManager = LinearLayoutManager(requireContext())
        binding.rvPRs.adapter = prAdapter
    }

    private fun setupListeners() {
        binding.swipeRefresh.setOnRefreshListener {
            viewModel.refresh()
            binding.swipeRefresh.isRefreshing = false
        }
    }

    private fun observeData() {
        viewModel.summary.observe(viewLifecycleOwner) { summary ->
            binding.tvTotalPRs.text = summary.totalPRs.toString()
            binding.tvTotalVolume.text = String.format(Locale.ROOT, "%.0f kg", summary.totalVolume)
        }

        viewModel.prs.observe(viewLifecycleOwner) { prs ->
            prAdapter.submitList(prs)
        }

        viewModel.muscleGroups.observe(viewLifecycleOwner) { groups ->
            setupFilterChips(groups)
        }

        viewModel.volumeProgression.observe(viewLifecycleOwner) { data ->
            drawVolumeChart(data)
        }

        viewModel.oneRMProgression.observe(viewLifecycleOwner) { data ->
            drawOneRMChart(data)
        }

        viewModel.weeklyFrequency.observe(viewLifecycleOwner) { data ->
            drawFrequencyChart(data)
        }
    }

    private fun setupFilterChips(groups: List<String>) {
        binding.chipGroupFilters.removeAllViews()

        fun newChip(): Chip = Chip(requireContext()).apply {
            minimumHeight = resources.getDimensionPixelSize(R.dimen.chip_height)
            layoutParams = android.view.ViewGroup.LayoutParams(
                android.view.ViewGroup.LayoutParams.WRAP_CONTENT,
                resources.getDimensionPixelSize(R.dimen.chip_height)
            )
        }

        // All chip
        val allChip = newChip().apply {
            text = getString(R.string.all_photos)
            isCheckable = true
            isChecked = true
            setOnClickListener {
                selectedMuscleGroup = null
                binding.chipGroupFilters.check(id)
                viewModel.filterByMuscleGroup(null)
            }
        }
        binding.chipGroupFilters.addView(allChip)

        groups.forEach { group ->
            val chip = newChip().apply {
                text = group
                isCheckable = true
                setOnClickListener {
                    selectedMuscleGroup = group
                    binding.chipGroupFilters.check(id)
                    viewModel.filterByMuscleGroup(group)
                }
            }
            binding.chipGroupFilters.addView(chip)
        }
    }

    private fun drawVolumeChart(data: List<Pair<String, Float>>) {
        val entries = data.mapIndexed { index, pair ->
            BarEntry(index.toFloat(), pair.second)
        }

        val labels = data.map { it.first }

        val dataSet = BarDataSet(entries, "Volume (kg)").apply {
            color = requireContext().getColor(R.color.nr_primary)
            valueTextColor = requireContext().getColor(R.color.nr_on_surface)
            valueTextSize = 10f
            setDrawValues(true)
        }

        val barData = BarData(dataSet)
        barData.barWidth = 0.6f

        binding.chartVolume.apply {
            description.isEnabled = false
            legend.isEnabled = false
            setDrawGridBackground(false)
            setDrawBarShadow(false)
            setHighlightFullBarEnabled(false)
            setPinchZoom(false)
            setDoubleTapToZoomEnabled(false)
            this.data = barData

            xAxis.apply {
                valueFormatter = IndexAxisValueFormatter(labels)
                position = XAxis.XAxisPosition.BOTTOM
                granularity = 1f
                labelCount = labels.size
                textSize = 12f
                textColor = requireContext().getColor(R.color.nr_on_surface_variant)
                axisLineColor = requireContext().getColor(R.color.nr_outline)
                gridColor = requireContext().getColor(R.color.nr_outline)
                setDrawGridLines(false)
            }

            axisLeft.apply {
                textSize = 12f
                textColor = requireContext().getColor(R.color.nr_on_surface_variant)
                axisLineColor = requireContext().getColor(R.color.nr_outline)
                gridColor = requireContext().getColor(R.color.nr_outline)
                axisMinimum = 0f
                setDrawGridLines(true)
            }

            axisRight.isEnabled = false
            animateY(800)
        }
    }

    private fun drawOneRMChart(data: List<Pair<String, Float>>) {
        val entries = data.mapIndexed { index, pair ->
            Entry(index.toFloat(), pair.second)
        }

        val labels = data.map { it.first }

        val dataSet = LineDataSet(entries, "1RM (kg)").apply {
            color = requireContext().getColor(R.color.nr_primary)
            valueTextColor = requireContext().getColor(R.color.nr_primary)
            valueTextSize = 10f
            lineWidth = 3f
            circleRadius = 5f
            setCircleColor(requireContext().getColor(R.color.nr_primary))
            mode = LineDataSet.Mode.CUBIC_BEZIER
            setDrawFilled(true)
            fillColor = requireContext().getColor(R.color.nr_primary)
            fillAlpha = 40
            setDrawValues(true)
        }

        val lineData = LineData(dataSet)

        binding.chartOneRM.apply {
            description.isEnabled = false
            legend.isEnabled = false
            setDrawGridBackground(false)
            setPinchZoom(false)
            setDoubleTapToZoomEnabled(false)
            this.data = lineData

            xAxis.apply {
                valueFormatter = IndexAxisValueFormatter(labels)
                position = XAxis.XAxisPosition.BOTTOM
                granularity = 1f
                labelCount = labels.size
                textSize = 12f
                textColor = requireContext().getColor(R.color.nr_on_surface_variant)
                axisLineColor = requireContext().getColor(R.color.nr_outline)
                gridColor = requireContext().getColor(R.color.nr_outline)
                setDrawGridLines(false)
            }

            axisLeft.apply {
                textSize = 12f
                textColor = requireContext().getColor(R.color.nr_on_surface_variant)
                axisLineColor = requireContext().getColor(R.color.nr_outline)
                gridColor = requireContext().getColor(R.color.nr_outline)
                axisMinimum = 0f
                setDrawGridLines(true)
            }

            axisRight.isEnabled = false
            animateX(1000)
        }
    }

    private fun drawFrequencyChart(data: List<Pair<String, Int>>) {
        val entries = data.mapIndexed { index, pair ->
            BarEntry(index.toFloat(), pair.second.toFloat())
        }

        val labels = data.map { it.first }

        val dataSet = BarDataSet(entries, "Sessions").apply {
            color = requireContext().getColor(R.color.nr_secondary)
            valueTextColor = requireContext().getColor(R.color.nr_on_surface)
            valueTextSize = 10f
            setDrawValues(true)
        }

        val barData = BarData(dataSet)
        barData.barWidth = 0.6f

        binding.chartFrequency.apply {
            description.isEnabled = false
            legend.isEnabled = false
            setDrawGridBackground(false)
            setDrawBarShadow(false)
            setHighlightFullBarEnabled(false)
            setPinchZoom(false)
            setDoubleTapToZoomEnabled(false)
            this.data = barData

            xAxis.apply {
                valueFormatter = IndexAxisValueFormatter(labels)
                position = XAxis.XAxisPosition.BOTTOM
                granularity = 1f
                labelCount = labels.size
                textSize = 12f
                textColor = requireContext().getColor(R.color.nr_on_surface_variant)
                axisLineColor = requireContext().getColor(R.color.nr_outline)
                gridColor = requireContext().getColor(R.color.nr_outline)
                setDrawGridLines(false)
            }

            axisLeft.apply {
                textSize = 12f
                textColor = requireContext().getColor(R.color.nr_on_surface_variant)
                axisLineColor = requireContext().getColor(R.color.nr_outline)
                gridColor = requireContext().getColor(R.color.nr_outline)
                axisMinimum = 0f
                setDrawGridLines(true)
            }

            axisRight.isEnabled = false
            animateY(800)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

class PRAdapter : androidx.recyclerview.widget.ListAdapter<PRDashboardViewModel.PRItem, PRAdapter.ViewHolder>(
    object : androidx.recyclerview.widget.DiffUtil.ItemCallback<PRDashboardViewModel.PRItem>() {
        override fun areItemsTheSame(
            oldItem: PRDashboardViewModel.PRItem,
            newItem: PRDashboardViewModel.PRItem
        ): Boolean = oldItem.exerciseId == newItem.exerciseId

        override fun areContentsTheSame(
            oldItem: PRDashboardViewModel.PRItem,
            newItem: PRDashboardViewModel.PRItem
        ): Boolean = oldItem == newItem
    }
) {
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_pr, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class ViewHolder(view: View) : androidx.recyclerview.widget.RecyclerView.ViewHolder(view) {
        private val tvExerciseName = view.findViewById<com.google.android.material.textview.MaterialTextView>(R.id.tvExerciseName)
        private val tvMuscleGroup = view.findViewById<com.google.android.material.textview.MaterialTextView>(R.id.tvMuscleGroup)
        private val tvOneRM = view.findViewById<com.google.android.material.textview.MaterialTextView>(R.id.tvOneRM)
        private val tvBestSet = view.findViewById<com.google.android.material.textview.MaterialTextView>(R.id.tvBestSet)
        private val tvDate = view.findViewById<com.google.android.material.textview.MaterialTextView>(R.id.tvDate)
        private val tvVolume = view.findViewById<com.google.android.material.textview.MaterialTextView>(R.id.tvVolume)

        fun bind(item: PRDashboardViewModel.PRItem) {
            tvExerciseName.text = item.exerciseName
            tvMuscleGroup.text = item.muscleGroup
            tvOneRM.text = String.format(Locale.ROOT, "Est. 1RM: %.1f kg", item.estimatedOneRM)
            tvBestSet.text = String.format(Locale.ROOT, "Best: %d × %.1f kg", item.bestReps, item.bestWeight)
            tvDate.text = item.date.formatDate()
            tvVolume.text = String.format(Locale.ROOT, "Volume: %.0f kg", item.totalVolume)
        }
    }
}