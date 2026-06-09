package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "clients")
data class Client(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val establishmentName: String,
    val phone: String,
    val address: String,
    val neighborhood: String,
    val city: String,
    val document: String,
    val paymentType: String, // "À Vista" or "Boleto"
    val notes: String = "",
    val isActive: Boolean = true,
    val isDelinquent: Boolean = false // Controle de inadimplentes
)
