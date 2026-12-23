package com.yourbrand.fitness.ui.programs

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.yourbrand.fitness.FitnessApplication
import com.yourbrand.fitness.MainActivity
import com.yourbrand.fitness.R
import com.yourbrand.fitness.data.model.WorkoutProgram
import com.yourbrand.fitness.databinding.FragmentProgramListBinding
import com.yourbrand.fitness.di.ViewModelFactory
import com.yourbrand.fitness.ui.periodization.PeriodizationFragment
import com.yourbrand.fitness.ui.workout.WorkoutFragment

class ProgramListFragment : Fragment() {

    private var _binding: FragmentProgramListBinding? = null
    private val binding get() = _binding!!
    private val viewModel: ProgramListViewModel by viewModels {
        ViewModelFactory { ProgramListViewModel(FitnessApplication.repository(requireContext())) }
    }
    private lateinit var adapter: ProgramAdapter
    private var allPrograms: List<WorkoutProgram> = emptyList()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProgramListBinding.inflate(inflater, container, false)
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

        setupRecyclerView()
        setupFilters()
        setupSwipeToRefresh()

        binding.cardPeriodizationBanner.setOnClickListener {
            (activity as? MainActivity)?.openFragment(PeriodizationFragment())
        }

        viewModel.programs.observe(viewLifecycleOwner) { programs ->
            allPrograms = programs
            applyFilter(binding.chipGroupProgramFilter.checkedChipId)
        }
        viewModel.error.observe(viewLifecycleOwner) { message ->
            if (!message.isNullOrBlank()) {
                Toast.makeText(requireContext(), "Error loading programs: $message", Toast.LENGTH_SHORT).show()
            }
        }
        viewModel.loadPrograms()
    }

    private fun applyFilter(checkedId: Int) {
        val filtered = when (checkedId) {
            R.id.chipProgShort -> allPrograms.filter { it.estimatedDurationMinutes <= 35 }
                .ifEmpty { allPrograms }
            R.id.chipProgBeginner -> allPrograms.filter { it.difficultyLevel <= 2 }
            R.id.chipProgAdvanced -> allPrograms.filter { it.difficultyLevel >= 3 }
            else -> allPrograms
        }
        adapter.submitList(filtered)
        binding.recyclerView.post {
            val rv = binding.recyclerView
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
        val empty = filtered.isEmpty()
        binding.recyclerView.visibility = if (empty) View.GONE else View.VISIBLE
        binding.emptyProgramsContainer.visibility = if (empty) View.VISIBLE else View.GONE
    }

    private fun setupFilters() {
        binding.chipGroupProgramFilter.setOnCheckedStateChangeListener { _, checkedIds ->
            applyFilter(checkedIds.firstOrNull() ?: R.id.chipProgAll)
        }
    }

    private fun setupRecyclerView() {
        adapter = ProgramAdapter { program ->
            (activity as? MainActivity)?.openFragment(
                WorkoutFragment.newInstance(program.id, program.name)
            )
        }
        binding.recyclerView.layoutManager = LinearLayoutManager(context)
        binding.recyclerView.adapter = adapter
    }

    private fun setupSwipeToRefresh() {
        binding.swipeRefresh.setOnRefreshListener {
            viewModel.loadPrograms()
            binding.swipeRefresh.isRefreshing = false
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
