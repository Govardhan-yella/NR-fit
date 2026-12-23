package com.yourbrand.fitness.ui.community

import androidx.navigation.fragment.findNavController
import com.yourbrand.fitness.FitnessApplication

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.google.android.material.textfield.TextInputLayout
import com.yourbrand.fitness.R
import com.yourbrand.fitness.data.repository.CommunityUserDao
import com.yourbrand.fitness.data.repository.FriendshipDao
import com.yourbrand.fitness.databinding.FragmentAddFriendBinding
import com.yourbrand.fitness.util.showUndo
import kotlinx.coroutines.launch

class AddFriendFragment : Fragment() {

    private var _binding: FragmentAddFriendBinding? = null
    private val binding get() = _binding!!
    private lateinit var communityUserDao: CommunityUserDao
    private lateinit var friendshipDao: FriendshipDao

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

        val database = FitnessApplication.container(requireContext()).database
        communityUserDao = database.communityUserDao()
        friendshipDao = database.friendshipDao()

        setupClickListeners()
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
        lifecycleScope.launch {
            try {
                val results = communityUserDao.searchUsers(username, DEFAULT_USER_ID)
                val user = results.firstOrNull { it.name.equals(username, ignoreCase = true) }
                    ?: results.firstOrNull()
                if (user != null) {
                    showSearchResult(user)
                } else {
                    hideSearchResult()
                    Toast.makeText(requireContext(), "User not found", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Search failed: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun showSearchResult(user: com.yourbrand.fitness.data.model.CommunityUser) {
        binding.tvResultUsername.text = "@${user.id}"
        binding.tvResultDisplayName.text = user.name
        binding.tvResultLevel.text = "Level ${user.level}"
        binding.tvResultXp.text = "${user.experiencePoints} XP"
        binding.cardSearchResult.visibility = View.VISIBLE
        binding.btnSendRequest.isEnabled = true
        binding.btnSendRequest.text = "Send Request"
    }

    private fun hideSearchResult() {
        binding.cardSearchResult.visibility = View.GONE
    }

    private fun sendFriendRequest(username: String) {
        lifecycleScope.launch {
            try {
                // Check if already friends or request exists
                val existingFriendship = friendshipDao.getFriendship(DEFAULT_USER_ID, username)
                if (existingFriendship != null) {
                    when (existingFriendship.status) {
                        "accepted" -> Toast.makeText(requireContext(), "Already friends with $username", Toast.LENGTH_SHORT).show()
                        "pending" -> Toast.makeText(requireContext(), "Friend request already sent", Toast.LENGTH_SHORT).show()
                        "blocked" -> Toast.makeText(requireContext(), "Cannot send request", Toast.LENGTH_SHORT).show()
                    }
                    return@launch
                }

                // Create new friend request
                val friendship = com.yourbrand.fitness.data.model.Friendship(
                    userId = DEFAULT_USER_ID,
                    friendId = username,
                    status = "pending",
                    createdAt = System.currentTimeMillis()
                )
                friendshipDao.insertFriendship(friendship)

                // Also create reverse entry for the other user (they'll see incoming request)
                val reverseFriendship = com.yourbrand.fitness.data.model.Friendship(
                    userId = username,
                    friendId = DEFAULT_USER_ID,
                    status = "pending",
                    createdAt = System.currentTimeMillis()
                )
                friendshipDao.insertFriendship(reverseFriendship)

                showUndo("Friend request sent to $username") {
                    friendshipDao.deleteFriendship(friendship)
                    friendshipDao.deleteFriendship(reverseFriendship)
                    binding.btnSendRequest.isEnabled = true
                    binding.btnSendRequest.text = "Send Request"
                }
                binding.btnSendRequest.isEnabled = false
                binding.btnSendRequest.text = "Request Sent"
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