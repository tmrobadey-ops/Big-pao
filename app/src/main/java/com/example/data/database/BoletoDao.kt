package com.example.data.database

import androidx.room.*
import com.example.data.model.Boleto
import kotlinx.coroutines.flow.Flow

@Dao
interface BoletoDao {
    @Query("SELECT * FROM boletos ORDER BY dueDate ASC")
    fun getAllBoletos(): Flow<List<Boleto>>

    @Query("SELECT * FROM boletos WHERE id = :id")
    fun getBoletoById(id: Int): Flow<Boleto?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBoleto(boleto: Boleto): Long

    @Update
    suspend fun updateBoleto(boleto: Boleto)

    @Delete
    suspend fun deleteBoleto(boleto: Boleto)

    @Query("UPDATE boletos SET status = :status WHERE id = :id")
    suspend fun updateBoletoStatus(id: Int, status: String)

    @Query("UPDATE boletos SET status = :status WHERE orderId = :orderId")
    suspend fun updateBoletoStatusByOrderId(orderId: Int, status: String)
}
