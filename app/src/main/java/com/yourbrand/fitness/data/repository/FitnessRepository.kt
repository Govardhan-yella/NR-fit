package com.yourbrand.fitness.data.repository

import com.yourbrand.fitness.data.model.*
import com.yourbrand.fitness.util.DateTimeUtils
import kotlinx.coroutines.flow.Flow

class FitnessRepository private constructor(private val database: AppDatabase) {

    private val userDao = database.userDao()
    private val programDao = database.programDao()
    private val programPhaseDao = database.programPhaseDao()
    private val exerciseDao = database.exerciseDao()
    private val workoutLogDao = database.workoutLogDao()
    private val completedProgramDao = database.completedProgramDao()
    private val nutritionItemDao = database.nutritionItemDao()
    private val foodLogDao = database.foodLogDao()
    private val dailyIntakeDao = database.dailyIntakeDao()
    private val waterLogDao = database.waterLogDao()
    private val bodyMeasurementDao = database.bodyMeasurementDao()
    private val progressPhotoDao = database.progressPhotoDao()
    private val communityUserDao = database.communityUserDao()
    private val friendshipDao = database.friendshipDao()
    private val leaderboardDao = database.leaderboardDao()
    private val userAchievementDao = database.userAchievementDao()
    private val friendActivityDao = database.friendActivityDao()
    private val podDao = database.podDao()

    suspend fun getUser(userId: String): User? = userDao.getUser(userId)

    suspend fun insertUser(user: User) = userDao.insertUser(user)

    suspend fun updateUser(user: User) = userDao.updateUser(user)

    suspend fun getAllPrograms(): List<WorkoutProgram> = programDao.getAllPrograms()

    suspend fun getFreePrograms(): List<WorkoutProgram> = programDao.getFreePrograms()

    suspend fun getProgram(programId: String): WorkoutProgram? = programDao.getProgram(programId)

    suspend fun insertProgram(program: WorkoutProgram) = programDao.insertProgram(program)

    suspend fun insertPrograms(program: List<WorkoutProgram>) = programDao.insertPrograms(program)

    suspend fun getAllExercises(): List<Exercise> = exerciseDao.getAllExercises()

    suspend fun insertExercise(exercise: Exercise) = exerciseDao.insertExercise(exercise)

    suspend fun insertExercises(exercises: List<Exercise>) = exerciseDao.insertExercises(exercises)

    suspend fun getExercisesByMuscleGroup(muscleGroup: String): List<Exercise> =
        exerciseDao.getExercisesByMuscleGroup(muscleGroup)

    suspend fun insertWorkoutLog(log: WorkoutLog) = workoutLogDao.insertLog(log)

    suspend fun insertWorkoutLogs(logs: List<WorkoutLog>) = workoutLogDao.insertLogs(logs)

    suspend fun insertWorkoutLogsReturningIds(logs: List<WorkoutLog>): List<WorkoutLog> {
        val ids = workoutLogDao.insertLogsReturningIds(logs)
        return logs.mapIndexed { index, log -> log.copy(id = ids[index]) }
    }

    suspend fun deleteWorkoutLog(log: WorkoutLog) = workoutLogDao.deleteLog(log)

    suspend fun deleteWorkoutLogs(logs: List<WorkoutLog>) {
        logs.forEach { workoutLogDao.deleteLog(it) }
    }

    suspend fun getLogsForProgram(programId: String): List<WorkoutLog> =
        workoutLogDao.getLogsForProgram(programId)

    suspend fun getRecentLogsForExercise(exerciseId: String, limit: Int = 10): List<WorkoutLog> =
        workoutLogDao.getRecentLogsForExercise(exerciseId, limit)

    suspend fun getAverageWeight(exerciseId: String): Float? =
        workoutLogDao.getAverageWeight(exerciseId)

    suspend fun getTotalWorkouts(programId: String): Int =
        workoutLogDao.getTotalWorkouts(programId)

    suspend fun isProgramCompleted(programId: String): CompletedProgram? =
        completedProgramDao.isProgramCompleted(programId)

    suspend fun insertCompletedProgram(program: CompletedProgram) =
        completedProgramDao.insertCompletedProgram(program)

    suspend fun getAllCompletedPrograms(): List<CompletedProgram> =
        completedProgramDao.getAllCompletedPrograms()

    suspend fun getTotalWorkoutsCount(): Int = workoutLogDao.getTotalWorkoutsCount()

