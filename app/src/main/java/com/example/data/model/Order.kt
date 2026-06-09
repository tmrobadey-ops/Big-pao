package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "orders")
data class Order(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val clientId: Int,
    val clientName: String,
    val establishmentName: String,
    val date: String, // format: "YYYY-MM-DD"
    val paymentMode: String, // "À Vista" or "Boleto"
    val paoDeFormaQty: Int = 0,
    val pao300gQty: Int = 0,
    val pao500gQty: Int = 0,
    val pao1200kgQty: Int = 0,
    val totalPrice: Double = 0.0,
    val totalQuantity: Int = 0,
    val deliveryStatus: String = "Pendente", // "Entregue", "Pendente", "Cancelada"
    val deliveryTime: String = "---" // e.g. "10:30"
)
