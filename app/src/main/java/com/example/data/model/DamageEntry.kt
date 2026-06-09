package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "damage_entries")
data class DamageEntry(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val clientId: Int,
    val date: String,
    val breadType: String,
    val quantity: Int,
    val reason: String, // "Validade", "Mofo", "Avariado de Fábrica"
    val notes: String = "",
    val photoBase64: String? = null
)
