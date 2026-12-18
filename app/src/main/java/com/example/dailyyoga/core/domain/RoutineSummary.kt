package com.example.dailyyoga.core.domain

import androidx.compose.runtime.Immutable
import com.example.dailyyoga.core.model.Exercise
import com.example.dailyyoga.core.model.Routine

@Immutable
data class RoutineSummary(
    val id: Long,
    val name: String,
    val exerciseCount: Int,
    val durationSeconds: Int,
)

fun Routine.summarize(exercisesById: Map<String, Exercise>): RoutineSummary {
    val exercises = exerciseIds.mapNotNull(exercisesById::get)
    return RoutineSummary(id, name, exercises.size, exercises.sumOf { it.durationSeconds })
}
