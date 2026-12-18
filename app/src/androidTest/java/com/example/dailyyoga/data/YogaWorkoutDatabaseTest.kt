package com.example.dailyyoga.data

import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.dailyyoga.core.data.local.YogaDatabase
import com.example.dailyyoga.data.local.database.YogaWorkoutSeedData
import com.example.dailyyoga.data.local.database.YogaWorkoutSeeder
import com.example.dailyyoga.data.repository.OfflineWeightRepository
import com.example.dailyyoga.data.repository.OfflineYogaWorkoutRepository
import com.example.dailyyoga.domain.model.WeightEntry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Clock
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class YogaWorkoutDatabaseTest {

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val db = Room.inMemoryDatabaseBuilder(context, YogaDatabase::class.java).build()

    @get:Rule
    val migrationHelper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), YogaDatabase::class.java)

    @After fun tearDown() = db.close()

    @Test fun seedingTwiceNeverDuplicatesRows() = runTest {
        YogaWorkoutSeeder(db).ensureSeeded()
        // A fresh seeder (as after a process restart) must not insert the content again.
        YogaWorkoutSeeder(db).ensureSeeded()

        assertEquals(4, db.yogaCategoryDao().count())
        assertEquals(24, db.yogaExerciseDao().count())
    }

    @Test fun repositorySeedsOnFirstReadAndCountsExercises() = runTest {
        val repository = OfflineYogaWorkoutRepository(db.yogaCategoryDao(), db.yogaExerciseDao(), YogaWorkoutSeeder(db))

        val categories = repository.observeCategories().first()
        assertEquals(listOf(1L, 2L, 3L, 4L), categories.map { it.id })
        assertEquals(listOf(5, 5, 5, 9), categories.map { it.exerciseCount })

        val stick = repository.observeExercises(YogaWorkoutSeedData.STICK_CATEGORY_ID).first()
        assertEquals("Stick Shoulder Rotation", stick.first().name)
        assertEquals(5, stick.first().instructions.size)
    }

    @Test fun newContentVersionUpdatesExistingRowsOnce() = runTest {
        val old = YogaWorkoutSeedData.exercises.map { it.copy(imageUrl = "old", imageCredit = "") }
        YogaWorkoutSeeder(db, YogaWorkoutSeedData.categories, old, contentVersion = 1).ensureSeeded()
        assertEquals("old", db.yogaExerciseDao().observeById(201).first()!!.imageUrl)

        YogaWorkoutSeeder(db).ensureSeeded() // current content version
        val updated = db.yogaExerciseDao().observeById(201).first()!!
        assertTrue(updated.imageUrl.endsWith("/photo_jumping_jack"))
        assertTrue(updated.imageCredit.isNotBlank())
        assertEquals(24, db.yogaExerciseDao().count())

        // An older seeder must never roll the content back.
        YogaWorkoutSeeder(db, YogaWorkoutSeedData.categories, old, contentVersion = 1).ensureSeeded()
        assertTrue(db.yogaExerciseDao().observeById(201).first()!!.imageUrl.endsWith("/photo_jumping_jack"))
    }

    @Test fun migratesFromVersionOneAndKeepsExistingData() {
        migrationHelper.createDatabase(MIGRATION_DB, 1).use { v1 ->
            v1.execSQL("INSERT INTO routines (id, name, exerciseIds, createdAt) VALUES (1, 'Morning', 'mountain', 0)")
        }
        migrationHelper.runMigrationsAndValidate(MIGRATION_DB, 4, true).use { v2 ->
            v2.query("SELECT COUNT(*) FROM routines").use { cursor ->
                cursor.moveToFirst()
                assertEquals(1, cursor.getInt(0))
            }
            v2.query("SELECT COUNT(*) FROM yoga_categories").use { cursor ->
                cursor.moveToFirst()
                assertEquals(0, cursor.getInt(0)) // content is seeded on first read, not by the migration
            }
        }
    }

    @Test fun migratesFromVersionTwoAndKeepsSeededExercises() {
        migrationHelper.createDatabase(MIGRATION_DB, 2).use { v2 ->
            v2.execSQL("INSERT INTO yoga_categories (id, name, description, imageUrl) VALUES (1, 'Stick', 'd', 'i')")
            v2.execSQL(
                "INSERT INTO yoga_exercises (id, categoryId, name, description, imageUrl, videoUrl, difficulty, " +
                    "durationSeconds, recommendedRepetitions, benefits, instructions, safetyTips, approxCaloriesPerMinute, sortOrder) " +
                    "VALUES (101, 1, 'Ex', 'd', 'i', 'v', 'BEGINNER', 30, 5, 'b', 'i', 's', 3.0, 0)",
            )
        }
        migrationHelper.runMigrationsAndValidate(MIGRATION_DB, 4, true).use { v3 ->
            v3.query("SELECT imageCredit FROM yoga_exercises WHERE id = 101").use { cursor ->
                cursor.moveToFirst()
                assertEquals("", cursor.getString(0))
            }
        }
    }

    @Test fun weightEntries_oneRowPerDayNewestFirst() = runTest {
        val repository = OfflineWeightRepository(db.weightDao(), Clock.systemUTC())
        val day = LocalDate.of(2026, 12, 18)
        repository.save(WeightEntry(day.minusDays(1), 73.0))
        repository.save(WeightEntry(day, 72.6))
        repository.save(WeightEntry(day, 72.4)) // same day: replaces
        assertEquals(listOf(WeightEntry(day, 72.4), WeightEntry(day.minusDays(1), 73.0)), repository.observeEntries().first())
        repository.delete(day)
        assertEquals(listOf(WeightEntry(day.minusDays(1), 73.0)), repository.observeEntries().first())
    }

    @Test fun migratesFromVersionThreeAndAddsTheWeightTable() {
        migrationHelper.createDatabase(MIGRATION_DB, 3).use { v3 ->
            v3.execSQL("INSERT INTO routines (id, name, exerciseIds, createdAt) VALUES (1, 'Morning', 'mountain', 0)")
        }
        migrationHelper.runMigrationsAndValidate(MIGRATION_DB, 4, true).use { v4 ->
            v4.execSQL("INSERT INTO weight_entries (epochDay, weightKg, updatedAtMillis) VALUES (20805, 72.5, 0)")
            v4.query("SELECT COUNT(*) FROM routines").use { cursor ->
                cursor.moveToFirst()
                assertEquals(1, cursor.getInt(0))
            }
        }
    }

    private companion object {
        const val MIGRATION_DB = "migration-test.db"
    }
}
