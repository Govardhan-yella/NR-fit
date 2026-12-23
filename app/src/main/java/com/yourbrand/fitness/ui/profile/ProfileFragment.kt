package com.yourbrand.fitness.ui.profile

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.yourbrand.fitness.MainActivity
import com.yourbrand.fitness.R
import com.yourbrand.fitness.data.model.User
import com.yourbrand.fitness.data.repository.AppDatabase
import com.yourbrand.fitness.data.repository.FitnessRepository
import com.yourbrand.fitness.databinding.FragmentProfileBinding
import com.yourbrand.fitness.ui.community.CommunityFragment
import com.yourbrand.fitness.ui.periodization.PeriodizationFragment
import com.yourbrand.fitness.ui.prdashboard.PRDashboardFragment
import kotlinx.coroutines.launch

class ProfileFragment : Fragment() {

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!
    private lateinit var repository: FitnessRepository

    companion object {
        const val DEFAULT_USER_ID = "default_user"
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

        lifecycleScope.launch {
            val database = AppDatabase.getInstance(requireContext())
            repository = FitnessRepository.getInstance(database)
            loadProfile()
        }

        val nav = activity as? MainActivity

        binding.btnEditProfile.setOnClickListener {
            nav?.openFragment(EditProfileFragment())
        }

        binding.btnOpenCommunity.setOnClickListener {
            nav?.openFragment(CommunityFragment())
        }

        binding.btnOpenPeriodization.setOnClickListener {
            nav?.openFragment(PeriodizationFragment())
        }

        binding.btnOpenPRDashboard.setOnClickListener {
            nav?.openFragment(PRDashboardFragment())
        }

        binding.switchDarkMode.isChecked = MainActivity.isDarkModeEnabled(requireContext())
        binding.switchDarkMode.setOnCheckedChangeListener { _, isChecked ->
            MainActivity.setDarkModeEnabled(requireContext(), isChecked)
        }
    }

    override fun onResume() {
        super.onResume()
        if (::repository.isInitialized) {
            loadProfile()
        }
    }

    private fun loadProfile() {
        lifecycleScope.launch {
            try {
                val user = repository.getUser(DEFAULT_USER_ID) ?: createDefaultUser()
                showUser(user)
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Error loading profile: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private suspend fun createDefaultUser(): User {
        val user = User(
            id = DEFAULT_USER_ID,
            name = "NRfit Athlete",
            age = 30,
            heightCm = 175f,
            weightKg = 75f,
            targetWeightKg = 70f
        )
        repository.insertUser(user)
        return user
    }

    private fun showUser(user: User) {
        val displayName = user.name.ifBlank { "NRfit Athlete" }
        binding.tvUserName.text = displayName
        binding.tvInitial.text = displayName.first().uppercase()
        binding.tvMemberSince.text = getString(R.string.member_since, "2024")
        binding.tvAge.text = user.age.toString()
        binding.tvHeight.text = "${if (user.heightCm % 1f == 0f) user.heightCm.toInt() else user.heightCm} cm"
        binding.tvWeight.text = "${if (user.weightKg % 1f == 0f) user.weightKg.toInt() else user.weightKg} kg"
        binding.tvTargetWeight.text = "${if (user.targetWeightKg % 1f == 0f) user.targetWeightKg.toInt() else user.targetWeightKg} kg"
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
