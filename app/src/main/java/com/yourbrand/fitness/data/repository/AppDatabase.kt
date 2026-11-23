package com.yourbrand.fitness.data.repository

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.yourbrand.fitness.data.model.*

@Database(
    entities = [
        User::class,
        WorkoutProgram::class,
        Exercise::class,
        WorkoutLog::class,
        CompletedProgram::class,
        NutritionItem::class,
        FoodLog::class,
        DailyIntake::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun userDao(): UserDao
    abstract fun programDao(): ProgramDao
    abstract fun exerciseDao(): ExerciseDao
    abstract fun workoutLogDao(): WorkoutLogDao
    abstract fun completedProgramDao(): CompletedProgramDao
    abstract fun nutritionItemDao(): NutritionItemDao
    abstract fun foodLogDao(): FoodLogDao
    abstract fun dailyIntakeDao(): DailyIntakeDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context).also { INSTANCE = it }
            }
        }

        private fun buildDatabase(context: Context) = Room.databaseBuilder(
            context.applicationContext,
            AppDatabase::class.java,
            "nrfit_database"
        )
            .fallbackToDestructiveMigration()
            .build()
    }
}