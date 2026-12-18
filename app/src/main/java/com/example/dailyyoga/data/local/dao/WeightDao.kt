package com.example.dailyyoga.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.example.dailyyoga.data.local.entity.WeightEntryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WeightDao {
    @Query("SELECT * FROM weight_entries ORDER BY epochDay DESC")
    fun observeAll(): Flow<List<WeightEntryEntity>>

    @Upsert
    suspend fun upsert(entry: WeightEntryEntity)

    @Query("DELETE FROM weight_entries WHERE epochDay = :epochDay")
    suspend fun delete(epochDay: Long)
}
