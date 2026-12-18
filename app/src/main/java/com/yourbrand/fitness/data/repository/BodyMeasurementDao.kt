package com.yourbrand.fitness.data.repository

import androidx.room.*
import com.yourbrand.fitness.data.model.BodyMeasurement
import kotlinx.coroutines.flow.Flow

@Dao
interface BodyMeasurementDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMeasurement(measurement: BodyMeasurement): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMeasurements(measurements: List<BodyMeasurement>)

    @Update
    suspend fun updateMeasurement(measurement: BodyMeasurement)

    @Delete
    suspend fun deleteMeasurement(measurement: BodyMeasurement)

    @Query("DELETE FROM body_measurements WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT * FROM body_measurements WHERE id = :id")
    suspend fun getById(id: Long): BodyMeasurement?

    @Query("SELECT * FROM body_measurements ORDER BY date DESC LIMIT :limit")
    suspend fun getRecentMeasurements(limit: Int = 30): List<BodyMeasurement>

    @Query("SELECT * FROM body_measurements ORDER BY date ASC")
    suspend fun getAllMeasurements(): List<BodyMeasurement>

    @Query("SELECT * FROM body_measurements WHERE date >= :fromDate AND date <= :toDate ORDER BY date ASC")
    suspend fun getMeasurementsInRange(fromDate: Long, toDate: Long): List<BodyMeasurement>

    @Query("SELECT * FROM body_measurements WHERE type = :typeName ORDER BY date DESC LIMIT 1")
    suspend fun getLatestByType(typeName: String): BodyMeasurement?

    @Query("SELECT * FROM body_measurements WHERE type = :typeName ORDER BY date ASC")
    suspend fun getHistoryByType(typeName: String): List<BodyMeasurement>

    @Query("SELECT * FROM body_measurements WHERE type = 'CIRCUMFERENCE' ORDER BY date DESC")
    suspend fun getCircumferences(): List<BodyMeasurement>

    @Query("SELECT * FROM body_measurements WHERE type = :typeName ORDER BY date ASC")
    fun observeHistoryByType(typeName: String): Flow<List<BodyMeasurement>>

    @Query("SELECT * FROM body_measurements ORDER BY date ASC")
    fun observeAll(): Flow<List<BodyMeasurement>>

    // Weight-specific convenience queries
    @Query("SELECT * FROM body_measurements WHERE type = 'WEIGHT' ORDER BY date ASC")
    suspend fun getWeightHistory(): List<BodyMeasurement>

    @Query("SELECT * FROM body_measurements WHERE type = 'BODY_FAT' ORDER BY date ASC")
    suspend fun getBodyFatHistory(): List<BodyMeasurement>

    @Query("SELECT MAX(value) FROM body_measurements WHERE type = 'WEIGHT'")
    suspend fun getMaxWeight(): Float?

    @Query("SELECT MIN(value) FROM body_measurements WHERE type = 'WEIGHT'")
    suspend fun getMinWeight(): Float?
}