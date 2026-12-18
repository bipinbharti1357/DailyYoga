package com.example.dailyyoga.data.local.database

import androidx.room.withTransaction
import com.example.dailyyoga.core.data.local.YogaDatabase
import com.example.dailyyoga.data.local.entity.ContentVersionEntity
import com.example.dailyyoga.data.local.entity.YogaCategoryEntity
import com.example.dailyyoga.data.local.entity.YogaExerciseEntity
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Writes the built-in categories and exercises into Room.
 *
 * - Each content version is applied exactly once: the stored version in `content_versions` is
 *   checked and updated in the same transaction as the rows, so a crash can't leave half the content.
 * - Rows are upserted by fixed primary key, so they are never duplicated. When [contentVersion]
 *   increases (for example new photos or a new category), existing installs receive the changes.
 * - Within a process it only touches the database once, guarded by a mutex.
 */
@Singleton
class YogaWorkoutSeeder internal constructor(
    private val database: YogaDatabase,
    private val categories: List<YogaCategoryEntity>,
    private val exercises: List<YogaExerciseEntity>,
    private val contentVersion: Int,
) {
    @Inject constructor(database: YogaDatabase) : this(
        database,
        YogaWorkoutSeedData.categories,
        YogaWorkoutSeedData.exercises,
        YogaWorkoutSeedData.CONTENT_VERSION,
    )

    private val mutex = Mutex()

    @Volatile
    private var seeded = false

    suspend fun ensureSeeded() {
        if (seeded) return
        mutex.withLock {
            if (seeded) return
            database.withTransaction {
                val versions = database.contentVersionDao()
                val stored = versions.version(CONTENT_KEY) ?: 0
                if (stored < contentVersion) {
                    database.yogaCategoryDao().upsertAll(categories)
                    database.yogaExerciseDao().upsertAll(exercises)
                    versions.setVersion(ContentVersionEntity(CONTENT_KEY, contentVersion))
                }
            }
            seeded = true
        }
    }

    companion object {
        const val CONTENT_KEY = "yoga_workouts"
    }
}
