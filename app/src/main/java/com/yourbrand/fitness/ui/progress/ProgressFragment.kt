package com.yourbrand.fitness.ui.progress

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.ValueFormatter
import com.yourbrand.fitness.R
import com.yourbrand.fitness.data.model.BodyMeasurement
import com.yourbrand.fitness.data.repository.AppDatabase
import com.yourbrand.fitness.data.repository.FitnessRepository
import com.yourbrand.fitness.databinding.FragmentProgressBinding
import com.yourbrand.fitness.ui.bodymeasurement.BodyMeasurementFragment
import com.yourbrand.fitness.ui.prdashboard.PRDashboardFragment
import com.yourbrand.fitness.ui.progressphoto.ProgressPhotoFragment
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ProgressFragment : Fragment() {

    private var _binding: FragmentProgressBinding? = null
    private val binding get() = _binding!!
    private lateinit var repository: FitnessRepository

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

        lifecycleScope.launch {
            val database = AppDatabase.getInstance(requireContext())
            repository = FitnessRepository.getInstance(database)
            loadProgressData()
        }
    }

    private fun setupHubTabs() {
        binding.chipGroupProgressTabs.setOnCheckedStateChangeListener { _, checkedIds ->
            val selectedId = checkedIds.firstOrNull() ?: R.id.chipOverview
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

    private fun loadProgressData() {
        lifecycleScope.launch {
            try {
                val weightHistory = repository.getWeightHistory()
                val recentIntakes = repository.getRecentIntakes(30)
                val totalWorkouts = repository.getTotalWorkoutsCount()

                if (weightHistory.isNotEmpty()) {
                    binding.tvChartTitle.text = "Body Weight Trend"
                    setupWeightChart(weightHistory)
                    updateWeightStats(weightHistory, totalWorkouts, recentIntakes.size)
                } else {
                    binding.tvChartTitle.text = "Calorie Trend (log weight to track kg)"
                    setupCalorieFallbackChart(recentIntakes.map { it.date to it.totalCalories })
                    binding.tvMaxWeight.text = "--"
                    binding.tvMinWeight.text = "--"
                    binding.tvAvgWeight.text = "--"
                    binding.tvSessionCount.text = "$totalWorkouts workouts • ${recentIntakes.size} nutrition days"
                }
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Error loading data: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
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

        binding.tvMaxWeight.text = String.format("%.1f kg", max)
        binding.tvMinWeight.text = String.format("%.1f kg", min)
        binding.tvAvgWeight.text = String.format("%.1f kg", avg)
        binding.tvSessionCount.text = "$totalWorkouts workouts • $intakeDays nutrition days"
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
