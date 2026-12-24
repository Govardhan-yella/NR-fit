package com.yourbrand.fitness

import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.yourbrand.fitness.data.repository.AppDatabase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Verifies the in-place Room 6 -> 7 upgrade used by installed NRfit databases. */
@RunWith(AndroidJUnit4::class)
class MigrationTest {

    @Test
    fun migrate6To7CreatesOutboxAndPreservesUserData() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val dbName = "nrfit_migration_6_7_test"
        context.deleteDatabase(dbName)

        // Start from the exact v7 schema Room generates, then roll back only the
        // MIGRATION_6_7 additions to reproduce an installed v6 database.
        val legacy = AppDatabase.openDatabase(context, dbName)
        val legacyDb: SupportSQLiteDatabase = legacy.openHelper.writableDatabase
        legacyDb.execSQL("DROP TABLE IF EXISTS sync_operations")
        legacyDb.execSQL("DROP INDEX IF EXISTS index_sync_operations_tableName")
        legacyDb.execSQL("PRAGMA user_version = 6")
        legacyDb.execSQL(
            "INSERT INTO water_logs (date, amountMl, loggedAt) VALUES (1797964200000, 250.0, 1798097133723)"
        )
        legacy.close()

        val migrated = AppDatabase.openDatabase(context, dbName)
        val db: SupportSQLiteDatabase = migrated.openHelper.writableDatabase
        assertEquals(7, db.version)

        val cursor = db.query("SELECT name FROM sqlite_master WHERE type = 'table' AND name = 'sync_operations'")
        cursor.use { assertTrue("sync_operations table missing", it.moveToFirst()) }

        val water = db.query("SELECT COUNT(*) FROM water_logs")
        water.use {
            assertTrue(it.moveToFirst())
            assertEquals(1, it.getInt(0))
        }
        migrated.close()
        context.deleteDatabase(dbName)
    }
}
