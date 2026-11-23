package com.yourbrand.fitness.ui.progress

import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import com.yourbrand.fitness.databinding.FragmentProgressBinding

class ProgressFragment : Fragment() {

    private var _binding: FragmentProgressBinding? = null
    private val binding get() = _binding!!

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

        setupProgressUI()
    }

    private fun setupProgressUI() {
        // Setup weight chart placeholder
        binding.tvChartTitle.text = "Weight Progress"

        // Setup stats
        binding.tvMaxWeight.text = "Max: 0 kg"
        binding.tvMinWeight.text = "Min: 0 kg"
        binding.tvAvgWeight.text = "Avg: 0 kg"

        // Setup list of workout sessions
        binding.tvSessionCount.text = "0 Sessions"
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}