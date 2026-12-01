package com.example.mustika.ui.owner

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.mustika.data.*
import com.example.mustika.ui.components.MarketplaceStatusBadge
import com.example.mustika.ui.components.ProfileScreen
import com.example.mustika.ui.components.StatusChip
import com.example.mustika.ui.components.formatRupiah
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import kotlin.math.abs

private enum class OwnerTab(val label: String, val icon: ImageVector) {
    DASHBOARD("Dashboard", Icons.Default.Dashboard),
    REKONSILIASI("Rekonsiliasi", Icons.Default.AccountBalance),
    PENGGUNA("Pengguna", Icons.Default.Group),
    AKUN("Akun", Icons.Default.Person)
}

private val NavyGradient = Brush.linearGradient(listOf(Color(0xFF0D2F5A), Color(0xFF093163)))
private val NavyDark = Color(0xFF0D2F5A)
private val NavyMid = Color(0xFF104A80)
private val BgPage = Color(0xFFF1F5FA)

private fun statusColor(status: OrderStatus): Color = when (status) {
    OrderStatus.BELUM_DIPROSES, OrderStatus.PERLU_VALIDASI, OrderStatus.BERMASALAH -> Color(0xFFD97706)
    OrderStatus.DITERIMA -> Color(0xFF2563EB)
    OrderStatus.DIKEMAS, OrderStatus.SIAP_DIKEMAS, OrderStatus.SEDANG_DIKEMAS -> Color(0xFF7C3AED)
    OrderStatus.SIAP_KIRIM -> Color(0xFFEA580C)
    OrderStatus.DIKIRIM -> Color(0xFF16A34A)
    OrderStatus.DIBATALKAN -> Color(0xFFDC2626)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OwnerScreen(onLogout: () -> Unit) {
    var activeTab by remember { mutableStateOf(OwnerTab.DASHBOARD) }
    var selectedInvestigationRecord by remember { mutableStateOf<ReconciliationRecord?>(null) }
    var showAddUserDialog by remember { mutableStateOf(false) }
    var recFilterStatus by remember { mutableStateOf<ReconciliationStatus?>(null) }
    var recSearchQuery by remember { mutableStateOf("") }

    val orders = OrderRepository.orders
    val returns = OrderRepository.returns
    val reconciliation = OrderRepository.reconciliation
    val users = OrderRepository.users
    val products = OrderRepository.products
    val salesSummary = DummyData.salesSummary
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val currentUser = Session.currentUser

    var isLoading by remember { mutableStateOf(false) }
    var hasError by remember { mutableStateOf(false) }

    val selisihOrders = reconciliation.filter { it.matchStatus == ReconciliationStatus.SELISIH }
    val selisihAmount = selisihOrders.sumOf { it.difference }
    val returnAmount = returns.filter { it.status == ReturnStatus.MENUNGGU_BARANG }.sumOf { it.refundAmount }
    val overdueOrdersCount = orders.count { it.status != OrderStatus.DIKIRIM && it.isOverdue24h }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar(
                containerColor = Color.White,
                tonalElevation = 0.dp,
                modifier = Modifier
                    .border(1.dp, Color(0xFFE2EAF2), RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                    .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
            ) {
                OwnerTab.entries.forEach { tabItem ->
                    NavigationBarItem(
                        selected = activeTab == tabItem,
                        onClick = { activeTab = tabItem },
                        icon = { Icon(tabItem.icon, contentDescription = tabItem.label, modifier = Modifier.size(22.dp)) },
                        label = {
                            Text(tabItem.label,
                                fontWeight = if (activeTab == tabItem) FontWeight.Bold else FontWeight.Normal,
                                fontSize = 10.sp)
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Color.White,
                            unselectedIconColor = Color(0xFF8FA3BB),
                            selectedTextColor = NavyMid,
                            unselectedTextColor = Color(0xFF8FA3BB),
                            indicatorColor = NavyMid
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(BgPage)
        ) {
            if (isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = NavyMid)
                }
            } else if (hasError) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("⚠️ Gagal memuat data dashboard", fontWeight = FontWeight.Bold, color = Color(0xFFDC2626))
                        Button(
                            onClick = {
                                hasError = false
                                isLoading = true
                                scope.launch {
                                    delay(1000)
                                    isLoading = false
                                    snackbarHostState.showSnackbar("Data berhasil dimuat ulang.")
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = NavyMid)
                        ) { Text("Coba Lagi", color = Color.White) }
                    }
                }
            } else {
                when (activeTab) {
                    OwnerTab.DASHBOARD -> DashboardTab(
                        currentUser = currentUser?.name ?: "Hendra",
                        orders = orders,
                        returns = returns,
                        products = products,
                        salesSummary = salesSummary,
                        overdueOrdersCount = overdueOrdersCount,
                        selisihAmount = selisihAmount,
                        returnAmount = returnAmount,
                        onNavigateReconciliation = { activeTab = OwnerTab.REKONSILIASI },
                        onSendReminder = {
                            scope.launch { snackbarHostState.showSnackbar("Pengingat SLA telah dikirim ke Admin Gudang.") }
                        }
                    )
                    OwnerTab.REKONSILIASI -> RekonsiliasiTab(
                        reconciliation = reconciliation,
                        searchQuery = recSearchQuery,
                        onSearchChange = { recSearchQuery = it },
                        filterStatus = recFilterStatus,
                        onFilterChange = { recFilterStatus = it },
                        onInvestigate = { selectedInvestigationRecord = it },
                        onRunJob = {
                            val msg = OrderRepository.runReconciliationJob()
                            scope.launch { snackbarHostState.showSnackbar(msg) }
                        }
                    )
                    OwnerTab.PENGGUNA -> PenggunaTab(
                        users = users,
                        onAddUser = { showAddUserDialog = true },
                        onToggleStatus = { OrderRepository.toggleUserStatus(it) },
                        onUnlock = { uid ->
                            OrderRepository.unlockUser(uid)
                            scope.launch { snackbarHostState.showSnackbar("Akun berhasil dibuka.") }
                        }
                    )
                    OwnerTab.AKUN -> ProfileScreen(onLogout = onLogout)
                }
            }

            selectedInvestigationRecord?.let { rec ->
                InvestigationDialog(
                    rec = rec,
                    onDismiss = { selectedInvestigationRecord = null },
                    onResolve = { note ->
                        OrderRepository.resolveDiscrepancy(rec.orderSn, note)
                        selectedInvestigationRecord = null
                        scope.launch { snackbarHostState.showSnackbar("Status gudang #${rec.orderSn} diselaraskan.") }
                    },
                    onSaveNote = { note ->
                        OrderRepository.updateInvestigationNote(rec.orderSn, note)
                        selectedInvestigationRecord = null
                        scope.launch { snackbarHostState.showSnackbar("Catatan investigasi disimpan.") }
                    }
                )
            }

            if (showAddUserDialog) {
                AddUserDialog(
                    onDismiss = { showAddUserDialog = false },
                    onSave = { newUser ->
                        OrderRepository.addUser(newUser)
                        showAddUserDialog = false
                        scope.launch { snackbarHostState.showSnackbar("Pengguna \"${newUser.name}\" berhasil ditambahkan!") }
                    }
                )
            }
        }
    }
}

