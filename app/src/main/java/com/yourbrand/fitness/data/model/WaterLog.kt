package com.yourbrand.fitness.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "water_logs",
    indices = [Index(value = ["date"], name = "idx_water_logs_date")]
)
data class WaterLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: Long,
    val amountMl: Float,
    val loggedAt: Long = System.currentTimeMillis()
)
