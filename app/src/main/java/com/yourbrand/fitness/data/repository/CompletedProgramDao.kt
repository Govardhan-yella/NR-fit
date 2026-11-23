package com.yourbrand.fitness.data.repository

import androidx.room.*
import com.yourbrand.fitness.data.model.CompletedProgram
import kotlinx.coroutines.flow.Flow

@Dao
interface CompletedProgramDao {

    @Query("SELECT * FROM completed_programs ORDER BY completionDate DESC")
    suspend fun getAllCompletedPrograms(): List<CompletedProgram>

    @Query("SELECT * FROM completed_programs WHERE programId = :programId")
    suspend fun isProgramCompleted(programId: String): CompletedProgram?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCompletedProgram(program: CompletedProgram)

    @Delete
    suspend fun deleteCompletedProgram(program: CompletedProgram)

    @Query("DELETE FROM completed_programs")
    suspend fun deleteAllCompletedPrograms()
}