package com.example.dailyyoga.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.dailyyoga.domain.model.WeightEntry
import java.time.LocalDate

/** One row per day: the day is the primary key, so saving again replaces that day's weight. */
@Entity(tableName = "weight_entries")
data class WeightEntryEntity(
    @PrimaryKey val epochDay: Long,
    val weightKg: Double,
    val updatedAtMillis: Long,
)

fun WeightEntryEntity.asDomain() = WeightEntry(LocalDate.ofEpochDay(epochDay), weightKg)
