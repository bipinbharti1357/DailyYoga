package com.example.dailyyoga.core.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.dailyyoga.core.model.Routine
import com.example.dailyyoga.core.model.WorkoutSession
import java.time.Instant

private const val ID_SEPARATOR = ","

private fun List<String>.joinIds(): String = joinToString(ID_SEPARATOR)
private fun String.splitIds(): List<String> = split(ID_SEPARATOR).filter { it.isNotBlank() }

@Entity(tableName = "routines")
data class RoutineEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val exerciseIds: String,
    val createdAt: Long,
)

@Entity(tableName = "sessions")
data class SessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val startedAt: Long,
    val durationSeconds: Int,
    val exerciseIds: String,
    val calories: Int,
)

fun RoutineEntity.asModel() = Routine(
    id = id,
    name = name,
    exerciseIds = exerciseIds.splitIds(),
    createdAt = Instant.ofEpochMilli(createdAt),
)

fun Routine.asEntity() = RoutineEntity(
    id = id,
    name = name,
    exerciseIds = exerciseIds.joinIds(),
    createdAt = createdAt.toEpochMilli(),
)

fun SessionEntity.asModel() = WorkoutSession(
    id = id,
    title = title,
    startedAt = Instant.ofEpochMilli(startedAt),
    durationSeconds = durationSeconds,
    exerciseIds = exerciseIds.splitIds(),
    calories = calories,
)

fun WorkoutSession.asEntity() = SessionEntity(
    id = id,
    title = title,
    startedAt = startedAt.toEpochMilli(),
    durationSeconds = durationSeconds,
    exerciseIds = exerciseIds.joinIds(),
    calories = calories,
)
