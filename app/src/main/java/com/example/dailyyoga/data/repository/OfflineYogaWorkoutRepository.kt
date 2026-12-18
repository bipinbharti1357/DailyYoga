package com.example.dailyyoga.data.repository

import com.example.dailyyoga.data.local.dao.YogaCategoryDao
import com.example.dailyyoga.data.local.dao.YogaExerciseDao
import com.example.dailyyoga.data.local.database.YogaWorkoutSeeder
import com.example.dailyyoga.data.local.entity.asDomain
import com.example.dailyyoga.domain.model.YogaCategory
import com.example.dailyyoga.domain.model.YogaExercise
import com.example.dailyyoga.domain.repository.YogaWorkoutRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import javax.inject.Inject

/** Room-backed repository. Every read makes sure the built-in content has been seeded first. */
class OfflineYogaWorkoutRepository @Inject constructor(
    private val categoryDao: YogaCategoryDao,
    private val exerciseDao: YogaExerciseDao,
    private val seeder: YogaWorkoutSeeder,
) : YogaWorkoutRepository {

    override fun observeCategories(): Flow<List<YogaCategory>> =
        categoryDao.observeAllWithCount().seeded().map { rows -> rows.map { it.asDomain() } }

    override fun observeCategory(categoryId: Long): Flow<YogaCategory?> =
        categoryDao.observeWithCount(categoryId).seeded().map { it?.asDomain() }

    override fun observeExercises(categoryId: Long): Flow<List<YogaExercise>> =
        exerciseDao.observeByCategory(categoryId).seeded().map { rows -> rows.map { it.asDomain() } }

    override fun observeExercise(exerciseId: Long): Flow<YogaExercise?> =
        exerciseDao.observeById(exerciseId).seeded().map { it?.asDomain() }

    private fun <T> Flow<T>.seeded(): Flow<T> = onStart { seeder.ensureSeeded() }
}
