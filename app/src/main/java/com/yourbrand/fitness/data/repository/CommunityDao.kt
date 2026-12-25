package com.yourbrand.fitness.data.repository

import androidx.room.*
import com.yourbrand.fitness.data.model.*

@Dao
interface CommunityUserDao {

    @Query("SELECT * FROM users_community WHERE id = :userId")
    suspend fun getUser(userId: String): CommunityUser?

    @Query("SELECT * FROM users_community WHERE isFriend = 1 ORDER BY name ASC")
    suspend fun getFriends(): List<CommunityUser>

    @Query("SELECT * FROM users_community WHERE id != :currentUserId ORDER BY experiencePoints DESC LIMIT :limit")
    suspend fun getLeaderboard(currentUserId: String, limit: Int = 50): List<CommunityUser>

    @Query("SELECT * FROM users_community WHERE name LIKE '%' || :query || '%' AND id != :currentUserId LIMIT 20")
    suspend fun searchUsers(query: String, currentUserId: String): List<CommunityUser>

    @Query("SELECT * FROM users_community ORDER BY id")
    suspend fun getAllUsers(): List<CommunityUser>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: CommunityUser)

    @Update
    suspend fun updateUser(user: CommunityUser)

    @Query("UPDATE users_community SET totalWorkouts = totalWorkouts + 1, totalCaloriesBurned = totalCaloriesBurned + :calories, experiencePoints = experiencePoints + :xp WHERE id = :userId")
    suspend fun addWorkoutStats(userId: String, calories: Int, xp: Int)

    @Query("UPDATE users_community SET currentStreak = :streak, longestStreak = CASE WHEN :streak > longestStreak THEN :streak ELSE longestStreak END WHERE id = :userId")
    suspend fun updateStreak(userId: String, streak: Int)

    @Query("UPDATE users_community SET level = :level WHERE id = :userId")
    suspend fun updateLevel(userId: String, level: Int)
}

@Dao
interface FriendshipDao {

    @Query("SELECT * FROM friendships WHERE userId = :userId AND status = 'accepted'")
    suspend fun getFriendships(userId: String): List<Friendship>

    @Query("SELECT * FROM friendships WHERE userId = :userId AND status = 'pending'")
    suspend fun getPendingRequests(userId: String): List<Friendship>

    @Query("SELECT * FROM friendships WHERE friendId = :userId AND status = 'pending'")
    suspend fun getIncomingRequests(userId: String): List<Friendship>

    @Query("SELECT * FROM friendships WHERE (userId = :userId OR friendId = :userId) AND status = 'accepted'")
    suspend fun getAllFriends(userId: String): List<Friendship>

    @Query("SELECT * FROM friendships WHERE userId = :userId AND friendId = :friendId")
    suspend fun getFriendship(userId: String, friendId: String): Friendship?

    @Query("SELECT * FROM friendships ORDER BY createdAt")
    suspend fun getAllFriendships(): List<Friendship>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFriendship(friendship: Friendship)

    @Update
    suspend fun updateFriendship(friendship: Friendship)

    @Delete
    suspend fun deleteFriendship(friendship: Friendship)

    @Query("DELETE FROM friendships WHERE userId = :userId AND friendId = :friendId")
    suspend fun removeFriend(userId: String, friendId: String)
}

@Dao
interface AchievementDao {

    @Query("SELECT * FROM achievements ORDER BY category, targetValue")
    suspend fun getAllAchievements(): List<Achievement>

    @Query("SELECT * FROM achievements WHERE category = :category ORDER BY targetValue")
    suspend fun getAchievementsByCategory(category: String): List<Achievement>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAchievement(achievement: Achievement)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAchievements(achievements: List<Achievement>)
}

@Dao
interface UserAchievementDao {

    @Query("SELECT * FROM user_achievements WHERE userId = :userId")
    suspend fun getUserAchievements(userId: String): List<UserAchievement>

    @Query("SELECT ua.*, a.* FROM user_achievements ua JOIN achievements a ON ua.achievementId = a.id WHERE ua.userId = :userId ORDER BY a.category, a.targetValue")
    suspend fun getUserAchievementsWithDetails(userId: String): List<UserAchievementWithDetails>

