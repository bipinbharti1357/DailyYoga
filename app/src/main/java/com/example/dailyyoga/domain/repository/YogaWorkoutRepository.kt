package com.example.dailyyoga.domain.repository

import com.example.dailyyoga.domain.model.YogaCategory
import com.example.dailyyoga.domain.model.YogaExercise
import kotlinx.coroutines.flow.Flow

/** Read access to workout categories and their exercises. Room is the source of truth. */
interface YogaWorkoutRepository {
    fun observeCategories(): Flow<List<YogaCategory>>
    fun observeCategory(categoryId: Long): Flow<YogaCategory?>
    fun observeExercises(categoryId: Long): Flow<List<YogaExercise>>
    fun observeExercise(exerciseId: Long): Flow<YogaExercise?>
}
