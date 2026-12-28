package com.yourbrand.fitness.ui.progress

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.ValueFormatter
import com.yourbrand.fitness.FitnessApplication
import com.yourbrand.fitness.R
import com.yourbrand.fitness.data.model.BodyMeasurement
import com.yourbrand.fitness.databinding.FragmentProgressBinding
import com.yourbrand.fitness.di.ViewModelFactory
import com.yourbrand.fitness.ui.bodymeasurement.BodyMeasurementFragment
import com.yourbrand.fitness.ui.prdashboard.PRDashboardFragment
import com.yourbrand.fitness.ui.progressphoto.ProgressPhotoFragment
import com.yourbrand.fitness.util.NRfitMotion
import com.google.android.material.transition.MaterialSharedAxis
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ProgressFragment : Fragment() {

    private var _binding: FragmentProgressBinding? = null
    private val binding get() = _binding!!

    private val viewModel: ProgressViewModel by viewModels {
        ViewModelFactory { ProgressViewModel(FitnessApplication.repository(requireContext())) }
    }

    private var lastHubTab = 0

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProgressBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupHubTabs()
        observeViewModel()
        viewModel.loadProgress()
    }

    private fun observeViewModel() {
        viewModel.uiState.observe(viewLifecycleOwner) { state ->
            if (!state.loaded) return@observe
            renderState(state)
        }
        viewModel.error.observe(viewLifecycleOwner) { msg ->
            if (!msg.isNullOrBlank()) {
                Toast.makeText(requireContext(), "Error loading data: $msg", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun renderState(state: ProgressViewModel.ProgressUiState) {
        if (state.weightHistory.isNotEmpty()) {
            binding.tvChartTitle.text = getString(R.string.ui_body_weight_trend)
            setupWeightChart(state.weightHistory)
            updateWeightStats(state.weightHistory, state.totalWorkouts, state.intakeDays)
        } else {
            binding.tvChartTitle.text = getString(R.string.kt_calorie_trend_title)
            setupCalorieFallbackChart(state.caloriePoints)
            binding.tvMaxWeight.text = "--"
            binding.tvMinWeight.text = "--"
            binding.tvAvgWeight.text = "--"
            binding.tvSessionCount.text = resources.getQuantityString(R.plurals.kt_session_summary, state.totalWorkouts, state.totalWorkouts, state.intakeDays)
        }
    }

    private fun setupHubTabs() {
        binding.chipGroupProgressTabs.setOnCheckedStateChangeListener { _, checkedIds ->
            val selectedId = checkedIds.firstOrNull() ?: R.id.chipOverview
            val forward = selectedId >= lastHubTab
            lastHubTab = selectedId
            NRfitMotion.haptic(binding.chipGroupProgressTabs)
            NRfitMotion.sharedAxis(binding.root, MaterialSharedAxis.X, forward)
            when (selectedId) {
                R.id.chipOverview -> showOverview()
                R.id.chipPRs -> showChildTab(PRDashboardFragment())
                R.id.chipBody -> showChildTab(BodyMeasurementFragment())
                R.id.chipPhotos -> showChildTab(ProgressPhotoFragment())
            }
        }
    }

    private fun showOverview() {
        binding.progressChildContainer.visibility = View.GONE
        binding.overviewContainer.visibility = View.VISIBLE
    }

    private fun showChildTab(fragment: Fragment) {
        binding.overviewContainer.visibility = View.GONE
        binding.progressChildContainer.visibility = View.VISIBLE
        childFragmentManager.beginTransaction()
            .replace(R.id.progressChildContainer, fragment)
            .commit()
    }

    private fun setupWeightChart(data: List<BodyMeasurement>) {
        val chart = binding.weightChart
        styleMinimalChart(chart, data.map { it.date })
        val entries = data.mapIndexed { index, m -> Entry(index.toFloat(), m.value) }
        applyLineData(chart, entries, "Weight (kg)")
    }

    private fun setupCalorieFallbackChart(points: List<Pair<Long, Float>>) {
        val chart = binding.weightChart
        styleMinimalChart(chart, points.map { it.first })
        val entries = points.mapIndexed { index, p -> Entry(index.toFloat(), p.second) }
        applyLineData(chart, entries, "Calories")
    }

    private fun styleMinimalChart(chart: com.github.mikephil.charting.charts.LineChart, dates: List<Long>) {
        val textColor = ContextCompat.getColor(requireContext(), R.color.nr_on_surface_variant)
        val gridColor = ContextCompat.getColor(requireContext(), R.color.nr_stroke)

        chart.description.isEnabled = false
        chart.legend.isEnabled = false
        chart.setTouchEnabled(true)
        chart.isDragEnabled = true
        chart.setScaleEnabled(true)
        chart.setPinchZoom(true)
        chart.axisRight.isEnabled = false

        chart.axisLeft.apply {
            this.textColor = textColor
            this.gridColor = gridColor
            setDrawAxisLine(false)
        }

        chart.xAxis.apply {
            position = XAxis.XAxisPosition.BOTTOM
            granularity = 1f
            this.textColor = textColor
            setDrawGridLines(false)
            setDrawAxisLine(false)
            valueFormatter = DateAxisFormatter(dates)
        }
    }

    private fun applyLineData(chart: com.github.mikephil.charting.charts.LineChart, entries: List<Entry>, label: String) {
        val primary = ContextCompat.getColor(requireContext(), R.color.nr_primary)
        val fill = ContextCompat.getColor(requireContext(), R.color.nr_primary_soft)

        val dataSet = LineDataSet(entries, label).apply {
            color = primary
            lineWidth = 2.5f
            setCircleColor(primary)
            circleRadius = 4f
            setDrawCircleHole(false)
            setDrawValues(false)
            mode = LineDataSet.Mode.CUBIC_BEZIER
            setDrawFilled(true)
            fillColor = fill
        }
        chart.data = LineData(dataSet)
        chart.invalidate()
    }

    private fun updateWeightStats(data: List<BodyMeasurement>, totalWorkouts: Int, intakeDays: Int) {
        val values = data.map { it.value }
        val max = values.maxOrNull() ?: 0f
        val min = values.minOrNull() ?: 0f
        val avg = if (values.isNotEmpty()) values.average().toFloat() else 0f

        binding.tvMaxWeight.text = String.format(Locale.ROOT, "%.1f kg", max)
        binding.tvMinWeight.text = String.format(Locale.ROOT, "%.1f kg", min)
        binding.tvAvgWeight.text = String.format(Locale.ROOT, "%.1f kg", avg)
        binding.tvSessionCount.text = resources.getQuantityString(R.plurals.kt_session_summary, totalWorkouts, totalWorkouts, intakeDays)
    }

    private class DateAxisFormatter(private val dates: List<Long>) : ValueFormatter() {
        private val sdf = SimpleDateFormat("MM/dd", Locale.getDefault())
        override fun getFormattedValue(value: Float): String {
            val index = value.toInt()
            return if (index in dates.indices) sdf.format(Date(dates[index])) else ""
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
