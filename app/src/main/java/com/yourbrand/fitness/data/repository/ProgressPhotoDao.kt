package com.yourbrand.fitness.data.repository

import androidx.room.*
import com.yourbrand.fitness.data.model.ProgressPhoto
import kotlinx.coroutines.flow.Flow

@Dao
interface ProgressPhotoDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPhoto(photo: ProgressPhoto): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPhotos(photos: List<ProgressPhoto>)

    @Update
    suspend fun updatePhoto(photo: ProgressPhoto)

    @Delete
    suspend fun deletePhoto(photo: ProgressPhoto)

    @Query("SELECT * FROM progress_photos WHERE date = :date AND angle = :angle")
    suspend fun getPhotoForDateAndAngle(date: Long, angle: ProgressPhoto.PhotoAngle): ProgressPhoto?

    @Query("SELECT * FROM progress_photos ORDER BY date DESC LIMIT :limit")
    suspend fun getRecentPhotos(limit: Int = 20): List<ProgressPhoto>

    @Query("SELECT * FROM progress_photos ORDER BY date ASC")
    suspend fun getAllPhotos(): List<ProgressPhoto>

    @Query("SELECT * FROM progress_photos WHERE angle = :angle ORDER BY date ASC")
    suspend fun getPhotosByAngle(angle: ProgressPhoto.PhotoAngle): List<ProgressPhoto>

    @Query("SELECT * FROM progress_photos WHERE date >= :fromDate AND date <= :toDate ORDER BY date ASC")
    suspend fun getPhotosInRange(fromDate: Long, toDate: Long): List<ProgressPhoto>

    @Query("DELETE FROM progress_photos WHERE date = :date AND angle = :angle")
    suspend fun deletePhotoForDateAndAngle(date: Long, angle: ProgressPhoto.PhotoAngle)
}