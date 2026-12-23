package com.yourbrand.fitness.ui.community

import com.yourbrand.fitness.FitnessApplication

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.tabs.TabLayoutMediator
import com.yourbrand.fitness.R
import com.yourbrand.fitness.data.model.CommunityUser
import com.yourbrand.fitness.data.repository.CommunityUserDao
import com.yourbrand.fitness.data.repository.FriendshipDao
import com.yourbrand.fitness.data.repository.AchievementDao
import com.yourbrand.fitness.data.repository.UserAchievementDao
import com.yourbrand.fitness.data.repository.LeaderboardDao
import com.yourbrand.fitness.data.repository.FriendActivityDao
import com.yourbrand.fitness.data.repository.PodDao
import com.yourbrand.fitness.databinding.FragmentCommunityBinding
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
            // Use fragment transaction since app doesn't use Navigation Component
            val fragment = AddFriendFragment()
            parentFragmentManager.beginTransaction()
                .replace(R.id.frame_container, fragment)
                .addToBackStack("add_friend")
                .commit()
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
    private lateinit var friendActivityDao: FriendActivityDao
    private val feedAdapter = FeedAdapter(emptyList())

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val database = FitnessApplication.container(requireContext()).database
        friendActivityDao = database.friendActivityDao()

        return inflater.inflate(R.layout.fragment_community_feed, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        view.findViewById<RecyclerView>(R.id.feedRecycler).apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = feedAdapter
        }
        loadFeed()
    }

    private fun loadFeed() {
        lifecycleScope.launch {
            try {
                val activities = friendActivityDao.getFriendFeed(CommunityUser.DEFAULT_USER_ID, 20)
                feedAdapter.updateItems(activities)
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Error loading feed: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
}

// Friends Fragment
class FriendsFragment : Fragment() {
    private lateinit var communityUserDao: CommunityUserDao
    private lateinit var friendshipDao: FriendshipDao
    private lateinit var friendsAdapter: FriendsAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val database = FitnessApplication.container(requireContext()).database
        communityUserDao = database.communityUserDao()
        friendshipDao = database.friendshipDao()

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
        loadFriends()
    }

    private fun loadFriends() {
        lifecycleScope.launch {
            try {
                val friends = communityUserDao.getFriends()
                val pending = friendshipDao.getIncomingRequests(CommunityUser.DEFAULT_USER_ID)
                friendsAdapter.updateData(friends, pending)
                view?.findViewById<View>(R.id.emptyFriends)?.visibility =
                    if (friends.isEmpty() && pending.isEmpty()) View.VISIBLE else View.GONE
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Error loading friends: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun respondToRequest(request: com.yourbrand.fitness.data.model.Friendship, accept: Boolean) {
        lifecycleScope.launch {
            try {
                val reverse = friendshipDao.getFriendship(request.friendId, request.userId)
                if (accept) {
                    val accepted = request.copy(status = "accepted")
                    friendshipDao.updateFriendship(accepted)
                    reverse?.let { friendshipDao.updateFriendship(it.copy(status = "accepted")) }
                    showUndo("Friend request accepted") {
                        friendshipDao.updateFriendship(request)
                        reverse?.let { friendshipDao.updateFriendship(it) }
                        loadFriends()
                    }
                } else {
                    friendshipDao.deleteFriendship(request)
                    reverse?.let { friendshipDao.deleteFriendship(it) }
                    showUndo("Friend request declined") {
                        friendshipDao.insertFriendship(request)
                        reverse?.let { friendshipDao.insertFriendship(it) }
                        loadFriends()
                    }
                }
                loadFriends()
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Could not update request: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
}

// Leaderboard Fragment
class LeaderboardFragment : Fragment() {
    private lateinit var leaderboardDao: LeaderboardDao
    private val leaderboardAdapter = LeaderboardAdapter(emptyList())

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val database = FitnessApplication.container(requireContext()).database
        leaderboardDao = database.leaderboardDao()

        return inflater.inflate(R.layout.fragment_leaderboard, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        view.findViewById<RecyclerView>(R.id.leaderboardRecycler).apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = leaderboardAdapter
        }
        loadLeaderboard()
    }

    private fun loadLeaderboard() {
        lifecycleScope.launch {
            try {
                val entries = leaderboardDao.getLeaderboard("weekly", "xp", 50)
                leaderboardAdapter.updateItems(entries)
                view?.findViewById<View>(R.id.emptyLeaderboard)?.visibility =
                    if (entries.isEmpty()) View.VISIBLE else View.GONE
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Error loading leaderboard: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
}

// Achievements Fragment
class AchievementsFragment : Fragment() {
    private lateinit var userAchievementDao: UserAchievementDao
    private val achievementsAdapter = AchievementsAdapter(emptyList())

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val database = FitnessApplication.container(requireContext()).database
        userAchievementDao = database.userAchievementDao()

        return inflater.inflate(R.layout.fragment_achievements, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        view.findViewById<RecyclerView>(R.id.achievementsRecycler).apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = achievementsAdapter
        }
        loadAchievements()
    }

    private fun loadAchievements() {
        lifecycleScope.launch {
            try {
                val achievements = userAchievementDao.getUserAchievementsWithDetails(CommunityUser.DEFAULT_USER_ID)
                achievementsAdapter.updateItems(achievements)
                view?.findViewById<View>(R.id.emptyAchievements)?.visibility =
                    if (achievements.isEmpty()) View.VISIBLE else View.GONE
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Error loading achievements: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
}

// Pods Fragment
class PodsFragment : Fragment() {
    private lateinit var podDao: PodDao
    private val podsAdapter = PodsAdapter(emptyList(), emptyList()) { }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val database = FitnessApplication.container(requireContext()).database
        podDao = database.podDao()

        return inflater.inflate(R.layout.fragment_pods, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        view.findViewById<RecyclerView>(R.id.discoverPodsRecycler).apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = podsAdapter
        }
        loadPods()
    }

    private fun loadPods() {
        lifecycleScope.launch {
            try {
                val publicPods = podDao.getPublicPods(10)
                val joinedPods = podDao.getJoinedPods(CommunityUser.DEFAULT_USER_ID)
                podsAdapter.updateData(publicPods, joinedPods)
                view?.findViewById<View>(R.id.emptyPods)?.visibility =
                    if (publicPods.isEmpty() && joinedPods.isEmpty()) View.VISIBLE else View.GONE
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Error loading pods: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
}

// Adapters
class FeedAdapter(private var items: List<com.yourbrand.fitness.data.model.FriendActivity>) :
    androidx.recyclerview.widget.RecyclerView.Adapter<FeedAdapter.ViewHolder>() {

    fun updateItems(newItems: List<com.yourbrand.fitness.data.model.FriendActivity>) {
        items = newItems
        notifyDataSetChanged()
    }

    inner class ViewHolder(view: View) : androidx.recyclerview.widget.RecyclerView.ViewHolder(view) {
        private val tvUserName = view.findViewById<com.google.android.material.textview.MaterialTextView>(R.id.tvUserName)
        private val tvActivityText = view.findViewById<com.google.android.material.textview.MaterialTextView>(R.id.tvActivityText)
        private val tvTimestamp = view.findViewById<com.google.android.material.textview.MaterialTextView>(R.id.tvTimestamp)

        fun bind(item: com.yourbrand.fitness.data.model.FriendActivity) {
            tvUserName.text = item.userName
            tvActivityText.text = item.title
            tvTimestamp.text = item.timestamp.formatDate()
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_friend_activity, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size
}

class FriendsAdapter(
    private var friends: List<CommunityUser>,
    private var pending: List<com.yourbrand.fitness.data.model.Friendship>,
    private val onClick: (CommunityUser) -> Unit,
    private val onAccept: (com.yourbrand.fitness.data.model.Friendship) -> Unit,
    private val onDecline: (com.yourbrand.fitness.data.model.Friendship) -> Unit
) : androidx.recyclerview.widget.RecyclerView.Adapter<FriendsAdapter.ViewHolder>() {

    fun updateData(newFriends: List<CommunityUser>, newPending: List<com.yourbrand.fitness.data.model.Friendship>) {
        friends = newFriends
        pending = newPending
        notifyDataSetChanged()
    }

    inner class ViewHolder(view: View) : androidx.recyclerview.widget.RecyclerView.ViewHolder(view) {
        private val tvFriendName = view.findViewById<com.google.android.material.textview.MaterialTextView>(R.id.tvFriendName)
        private val tvFriendStats = view.findViewById<com.google.android.material.textview.MaterialTextView>(R.id.tvFriendStats)
        private val btnAccept = view.findViewById<com.google.android.material.button.MaterialButton>(R.id.btnAccept)
        private val btnDecline = view.findViewById<com.google.android.material.button.MaterialButton>(R.id.btnDecline)
        private val pendingActions = view.findViewById<View>(R.id.pendingActions)

        fun bind(position: Int) {
            val isPending = position < pending.size
            if (isPending) {
                val request = pending[position]
                tvFriendName.text = request.friendId
                tvFriendStats.text = "Wants to be your friend"
                pendingActions.visibility = View.VISIBLE
                btnAccept.setOnClickListener { onAccept(request) }
                btnDecline.setOnClickListener { onDecline(request) }
            } else {
                val friend = friends[position - pending.size]
                tvFriendName.text = friend.name
                tvFriendStats.text = "Level ${friend.level} · ${friend.totalWorkouts} workouts"
                pendingActions.visibility = View.GONE
                itemView.setOnClickListener { onClick(friend) }
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_friend, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(position)
    }

    override fun getItemCount(): Int = friends.size + pending.size
}

class LeaderboardAdapter(private var items: List<com.yourbrand.fitness.data.model.LeaderboardEntry>) :
    androidx.recyclerview.widget.RecyclerView.Adapter<LeaderboardAdapter.ViewHolder>() {

    fun updateItems(newItems: List<com.yourbrand.fitness.data.model.LeaderboardEntry>) {
        items = newItems
        notifyDataSetChanged()
    }

    inner class ViewHolder(view: View) : androidx.recyclerview.widget.RecyclerView.ViewHolder(view) {
        private val tvRank = view.findViewById<com.google.android.material.textview.MaterialTextView>(R.id.tvRank)
        private val tvUserName = view.findViewById<com.google.android.material.textview.MaterialTextView>(R.id.tvUserName)
        private val tvUserLevel = view.findViewById<com.google.android.material.textview.MaterialTextView>(R.id.tvUserLevel)
        private val tvScore = view.findViewById<com.google.android.material.textview.MaterialTextView>(R.id.tvScore)

        fun bind(item: com.yourbrand.fitness.data.model.LeaderboardEntry) {
            tvRank.text = "#${item.rank}"
            tvUserName.text = item.userName
            tvUserLevel.text = item.category
            tvScore.text = item.score.toString()
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_leaderboard, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size
}

class AchievementsAdapter(private var items: List<com.yourbrand.fitness.data.repository.UserAchievementWithDetails>) :
    androidx.recyclerview.widget.RecyclerView.Adapter<AchievementsAdapter.ViewHolder>() {

    fun updateItems(newItems: List<com.yourbrand.fitness.data.repository.UserAchievementWithDetails>) {
        items = newItems
        notifyDataSetChanged()
    }

    inner class ViewHolder(view: View) : androidx.recyclerview.widget.RecyclerView.ViewHolder(view) {
        private val tvAchievementName = view.findViewById<com.google.android.material.textview.MaterialTextView>(R.id.tvAchievementName)
        private val tvAchievementDescription = view.findViewById<com.google.android.material.textview.MaterialTextView>(R.id.tvAchievementDescription)
        private val tvProgressText = view.findViewById<com.google.android.material.textview.MaterialTextView>(R.id.tvProgressText)
        private val tvXpReward = view.findViewById<com.google.android.material.textview.MaterialTextView>(R.id.tvXpReward)

        fun bind(item: com.yourbrand.fitness.data.repository.UserAchievementWithDetails) {
            tvAchievementName.text = item.achievement.title
            tvAchievementDescription.text = item.achievement.description
            tvProgressText.text = "${item.userAchievement.progress}/${item.achievement.targetValue}"
            tvXpReward.text = "+${item.achievement.xpReward} XP"
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_achievement, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size
}

class PodsAdapter(
    private var publicPods: List<com.yourbrand.fitness.data.model.Pod>,
    private var joinedPods: List<com.yourbrand.fitness.data.model.Pod>,
    private val onClick: (com.yourbrand.fitness.data.model.Pod) -> Unit
) : androidx.recyclerview.widget.RecyclerView.Adapter<PodsAdapter.ViewHolder>() {

    fun updateData(newPublic: List<com.yourbrand.fitness.data.model.Pod>, newJoined: List<com.yourbrand.fitness.data.model.Pod>) {
        publicPods = newPublic
        joinedPods = newJoined
        notifyDataSetChanged()
    }

    inner class ViewHolder(view: View) : androidx.recyclerview.widget.RecyclerView.ViewHolder(view) {
        private val tvPodName = view.findViewById<com.google.android.material.textview.MaterialTextView>(R.id.tvPodName)
        private val tvPodDescription = view.findViewById<com.google.android.material.textview.MaterialTextView>(R.id.tvPodDescription)
        private val tvMemberCount = view.findViewById<com.google.android.material.textview.MaterialTextView>(R.id.tvMemberCount)
        private val btnPodAction = view.findViewById<com.google.android.material.button.MaterialButton>(R.id.btnPodAction)

        fun bind(pod: com.yourbrand.fitness.data.model.Pod) {
            tvPodName.text = pod.name
            tvPodDescription.text = pod.description
            tvMemberCount.text = "${pod.memberCount} members"
            btnPodAction.setOnClickListener { onClick(pod) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_pod, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val all = joinedPods + publicPods
        holder.bind(all[position])
    }

    override fun getItemCount(): Int = publicPods.size + joinedPods.size
}
