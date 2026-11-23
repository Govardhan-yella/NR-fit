package com.yourbrand.fitness.data.repository

import androidx.room.*
import com.yourbrand.fitness.data.model.WorkoutProgram
import kotlinx.coroutines.flow.Flow

@Dao
interface ProgramDao {

    @Query("SELECT * FROM workout_programs ORDER BY name ASC")
    suspend fun getAllPrograms(): List<WorkoutProgram>

    @Query("SELECT * FROM workout_programs WHERE isPremium = 0 ORDER BY name ASC")
    suspend fun getFreePrograms(): List<WorkoutProgram>

    @Query("SELECT * FROM workout_programs WHERE id = :programId")
    suspend fun getProgram(programId: String): WorkoutProgram?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProgram(program: WorkoutProgram)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPrograms(program: List<WorkoutProgram>)

    @Update
    suspend fun updateProgram(program: WorkoutProgram)

    @Delete
    suspend fun deleteProgram(program: WorkoutProgram)

    @Query("DELETE FROM workout_programs")
    suspend fun deleteAllPrograms()
}