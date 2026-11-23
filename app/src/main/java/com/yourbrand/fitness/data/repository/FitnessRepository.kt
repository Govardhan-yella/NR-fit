package com.yourbrand.fitness.data.repository

import com.yourbrand.fitness.data.model.*
import kotlinx.coroutines.flow.Flow

class FitnessRepository private constructor(private val database: AppDatabase) {

    private val userDao = database.userDao()
    private val programDao = database.programDao()
    private val exerciseDao = database.exerciseDao()
    private val workoutLogDao = database.workoutLogDao()
    private val completedProgramDao = database.completedProgramDao()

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