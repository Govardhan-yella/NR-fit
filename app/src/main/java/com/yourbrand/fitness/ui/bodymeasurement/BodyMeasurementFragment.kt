package com.yourbrand.fitness.ui.bodymeasurement

import java.util.Locale

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Spinner
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.components.Description
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.components.YAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textview.MaterialTextView
import com.google.android.material.button.MaterialButton
import com.yourbrand.fitness.FitnessApplication
import com.yourbrand.fitness.R
import com.yourbrand.fitness.data.model.BodyMeasurement
import com.yourbrand.fitness.di.ViewModelFactory
import com.yourbrand.fitness.databinding.FragmentBodyMeasurementBinding
import com.yourbrand.fitness.util.formatDate
import com.yourbrand.fitness.util.showUndo
import kotlinx.coroutines.launch

class BodyMeasurementFragment : Fragment() {

    private var _binding: FragmentBodyMeasurementBinding? = null
    private val binding get() = _binding!!
    private val viewModel: BodyMeasurementViewModel by viewModels {
        ViewModelFactory { BodyMeasurementViewModel(FitnessApplication.repository(requireContext())) }
    }

    private val circumferenceAdapter = CircumferenceAdapter { measurement ->
        viewModel.deleteMeasurement(measurement.id)
        showUndo("Measurement deleted") { viewModel.restoreMeasurement(measurement) }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentBodyMeasurementBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupRecyclerView()
        setupListeners()
        observeData()
    }

    private fun setupRecyclerView() {
        binding.rvCircumferences.layoutManager = LinearLayoutManager(requireContext())
        binding.rvCircumferences.adapter = circumferenceAdapter
    }

    private fun setupListeners() {
        binding.swipeRefresh.setOnRefreshListener {
            viewModel.refresh()
            binding.swipeRefresh.isRefreshing = false
        }

        binding.btnAddWeight.setOnClickListener { showMeasurementDialog(BodyMeasurement.MeasurementType.WEIGHT) }
        binding.btnAddBodyFat.setOnClickListener { showMeasurementDialog(BodyMeasurement.MeasurementType.BODY_FAT) }
        binding.fabAddMeasurement.setOnClickListener { showCircumferenceDialog() }
    }

    private fun observeData() {
        viewModel.latestWeight.observe(viewLifecycleOwner) { measurement ->
            updateWeightDisplay(measurement)
        }

        viewModel.latestBodyFat.observe(viewLifecycleOwner) { measurement ->
            updateBodyFatDisplay(measurement)
        }

        viewModel.weightHistory.observe(viewLifecycleOwner) { history ->
            drawWeightChart(history)
        }

        viewModel.bodyFatHistory.observe(viewLifecycleOwner) { history ->
            drawBodyFatChart(history)
        }

        viewModel.circumferences.observe(viewLifecycleOwner) { measurements ->
            circumferenceAdapter.submitList(measurements)
        }

        viewModel.weightChange.observe(viewLifecycleOwner) { change ->
            updateWeightChange(change)
        }
    }

    private fun updateWeightDisplay(measurement: BodyMeasurement?) {
        measurement?.let {
            binding.tvCurrentWeight.text = String.format(Locale.ROOT, "%.1f kg", it.value)
            binding.tvWeightTrend.text = getString(R.string.last_measured, it.date.formatDate())
        } ?: run {
            binding.tvCurrentWeight.text = getString(R.string.kt_dash_kg)
            binding.tvWeightTrend.text = getString(R.string.no_weight_data)
        }
    }

    private fun updateBodyFatDisplay(measurement: BodyMeasurement?) {
        measurement?.let {
            binding.tvCurrentBodyFat.text = String.format(Locale.ROOT, "%.1f%%", it.value)
            binding.tvBodyFatCategory.text = getBodyFatCategory(it.value, requireActivity().getSharedPreferences("user_prefs", 0).getString("gender", "male") ?: "male")
            binding.tvBodyFatCategory.append(" • ")
            binding.tvBodyFatCategory.append(getString(R.string.last_measured, it.date.formatDate()))
        } ?: run {
            binding.tvCurrentBodyFat.text = "--%"
            binding.tvBodyFatCategory.text = getString(R.string.no_body_fat_data)
        }
    }

    private fun updateWeightChange(change: Float?) {
        change?.let {
            val prefix = if (it >= 0) "+" else ""
            binding.tvWeightChangeValue.text = String.format(Locale.ROOT, "%s%.1f kg", prefix, it)
            binding.tvWeightChangeValue.setTextColor(
                if (it >= 0) Color.parseColor("#E53935") else Color.parseColor("#2E7D32")
            )
        } ?: run {
            binding.tvWeightChangeValue.text = "--"
            binding.tvWeightChangeValue.setTextColor(requireContext().getColor(android.R.color.darker_gray))
        }
    }

    private fun drawWeightChart(history: List<BodyMeasurement>) {
        if (history.isEmpty()) return

        val entries = history.mapIndexed { index, m ->
            Entry(index.toFloat(), m.value)
        }

        val dataSet = LineDataSet(entries, "Weight (kg)").apply {
            color = requireContext().getColor(R.color.nr_primary)
            valueTextColor = requireContext().getColor(R.color.nr_primary)
            valueTextSize = 10f
            lineWidth = 2f
            circleRadius = 4f
            setCircleColor(requireContext().getColor(R.color.nr_primary))
            mode = LineDataSet.Mode.CUBIC_BEZIER
            setDrawFilled(true)
            fillColor = requireContext().getColor(R.color.nr_primary)
            fillAlpha = 30
            setDrawValues(true)
        }

        val data = LineData(dataSet)
        binding.ivWeightChart.apply {
            // Using a simple approach - in production you'd use a proper chart view
            // For now, we'll set a placeholder
        }
        // Note: For full chart, replace AppCompatImageView with LineChart in XML
    }

