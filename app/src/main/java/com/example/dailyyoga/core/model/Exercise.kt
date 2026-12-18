package com.example.dailyyoga.core.model

import androidx.compose.runtime.Immutable

enum class ExerciseCategory {
    STANDING, SEATED, BALANCE, BACKBEND, FORWARD_BEND, TWIST, INVERSION, RELAXATION, BREATHING,

    /** An exercise from the workout categories (stick, cardio, push-ups) played in a session. */
    WORKOUT,
    ;

    companion object {
        /** Categories of the built-in yoga pose library, used for its filter chips. */
        val poseCategories: List<ExerciseCategory> = entries.filter { it != WORKOUT }
    }
}

enum class Difficulty { BEGINNER, INTERMEDIATE, ADVANCED }

@Immutable
data class Exercise(
    val id: String,
    val name: String,
    val sanskritName: String,
    val category: ExerciseCategory,
    val difficulty: Difficulty,
    val durationSeconds: Int,
    val caloriesPerMinute: Double,
    val description: String,
    val steps: List<String>,
    val benefits: List<String>,
)
