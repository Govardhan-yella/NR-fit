package com.yourbrand.fitness.ui.profile

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.yourbrand.fitness.FitnessApplication
import com.yourbrand.fitness.data.model.User
import com.yourbrand.fitness.databinding.FragmentEditProfileBinding
import com.yourbrand.fitness.di.ViewModelFactory
import com.yourbrand.fitness.util.showUndo
import kotlinx.coroutines.launch

class EditProfileFragment : Fragment() {

    private var _binding: FragmentEditProfileBinding? = null
    private val binding get() = _binding!!

    private val viewModel: EditProfileViewModel by viewModels {
        ViewModelFactory { EditProfileViewModel(FitnessApplication.repository(requireContext())) }
    }

    private var currentUser: User? = null

    companion object {
        const val DEFAULT_USER_ID = "default_user"
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentEditProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        observeViewModel()
        setupButtons()
        viewModel.loadUser()
    }

    private fun observeViewModel() {
        viewModel.user.observe(viewLifecycleOwner) { user ->
            if (user == null) return@observe
            currentUser = user
            populateFields(user)
        }
        viewModel.error.observe(viewLifecycleOwner) { msg ->
            if (!msg.isNullOrBlank()) {
                Toast.makeText(requireContext(), "Error loading profile: $msg", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun populateFields(user: User) {
        binding.etName.setText(user.name)
        binding.etAge.setText(user.age.toString())
        binding.etHeight.setText(
            if (user.heightCm % 1f == 0f) user.heightCm.toInt().toString() else user.heightCm.toString()
        )
        binding.etWeight.setText(
            if (user.weightKg % 1f == 0f) user.weightKg.toInt().toString() else user.weightKg.toString()
        )
        binding.etTargetWeight.setText(
            if (user.targetWeightKg % 1f == 0f) user.targetWeightKg.toInt().toString() else user.targetWeightKg.toString()
        )
    }

    private fun setupButtons() {
        binding.btnSaveProfile.setOnClickListener { saveProfile() }
        binding.btnCancel.setOnClickListener { findNavController().popBackStack() }
    }

    private fun saveProfile() {
        val name = binding.etName.text.toString().trim()
        val ageText = binding.etAge.text.toString().trim()
        val heightText = binding.etHeight.text.toString().trim()
        val weightText = binding.etWeight.text.toString().trim()
        val targetWeightText = binding.etTargetWeight.text.toString().trim()

        // Validation
        var valid = true
        if (name.isEmpty()) {
            binding.tilName.error = "Name is required"
            valid = false
        } else {
            binding.tilName.error = null
        }

        val age = ageText.toIntOrNull()
        if (age == null || age < 10 || age > 100) {
            binding.tilAge.error = "Enter an age between 10 and 100"
            valid = false
        } else {
            binding.tilAge.error = null
        }

        val height = heightText.toFloatOrNull()
        if (height == null || height < 100f || height > 250f) {
            binding.tilHeight.error = "Enter a height between 100 and 250 cm"
            valid = false
        } else {
            binding.tilHeight.error = null
        }

        val weight = weightText.toFloatOrNull()
        if (weight == null || weight < 30f || weight > 300f) {
            binding.tilWeight.error = "Enter a weight between 30 and 300 kg"
            valid = false
        } else {
            binding.tilWeight.error = null
        }

        val targetWeight = targetWeightText.toFloatOrNull()
        if (targetWeight == null || targetWeight < 30f || targetWeight > 300f) {
            binding.tilTargetWeight.error = "Enter a weight between 30 and 300 kg"
            valid = false
        } else {
            binding.tilTargetWeight.error = null
        }

        if (!valid) return

        val previous = currentUser
        if (previous == null) {
            Toast.makeText(requireContext(), "Profile not loaded yet", Toast.LENGTH_SHORT).show()
            return
        }

        val updated = previous.copy(
            name = name,
            age = age ?: previous.age,
            heightCm = height ?: previous.heightCm,
            weightKg = weight ?: previous.weightKg,
            targetWeightKg = targetWeight ?: previous.targetWeightKg
        )

        lifecycleScope.launch {
            try {
                viewModel.saveUser(updated)
                currentUser = updated
                showUndo("Profile updated!") {
                    viewModel.restoreUser(previous)
                    currentUser = previous
                }
                findNavController().popBackStack()
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Error saving profile: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
