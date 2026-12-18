package com.example.dailyyoga.domain.repository

import com.example.dailyyoga.domain.model.WeightEntry
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface WeightRepository {
    /** All entries, newest first. */
    fun observeEntries(): Flow<List<WeightEntry>>

    /** Adds the entry, or replaces the one already logged for the same day. */
    suspend fun save(entry: WeightEntry)

    suspend fun delete(date: LocalDate)
}