    suspend fun getCurrentStreak(): Int {
        val dates = workoutLogDao.getDistinctWorkoutDates()
        if (dates.isEmpty()) return 0
        var streak = 1
        val todayStart = DateTimeUtils.getTodayStartTimestamp()
        // If there's no workout today, check if there was one yesterday
        val latestDate = dates[0]
        val latestStart = DateTimeUtils.getStartOfDay(latestDate)

        // Check if latest workout is today or yesterday
        if (latestStart < todayStart - 86400000L) {
            return 0
        }

        // Count consecutive days
        for (i in 1 until dates.size) {
            val current = DateTimeUtils.getStartOfDay(dates[i])
            val previous = DateTimeUtils.getStartOfDay(dates[i - 1])
            if (previous - current == 86400000L) {
                streak++
            } else {
                break
            }
        }
        return streak
    }

    // Nutrition Item operations
    suspend fun getNutritionItem(itemId: String): NutritionItem? = nutritionItemDao.getItem(itemId)
    suspend fun searchNutritionItems(query: String): List<NutritionItem> = nutritionItemDao.searchItems(query)
    suspend fun getAllNutritionItems(): List<NutritionItem> = nutritionItemDao.getAllItems()
    suspend fun insertNutritionItem(item: NutritionItem) = nutritionItemDao.insertItem(item)
    suspend fun insertNutritionItems(items: List<NutritionItem>) = nutritionItemDao.insertItems(items)
    suspend fun updateNutritionItem(item: NutritionItem) = nutritionItemDao.updateItem(item)
    suspend fun deleteNutritionItem(item: NutritionItem) = nutritionItemDao.deleteItem(item)

    // Food Log operations
    suspend fun getFoodsForMeal(mealType: String, start: Long, end: Long): List<FoodLog> =
        foodLogDao.getFoodsForMeal(mealType, start, end)
    suspend fun getFoodsForDay(start: Long, end: Long): List<FoodLog> =
        foodLogDao.getFoodsForDay(start, end)
    suspend fun getTotalCaloriesForDay(start: Long, end: Long): Float? =
        foodLogDao.getTotalCaloriesForDay(start, end)
    suspend fun insertFoodLog(log: FoodLog) = foodLogDao.insertLog(log)

    suspend fun insertFoodLogReturningId(log: FoodLog): FoodLog =
        log.copy(id = foodLogDao.insertLogReturningId(log))
    suspend fun insertFoodLogs(logs: List<FoodLog>) = foodLogDao.insertLogs(logs)
    suspend fun deleteFoodLog(log: FoodLog) = foodLogDao.deleteLog(log)

    // Daily Intake operations
    suspend fun getIntakeForDate(date: Long): DailyIntake? = dailyIntakeDao.getIntakeForDate(date)

    suspend fun updateTodayGoals(calories: Float, protein: Float, carbs: Float, fat: Float) {
        val today = DateTimeUtils.getTodayStartTimestamp()
        val existing = dailyIntakeDao.getIntakeForDate(today)
        if (existing != null) {
            dailyIntakeDao.updateIntake(
                existing.copy(
                    goalCalories = calories,
                    goalProtein = protein,
                    goalCarbs = carbs,
                    goalFat = fat
                )
            )
        } else {
            dailyIntakeDao.insertIntake(
                DailyIntake(
                    date = today,
                    goalCalories = calories,
                    goalProtein = protein,
                    goalCarbs = carbs,
                    goalFat = fat
                )
            )
        }
    }
    suspend fun getRecentIntakes(limit: Int = 7): List<DailyIntake> = dailyIntakeDao.getRecentIntakes(limit)
    suspend fun insertDailyIntake(intake: DailyIntake) = dailyIntakeDao.insertIntake(intake)
    suspend fun deleteTodayIntake() = dailyIntakeDao.deleteIntakeForDate(DateTimeUtils.getTodayStartTimestamp())
    suspend fun updateDailyIntake(intake: DailyIntake) = dailyIntakeDao.updateIntake(intake)
    suspend fun deleteAllDailyIntakes() = dailyIntakeDao.deleteAllIntakes()

