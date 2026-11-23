package com.yourbrand.fitness.data.repository

import androidx.room.*
import com.yourbrand.fitness.data.model.Exercise
import kotlinx.coroutines.flow.Flow

@Dao
interface ExerciseDao {

    @Query("SELECT * FROM exercises WHERE exercise.muscleGroup = :muscleGroup ORDER BY name ASC")
    suspend fun getExercisesByMuscleGroup(muscleGroup: String): List<Exercise>

    @Query("SELECT * FROM exercises WHERE id IN (:exerciseIds) ORDER BY id")
    suspend fun getExercisesByIds(exerciseIds: List<String>): List<Exercise>

    @Query("SELECT * FROM exercises WHERE name LIKE :query ORDER BY name ASC")
    suspend fun searchExercises(query: String): List<Exercise>

    @Query("SELECT * FROM exercises ORDER BY name ASC")
    suspend fun getAllExercises(): List<Exercise>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExercise(exercise: Exercise)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExercises(exercises: List<Exercise>)

    @Update
    suspend fun updateExercise(exercise: Exercise)

    @Delete
    suspend fun deleteExercise(exercise: Exercise)

    @Query("DELETE FROM exercises")
    suspend fun deleteAllExercises()
}