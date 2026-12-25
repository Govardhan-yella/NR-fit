package com.yourbrand.fitness.ui.community

import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.tabs.TabLayoutMediator
import com.yourbrand.fitness.FitnessApplication
import com.yourbrand.fitness.R
import com.yourbrand.fitness.data.model.CommunityUser
import com.yourbrand.fitness.databinding.FragmentCommunityBinding
import com.yourbrand.fitness.di.ViewModelFactory
import com.yourbrand.fitness.util.formatDate
import com.yourbrand.fitness.util.showUndo
import kotlinx.coroutines.launch

class CommunityFragment : Fragment() {

    private var _binding: FragmentCommunityBinding? = null
    private val binding get() = _binding!!

    companion object {
        const val DEFAULT_USER_ID = "default_user"
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCommunityBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupTabs()
        setupClickListeners()
    }

    private fun setupTabs() {
        val adapter = CommunityPagerAdapter(this)
        binding.viewPager.adapter = adapter
        TabLayoutMediator(binding.tabLayout, binding.viewPager) { tab, position ->
            when (position) {
                0 -> tab.text = "Feed"
                1 -> tab.text = "Friends"
                2 -> tab.text = "Leaderboard"
                3 -> tab.text = "Achievements"
                4 -> tab.text = "Pods"
            }
        }.attach()
    }

    private fun setupClickListeners() {
        binding.fabAddFriend.setOnClickListener {
            findNavController().navigate(R.id.action_open_add_friend)
        }
        binding.toolbar.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.action_search -> {
                    findNavController().navigate(R.id.action_open_add_friend)
                    true
                }
                R.id.action_notifications -> {
                    showNotifications()
                    true
                }
                else -> false
            }
        }
    }

    private fun showNotifications() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val repo = FitnessApplication.repository(requireContext())
                val requests = repo.getIncomingFriendRequests(DEFAULT_USER_ID)
                val messages = requests.map { request ->
                    val name = repo.getCommunityUser(request.userId)?.name ?: request.userId
                    "$name sent you a friend request"
                }
                com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
                    .setTitle("Notifications")
                    .setItems(
                        if (messages.isEmpty()) arrayOf("You're all caught up") else messages.toTypedArray(),
                        null
                    )
                    .setPositiveButton("OK", null)
                    .show()
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Could not load notifications", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

class CommunityPagerAdapter(fragment: Fragment) : androidx.viewpager2.adapter.FragmentStateAdapter(fragment) {
    override fun getItemCount(): Int = 5

    override fun createFragment(position: Int): Fragment = when (position) {
        0 -> CommunityFeedFragment()
        1 -> FriendsFragment()
        2 -> LeaderboardFragment()
        3 -> AchievementsFragment()
        4 -> PodsFragment()
        else -> CommunityFeedFragment()
    }
}

// Feed Fragment
class CommunityFeedFragment : Fragment() {
    private val feedAdapter = FeedAdapter(emptyList())
    private val viewModel: CommunityViewModel by viewModels {
        ViewModelFactory { CommunityViewModel(FitnessApplication.repository(requireContext())) }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        return inflater.inflate(R.layout.fragment_community_feed, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        view.findViewById<RecyclerView>(R.id.feedRecycler).apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = feedAdapter
        }
        viewModel.feed.observe(viewLifecycleOwner) { activities ->
            feedAdapter.updateItems(activities)
        }
        viewModel.error.observe(viewLifecycleOwner) { message ->
            if (!message.isNullOrBlank()) {
                Toast.makeText(requireContext(), "Error loading feed: $message", Toast.LENGTH_SHORT).show()
                viewModel.clearError()
            }
        }
        loadFeed()
    }

    private fun loadFeed() {
        viewModel.loadFeed(CommunityUser.DEFAULT_USER_ID, 20)
    }
}

