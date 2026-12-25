package com.yourbrand.fitness.ui.community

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
import com.yourbrand.fitness.R
import com.yourbrand.fitness.data.model.CommunityUser
import com.yourbrand.fitness.databinding.FragmentAddFriendBinding
import com.yourbrand.fitness.di.ViewModelFactory
import com.yourbrand.fitness.util.showUndo
import kotlinx.coroutines.launch

class AddFriendFragment : Fragment() {

    private var _binding: FragmentAddFriendBinding? = null
    private val binding get() = _binding!!

    private val viewModel: CommunityViewModel by viewModels {
        ViewModelFactory { CommunityViewModel(FitnessApplication.repository(requireContext())) }
    }

    companion object {
        const val DEFAULT_USER_ID = "default_user"
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAddFriendBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupObservers()
        setupClickListeners()
    }

    private fun setupObservers() {
        viewModel.searchResults.observe(viewLifecycleOwner) { results ->
            val query = binding.etSearchUsername.text.toString().trim()
            if (query.isEmpty()) return@observe
            val user = results.firstOrNull { it.name.equals(query, ignoreCase = true) } ?: results.firstOrNull()
            if (user != null) {
                showSearchResult(user)
            } else {
                hideSearchResult()
                Toast.makeText(requireContext(), "User not found", Toast.LENGTH_SHORT).show()
            }
        }
        viewModel.error.observe(viewLifecycleOwner) { message ->
            if (!message.isNullOrBlank()) {
                Toast.makeText(requireContext(), "Search failed: $message", Toast.LENGTH_SHORT).show()
                viewModel.clearError()
            }
        }
    }

    private fun setupClickListeners() {
        // Close button
        binding.toolbarAddFriend.setNavigationOnClickListener {
            findNavController().popBackStack()
        }

        // Search button
        binding.btnSearch.setOnClickListener {
            val query = binding.etSearchUsername.text.toString().trim()
            if (query.isNotEmpty()) {
                searchUser(query)
            } else {
                Toast.makeText(requireContext(), "Enter a username to search", Toast.LENGTH_SHORT).show()
            }
        }

        // Send request button (in result card)
        binding.btnSendRequest.setOnClickListener {
            val userId = binding.tvResultUsername.text.toString().removePrefix("@")
            if (userId.isNotEmpty()) {
                sendFriendRequest(userId)
            }
        }
    }

    private fun searchUser(username: String) {
        viewModel.searchUsers(username, DEFAULT_USER_ID)
    }

    private fun showSearchResult(user: CommunityUser) {
        binding.tvResultUsername.text = getString(R.string.kt_at_username, user.id)
        binding.tvResultDisplayName.text = user.name
        binding.tvResultLevel.text = getString(R.string.kt_level, user.level)
        binding.tvResultXp.text = getString(R.string.kt_xp, user.experiencePoints)
        binding.cardSearchResult.visibility = View.VISIBLE
        binding.btnSendRequest.isEnabled = true
        binding.btnSendRequest.text = getString(R.string.send_request)
    }

    private fun hideSearchResult() {
        binding.cardSearchResult.visibility = View.GONE
    }

    private fun sendFriendRequest(username: String) {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                when (val result = viewModel.sendFriendRequest(DEFAULT_USER_ID, username)) {
                    is CommunityViewModel.SendRequestResult.Already -> {
                        Toast.makeText(requireContext(), result.message, Toast.LENGTH_SHORT).show()
                    }
                    is CommunityViewModel.SendRequestResult.Sent -> {
                        showUndo("Friend request sent to $username") {
                            result.undo()
                            binding.btnSendRequest.isEnabled = true
                            binding.btnSendRequest.text = getString(R.string.send_request)
                        }
                        binding.btnSendRequest.isEnabled = false
                        binding.btnSendRequest.text = getString(R.string.kt_request_sent)
                    }
                }
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Failed to send request: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
