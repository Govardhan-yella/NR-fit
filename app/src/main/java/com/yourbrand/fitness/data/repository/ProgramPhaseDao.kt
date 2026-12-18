package com.yourbrand.fitness.data.repository

import androidx.room.*
import com.yourbrand.fitness.data.model.ProgramPhaseEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ProgramPhaseDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPhase(phase: ProgramPhaseEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPhases(phases: List<ProgramPhaseEntity>)

    @Update
    suspend fun updatePhase(phase: ProgramPhaseEntity)

    @Delete
    suspend fun deletePhase(phase: ProgramPhaseEntity)

    @Query("SELECT * FROM program_phases WHERE programId = :programId ORDER BY startWeek ASC")
    suspend fun getPhasesForProgram(programId: String): List<ProgramPhaseEntity>

    @Query("SELECT * FROM program_phases WHERE programId = :programId AND :week BETWEEN startWeek AND endWeek")
    suspend fun getPhaseForWeek(programId: String, week: Int): ProgramPhaseEntity?

    @Query("DELETE FROM program_phases WHERE programId = :programId")
    suspend fun deletePhasesForProgram(programId: String)
}