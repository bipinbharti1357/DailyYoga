package com.example.dailyyoga.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.example.dailyyoga.data.local.entity.ContentVersionEntity
import com.example.dailyyoga.data.local.entity.YogaCategoryEntity
import com.example.dailyyoga.data.local.entity.YogaCategoryWithCount
import com.example.dailyyoga.data.local.entity.YogaExerciseEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface YogaCategoryDao {
    @Query(
        """
        SELECT c.*, COUNT(e.id) AS exerciseCount
        FROM yoga_categories c LEFT JOIN yoga_exercises e ON e.categoryId = c.id
        GROUP BY c.id ORDER BY c.id
        """,
    )
    fun observeAllWithCount(): Flow<List<YogaCategoryWithCount>>

    @Query(
        """
        SELECT c.*, COUNT(e.id) AS exerciseCount
        FROM yoga_categories c LEFT JOIN yoga_exercises e ON e.categoryId = c.id
        WHERE c.id = :categoryId GROUP BY c.id
        """,
    )
    fun observeWithCount(categoryId: Long): Flow<YogaCategoryWithCount?>

    @Query("SELECT COUNT(*) FROM yoga_categories")
    suspend fun count(): Int

    /** Insert-or-update by primary key: never duplicates, and never deletes (so exercises aren't cascaded). */
    @Upsert
    suspend fun upsertAll(categories: List<YogaCategoryEntity>)
}

@Dao
interface YogaExerciseDao {
    @Query("SELECT * FROM yoga_exercises WHERE categoryId = :categoryId ORDER BY sortOrder, id")
    fun observeByCategory(categoryId: Long): Flow<List<YogaExerciseEntity>>

    @Query("SELECT * FROM yoga_exercises WHERE id = :exerciseId")
    fun observeById(exerciseId: Long): Flow<YogaExerciseEntity?>

    @Query("SELECT COUNT(*) FROM yoga_exercises")
    suspend fun count(): Int

    @Upsert
    suspend fun upsertAll(exercises: List<YogaExerciseEntity>)
}

@Dao
interface ContentVersionDao {
    @Query("SELECT version FROM content_versions WHERE `key` = :key")
    suspend fun version(key: String): Int?

    @Upsert
    suspend fun setVersion(version: ContentVersionEntity)
}
