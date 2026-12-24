package com.yourbrand.fitness.data.sync

import android.content.Context
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.yourbrand.fitness.data.model.BodyMeasurement
import com.yourbrand.fitness.data.model.CommunityUser
import com.yourbrand.fitness.data.model.DailyIntake
import com.yourbrand.fitness.data.model.Exercise
import com.yourbrand.fitness.data.model.FoodLog
import com.yourbrand.fitness.data.model.Friendship
import com.yourbrand.fitness.data.model.ProgressPhoto
import com.yourbrand.fitness.data.model.SyncOperation
import com.yourbrand.fitness.data.model.User
import com.yourbrand.fitness.data.model.WaterLog
import com.yourbrand.fitness.data.model.WorkoutLog
import com.yourbrand.fitness.data.model.WorkoutProgram
import com.yourbrand.fitness.data.repository.AppDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.net.URL
import java.util.concurrent.TimeUnit

/** Full local-first snapshot written to disk and optionally POSTed to a sync endpoint. */
data class SyncSnapshot(
    val exportedAt: Long = System.currentTimeMillis(),
    val users: List<User>,
    val workoutPrograms: List<WorkoutProgram>,
    val exercises: List<Exercise>,
    val workoutLogs: List<WorkoutLog>,
    val dailyIntakes: List<DailyIntake>,
    val foodLogs: List<FoodLog>,
    val waterLogs: List<WaterLog>,
    val bodyMeasurements: List<BodyMeasurement>,
    val progressPhotos: List<ProgressPhoto>,
    val communityUsers: List<CommunityUser>,
    val friendships: List<Friendship>
)

enum class SyncState {
    LOCAL_BACKUP,
    REMOTE_SYNCED,
    PENDING,
    ERROR
}

data class SyncStatus(
    val pendingCount: Int,
    val lastSyncAt: Long,
    val state: SyncState,
    val message: String
)

/**
 * Offline-first sync coordinator.
 *
 * All writes commit immediately to Room so the app works fully offline. A Room invalidation
 * observer records dirty tables in [SyncOperation], and [SyncWorker] drains the outbox via
 * WorkManager when connected: it always writes a durable local backup snapshot, and POSTs the
 * same snapshot to an optional user-configured HTTPS endpoint when one is set.
 */
