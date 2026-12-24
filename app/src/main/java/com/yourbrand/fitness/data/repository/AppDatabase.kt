package com.yourbrand.fitness.data.repository

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.yourbrand.fitness.R
import com.yourbrand.fitness.data.model.*

@Database(
    entities = [
        User::class,
        WorkoutProgram::class,
        ProgramPhaseEntity::class,
        Exercise::class,
        WorkoutLog::class,
        CompletedProgram::class,
        NutritionItem::class,
        FoodLog::class,
        DailyIntake::class,
        WaterLog::class,
        BodyMeasurement::class,
        ProgressPhoto::class,
        CommunityUser::class,
        Friendship::class,
        Achievement::class,
        UserAchievement::class,
        LeaderboardEntry::class,
        FriendActivity::class,
        Pod::class,
        PodMember::class,
        SyncOperation::class
    ],
    version = 7,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun userDao(): UserDao
    abstract fun programDao(): ProgramDao
    abstract fun programPhaseDao(): ProgramPhaseDao
    abstract fun exerciseDao(): ExerciseDao
    abstract fun workoutLogDao(): WorkoutLogDao
    abstract fun completedProgramDao(): CompletedProgramDao
    abstract fun nutritionItemDao(): NutritionItemDao
    abstract fun foodLogDao(): FoodLogDao
    abstract fun dailyIntakeDao(): DailyIntakeDao
    abstract fun waterLogDao(): WaterLogDao
    abstract fun bodyMeasurementDao(): BodyMeasurementDao
    abstract fun progressPhotoDao(): ProgressPhotoDao
    abstract fun communityUserDao(): CommunityUserDao
    abstract fun friendshipDao(): FriendshipDao
    abstract fun achievementDao(): AchievementDao
    abstract fun userAchievementDao(): UserAchievementDao
    abstract fun leaderboardDao(): LeaderboardDao
    abstract fun friendActivityDao(): FriendActivityDao
    abstract fun podDao(): PodDao
    abstract fun podMemberDao(): PodMemberDao
    abstract fun syncOperationDao(): SyncOperationDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        /**
         * Migration 1 -> 2: Add indexes for food log and daily intake lookups.
         * Uses CREATE INDEX IF NOT EXISTS so the migration is safe to re-run.
         */
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS idx_food_logs_loggedAt ON food_logs(loggedAt)"
                )
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS idx_daily_intakes_date ON daily_intakes(date)"
                )
            }
        }

        /**
         * Migration 2 -> 3: Add indexes for workout log queries filtered by date,
         * program, and exercise — the most common query predicates in WorkoutLogDao.
         */
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS idx_workout_logs_workoutDate ON workout_logs(workoutDate)"
                )
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS idx_workout_logs_programId ON workout_logs(programId)"
                )
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS idx_workout_logs_exerciseId ON workout_logs(exerciseId)"
                )
            }
        }

        /**
         * Migration 3 -> 4: Add index for nutrition item name search used by
         * NutritionItemDao.searchItems().
         */
        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS idx_nutrition_items_name ON nutrition_items(name)"
                )
            }
        }

        /**
         * Migration 4 -> 5: Add missing columns to workout_programs that were
         * added to the entity but not present in databases created at version 4.
         */
        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "ALTER TABLE workout_programs ADD COLUMN periodizationType TEXT NOT NULL DEFAULT 'LINEAR'"
                )
                database.execSQL(
                    "ALTER TABLE workout_programs ADD COLUMN deloadEveryNWeeks INTEGER NOT NULL DEFAULT 4"
                )
                database.execSQL(
                    "ALTER TABLE workout_programs ADD COLUMN progressionScheme TEXT NOT NULL DEFAULT 'LINEAR'"
                )
                database.execSQL(
                    "ALTER TABLE workout_programs ADD COLUMN currentPhase TEXT NOT NULL DEFAULT 'ACCUMULATION'"
                )
                database.execSQL(
                    "ALTER TABLE workout_programs ADD COLUMN currentWeek INTEGER NOT NULL DEFAULT 1"
                )
            }
        }

        /**
         * Migration 5 -> 6: Add individual hydration entries so the hydration
         * subsection can show and undo each water log.
         */
        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS water_logs (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "date INTEGER NOT NULL, " +
                        "amountMl REAL NOT NULL, " +
                        "loggedAt INTEGER NOT NULL)"
                )
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS idx_water_logs_date ON water_logs(date)"
                )
            }
        }

        /**
         * Migration 6 -> 7: Durable outbox table for offline-first background sync.
         */
        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS sync_operations (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "tableName TEXT NOT NULL, " +
                        "operation TEXT NOT NULL, " +
                        "createdAt INTEGER NOT NULL, " +
                        "retryCount INTEGER NOT NULL, " +
                        "lastError TEXT)"
                )
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_sync_operations_tableName ON sync_operations(tableName)"
                )
            }
        }

        val MIGRATIONS: Array<Migration> = arrayOf(
            MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4,
            MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7
        )

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: openDatabase(context, "nrfit_database").also { INSTANCE = it }
            }
        }

        /** Opens a named database with all app migrations; used by instrumented migration tests. */
        fun openDatabase(context: Context, name: String): AppDatabase = Room.databaseBuilder(
            context.applicationContext,
            AppDatabase::class.java,
            name
        )
            .addMigrations(*MIGRATIONS)
            .addCallback(SeedDataCallback)
            .build()

        private object SeedDataCallback : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                // Seed inside Room's creation transaction so no work outlives the DB handle.
                SeedData.populateDatabase(db)
            }
        }
    }
}

