package com.yourbrand.fitness.data.repository

import androidx.room.*
import com.yourbrand.fitness.data.model.NutritionItem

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