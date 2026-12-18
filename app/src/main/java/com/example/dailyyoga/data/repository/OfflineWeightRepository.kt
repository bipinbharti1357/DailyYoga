package com.example.dailyyoga.data.repository

import com.example.dailyyoga.data.local.dao.WeightDao
import com.example.dailyyoga.data.local.entity.WeightEntryEntity
import com.example.dailyyoga.data.local.entity.asDomain
import com.example.dailyyoga.domain.model.WeightEntry
import com.example.dailyyoga.domain.repository.WeightRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

class OfflineWeightRepository @Inject constructor(
    private val dao: WeightDao,
    private val clock: Clock,
) : WeightRepository {

    override fun observeEntries(): Flow<List<WeightEntry>> =
        dao.observeAll().map { rows -> rows.map { it.asDomain() } }

    override suspend fun save(entry: WeightEntry) =
        dao.upsert(WeightEntryEntity(entry.date.toEpochDay(), entry.weightKg, clock.millis()))

    override suspend fun delete(date: LocalDate) = dao.delete(date.toEpochDay())
}
