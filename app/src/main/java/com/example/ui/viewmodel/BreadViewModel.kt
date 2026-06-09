package com.example.ui.viewmodel

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.database.AppDatabase
import com.example.data.model.*
import com.example.data.repository.BreadRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

data class StockSummary(
    val id: Int,
    val date: String,
    val product: String,
    val quantityWithdrawn: Int,
    val quantitySold: Int,
    val balance: Int
)

data class DashboardStats(
    val totalWithdrawn: Int = 0,
    val totalCashSales: Double = 0.0,
    val totalBoletoSales: Double = 0.0,
    val totalInvoiced: Double = 0.0,
    val currentStockMap: Map<String, Int> = emptyMap(),
    val activeClientsCount: Int = 0,
    val delinquentClientsCount: Int = 0,
    val profitToday: Double = 0.0,
    val profitWeek: Double = 0.0,
    val profitMonth: Double = 0.0,
    val revenueToday: Double = 0.0,
    val revenueWeek: Double = 0.0,
    val revenueMonth: Double = 0.0
)

class BreadViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: BreadRepository

    init {
        val database = AppDatabase.getDatabase(application)
        repository = BreadRepository(
            userDao = database.userDao(),
            clientDao = database.clientDao(),
            stockDao = database.stockDao(),
            orderDao = database.orderDao(),
            boletoDao = database.boletoDao(),
            damageEntryDao = database.damageEntryDao()
        )
        // Ensure default authentication user is present on start
        viewModelScope.launch {
            repository.prepopulateDefaultUserIfNeeded()
        }
    }

    // Exposing cold flows from repository
    val clients: StateFlow<List<Client>> = repository.allClients
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val stockEntries: StateFlow<List<StockEntry>> = repository.allStockEntries
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val orders: StateFlow<List<Order>> = repository.allOrders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val boletos: StateFlow<List<Boleto>> = repository.allBoletos
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val damageEntries: StateFlow<List<DamageEntry>> = repository.allDamageEntries
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // State for local authentication
    var currentUser by mutableStateOf<User?>(null)
        private set

    var authError by mutableStateOf<String?>(null)

    // Current formatted date today: YYYY-MM-DD
    fun getTodayDateString(): String {
        val sdf = SimpleDateFormat("yyyy-MM-DD", Locale.US)
        // Wait, "yyyy-MM-dd" is lowercase dd for day of month. Let's fix pattern!
        val sdfCorrect = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        return sdfCorrect.format(Date())
    }

    // Combine stock and sales logs to compute stock summaries in real time
    val stockSummaries: StateFlow<List<StockSummary>> = combine(stockEntries, orders) { entries, ordersList ->
        entries.map { entry ->
            val sold = ordersList.filter { order ->
                order.date == entry.date && order.deliveryStatus != "Cancelada"
            }.sumOf { order ->
                when (entry.product) {
                    BreadPrices.PAO_FORMA -> order.paoDeFormaQty
                    BreadPrices.PAO_300G -> order.pao300gQty
                    BreadPrices.PAO_500G -> order.pao500gQty
                    BreadPrices.PAO_1200KG -> order.pao1200kgQty
                    else -> 0
                }
            }
            StockSummary(
                id = entry.id,
                date = entry.date,
                product = entry.product,
                quantityWithdrawn = entry.quantityWithdrawn,
                quantitySold = sold,
                balance = entry.quantityWithdrawn - sold
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Combine database streams to compute real-time dashboard statistics
    val dashboardStats: StateFlow<DashboardStats> = combine(clients, stockSummaries, orders, boletos) { clientsList, summariesList, ordersList, boletosList ->
        val activeClients = clientsList.filter { it.isActive }.size
        val delinquentClients = clientsList.filter { it.isDelinquent || boletosList.any { b -> b.clientId == it.id && b.status == "Atrasado" } }.size

        val totalWithdrawn = summariesList.sumOf { it.quantityWithdrawn }

        // Filter out cancelled deliveries for financial results
        val validOrders = ordersList.filter { it.deliveryStatus != "Cancelada" }

        val cashSales = validOrders.filter { it.paymentMode == "À Vista" }.sumOf { it.totalPrice }
        val boletoSales = validOrders.filter { it.paymentMode == "Boleto" }.sumOf { it.totalPrice }
        val totalInvoiced = cashSales + boletoSales

        // Stock grouped by product kind
        val stockMap = mutableMapOf(
            BreadPrices.PAO_FORMA to 0,
            BreadPrices.PAO_300G to 0,
            BreadPrices.PAO_500G to 0,
            BreadPrices.PAO_1200KG to 0
        )
        summariesList.forEach { summary ->
            val currentVal = stockMap[summary.product] ?: 0
            stockMap[summary.product] = currentVal + summary.balance
        }

        // Period sales
        val todayStr = getTodayDateString()
        val ordersToday = validOrders.filter { it.date == todayStr }
        val revenueToday = ordersToday.sumOf { it.totalPrice }

        val calendar = Calendar.getInstance()
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

        // Week aggregation (last 7 days including today)
        calendar.time = Date()
        calendar.add(Calendar.DAY_OF_YEAR, -7)
        val sevenDaysAgo = calendar.time
        val ordersWeek = validOrders.filter {
            try {
                val d = sdf.parse(it.date)
                d != null && d.after(sevenDaysAgo)
            } catch (e: Exception) { false }
        }
        val revenueWeek = ordersWeek.sumOf { it.totalPrice }

        // Month aggregation (current calendar month prefix "yyyy-MM")
        val currentMonthPrefix = todayStr.substring(0, 7) // "YYYY-MM"
        val ordersMonth = validOrders.filter { it.date.startsWith(currentMonthPrefix) }
        val revenueMonth = ordersMonth.sumOf { it.totalPrice }

        // Net profit calculation (assumes 45% estimated operational profit margin on product deliveries)
        val profitToday = revenueToday * 0.45
        val profitWeek = revenueWeek * 0.45
        val profitMonth = revenueMonth * 0.45

        DashboardStats(
            totalWithdrawn = totalWithdrawn,
            totalCashSales = cashSales,
            totalBoletoSales = boletoSales,
            totalInvoiced = totalInvoiced,
            currentStockMap = stockMap,
            activeClientsCount = activeClients,
            delinquentClientsCount = delinquentClients,
            profitToday = profitToday,
            profitWeek = profitWeek,
            profitMonth = profitMonth,
            revenueToday = revenueToday,
            revenueWeek = revenueWeek,
            revenueMonth = revenueMonth
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardStats())

    // Authentication Controller
    fun performLogin(usernameInput: String, passwordInput: String, onResponse: (Boolean) -> Unit) {
        viewModelScope.launch {
            val user = repository.login(usernameInput, passwordInput)
            if (user != null) {
                currentUser = user
                authError = null
                onResponse(true)
            } else {
                authError = "Usuário ou senha inválidos."
                onResponse(false)
            }
        }
    }

    fun performSignUp(usernameInput: String, passwordInput: String, nameInput: String, onResponse: (Boolean) -> Unit) {
        if (usernameInput.isBlank() || passwordInput.isBlank() || nameInput.isBlank()) {
            authError = "Preencha todos os campos para se cadastrar."
            onResponse(false)
            return
        }
        viewModelScope.launch {
            val existing = repository.login(usernameInput, passwordInput) // check
            if (existing != null) {
                authError = "Nome de usuário já cadastrado."
                onResponse(false)
            } else {
                repository.registerUser(User(username = usernameInput, password = passwordInput, name = nameInput))
                authError = null
                performLogin(usernameInput, passwordInput, onResponse)
            }
        }
    }

    fun logout() {
        currentUser = null
    }

    // CRUD - CLientes
    fun addClient(name: String, establishment: String, phone: String, address: String, neighborhood: String, city: String, document: String, paymentType: String, notes: String) {
        viewModelScope.launch {
            repository.insertClient(
                Client(
                    name = name,
                    establishmentName = establishment,
                    phone = phone,
                    address = address,
                    neighborhood = neighborhood,
                    city = city,
                    document = document,
                    paymentType = paymentType,
                    notes = notes
                )
            )
        }
    }

    fun updateClient(client: Client) {
        viewModelScope.launch {
            repository.updateClient(client)
        }
    }

    fun deleteClient(client: Client) {
        viewModelScope.launch {
            repository.deleteClient(client)
        }
    }

    fun toggleClientDelinquent(client: Client) {
        viewModelScope.launch {
            repository.updateClientDelinquency(client.id, !client.isDelinquent)
        }
    }

    // CRUD - Damage & Exchanges (Avarias e Trocas)
    fun addDamageEntry(clientId: Int, date: String, breadType: String, quantity: Int, reason: String, notes: String, photoBase64: String?) {
        viewModelScope.launch {
            repository.insertDamageEntry(
                DamageEntry(
                    clientId = clientId,
                    date = date,
                    breadType = breadType,
                    quantity = quantity,
                    reason = reason,
                    notes = notes,
                    photoBase64 = photoBase64
                )
            )
        }
    }

    fun deleteDamageEntry(entry: DamageEntry) {
        viewModelScope.launch {
            repository.deleteDamageEntry(entry)
        }
    }

    // CRUD - Estoque
    fun addStockEntry(date: String, product: String, quantity: Int) {
        viewModelScope.launch {
            repository.insertStockEntry(
                StockEntry(
                    date = date,
                    product = product,
                    quantityWithdrawn = quantity
                )
            )
        }
    }

    fun deleteStockEntry(id: Int) {
        viewModelScope.launch {
            repository.deleteStockEntryById(id)
        }
    }

    // CRUD - Pedidos
    fun addOrder(clientId: Int, clientName: String, establishment: String, date: String, paymentMode: String, paoFormaQty: Int, pao300Qty: Int, pao500Qty: Int, pao1200Qty: Int) {
        viewModelScope.launch {
            val totalQuantity = paoFormaQty + pao300Qty + pao500Qty + pao1200Qty
            
            // Calculate prices according to the pricing rule based on cash or boleto
            val isBoleto = paymentMode == "Boleto"
            val priceForma = paoFormaQty * BreadPrices.getPrice(BreadPrices.PAO_FORMA, isBoleto)
            val price300g = pao300Qty * BreadPrices.getPrice(BreadPrices.PAO_300G, isBoleto)
            val price500g = pao500Qty * BreadPrices.getPrice(BreadPrices.PAO_500G, isBoleto)
            val price1200g = pao1200Qty * BreadPrices.getPrice(BreadPrices.PAO_1200KG, isBoleto)
            
            val totalPrice = priceForma + price300g + price500g + price1200g

            val order = Order(
                clientId = clientId,
                clientName = clientName,
                establishmentName = establishment,
                date = date,
                paymentMode = paymentMode,
                paoDeFormaQty = paoFormaQty,
                pao300gQty = pao300Qty,
                pao500gQty = pao500Qty,
                pao1200kgQty = pao1200Qty,
                totalPrice = totalPrice,
                totalQuantity = totalQuantity,
                deliveryStatus = "Pendente",
                deliveryTime = "---"
            )
            repository.insertOrder(order)
        }
    }

    fun deleteOrder(order: Order) {
        viewModelScope.launch {
            repository.deleteOrder(order)
        }
    }

    // Delivery tracking
    fun updateDelivery(orderId: Int, status: String, time: String) {
        viewModelScope.launch {
            repository.updateDeliveryStatus(orderId, status, time)
        }
    }

    // Boleto billing controls
    fun payBoleto(boletoId: Int) {
        viewModelScope.launch {
            repository.updateBoletoStatus(boletoId, "Pago")
        }
    }

    fun toggleBoletoStatus(b: Boleto) {
        val nextStatus = if (b.status == "Pago") "Em aberto" else "Pago"
        viewModelScope.launch {
            repository.updateBoletoStatus(b.id, nextStatus)
        }
    }

    fun deleteBoleto(b: Boleto) {
        viewModelScope.launch {
            repository.deleteBoleto(b)
        }
    }
}
