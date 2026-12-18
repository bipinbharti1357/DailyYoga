package com.example.dailyyoga.core.data.local

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.dailyyoga.data.local.dao.ContentVersionDao
import com.example.dailyyoga.data.local.dao.WeightDao
import com.example.dailyyoga.data.local.entity.WeightEntryEntity
import com.example.dailyyoga.data.local.dao.YogaCategoryDao
import com.example.dailyyoga.data.local.entity.ContentVersionEntity
import com.example.dailyyoga.data.local.dao.YogaExerciseDao
import com.example.dailyyoga.data.local.entity.YogaCategoryEntity
import com.example.dailyyoga.data.local.entity.YogaExerciseEntity

/**
 * Version history:
 * 1. Routines and workout sessions.
 * 2. Workout categories and their exercises (new tables only, so an auto-migration is enough).
 * 3. Photo credit columns on exercises, and the content_versions table (additive: auto-migration).
 * 4. Daily weight entries (new table: auto-migration).
 */
@Database(
    entities = [
        RoutineEntity::class,
        SessionEntity::class,
        YogaCategoryEntity::class,
        YogaExerciseEntity::class,
        ContentVersionEntity::class,
        WeightEntryEntity::class,
    ],
    version = 4,
    exportSchema = true,
    autoMigrations = [
        AutoMigration(from = 1, to = 2),
        AutoMigration(from = 2, to = 3),
        AutoMigration(from = 3, to = 4),
    ],
)
abstract class YogaDatabase : RoomDatabase() {
    abstract fun routineDao(): RoutineDao
    abstract fun sessionDao(): SessionDao
    abstract fun yogaCategoryDao(): YogaCategoryDao
    abstract fun yogaExerciseDao(): YogaExerciseDao
    abstract fun contentVersionDao(): ContentVersionDao
    abstract fun weightDao(): WeightDao
}