@Composable
private fun DashboardTab(
    currentUser: String,
    orders: List<Order>,
    returns: List<OrderReturn>,
    products: List<Product>,
    salesSummary: SalesSummary,
    overdueOrdersCount: Int,
    selisihAmount: Long,
    returnAmount: Long,
    onNavigateReconciliation: () -> Unit,
    onSendReminder: () -> Unit
) {
    val firstName = currentUser.split(" ").firstOrNull() ?: currentUser
    val hour = LocalDateTime.now().hour
    val greeting = when (hour) {
        in 4..10 -> "Selamat pagi"
        in 11..14 -> "Selamat siang"
        in 15..17 -> "Selamat sore"
        else -> "Selamat malam"
    }

    var selectedStatusModal by remember { mutableStateOf<OrderStatus?>(null) }
    var showLowStockModal by remember { mutableStateOf(false) }
    var selectedBarMonth by remember { mutableStateOf<Pair<String, Long>?>(null) }

    val lowStockProducts = products.filter { it.stock in 1..20 }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 80.dp)
    ) {
        // ─── HEADER & SAPAAN ───
        Box(modifier = Modifier.fillMaxWidth().background(NavyGradient)) {
            Column(
                modifier = Modifier.safeDrawingPadding().padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                    Column {
                        Text("$greeting,", color = Color.White.copy(alpha = 0.75f), fontSize = 12.sp)
                        Text(firstName, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                        Text("Dashboard Operasional Eksekutif", color = Color.White.copy(alpha = 0.75f), fontSize = 11.sp)
                    }
                    Surface(color = Color.White.copy(alpha = 0.18f), shape = RoundedCornerShape(12.dp)) {
                        Text("OWNER • PT MMA", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                    }
                }
            }
        }

        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            // ─── BANNER SLA ───
            if (overdueOrdersCount > 0) {
                Box(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                        .background(Brush.horizontalGradient(listOf(Color(0xFFD97706), Color(0xFFF59E0B)))).padding(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("⚠️", fontSize = 22.sp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Peringatan SLA: $overdueOrdersCount Pesanan > 24 Jam",
                                fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color.White)
                            Text("Harap instruksikan Admin Gudang segera memproses.", fontSize = 11.sp, color = Color.White.copy(alpha = 0.85f))
                        }
                        Button(
                            onClick = onSendReminder,
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFFD97706)),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text("Kirim Pengingat", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFFDDF3E4)).padding(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("✅", fontSize = 20.sp)
                        Column {
                            Text("Semua pesanan sesuai SLA", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF16A34A))
                            Text("Performa logistik gudang sangat optimal hari ini.", fontSize = 11.sp, color = Color(0xFF15803D))
                        }
                    }
                }
            }

            // ─── 1. ALUR DISTRIBUSI PESANAN ───
            Text("Alur Distribusi Pesanan", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = NavyMid)
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusStatCard("Total", "${orders.size}", Color(0xFF104A80), onClick = { selectedStatusModal = null })
                val standardStatuses = listOf(
                    OrderStatus.BELUM_DIPROSES,
                    OrderStatus.DITERIMA,
                    OrderStatus.DIKEMAS,
                    OrderStatus.SIAP_KIRIM,
                    OrderStatus.DIKIRIM
                )
                standardStatuses.forEach { st ->
                    val cnt = orders.count { it.status == st }
                    val col = statusColor(st)
                    StatusStatCard(st.label, "$cnt", col, onClick = { selectedStatusModal = st })
                }
            }

            // ─── 2. VALUASI RISIKO KEUANGAN ───
            Text("Valuasi Risiko Keuangan", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = NavyMid)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                // Dana Tertahan
                Box(modifier = Modifier.weight(1f).clip(RoundedCornerShape(16.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFFFFF1F2), Color(0xFFFFE4E6))))
                    .clickable(onClick = onNavigateReconciliation)
                    .padding(14.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("DANA TERTAHAN", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFFBE123C))
                            Text("⚠️", fontSize = 14.sp)
                        }
                        Text(formatRupiah(selisihAmount), fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, color = Color(0xFF9F1239))
                        Text("Selisih nilai pesanan & dana masuk Shopee", fontSize = 10.sp, color = Color(0xFFBE123C))
                    }
                }
                // Potensi Refund
                Box(modifier = Modifier.weight(1f).clip(RoundedCornerShape(16.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFFFEF3C7), Color(0xFFFDE68A))))
                    .clickable { selectedStatusModal = null }
                    .padding(14.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("POTENSI REFUND", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFFB45309))
                            Text("🔄", fontSize = 14.sp)
                        }
                        Text(formatRupiah(returnAmount), fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, color = Color(0xFF92400E))
                        Text("Total nilai klaim retur belum selesai", fontSize = 10.sp, color = Color(0xFFB45309))
                    }
                }
            }

            // ─── 3. KARTU RINGKASAN BARU ───
            val revThis = salesSummary.revenueThisMonth
            val growth = salesSummary.growthPercent
            val isGrowthPositive = growth >= 0

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Card(modifier = Modifier.weight(1f), colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(16.dp), elevation = CardDefaults.cardElevation(2.dp)) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Omzet Bulan Ini", fontSize = 11.sp, color = Color.Gray)
                        Text(formatRupiah(revThis), fontWeight = FontWeight.Bold, fontSize = 15.sp, color = NavyMid)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(if (isGrowthPositive) "📈 +$growth%" else "📉 $growth%", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = if (isGrowthPositive) Color(0xFF16A34A) else Color(0xFFDC2626))
                            Text("vs bulan lalu", fontSize = 10.sp, color = Color.Gray)
                        }
                    }
                }

                Card(modifier = Modifier.weight(1f).clickable { showLowStockModal = true }, colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(16.dp), elevation = CardDefaults.cardElevation(2.dp)) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Stok Menipis", fontSize = 11.sp, color = Color.Gray)
                        Text("${lowStockProducts.size} Produk", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color(0xFFD97706))
                        Text("Stok 1 - 20 pcs (Ketuk)", fontSize = 10.sp, color = Color(0xFFB45309))
                    }
                }
            }

            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(16.dp), elevation = CardDefaults.cardElevation(2.dp)) {
                Row(modifier = Modifier.padding(12.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("Sinkron Shopee Terakhir", fontSize = 11.sp, color = Color.Gray)
                        Text(OrderRepository.lastSyncTime, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = NavyMid)
                    }
                    Surface(color = Color(0xFFE8F4FD), shape = RoundedCornerShape(50)) {
                        Text("Mode Demo", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF10739E), modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp))
                    }
                }
            }

            // ─── 4. GRAFIK TREN PENJUALAN 6 BULAN ───
            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(16.dp), elevation = CardDefaults.cardElevation(3.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text("Tren Penjualan 6 Bulan", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text("Omzet akumulasi per bulan", fontSize = 11.sp, color = Color.Gray)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            val total6Months = salesSummary.monthlyTrend.sum()
                            Text(formatRupiah(total6Months), fontWeight = FontWeight.Bold, fontSize = 13.sp, color = NavyMid)
                            Text("Total 6 bulan", fontSize = 10.sp, color = Color.Gray)
                        }
                    }

                    val months = listOf("Mei", "Jun", "Jul", "Ags", "Sep", "Okt")
                    val maxVal = salesSummary.monthlyTrend.maxOrNull() ?: 1L

                    Row(modifier = Modifier.fillMaxWidth().height(110.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                        salesSummary.monthlyTrend.forEachIndexed { i, valAmount ->
                            val fraction = (valAmount.toFloat() / maxVal.toFloat()).coerceIn(0.15f, 1f)
                            val isLast = i == salesSummary.monthlyTrend.size - 1
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom,
                                modifier = Modifier.weight(1f).clickable { selectedBarMonth = months[i] to valAmount }
                            ) {
                                Text("Rp ${valAmount / 1_000_000}jt", fontSize = 8.sp, color = if (isLast) NavyMid else Color.Gray, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(2.dp))
                                Box(
                                    modifier = Modifier
                                        .width(26.dp)
                                        .fillMaxHeight(fraction)
                                        .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
                                        .background(if (isLast) Brush.verticalGradient(listOf(NavyMid, Color(0xFF2563EB))) else Brush.verticalGradient(listOf(Color(0xFF93C5FD), Color(0xFFBFDBFE))))
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(months.getOrElse(i) { "" }, fontSize = 9.sp, color = if (isLast) NavyMid else Color.Gray, fontWeight = if (isLast) FontWeight.Bold else FontWeight.Normal)
                                if (isLast) {
                                    Text("berjalan", fontSize = 7.sp, color = Color(0xFF16A34A), fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    selectedStatusModal?.let { st ->
        val matchedOrders = orders.filter { it.status == st }
        Dialog(onDismissRequest = { selectedStatusModal = null }) {
            Surface(shape = RoundedCornerShape(20.dp), color = Color.White, modifier = Modifier.fillMaxWidth().heightIn(max = 450.dp)) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Daftar Pesanan: ${st.label} (${matchedOrders.size})", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = NavyMid)
                        IconButton(onClick = { selectedStatusModal = null }) { Icon(Icons.Default.Close, contentDescription = null) }
                    }
                    HorizontalDivider()
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(matchedOrders, key = { it.orderSn }) { o ->
                            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FAFC)), shape = RoundedCornerShape(10.dp)) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("#${o.orderSn} • ${o.customerName}", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    Text("Kurir: ${o.courier} • Total: ${formatRupiah(o.total)}", fontSize = 11.sp, color = Color.Gray)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showLowStockModal) {
        Dialog(onDismissRequest = { showLowStockModal = false }) {
            Surface(shape = RoundedCornerShape(20.dp), color = Color.White, modifier = Modifier.fillMaxWidth().heightIn(max = 450.dp)) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Produk Stok Menipis (1 - 20 Pcs)", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color(0xFFD97706))
                        IconButton(onClick = { showLowStockModal = false }) { Icon(Icons.Default.Close, contentDescription = null) }
                    }
                    HorizontalDivider()
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(lowStockProducts, key = { it.id }) { p ->
                            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF3C7)), shape = RoundedCornerShape(10.dp)) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(p.name, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    Text("SKU: ${p.sku} • Stok: ${p.stock} Pcs", fontSize = 11.sp, color = Color(0xFFB45309), fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    selectedBarMonth?.let { (month, amt) ->
        Dialog(onDismissRequest = { selectedBarMonth = null }) {
            Surface(shape = RoundedCornerShape(16.dp), color = Color.White, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Detail Omzet Bulan $month", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = NavyMid)
                    Text(formatRupiah(amt), fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, color = Color(0xFF16A34A))
                    Text("Akumulasi omzet kotor penjualan seluruh toko pada bulan $month.", fontSize = 12.sp, color = Color.Gray, textAlign = TextAlign.Center)
                    Button(onClick = { selectedBarMonth = null }, colors = ButtonDefaults.buttonColors(containerColor = NavyMid), shape = RoundedCornerShape(10.dp)) {
                        Text("Tutup", color = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusStatCard(label: String, value: String, color: Color, onClick: () -> Unit) {
    Card(
        modifier = Modifier.clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = color)
            Text(label, fontSize = 10.sp, color = Color.Gray, maxLines = 1)
        }
    }
}

@Composable
private fun RekonsiliasiTab(
    reconciliation: List<ReconciliationRecord>,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    filterStatus: ReconciliationStatus?,
    onFilterChange: (ReconciliationStatus?) -> Unit,
    onInvestigate: (ReconciliationRecord) -> Unit,
    onRunJob: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxWidth().background(NavyGradient).safeDrawingPadding()) {
            Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("Audit Rekonsiliasi", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text("Komparasi Status Shopee vs Gudang", color = Color.White.copy(alpha = 0.8f), fontSize = 11.sp)
                    }
                    Button(onClick = onRunJob, colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.2f), contentColor = Color.White),
                        shape = RoundedCornerShape(10.dp), contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Audit Ulang", fontSize = 12.sp)
                    }
                }
            }
        }
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(value = searchQuery, onValueChange = onSearchChange, modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Cari Nomor Pesanan Shopee...") }, leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true, shape = RoundedCornerShape(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = filterStatus == null, onClick = { onFilterChange(null) },
                    label = { Text("Semua (${reconciliation.size})", fontSize = 11.sp) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = NavyMid, selectedLabelColor = Color.White))
                listOf(ReconciliationStatus.SESUAI to Color(0xFF16A34A), ReconciliationStatus.SELISIH to Color(0xFFDC2626), ReconciliationStatus.BELUM_DICEK to Color(0xFFD97706))
                    .forEach { (st, col) ->
                        val count = reconciliation.count { it.matchStatus == st }
                        FilterChip(selected = filterStatus == st, onClick = { onFilterChange(st) },
                            label = { Text("${st.label} ($count)", fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = col, selectedLabelColor = Color.White))
                    }
            }
        }
        val filteredRec = reconciliation.filter { rec ->
            val mq = searchQuery.isBlank() || rec.orderSn.contains(searchQuery, true)
            val ms = filterStatus == null || rec.matchStatus == filterStatus
            mq && ms
        }
        LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
            items(filteredRec, key = { it.orderSn }) { rec ->
                val (accentColor, bgColor) = when (rec.matchStatus) {
                    ReconciliationStatus.SESUAI -> Color(0xFF16A34A) to Color(0xFFF0FDF4)
                    ReconciliationStatus.SELISIH -> Color(0xFFDC2626) to Color(0xFFFFF1F2)
                    ReconciliationStatus.BELUM_DICEK -> Color(0xFFD97706) to Color(0xFFFEFCE8)
                }
                Card(modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = bgColor),
                    shape = RoundedCornerShape(14.dp),
                    elevation = CardDefaults.cardElevation(2.dp)) {
                    Row {
                        Box(modifier = Modifier.width(5.dp).fillMaxHeight().background(accentColor, RoundedCornerShape(topStart = 14.dp, bottomStart = 14.dp)))
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("#${rec.orderSn}", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Surface(color = accentColor.copy(alpha = 0.15f), shape = RoundedCornerShape(6.dp)) {
                                    Text(rec.statusLabel, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = accentColor,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp))
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Shopee: ${rec.marketplaceStatus}", fontSize = 12.sp, color = Color(0xFFEE4D2D), fontWeight = FontWeight.SemiBold)
                                Text("Gudang: ${rec.warehouseStatus?.label ?: "Belum"}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                            if (rec.diagnosis.isNotEmpty()) {
                                Text(rec.diagnosis, fontSize = 11.sp, color = if (rec.matchStatus == ReconciliationStatus.SELISIH) Color(0xFF9F1239) else Color.Gray)
                            }
                            if (rec.investigationNote.isNotEmpty()) {
                                Surface(color = Color.White.copy(alpha = 0.6f), shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(8.dp)) {
                                        Text("Catatan Investigasi:", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                        Text(rec.investigationNote, fontSize = 11.sp)
                                    }
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Nilai: ${formatRupiah(rec.orderValue)}", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                Button(onClick = { onInvestigate(rec) },
                                    colors = ButtonDefaults.buttonColors(containerColor = if (rec.matchStatus == ReconciliationStatus.SELISIH) Color(0xFFDC2626) else NavyMid),
                                    shape = RoundedCornerShape(10.dp), contentPadding = PaddingValues(horizontal = 12.dp, vertical = 5.dp)) {
                                    Text(if (rec.matchStatus == ReconciliationStatus.SELISIH) "Investigasi Selisih" else "Detail Rekonsiliasi", fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PenggunaTab(users: List<User>, onAddUser: () -> Unit, onToggleStatus: (String) -> Unit, onUnlock: (String) -> Unit) {
    Column(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxWidth().background(NavyGradient).safeDrawingPadding()) {
            Row(modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp).fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("Kelola Pengguna", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Text("Hak Akses Staf PT Mustika Makmur Abadi", color = Color.White.copy(alpha = 0.8f), fontSize = 11.sp)
                }
                Button(onClick = onAddUser, colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.2f), contentColor = Color.White),
                    shape = RoundedCornerShape(10.dp), contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)) {
                    Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Tambah Staf", fontSize = 12.sp)
                }
            }
        }
        LazyColumn(modifier = Modifier.fillMaxSize().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
            items(users, key = { it.id }) { user ->
                val (roleColor, roleBg) = when (user.role) {
                    Role.OWNER -> Color(0xFF104A80) to Color(0xFFDCEBFA)
                    Role.ADMIN_GUDANG -> Color(0xFFB45309) to Color(0xFFFEF3C7)
                    Role.MARKETPLACE -> Color(0xFFEE4D2D) to Color(0xFFFFE5E0)
                    else -> Color(0xFF64748B) to Color(0xFFF1F5F9)
                }
                val initials = user.name.split(" ").take(2).joinToString("") { it.first().uppercase() }
                val avatarColor = Color(user.name.hashCode().let { hash -> 0xFF000000.toLong() or ((abs(hash) % 0xAAAAAA + 0x555555).toLong()) }.toInt())

                Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(16.dp), elevation = CardDefaults.cardElevation(3.dp)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Box(modifier = Modifier.size(44.dp).clip(CircleShape).background(avatarColor.copy(alpha = 0.85f)), contentAlignment = Alignment.Center) {
                                    Text(initials, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                                }
                                Column {
                                    Text(user.name, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Text(user.email, fontSize = 11.sp, color = Color.Gray)
                                }
                            }
                            Surface(color = roleBg, shape = RoundedCornerShape(8.dp)) {
                                Text(user.role.label, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = roleColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                            }
                        }
                        Text("Login Terakhir: ${user.lastLogin}", fontSize = 11.sp, color = Color.Gray)
                        HorizontalDivider(color = Color(0xFFF1F5F9))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(if (user.isActive) "Aktif" else "Nonaktif", fontSize = 12.sp,
                                    color = if (user.isActive) Color(0xFF16A34A) else Color.Red, fontWeight = FontWeight.Medium)
                                Switch(checked = user.isActive, onCheckedChange = { onToggleStatus(user.id) },
                                    modifier = Modifier.scale(0.8f),
                                    colors = SwitchDefaults.colors(checkedTrackColor = Color(0xFF16A34A)))
                            }
                            if (user.isLocked) {
                                Button(onClick = { onUnlock(user.id) },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A)),
                                    shape = RoundedCornerShape(10.dp), contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp)) {
                                    Text("Buka Blokir", fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InvestigationDialog(
    rec: ReconciliationRecord,
    onDismiss: () -> Unit,
    onResolve: (String) -> Unit,
    onSaveNote: (String) -> Unit
) {
    var note by remember { mutableStateOf(rec.investigationNote) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(20.dp), color = Color.White, modifier = Modifier.fillMaxWidth().padding(4.dp)) {
            Column(modifier = Modifier.padding(20.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Investigasi #${rec.orderSn}", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = NavyMid)
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = null) }
                }
                HorizontalDivider()
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(modifier = Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFFFF1F2)).padding(12.dp)) {
                        Column {
                            Text("SHOPEE", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFFEE4D2D))
                            Text(rec.marketplaceStatus, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text("Nilai: ${formatRupiah(rec.orderValue)}", fontSize = 11.sp, color = Color.Gray)
                        }
                    }
                    Box(modifier = Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFEEF4FF)).padding(12.dp)) {
                        Column {
                            Text("GUDANG", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = NavyMid)
                            Text(rec.warehouseStatus?.label ?: "Belum Diproses", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text(rec.period, fontSize = 11.sp, color = Color.Gray)
                        }
                    }
                }
                Surface(
                    color = if (rec.matchStatus == ReconciliationStatus.SELISIH) Color(0xFFFFF1F2) else Color(0xFFDDF3E4),
                    shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("Akar Masalah:", fontWeight = FontWeight.Bold, fontSize = 11.sp,
                            color = if (rec.matchStatus == ReconciliationStatus.SELISIH) Color(0xFFBE123C) else Color(0xFF16A34A))
                        Text(rec.diagnosis, fontSize = 11.sp)
                    }
                }
                Text("Template Solusi Cepat:", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Telah dikonfirmasi fisik paket diserahkan ke kurir.", "Paket ditarik kembali / retur dari kurir.", "Menunggu verifikasi fisik di gudang.").forEach { template ->
                        SuggestionChip(onClick = { note = template }, label = { Text(template, fontSize = 10.sp) })
                    }
                }
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Catatan Investigasi") },
                    modifier = Modifier.fillMaxWidth(), minLines = 2, shape = RoundedCornerShape(10.dp))
                if (rec.matchStatus == ReconciliationStatus.SELISIH && rec.marketplaceStatus in listOf("COMPLETED", "SHIPPED")) {
                    Button(onClick = { onResolve(note.ifBlank { "Diselaraskan berdasarkan audit Shopee." }) },
                        modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A)),
                        shape = RoundedCornerShape(12.dp)) {
                        Text("1-Klik: Setarakan Gudang ke 'Dikirim'")
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Batal") }
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = { onSaveNote(note) }, colors = ButtonDefaults.buttonColors(containerColor = NavyMid), shape = RoundedCornerShape(10.dp)) {
                        Text("Simpan Catatan")
                    }
                }
            }
        }
    }
}

