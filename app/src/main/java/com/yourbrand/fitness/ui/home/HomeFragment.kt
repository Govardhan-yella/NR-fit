package com.yourbrand.fitness.ui.home

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.ViewGroup
import com.yourbrand.fitness.databinding.FragmentHomeBinding

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupUI()
    }

    private fun setupUI() {
        // Ensure all views are visible
        binding.nextWorkoutCard.visibility = View.VISIBLE
        binding.tvWorkoutTitle.visibility = View.VISIBLE

        // Set sample data for testing
        binding.tvWorkoutTitle.text = "Next Workout"
        binding.textTotalWorkouts.text = "5"
        binding.textCurrentStreak.text = "7"
        binding.textCurrentWeight.text = "70 kg"
        binding.tvWeightValue.text = "70 kg"
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}