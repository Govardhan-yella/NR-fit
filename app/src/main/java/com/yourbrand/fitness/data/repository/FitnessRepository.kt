package com.yourbrand.fitness.data.repository

import com.yourbrand.fitness.data.model.*
import kotlinx.coroutines.flow.Flow

class FitnessRepository private constructor(private val database: AppDatabase) {

    private val userDao = database.userDao()
    private val programDao = database.programDao()
    private val exerciseDao = database.exerciseDao()
    private val workoutLogDao = database.workoutLogDao()
    private val completedProgramDao = database.completedProgramDao()
    private val nutritionItemDao = database.nutritionItemDao()
    private val foodLogDao = database.foodLogDao()
    private val dailyIntakeDao = database.dailyIntakeDao()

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
    suspend fun insertFoodLogs(logs: List<FoodLog>) = foodLogDao.insertLogs(logs)
    suspend fun deleteFoodLog(log: FoodLog) = foodLogDao.deleteLog(log)

    // Daily Intake operations
    suspend fun getIntakeForDate(date: Long): DailyIntake? = dailyIntakeDao.getIntakeForDate(date)
    suspend fun getRecentIntakes(limit: Int = 7): List<DailyIntake> = dailyIntakeDao.getRecentIntakes(limit)
    suspend fun insertDailyIntake(intake: DailyIntake) = dailyIntakeDao.insertIntake(intake)
    suspend fun updateDailyIntake(intake: DailyIntake) = dailyIntakeDao.updateIntake(intake)
    suspend fun deleteAllDailyIntakes() = dailyIntakeDao.deleteAllIntakes()

    companion object {
        @Volatile
        private var INSTANCE: FitnessRepository? = null

        suspend fun getInstance(database: AppDatabase): FitnessRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: FitnessRepository(database).also { INSTANCE = it }
            }
        }
    }
}