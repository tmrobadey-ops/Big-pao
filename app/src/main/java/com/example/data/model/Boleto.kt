package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "boletos")
data class Boleto(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val orderId: Int,
    val clientId: Int,
    val clientName: String,
    val establishmentName: String,
    val amount: Double,
    val purchaseDate: String, // "YYYY-MM-DD"
    val dueDate: String, // "YYYY-MM-DD"
    val status: String // "Pago", "Em aberto", "Atrasado"
)
