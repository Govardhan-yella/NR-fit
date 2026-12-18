package com.yourbrand.fitness.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "users_community")
data class CommunityUser(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val email: String,
    val avatarUrl: String? = null,
    val totalWorkouts: Int = 0,
    val totalCaloriesBurned: Int = 0,
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val level: Int = 1,
    val experiencePoints: Int = 0,
    val joinedDate: Long = System.currentTimeMillis(),
    val isFriend: Boolean = false,
    val isOnline: Boolean = false
) {
    companion object {
        const val DEFAULT_USER_ID = "default_user"
    }
}

@Entity(tableName = "friendships",
    primaryKeys = ["userId", "friendId"])
data class Friendship(
    val userId: String,
    val friendId: String,
    val status: String = "pending", // "pending", "accepted", "blocked"
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "achievements")
data class Achievement(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val description: String,
    val iconName: String, // Drawable resource name
    val category: String, // "workout", "nutrition", "streak", "social", "milestone"
    val targetValue: Int,
    val xpReward: Int,
    val isSecret: Boolean = false
)

@Entity(tableName = "user_achievements",
    primaryKeys = ["userId", "achievementId"])
data class UserAchievement(
    val userId: String,
    val achievementId: String,
    val unlockedAt: Long = System.currentTimeMillis(),
    val progress: Int = 0
)

@Entity(tableName = "leaderboard_entries")
data class LeaderboardEntry(
    @PrimaryKey val userId: String,
    val userName: String,
    val userAvatarUrl: String? = null,
    val score: Long, // calories burned, workouts, streak, etc.
    val rank: Int = 0,
    val period: String = "weekly", // "daily", "weekly", "monthly", "alltime"
    val category: String = "calories" // "calories", "workouts", "streak", "xp"
)

@Entity(tableName = "friend_activities")
data class FriendActivity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: String,
    val userName: String,
    val userAvatarUrl: String? = null,
    val activityType: String, // "workout_complete", "achievement_unlocked", "streak_milestone", "weight_update"
    val title: String,
    val description: String,
    val metadata: String? = null, // JSON for extra data
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "pods")
data class Pod(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val description: String,
    val ownerId: String,
    val avatarUrl: String? = null,
    val memberCount: Int = 1,
    val isPrivate: Boolean = false,
    val inviteCode: String = UUID.randomUUID().toString().substring(0, 6).uppercase(),
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "pod_members",
    primaryKeys = ["podId", "userId"])
data class PodMember(
    val podId: String,
    val userId: String,
    val userName: String,
    val userAvatarUrl: String? = null,
    val role: String = "member", // "owner", "admin", "member"
    val joinedAt: Long = System.currentTimeMillis()
)