    @Query("SELECT * FROM user_achievements WHERE userId = :userId AND achievementId = :achievementId")
    suspend fun getUserAchievement(userId: String, achievementId: String): UserAchievement?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUserAchievement(userAchievement: UserAchievement)

    @Update
    suspend fun updateUserAchievement(userAchievement: UserAchievement)

    @Query("UPDATE user_achievements SET progress = :progress WHERE userId = :userId AND achievementId = :achievementId")
    suspend fun updateProgress(userId: String, achievementId: String, progress: Int)

    @Query("SELECT COUNT(*) FROM user_achievements WHERE userId = :userId AND progress >= (SELECT targetValue FROM achievements WHERE id = user_achievements.achievementId)")
    suspend fun getUnlockedCount(userId: String): Int
}

data class UserAchievementWithDetails(
    @Embedded val userAchievement: UserAchievement,
    @Embedded val achievement: Achievement
)

@Dao
interface LeaderboardDao {

    @Query("SELECT * FROM leaderboard_entries WHERE period = :period AND category = :category ORDER BY score DESC LIMIT :limit")
    suspend fun getLeaderboard(period: String, category: String, limit: Int = 100): List<LeaderboardEntry>

    @Query("SELECT * FROM leaderboard_entries WHERE userId = :userId AND period = :period AND category = :category")
    suspend fun getUserRank(userId: String, period: String, category: String): LeaderboardEntry?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntry(entry: LeaderboardEntry)

    @Query("DELETE FROM leaderboard_entries WHERE period = :period AND category = :category")
    suspend fun clearLeaderboard(period: String, category: String)
}

@Dao
interface FriendActivityDao {

    @Query("SELECT * FROM friend_activities WHERE userId IN (SELECT friendId FROM friendships WHERE userId = :userId AND status = 'accepted') ORDER BY timestamp DESC LIMIT :limit")
    suspend fun getFriendFeed(userId: String, limit: Int = 50): List<FriendActivity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActivity(activity: FriendActivity)

    @Query("DELETE FROM friend_activities WHERE timestamp < :beforeDate")
    suspend fun cleanupOldActivities(beforeDate: Long)
}

@Dao
interface PodDao {

    @Query("SELECT * FROM pods WHERE isPrivate = 0 ORDER BY memberCount DESC LIMIT :limit")
    suspend fun getPublicPods(limit: Int = 20): List<Pod>

    @Query("SELECT * FROM pods WHERE id = :podId")
    suspend fun getPod(podId: String): Pod?

    @Query("SELECT * FROM pods WHERE ownerId = :userId")
    suspend fun getOwnedPods(userId: String): List<Pod>

    @Query("SELECT p.* FROM pods p JOIN pod_members pm ON p.id = pm.podId WHERE pm.userId = :userId")
    suspend fun getJoinedPods(userId: String): List<Pod>

    @Query("SELECT * FROM pods WHERE inviteCode = :code")
    suspend fun getPodByInviteCode(code: String): Pod?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPod(pod: Pod)

    @Update
    suspend fun updatePod(pod: Pod)

    @Delete
    suspend fun deletePod(pod: Pod)
}

@Dao
interface PodMemberDao {

    @Query("SELECT * FROM pod_members WHERE podId = :podId ORDER BY role DESC, joinedAt ASC")
    suspend fun getMembers(podId: String): List<PodMember>

    @Query("SELECT * FROM pod_members WHERE podId = :podId AND userId = :userId")
    suspend fun getMember(podId: String, userId: String): PodMember?

    @Query("SELECT COUNT(*) FROM pod_members WHERE podId = :podId")
    suspend fun getMemberCount(podId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMember(member: PodMember)

    @Delete
    suspend fun deleteMember(member: PodMember)

    @Query("DELETE FROM pod_members WHERE podId = :podId AND userId = :userId")
    suspend fun removeMember(podId: String, userId: String)

    @Query("UPDATE pods SET memberCount = (SELECT COUNT(*) FROM pod_members WHERE podId = :podId) WHERE id = :podId")
    suspend fun updateMemberCount(podId: String)
}