    // Body Measurement operations
    suspend fun getMeasurementForDate(date: Long): BodyMeasurement? {
        val dayStart = DateTimeUtils.getStartOfDay(date)
        val dayEnd = dayStart + 86400000L
        return bodyMeasurementDao.getMeasurementsInRange(dayStart, dayEnd).firstOrNull()
    }
    suspend fun getRecentMeasurements(limit: Int = 30): List<BodyMeasurement> = bodyMeasurementDao.getRecentMeasurements(limit)
    suspend fun getAllMeasurements(): List<BodyMeasurement> = bodyMeasurementDao.getAllMeasurements()
    suspend fun getMeasurementsInRange(fromDate: Long, toDate: Long): List<BodyMeasurement> = bodyMeasurementDao.getMeasurementsInRange(fromDate, toDate)
    suspend fun insertMeasurement(measurement: BodyMeasurement) = bodyMeasurementDao.insertMeasurement(measurement)
    suspend fun updateMeasurement(measurement: BodyMeasurement) = bodyMeasurementDao.updateMeasurement(measurement)
    suspend fun deleteMeasurement(measurement: BodyMeasurement) = bodyMeasurementDao.deleteMeasurement(measurement)
    suspend fun getWeightHistory(): List<BodyMeasurement> = bodyMeasurementDao.getWeightHistory()
    suspend fun getBodyFatHistory(): List<BodyMeasurement> = bodyMeasurementDao.getBodyFatHistory()
    suspend fun getMaxWeight(): Float? = bodyMeasurementDao.getMaxWeight()
    suspend fun getMinWeight(): Float? = bodyMeasurementDao.getMinWeight()

    // Typed body measurement API (used by BodyMeasurementViewModel)
    suspend fun getLatestBodyMeasurement(type: BodyMeasurement.MeasurementType): BodyMeasurement? =
        bodyMeasurementDao.getLatestByType(type.name)

    suspend fun getBodyMeasurementHistory(type: BodyMeasurement.MeasurementType): List<BodyMeasurement> =
        bodyMeasurementDao.getHistoryByType(type.name)

    suspend fun getCircumferenceMeasurements(): List<BodyMeasurement> =
        bodyMeasurementDao.getCircumferences()

    suspend fun getWeightChange(): Float? {
        val history = bodyMeasurementDao.getWeightHistory()
        if (history.size < 2) return null
        val latest = history.last().value
        val previous = history[history.size - 2].value
        return latest - previous
    }

    suspend fun insertBodyMeasurement(measurement: BodyMeasurement) =
        bodyMeasurementDao.insertMeasurement(measurement)

    suspend fun deleteBodyMeasurement(id: Long) = bodyMeasurementDao.deleteById(id)

    // Progress Photo operations
    suspend fun getPhotoForDateAndAngle(date: Long, angle: ProgressPhoto.PhotoAngle): ProgressPhoto? = progressPhotoDao.getPhotoForDateAndAngle(date, angle)
    suspend fun getRecentPhotos(limit: Int = 20): List<ProgressPhoto> = progressPhotoDao.getRecentPhotos(limit)
    suspend fun getAllPhotos(): List<ProgressPhoto> = progressPhotoDao.getAllPhotos()
    suspend fun getPhotosByAngle(angle: ProgressPhoto.PhotoAngle): List<ProgressPhoto> = progressPhotoDao.getPhotosByAngle(angle)
    suspend fun getPhotosInRange(fromDate: Long, toDate: Long): List<ProgressPhoto> = progressPhotoDao.getPhotosInRange(fromDate, toDate)
    suspend fun insertPhoto(photo: ProgressPhoto) = progressPhotoDao.insertPhoto(photo)
    suspend fun insertPhotoReturningId(photo: ProgressPhoto): ProgressPhoto =
        photo.copy(id = progressPhotoDao.insertPhoto(photo))
    suspend fun updatePhoto(photo: ProgressPhoto) = progressPhotoDao.updatePhoto(photo)
    suspend fun deletePhoto(photo: ProgressPhoto) = progressPhotoDao.deletePhoto(photo)
    suspend fun deletePhotoForDateAndAngle(date: Long, angle: ProgressPhoto.PhotoAngle) = progressPhotoDao.deletePhotoForDateAndAngle(date, angle)

    // Program Phase operations
    suspend fun getPhasesForProgram(programId: String): List<ProgramPhaseEntity> = programPhaseDao.getPhasesForProgram(programId)
    suspend fun getPhaseForWeek(programId: String, week: Int): ProgramPhaseEntity? = programPhaseDao.getPhaseForWeek(programId, week)
    suspend fun insertProgramPhase(phase: ProgramPhaseEntity) = programPhaseDao.insertPhase(phase)
    suspend fun insertProgramPhases(phases: List<ProgramPhaseEntity>) = programPhaseDao.insertPhases(phases)
    suspend fun deletePhasesForProgram(programId: String) = programPhaseDao.deletePhasesForProgram(programId)

