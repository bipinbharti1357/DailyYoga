package com.example.dailyyoga.core.model

import androidx.compose.runtime.Immutable
import java.time.Instant

@Immutable
data class Routine(
    val id: Long = 0,
    val name: String,
    val exerciseIds: List<String>,
    val createdAt: Instant,
)
