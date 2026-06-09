package com.example.data.database

import androidx.room.*
import com.example.data.model.DamageEntry
import kotlinx.coroutines.flow.Flow

@Dao
interface DamageEntryDao {
    @Query("SELECT * FROM damage_entries ORDER BY date DESC, id DESC")
    fun getAllDamageEntries(): Flow<List<DamageEntry>>

    @Query("SELECT * FROM damage_entries WHERE clientId = :clientId ORDER BY date DESC, id DESC")
    fun getDamageEntriesByClient(clientId: Int): Flow<List<DamageEntry>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDamageEntry(entry: DamageEntry): Long

    @Delete
    suspend fun deleteDamageEntry(entry: DamageEntry)
}
