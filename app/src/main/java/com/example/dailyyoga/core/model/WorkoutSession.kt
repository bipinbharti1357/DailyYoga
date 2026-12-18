package com.example.dailyyoga.core.model

import androidx.compose.runtime.Immutable
import java.time.Instant

/** A completed (or partially completed) yoga practice, as stored in workout history. */
@Immutable
data class WorkoutSession(
    val id: Long = 0,
    val title: String,
    val startedAt: Instant,
    val durationSeconds: Int,
    val exerciseIds: List<String>,
    val calories: Int,
) {
    val durationMinutes: Int get() = (durationSeconds + 30) / 60
}
