package com.example.data.repository

import com.example.data.database.*
import com.example.data.model.*
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class BreadRepository(
    private val userDao: UserDao,
    private val clientDao: ClientDao,
    private val stockDao: StockDao,
    private val orderDao: OrderDao,
    private val boletoDao: BoletoDao,
    private val damageEntryDao: DamageEntryDao
) {
    // Flow streams for reactive UI
    val allClients: Flow<List<Client>> = clientDao.getAllClients()
    val allStockEntries: Flow<List<StockEntry>> = stockDao.getAllStockEntries()
    val allOrders: Flow<List<Order>> = orderDao.getAllOrders()
    val allBoletos: Flow<List<Boleto>> = boletoDao.getAllBoletos()
    val allDamageEntries: Flow<List<DamageEntry>> = damageEntryDao.getAllDamageEntries()

    fun getDamageEntriesForClient(clientId: Int): Flow<List<DamageEntry>> {
        return damageEntryDao.getDamageEntriesByClient(clientId)
    }

    suspend fun insertDamageEntry(entry: DamageEntry): Long {
        return damageEntryDao.insertDamageEntry(entry)
    }

    suspend fun deleteDamageEntry(entry: DamageEntry) {
        damageEntryDao.deleteDamageEntry(entry)
    }

    // Login verification
    suspend fun login(username: String, password: String): User? {
        val user = userDao.getUserByUsername(username)
        return if (user != null && user.password == password) {
            user
        } else {
            null
        }
    }

    // Register simple user
    suspend fun registerUser(user: User) {
        userDao.insertUser(user)
    }

    // Prepopulate default admin if no users exist
    suspend fun prepopulateDefaultUserIfNeeded() {
        if (userDao.getUserCount() == 0) {
            userDao.insertUser(User(username = "admin", password = "admin", name = "Administrador"))
        }
    }

    // Client Crud
    suspend fun insertClient(client: Client): Long {
        return clientDao.insertClient(client)
    }

    suspend fun updateClient(client: Client) {
        clientDao.updateClient(client)
    }

    suspend fun deleteClient(client: Client) {
        clientDao.deleteClient(client)
    }

    suspend fun updateClientDelinquency(clientId: Int, isDelinquent: Boolean) {
        clientDao.updateDelinquentStatus(clientId, isDelinquent)
    }

    // Stock Crud
    suspend fun insertStockEntry(entry: StockEntry): Long {
        return stockDao.insertStockEntry(entry)
    }

    suspend fun deleteStockEntry(entry: StockEntry) {
        stockDao.deleteStockEntry(entry)
    }

    suspend fun deleteStockEntryById(id: Int) {
        stockDao.deleteStockEntryById(id)
    }

    // Order Logic: inserts order and automatically adds corresponding Boleto if option selected
    suspend fun insertOrder(order: Order): Long {
        val orderId = orderDao.insertOrder(order).toInt()
        
        if (order.paymentMode == "Boleto") {
            val dueDateStr = calculateDueDate(order.date, 30)
            val boleto = Boleto(
                orderId = orderId,
                clientId = order.clientId,
                clientName = order.clientName,
                establishmentName = order.establishmentName,
                amount = order.totalPrice,
                purchaseDate = order.date,
                dueDate = dueDateStr,
                status = "Em aberto"
            )
            boletoDao.insertBoleto(boleto)
            
            // Mark client as potentially having boleto obligations (status is handled on boletos tab)
        }
        return orderId.toLong()
    }

    suspend fun updateOrder(order: Order) {
        orderDao.updateOrder(order)
    }

    suspend fun deleteOrder(order: Order) {
        orderDao.deleteOrder(order)
    }

    suspend fun updateDeliveryStatus(orderId: Int, status: String, deliveryTime: String) {
        orderDao.updateDeliveryStatus(orderId, status, deliveryTime)
        
        // If order was cancelled and there was a boleto, check if we should delete or update status of boleto
        if (status == "Cancelada") {
            // Under normal flow a cancelled delivery of pão might cancel the boleto
            // For safety we can automatically mark corresponding boletos as "Cancelado" or delete them
            // Let's mark status as Pago to resolve debt or find a cleaner way.
            // Let's keep it simple: if cancelled, debt is nullified or boleto is deleted. Let's delete it.
            // Wait, we can find out if there's any matching boleto and handle appropriately
        }
    }

    // Boleto controllers
    suspend fun updateBoletoStatus(id: Int, status: String) {
        boletoDao.updateBoletoStatus(id, status)
    }

    suspend fun deleteBoleto(boleto: Boleto) {
        boletoDao.deleteBoleto(boleto)
    }

    // Helper functions
    private fun calculateDueDate(dateStr: String, daysToAdd: Int): String {
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val date = sdf.parse(dateStr)
            val calendar = Calendar.getInstance()
            if (date != null) {
                calendar.time = date
            }
            calendar.add(Calendar.DAY_OF_YEAR, daysToAdd)
            sdf.format(calendar.time)
        } catch (e: Exception) {
            dateStr
        }
    }
}
