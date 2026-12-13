package com.superplanner.app.di

import android.database.sqlite.SQLiteDatabase
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class Migration15To16Test {
    private lateinit var db: SQLiteDatabase

    @Before
    fun setUp() {
        db = SQLiteDatabase.create(null)
        db.execSQL("CREATE TABLE life_areas (id TEXT NOT NULL PRIMARY KEY, name TEXT NOT NULL, colorKey TEXT NOT NULL)")
        db.execSQL("CREATE TABLE goals (id TEXT NOT NULL PRIMARY KEY, title TEXT NOT NULL)")
        db.execSQL("INSERT INTO life_areas VALUES ('saude', 'Saúde', 'green')")
        db.execSQL("INSERT INTO goals VALUES ('g1', 'Correr')")
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun existingRowsGetSafeDefaults() {
        MIGRATION_15_16_SQL.forEach(db::execSQL)

        db.rawQuery("SELECT intent, sortOrder, archived FROM life_areas WHERE id = 'saude'", null).use { c ->
            c.moveToFirst()
            assertEquals("MAINTAIN", c.getString(0))
            assertEquals(0, c.getInt(1))
            assertEquals(0, c.getInt(2))
        }
        db.rawQuery("SELECT description, areaId, horizon, dueEpochDay, priority, progress FROM goals WHERE id = 'g1'", null).use { c ->
            c.moveToFirst()
            assertEquals("", c.getString(0))
            assertEquals(true, c.isNull(1))
            assertEquals(true, c.isNull(2))
            assertEquals(true, c.isNull(3))
            assertEquals("IMPORTANT", c.getString(4))
            assertEquals(0, c.getInt(5))
        }
    }
}
