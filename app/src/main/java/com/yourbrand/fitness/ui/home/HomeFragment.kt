package com.yourbrand.fitness.ui.home

import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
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
        // Next workout card
        binding.nextWorkoutCard.visibility = View.GONE // Will be updated with user's actual data

        // Quick stats
        binding.textTotalWorkouts.text = "0"
        binding.textCurrentStreak.text = "0"

        // Current weight
        binding.textCurrentWeight.text = "Not set"
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}