    // ===== PR Tracking & Analytics =====
    suspend fun getEstimated1RMProgression(exerciseId: String): List<WorkoutLogDao.OneRMDataPoint> =
        workoutLogDao.getEstimated1RMProgression(exerciseId)

    suspend fun getVolumeProgression(exerciseId: String): List<WorkoutLogDao.VolumeDataPoint> =
        workoutLogDao.getVolumeProgression(exerciseId)

    suspend fun getExercisePR(exerciseId: String): WorkoutLogDao.PRData? =
        workoutLogDao.getExercisePR(exerciseId)

    suspend fun getAllExercisePRs(): List<WorkoutLogDao.ExercisePRSummary> =
        workoutLogDao.getAllExercisePRs()

    suspend fun getWeeklyVolumeByMuscleGroup(fromDate: Long): List<WorkoutLogDao.WeeklyMuscleVolume> =
        workoutLogDao.getWeeklyVolumeByMuscleGroup(fromDate)

    suspend fun getExerciseFrequencyStats(fromDate: Long): List<WorkoutLogDao.ExerciseFrequencyStat> =
        workoutLogDao.getExerciseFrequencyStats(fromDate)

    suspend fun getRPEProgression(exerciseId: String): List<WorkoutLogDao.RPEDataPoint> =
        workoutLogDao.getRPEProgression(exerciseId)

    suspend fun getLastWorkoutDates(): List<WorkoutLogDao.LastWorkoutDate> =
        workoutLogDao.getLastWorkoutDates()

    suspend fun getProgramVolumeStats(): List<WorkoutLogDao.ProgramVolumeStat> =
        workoutLogDao.getProgramVolumeStats()

    // Atomic update: add nutrition to today's intake (avoids race conditions from read-modify-write in UI)
    suspend fun addNutritionToTodayIntake(foodItem: NutritionItem, quantity: Float = 1f) {
        val today = DateTimeUtils.getTodayStartTimestamp()
        var dailyIntake = dailyIntakeDao.getIntakeForDate(today)
        if (dailyIntake == null) {
            dailyIntake = DailyIntake(
                date = today,
                goalCalories = 2000f,
                goalProtein = 150f,
                goalCarbs = 250f,
                goalFat = 70f,
                waterIntakeMl = 0f
            )
        }
        val totalCalories = foodItem.calories * quantity
        val totalProtein = foodItem.protein * quantity
        val totalCarbs = foodItem.carbs * quantity
        val totalFat = foodItem.fat * quantity
        val totalFiber = foodItem.fiber * quantity
        val totalSugar = foodItem.sugar * quantity
        val totalSodium = foodItem.sodium * quantity

        dailyIntake = dailyIntake.copy(
            totalCalories = dailyIntake.totalCalories + totalCalories,
            totalProtein = dailyIntake.totalProtein + totalProtein,
            totalCarbs = dailyIntake.totalCarbs + totalCarbs,
            totalFat = dailyIntake.totalFat + totalFat,
            totalFiber = dailyIntake.totalFiber + totalFiber,
            totalSugars = dailyIntake.totalSugars + totalSugar,
            totalSodium = dailyIntake.totalSodium + totalSodium
        )
        dailyIntakeDao.insertIntake(dailyIntake)
    }

    // Atomic update: subtract nutrition from today's intake
    suspend fun subtractNutritionFromTodayIntake(foodItem: NutritionItem, quantity: Float = 1f) {
        val today = DateTimeUtils.getTodayStartTimestamp()
        val dailyIntake = dailyIntakeDao.getIntakeForDate(today) ?: return
        val totalCalories = foodItem.calories * quantity
        val totalProtein = foodItem.protein * quantity
        val totalCarbs = foodItem.carbs * quantity
        val totalFat = foodItem.fat * quantity
        val totalFiber = foodItem.fiber * quantity
        val totalSugar = foodItem.sugar * quantity
        val totalSodium = foodItem.sodium * quantity

        val updatedIntake = dailyIntake.copy(
            totalCalories = (dailyIntake.totalCalories - totalCalories).coerceAtLeast(0f),
            totalProtein = (dailyIntake.totalProtein - totalProtein).coerceAtLeast(0f),
            totalCarbs = (dailyIntake.totalCarbs - totalCarbs).coerceAtLeast(0f),
            totalFat = (dailyIntake.totalFat - totalFat).coerceAtLeast(0f),
            totalFiber = (dailyIntake.totalFiber - totalFiber).coerceAtLeast(0f),
            totalSugars = (dailyIntake.totalSugars - totalSugar).coerceAtLeast(0f),
            totalSodium = (dailyIntake.totalSodium - totalSodium).coerceAtLeast(0f)
        )
        dailyIntakeDao.insertIntake(updatedIntake)
    }

