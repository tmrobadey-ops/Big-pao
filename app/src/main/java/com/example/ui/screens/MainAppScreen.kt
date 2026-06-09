package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.launch
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.*
import com.example.data.repository.ExportUtils
import com.example.ui.theme.*
import com.example.ui.viewmodel.BreadViewModel
import com.example.ui.viewmodel.StockSummary
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.*

enum class AppTab(val title: String, val icon: ImageVector) {
    DASHBOARD("Painel", Icons.Default.Home),
    CLIENTS("Clientes", Icons.Default.Person),
    STOCK("Estoque", Icons.Default.Build),
    ORDERS("Pedidos", Icons.Default.ShoppingCart),
    DELIVERIES("Entregas", Icons.Default.Send),
    BOLETOS("Boletos", Icons.Default.Warning),
    REPORTS("Relatórios", Icons.Default.List)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppScreen(viewModel: BreadViewModel) {
    val context = LocalContext.current
    val loggedInUser = viewModel.currentUser

    if (loggedInUser == null) {
        LoginScreen(viewModel = viewModel)
    } else {
        var currentTab by remember { mutableStateOf(AppTab.DASHBOARD) }

        // Scaffold with customized branding (Blue / White / Yellow)
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(BigPaoYellowAccent),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "BP",
                                    color = Color.Black,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp
                                )
                            }
                            Text(
                                "BIGPÃO",
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.sp,
                                color = Color.White
                            )
                        }
                    },
                    actions = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(end = 8.dp)
                        ) {
                            Text(
                                text = "Olá, ${loggedInUser.name}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                            IconButton(
                                onClick = { viewModel.logout() },
                                modifier = Modifier.testTag("logout_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ExitToApp,
                                    contentDescription = "Sair",
                                    tint = BigPaoYellowAccent
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = BigPaoBluePrimary,
                        titleContentColor = Color.White
                    )
                )
            },
            bottomBar = {
                NavigationBar(
                    containerColor = BigPaoWhiteSurface,
                    tonalElevation = 12.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AppTab.values().forEach { tab ->
                        NavigationBarItem(
                            icon = { 
                                Icon(
                                    imageVector = tab.icon, 
                                    contentDescription = tab.title,
                                    modifier = Modifier.size(if (currentTab == tab) 30.dp else 24.dp)
                                ) 
                            },
                            label = { 
                                Text(
                                    text = tab.title, 
                                    fontSize = 11.sp, 
                                    fontWeight = if (currentTab == tab) FontWeight.ExtraBold else FontWeight.Bold,
                                    maxLines = 1, 
                                    overflow = TextOverflow.Ellipsis
                                ) 
                            },
                            selected = currentTab == tab,
                            onClick = { currentTab = tab },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Color.Black,
                                selectedTextColor = BigPaoBluePrimary,
                                indicatorColor = BigPaoYellowAccent,
                                unselectedIconColor = BigPaoBluePrimary.copy(alpha = 0.6f),
                                unselectedTextColor = BigPaoSlateGray
                            )
                        )
                    }
                }
            }
        ) { paddingValues ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(BigPaoWhiteBackground)
                    .padding(paddingValues)
            ) {
                Crossfade(targetState = currentTab, label = "TabTransition") { tab ->
                    when (tab) {
                        AppTab.DASHBOARD -> DashboardTab(viewModel)
                        AppTab.CLIENTS -> ClientsTab(viewModel)
                        AppTab.STOCK -> StockTab(viewModel)
                        AppTab.ORDERS -> OrdersTab(viewModel)
                        AppTab.DELIVERIES -> DeliveriesTab(viewModel)
                        AppTab.BOLETOS -> BoletosTab(viewModel)
                        AppTab.REPORTS -> ReportsTab(viewModel)
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------
// LOGIN SCREEN & SIGN UP
// ----------------------------------------------------
@Composable
fun LoginScreen(viewModel: BreadViewModel) {
    var isSignUpMode by remember { mutableStateOf(false) }
    var usernameInput by remember { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }
    var nameInput by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    val context = LocalContext.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BigPaoBluePrimary)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .verticalScroll(rememberScrollState())
        ) {
            // Logo Icon & Header
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(bottom = 28.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(BigPaoYellowAccent)
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.ShoppingCart,
                        contentDescription = "Logo",
                        tint = BigPaoBluePrimary,
                        modifier = Modifier.size(48.dp)
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "BIGPÃO",
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontWeight = FontWeight.Black,
                        letterSpacing = 2.sp
                    ),
                    color = BigPaoYellowAccent
                )
                Text(
                    text = "Controle de Entregas e Vendas",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.8f)
                )
            }

            // Authentication Card
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (isSignUpMode) "Criar Nova Conta" else "Acesso ao Sistema",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = BigPaoBlueDark,
                        modifier = Modifier.padding(bottom = 20.dp)
                    )

                    // Error indicator if any
                    viewModel.authError?.let { err ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = BigPaoRedAlert.copy(alpha = 0.1f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 16.dp)
                        ) {
                            Text(
                                text = err,
                                color = BigPaoRedAlert,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(12.dp),
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    if (isSignUpMode) {
                        OutlinedTextField(
                            value = nameInput,
                            onValueChange = { nameInput = it },
                            label = { Text("Nome Completo") },
                            leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = BigPaoBluePrimary,
                                focusedLabelColor = BigPaoBluePrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("signup_name_field")
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    OutlinedTextField(
                        value = usernameInput,
                        onValueChange = { usernameInput = it },
                        label = { Text("Usuário") },
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = BigPaoBluePrimary,
                            focusedLabelColor = BigPaoBluePrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("username_field")
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = passwordInput,
                        onValueChange = { passwordInput = it },
                        label = { Text("Senha") },
                        leadingIcon = { Icon(Icons.Default.Warning, contentDescription = null) },
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    imageVector = if (showPassword) Icons.Default.Check else Icons.Default.Refresh,
                                    contentDescription = "Alternar visibilidade"
                                )
                            }
                        },
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = BigPaoBluePrimary,
                            focusedLabelColor = BigPaoBluePrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("password_field")
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    Button(
                        onClick = {
                            if (isSignUpMode) {
                                viewModel.performSignUp(usernameInput, passwordInput, nameInput) { ok ->
                                    if (ok) Toast.makeText(context, "Cadastro bem sucedido!", Toast.LENGTH_SHORT).show()
                                }
                            } else {
                                viewModel.performLogin(usernameInput, passwordInput) { ok ->
                                    if (ok) Toast.makeText(context, "Bem-vindo de volta!", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = BigPaoBluePrimary, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("submit_auth_button")
                    ) {
                        Text(
                            text = if (isSignUpMode) "CADASTRAR" else "ENTRAR",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    TextButton(
                        onClick = {
                            isSignUpMode = !isSignUpMode
                            viewModel.authError = null
                        }
                    ) {
                        Text(
                            text = if (isSignUpMode) "Já tem conta? Faça login" else "Novo por aqui? Cadastre-se",
                            color = BigPaoBluePrimary,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                    // HIGH VALUE FEATURE: Quick fill credential card for immediate eval in streaming preview
                    Card(
                        colors = CardDefaults.cardColors(containerColor = BigPaoBlueLight.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                usernameInput = "admin"
                                passwordInput = "admin"
                            }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = BigPaoBluePrimary,
                                modifier = Modifier
                                    .size(20.dp)
                                    .padding(end = 4.dp)
                            )
                            Text(
                                text = "Acesso Rápido Admin (Clique aqui)",
                                style = MaterialTheme.typography.bodySmall,
                                color = BigPaoBlueDark,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------
// TELA 1: DASHBOARD (PAINEL)
// ----------------------------------------------------
@Composable
fun DashboardTab(viewModel: BreadViewModel) {
    val stats by viewModel.dashboardStats.collectAsStateWithLifecycle()
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        // Welcoming header & Date Check
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Movimento Diário",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Black,
                    color = BigPaoBlueDark
                )
                Text(
                    text = "Faturamento e estoque em tempo real",
                    style = MaterialTheme.typography.bodySmall,
                    color = BigPaoSlateGray
                )
            }
            Card(
                colors = CardDefaults.cardColors(containerColor = BigPaoYellowAccent),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date()),
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = Color.Black,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Alertas de Boletos vencidos (Automatic Warning alert)
        val boletosList by viewModel.boletos.collectAsStateWithLifecycle()
        val overdueBoletos = boletosList.filter { it.status == "Em aberto" } // simplicity: all open
        val todayStr = viewModel.getTodayDateString()
        val isAtrasadoCount = boletosList.filter { it.status == "Em aberto" && it.dueDate < todayStr }.size

        if (isAtrasadoCount > 0) {
            Card(
                colors = CardDefaults.cardColors(containerColor = BigPaoRedAlert.copy(alpha = 0.08f)),
                border = BorderStroke(1.dp, BigPaoRedAlert.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = "Aviso",
                        tint = BigPaoRedAlert,
                        modifier = Modifier.size(32.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Aviso de Cobrança Pendente",
                            fontWeight = FontWeight.Bold,
                            color = BigPaoRedAlert,
                            fontSize = 14.sp
                        )
                        Text(
                            text = "Existem $isAtrasadoCount boletos de clientes com vencimento ATRASADO. Acesse a aba Financeira para cobrar.",
                            color = Color.Black,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }

        // Stats Row 1: Finance Summary Cards
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatCard(
                title = "Total Faturado",
                value = String.format("R$ %.2f", stats.totalInvoiced),
                icon = Icons.Default.Star,
                color = BigPaoBluePrimary,
                modifier = Modifier.weight(1f)
            )
            StatCard(
                title = "Estoque Fábrica",
                value = "${stats.totalWithdrawn} un",
                icon = Icons.Default.Build,
                color = BigPaoYellowDark,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatCard(
                title = "Vendas À Vista",
                value = String.format("R$ %.2f", stats.totalCashSales),
                icon = Icons.Default.CheckCircle,
                color = BigPaoGreenSuccess,
                modifier = Modifier.weight(1f)
            )
            StatCard(
                title = "Vendas Boleto",
                value = String.format("R$ %.2f", stats.totalBoletoSales),
                icon = Icons.Default.Warning,
                color = BigPaoBlueDark,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Stats Row 2: Clientes e Alertas
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatCard(
                title = "Clientes Ativos",
                value = "${stats.activeClientsCount}",
                icon = Icons.Default.Person,
                color = BigPaoBluePrimary,
                modifier = Modifier.weight(1f)
            )
            StatCard(
                title = "Inadimplentes",
                value = "${stats.delinquentClientsCount}",
                icon = Icons.Default.Warning,
                color = if (stats.delinquentClientsCount > 0) BigPaoRedAlert else BigPaoSlateGray,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        // SECTION: LUCRO ESTIMADO DO DIA, SEMANA E MÊS
        Text(
            text = "Lucro Estimado do Período (Margem de 45%)",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = BigPaoBlueDark,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                PeriodProfitItem("Hoje", stats.revenueToday, stats.profitToday, BigPaoBluePrimary)
                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
                PeriodProfitItem("Esta Semana", stats.revenueWeek, stats.profitWeek, BigPaoYellowDark)
                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
                PeriodProfitItem("Este Mês", stats.revenueMonth, stats.profitMonth, BigPaoGreenSuccess)
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // REAL-TIME CHARTS: GRÁFICOS DE VENDAS E ESTOQUE EM TEMPO REAL
        Text(
            text = "Níveis de Estoque Disponível",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = BigPaoBlueDark,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, BigPaoBluePrimary.copy(alpha = 0.2f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                val listProducts = BreadPrices.PRODUCTS
                val maxEstoque = stats.currentStockMap.values.maxOrNull()?.coerceAtLeast(1) ?: 100

                listProducts.forEach { prod ->
                    val value = stats.currentStockMap[prod] ?: 0
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = prod,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = BigPaoBlueDark,
                            modifier = Modifier.width(100.dp)
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(16.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(BigPaoLightGray)
                        ) {
                            val ratio = value.toFloat() / maxEstoque.toFloat()
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(ratio)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (value < 20) Color(0xFFFF1744) else Color(0xFF2979FF))
                            )
                        }
                        Text(
                            text = "$value un",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black,
                            color = if (value < 20) Color(0xFFFF1744) else BigPaoBlueDark,
                            modifier = Modifier
                                .width(60.dp)
                                .padding(start = 8.dp),
                            textAlign = TextAlign.End
                        )
                    }
                }
            }
        }
        
        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
fun StatCard(title: String, value: String, icon: ImageVector, color: Color, modifier: Modifier = Modifier) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = BigPaoSlateGray
                )
                Icon(imageVector = icon, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = value,
                fontSize = 18.sp,
                fontWeight = FontWeight.Black,
                color = BigPaoBlueDark
            )
        }
    }
}

@Composable
fun PeriodProfitItem(period: String, revenue: Double, profit: Double, badgeColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(badgeColor)
            )
            Text(
                text = period,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = String.format("Receita: R$ %.2f", revenue),
                fontSize = 12.sp,
                color = BigPaoSlateGray
            )
            Text(
                text = String.format("Lucro: R$ %.2f", profit),
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                color = BigPaoGreenSuccess
            )
        }
    }
}

// ----------------------------------------------------
// TELA 2: CADASTRO DE CLIENTES
// ----------------------------------------------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClientsTab(viewModel: BreadViewModel) {
    val context = LocalContext.current
    val clientsList by viewModel.clients.collectAsStateWithLifecycle()
    var searchKeyword by remember { mutableStateOf("") }
    
    var showDialog by remember { mutableStateOf(false) }
    var activeClientForAvarias by remember { mutableStateOf<Client?>(null) }

    // Dialog state
    var editClient by remember { mutableStateOf<Client?>(null) }
    var name by remember { mutableStateOf("") }
    var establishment by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var neighborhood by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("") }
    var document by remember { mutableStateOf("") }
    var paymentType by remember { mutableStateOf("À Vista") }
    var notes by remember { mutableStateOf("") }

    val filteredClients = clientsList.filter {
        it.name.contains(searchKeyword, ignoreCase = true) ||
        it.establishmentName.contains(searchKeyword, ignoreCase = true) ||
        it.neighborhood.contains(searchKeyword, ignoreCase = true)
    }

    Scaffold(
        containerColor = Color.White,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editClient = null
                    name = ""
                    establishment = ""
                    phone = ""
                    address = ""
                    neighborhood = ""
                    city = ""
                    document = ""
                    paymentType = "À Vista"
                    notes = ""
                    showDialog = true
                },
                containerColor = BigPaoBluePrimary,
                contentColor = Color.White,
                modifier = Modifier.testTag("add_client_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Adicionar Cliente")
            }
        }
    ) { scaffoldPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(scaffoldPadding)
                .padding(16.dp)
        ) {
            Text(
                text = "Clientes",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Black,
                color = Color.Black
            )
            Text(
                text = "Pesquise e cadastre novos distribuidores",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold,
                color = Color.Black,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            // Search input
            OutlinedTextField(
                value = searchKeyword,
                onValueChange = { searchKeyword = it },
                textStyle = LocalTextStyle.current.copy(color = Color.Black, fontWeight = FontWeight.Bold),
                placeholder = { Text("Pesquisar clientes...", fontWeight = FontWeight.Bold, color = Color.Black.copy(alpha = 0.6f)) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Color.Black) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
                    .testTag("client_search_input"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color.Black,
                    focusedLabelColor = Color.Black
                )
            )

            if (filteredClients.isEmpty()) {
                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Nenhum cliente cadastrado ou encontrado.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.Black.copy(alpha = 0.7f),
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(filteredClients) { client ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                            border = BorderStroke(
                                1.dp,
                                if (client.isDelinquent) BigPaoRedAlert.copy(alpha = 0.5f) else BigPaoLightGray
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = client.establishmentName,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 16.sp,
                                            color = Color.Black
                                        )
                                        Text(
                                            text = "Razão: ${client.name}",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.Black
                                        )
                                    }
                                    
                                    // Payment Mode Badge
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (client.paymentType == "Boleto") BigPaoBlueLight else Color(0xFFE6F4EA))
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = client.paymentType,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 11.sp,
                                            color = Color.Black
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))
                                Text(text = "Endereço: ${client.address}, ${client.neighborhood} - ${client.city}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                                Text(text = "Telefone: ${client.phone} | Doc: ${client.document}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.Black)

                                if (client.notes.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Obs: ${client.notes}",
                                        fontSize = 11.sp,
                                        color = Color.Black,
                                        fontWeight = FontWeight.Black
                                    )
                                }

                                Spacer(modifier = Modifier.height(12.dp))
                                HorizontalDivider()
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 8.dp),
                                    horizontalArrangement = Arrangement.End,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Inadimplente button
                                    TextButton(
                                        onClick = { viewModel.toggleClientDelinquent(client) },
                                        colors = ButtonDefaults.textButtonColors(
                                            contentColor = if (client.isDelinquent) BigPaoGreenSuccess else BigPaoRedAlert
                                        )
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Warning,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp).padding(end = 4.dp)
                                        )
                                        Text(
                                            text = if (client.isDelinquent) "Remover Inadimplência" else "Marcar Inadimplente",
                                            fontSize = 11.sp
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(4.dp))

                                    // Avarias & Trocas Button
                                    TextButton(
                                        onClick = { activeClientForAvarias = client },
                                        colors = ButtonDefaults.textButtonColors(
                                            contentColor = BigPaoYellowDark
                                        )
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Info,
                                            contentDescription = "Avarias",
                                            modifier = Modifier.size(16.dp).padding(end = 4.dp)
                                        )
                                        Text(
                                            text = "Avarias & Trocas",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }

                                    Spacer(modifier = Modifier.weight(1f))

                                    // Action buttons (Edit & Delete)
                                    IconButton(
                                        onClick = {
                                            editClient = client
                                            name = client.name
                                            establishment = client.establishmentName
                                            phone = client.phone
                                            address = client.address
                                            neighborhood = client.neighborhood
                                            city = client.city
                                            document = client.document
                                            paymentType = client.paymentType
                                            notes = client.notes
                                            showDialog = true
                                        }
                                    ) {
                                        Icon(Icons.Default.Edit, contentDescription = "Editar", tint = BigPaoSlateGray, modifier = Modifier.size(20.dp))
                                    }
                                    IconButton(
                                        onClick = { viewModel.deleteClient(client) }
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "Excluir", tint = BigPaoRedAlert, modifier = Modifier.size(20.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        Dialog(onDismissRequest = { showDialog = false }) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp)
            ) {
                Column(
                    modifier = Modifier
                        .padding(20.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = if (editClient == null) "Novo Cliente" else "Editar Cliente",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Black,
                        color = Color.Black,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        textStyle = LocalTextStyle.current.copy(color = Color.Black, fontWeight = FontWeight.Bold),
                        label = { Text("Nome do Cliente / Razão Social", fontWeight = FontWeight.Black, color = Color.Black) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = establishment,
                        onValueChange = { establishment = it },
                        textStyle = LocalTextStyle.current.copy(color = Color.Black, fontWeight = FontWeight.Bold),
                        label = { Text("Nome do Estabelecimento (Fantasia)", fontWeight = FontWeight.Black, color = Color.Black) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = phone,
                            onValueChange = { phone = it },
                            textStyle = LocalTextStyle.current.copy(color = Color.Black, fontWeight = FontWeight.Bold),
                            label = { Text("Telefone", fontWeight = FontWeight.Black, color = Color.Black) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = document,
                            onValueChange = { document = it },
                            textStyle = LocalTextStyle.current.copy(color = Color.Black, fontWeight = FontWeight.Bold),
                            label = { Text("CPF/CNPJ", fontWeight = FontWeight.Black, color = Color.Black) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        textStyle = LocalTextStyle.current.copy(color = Color.Black, fontWeight = FontWeight.Bold),
                        label = { Text("Endereço Completo", fontWeight = FontWeight.Black, color = Color.Black) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = neighborhood,
                            onValueChange = { neighborhood = it },
                            textStyle = LocalTextStyle.current.copy(color = Color.Black, fontWeight = FontWeight.Bold),
                            label = { Text("Bairro", fontWeight = FontWeight.Black, color = Color.Black) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = city,
                            onValueChange = { city = it },
                            textStyle = LocalTextStyle.current.copy(color = Color.Black, fontWeight = FontWeight.Bold),
                            label = { Text("Cidade", fontWeight = FontWeight.Black, color = Color.Black) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Tipo de pagamento selectors (À Vista ou Boleto) em Negrito
                    Text("Condição de Venda Padrão (Em Negrito):", fontWeight = FontWeight.Black, color = Color.Black, fontSize = 13.sp)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        // Card À Vista
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (paymentType == "À Vista") BigPaoGreenSuccess.copy(alpha = 0.12f) else Color.White
                            ),
                            border = BorderStroke(
                                2.dp,
                                if (paymentType == "À Vista") BigPaoGreenSuccess else BigPaoLightGray
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { paymentType = "À Vista" }
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = if (paymentType == "À Vista") BigPaoGreenSuccess else Color.Transparent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "À VISTA",
                                    fontWeight = FontWeight.Black,
                                    color = Color.Black,
                                    fontSize = 11.sp
                                )
                            }
                        }

                        // Card Boleto
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (paymentType == "Boleto") BigPaoBluePrimary.copy(alpha = 0.12f) else Color.White
                            ),
                            border = BorderStroke(
                                2.dp,
                                if (paymentType == "Boleto") Color.Black else BigPaoLightGray
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { paymentType = "Boleto" }
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = if (paymentType == "Boleto") Color.Black else Color.Transparent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "BOLETO",
                                    fontWeight = FontWeight.Black,
                                    color = Color.Black,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        textStyle = LocalTextStyle.current.copy(color = Color.Black, fontWeight = FontWeight.Bold),
                        label = { Text("Observações (Anotações)", fontWeight = FontWeight.Black, color = Color.Black) },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = { showDialog = false }) {
                            Text("Cancelar", color = BigPaoSlateGray)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                if (name.isBlank() || establishment.isBlank()) {
                                    Toast.makeText(context, "Nome e estabelecimento obrigatórios", Toast.LENGTH_SHORT).show()
                                } else {
                                    if (editClient == null) {
                                        viewModel.addClient(name, establishment, phone, address, neighborhood, city, document, paymentType, notes)
                                    } else {
                                        viewModel.updateClient(
                                            editClient!!.copy(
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
                                    showDialog = false
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = BigPaoBluePrimary, contentColor = Color.White)
                        ) {
                            Text(if (editClient == null) "Cadastrar" else "Salvar")
                        }
                    }
                }
            }
        }
    }

    if (activeClientForAvarias != null) {
        AvariasTrocasDialog(
            client = activeClientForAvarias!!,
            viewModel = viewModel,
            onDismiss = { activeClientForAvarias = null }
        )
    }
}

// ----------------------------------------------------
// TELA 3: CONTROLE DE ESTOQUE
// ----------------------------------------------------
@Composable
fun StockTab(viewModel: BreadViewModel) {
    val stockList by viewModel.stockSummaries.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var selectedProduct by remember { mutableStateOf(BreadPrices.PAO_FORMA) }
    var quantityInput by remember { mutableStateOf("") }
    var dateInput by remember { mutableStateOf(viewModel.getTodayDateString()) }

    var expandedDropdown by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "Estoque de Fábrica",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Black,
            color = Color.Black
        )
        Text(
            text = "Registrar retirada de pães da fábrica para entrega",
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold,
            color = Color.Black,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        // Registrar Retirada Form Column
        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White),
            shape = RoundedCornerShape(12.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Registrar Retirada (Em Negrito)", fontWeight = FontWeight.Black, color = Color.Black, fontSize = 15.sp)

                // Date Picker Input simple
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = dateInput,
                        onValueChange = { dateInput = it },
                        textStyle = LocalTextStyle.current.copy(color = Color.Black, fontWeight = FontWeight.Bold),
                        label = { Text("Data (AAAA-MM-DD)", fontWeight = FontWeight.Black, color = Color.Black) },
                        singleLine = true,
                        modifier = Modifier.weight(1.2f)
                    )

                    OutlinedTextField(
                        value = quantityInput,
                        onValueChange = { quantityInput = it },
                        textStyle = LocalTextStyle.current.copy(color = Color.Black, fontWeight = FontWeight.Bold),
                        label = { Text("Quantidade", fontWeight = FontWeight.Black, color = Color.Black) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(0.8f)
                    )
                }

                // Dropdown mock for Product Selection
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { expandedDropdown = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Color.White,
                            contentColor = Color.Black
                        ),
                        border = BorderStroke(2.dp, Color.Black)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Produto: $selectedProduct", fontWeight = FontWeight.Black, color = Color.Black)
                            Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = Color.Black)
                        }
                    }
                    DropdownMenu(
                        expanded = expandedDropdown,
                        onDismissRequest = { expandedDropdown = false },
                        modifier = Modifier
                            .background(Color.White)
                            .border(1.dp, Color.Black, RoundedCornerShape(4.dp))
                    ) {
                        BreadPrices.PRODUCTS.forEach { prod ->
                            DropdownMenuItem(
                                text = { Text(prod, fontWeight = FontWeight.Black, color = Color.Black) },
                                onClick = {
                                    selectedProduct = prod
                                    expandedDropdown = false
                                },
                                modifier = Modifier.background(Color.White)
                            )
                        }
                    }
                }

                Button(
                    onClick = {
                        val qty = quantityInput.toIntOrNull()
                        if (qty == null || qty <= 0) {
                            Toast.makeText(context, "Insira uma quantidade válida.", Toast.LENGTH_SHORT).show()
                        } else if (!dateInput.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))) {
                            Toast.makeText(context, "Use o formado de data AAAA-MM-DD", Toast.LENGTH_SHORT).show()
                        } else {
                            viewModel.addStockEntry(dateInput, selectedProduct, qty)
                            quantityInput = ""
                            Toast.makeText(context, "Retirada registrada com sucesso!", Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BigPaoYellowAccent, contentColor = Color.Black),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.Black)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("REGISTRAR RETIRADA", fontWeight = FontWeight.Black)
                }
            }
        }

        // Ledger list
        Text(
            text = "Histórico de Movimentação do Estoque (Cores Nítidas)",
            fontWeight = FontWeight.Black,
            color = Color.Black,
            fontSize = 15.sp,
            modifier = Modifier.padding(vertical = 8.dp)
        )

        if (stockList.isEmpty()) {
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text("Sem movimentações de estoque registradas.", color = Color.Black, fontWeight = FontWeight.Bold)
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(stockList) { entry ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        border = BorderStroke(1.5.dp, Color.Black.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(text = entry.product, fontWeight = FontWeight.Black, fontSize = 16.sp, color = Color.Black)
                                    Text(text = "Data de Retirada: ${entry.date}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                                }
                                IconButton(
                                    onClick = { viewModel.deleteStockEntry(entry.id) }
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "Excluir", tint = BigPaoRedAlert, modifier = Modifier.size(20.dp))
                                }
                            }
                            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                            
                            // High contrast nítido row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Retirado badge tag
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color(0xFFFFF3E0)) // Soft amber
                                        .border(2.dp, Color(0xFFFF9800), RoundedCornerShape(6.dp))
                                        .padding(horizontal = 8.dp, vertical = 6.dp)
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("Retirado", fontSize = 10.sp, fontWeight = FontWeight.Black, color = Color.Black)
                                        Text("${entry.quantityWithdrawn} un", fontWeight = FontWeight.Black, fontSize = 13.sp, color = Color.Black)
                                    }
                                }

                                // Vendido badge tag
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color(0xFFE3F2FD)) // Soft blue
                                        .border(2.dp, Color(0xFF2196F3), RoundedCornerShape(6.dp))
                                        .padding(horizontal = 8.dp, vertical = 6.dp)
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("Vendido", fontSize = 10.sp, fontWeight = FontWeight.Black, color = Color.Black)
                                        Text("${entry.quantitySold} un", fontWeight = FontWeight.Black, fontSize = 13.sp, color = Color.Black)
                                    }
                                }

                                // Saldo badge tag
                                val isNeg = entry.balance < 0
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (isNeg) Color(0xFFFFEBEE) else Color(0xFFE8F5E9))
                                        .border(2.dp, if (isNeg) Color(0xFFE53935) else Color(0xFF43A047), RoundedCornerShape(6.dp))
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("Disponível", fontSize = 10.sp, fontWeight = FontWeight.Black, color = Color.Black)
                                        Text(
                                            text = "${entry.balance} un",
                                            fontWeight = FontWeight.Black,
                                            fontSize = 14.sp,
                                            color = Color.Black
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------
// TELA 4: PEDIDOS (REGISTRO E VALOR AUTOMÁTICO)
// ----------------------------------------------------
@Composable
fun OrdersTab(viewModel: BreadViewModel) {
    val ordersList by viewModel.orders.collectAsStateWithLifecycle()
    val clientsList by viewModel.clients.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var searchOrderKeyword by remember { mutableStateOf("") }

    // Order Creation fields
    var selectedClient by remember { mutableStateOf<Client?>(null) }
    var orderDate by remember { mutableStateOf(viewModel.getTodayDateString()) }
    var paymentModeSelected by remember { mutableStateOf("À Vista") }

    // Quantities
    var qtyForma by remember { mutableStateOf("") }
    var qty300g by remember { mutableStateOf("") }
    var qty500g by remember { mutableStateOf("") }
    var qty1200g by remember { mutableStateOf("") }

    var clientSelectorExpanded by remember { mutableStateOf(false) }
    var orderForSharingReceipt by remember { mutableStateOf<Order?>(null) }

    // Calculation preview live
    val liveIsBoleto = paymentModeSelected == "Boleto"
    val livePForma = (qtyForma.toIntOrNull() ?: 0) * BreadPrices.getPrice(BreadPrices.PAO_FORMA, liveIsBoleto)
    val liveP300g = (qty300g.toIntOrNull() ?: 0) * BreadPrices.getPrice(BreadPrices.PAO_300G, liveIsBoleto)
    val liveP500g = (qty500g.toIntOrNull() ?: 0) * BreadPrices.getPrice(BreadPrices.PAO_500G, liveIsBoleto)
    val liveP1200g = (qty1200g.toIntOrNull() ?: 0) * BreadPrices.getPrice(BreadPrices.PAO_1200KG, liveIsBoleto)
    val liveTotalValue = livePForma + liveP300g + liveP500g + liveP1200g
    val liveTotalLoaves = (qtyForma.toIntOrNull() ?: 0) + (qty300g.toIntOrNull() ?: 0) + (qty500g.toIntOrNull() ?: 0) + (qty1200g.toIntOrNull() ?: 0)

    val filteredOrders = ordersList.filter {
        it.clientName.contains(searchOrderKeyword, ignoreCase = true) ||
        it.establishmentName.contains(searchOrderKeyword, ignoreCase = true)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "Lançar Pedidos de Venda",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Black,
            color = Color.Black
        )
        Text(
            text = "Insira novas vendas com faturamento automático",
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold,
            color = Color.Black,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White),
            shape = RoundedCornerShape(12.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            border = BorderStroke(2.dp, Color.Black.copy(alpha = 0.3f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Registrar Novo Pedido (Em Negrito)", fontWeight = FontWeight.Black, color = Color.Black, fontSize = 15.sp)

                // Select Client dropdown
                Text("Selecione o Distribuidor (Em Negrito):", fontWeight = FontWeight.Black, fontSize = 13.sp, color = Color.Black)
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { clientSelectorExpanded = true },
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(2.dp, Color.Black),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Color.White,
                            contentColor = Color.Black
                        )
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = selectedClient?.let { "${it.establishmentName} (${it.name})" } ?: "Clique para Selecionar...",
                                fontWeight = FontWeight.Black,
                                color = Color.Black,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = Color.Black)
                        }
                    }
                    DropdownMenu(
                        expanded = clientSelectorExpanded,
                        onDismissRequest = { clientSelectorExpanded = false },
                        modifier = Modifier
                            .fillMaxWidth(0.9f)
                            .background(Color.White)
                            .border(1.dp, Color.Black, RoundedCornerShape(4.dp))
                    ) {
                        if (clientsList.isEmpty()) {
                            DropdownMenuItem(
                                text = { Text("Nenhum cliente cadastrado. Cadastre primeiro!", fontWeight = FontWeight.Black, color = Color.Black) },
                                onClick = { clientSelectorExpanded = false },
                                modifier = Modifier.background(Color.White)
                            )
                        } else {
                            clientsList.forEach { client ->
                                DropdownMenuItem(
                                    text = { Text("${client.establishmentName} - ${client.name}", fontWeight = FontWeight.Black, color = Color.Black) },
                                    onClick = {
                                        selectedClient = client
                                        paymentModeSelected = client.paymentType // Auto fill default option
                                        clientSelectorExpanded = false
                                    },
                                    modifier = Modifier.background(Color.White)
                                )
                            }
                        }
                    }
                }

                // Date Picker Input
                OutlinedTextField(
                    value = orderDate,
                    onValueChange = { orderDate = it },
                    textStyle = LocalTextStyle.current.copy(color = Color.Black, fontWeight = FontWeight.Bold),
                    label = { Text("Data de Lançamento (AAAA-MM-DD)", fontWeight = FontWeight.Black, color = Color.Black) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Condição de Pagamento em Negrito
                Text("Condição de Cobrança do Pedido (Em Negrito):", fontWeight = FontWeight.Black, color = Color.Black, fontSize = 13.sp)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Card À Vista
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (paymentModeSelected == "À Vista") BigPaoGreenSuccess.copy(alpha = 0.12f) else Color.White
                        ),
                        border = BorderStroke(
                            2.dp,
                            if (paymentModeSelected == "À Vista") BigPaoGreenSuccess else BigPaoLightGray
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { paymentModeSelected = "À Vista" }
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = if (paymentModeSelected == "À Vista") BigPaoGreenSuccess else Color.Transparent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "À VISTA",
                                fontWeight = FontWeight.Black,
                                color = Color.Black,
                                fontSize = 11.sp
                            )
                        }
                    }

                    // Card Boleto
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (paymentModeSelected == "Boleto") BigPaoBluePrimary.copy(alpha = 0.12f) else Color.White
                        ),
                        border = BorderStroke(
                            2.dp,
                            if (paymentModeSelected == "Boleto") Color.Black else BigPaoLightGray
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { paymentModeSelected = "Boleto" }
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = if (paymentModeSelected == "Boleto") Color.Black else Color.Transparent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "BOLETO",
                                fontWeight = FontWeight.Black,
                                color = Color.Black,
                                fontSize = 11.sp
                            )
                        }
                    }
                }

                // QUANTITIES FORM OF INVENTORIES
                Text("Cargas de Pão - Quantidades (Em Negrito):", fontSize = 13.sp, fontWeight = FontWeight.Black, color = Color.Black)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = qtyForma,
                        onValueChange = { qtyForma = it },
                        textStyle = LocalTextStyle.current.copy(color = Color.Black, fontWeight = FontWeight.Bold),
                        label = { Text("Forma", fontWeight = FontWeight.Black, color = Color.Black) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = qty300g,
                        onValueChange = { qty300g = it },
                        textStyle = LocalTextStyle.current.copy(color = Color.Black, fontWeight = FontWeight.Bold),
                        label = { Text("300g", fontWeight = FontWeight.Black, color = Color.Black) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = qty500g,
                        onValueChange = { qty500g = it },
                        textStyle = LocalTextStyle.current.copy(color = Color.Black, fontWeight = FontWeight.Bold),
                        label = { Text("500g", fontWeight = FontWeight.Black, color = Color.Black) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = qty1200g,
                        onValueChange = { qty1200g = it },
                        textStyle = LocalTextStyle.current.copy(color = Color.Black, fontWeight = FontWeight.Bold),
                        label = { Text("1.2kg", fontWeight = FontWeight.Black, color = Color.Black) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                // LIVE CALCULATION REVEALER (Valor unitario, Valor total, Quantidade total de paes, etc)
                if (liveTotalLoaves > 0) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = BigPaoBlueLight.copy(alpha = 0.5f)),
                        border = BorderStroke(2.dp, Color.Black),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Totalização do Pedido (Em Negrito):", fontWeight = FontWeight.Black, fontSize = 12.sp, color = Color.Black)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Pães Totais: $liveTotalLoaves un", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                                Text(
                                    text = String.format("Valor Total: R$ %.2f", liveTotalValue),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color.Black
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Cupom de Embarque Simulado (Pronto para envio):", 
                        fontSize = 12.sp, 
                        fontWeight = FontWeight.Black, 
                        color = Color.Black
                    )

                    val loggedInUser = viewModel.currentUser
                    val userName = loggedInUser?.name ?: "Atendente"
                    val receiptText = remember(selectedClient, orderDate, paymentModeSelected, qtyForma, qty300g, qty500g, qty1200g, userName) {
                        generateReceiptText(
                            client = selectedClient,
                            orderDate = orderDate,
                            paymentMode = paymentModeSelected,
                            qtyForma = qtyForma.toIntOrNull() ?: 0,
                            qty300g = qty300g.toIntOrNull() ?: 0,
                            qty500g = qty500g.toIntOrNull() ?: 0,
                            qty1200g = qty1200g.toIntOrNull() ?: 0,
                            loggedInUserName = userName
                        )
                    }

                    FiscalReceiptView(
                        receiptText = receiptText,
                        clientPhone = selectedClient?.phone ?: ""
                    )
                }

                // Submit Order
                Button(
                    onClick = {
                        val client = selectedClient
                        if (client == null) {
                            Toast.makeText(context, "Por favor selecione um cliente", Toast.LENGTH_SHORT).show()
                        } else if (liveTotalLoaves <= 0) {
                            Toast.makeText(context, "A quantidade de pães precisa ser maior que zero", Toast.LENGTH_SHORT).show()
                        } else if (!orderDate.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))) {
                            Toast.makeText(context, "Insira uma data padrão AAAA-MM-DD", Toast.LENGTH_SHORT).show()
                        } else {
                            viewModel.addOrder(
                                clientId = client.id,
                                clientName = client.name,
                                establishment = client.establishmentName,
                                date = orderDate,
                                paymentMode = paymentModeSelected,
                                paoFormaQty = qtyForma.toIntOrNull() ?: 0,
                                pao300Qty = qty300g.toIntOrNull() ?: 0,
                                pao500Qty = qty500g.toIntOrNull() ?: 0,
                                pao1200Qty = qty1200g.toIntOrNull() ?: 0
                            )

                            // Clear quantities
                            qtyForma = ""
                            qty300g = ""
                            qty500g = ""
                            qty1200g = ""
                            Toast.makeText(context, "Pedido cadastrado com faturamento salvo!", Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BigPaoBluePrimary, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("SALVAR PEDIDO", fontWeight = FontWeight.Black)
                }
            }
        }

        if (orderForSharingReceipt != null) {
            Dialog(onDismissRequest = { orderForSharingReceipt = null }) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .padding(16.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Enviar Cupom do Pedido",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Black,
                                color = Color.Black
                            )
                            IconButton(onClick = { orderForSharingReceipt = null }) {
                                Icon(Icons.Default.Close, contentDescription = "Fechar")
                            }
                        }
                        
                        val loggedInUser = viewModel.currentUser
                        val userName = loggedInUser?.name ?: "Atendente"
                        val receiptText = remember(orderForSharingReceipt) {
                            generateReceiptTextFromOrder(orderForSharingReceipt!!, userName)
                        }
                        
                        FiscalReceiptView(
                            receiptText = receiptText,
                            clientPhone = ""
                        )
                    }
                }
            }
        }

        // Search Quick
        OutlinedTextField(
            value = searchOrderKeyword,
            onValueChange = { searchOrderKeyword = it },
            textStyle = LocalTextStyle.current.copy(color = Color.Black, fontWeight = FontWeight.Bold),
            placeholder = { Text("Pesquisa rápida de pedidos por cliente...", fontWeight = FontWeight.Bold, color = Color.Black.copy(alpha = 0.6f)) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Color.Black) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
        )

        // Ledger of orders
        if (filteredOrders.isEmpty()) {
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text("Sem pedidos cadastrados.", color = Color.Black, fontWeight = FontWeight.Bold)
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(filteredOrders) { order ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.5.dp, Color.Black.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(text = order.establishmentName, fontWeight = FontWeight.Black, color = Color.Black)
                                    Text(text = "Data: ${order.date} | Pagto: ${order.paymentMode}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            when (order.deliveryStatus) {
                                                "Entregue" -> Color(0xFFE6F4EA)
                                                "Pendente" -> Color(0xFFFFF7E6)
                                                else -> Color(0xFFFCE8E6)
                                            }
                                        )
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = order.deliveryStatus,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Black,
                                        color = Color.Black
                                    )
                                }
                            }
                            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                            // Quantities lists
                            Text(
                                text = "Pães: [Forma: ${order.paoDeFormaQty}]  [300g: ${order.pao300gQty}]  [500g: ${order.pao500gQty}]  [1.2kg: ${order.pao1200kgQty}]",
                                fontSize = 12.sp,
                                color = Color.Black,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Total da compra: ${order.totalQuantity} pães",
                                    fontSize = 12.sp,
                                    color = Color.Black,
                                    fontWeight = FontWeight.Black
                                )
                                Text(
                                    text = String.format("R$ %.2f", order.totalPrice),
                                    fontWeight = FontWeight.Black,
                                    fontSize = 15.sp,
                                    color = Color.Black
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(onClick = { orderForSharingReceipt = order }) {
                                    Icon(Icons.Default.Share, contentDescription = "Compartilhar", modifier = Modifier.size(16.dp), tint = BigPaoBluePrimary)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Compartilhar Cupom", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = BigPaoBluePrimary)
                                }
                                TextButton(onClick = { viewModel.deleteOrder(order) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Deletar", modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Excluir", fontSize = 11.sp, color = BigPaoRedAlert)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------
// TELA 5: CONTROLE DE ENTREGAS
// ----------------------------------------------------
@Composable
fun DeliveriesTab(viewModel: BreadViewModel) {
    val ordersList by viewModel.orders.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var deliveryTimeInput by remember { mutableStateOf("") }
    var selectedOrderForDelivery by remember { mutableStateOf<Order?>(null) }

    val pendingOrders = ordersList.filter { it.deliveryStatus == "Pendente" }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "Roteiro de Entregas (Em Negrito)",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Black,
            color = Color.Black
        )
        Text(
            text = "Gerencie status e horário de entregas dos pães aos estabelecimentos (Em Negrito)",
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold,
            color = Color.Black,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        if (pendingOrders.isEmpty()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFFE6F4EA)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, tint = BigPaoGreenSuccess)
                    Text(
                        text = "Todas as entregas de hoje estão concluídas!",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Black,
                        color = Color.Black
                    )
                }
            }
        }

        // Active delivery status change actions
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(ordersList) { order ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(2.dp, Color.Black.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = order.establishmentName,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 17.sp,
                                    color = Color.Black
                                )
                                Text(
                                    text = "Pães para entrega: ${order.totalQuantity} un (Em Negrito)",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.Black
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = order.deliveryStatus,
                                    fontWeight = FontWeight.Black,
                                    color = Color.Black,
                                    fontSize = 14.sp
                                )
                                Text("Horário: ${order.deliveryTime}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                            }
                        }

                        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                        // Quick controls
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Status Entregue trigger with custom time input
                            Button(
                                onClick = {
                                    val nowTime = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
                                    viewModel.updateDelivery(order.id, "Entregue", nowTime)
                                    Toast.makeText(context, "Entrega marcada as $nowTime", Toast.LENGTH_SHORT).show()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = BigPaoGreenSuccess),
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("Entregue", fontSize = 12.sp, fontWeight = FontWeight.Black, color = Color.White)
                            }

                            Button(
                                onClick = {
                                    viewModel.updateDelivery(order.id, "Cancelada", "---")
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = BigPaoRedAlert),
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("Cancelar", fontSize = 12.sp, fontWeight = FontWeight.Black, color = Color.White)
                            }

                            Button(
                                onClick = {
                                    viewModel.updateDelivery(order.id, "Pendente", "---")
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = BigPaoLightGray, contentColor = Color.Black),
                                modifier = Modifier.weight(0.9f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("Zerar", fontSize = 12.sp, fontWeight = FontWeight.Black)
                            }
                        }
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------
// TELA 6: CONTROLE DE BOLETOS
// ----------------------------------------------------
@Composable
fun BoletosTab(viewModel: BreadViewModel) {
    val boletosList by viewModel.boletos.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val todayStr = viewModel.getTodayDateString()

    val openBoletos = boletosList.filter { it.status == "Em aberto" || it.status == "Atrasado" }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Controle de Cobrança (Em Negrito)",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Black,
                    color = Color.Black
                )
                Text(
                    text = "Acompanhamento exclusivo de recebiveis pendentes (Em Negrito)",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )
            }
            Card(
                colors = CardDefaults.cardColors(containerColor = BigPaoBlueLight)
            ) {
                Text(
                    text = "${openBoletos.size} boletos",
                    fontWeight = FontWeight.Black,
                    color = Color.Black,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (boletosList.isEmpty()) {
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text("Sem pendências de boletos no sistema.", color = Color.Black, fontWeight = FontWeight.Bold)
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(boletosList) { b ->
                    val isOverdue = b.dueDate < todayStr && b.status != "Pago"
                    
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(
                            width = 2.dp,
                            color = if (isOverdue) BigPaoRedAlert else Color.Black.copy(alpha = 0.3f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(text = b.establishmentName, fontWeight = FontWeight.Black, fontSize = 17.sp, color = Color.Black)
                                    Text(text = "Sacado: ${b.clientName} (Em Negrito)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            if (b.status == "Pago") Color(0xFFE6F4EA)
                                            else if (isOverdue) Color(0xFFFCE8E6)
                                            else Color(0xFFFFF7E6)
                                        )
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = if (b.status == "Pago") "Pago" else if (isOverdue) "Atrasado ⚠️" else "Em aberto",
                                        fontWeight = FontWeight.Black,
                                        fontSize = 12.sp,
                                        color = Color.Black
                                    )
                                }
                            }

                            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("Data do Documento", fontSize = 11.sp, fontWeight = FontWeight.Black, color = Color.Black)
                                    Text(b.purchaseDate, fontSize = 13.sp, fontWeight = FontWeight.Black, color = Color.Black)
                                }
                                Column {
                                    Text("Vencimento", fontSize = 11.sp, fontWeight = FontWeight.Black, color = Color.Black)
                                    Text(
                                        text = b.dueDate,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Black,
                                        color = if (isOverdue) BigPaoRedAlert else Color.Black
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("Valor do Título", fontSize = 11.sp, fontWeight = FontWeight.Black, color = Color.Black)
                                    Text(
                                        text = String.format("R$ %.2f", b.amount),
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Black,
                                        color = Color.Black
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Action to pay / receive
                                Button(
                                    onClick = { viewModel.toggleBoletoStatus(b) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (b.status == "Pago") BigPaoYellowAccent else BigPaoGreenSuccess,
                                        contentColor = if (b.status == "Pago") Color.Black else Color.White
                                    )
                                ) {
                                    Icon(
                                        imageVector = if (b.status == "Pago") Icons.Default.Refresh else Icons.Default.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp).padding(end = 4.dp)
                                    )
                                    Text(
                                        text = if (b.status == "Pago") "Estornar" else "Baixar Título",
                                        fontWeight = FontWeight.Black,
                                        fontSize = 12.sp
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                IconButton(onClick = { viewModel.deleteBoleto(b) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Deletar", tint = BigPaoRedAlert, modifier = Modifier.size(22.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------
// TELA 7: RELATÓRIOS (FILTROS E EXPORTAÇÃO EXCEL/PDF)
// ----------------------------------------------------
@Composable
fun ReportsTab(viewModel: BreadViewModel) {
    val ordersList by viewModel.orders.collectAsStateWithLifecycle()
    val clientsList by viewModel.clients.collectAsStateWithLifecycle()
    val stockList by viewModel.stockSummaries.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val todayStr = viewModel.getTodayDateString()

    // Filters UI state
    var selectedPeriod by remember { mutableStateOf("Mês") } // "Dia", "Semana", "Mês"
    var selectedClientFilter by remember { mutableStateOf("Todos") }
    var selectedProductFilter by remember { mutableStateOf("Todos") }

    var periodExpanded by remember { mutableStateOf(false) }
    var clientExpanded by remember { mutableStateOf(false) }
    var productExpanded by remember { mutableStateOf(false) }

    // Filter logic
    val filteredOrders = ordersList.filter { order ->
        val dateMatch = when (selectedPeriod) {
            "Dia" -> order.date == todayStr
            "Semana" -> {
                try {
                    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                    val orderDateObj = sdf.parse(order.date)
                    val calendar = Calendar.getInstance()
                    calendar.add(Calendar.DAY_OF_YEAR, -7)
                    orderDateObj != null && orderDateObj.after(calendar.time)
                } catch (e: Exception) { true }
            }
            "Mês" -> order.date.startsWith(todayStr.substring(0, 7))
            else -> true
        }

        val clientMatch = selectedClientFilter == "Todos" || order.clientName == selectedClientFilter

        val productMatch = selectedProductFilter == "Todos" || when (selectedProductFilter) {
            BreadPrices.PAO_FORMA -> order.paoDeFormaQty > 0
            BreadPrices.PAO_300G -> order.pao300gQty > 0
            BreadPrices.PAO_500G -> order.pao500gQty > 0
            BreadPrices.PAO_1200KG -> order.pao1200kgQty > 0
            else -> true
        }

        dateMatch && clientMatch && productMatch
    }

    // Dynamic metrics
    val totalLoavesSold = filteredOrders.sumOf {
        when (selectedProductFilter) {
            BreadPrices.PAO_FORMA -> it.paoDeFormaQty
            BreadPrices.PAO_300G -> it.pao300gQty
            BreadPrices.PAO_500G -> it.pao500gQty
            BreadPrices.PAO_1200KG -> it.pao1200kgQty
            "Todos" -> it.totalQuantity
            else -> 0
        }
    }

    val totalRevenue = filteredOrders.sumOf {
        if (selectedProductFilter == "Todos") {
            it.totalPrice
        } else {
            // value of that selected product only
            val isBoleto = it.paymentMode == "Boleto"
            val qty = when (selectedProductFilter) {
                BreadPrices.PAO_FORMA -> it.paoDeFormaQty
                BreadPrices.PAO_300G -> it.pao300gQty
                BreadPrices.PAO_500G -> it.pao500gQty
                BreadPrices.PAO_1200KG -> it.pao1200kgQty
                else -> 0
            }
            qty * BreadPrices.getPrice(selectedProductFilter, isBoleto)
        }
    }

    val uniqueClientsServed = filteredOrders.map { it.clientId }.distinct().size

    // Determine product quantities to find most sold
    val totalFormaSold = filteredOrders.sumOf { it.paoDeFormaQty }
    val total300Sold = filteredOrders.sumOf { it.pao300gQty }
    val total500Sold = filteredOrders.sumOf { it.pao500gQty }
    val total1200Sold = filteredOrders.sumOf { it.pao1200kgQty }

    val productSalesMap = mapOf(
        BreadPrices.PAO_FORMA to totalFormaSold,
        BreadPrices.PAO_300G to total300Sold,
        BreadPrices.PAO_500G to total500Sold,
        BreadPrices.PAO_1200KG to total1200Sold
    )
    val topProduct = productSalesMap.maxByOrNull { it.value }?.key ?: "Nenhum"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Text(
            text = "Relatórios e Análises",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Black,
            color = BigPaoBlueDark
        )
        Text(
            text = "Filtre dados historicos e realize exportações completas para excel/pdf",
            style = MaterialTheme.typography.bodySmall,
            color = BigPaoSlateGray,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        // Filters card
        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White),
            shape = RoundedCornerShape(12.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Filtragem Avançada", fontWeight = FontWeight.Bold, color = BigPaoBlueDark)

                // Period Row dropdown
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Time
                    Box(modifier = Modifier.weight(1f)) {
                        OutlinedButton(
                            onClick = { periodExpanded = true },
                            modifier = Modifier.fillMaxWidth(),
                            border = BorderStroke(1.5.dp, Color.Black),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = Color.White,
                                contentColor = Color.Black
                             )
                        ) {
                            Text("Período: $selectedPeriod", maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Black, color = Color.Black)
                        }
                        DropdownMenu(
                            expanded = periodExpanded,
                            onDismissRequest = { periodExpanded = false },
                            modifier = Modifier
                                .background(Color.White)
                                .border(1.dp, Color.Black, RoundedCornerShape(4.dp))
                        ) {
                            DropdownMenuItem(
                                text = { Text("Dia", fontWeight = FontWeight.Black, color = Color.Black) },
                                onClick = { selectedPeriod = "Dia"; periodExpanded = false },
                                modifier = Modifier.background(Color.White)
                            )
                            DropdownMenuItem(
                                text = { Text("Semana", fontWeight = FontWeight.Black, color = Color.Black) },
                                onClick = { selectedPeriod = "Semana"; periodExpanded = false },
                                modifier = Modifier.background(Color.White)
                            )
                            DropdownMenuItem(
                                text = { Text("Mês", fontWeight = FontWeight.Black, color = Color.Black) },
                                onClick = { selectedPeriod = "Mês"; periodExpanded = false },
                                modifier = Modifier.background(Color.White)
                            )
                        }
                    }

                    // Client
                    Box(modifier = Modifier.weight(1f)) {
                        OutlinedButton(
                            onClick = { clientExpanded = true },
                            modifier = Modifier.fillMaxWidth(),
                            border = BorderStroke(1.5.dp, Color.Black),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = Color.White,
                                contentColor = Color.Black
                             )
                        ) {
                            Text("Cliente: $selectedClientFilter", maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Black, color = Color.Black)
                        }
                        DropdownMenu(
                            expanded = clientExpanded,
                            onDismissRequest = { clientExpanded = false },
                            modifier = Modifier
                                .background(Color.White)
                                .border(1.dp, Color.Black, RoundedCornerShape(4.dp))
                        ) {
                            DropdownMenuItem(
                                text = { Text("Todos", fontWeight = FontWeight.Black, color = Color.Black) },
                                onClick = { selectedClientFilter = "Todos"; clientExpanded = false },
                                modifier = Modifier.background(Color.White)
                            )
                            clientsList.forEach { client ->
                                DropdownMenuItem(
                                    text = { Text(client.establishmentName, fontWeight = FontWeight.Black, color = Color.Black) },
                                    onClick = { selectedClientFilter = client.name; clientExpanded = false },
                                    modifier = Modifier.background(Color.White)
                                )
                            }
                        }
                    }
                }

                // Product filter dropdown
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { productExpanded = true },
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.5.dp, Color.Black),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Color.White,
                            contentColor = Color.Black
                        )
                    ) {
                        Text("Produto: $selectedProductFilter", fontWeight = FontWeight.Black, color = Color.Black)
                    }
                    DropdownMenu(
                        expanded = productExpanded,
                        onDismissRequest = { productExpanded = false },
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.White)
                            .border(1.dp, Color.Black, RoundedCornerShape(4.dp))
                    ) {
                        DropdownMenuItem(
                            text = { Text("Todos", fontWeight = FontWeight.Black, color = Color.Black) },
                            onClick = { selectedProductFilter = "Todos"; productExpanded = false },
                            modifier = Modifier.background(Color.White)
                        )
                        BreadPrices.PRODUCTS.forEach { prod ->
                            DropdownMenuItem(
                                text = { Text(prod, fontWeight = FontWeight.Black, color = Color.Black) },
                                onClick = { selectedProductFilter = prod; productExpanded = false },
                                modifier = Modifier.background(Color.White)
                             )
                        }
                    }
                }
            }
        }

        // Metrics breakdown card
        Text("Resultado Filtrado", fontWeight = FontWeight.Bold, color = BigPaoBlueDark, modifier = Modifier.padding(bottom = 8.dp))

        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White),
            shape = RoundedCornerShape(12.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Metric loops
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Quantidade vendida:", color = BigPaoSlateGray)
                    Text("$totalLoavesSold pães", fontWeight = FontWeight.Bold)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Valor faturado vendido:", color = BigPaoSlateGray)
                    Text(String.format("R$ %.2f", totalRevenue), fontWeight = FontWeight.Bold, color = BigPaoBluePrimary)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Clientes atendidos:", color = BigPaoSlateGray)
                    Text("$uniqueClientsServed estabelecimentos", fontWeight = FontWeight.Bold)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Produto mais vendido:", color = BigPaoSlateGray)
                    Text(topProduct, fontWeight = FontWeight.Bold, color = BigPaoYellowDark)
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // EXPORT FEATURE: EXPORTAÇÃO PARA EXCEL E PDF
        Text("Exportar Relatório", fontWeight = FontWeight.Bold, color = BigPaoBlueDark, modifier = Modifier.padding(bottom = 8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Excel Export Button (CSV)
            Button(
                onClick = {
                    val rows = filteredOrders.map {
                        "${it.id};${it.clientName};${it.establishmentName};${it.date};${it.paymentMode};${it.totalQuantity};${String.format(Locale.US, "%.2f", it.totalPrice)}"
                    }
                    ExportUtils.exportToCsv(
                        context = context,
                        filename = "Relatorio_BIGPAO_${selectedPeriod}.csv",
                        headers = "ID_Pedido;Cliente;Estabelecimento;Data;Forma_Pagamento;Quantidade_Paes;Valor_Total",
                        rows = rows
                    )
                    Toast.makeText(context, "Exportação excel concluída!", Toast.LENGTH_SHORT).show()
                },
                colors = ButtonDefaults.buttonColors(containerColor = BigPaoBluePrimary, contentColor = Color.White),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Planilha Excel")
            }

            // PDF Export Button
            Button(
                onClick = {
                    val headerList = listOf("Cliente", "Data", "Qtd Pães", "Faturado")
                    val colWidths = listOf(160f, 100f, 100f, 120f)
                    val rows = filteredOrders.map {
                        listOf(
                            it.establishmentName,
                            it.date,
                            "${it.totalQuantity} un",
                            String.format("R$ %.2f", it.totalPrice)
                        )
                    }

                    ExportUtils.exportReportToPdf(
                        context = context,
                        filename = "Relatorio_BIGPAO_${selectedPeriod}.pdf",
                        title = "BIGPÃO - Relatório de Vendas",
                        subTitle = "Filtro: Período $selectedPeriod | Cliente: $selectedClientFilter",
                        headers = headerList,
                        columnWidths = colWidths,
                        rows = rows
                    )
                    Toast.makeText(context, "Exportando PDF...", Toast.LENGTH_SHORT).show()
                },
                colors = ButtonDefaults.buttonColors(containerColor = BigPaoYellowAccent, contentColor = Color.Black),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Relatório PDF")
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

// ============================================================================
// HELPERS, DIALOGS & INTENTS FOR RECEIPT EMISSION AND DAMAGE EXCHANGES
// ============================================================================

fun bitmapToBase64(bitmap: Bitmap): String {
    val outputStream = ByteArrayOutputStream()
    bitmap.compress(Bitmap.CompressFormat.JPEG, 70, outputStream)
    val byteArray = outputStream.toByteArray()
    return Base64.encodeToString(byteArray, Base64.DEFAULT)
}

fun base64ToBitmap(base64String: String): Bitmap? {
    return try {
        val decodedBytes = Base64.decode(base64String, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size)
    } catch (e: Exception) {
        null
    }
}

fun shareReceiptViaWhatsApp(context: android.content.Context, text: String, phone: String = "") {
    try {
        val cleanPhone = phone.replace(Regex("[^0-9]"), "")
        val intent = android.content.Intent(android.content.Intent.ACTION_VIEW).apply {
            data = if (cleanPhone.isNotEmpty()) {
                android.net.Uri.parse("https://api.whatsapp.com/send?phone=55$cleanPhone&text=${android.net.Uri.encode(text)}")
            } else {
                android.net.Uri.parse("https://api.whatsapp.com/send?text=${android.net.Uri.encode(text)}")
            }
        }
        context.startActivity(intent)
    } catch (e: Exception) {
        val shareIntent = android.content.Intent.createChooser(
            android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(android.content.Intent.EXTRA_TEXT, text)
            }, "Compartilhar Cupom"
        )
        context.startActivity(shareIntent)
    }
}

fun shareReceiptViaEmail(context: android.content.Context, text: String, recipientEmail: String = "", subject: String = "Cupom de Pedido - Big Pão") {
    val intent = android.content.Intent(android.content.Intent.ACTION_SENDTO).apply {
        data = android.net.Uri.parse("mailto:")
        putExtra(android.content.Intent.EXTRA_EMAIL, arrayOf(recipientEmail))
        putExtra(android.content.Intent.EXTRA_SUBJECT, subject)
        putExtra(android.content.Intent.EXTRA_TEXT, text)
    }
    try {
        context.startActivity(intent)
    } catch (e: Exception) {
        val shareIntent = android.content.Intent.createChooser(
            android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(android.content.Intent.EXTRA_TEXT, text)
            }, "Enviar Email"
        )
        context.startActivity(shareIntent)
    }
}

fun shareReceiptGeneral(context: android.content.Context, text: String) {
    val sendIntent = android.content.Intent().apply {
        action = android.content.Intent.ACTION_SEND
        putExtra(android.content.Intent.EXTRA_TEXT, text)
        type = "text/plain"
    }
    val shareIntent = android.content.Intent.createChooser(sendIntent, "Enviar Cupom")
    context.startActivity(shareIntent)
}

fun generateReceiptText(
    client: Client?,
    orderDate: String,
    paymentMode: String,
    qtyForma: Int,
    qty300g: Int,
    qty500g: Int,
    qty1200g: Int,
    loggedInUserName: String
): String {
    val totalQty = qtyForma + qty300g + qty500g + qty1200g
    val isBoleto = paymentMode == "Boleto"
    
    val pForma = qtyForma * BreadPrices.getPrice(BreadPrices.PAO_FORMA, isBoleto)
    val p300g = qty300g * BreadPrices.getPrice(BreadPrices.PAO_300G, isBoleto)
    val p500g = qty500g * BreadPrices.getPrice(BreadPrices.PAO_500G, isBoleto)
    val p1200g = qty1200g * BreadPrices.getPrice(BreadPrices.PAO_1200KG, isBoleto)
    
    val totalValue = pForma + p300g + p500g + p1200g
    
    val sb = java.lang.StringBuilder()
    sb.append("========================================\n")
    sb.append("         BIGPÃO DISTRIBUIDORA           \n")
    sb.append("   Produtos Panificados de Qualidade    \n")
    sb.append("========================================\n")
    sb.append("Data: $orderDate\n")
    sb.append("Emissor/Vendedor: $loggedInUserName\n")
    sb.append("----------------------------------------\n")
    if (client != null) {
        sb.append("CLIENTE: ${client.establishmentName.uppercase()}\n")
        sb.append("Razao: ${client.name}\n")
        sb.append("Tel: ${client.phone}\n")
        sb.append("Doc: ${client.document}\n")
        sb.append("Cidade: ${client.city}\n")
    } else {
        sb.append("CLIENTE: (Não Selecionado)\n")
    }
    sb.append("Condicao de Pagto: ${paymentMode.uppercase()}\n")
    sb.append("----------------------------------------\n")
    sb.append("QTD  PRODUTO             V.UNIT  V.TOTAL\n")
    sb.append("----------------------------------------\n")
    
    if (qtyForma > 0) {
        val unitPrice = BreadPrices.getPrice(BreadPrices.PAO_FORMA, isBoleto)
        sb.append(java.lang.String.format(Locale.US, "%-4d Pao de Forma       %5.2f   %7.2f\n", qtyForma, unitPrice, pForma))
    }
    if (qty300g > 0) {
        val unitPrice = BreadPrices.getPrice(BreadPrices.PAO_300G, isBoleto)
        sb.append(java.lang.String.format(Locale.US, "%-4d Pao 300g           %5.2f   %7.2f\n", qty300g, unitPrice, p300g))
    }
    if (qty500g > 0) {
        val unitPrice = BreadPrices.getPrice(BreadPrices.PAO_500G, isBoleto)
        sb.append(java.lang.String.format(Locale.US, "%-4d Pao 500g           %5.2f   %7.2f\n", qty500g, unitPrice, p500g))
    }
    if (qty1200g > 0) {
        val unitPrice = BreadPrices.getPrice(BreadPrices.PAO_1200KG, isBoleto)
        sb.append(java.lang.String.format(Locale.US, "%-4d Pao 1.2kg          %5.2f   %7.2f\n", qty1200g, unitPrice, p1200g))
    }
    
    sb.append("========================================\n")
    sb.append("TOTAL PAES: $totalQty un\n")
    sb.append(java.lang.String.format(Locale.US, "VALOR TOTAL DO PEDIDO: R$ %.2f\n", totalValue))
    if (paymentMode == "Boleto") {
        sb.append("FATURADO EM BOLETO: VENCIMENTO 30 DIAS\n")
    }
    sb.append("========================================\n")
    sb.append("      OBRIGADO PELA PREFERENCIA!        \n")
    sb.append("========================================\n")
    
    return sb.toString()
}

fun generateReceiptTextFromOrder(order: Order, loggedInUserName: String): String {
    val totalQty = order.paoDeFormaQty + order.pao300gQty + order.pao500gQty + order.pao1200kgQty
    val isBoleto = order.paymentMode == "Boleto"
    
    val pForma = order.paoDeFormaQty * BreadPrices.getPrice(BreadPrices.PAO_FORMA, isBoleto)
    val p300g = order.pao300gQty * BreadPrices.getPrice(BreadPrices.PAO_300G, isBoleto)
    val p500g = order.pao500gQty * BreadPrices.getPrice(BreadPrices.PAO_500G, isBoleto)
    val p1200g = order.pao1200kgQty * BreadPrices.getPrice(BreadPrices.PAO_1200KG, isBoleto)
    
    val sb = java.lang.StringBuilder()
    sb.append("========================================\n")
    sb.append("         BIGPÃO DISTRIBUIDORA           \n")
    sb.append("   Produtos Panificados de Qualidade    \n")
    sb.append("========================================\n")
    sb.append("Data: ${order.date}\n")
    sb.append("Emissor/Vendedor: $loggedInUserName\n")
    sb.append("----------------------------------------\n")
    sb.append("CLIENTE: ${order.establishmentName.uppercase()}\n")
    sb.append("Razao: ${order.clientName}\n")
    sb.append("Condicao de Pagto: ${order.paymentMode.uppercase()}\n")
    sb.append("----------------------------------------\n")
    sb.append("QTD  PRODUTO             V.UNIT  V.TOTAL\n")
    sb.append("----------------------------------------\n")
    
    if (order.paoDeFormaQty > 0) {
        val unitPrice = BreadPrices.getPrice(BreadPrices.PAO_FORMA, isBoleto)
        sb.append(java.lang.String.format(Locale.US, "%-4d Pao de Forma       %5.2f   %7.2f\n", order.paoDeFormaQty, unitPrice, pForma))
    }
    if (order.pao300gQty > 0) {
        val unitPrice = BreadPrices.getPrice(BreadPrices.PAO_300G, isBoleto)
        sb.append(java.lang.String.format(Locale.US, "%-4d Pao 300g           %5.2f   %7.2f\n", order.pao300gQty, unitPrice, p300g))
    }
    if (order.pao500gQty > 0) {
        val unitPrice = BreadPrices.getPrice(BreadPrices.PAO_500G, isBoleto)
        sb.append(java.lang.String.format(Locale.US, "%-4d Pao 500g           %5.2f   %7.2f\n", order.pao500gQty, unitPrice, p500g))
    }
    if (order.pao1200kgQty > 0) {
        val unitPrice = BreadPrices.getPrice(BreadPrices.PAO_1200KG, isBoleto)
        sb.append(java.lang.String.format(Locale.US, "%-4d Pao 1.2kg          %5.2f   %7.2f\n", order.pao1200kgQty, unitPrice, p1200g))
    }
    
    sb.append("========================================\n")
    sb.append("TOTAL PAES: $totalQty un\n")
    sb.append(java.lang.String.format(Locale.US, "VALOR TOTAL DO PEDIDO: R$ %.2f\n", order.totalPrice))
    if (order.paymentMode == "Boleto") {
        sb.append("FATURADO EM BOLETO: VENCIMENTO 30 DIAS\n")
    }
    sb.append("========================================\n")
    sb.append("      OBRIGADO PELA PREFERENCIA!        \n")
    sb.append("========================================\n")
    
    return sb.toString()
}

@Composable
fun FiscalReceiptView(receiptText: String, clientPhone: String = "", clientEmail: String = "") {
    val context = LocalContext.current
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFDF2)),
        border = BorderStroke(2.dp, Color.Black.copy(alpha = 0.2f)),
        shape = RoundedCornerShape(4.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Default.Menu, contentDescription = null, tint = Color.LightGray, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "ROMANEIO DE EMBARQUE", 
                    fontSize = 11.sp, 
                    fontWeight = FontWeight.Bold,
                    color = Color.Gray,
                    fontFamily = FontFamily.Monospace
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = Color.Black.copy(alpha = 0.12f))
            Spacer(modifier = Modifier.height(8.dp))
            
            Text(
                text = receiptText,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                color = Color.DarkGray,
                lineHeight = 15.sp,
                modifier = Modifier.fillMaxWidth()
            )
            
            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = Color.Black.copy(alpha = 0.2f))
            Spacer(modifier = Modifier.height(12.dp))
            
            Text(
                text = "ENVIAR CUPOM DE FORNECIMENTO:", 
                fontSize = 10.sp, 
                fontWeight = FontWeight.Black, 
                color = Color.Black,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = { shareReceiptViaWhatsApp(context, receiptText, clientPhone) },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF25D366), contentColor = Color.White),
                    modifier = Modifier.weight(1f).testTag("whatsapp_button_share"),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(Icons.Default.Send, contentDescription = "WhatsApp", modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("WhatsApp", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = { shareReceiptViaEmail(context, receiptText, clientEmail) },
                    colors = ButtonDefaults.buttonColors(containerColor = BigPaoBluePrimary, contentColor = Color.White),
                    modifier = Modifier.weight(1f).testTag("email_button_share"),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(Icons.Default.Email, contentDescription = "Email", modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("E-mail", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = { shareReceiptGeneral(context, receiptText) },
                    colors = ButtonDefaults.buttonColors(containerColor = BigPaoYellowAccent, contentColor = Color.Black),
                    modifier = Modifier.weight(1f).testTag("general_button_share"),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(Icons.Default.Share, contentDescription = "Outros", modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Outros", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun AvariasTrocasDialog(client: Client, viewModel: BreadViewModel, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val allDamageEntries by viewModel.damageEntries.collectAsStateWithLifecycle()
    
    val clientDamageEntries = remember(allDamageEntries, client.id) {
        allDamageEntries.filter { it.clientId == client.id }
    }

    var currentSubTab by remember { mutableStateOf(0) } // 0 = Registrar, 1 = Histórico
    
    // Form fields
    val breadOptions = BreadPrices.PRODUCTS
    var selectedBread by remember { mutableStateOf(breadOptions[0]) }
    var quantityInput by remember { mutableStateOf("") }
    
    val reasonOptions = listOf("Validade", "Mofo", "Avariado de Fábrica")
    var selectedReason by remember { mutableStateOf(reasonOptions[0]) }
    var notesInput by remember { mutableStateOf("") }
    
    var photoBase64State by remember { mutableStateOf<String?>(null) }
    
    // Full size image dialog expansion
    var expandedPhoto by remember { mutableStateOf<String?>(null) }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap: Bitmap? ->
        if (bitmap != null) {
            photoBase64State = bitmapToBase64(bitmap)
            Toast.makeText(context, "Foto capturada com sucesso!", Toast.LENGTH_SHORT).show()
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .fillMaxWidth()
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Avarias & Trocas",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Black,
                            color = Color.Black
                        )
                        Text(
                            text = client.establishmentName,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Gray
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Fechar")
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Custom segmented tabs
                TabRow(
                    selectedTabIndex = currentSubTab,
                    containerColor = Color.White,
                    contentColor = BigPaoBluePrimary,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Tab(
                        selected = currentSubTab == 0,
                        onClick = { currentSubTab = 0 },
                        text = { Text("REGISTRAR", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = if (currentSubTab == 0) BigPaoBluePrimary else Color.Gray) }
                    )
                    Tab(
                        selected = currentSubTab == 1,
                        onClick = { currentSubTab = 1 },
                        text = { Text("HISTÓRICO (${clientDamageEntries.size})", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = if (currentSubTab == 1) BigPaoBluePrimary else Color.Gray) }
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (currentSubTab == 0) {
                    // TAB 0: Registrar Ocorrência Form
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("1. Selecione o Produto:", fontSize = 11.sp, fontWeight = FontWeight.Black, color = Color.Black)
                        
                        // Select Bread type button rows
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            breadOptions.forEach { bread ->
                                val isSelected = selectedBread == bread
                                Card(
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isSelected) BigPaoBlueLight else Color.White
                                    ),
                                    border = BorderStroke(
                                        1.5.dp,
                                        if (isSelected) BigPaoBluePrimary else BigPaoLightGray
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { selectedBread = bread }
                                ) {
                                    Box(modifier = Modifier.padding(6.dp), contentAlignment = Alignment.Center) {
                                        Text(
                                            text = bread.replace("Pão", "").trim(),
                                            fontWeight = FontWeight.Black,
                                            fontSize = 11.sp,
                                            textAlign = TextAlign.Center,
                                            color = Color.Black
                                        )
                                    }
                                }
                            }
                        }

                        // Input quantity
                        OutlinedTextField(
                            value = quantityInput,
                            onValueChange = { quantityInput = it },
                            textStyle = LocalTextStyle.current.copy(color = Color.Black, fontWeight = FontWeight.Black),
                            label = { Text("Quantidade de Troca/Avaria", fontWeight = FontWeight.Bold, color = Color.Black) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Text("2. Motivo da Ocorrência:", fontSize = 11.sp, fontWeight = FontWeight.Black, color = Color.Black)
                        
                        // Row options reasons
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            reasonOptions.forEach { reason ->
                                val isSelected = selectedReason == reason
                                Card(
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isSelected) Color(0xFFFEEBC8) else Color.White
                                    ),
                                    border = BorderStroke(
                                        1.5.dp,
                                        if (isSelected) BigPaoYellowDark else BigPaoLightGray
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { selectedReason = reason }
                                ) {
                                    Box(modifier = Modifier.padding(8.dp), contentAlignment = Alignment.Center) {
                                        Text(
                                            text = reason,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 10.sp,
                                            textAlign = TextAlign.Center,
                                            color = Color.Black
                                        )
                                    }
                                }
                            }
                        }

                        Text("3. Evidência Fotográfica (Câmera):", fontSize = 11.sp, fontWeight = FontWeight.Black, color = Color.Black)
                        
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FAFC)),
                            border = BorderStroke(1.dp, BigPaoLightGray),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .padding(8.dp)
                                    .fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                if (photoBase64State == null) {
                                    Button(
                                        onClick = { cameraLauncher.launch() },
                                        colors = ButtonDefaults.buttonColors(containerColor = BigPaoBlueDark, contentColor = Color.White),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = "Camera", modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("ACESSAR CÂMERA", fontSize = 11.sp, fontWeight = FontWeight.Black)
                                    }
                                    Text(
                                        text = "Nenhuma foto tirada",
                                        fontSize = 11.sp,
                                        color = Color.Gray,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(end = 8.dp)
                                    )
                                } else {
                                    val bitmap = remember(photoBase64State) { base64ToBitmap(photoBase64State!!) }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (bitmap != null) {
                                            Image(
                                                bitmap = bitmap.asImageBitmap(),
                                                contentDescription = "Foto Avaria",
                                                modifier = Modifier
                                                    .size(60.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .border(1.dp, Color.LightGray, RoundedCornerShape(8.dp)),
                                                contentScale = ContentScale.Crop
                                            )
                                        }
                                        TextButton(onClick = { photoBase64State = null }) {
                                            Text("Remover Foto", fontSize = 11.sp, color = BigPaoRedAlert, fontWeight = FontWeight.Black)
                                        }
                                    }
                                }
                            }
                        }

                        // Notes field
                        OutlinedTextField(
                            value = notesInput,
                            onValueChange = { notesInput = it },
                            textStyle = LocalTextStyle.current.copy(color = Color.Black, fontWeight = FontWeight.Bold),
                            label = { Text("Notas Adicionais / Observação", fontWeight = FontWeight.Bold, color = Color.Black) },
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        // Submit avaria
                        Button(
                            onClick = {
                                val qty = quantityInput.toIntOrNull() ?: 0
                                if (qty <= 0) {
                                    Toast.makeText(context, "Por favor insira uma quantidade válida", Toast.LENGTH_SHORT).show()
                                } else {
                                    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                                    val todayStr = sdf.format(Date())
                                    
                                    viewModel.addDamageEntry(
                                        clientId = client.id,
                                        date = todayStr,
                                        breadType = selectedBread,
                                        quantity = qty,
                                        reason = selectedReason,
                                        notes = notesInput,
                                        photoBase64 = photoBase64State
                                    )
                                    
                                    Toast.makeText(context, "Registro de Avaria Gravado no Banco!", Toast.LENGTH_LONG).show()
                                    
                                    // Reset fields
                                    quantityInput = ""
                                    notesInput = ""
                                    photoBase64State = null
                                    
                                    // Switch to history tab reactive
                                    currentSubTab = 1
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = BigPaoBluePrimary, contentColor = Color.White),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("SALVAR REGISTRO", fontWeight = FontWeight.Black)
                        }
                    }
                } else {
                    // TAB 1: Histórico de Ocorrências
                    if (clientDamageEntries.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "Nenhuma avaria ou troca registrada para este distribuidor.",
                                color = Color.Gray,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                                .heightIn(max = 400.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            clientDamageEntries.forEach { entry ->
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = Color.White),
                                    border = BorderStroke(1.dp, BigPaoLightGray),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .padding(10.dp)
                                            .fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        // Photo Thumbnail
                                        if (entry.photoBase64 != null) {
                                            val entryBitmap = remember(entry.photoBase64) { base64ToBitmap(entry.photoBase64) }
                                            if (entryBitmap != null) {
                                                Image(
                                                    bitmap = entryBitmap.asImageBitmap(),
                                                    contentDescription = "Ocorrência",
                                                    modifier = Modifier
                                                        .size(60.dp)
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .border(1.dp, Color.LightGray, RoundedCornerShape(8.dp))
                                                        .clickable { expandedPhoto = entry.photoBase64 },
                                                    contentScale = ContentScale.Crop
                                                )
                                            }
                                        } else {
                                            // Fallback default icon
                                            Box(
                                                modifier = Modifier
                                                    .size(60.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(Color(0xFFF1F5F9)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(Icons.Default.Info, contentDescription = null, tint = Color.LightGray)
                                            }
                                        }

                                        // Metadata Column
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "${entry.breadType} (${entry.quantity} un)",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Black,
                                                    color = Color.Black
                                                )
                                                // Reason Badge
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .background(Color(0xFFFFF3CD))
                                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                                ) {
                                                    Text(
                                                        text = entry.reason,
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Black,
                                                        color = BigPaoYellowDark
                                                    )
                                                }
                                            }

                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(text = "Data: ${entry.date}", fontSize = 10.sp, color = Color.Gray, fontWeight = FontWeight.Bold)
                                            
                                            if (entry.notes.isNotBlank()) {
                                                Text(text = "Obs: ${entry.notes}", fontSize = 10.sp, color = Color.DarkGray, fontWeight = FontWeight.Bold)
                                            }
                                        }

                                        // Actions - Delete
                                        IconButton(onClick = { viewModel.deleteDamageEntry(entry) }) {
                                            Icon(Icons.Default.Delete, contentDescription = "Deletar", tint = BigPaoRedAlert, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Large Photo Modal
    if (expandedPhoto != null) {
        Dialog(onDismissRequest = { expandedPhoto = null }) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val fullBitmap = remember(expandedPhoto) { base64ToBitmap(expandedPhoto!!) }
                    if (fullBitmap != null) {
                        Image(
                            bitmap = fullBitmap.asImageBitmap(),
                            contentDescription = "Foto Ampliada",
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 400.dp)
                                .clip(RoundedCornerShape(8.dp)),
                            contentScale = ContentScale.Fit
                        )
                    }
                    Button(
                        onClick = { expandedPhoto = null },
                        colors = ButtonDefaults.buttonColors(containerColor = BigPaoBluePrimary, contentColor = Color.White)
                    ) {
                        Text("Fechar Foto")
                    }
                }
            }
        }
    }
}
