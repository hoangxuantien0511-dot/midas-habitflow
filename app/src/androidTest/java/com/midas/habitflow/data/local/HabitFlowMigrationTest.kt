package com.midas.habitflow.data.local

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HabitFlowMigrationTest {
    private val dbName = "habitflow-migration-test.db"

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        HabitFlowDatabase::class.java,
    )

    @Before
    fun cleanBefore() {
        InstrumentationRegistry.getInstrumentation().targetContext.deleteDatabase(dbName)
    }

    @After
    fun cleanAfter() {
        InstrumentationRegistry.getInstrumentation().targetContext.deleteDatabase(dbName)
    }

    @Test
    fun migrate1To2_keepsExistingHabits_andAddsNullableReminderColumn() {
        helper.createDatabase(dbName, 1).use { db ->
            db.execSQL(
                "INSERT INTO habits (id, name, iconKey, colorKey, createdAt, createdLocalDate, archivedAt, sortOrder) " +
                    "VALUES (1, 'Drink water', 'water', 'sky', 1000, '2026-03-01', NULL, 0)",
            )
            db.execSQL(
                "INSERT INTO habits (id, name, iconKey, colorKey, createdAt, createdLocalDate, archivedAt, sortOrder) " +
                    "VALUES (2, 'Stretch', NULL, NULL, 2000, '2026-03-02', 3000, 1)",
            )
            db.execSQL(
                "INSERT INTO check_ins (id, habitId, localDate, checkedInAt, zoneId, utcOffsetSeconds) " +
                    "VALUES (1, 1, '2026-03-10', 5000, 'America/New_York', -14400)",
            )
        }

        val db = helper.runMigrationsAndValidate(dbName, 2, true, HabitFlowDatabase.MIGRATION_1_2)

        db.query("SELECT id, name, iconKey, colorKey, createdAt, createdLocalDate, archivedAt, sortOrder, reminderMinuteOfDay FROM habits ORDER BY id").use { cursor ->
            assertEquals(2, cursor.count)
            assertTrue(cursor.moveToFirst())
            assertEquals(1L, cursor.getLong(0))
            assertEquals("Drink water", cursor.getString(1))
            assertEquals("water", cursor.getString(2))
            assertEquals("sky", cursor.getString(3))
            assertEquals(1000L, cursor.getLong(4))
            assertEquals("2026-03-01", cursor.getString(5))
            assertTrue(cursor.isNull(6))
            assertEquals(0, cursor.getInt(7))
            assertTrue(cursor.isNull(8))

            assertTrue(cursor.moveToNext())
            assertEquals(2L, cursor.getLong(0))
            assertEquals("Stretch", cursor.getString(1))
            assertEquals(3000L, cursor.getLong(6))
            assertEquals(1, cursor.getInt(7))
            assertTrue(cursor.isNull(8))
        }

        db.execSQL("UPDATE habits SET reminderMinuteOfDay = 540 WHERE id = 1")
        db.query("SELECT reminderMinuteOfDay FROM habits WHERE id = 1").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(540, cursor.getInt(0))
        }
        db.query("SELECT COUNT(*) FROM check_ins").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(1, cursor.getInt(0))
        }
        db.close()
    }
}
