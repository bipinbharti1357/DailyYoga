package com.example.dailyyoga.domain.usecase

import com.example.dailyyoga.domain.model.CategoryExercises
import com.example.dailyyoga.domain.model.YogaCategory
import com.example.dailyyoga.domain.model.YogaExercise
import com.example.dailyyoga.domain.repository.YogaWorkoutRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject

/** All workout categories, in display order. */
class GetYogaCategoriesUseCase @Inject constructor(
    private val repository: YogaWorkoutRepository,
) {
    operator fun invoke(): Flow<List<YogaCategory>> = repository.observeCategories()
}

/** A category and its exercises; emits null when the category does not exist. */
class GetCategoryExercisesUseCase @Inject constructor(
    private val repository: YogaWorkoutRepository,
) {
    operator fun invoke(categoryId: Long): Flow<CategoryExercises?> =
        combine(repository.observeCategory(categoryId), repository.observeExercises(categoryId)) { category, exercises ->
            category?.let { CategoryExercises(it, exercises) }
        }
}

/** One exercise; emits null when it does not exist. */
class GetYogaExerciseUseCase @Inject constructor(
    private val repository: YogaWorkoutRepository,
) {
    operator fun invoke(exerciseId: Long): Flow<YogaExercise?> = repository.observeExercise(exerciseId)
}
