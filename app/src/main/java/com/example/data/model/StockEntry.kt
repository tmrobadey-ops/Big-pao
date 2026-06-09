package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "stock_entries")
data class StockEntry(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val date: String, // format: "YYYY-MM-DD"
    val product: String, // "Pão de Forma", "Pão 300g", "Pão 500g", "Pão 1,200kg"
    val quantityWithdrawn: Int
)
