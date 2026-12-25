package com.yourbrand.fitness.ui.periodization

import java.util.Locale

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.components.Description
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.components.YAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.yourbrand.fitness.FitnessApplication
import com.yourbrand.fitness.R
import com.yourbrand.fitness.data.model.PeriodizationType
import com.yourbrand.fitness.di.ViewModelFactory
import com.yourbrand.fitness.data.model.ProgramPhaseEntity
import com.yourbrand.fitness.data.model.WorkoutProgram
import com.yourbrand.fitness.databinding.FragmentPeriodizationBinding
import kotlinx.coroutines.launch

class PeriodizationFragment : Fragment() {

    private var _binding: FragmentPeriodizationBinding? = null
    private val binding get() = _binding!!
    private val viewModel: PeriodizationViewModel by viewModels {
        ViewModelFactory { PeriodizationViewModel(FitnessApplication.repository(requireContext())) }
    }

    private var currentProgram: WorkoutProgram? = null
    private var currentPhase: ProgramPhaseEntity? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentPeriodizationBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupListeners()
        observeData()
    }

    private fun setupListeners() {
        binding.swipeRefresh.setOnRefreshListener {
            viewModel.refresh()
            binding.swipeRefresh.isRefreshing = false
        }

        binding.fabAddPhase.setOnClickListener {
            showGeneratePhasesDialog()
        }

        binding.btnAdvancePhase.setOnClickListener {
            currentProgram?.let { program ->
                viewModel.advancePhase(program.id)
            }
        }

        binding.btnRegenerate.setOnClickListener {
            currentProgram?.let { program ->
                viewModel.generateDefaultPhases(program)
            }
        }
    }

    private fun observeData() {
        viewModel.currentProgram.observe(viewLifecycleOwner) { program ->
            currentProgram = program
            updateProgramHeader(program)
        }

        viewModel.phases.observe(viewLifecycleOwner) { phases ->
            updatePhaseChips(phases)
        }

        viewModel.selectedPhase.observe(viewLifecycleOwner) { phase ->
            currentPhase = phase
            updatePhaseDetail(phase)
        }

        viewModel.phaseProgress.observe(viewLifecycleOwner) { progress ->
            binding.progressPhase.apply {
                this.progress = progress
            }
            binding.tvProgressPercent.text = getString(R.string.kt_percent, progress)
        }
    }

    private fun updateProgramHeader(program: WorkoutProgram?) {
        program?.let { p ->
            binding.tvProgramName.text = p.name
            binding.tvCurrentWeekValue.text = resources.getQuantityString(R.plurals.kt_current_week_of, p.durationWeeks, p.currentWeek, p.durationWeeks)
            binding.tvPeriodizationTypeValue.text = formatPeriodizationType(p.periodizationType)

            binding.cardCurrentProgram.visibility = View.VISIBLE
            binding.tvNoProgram.visibility = View.GONE
        } ?: run {
            binding.cardCurrentProgram.visibility = View.GONE
            binding.tvNoProgram.visibility = View.VISIBLE
        }
    }

    private fun updatePhaseChips(phases: List<ProgramPhaseEntity>) {
        // Populate the phases into the existing rvPhases layout as chip-like rows is
        // out of scope here; show the count via the current phase card instead.
        binding.tvCurrentPhaseValue.text = when {
            phases.isEmpty() -> "None"
            else -> {
                val active = phases.firstOrNull {
                    currentProgram?.currentWeek?.let { week -> week in it.startWeek..it.endWeek } == true
                } ?: phases.first()
                getString(R.string.kt_phase_range, active.phase.displayName, active.startWeek, active.endWeek)
            }
        }
    }

    private fun updatePhaseDetail(phase: ProgramPhaseEntity?) {
        phase?.let { p ->
            binding.cardPhaseDetail.visibility = View.VISIBLE
            binding.tvPhaseDetailTitle.text = p.phase.displayName
            binding.tvFocus.text = p.focus
            binding.tvDurationWeeks.text = getString(R.string.kt_week_range, p.startWeek, p.endWeek)
            binding.tvVolumeMultiplier.text = String.format(Locale.ROOT, "×%.1f", p.volumeMultiplier)
            binding.tvIntensityMultiplier.text = String.format(Locale.ROOT, "×%.1f", p.intensityMultiplier)
            binding.tvTargetRPE.text = String.format(Locale.ROOT, "RPE %.1f", p.rpeTarget)

            // Show phase progression chart
            binding.cardPhaseChart.visibility = View.VISIBLE
            drawPhaseProgressionChart(p)

            // Show regenerate button
            binding.btnRegenerate.visibility = View.VISIBLE
        } ?: run {
            binding.cardPhaseDetail.visibility = View.GONE
            binding.cardPhaseChart.visibility = View.GONE
            binding.btnRegenerate.visibility = View.GONE
        }
    }

    private fun drawPhaseProgressionChart(phase: ProgramPhaseEntity) {
        val totalWeeks = phase.endWeek - phase.startWeek + 1
        val entries = (1..totalWeeks).map { week ->
            // Simulate progressive overload within phase
            val baseIntensity = 70f * phase.intensityMultiplier
            val progression = (week.toFloat() / totalWeeks) * 0.15f // 15% progression over phase
            Entry(
                week.toFloat(),
                baseIntensity * (1 + progression)
            )
        }

        val labels = (1..totalWeeks).map { "W$it" }

        val dataSet = LineDataSet(entries, "Projected Intensity %").apply {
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

        binding.chartPhaseProgression.apply {
            description.isEnabled = false
            legend.isEnabled = false
            setDrawGridBackground(false)
            setPinchZoom(false)
            setDoubleTapToZoomEnabled(false)
            data = lineData

            xAxis.apply {
                valueFormatter = IndexAxisValueFormatter(labels)
                position = XAxis.XAxisPosition.BOTTOM
                granularity = 1f
                labelCount = labels.size
                textSize = 10f
                textColor = requireContext().getColor(R.color.nr_on_surface_variant)
                axisLineColor = requireContext().getColor(R.color.nr_outline)
                gridColor = requireContext().getColor(R.color.nr_outline)
                setDrawGridLines(false)
            }

            axisLeft.apply {
                textSize = 10f
                textColor = requireContext().getColor(R.color.nr_on_surface_variant)
                axisLineColor = requireContext().getColor(R.color.nr_outline)
                gridColor = requireContext().getColor(R.color.nr_outline)
                axisMinimum = 0f
                axisMaximum = 100f
                setDrawGridLines(true)
            }

            axisRight.isEnabled = false
            animateX(1000)
        }
    }

    private fun showGeneratePhasesDialog() {
        currentProgram?.let { program ->
            if (program.periodizationType == PeriodizationType.NONE) {
                showPeriodizationTypeDialog(program)
            } else {
                viewModel.generateDefaultPhases(program)
            }
        } ?: run {
            // No program selected, show dialog to select/create one
            showNoProgramDialog()
        }
    }

    private fun showPeriodizationTypeDialog(program: WorkoutProgram) {
        val types = arrayOf(
            PeriodizationType.LINEAR,
            PeriodizationType.UNDULATING,
            PeriodizationType.BLOCK,
            PeriodizationType.CONJUGATE
        )

        val names = types.map { formatPeriodizationType(it) }.toTypedArray()

        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Choose Periodization Model")
            .setSingleChoiceItems(names, 0) { _, which ->
                // Just store selection - actual update happens on positive button
            }
            .setPositiveButton("Generate") { dialog, which ->
                val selectedType = types[(dialog as androidx.appcompat.app.AlertDialog).listView.checkedItemPosition]
                val updatedProgram = program.copy(periodizationType = selectedType)
                // Phases are generated from the updated program copy
                viewModel.generateDefaultPhases(updatedProgram)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showNoProgramDialog() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("No Active Program")
            .setMessage("Create or select a workout program from the Programs tab to use periodization.")
            .setPositiveButton("Go to Programs") { _, _ ->
                // Navigate to programs tab - would need navigation controller
            }
            .setNegativeButton("OK", null)
            .show()
    }

    private fun formatPeriodizationType(type: PeriodizationType): String {
        return when (type) {
            PeriodizationType.NONE -> "None"
            PeriodizationType.LINEAR -> "Linear"
            PeriodizationType.UNDULATING -> "Undulating (Weekly)"
            PeriodizationType.BLOCK -> "Block"
            PeriodizationType.CONJUGATE -> "Conjugate"
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}