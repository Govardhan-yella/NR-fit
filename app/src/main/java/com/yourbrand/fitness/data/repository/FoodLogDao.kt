package com.yourbrand.fitness.data.repository

import androidx.room.*
import com.yourbrand.fitness.data.model.FoodLog

@Dao
interface FoodLogDao {

    @Query("SELECT * FROM food_logs ORDER BY loggedAt")
    suspend fun getAllLogs(): List<FoodLog>

    @Query("SELECT * FROM food_logs WHERE mealType = :mealType AND loggedAt BETWEEN :start AND :end ORDER BY loggedAt DESC")
    suspend fun getFoodsForMeal(mealType: String, start: Long, end: Long): List<FoodLog>

    @Query("SELECT * FROM food_logs WHERE loggedAt BETWEEN :start AND :end")
    suspend fun getFoodsForDay(start: Long, end: Long): List<FoodLog>

    @Query("SELECT SUM(n.calories * fl.quantity) FROM food_logs fl JOIN nutrition_items n ON fl.nutritionItemId = n.id WHERE fl.loggedAt BETWEEN :start AND :end")
    suspend fun getTotalCaloriesForDay(start: Long, end: Long): Float?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: FoodLog)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLogReturningId(log: FoodLog): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLogs(logs: List<FoodLog>)

    @Delete
    suspend fun deleteLog(log: FoodLog)

    @Query("DELETE FROM food_logs WHERE loggedAt < :beforeDate")
    suspend fun deleteLogsBefore(beforeDate: Long)
}