package com.superplanner.app.di

import android.database.sqlite.SQLiteDatabase
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class Migration16To17Test {
    private lateinit var db: SQLiteDatabase

    @Before
    fun setUp() {
        db = SQLiteDatabase.create(null)
        db.execSQL("CREATE TABLE habits (id TEXT NOT NULL PRIMARY KEY, title TEXT NOT NULL)")
        db.execSQL("INSERT INTO habits VALUES ('h1', 'Ler')")
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun existingHabitsStayActiveWithoutMeasure() {
        MIGRATION_16_17_SQL.forEach(db::execSQL)

        db.rawQuery("SELECT areaId, unit, dailyTarget, active FROM habits WHERE id = 'h1'", null).use { c ->
            c.moveToFirst()
            assertEquals(true, c.isNull(0))
            assertEquals(true, c.isNull(1))
            assertEquals(true, c.isNull(2))
            assertEquals(1, c.getInt(3))
        }
    }

    @Test
    fun entriesTableKeepsDecimalText() {
        MIGRATION_16_17_SQL.forEach(db::execSQL)
        db.execSQL("INSERT INTO habit_entries (habitId, epochDay, value, createdAtEpochMilli) VALUES ('h1', 20000, '0.25', 0)")

        db.rawQuery("SELECT value FROM habit_entries", null).use { c ->
            c.moveToFirst()
            assertEquals("0.25", c.getString(0))
        }
    }
}
