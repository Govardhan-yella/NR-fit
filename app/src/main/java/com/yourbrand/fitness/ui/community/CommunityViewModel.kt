package com.yourbrand.fitness.ui.community

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yourbrand.fitness.data.model.CommunityUser
import com.yourbrand.fitness.data.model.FriendActivity
import com.yourbrand.fitness.data.model.Friendship
import com.yourbrand.fitness.data.model.LeaderboardEntry
import com.yourbrand.fitness.data.model.Pod
import com.yourbrand.fitness.data.repository.FitnessRepository
import com.yourbrand.fitness.data.repository.UserAchievementWithDetails
import kotlinx.coroutines.launch

class CommunityViewModel(private val repository: FitnessRepository) : ViewModel() {

    private val _feed = MutableLiveData<List<FriendActivity>>(emptyList())
    val feed: LiveData<List<FriendActivity>> = _feed

    private val _friends = MutableLiveData<List<CommunityUser>>(emptyList())
    val friends: LiveData<List<CommunityUser>> = _friends

    private val _incomingRequests = MutableLiveData<List<Friendship>>(emptyList())
    val incomingRequests: LiveData<List<Friendship>> = _incomingRequests

    private val _pendingRequesterNames = MutableLiveData<Map<String, String>>(emptyMap())
    val pendingRequesterNames: LiveData<Map<String, String>> = _pendingRequesterNames

    private val _leaderboard = MutableLiveData<List<LeaderboardEntry>>(emptyList())
    val leaderboard: LiveData<List<LeaderboardEntry>> = _leaderboard

    private val _achievements = MutableLiveData<List<UserAchievementWithDetails>>(emptyList())
    val achievements: LiveData<List<UserAchievementWithDetails>> = _achievements

    private val _publicPods = MutableLiveData<List<Pod>>(emptyList())
    val publicPods: LiveData<List<Pod>> = _publicPods

    private val _joinedPods = MutableLiveData<List<Pod>>(emptyList())
    val joinedPods: LiveData<List<Pod>> = _joinedPods

    private val _searchResults = MutableLiveData<List<CommunityUser>>(emptyList())
    val searchResults: LiveData<List<CommunityUser>> = _searchResults

    private val _error = MutableLiveData<String?>()
    val error: LiveData<String?> = _error

    fun clearError() {
        _error.value = null
    }

    fun loadFeed(userId: String = CommunityUser.DEFAULT_USER_ID, limit: Int = 20) {
        viewModelScope.launch {
            try {
                _feed.postValue(repository.getFriendFeed(userId, limit))
                _error.postValue(null)
            } catch (e: Exception) {
                _error.postValue(e.message)
            }
        }
    }

    fun loadFriends(userId: String = CommunityUser.DEFAULT_USER_ID) {
        viewModelScope.launch {
            try {
                val friends = repository.getFriends()
                val pending = repository.getIncomingFriendRequests(userId)
                val names = pending.associate { request ->
                    request.userId to (repository.getCommunityUser(request.userId)?.name ?: request.userId)
                }
                _friends.postValue(friends)
                _incomingRequests.postValue(pending)
                _pendingRequesterNames.postValue(names)
                _error.postValue(null)
            } catch (e: Exception) {
                _error.postValue(e.message)
            }
        }
    }

    fun loadLeaderboard(period: String = "weekly", category: String = "xp", limit: Int = 50) {
        viewModelScope.launch {
            try {
                _leaderboard.postValue(repository.getLeaderboard(period, category, limit))
                _error.postValue(null)
            } catch (e: Exception) {
                _error.postValue(e.message)
            }
        }
    }

    fun loadAchievements(userId: String = CommunityUser.DEFAULT_USER_ID) {
        viewModelScope.launch {
            try {
                _achievements.postValue(repository.getUserAchievementsWithDetails(userId))
                _error.postValue(null)
            } catch (e: Exception) {
                _error.postValue(e.message)
            }
        }
    }

    fun loadPods(userId: String = CommunityUser.DEFAULT_USER_ID, limit: Int = 10) {
        viewModelScope.launch {
            try {
                _publicPods.postValue(repository.getPublicPods(limit))
                _joinedPods.postValue(repository.getJoinedPods(userId))
                _error.postValue(null)
            } catch (e: Exception) {
                _error.postValue(e.message)
            }
        }
    }

    fun searchUsers(query: String, currentUserId: String = CommunityUser.DEFAULT_USER_ID) {
        viewModelScope.launch {
            try {
                _searchResults.postValue(repository.searchCommunityUsers(query, currentUserId))
                _error.postValue(null)
            } catch (e: Exception) {
                _error.postValue(e.message)
            }
        }
    }

    /**
     * Accepts an incoming friend request. Returns an undo closure that restores the prior state.
     */
    suspend fun acceptFriendRequest(request: Friendship): suspend () -> Unit {
        val reverse = repository.getFriendship(request.friendId, request.userId)
        val accepted = request.copy(status = "accepted")
        repository.updateFriendship(accepted)
        reverse?.let { repository.updateFriendship(it.copy(status = "accepted")) }
        return {
            repository.updateFriendship(request)
            reverse?.let { repository.updateFriendship(it) }
        }
    }

    /**
     * Declines an incoming friend request. Returns an undo closure that re-inserts the request(s).
     */
    suspend fun declineFriendRequest(request: Friendship): suspend () -> Unit {
        val reverse = repository.getFriendship(request.friendId, request.userId)
        repository.deleteFriendship(request)
        reverse?.let { repository.deleteFriendship(it) }
        return {
            repository.insertFriendship(request)
            reverse?.let { repository.insertFriendship(it) }
        }
    }

    /**
     * Sends a friend request to [targetUserId]. Returns a result describing the outcome.
     * On success, the returned undo closure removes the sent request rows.
     */
    sealed class SendRequestResult {
        data class Sent(val undo: suspend () -> Unit) : SendRequestResult()
        data class Already(val message: String) : SendRequestResult()
    }

    suspend fun sendFriendRequest(
        currentUserId: String,
        targetUserId: String
    ): SendRequestResult {
        val existing = repository.getFriendship(currentUserId, targetUserId)
        if (existing != null) {
            val message = when (existing.status) {
                "accepted" -> "Already friends with $targetUserId"
                "pending" -> "Friend request already sent"
                "blocked" -> "Cannot send request"
                else -> "Request already exists"
            }
            return SendRequestResult.Already(message)
        }

        val now = System.currentTimeMillis()
        val friendship = Friendship(
            userId = currentUserId,
            friendId = targetUserId,
            status = "pending",
            createdAt = now
        )
        val reverse = Friendship(
            userId = targetUserId,
            friendId = currentUserId,
            status = "pending",
            createdAt = now
        )
        repository.insertFriendship(friendship)
        repository.insertFriendship(reverse)
        return SendRequestResult.Sent(undo = {
            repository.deleteFriendship(friendship)
            repository.deleteFriendship(reverse)
        })
    }
}
