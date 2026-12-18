package com.example.dailyyoga.domain.model

import androidx.compose.runtime.Immutable

/** A group of exercises shown on the Yoga Categories screen, for example "Yoga with Stick". */
@Immutable
data class YogaCategory(
    val id: Long,
    val name: String,
    val description: String,
    val imageUrl: String,
    val exerciseCount: Int,
)

/** A category together with the exercises it contains, in display order. */
@Immutable
data class CategoryExercises(
    val category: YogaCategory,
    val exercises: List<YogaExercise>,
)