    // Atomic update: add water intake to today's intake
    suspend fun addWaterToTodayIntake(deltaMl: Float): DailyIntake {
        val today = DateTimeUtils.getTodayStartTimestamp()
        var dailyIntake = dailyIntakeDao.getIntakeForDate(today) ?: DailyIntake(
            date = today,
            goalCalories = 2000f,
            goalProtein = 150f,
            goalCarbs = 250f,
            goalFat = 70f,
            waterIntakeMl = 0f
        )
        dailyIntake = dailyIntake.copy(
            waterIntakeMl = (dailyIntake.waterIntakeMl + deltaMl).coerceAtLeast(0f)
        )
        dailyIntakeDao.insertIntake(dailyIntake)
        return dailyIntake
    }

    suspend fun logWater(deltaMl: Float): Pair<DailyIntake, WaterLog> {
        val today = DateTimeUtils.getTodayStartTimestamp()
        val updated = addWaterToTodayIntake(deltaMl)
        val log = WaterLog(
            date = today,
            amountMl = deltaMl,
            loggedAt = System.currentTimeMillis()
        )
        val id = waterLogDao.insertWaterLog(log)
        return updated to log.copy(id = id)
    }

    suspend fun getWaterLogsForDay(startOfDay: Long, endOfDay: Long): List<WaterLog> =
        waterLogDao.getWaterLogsForDay(startOfDay, endOfDay)

    suspend fun deleteWaterLog(log: WaterLog) = waterLogDao.deleteWaterLog(log.id)

    suspend fun restoreWaterLog(log: WaterLog) {
        waterLogDao.insertWaterLog(log)
        addWaterToTodayIntake(log.amountMl)
    }

    // ===== Community =====
    suspend fun getCommunityUser(userId: String): CommunityUser? = communityUserDao.getUser(userId)

    suspend fun getFriends(): List<CommunityUser> = communityUserDao.getFriends()

    suspend fun getLeaderboardUsers(currentUserId: String, limit: Int = 50): List<CommunityUser> =
        communityUserDao.getLeaderboard(currentUserId, limit)

    suspend fun searchCommunityUsers(query: String, currentUserId: String): List<CommunityUser> =
        communityUserDao.searchUsers(query, currentUserId)

    suspend fun getFriendships(userId: String): List<Friendship> = friendshipDao.getFriendships(userId)

    suspend fun getPendingFriendRequests(userId: String): List<Friendship> =
        friendshipDao.getPendingRequests(userId)

    suspend fun getIncomingFriendRequests(userId: String): List<Friendship> =
        friendshipDao.getIncomingRequests(userId)

    suspend fun getAllFriends(userId: String): List<Friendship> = friendshipDao.getAllFriends(userId)

    suspend fun getFriendship(userId: String, friendId: String): Friendship? =
        friendshipDao.getFriendship(userId, friendId)

    suspend fun insertFriendship(friendship: Friendship) = friendshipDao.insertFriendship(friendship)

    suspend fun updateFriendship(friendship: Friendship) = friendshipDao.updateFriendship(friendship)

    suspend fun deleteFriendship(friendship: Friendship) = friendshipDao.deleteFriendship(friendship)

    suspend fun getLeaderboard(period: String, category: String, limit: Int = 100): List<LeaderboardEntry> =
        leaderboardDao.getLeaderboard(period, category, limit)

    suspend fun getUserRank(userId: String, period: String, category: String): LeaderboardEntry? =
        leaderboardDao.getUserRank(userId, period, category)

    suspend fun getUserAchievementsWithDetails(userId: String): List<UserAchievementWithDetails> =
        userAchievementDao.getUserAchievementsWithDetails(userId)

    suspend fun getFriendFeed(userId: String, limit: Int = 50): List<FriendActivity> =
        friendActivityDao.getFriendFeed(userId, limit)

    suspend fun getPublicPods(limit: Int = 20): List<Pod> = podDao.getPublicPods(limit)

    suspend fun getJoinedPods(userId: String): List<Pod> = podDao.getJoinedPods(userId)

    suspend fun getPodByInviteCode(code: String): Pod? = podDao.getPodByInviteCode(code)

    companion object {
        @Volatile
        private var INSTANCE: FitnessRepository? = null

        fun getInstance(database: AppDatabase): FitnessRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: FitnessRepository(database).also { INSTANCE = it }
            }
        }
    }
}