object SeedData {
    @Suppress("UNUSED_PARAMETER")
    fun populateDatabase(db: androidx.sqlite.db.SupportSQLiteDatabase) {
        // Insert seed workout programs
        val programs = listOf(
            WorkoutProgram(
                id = "prog_stronglifts_5x5",
                name = "StrongLifts 5x5",
                coachName = "Mehdi Hadim",
                difficultyLevel = 1,
                durationWeeks = 12,
                iconResId = R.drawable.ic_dumbbell_24,
                description = "Classic beginner strength program focusing on compound lifts. 3 workouts per week, alternating A/B routines with progressive overload.",
                isPremium = false,
                estimatedDurationMinutes = 45
            ),
            WorkoutProgram(
                id = "prog_starting_strength",
                name = "Starting Strength",
                coachName = "Mark Rippetoe",
                difficultyLevel = 1,
                durationWeeks = 12,
                iconResId = R.drawable.ic_dumbbell_24,
                description = "Fundamental barbell training for beginners. Focuses on squat, bench press, deadlift, overhead press, and power clean with linear progression.",
                isPremium = false,
                estimatedDurationMinutes = 50
            ),
            WorkoutProgram(
                id = "prog_phul",
                name = "PHUL (Power Hypertrophy Upper Lower)",
                coachName = "Brandon Campbell",
                difficultyLevel = 2,
                durationWeeks = 8,
                iconResId = R.drawable.ic_dumbbell_24,
                description = "4-day split combining power and hypertrophy training. Upper/lower split with strength and size focus.",
                isPremium = false,
                estimatedDurationMinutes = 60
            ),
            WorkoutProgram(
                id = "prog_push_pull_legs",
                name = "Push Pull Legs",
                coachName = "NR Coach",
                difficultyLevel = 2,
                durationWeeks = 10,
                iconResId = R.drawable.ic_dumbbell_24,
                description = "Classic 6-day split targeting push, pull, and leg movements. Great for intermediate lifters wanting balanced development.",
                isPremium = true,
                estimatedDurationMinutes = 70
            ),
            WorkoutProgram(
                id = "prog_upper_lower",
                name = "Upper Lower Split",
                coachName = "NR Coach",
                difficultyLevel = 2,
                durationWeeks = 12,
                iconResId = R.drawable.ic_dumbbell_24,
                description = "4-day upper/lower split with progressive overload. Balanced frequency for strength and hypertrophy.",
                isPremium = false,
                estimatedDurationMinutes = 60
            ),
            WorkoutProgram(
                id = "prog_bodyweight",
                name = "Bodyweight Mastery",
                coachName = "NR Coach",
                difficultyLevel = 1,
                durationWeeks = 8,
                iconResId = R.drawable.ic_dumbbell_24,
                description = "No-equipment program building strength through calisthenics progressions. Perfect for home workouts.",
                isPremium = false,
                estimatedDurationMinutes = 40
            ),
            WorkoutProgram(
                id = "prog_531",
                name = "5/3/1 Building Blocks",
                coachName = "Jim Wendler",
                difficultyLevel = 3,
                durationWeeks = 12,
                iconResId = R.drawable.ic_dumbbell_24,
                description = "Advanced periodization program using 5/3/1 methodology with accessory work. For experienced lifters.",
                isPremium = true,
                estimatedDurationMinutes = 75
            ),
            WorkoutProgram(
                id = "prog_strong_curves",
                name = "Strong Curves",
                coachName = "Bret Contreras",
                difficultyLevel = 2,
                durationWeeks = 12,
                iconResId = R.drawable.ic_dumbbell_24,
                description = "Glute-focused program with lower body emphasis. Builds strength and aesthetics through progressive overload.",
                isPremium = true,
                estimatedDurationMinutes = 55
            )
        )

        // Insert programs directly via SQL
        for (program in programs) {
            db.execSQL(
                "INSERT OR REPLACE INTO workout_programs (id, name, coachName, difficultyLevel, durationWeeks, iconResId, description, isPremium, estimatedDurationMinutes, periodizationType, currentPhase, currentWeek, deloadEveryNWeeks, progressionScheme) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                arrayOf(
                    program.id,
                    program.name,
                    program.coachName,
                    program.difficultyLevel,
                    program.durationWeeks,
                    program.iconResId,
                    program.description,
                    if (program.isPremium) 1 else 0,
                    program.estimatedDurationMinutes,
                    program.periodizationType.name,
                    program.currentPhase.name,
                    program.currentWeek,
                    program.deloadEveryNWeeks,
                    program.progressionScheme.name
                )
            )
        }

