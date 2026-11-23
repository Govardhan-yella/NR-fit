package com.yourbrand.fitness.ui.profile

import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import com.yourbrand.fitness.databinding.FragmentProfileBinding

class ProfileFragment : Fragment() {

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupProfileUI()
    }

    private fun setupProfileUI() {
        // Profile header
        binding.tvUserName.text = "NR fit"

        // Stats
        binding.tvAge.text = "Age: 30"
        binding.tvHeight.text = "Height: 175 cm"
        binding.tvWeight.text = "Weight: 75 kg"
        binding.tvTargetWeight.text = "Target: 70 kg"

        // Edit button
        binding.btnEditProfile.setOnClickListener {
            // TODO: Navigate to edit profile screen
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}