package com.example.mustika.ui.marketplace

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.AssignmentReturn
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.mustika.data.Order
import com.example.mustika.data.OrderRepository
import com.example.mustika.data.OrderReturn
import com.example.mustika.data.OrderStatus
import com.example.mustika.data.Product
import com.example.mustika.data.ReturnStatus
import com.example.mustika.data.Session
import com.example.mustika.data.SyncLogRecord
import com.example.mustika.ui.components.MarketplaceStatusBadge
import com.example.mustika.ui.components.ProfileScreen
import com.example.mustika.ui.components.StatusChip
import com.example.mustika.ui.components.formatRupiah
import kotlinx.coroutines.launch

private enum class MarketplaceTab(val label: String, val icon: ImageVector) {
    SINKRONISASI("Sinkronisasi", Icons.Default.Sync),
    PRODUK("Produk", Icons.Default.Inventory),
    RETUR("Retur", Icons.AutoMirrored.Filled.AssignmentReturn),
    AKUN("Akun", Icons.Default.Person)
}

private val ShopeeRed = Color(0xFFEE4D2D)
private val ShopeeOrange = Color(0xFFFF7849)
private val ShopeeGradient = Brush.linearGradient(listOf(ShopeeRed, ShopeeOrange))
private val BgPage = Color(0xFFF8F9FA)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MarketplaceScreen(onLogout: () -> Unit) {
    var activeTab by remember { mutableStateOf(MarketplaceTab.SINKRONISASI) }
    var syncSubTab by remember { mutableStateOf(0) }
    var selectedPayloadLog by remember { mutableStateOf<SyncLogRecord?>(null) }
    var productSearchQuery by remember { mutableStateOf("") }
    var selectedCategoryFilter by remember { mutableStateOf("Semua") }

    val products = OrderRepository.products
    val orders = OrderRepository.orders
    val syncLogs = OrderRepository.syncLogs
    val returns = OrderRepository.returns
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val clipboardManager = LocalClipboardManager.current
    val currentUser = Session.currentUser

    val isSyncing = OrderRepository.isSyncing

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar(
                containerColor = Color.White,
                tonalElevation = 0.dp,
                modifier = Modifier
                    .border(1.dp, Color(0xFFEEEEEE), RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                    .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
            ) {
                MarketplaceTab.entries.forEach { tabItem ->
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
                            unselectedIconColor = Color(0xFF9CA3AF),
                            selectedTextColor = ShopeeRed,
                            unselectedTextColor = Color(0xFF9CA3AF),
                            indicatorColor = ShopeeRed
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
            when (activeTab) {
                MarketplaceTab.SINKRONISASI -> SinkronisasiTab(
                    currentUser = currentUser?.name ?: "Admin Marketplace",
                    orders = orders,
                    syncLogs = syncLogs,
                    returns = returns,
                    syncSubTab = syncSubTab,
                    onSubTabChange = { syncSubTab = it },
                    isSyncing = isSyncing,
                    onSync = {
                        scope.launch {
                            val msg = OrderRepository.syncFromMarketplaceFull()
                            snackbarHostState.showSnackbar(msg)
                        }
                    },
                    onRetryLog = { logId ->
                        OrderRepository.retrySyncLog(logId)
                        scope.launch { snackbarHostState.showSnackbar("Berhasil menyinkronkan ulang data!") }
                    },
                    onInspectPayload = { selectedPayloadLog = it },
                    onNavigateRetur = { activeTab = MarketplaceTab.RETUR }
                )

                MarketplaceTab.PRODUK -> ProdukTab(
                    products = products,
                    searchQuery = productSearchQuery,
                    onSearchChange = { productSearchQuery = it },
                    categoryFilter = selectedCategoryFilter,
                    onCategoryChange = { selectedCategoryFilter = it }
                )

                MarketplaceTab.RETUR -> ReturMarketplaceTab(returns = returns)
                MarketplaceTab.AKUN -> ProfileScreen(onLogout = onLogout)
            }

            // JSON Payload Dialog
            selectedPayloadLog?.let { log ->
                Dialog(onDismissRequest = { selectedPayloadLog = null }) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color(0xFF1E293B),
                        modifier = Modifier.fillMaxWidth().padding(8.dp)
                    ) {
                        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Default.Terminal, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(18.dp))
                                    Text("Payload JSON Inspector", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                }
                                IconButton(onClick = { selectedPayloadLog = null }) {
                                    Icon(Icons.Default.Close, contentDescription = null, tint = Color.White)
                                }
                            }

                            Text(
                                text = "Job: ${log.jobName} (${log.time})",
                                fontSize = 11.sp,
                                color = Color.LightGray
                            )

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 280.dp)
                                    .background(Color(0xFF0F172A), RoundedCornerShape(10.dp))
                                    .verticalScroll(rememberScrollState())
                                    .padding(12.dp)
                            ) {
                                Text(
                                    text = log.rawPayload,
                                    color = Color(0xFF38BDF8),
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        clipboardManager.setText(AnnotatedString(log.rawPayload))
                                        scope.launch { snackbarHostState.showSnackbar("Payload JSON berhasil disalin!") }
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Salin JSON", fontSize = 12.sp)
                                }
                                Spacer(Modifier.width(8.dp))
                                Button(
                                    onClick = { selectedPayloadLog = null },
                                    colors = ButtonDefaults.buttonColors(containerColor = ShopeeRed),
                                    shape = RoundedCornerShape(10.dp)
                                ) { Text("Tutup", fontSize = 12.sp) }
                            }
                        }
                    }
                }
            }


        }
    }
}