class SyncManager(
    private val context: Context,
    private val database: AppDatabase
) {
    private val prefs = context.getSharedPreferences(PREFS_SYNC, Context.MODE_PRIVATE)
    private val gson: Gson = GsonBuilder().setPrettyPrinting().create()
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    suspend fun recordChange(tableName: String) = withContext(Dispatchers.IO) {
        if (tableName == "sync_operations" || tableName.startsWith("room_")) return@withContext
        database.syncOperationDao().insert(
            SyncOperation(tableName = tableName, createdAt = System.currentTimeMillis())
        )
        SyncScheduler.enqueueImmediate(context)
    }

    suspend fun syncOnce(): Boolean = withContext(Dispatchers.IO) {
        val dao = database.syncOperationDao()
        val pending = dao.getAll()
        if (pending.isEmpty()) {
            updateStatus(
                state = if (isRemoteConfigured()) SyncState.REMOTE_SYNCED else SyncState.LOCAL_BACKUP,
                message = if (isRemoteConfigured()) "All changes synced" else "Local backup up to date",
                lastSyncAt = prefs.getLong(KEY_LAST_SYNC, 0L)
            )
            return@withContext true
        }

        try {
            val snapshot = buildSnapshot()
            val json = gson.toJson(snapshot)
            writeLocalBackup(json)

            val endpoint = getEndpoint()
            if (!endpoint.isNullOrBlank()) {
                val request = Request.Builder()
                    .url(endpoint)
                    .header("Content-Type", "application/json; charset=utf-8")
                    .post(json.toRequestBody("application/json; charset=utf-8".toMediaType()))
                    .build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IllegalStateException("Sync endpoint returned HTTP ${response.code}")
                    }
                }
            }

            dao.deleteByIds(pending.map { it.id })
            val now = System.currentTimeMillis()
            updateStatus(
                state = if (endpoint.isNullOrBlank()) SyncState.LOCAL_BACKUP else SyncState.REMOTE_SYNCED,
                message = if (endpoint.isNullOrBlank()) {
                    "Offline backup saved (${pending.size} change${if (pending.size == 1) "" else "s"})"
                } else {
                    "Synced ${pending.size} change${if (pending.size == 1) "" else "s"} to cloud"
                },
                lastSyncAt = now
            )
            true
        } catch (e: Exception) {
            for (op in pending) {
                dao.markFailure(op.id, e.message ?: e.javaClass.simpleName)
            }
            updateStatus(
                state = SyncState.ERROR,
                message = e.message ?: "Sync failed; will retry when online",
                lastSyncAt = prefs.getLong(KEY_LAST_SYNC, 0L)
            )
            false
        }
    }

    suspend fun getStatus(): SyncStatus = withContext(Dispatchers.IO) {
        SyncStatus(
            pendingCount = database.syncOperationDao().count(),
            lastSyncAt = prefs.getLong(KEY_LAST_SYNC, 0L),
            state = SyncState.valueOf(prefs.getString(KEY_STATE, SyncState.LOCAL_BACKUP.name) ?: SyncState.LOCAL_BACKUP.name),
            message = prefs.getString(KEY_MESSAGE, "Offline backup ready") ?: "Offline backup ready"
        )
    }

    fun getEndpoint(): String? = prefs.getString(KEY_ENDPOINT, null)

    fun isRemoteConfigured(): Boolean {
        val endpoint = getEndpoint()
        return !endpoint.isNullOrBlank() && validateEndpoint(endpoint) == null
    }

    /** Returns null when valid, or a user-facing validation error. */
    fun validateEndpoint(value: String?): String? {
        if (value.isNullOrBlank()) return null
        return try {
            val url = URL(value)
            if (url.protocol !in setOf("http", "https")) "Endpoint must be http(s)" else null
        } catch (e: Exception) {
            "Enter a valid http(s) URL"
        }
    }

    /** Pass null or blank to return to local-only offline backup. */
    fun setEndpoint(value: String?): String? {
        val trimmed = value?.trim()?.takeIf { it.isNotEmpty() }
        val error = validateEndpoint(trimmed)
        if (error != null) return error
        prefs.edit().putString(KEY_ENDPOINT, trimmed).apply()
        SyncScheduler.enqueueImmediate(context)
        return null
    }

    fun backupFile(): File = File(context.filesDir, "sync/nrfit-backup.json")

    private suspend fun buildSnapshot(): SyncSnapshot = SyncSnapshot(
        users = database.userDao().getAllUsers(),
        workoutPrograms = database.programDao().getAllPrograms(),
        exercises = database.exerciseDao().getAllExercises(),
        workoutLogs = database.workoutLogDao().getAllLogs(),
        dailyIntakes = database.dailyIntakeDao().getRecentIntakes(Int.MAX_VALUE),
        foodLogs = database.foodLogDao().getAllLogs(),
        waterLogs = database.waterLogDao().getAllWaterLogs(),
        bodyMeasurements = database.bodyMeasurementDao().getAllMeasurements(),
        progressPhotos = database.progressPhotoDao().getAllPhotos(),
        communityUsers = database.communityUserDao().getAllUsers(),
        friendships = database.friendshipDao().getAllFriendships()
    )

    private fun writeLocalBackup(json: String) {
        val dir = backupFile().parentFile ?: return
        if (!dir.exists() && !dir.mkdirs()) return
        val tmp = File(dir, "nrfit-backup.json.tmp")
        tmp.writeText(json)
        if (!tmp.renameTo(backupFile())) {
            backupFile().writeText(json)
            tmp.delete()
        }
    }

    private fun updateStatus(state: SyncState, message: String, lastSyncAt: Long) {
        prefs.edit()
            .putString(KEY_STATE, state.name)
            .putString(KEY_MESSAGE, message)
            .putLong(KEY_LAST_SYNC, lastSyncAt)
            .apply()
    }

    companion object {
        const val PREFS_SYNC = "nrfit_sync_prefs"
        private const val KEY_ENDPOINT = "sync_endpoint"
        private const val KEY_STATE = "sync_state"
        private const val KEY_MESSAGE = "sync_message"
        private const val KEY_LAST_SYNC = "last_sync_at"

        val OBSERVED_TABLES = arrayOf(
            "users",
            "workout_programs",
            "exercises",
            "workout_logs",
            "daily_intakes",
            "food_logs",
            "water_logs",
            "body_measurements",
            "progress_photos",
            "friendships",
            "users_community"
        )
    }
}
