package com.yourbrand.fitness.ui.programs

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.yourbrand.fitness.MainActivity
import com.yourbrand.fitness.R
import com.yourbrand.fitness.data.model.WorkoutProgram
import com.yourbrand.fitness.data.repository.AppDatabase
import com.yourbrand.fitness.data.repository.FitnessRepository
import com.yourbrand.fitness.databinding.FragmentProgramListBinding
import com.yourbrand.fitness.ui.periodization.PeriodizationFragment
import com.yourbrand.fitness.ui.workout.WorkoutFragment
import kotlinx.coroutines.launch

class ProgramListFragment : Fragment() {

    private var _binding: FragmentProgramListBinding? = null
    private val binding get() = _binding!!
    private lateinit var repository: FitnessRepository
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

        lifecycleScope.launch {
            val database = AppDatabase.getInstance(requireContext())
            repository = FitnessRepository.getInstance(database)
            loadPrograms()
        }
    }

    private fun loadPrograms() {
        lifecycleScope.launch {
            try {
                allPrograms = repository.getAllPrograms()
                applyFilter(binding.chipGroupProgramFilter.checkedChipId)
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Error loading programs: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun setupFilters() {
        binding.chipGroupProgramFilter.setOnCheckedStateChangeListener { _, checkedIds ->
            applyFilter(checkedIds.firstOrNull() ?: R.id.chipProgAll)
        }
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
            loadPrograms()
            binding.swipeRefresh.isRefreshing = false
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