@Composable
private fun SinkronisasiTab(
    currentUser: String,
    orders: List<Order>,
    syncLogs: List<SyncLogRecord>,
    returns: List<OrderReturn>,
    syncSubTab: Int,
    onSubTabChange: (Int) -> Unit,
    isSyncing: Boolean,
    onSync: () -> Unit,
    onRetryLog: (String) -> Unit,
    onInspectPayload: (SyncLogRecord) -> Unit,
    onNavigateRetur: () -> Unit
) {
    var orderSearchQuery by remember { mutableStateOf("") }

    val activeTrackingCount = orders.count { it.trackingNumber.isNotEmpty() && it.status != OrderStatus.DIKIRIM }
    val activeReturnsCount = returns.count { it.status == ReturnStatus.MENUNGGU_BARANG }

    Column(modifier = Modifier.fillMaxSize()) {
        // ─── GRADIENT HEADER (MODE DEMO) ───
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(ShopeeGradient)
                .safeDrawingPadding()
        ) {
            Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Integrasi Shopee Marketplace", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)

                        // 1. Honest Demo Badge (MODE DEMO)
                        Surface(color = Color.White.copy(alpha = 0.22f), shape = RoundedCornerShape(20.dp)) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(Color(0xFF4ADE80)))
                                Text("MODE DEMO", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    Text("PT Mustika Makmur Abadi • Data Shopee disimulasikan", color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp)
                    Text("Terakhir sinkron: ${OrderRepository.lastSyncTime}", color = Color.White.copy(alpha = 0.75f), fontSize = 10.sp)
                }

                // 2. Functional Sync Button
                Button(
                    onClick = onSync,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = ShopeeRed),
                    shape = RoundedCornerShape(12.dp),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp),
                    enabled = !isSyncing
                ) {
                    if (isSyncing) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = ShopeeRed, strokeWidth = 2.dp)
                        Spacer(Modifier.width(10.dp))
                        Text("Sedang Menarik Data Shopee...", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    } else {
                        Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Sinkronisasi Shopee Sekarang", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }

        // ─── DYNAMIC STAT CARDS ───
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SyncStatCard("Total Pesanan", "${orders.size}", Color(0xFF2563EB), "📦", Modifier.weight(1f).clickable { onSubTabChange(1) })
            SyncStatCard("Resi Aktif", "$activeTrackingCount", Color(0xFF16A34A), "🚚", Modifier.weight(1f).clickable { onSubTabChange(1) })
            SyncStatCard("Retur Aktif", "$activeReturnsCount", Color(0xFFEA580C), "🔄", Modifier.weight(1f).clickable { onNavigateRetur() })
        }

        // ─── SECONDARY TAB ROW ───
        SecondaryTabRow(selectedTabIndex = syncSubTab, containerColor = Color.White, contentColor = ShopeeRed) {
            Tab(selected = syncSubTab == 0, onClick = { onSubTabChange(0) },
                text = { Text("Log Sinkronisasi (${syncLogs.size})", fontWeight = FontWeight.SemiBold, fontSize = 12.sp) })
            Tab(selected = syncSubTab == 1, onClick = { onSubTabChange(1) },
                text = { Text("Pesanan Tersinkron (${orders.size})", fontWeight = FontWeight.SemiBold, fontSize = 12.sp) })
        }

        if (syncSubTab == 0) {
            // Logs List
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(syncLogs, key = { it.id }) { log ->
                    val isSuccess = log.result == "SUCCESS"
                    val accentColor = if (isSuccess) Color(0xFF16A34A) else Color(0xFFDC2626)
                    val bgTint = if (isSuccess) Color(0xFFF0FDF4) else Color(0xFFFFF1F2)

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = bgTint),
                        shape = RoundedCornerShape(14.dp),
                        elevation = CardDefaults.cardElevation(2.dp)
                    ) {
                        Row {
                            Box(modifier = Modifier.width(5.dp).fillMaxHeight().background(accentColor, RoundedCornerShape(topStart = 14.dp, bottomStart = 14.dp)))
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(log.jobName, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF104A80))
                                    Surface(color = if (isSuccess) Color(0xFFDDF3E4) else Color(0xFFFEE2E2), shape = RoundedCornerShape(6.dp)) {
                                        Text(log.result, color = accentColor, fontWeight = FontWeight.Bold, fontSize = 10.sp,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                                    }
                                }

                                Text(log.message, fontSize = 12.sp)

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("🕒 ${log.time} • ${log.durationMs} ms (${log.newCount} baru, ${log.updatedCount} update)", fontSize = 10.sp, color = Color.Gray)

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (log.isFailed) {
                                            OutlinedButton(
                                                onClick = { onRetryLog(log.id) },
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                                shape = RoundedCornerShape(8.dp),
                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFDC2626))
                                            ) {
                                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(12.dp))
                                                Spacer(Modifier.width(3.dp))
                                                Text("Coba Lagi", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                            }
                                            Spacer(Modifier.width(6.dp))
                                        }

                                        if (log.rawPayload.isNotEmpty()) {
                                            TextButton(onClick = { onInspectPayload(log) }, contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)) {
                                                Icon(Icons.Default.Code, contentDescription = null, modifier = Modifier.size(14.dp), tint = ShopeeRed)
                                                Spacer(Modifier.width(3.dp))
                                                Text("JSON", fontSize = 10.sp, color = ShopeeRed, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Synchronized Orders Tab
            Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = orderSearchQuery,
                    onValueChange = { orderSearchQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Cari nomor pesanan atau pembeli...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )

                val filteredOrders = orders.filter { ord ->
                    orderSearchQuery.isBlank() ||
                            ord.orderSn.contains(orderSearchQuery, true) ||
                            ord.customerName.contains(orderSearchQuery, true)
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    if (filteredOrders.isEmpty()) {
                        item {
                            Box(modifier = Modifier.fillMaxWidth().padding(top = 50.dp), contentAlignment = Alignment.Center) {
                                Text("Belum ada pesanan tersinkron.", color = Color.Gray, fontSize = 13.sp)
                            }
                        }
                    } else {
                        items(filteredOrders, key = { it.orderSn }) { order ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = Color.White),
                                shape = RoundedCornerShape(14.dp),
                                elevation = CardDefaults.cardElevation(2.dp)
                            ) {
                                Row {
                                    Box(modifier = Modifier.width(5.dp).fillMaxHeight().background(ShopeeRed, RoundedCornerShape(topStart = 14.dp, bottomStart = 14.dp)))
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("#${order.orderSn}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                            MarketplaceStatusBadge(order.marketplaceStatus)
                                        }
                                        Text("Pembeli: ${order.customerName}", fontSize = 12.sp)
                                        Text("${order.courier} • Resi: ${order.trackingNumber}", fontSize = 11.sp, color = Color.Gray)
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            StatusChip(order.status)
                                            Text(formatRupiah(order.total), fontWeight = FontWeight.Bold, color = ShopeeRed, fontSize = 14.sp)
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
}

@Composable
private fun ProdukTab(
    products: List<Product>,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    categoryFilter: String,
    onCategoryChange: (String) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxWidth().background(ShopeeGradient).safeDrawingPadding()) {
            Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Katalog Produk (Hanya-Lihat)", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text("Pengelolaan data produk dikelola oleh Admin Menu Toko.", color = Color.White.copy(alpha = 0.8f), fontSize = 11.sp)
            }
        }

        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Cari nama atau SKU...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Semua", "Yummy Bites", "Beras Premium").forEach { cat ->
                    FilterChip(
                        selected = categoryFilter == cat,
                        onClick = { onCategoryChange(cat) },
                        label = { Text(cat, fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ShopeeRed, selectedLabelColor = Color.White)
                    )
                }
            }
        }

        val filteredProducts = products.filter { prod ->
            val ms = searchQuery.isBlank() || prod.name.contains(searchQuery, true) || prod.sku.contains(searchQuery, true)
            val mc = categoryFilter == "Semua" || prod.category.equals(categoryFilter, true)
            ms && mc
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            items(filteredProducts, key = { it.id }) { prod ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(14.dp),
                    elevation = CardDefaults.cardElevation(2.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(prod.name, fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.weight(1f))
                            Surface(color = Color(0xFFF1F5F9), shape = RoundedCornerShape(6.dp)) {
                                Text(prod.sku, fontSize = 10.sp, color = Color.Gray, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                            }
                        }
                        Text("Kategori: ${prod.category} • Berat: ${prod.weight}g", fontSize = 11.sp, color = Color.Gray)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(formatRupiah(prod.price.toLong()), fontWeight = FontWeight.Bold, color = ShopeeRed, fontSize = 14.sp)
                            Text("Stok: ${prod.stock} Pcs", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = if (prod.stock < 10) Color(0xFFDC2626) else Color(0xFF16A34A))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReturMarketplaceTab(returns: List<OrderReturn>) {
    Column(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxWidth().background(ShopeeGradient).safeDrawingPadding()) {
            Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
                Text("Klaim Retur Pembeli", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text("Daftar klaim pengembalian dana & komplain pembeli Shopee", color = Color.White.copy(alpha = 0.8f), fontSize = 11.sp)
            }
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            items(returns, key = { it.id }) { ret ->
                val physBgColor = when (ret.physicalStatus) {
                    "diterima_baik" -> Color(0xFFDDF3E4) to Color(0xFF16A34A)
                    "diterima_rusak" -> Color(0xFFFEE2E2) to Color(0xFFDC2626)
                    else -> Color(0xFFFEF3C7) to Color(0xFFD97706)
                }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(14.dp),
                    elevation = CardDefaults.cardElevation(2.dp)
                ) {
                    Row {
                        Box(modifier = Modifier.width(5.dp).fillMaxHeight().background(ShopeeRed, RoundedCornerShape(topStart = 14.dp, bottomStart = 14.dp)))
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Retur #${ret.shopeeReturnSn}", fontWeight = FontWeight.Bold, color = ShopeeRed)
                                Surface(color = Color(0xFFFFF1F2), shape = RoundedCornerShape(6.dp)) {
                                    Text("Shopee: ${ret.shopeeStatus}", fontSize = 10.sp, fontWeight = FontWeight.Bold,
                                        color = Color(0xFFBE123C), modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                }
                            }
                            Text("Ref Order: #${ret.orderSn}", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            Text("Alasan: \"${ret.reason}\"", fontSize = 12.sp)
                            Text("Nilai Klaim: ${formatRupiah(ret.refundAmount)}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = ShopeeRed)
                            HorizontalDivider(color = Color(0xFFF1F5F9))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Status Fisik Gudang →", fontSize = 11.sp, color = Color.Gray)
                                Surface(color = physBgColor.first, shape = RoundedCornerShape(6.dp)) {
                                    Text(ret.physicalStatusLabel, fontSize = 11.sp, fontWeight = FontWeight.Bold,
                                        color = physBgColor.second, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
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
private fun SyncStatCard(title: String, value: String, accentColor: Color, icon: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(14.dp),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(title, fontSize = 11.sp, color = Color.Gray, fontWeight = FontWeight.Medium)
                Text(icon, fontSize = 14.sp)
            }
            Text(value, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = accentColor)
        }
    }
}


