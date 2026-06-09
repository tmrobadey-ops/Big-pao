package com.example.data.database

import androidx.room.*
import com.example.data.model.StockEntry
import kotlinx.coroutines.flow.Flow

@Dao
interface StockDao {
    @Query("SELECT * FROM stock_entries ORDER BY date DESC, product ASC")
    fun getAllStockEntries(): Flow<List<StockEntry>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStockEntry(entry: StockEntry): Long

    @Delete
    suspend fun deleteStockEntry(entry: StockEntry)

    @Query("DELETE FROM stock_entries WHERE id = :id")
    suspend fun deleteStockEntryById(id: Int)
}