        // Insert seed exercises with video URLs (using reputable YouTube demo channels)
        val exercises = listOf(
            // Legs
            Exercise("ex_squat", "Barbell Back Squat", "Legs", "Barbell", "Primary quad and glute compound movement. Keep chest up, drive through heels.", "https://www.youtube.com/watch?v=ultWZbUMPL8", null),
            Exercise("ex_front_squat", "Front Squat", "Legs", "Barbell", "Quad-dominant squat variation. Elbows high, torso upright.", "https://www.youtube.com/watch?v=JGcLUT_mXhg", null),
            Exercise("ex_deadlift", "Conventional Deadlift", "Legs", "Barbell", "Posterior chain powerhouse. Hinge at hips, neutral spine, drive floor away.", "https://www.youtube.com/watch?v=ytGaGIn3SjE", null),
            Exercise("ex_rdl", "Romanian Deadlift", "Legs", "Barbell", "Hamstring and glute isolation. Hinge at hips, slight knee bend, stretch hamstrings.", "https://www.youtube.com/watch?v=jEy_czb3RKA", null),
            Exercise("ex_leg_press", "Leg Press", "Legs", "Machine", "Quad-focused pressing movement. Control the eccentric, don't lock out.", "https://www.youtube.com/watch?v=IZxyjW7MPJQ", null),
            Exercise("ex_lunge", "Walking Lunges", "Legs", "Dumbbells", "Unilateral leg work. Step forward, drop back knee, drive through front heel.", "https://www.youtube.com/watch?v=QOVaHwm-Q6U", null),
            Exercise("ex_bulgarian_split", "Bulgarian Split Squat", "Legs", "Dumbbells", "Single-leg quad/glute destroyer. Rear foot elevated, torso forward lean.", "https://www.youtube.com/watch?v=2C-uNGKWPDI", null),
            Exercise("ex_leg_curl", "Lying Leg Curl", "Legs", "Machine", "Hamstring isolation. Control the curl, squeeze at top.", "https://www.youtube.com/watch?v=1Tq3QdYUuHs", null),
            Exercise("ex_leg_extension", "Leg Extension", "Legs", "Machine", "Quad isolation. Full extension, control the negative.", "https://www.youtube.com/watch?v=YyvSfVjQeL0", null),
            Exercise("ex_calf_raise", "Standing Calf Raise", "Legs", "Machine/Dumbbells", "Calf development. Full stretch at bottom, pause at top.", "https://www.youtube.com/watch?v=9GK5x2pB0tQ", null),

            // Push (Chest/Shoulders/Triceps)
            Exercise("ex_bench_press", "Barbell Bench Press", "Chest", "Barbell", "Primary horizontal push. Retract scapula, touch chest, drive up.", "https://www.youtube.com/watch?v=rT7DgCr-3pg", null),
            Exercise("ex_incline_bench", "Incline Dumbbell Press", "Chest", "Dumbbells", "Upper chest emphasis. 30-45 degree incline, full ROM.", "https://www.youtube.com/watch?v=8iPEnn-ltC8", null),
            Exercise("ex_dumbbell_press", "Flat Dumbbell Press", "Chest", "Dumbbells", "Greater range of motion than barbell. Slight elbow tuck.", "https://www.youtube.com/watch?v=VmB1G1K7v94", null),
            Exercise("ex_chest_fly", "Dumbbell Fly", "Chest", "Dumbbells", "Chest stretch and squeeze. Slight elbow bend, don't go too deep.", "https://www.youtube.com/watch?v=eozdVDA78K0", null),
            Exercise("ex_pushup", "Push-up", "Chest", "Bodyweight", "Fundamental horizontal push. Core tight, full range of motion.", "https://www.youtube.com/watch?v=IODxDxX7oi4", null),
            Exercise("ex_dip", "Parallel Bar Dip", "Chest/Triceps", "Bodyweight", "Lower chest and tricep emphasis. Lean forward for chest, upright for triceps.", "https://www.youtube.com/watch?v=2z8JmcrW-As", null),
            Exercise("ex_overhead_press", "Standing Overhead Press", "Shoulders", "Barbell", "Full shoulder development. Brace core, press straight up.", "https://www.youtube.com/watch?v=2yjwXTZQDDI", null),
            Exercise("ex_dumbbell_shoulder_press", "Seated Dumbbell Press", "Shoulders", "Dumbbells", "Independent arm work. Press in slight forward plane.", "https://www.youtube.com/watch?v=qEwKCR5JCeg", null),
            Exercise("ex_lateral_raise", "Dumbbell Lateral Raise", "Shoulders", "Dumbbells", "Side delt isolation. Slight elbow bend, pour the pitcher motion.", "https://www.youtube.com/watch?v=3VcKaXpzqRo", null),
            Exercise("ex_face_pull", "Face Pull", "Shoulders/Rear Delts", "Cable", "Rear delt and rotator cuff health. Pull to face, externally rotate.", "https://www.youtube.com/watch?v=rep-qVOkqgk", null),
            Exercise("ex_tricep_pushdown", "Tricep Pushdown", "Triceps", "Cable", "Tricep isolation. Keep elbows pinned, full extension.", "https://www.youtube.com/watch?v=2-LAMcpzODU", null),
            Exercise("ex_overhead_tricep_ext", "Overhead Tricep Extension", "Triceps", "Dumbbell/Cable", "Long head emphasis. Stretch at bottom, lockout at top.", "https://www.youtube.com/watch?v=4CUlqoNg8TU", null),

            // Pull (Back/Biceps)
            Exercise("ex_pullup", "Pull-up", "Back", "Bodyweight", "Vertical pull king. Full hang, chin over bar, control down.", "https://www.youtube.com/watch?v=eGo4IYlbE5g", null),
            Exercise("ex_chinup", "Chin-up", "Back/Biceps", "Bodyweight", "Bicep-emphasized vertical pull. Supinated grip.", "https://www.youtube.com/watch?v=heWxwTOk3IU", null),
            Exercise("ex_barbell_row", "Barbell Row", "Back", "Barbell", "Thickness builder. Hinge 45°, pull to lower abs/hips.", "https://www.youtube.com/watch?v=FWJRhU5D6fU", null),
            Exercise("ex_dumbbell_row", "Single-Arm Dumbbell Row", "Back", "Dumbbells", "Unilateral lat work. Support on bench, pull to hip.", "https://www.youtube.com/watch?v=B5oDU3R8zDM", null),
            Exercise("ex_lat_pulldown", "Lat Pulldown", "Back", "Cable", "Vertical pull alternative. Lean back slightly, pull to upper chest.", "https://www.youtube.com/watch?v=CAwf7n6Luuc", null),
            Exercise("ex_seated_cable_row", "Seated Cable Row", "Back", "Cable", "Mid-back thickness. Chest up, pull to lower ribs.", "https://www.youtube.com/watch?v=GZbfZ033f74", null),
            Exercise("ex_t_bar_row", "T-Bar Row", "Back", "Machine/Barbell", "Heavy row variation. Chest supported, drive elbows back.", "https://www.youtube.com/watch?v=vT2GjY_Umpw", null),
            Exercise("ex_pullover", "Dumbbell Pullover", "Back/Chest", "Dumbbell", "Lat stretch and serratus. Keep slight elbow bend.", "https://www.youtube.com/watch?v=hWYMIZOahX0", null),
            Exercise("ex_barbell_curl", "Barbell Curl", "Biceps", "Barbell", "Bicep mass builder. Elbows pinned, full supination.", "https://www.youtube.com/watch?v=ykJmrZ5v0Oo", null),
            Exercise("ex_dumbbell_curl", "Dumbbell Curl", "Biceps", "Dumbbells", "Independent arm work. Supinate on the way up.", "https://www.youtube.com/watch?v=twDY1FBZPZE", null),
            Exercise("ex_hammer_curl", "Hammer Curl", "Biceps/Forearms", "Dumbbells", "Brachialis and brachioradialis. Neutral grip throughout.", "https://www.youtube.com/watch?v=zC3nLlEvin4", null),
            Exercise("ex_incline_curl", "Incline Dumbbell Curl", "Biceps", "Dumbbells", "Long head stretch. 45-60° incline, arms behind torso.", "https://www.youtube.com/watch?v=E4BvaI2zI6U", null),

            // Core
            Exercise("ex_plank", "Plank", "Core", "Bodyweight", "Anti-extension core stability. Neutral spine, brace hard.", "https://www.youtube.com/watch?v=pSHjTRCQxIw", null),
            Exercise("ex_hanging_leg_raise", "Hanging Leg Raise", "Core", "Pull-up Bar", "Lower abs and hip flexors. Control swing, toes to bar.", "https://www.youtube.com/watch?v=L0J4oO3eVw8", null),
            Exercise("ex_ab_wheel", "Ab Wheel Rollout", "Core", "Ab Wheel", "Anti-extension advanced. Extend slowly, crunch back.", "https://www.youtube.com/watch?v=Ffz30z2q1zg", null),
            Exercise("ex_russian_twist", "Russian Twist", "Core", "Dumbbell/Medball", "Oblique rotation. Feet up, rotate torso not just arms.", "https://www.youtube.com/watch?v=wkD8rjkodUI", null),

            // Cardio
            Exercise("ex_running", "Running", "Cardio", "None", "Steady state or intervals. Build aerobic base.", "", null),
            Exercise("ex_cycling", "Cycling", "Cardio", "Bike", "Low impact cardio. Great for recovery days.", "", null),
            Exercise("ex_rowing", "Rowing", "Cardio", "Rower", "Full body cardio. Legs, back, arms sequence.", "https://www.youtube.com/watch?v=V5GHQZzSgYM", null),
        )

        for (exercise in exercises) {
            db.execSQL(
                "INSERT OR REPLACE INTO exercises (id, name, muscleGroup, equipment, description, videoUrl, imageResId) VALUES (?, ?, ?, ?, ?, ?, ?)",
                arrayOf(
                    exercise.id,
                    exercise.name,
                    exercise.muscleGroup,
                    exercise.equipment,
                    exercise.description,
                    exercise.videoUrl ?: "",
                    exercise.imageResId ?: 0
                )
            )
        }
    }
}