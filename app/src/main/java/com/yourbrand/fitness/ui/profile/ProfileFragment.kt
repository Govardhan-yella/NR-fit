package com.yourbrand.fitness.ui.profile

import androidx.navigation.fragment.findNavController
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.yourbrand.fitness.FitnessApplication
import com.yourbrand.fitness.MainActivity
import com.yourbrand.fitness.R
import com.yourbrand.fitness.data.model.User
import com.yourbrand.fitness.databinding.FragmentProfileBinding
import com.yourbrand.fitness.di.ViewModelFactory

class ProfileFragment : Fragment() {

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!
    private val viewModel: ProfileViewModel by viewModels {
        ViewModelFactory { ProfileViewModel(FitnessApplication.repository(requireContext())) }
    }

    companion object {
        const val DEFAULT_USER_ID = ProfileViewModel.DEFAULT_USER_ID
    }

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

        // Fragment entrance animation: fade in + slide up
        binding.root.alpha = 0f
        binding.root.translationY = 24f
        binding.root.animate()
            .alpha(1f)
            .translationY(0f)
            .setDuration(requireContext().resources.getInteger(R.integer.duration_medium).toLong())
            .start()

        viewModel.user.observe(viewLifecycleOwner) { user ->
            user?.let(::showUser)
        }
        viewModel.error.observe(viewLifecycleOwner) { message ->
            if (!message.isNullOrBlank()) {
                Toast.makeText(requireContext(), "Error loading profile: $message", Toast.LENGTH_SHORT).show()
            }
        }
        viewModel.loadUser()

        binding.btnEditProfile.setOnClickListener {
            findNavController().navigate(R.id.action_open_edit_profile)
        }

        binding.btnOpenCommunity.setOnClickListener {
            findNavController().navigate(R.id.action_open_community)
        }

        binding.btnOpenPeriodization.setOnClickListener {
            findNavController().navigate(R.id.action_open_periodization)
        }

        binding.btnOpenPRDashboard.setOnClickListener {
            findNavController().navigate(R.id.action_open_pr_dashboard)
        }

        binding.switchDarkMode.isChecked = MainActivity.isDarkModeEnabled(requireContext())
        binding.switchDarkMode.setOnCheckedChangeListener { _, isChecked ->
            MainActivity.setDarkModeEnabled(requireContext(), isChecked)
        }

        val dynamicSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
        binding.rowDynamicColor.isEnabled = dynamicSupported
        binding.switchDynamicColor.isEnabled = dynamicSupported
        binding.switchDynamicColor.isChecked = MainActivity.isDynamicColorEnabled(requireContext())
        if (!dynamicSupported) {
            binding.tvDynamicColorSubtitle.setText(R.string.theme_dynamic_color_unavailable)
        }
        binding.switchDynamicColor.setOnCheckedChangeListener { _, isChecked ->
            MainActivity.setDynamicColorEnabled(requireContext(), isChecked)
            requireActivity().recreate()
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.loadUser()
    }

    private fun showUser(user: User) {
        val displayName = user.name.ifBlank { "NRfit Athlete" }
        binding.tvUserName.text = displayName
        binding.tvInitial.text = displayName.first().uppercase()
        binding.tvMemberSince.text = getString(R.string.member_since, "2024")
        binding.tvAge.text = user.age.toString()
        binding.tvHeight.text = getString(R.string.kt_height_cm, if (user.heightCm % 1f == 0f) user.heightCm.toInt() else user.heightCm)
        binding.tvWeight.text = getString(R.string.kt_weight_kg, if (user.weightKg % 1f == 0f) user.weightKg.toInt() else user.weightKg)
        binding.tvTargetWeight.text = getString(R.string.kt_weight_kg, if (user.targetWeightKg % 1f == 0f) user.targetWeightKg.toInt() else user.targetWeightKg)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