// Friends Fragment
class FriendsFragment : Fragment() {
    private lateinit var friendsAdapter: FriendsAdapter
    private val viewModel: CommunityViewModel by viewModels {
        ViewModelFactory { CommunityViewModel(FitnessApplication.repository(requireContext())) }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        return inflater.inflate(R.layout.fragment_friends, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        friendsAdapter = FriendsAdapter(
            friends = emptyList(),
            pending = emptyList(),
            onClick = { },
            onAccept = { request -> respondToRequest(request, accept = true) },
            onDecline = { request -> respondToRequest(request, accept = false) }
        )
        view.findViewById<RecyclerView>(R.id.friendsRecycler).apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = friendsAdapter
        }
        viewModel.friends.observe(viewLifecycleOwner) { renderFriends() }
        viewModel.incomingRequests.observe(viewLifecycleOwner) { renderFriends() }
        viewModel.pendingRequesterNames.observe(viewLifecycleOwner) { renderFriends() }
        viewModel.error.observe(viewLifecycleOwner) { message ->
            if (!message.isNullOrBlank()) {
                Toast.makeText(requireContext(), "Error loading friends: $message", Toast.LENGTH_SHORT).show()
                viewModel.clearError()
            }
        }
        loadFriends()
    }

    private fun renderFriends() {
        val friends = viewModel.friends.value.orEmpty()
        val pending = viewModel.incomingRequests.value.orEmpty()
        friendsAdapter.updateData(friends, pending, viewModel.pendingRequesterNames.value.orEmpty())
        view?.findViewById<View>(R.id.emptyFriends)?.visibility =
            if (friends.isEmpty() && pending.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun loadFriends() {
        viewModel.loadFriends(CommunityUser.DEFAULT_USER_ID)
    }

    private fun respondToRequest(request: com.yourbrand.fitness.data.model.Friendship, accept: Boolean) {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val undo = if (accept) {
                    viewModel.acceptFriendRequest(request)
                } else {
                    viewModel.declineFriendRequest(request)
                }
                val message = if (accept) "Friend request accepted" else "Friend request declined"
                loadFriends()
                showUndo(message) {
                    undo()
                    loadFriends()
                }
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Could not update request: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
}

// Leaderboard Fragment
class LeaderboardFragment : Fragment() {
    private val leaderboardAdapter = LeaderboardAdapter(emptyList())
    private val viewModel: CommunityViewModel by viewModels {
        ViewModelFactory { CommunityViewModel(FitnessApplication.repository(requireContext())) }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        return inflater.inflate(R.layout.fragment_leaderboard, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        view.findViewById<RecyclerView>(R.id.leaderboardRecycler).apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = leaderboardAdapter
        }
        viewModel.leaderboard.observe(viewLifecycleOwner) { entries ->
            leaderboardAdapter.updateItems(entries)
            view.findViewById<View>(R.id.emptyLeaderboard)?.visibility =
                if (entries.isEmpty()) View.VISIBLE else View.GONE
        }
        viewModel.error.observe(viewLifecycleOwner) { message ->
            if (!message.isNullOrBlank()) {
                Toast.makeText(requireContext(), "Error loading leaderboard: $message", Toast.LENGTH_SHORT).show()
                viewModel.clearError()
            }
        }
        loadLeaderboard()
    }

    private fun loadLeaderboard() {
        viewModel.loadLeaderboard("weekly", "xp", 50)
    }
}

// Achievements Fragment
class AchievementsFragment : Fragment() {
    private val achievementsAdapter = AchievementsAdapter(emptyList())
    private val viewModel: CommunityViewModel by viewModels {
        ViewModelFactory { CommunityViewModel(FitnessApplication.repository(requireContext())) }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        return inflater.inflate(R.layout.fragment_achievements, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        view.findViewById<RecyclerView>(R.id.achievementsRecycler).apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = achievementsAdapter
        }
        viewModel.achievements.observe(viewLifecycleOwner) { achievements ->
            achievementsAdapter.updateItems(achievements)
            view.findViewById<View>(R.id.emptyAchievements)?.visibility =
                if (achievements.isEmpty()) View.VISIBLE else View.GONE
        }
        viewModel.error.observe(viewLifecycleOwner) { message ->
            if (!message.isNullOrBlank()) {
                Toast.makeText(requireContext(), "Error loading achievements: $message", Toast.LENGTH_SHORT).show()
                viewModel.clearError()
            }
        }
        loadAchievements()
    }

    private fun loadAchievements() {
        viewModel.loadAchievements(CommunityUser.DEFAULT_USER_ID)
    }
}

// Pods Fragment
class PodsFragment : Fragment() {
    private val podsAdapter = PodsAdapter(emptyList(), emptyList()) { }
    private val viewModel: CommunityViewModel by viewModels {
        ViewModelFactory { CommunityViewModel(FitnessApplication.repository(requireContext())) }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        return inflater.inflate(R.layout.fragment_pods, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        view.findViewById<RecyclerView>(R.id.discoverPodsRecycler).apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = podsAdapter
        }
        viewModel.publicPods.observe(viewLifecycleOwner) { renderPods() }
        viewModel.joinedPods.observe(viewLifecycleOwner) { renderPods() }
        viewModel.error.observe(viewLifecycleOwner) { message ->
            if (!message.isNullOrBlank()) {
                Toast.makeText(requireContext(), "Error loading pods: $message", Toast.LENGTH_SHORT).show()
                viewModel.clearError()
            }
        }
        loadPods()
    }

    private fun renderPods() {
        val publicPods = viewModel.publicPods.value.orEmpty()
        val joinedPods = viewModel.joinedPods.value.orEmpty()
        podsAdapter.updateData(publicPods, joinedPods)
        view?.findViewById<View>(R.id.emptyPods)?.visibility =
            if (publicPods.isEmpty() && joinedPods.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun loadPods() {
        viewModel.loadPods(CommunityUser.DEFAULT_USER_ID, 10)
    }
}

// Adapters
class FeedAdapter(items: List<com.yourbrand.fitness.data.model.FriendActivity>) :
    ListAdapter<com.yourbrand.fitness.data.model.FriendActivity, FeedAdapter.ViewHolder>(FEED_DIFF) {

    init { submitList(items) }

    fun updateItems(newItems: List<com.yourbrand.fitness.data.model.FriendActivity>) = submitList(newItems)

    inner class ViewHolder(view: View) : androidx.recyclerview.widget.RecyclerView.ViewHolder(view) {
        private val tvUserName = view.findViewById<com.google.android.material.textview.MaterialTextView>(R.id.tvUserName)
        private val tvActivityText = view.findViewById<com.google.android.material.textview.MaterialTextView>(R.id.tvActivityText)
        private val tvTimestamp = view.findViewById<com.google.android.material.textview.MaterialTextView>(R.id.tvTimestamp)

        fun bind(activity: com.yourbrand.fitness.data.model.FriendActivity) {
            tvUserName.text = activity.userName.ifBlank { activity.userId }
            tvActivityText.text = activity.description.ifBlank { activity.title }
            tvTimestamp.text = activity.timestamp.formatDate()
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_friend_activity, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) = holder.bind(getItem(position))

    companion object {
        private val FEED_DIFF = object : DiffUtil.ItemCallback<com.yourbrand.fitness.data.model.FriendActivity>() {
            override fun areItemsTheSame(
                oldItem: com.yourbrand.fitness.data.model.FriendActivity,
                newItem: com.yourbrand.fitness.data.model.FriendActivity
            ) = oldItem.id == newItem.id

            override fun areContentsTheSame(
                oldItem: com.yourbrand.fitness.data.model.FriendActivity,
                newItem: com.yourbrand.fitness.data.model.FriendActivity
            ) = oldItem == newItem
        }
    }
}

class FriendsAdapter(
    friends: List<com.yourbrand.fitness.data.model.CommunityUser>,
    pending: List<com.yourbrand.fitness.data.model.Friendship>,
    private val onClick: (com.yourbrand.fitness.data.model.CommunityUser) -> Unit,
    private val onAccept: (com.yourbrand.fitness.data.model.Friendship) -> Unit,
    private val onDecline: (com.yourbrand.fitness.data.model.Friendship) -> Unit
) : ListAdapter<FriendsAdapter.FriendRow, androidx.recyclerview.widget.RecyclerView.ViewHolder>(FRIEND_DIFF) {

    sealed class FriendRow {
        data class Pending(
            val request: com.yourbrand.fitness.data.model.Friendship,
            val requesterName: String
        ) : FriendRow()
        data class Friend(val user: com.yourbrand.fitness.data.model.CommunityUser) : FriendRow()
    }

    init { updateData(friends, pending) }

    fun updateData(
        newFriends: List<com.yourbrand.fitness.data.model.CommunityUser>,
        newPending: List<com.yourbrand.fitness.data.model.Friendship>,
        pendingNames: Map<String, String> = emptyMap()
    ) {
        submitList(newPending.map { FriendRow.Pending(it, pendingNames[it.userId] ?: it.userId) } +
            newFriends.map { FriendRow.Friend(it) })
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): androidx.recyclerview.widget.RecyclerView.ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_friend, parent, false)
        return FriendViewHolder(view)
    }

    override fun onBindViewHolder(holder: androidx.recyclerview.widget.RecyclerView.ViewHolder, position: Int) {
        (holder as FriendViewHolder).bind(getItem(position))
    }

    inner class FriendViewHolder(view: View) : androidx.recyclerview.widget.RecyclerView.ViewHolder(view) {
        private val tvName = view.findViewById<com.google.android.material.textview.MaterialTextView>(R.id.tvFriendName)
        private val tvStats = view.findViewById<com.google.android.material.textview.MaterialTextView>(R.id.tvFriendStats)
        private val pendingActions = view.findViewById<View>(R.id.pendingActions)
        private val btnAccept = view.findViewById<com.google.android.material.button.MaterialButton>(R.id.btnAccept)
        private val btnDecline = view.findViewById<com.google.android.material.button.MaterialButton>(R.id.btnDecline)

        fun bind(row: FriendRow) {
            when (row) {
                is FriendRow.Pending -> {
                    val request = row.request
                    tvName.text = row.requesterName
                    tvStats.text = tvStats.context.getString(R.string.kt_wants_friend)
                    pendingActions.visibility = View.VISIBLE
                    btnAccept.setOnClickListener { onAccept(request) }
                    btnDecline.setOnClickListener { onDecline(request) }
                    itemView.setOnClickListener(null)
                }
                is FriendRow.Friend -> {
                    val friend = row.user
                    tvName.text = friend.name
                    tvStats.text = tvStats.context.getString(R.string.kt_friend_stats, friend.level, friend.experiencePoints, friend.currentStreak)
                    pendingActions.visibility = View.GONE
                    itemView.setOnClickListener { onClick(friend) }
                }
            }
        }
    }

    companion object {
        private val FRIEND_DIFF = object : DiffUtil.ItemCallback<FriendRow>() {
            override fun areItemsTheSame(oldItem: FriendRow, newItem: FriendRow): Boolean = when {
                oldItem is FriendRow.Pending && newItem is FriendRow.Pending ->
                    oldItem.request.userId == newItem.request.userId &&
                        oldItem.request.friendId == newItem.request.friendId &&
                        oldItem.request.createdAt == newItem.request.createdAt &&
                        oldItem.requesterName == newItem.requesterName
                oldItem is FriendRow.Friend && newItem is FriendRow.Friend -> oldItem.user.id == newItem.user.id
                else -> false
            }

            override fun areContentsTheSame(oldItem: FriendRow, newItem: FriendRow): Boolean = oldItem == newItem
        }
    }
}

class LeaderboardAdapter(items: List<com.yourbrand.fitness.data.model.LeaderboardEntry>) :
    ListAdapter<com.yourbrand.fitness.data.model.LeaderboardEntry, LeaderboardAdapter.ViewHolder>(LEADERBOARD_DIFF) {

    init { submitList(items) }

    fun updateItems(newItems: List<com.yourbrand.fitness.data.model.LeaderboardEntry>) = submitList(newItems)

    inner class ViewHolder(view: View) : androidx.recyclerview.widget.RecyclerView.ViewHolder(view) {
        private val tvRank = view.findViewById<com.google.android.material.textview.MaterialTextView>(R.id.tvRank)
        private val tvName = view.findViewById<com.google.android.material.textview.MaterialTextView>(R.id.tvUserName)
        private val tvLevel = view.findViewById<com.google.android.material.textview.MaterialTextView>(R.id.tvUserLevel)
        private val tvScore = view.findViewById<com.google.android.material.textview.MaterialTextView>(R.id.tvScore)

        fun bind(entry: com.yourbrand.fitness.data.model.LeaderboardEntry) {
            tvRank.text = tvRank.context.getString(R.string.kt_rank, entry.rank)
            tvName.text = entry.userId
            tvLevel.text = entry.category
            tvScore.text = "${entry.score}"
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_leaderboard, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) = holder.bind(getItem(position))

    companion object {
        private val LEADERBOARD_DIFF = object : DiffUtil.ItemCallback<com.yourbrand.fitness.data.model.LeaderboardEntry>() {
            override fun areItemsTheSame(
                oldItem: com.yourbrand.fitness.data.model.LeaderboardEntry,
                newItem: com.yourbrand.fitness.data.model.LeaderboardEntry
            ) = oldItem.userId == newItem.userId && oldItem.category == newItem.category

            override fun areContentsTheSame(
                oldItem: com.yourbrand.fitness.data.model.LeaderboardEntry,
                newItem: com.yourbrand.fitness.data.model.LeaderboardEntry
            ) = oldItem == newItem
        }
    }
}

class AchievementsAdapter(items: List<com.yourbrand.fitness.data.repository.UserAchievementWithDetails>) :
    ListAdapter<com.yourbrand.fitness.data.repository.UserAchievementWithDetails, AchievementsAdapter.ViewHolder>(ACHIEVEMENT_DIFF) {

    init { submitList(items) }

    fun updateItems(newItems: List<com.yourbrand.fitness.data.repository.UserAchievementWithDetails>) = submitList(newItems)

    inner class ViewHolder(view: View) : androidx.recyclerview.widget.RecyclerView.ViewHolder(view) {
        private val tvName = view.findViewById<com.google.android.material.textview.MaterialTextView>(R.id.tvAchievementName)
        private val tvDescription = view.findViewById<com.google.android.material.textview.MaterialTextView>(R.id.tvAchievementDescription)
        private val tvProgress = view.findViewById<com.google.android.material.textview.MaterialTextView>(R.id.tvProgressText)

        fun bind(item: com.yourbrand.fitness.data.repository.UserAchievementWithDetails) {
            tvName.text = item.achievement.title
            tvDescription.text = item.achievement.description
            tvProgress.text = tvProgress.context.getString(R.string.kt_progress_ratio, item.userAchievement.progress, item.achievement.targetValue)
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_achievement, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) = holder.bind(getItem(position))

    companion object {
        private val ACHIEVEMENT_DIFF = object : DiffUtil.ItemCallback<com.yourbrand.fitness.data.repository.UserAchievementWithDetails>() {
            override fun areItemsTheSame(
                oldItem: com.yourbrand.fitness.data.repository.UserAchievementWithDetails,
                newItem: com.yourbrand.fitness.data.repository.UserAchievementWithDetails
            ) = oldItem.userAchievement.achievementId == newItem.userAchievement.achievementId

            override fun areContentsTheSame(
                oldItem: com.yourbrand.fitness.data.repository.UserAchievementWithDetails,
                newItem: com.yourbrand.fitness.data.repository.UserAchievementWithDetails
            ) = oldItem == newItem
        }
    }
}

class PodsAdapter(
    publicPods: List<com.yourbrand.fitness.data.model.Pod>,
    joinedPods: List<com.yourbrand.fitness.data.model.Pod>,
    private val onJoin: (com.yourbrand.fitness.data.model.Pod) -> Unit
) : ListAdapter<PodsAdapter.PodRow, PodsAdapter.ViewHolder>(POD_DIFF) {

    data class PodRow(val pod: com.yourbrand.fitness.data.model.Pod, val joined: Boolean)

    init { updateData(publicPods, joinedPods) }

    fun updateData(
        newPublic: List<com.yourbrand.fitness.data.model.Pod>,
        newJoined: List<com.yourbrand.fitness.data.model.Pod>
    ) {
        val joinedIds = newJoined.map { it.id }.toSet()
        submitList(newPublic.map { PodRow(it, it.id in joinedIds) })
    }

    inner class ViewHolder(view: View) : androidx.recyclerview.widget.RecyclerView.ViewHolder(view) {
        private val tvName = view.findViewById<com.google.android.material.textview.MaterialTextView>(R.id.tvPodName)
        private val tvDescription = view.findViewById<com.google.android.material.textview.MaterialTextView>(R.id.tvPodDescription)
        private val tvMembers = view.findViewById<com.google.android.material.textview.MaterialTextView>(R.id.tvMemberCount)

        fun bind(row: PodRow) {
            val pod = row.pod
            tvName.text = pod.name
            tvDescription.text = pod.description
            tvMembers.text = if (row.joined) "${pod.memberCount} members • Joined" else "${pod.memberCount} members"
            itemView.setOnClickListener { if (!row.joined) onJoin(pod) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_pod, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) = holder.bind(getItem(position))

    companion object {
        private val POD_DIFF = object : DiffUtil.ItemCallback<PodRow>() {
            override fun areItemsTheSame(oldItem: PodRow, newItem: PodRow): Boolean = oldItem.pod.id == newItem.pod.id
            override fun areContentsTheSame(oldItem: PodRow, newItem: PodRow): Boolean = oldItem == newItem
        }
    }
}