@Composable
private fun AddUserDialog(onDismiss: () -> Unit, onSave: (User) -> Unit) {
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var role by remember { mutableStateOf(Role.ADMIN_GUDANG) }
    var pin by remember { mutableStateOf("password") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(20.dp), color = Color.White, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(20.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(NavyGradient).padding(14.dp)) {
                    Text("Tambah Staf Baru (RBAC)", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color.White)
                }
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nama Lengkap") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(10.dp))
                OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Alamat Email") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(10.dp))
                OutlinedTextField(value = pin, onValueChange = { pin = it }, label = { Text("Password Akun") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(10.dp))
                Text("Pilih Hak Akses Peran:", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                listOf(
                    Triple(Role.OWNER, Icons.Default.Stars, Color(0xFF104A80)),
                    Triple(Role.ADMIN_GUDANG, Icons.Default.Inventory, Color(0xFFB45309)),
                    Triple(Role.MARKETPLACE, Icons.Default.Storefront, Color(0xFFEE4D2D))
                ).forEach { (r, icon, col) ->
                    Surface(
                        modifier = Modifier.fillMaxWidth().clickable { role = r },
                        color = if (role == r) col.copy(alpha = 0.1f) else Color(0xFFF8FAFC),
                        shape = RoundedCornerShape(10.dp),
                        border = if (role == r) BorderStroke(1.5.dp, col) else null
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = role == r, onClick = { role = r })
                            Icon(icon, contentDescription = null, tint = col, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(r.label, fontSize = 13.sp, fontWeight = if (role == r) FontWeight.Bold else FontWeight.Normal, color = if (role == r) col else Color.DarkGray)
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Batal") }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val newUser = User(id = "U" + System.currentTimeMillis().toString().takeLast(3), name = name.ifBlank { "Staf Baru" },
                                email = email.ifBlank { "staf@mustika.test" }, role = role, pin = pin.ifBlank { "password" }, isActive = true)
                            onSave(newUser)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = NavyMid), shape = RoundedCornerShape(10.dp)
                    ) { Text("Simpan Staf") }
                }
            }
        }
    }
}
