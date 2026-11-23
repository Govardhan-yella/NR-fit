package com.yourbrand.fitness.data.repository

import androidx.room.*
import com.yourbrand.fitness.data.model.NutritionItem
import com.yourbrand.fitness.data.model.FoodLog
import com.yourbrand.fitness.data.model.DailyIntake
import kotlinx.coroutines.flow.Flow

@Dao
interface NutritionItemDao {

    @Query("SELECT * FROM nutrition_items WHERE id = :itemId")
    suspend fun getItem(itemId: String): NutritionItem?

    @Query("SELECT * FROM nutrition_items WHERE name LIKE :query ORDER BY name ASC")
    suspend fun searchItems(query: String): List<NutritionItem>

    @Query("SELECT * FROM nutrition_items ORDER BY name ASC")
    suspend fun getAllItems(): List<NutritionItem>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItem(item: NutritionItem)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItems(items: List<NutritionItem>)

    @Update
    suspend fun updateItem(item: NutritionItem)

    @Delete
    suspend fun deleteItem(item: NutritionItem)

    @Query("DELETE FROM nutrition_items")
    suspend fun deleteAllItems()
}

@Dao
interface FoodLogDao {

    @Query("SELECT * FROM food_logs WHERE mealType = :mealType AND loggedAt BETWEEN :start AND :end ORDER BY loggedAt DESC")
    suspend fun getFoodsForMeal(mealType: String, start: Long, end: Long): List<FoodLog>

    @Query("SELECT * FROM food_logs WHERE loggedAt BETWEEN :start AND :end")
    suspend fun getFoodsForDay(start: Long, end: Long): List<FoodLog>

    @Query("SELECT SUM(n.calories * fl.quantity) FROM food_logs fl JOIN nutrition_items n ON fl.nutritionItemId = n.id WHERE fl.loggedAt BETWEEN :start AND :end")
    suspend fun getTotalCaloriesForDay(start: Long, end: Long): Float?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: FoodLog)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLogs(logs: List<FoodLog>)

    @Delete
    suspend fun deleteLog(log: FoodLog)

    @Query("DELETE FROM food_logs WHERE loggedAt < :beforeDate")
    suspend fun deleteLogsBefore(beforeDate: Long)
}

@Dao
interface DailyIntakeDao {

    @Query("SELECT * FROM daily_intakes WHERE date = :date")
    suspend fun getIntakeForDate(date: Long): DailyIntake?

    @Query("SELECT * FROM daily_intakes ORDER BY date DESC LIMIT :limit")
    suspend fun getRecentIntakes(limit: Int = 7): List<DailyIntake>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertIntake(intake: DailyIntake)

    @Update
    suspend fun updateIntake(intake: DailyIntake)

    @Query("DELETE FROM daily_intakes")
    suspend fun deleteAllIntakes()
}