    private fun drawBodyFatChart(history: List<BodyMeasurement>) {
        // Similar chart drawing for body fat
    }

    private fun showMeasurementDialog(type: BodyMeasurement.MeasurementType) {
        val dialog = BottomSheetDialog(requireContext())
        val view = layoutInflater.inflate(R.layout.dialog_add_measurement, requireView().findViewById(android.R.id.content), false)
        dialog.setContentView(view)

        val etValue = view.findViewById<TextInputEditText>(R.id.etValue)
        val tvTitle = view.findViewById<MaterialTextView>(R.id.tvTitle)
        val btnSave = view.findViewById<MaterialButton>(R.id.btnSave)

        when (type) {
            BodyMeasurement.MeasurementType.WEIGHT -> {
                tvTitle.text = getString(R.string.add_weight)
                etValue.hint = "kg"
            }
            BodyMeasurement.MeasurementType.BODY_FAT -> {
                tvTitle.text = getString(R.string.add_body_fat)
                etValue.hint = "%"
            }
            else -> {
                tvTitle.text = getString(R.string.add_measurement)
                etValue.hint = ""
            }
        }

        btnSave.setOnClickListener {
            etValue.text?.toString()?.toFloatOrNull()?.let { value ->
                lifecycleScope.launch {
                    val id = viewModel.addMeasurement(type, value)
                    dialog.dismiss()
                    showUndo(getString(R.string.measurement_saved)) { viewModel.deleteMeasurement(id) }
                }
            } ?: Toast.makeText(requireContext(), R.string.invalid_value, Toast.LENGTH_SHORT).show()
        }

        dialog.show()
    }

    private fun showCircumferenceDialog() {
        val dialog = BottomSheetDialog(requireContext())
        val view = layoutInflater.inflate(R.layout.dialog_add_circumference, requireView().findViewById(android.R.id.content), false)
        dialog.setContentView(view)

        val spinner = view.findViewById<Spinner>(R.id.spinnerBodyPart)
        val etValue = view.findViewById<TextInputEditText>(R.id.etValue)
        val btnSave = view.findViewById<MaterialButton>(R.id.btnSave)

        val bodyParts = resources.getStringArray(R.array.circumference_body_parts)
        spinner.adapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_dropdown_item,
            bodyParts
        )

        btnSave.setOnClickListener {
            etValue.text?.toString()?.toFloatOrNull()?.let { value ->
                val bodyPart = spinner.selectedItem as String
                lifecycleScope.launch {
                    val id = viewModel.addCircumference(bodyPart, value)
                    dialog.dismiss()
                    showUndo(getString(R.string.measurement_saved)) { viewModel.deleteMeasurement(id) }
                }
            } ?: Toast.makeText(requireContext(), R.string.invalid_value, Toast.LENGTH_SHORT).show()
        }

        dialog.show()
    }

    private fun getBodyFatCategory(bodyFat: Float, gender: String): String {
        return when (gender) {
            "male" -> when {
                bodyFat < 6 -> getString(R.string.essential_fat)
                bodyFat < 14 -> getString(R.string.athletic)
                bodyFat < 18 -> getString(R.string.fitness)
                bodyFat < 25 -> getString(R.string.average)
                else -> getString(R.string.obese)
            }
            else -> when {
                bodyFat < 14 -> getString(R.string.essential_fat)
                bodyFat < 21 -> getString(R.string.athletic)
                bodyFat < 25 -> getString(R.string.fitness)
                bodyFat < 32 -> getString(R.string.average)
                else -> getString(R.string.obese)
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

class CircumferenceAdapter(
    private val onDelete: (BodyMeasurement) -> Unit
) : ListAdapter<BodyMeasurement, CircumferenceAdapter.ViewHolder>(DiffCallback()) {
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_circumference, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position), onDelete)
    }

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        private val tvBodyPart: MaterialTextView = view.findViewById(R.id.tvBodyPart)
        private val tvValue: MaterialTextView = view.findViewById(R.id.tvValue)
        private val tvDate: MaterialTextView = view.findViewById(R.id.tvDate)
        private val btnDelete: MaterialButton = view.findViewById(R.id.btnDelete)

        fun bind(measurement: BodyMeasurement, onDelete: (BodyMeasurement) -> Unit) {
            tvBodyPart.text = measurement.bodyPart ?: measurement.type.name
            tvValue.text = String.format(Locale.ROOT, "%.1f cm", measurement.value)
            tvDate.text = measurement.date.formatDate()
            btnDelete.setOnClickListener { onDelete(measurement) }
        }
    }

    private class DiffCallback : DiffUtil.ItemCallback<BodyMeasurement>() {
        override fun areItemsTheSame(oldItem: BodyMeasurement, newItem: BodyMeasurement): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: BodyMeasurement, newItem: BodyMeasurement): Boolean {
            return oldItem == newItem
        }
    }
}