package com.example.mustika.ui.gudang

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
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import coil.compose.AsyncImage
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.mustika.R
import com.example.mustika.data.Order
import com.example.mustika.data.OrderRepository
import com.example.mustika.data.OrderReturn
import com.example.mustika.data.OrderStatus
import com.example.mustika.data.ReturnStatus
import com.example.mustika.data.ReturnType
import com.example.mustika.data.Session
import com.example.mustika.ui.components.MarketplaceStatusBadge
import com.example.mustika.ui.components.ProfileScreen
import com.example.mustika.ui.components.StatusChip
import com.example.mustika.ui.components.formatRupiah
import com.example.mustika.ui.components.rememberNow
import com.example.mustika.ui.components.slaState
import java.time.format.DateTimeFormatter

private enum class GudangTab(val label: String, val icon: ImageVector) {
    FULFILLMENT("Fulfillment", Icons.Default.Inventory),
    RETUR("Retur", Icons.Default.Autorenew),
    AUDIT_TRAIL("Audit Log", Icons.AutoMirrored.Filled.Assignment),
    AKUN("Akun", Icons.Default.Person)
}

private val NavyGradient = Brush.linearGradient(listOf(Color(0xFF0D2F5A), Color(0xFF1A5FB4)))
private val NavyDark = Color(0xFF0D2F5A)
private val NavyMid = Color(0xFF104A80)
private val AccentBlue = Color(0xFF2563EB)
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
fun GudangScreen(
    onOpenOrder: (String) -> Unit,
    onScan: () -> Unit,
    onLogout: () -> Unit
) {
    var activeTab by remember { mutableStateOf(GudangTab.FULFILLMENT) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedStatusFilter by remember { mutableStateOf<OrderStatus?>(null) }
    var quickDateFilter by remember { mutableStateOf("Semua") }

    val selectedOrderIds = remember { mutableStateListOf<String>() }
    var packingSlipOrder by remember { mutableStateOf<Order?>(null) }
    var verifyReturnItem by remember { mutableStateOf<OrderReturn?>(null) }
    var confirmStatusTarget by remember { mutableStateOf<Pair<String, OrderStatus>?>(null) }

    val orders = OrderRepository.orders
    val returns = OrderRepository.returns
    val logs = OrderRepository.logs
    val currentUser = Session.currentUser
    val now = rememberNow()
    val snackbarHostState = remember { SnackbarHostState() }

    val filteredOrders = orders.filter { order ->
        val matchesSearch = searchQuery.isBlank() ||
                order.orderSn.contains(searchQuery, true) ||
                order.trackingNumber.contains(searchQuery, true) ||
                order.customerName.contains(searchQuery, true)
        val matchesStatus = selectedStatusFilter == null || order.status == selectedStatusFilter
        val matchesDate = when (quickDateFilter) {
            "Hari Ini" -> order.orderDate.toLocalDate().isEqual(now.toLocalDate())
            "Bulan Ini" -> order.orderDate.month == now.month && order.orderDate.year == now.year
            "3 Bulan" -> order.orderDate.isAfter(now.minusMonths(3))
            "6 Bulan" -> order.orderDate.isAfter(now.minusMonths(6))
            else -> true
        }
        matchesSearch && matchesStatus && matchesDate
    }

    val overdueCount = orders.count { it.status != OrderStatus.DIKIRIM && it.isOverdue24h }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar(
                containerColor = Color.White,
                tonalElevation = 0.dp,
                modifier = Modifier
                    .border(BorderStroke(1.dp, Color(0xFFE2EAF2)), RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                    .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
            ) {
                GudangTab.entries.forEach { tabItem ->
                    NavigationBarItem(
                        selected = activeTab == tabItem,
                        onClick = { activeTab = tabItem },
                        icon = {
                            Icon(tabItem.icon, contentDescription = tabItem.label,
                                modifier = Modifier.size(22.dp))
                        },
                        label = {
                            Text(tabItem.label,
                                fontWeight = if (activeTab == tabItem) FontWeight.Bold else FontWeight.Normal,
                                fontSize = 10.sp)
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Color.White,
                            unselectedIconColor = Color(0xFF8FA3BB),
                            selectedTextColor = AccentBlue,
                            unselectedTextColor = Color(0xFF8FA3BB),
                            indicatorColor = AccentBlue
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
                GudangTab.FULFILLMENT -> FulfillmentTab(
                    currentUser = currentUser?.name ?: "Staf Gudang",
                    orders = orders,
                    filteredOrders = filteredOrders,
                    overdueCount = overdueCount,
                    searchQuery = searchQuery,
                    onSearchChange = { searchQuery = it },
                    selectedStatusFilter = selectedStatusFilter,
                    onStatusFilterChange = { selectedStatusFilter = it },
                    quickDateFilter = quickDateFilter,
                    onDateFilterChange = { quickDateFilter = it },
                    selectedOrderIds = selectedOrderIds,
                    onOpenOrder = onOpenOrder,
                    onPackingSlip = { packingSlipOrder = it },
                    onRequestStatusChange = { sn, target -> confirmStatusTarget = sn to target }
                )

                GudangTab.RETUR -> ReturTab(returns = returns, onVerify = { verifyReturnItem = it })
                GudangTab.AUDIT_TRAIL -> AuditTrailTab(logs = logs)
                GudangTab.AKUN -> ProfileScreen(onLogout = onLogout)
            }

            packingSlipOrder?.let { order ->
                PackingSlipDialog(order = order, onDismiss = { packingSlipOrder = null })
            }

            verifyReturnItem?.let { ret ->
                VerifyReturnDialog(
                    ret = ret,
                    onDismiss = { verifyReturnItem = null },
                    onSave = { newStatus, note ->
                        OrderRepository.updateReturnVerification(
                            ret.id, newStatus, note,
                            currentUser?.name ?: "Budi Gudang Demo"
                        )
                        verifyReturnItem = null
                    }
                )
            }

            confirmStatusTarget?.let { (sn, target) ->
                AlertDialog(
                    onDismissRequest = { confirmStatusTarget = null },
                    title = { Text(stringResource(R.string.confirm_status_title), fontWeight = FontWeight.Bold) },
                    text = { Text("Apakah Anda yakin ingin mengubah status pesanan #$sn menjadi \"${target.label}\"?") },
                    confirmButton = {
                        Button(
                            onClick = {
                                OrderRepository.updateStatus(sn, target)
                                confirmStatusTarget = null
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = NavyMid)
                        ) { Text("Ya, Lanjutkan") }
                    },
                    dismissButton = {
                        OutlinedButton(onClick = { confirmStatusTarget = null }) { Text("Batal") }
                    }
                )
            }
        }
    }
}

@Composable
private fun FulfillmentTab(
    currentUser: String,
    orders: List<Order>,
    filteredOrders: List<Order>,
    overdueCount: Int,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    selectedStatusFilter: OrderStatus?,
    onStatusFilterChange: (OrderStatus?) -> Unit,
    quickDateFilter: String,
    onDateFilterChange: (String) -> Unit,
    selectedOrderIds: MutableList<String>,
    onOpenOrder: (String) -> Unit,
    onPackingSlip: (Order) -> Unit,
    onRequestStatusChange: (String, OrderStatus) -> Unit
) {
    val now = rememberNow()

    Column(modifier = Modifier.fillMaxSize()) {
        // ─── GRADIENT HEADER ───
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(NavyGradient)
        ) {
            Column(
                modifier = Modifier
                    .safeDrawingPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Halo, ${currentUser.split(" ").first()}! 👋",
                            color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
                        Text("Modul Gudang & Fulfillment",
                            color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                }

                // Search
                Surface(
                    color = Color.White.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Search, contentDescription = null,
                            tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        BasicSearchField(
                            value = searchQuery,
                            onValueChange = onSearchChange,
                            placeholder = "Cari pesanan, resi, pembeli...",
                            modifier = Modifier.weight(1f)
                        )
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }, modifier = Modifier.size(18.dp)) {
                                Icon(Icons.Default.Close, contentDescription = null,
                                    tint = Color.White, modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                }

                // Quick Stats Row (Dynamic Counts)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MiniStatChip("Total", "${orders.size}", Color(0xFF60A5FA))
                    MiniStatChip("Belum", "${orders.count { it.status == OrderStatus.BELUM_DIPROSES }}", Color(0xFFD97706))
                    MiniStatChip("Diterima", "${orders.count { it.status == OrderStatus.DITERIMA }}", Color(0xFF2563EB))
                    MiniStatChip("Dikemas", "${orders.count { it.status == OrderStatus.DIKEMAS }}", Color(0xFF7C3AED))
                    MiniStatChip("Kirim", "${orders.count { it.status == OrderStatus.SIAP_KIRIM }}", Color(0xFFEA580C))
                    MiniStatChip("Selesai", "${orders.count { it.status == OrderStatus.DIKIRIM }}", Color(0xFF16A34A))
                }
            }
        }

        // ─── FILTER BAR ───
        Surface(color = Color.White, shadowElevation = 2.dp) {
            Column(modifier = Modifier.padding(vertical = 8.dp)) {
                var showDateDropdown by remember { mutableStateOf(false) }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Periode:", fontSize = 12.sp, color = Color.DarkGray, fontWeight = FontWeight.Bold)

                    Box {
                        Surface(
                            onClick = { showDateDropdown = true },
                            color = AccentBlue,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(quickDateFilter, fontSize = 12.sp, color = Color.White, fontWeight = FontWeight.Bold)
                                Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                        }

                        DropdownMenu(
                            expanded = showDateDropdown,
                            onDismissRequest = { showDateDropdown = false }
                        ) {
                            listOf("Semua", "Hari Ini", "Bulan Ini", "3 Bulan", "6 Bulan").forEach { option ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            option,
                                            fontSize = 13.sp,
                                            fontWeight = if (quickDateFilter == option) FontWeight.Bold else FontWeight.Normal,
                                            color = if (quickDateFilter == option) AccentBlue else Color.Unspecified
                                        )
                                    },
                                    onClick = {
                                        onDateFilterChange(option)
                                        showDateDropdown = false
                                    }
                                )
                            }
                        }
                    }
                }

                // Status Filter Chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = selectedStatusFilter == null,
                        onClick = { onStatusFilterChange(null) },
                        label = { Text("Semua (${orders.size})", fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NavyMid,
                            selectedLabelColor = Color.White
                        )
                    )
                    val standardStatuses = listOf(
                        OrderStatus.BELUM_DIPROSES,
                        OrderStatus.DITERIMA,
                        OrderStatus.DIKEMAS,
                        OrderStatus.SIAP_KIRIM,
                        OrderStatus.DIKIRIM
                    )
                    standardStatuses.forEach { st ->
                        val count = orders.count { it.status == st }
                        FilterChip(
                            selected = selectedStatusFilter == st,
                            onClick = { onStatusFilterChange(st) },
                            label = { Text("${st.label} ($count)", fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = statusColor(st),
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
            }
        }

        // ─── SLA ALERT ───
        if (overdueCount > 0) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xFFDC2626), Color(0xFFEA580C))))
                    .padding(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("⚠️", fontSize = 22.sp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("SLA Terlampaui: $overdueCount Pesanan > 24 Jam",
                            fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color.White)
                        Text("Segera kemas dan serahkan ke kurir untuk menghindari penalti.",
                            fontSize = 11.sp, color = Color.White.copy(alpha = 0.85f))
                    }
                }
            }
        }

        // Select All Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = selectedOrderIds.size == filteredOrders.size && filteredOrders.isNotEmpty(),
                    onCheckedChange = { checked ->
                        selectedOrderIds.clear()
                        if (checked) selectedOrderIds.addAll(filteredOrders.map { it.orderSn })
                    }
                )
                Text("Pilih Semua (${filteredOrders.size})", fontSize = 12.sp, fontWeight = FontWeight.Medium)
            }
            if (selectedOrderIds.isNotEmpty()) {
                TextButton(onClick = { selectedOrderIds.clear() }) {
                    Text("Batal (${selectedOrderIds.size})", fontSize = 12.sp, color = Color(0xFFDC2626))
                }
            }
        }

        // Orders List
        Box(modifier = Modifier.weight(1f)) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp),
                contentPadding = PaddingValues(bottom = if (selectedOrderIds.isNotEmpty()) 110.dp else 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (filteredOrders.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(top = 50.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("📭", fontSize = 36.sp)
                                Spacer(Modifier.height(8.dp))
                                Text("Belum ada pesanan.", color = Color.Gray, fontSize = 13.sp)
                            }
                        }
                    }
                } else {
                    items(filteredOrders, key = { it.orderSn }) { order ->
                        val isSelected = selectedOrderIds.contains(order.orderSn)
                        WarehouseOrderCard(
                            order = order,
                            isSelected = isSelected,
                            now = now,
                            onToggleSelect = {
                                if (isSelected) selectedOrderIds.remove(order.orderSn)
                                else selectedOrderIds.add(order.orderSn)
                            },
                            onAdvance = {
                                val next = order.status.next()
                                if (next != null) onRequestStatusChange(order.orderSn, next)
                            },
                            onPrintPackingSlip = { onPackingSlip(order) },
                            onOpenDetail = { onOpenOrder(order.orderSn) }
                        )
                    }
                }
            }

            // Floating Bulk Action Bar with validation
            if (selectedOrderIds.isNotEmpty()) {
                val selectedOrdersList = orders.filter { selectedOrderIds.contains(it.orderSn) }
                val firstStatus = selectedOrdersList.firstOrNull()?.status
                val allSameStatus = selectedOrdersList.all { it.status == firstStatus }

                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(12.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(NavyGradient)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("${selectedOrderIds.size} dipilih",
                                fontWeight = FontWeight.Bold, color = Color.White, fontSize = 14.sp)
                            Text(if (allSameStatus) "Aksi Massal" else "⚠️ Status harus sama", color = if (allSameStatus) Color.White.copy(alpha = 0.7f) else Color(0xFFFCD34D), fontSize = 11.sp)
                        }
                        if (allSameStatus && firstStatus != null) {
                            val nextTarget = firstStatus.next()
                            if (nextTarget != null) {
                                Button(
                                    onClick = {
                                        OrderRepository.bulkUpdateStatus(selectedOrderIds, nextTarget)
                                        selectedOrderIds.clear()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A)),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 7.dp)
                                ) {
                                    Text("Tandai ${nextTarget.label} (${selectedOrderIds.size})", fontSize = 11.sp, fontWeight = FontWeight.Bold)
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
private fun WarehouseOrderCard(
    order: Order,
    isSelected: Boolean,
    now: java.time.LocalDateTime,
    onToggleSelect: () -> Unit,
    onAdvance: () -> Unit,
    onPrintPackingSlip: () -> Unit,
    onOpenDetail: () -> Unit
) {
    val isCancelled = order.isCancelled
    val accentColor = if (isCancelled) Color(0xFFDC2626) else statusColor(order.status)
    val sla = slaState(order.slaDeadline, now)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpenDetail() },
        colors = CardDefaults.cardColors(
            containerColor = if (isCancelled) Color(0xFFFFF1F2) else Color.White
        ),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        border = if (isCancelled) BorderStroke(1.dp, Color(0xFFFDA4AF)) else null
    ) {
        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .fillMaxHeight()
                    .background(accentColor, RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp))
            )
            Column(modifier = Modifier.padding(12.dp).weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (isCancelled) {
                    Surface(
                        color = Color(0xFFFEE2E2), shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("⛔", fontSize = 13.sp)
                            Text("DIBATALKAN — JANGAN DIPROSES!", color = Color(0xFF991B1B),
                                fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Checkbox(checked = isSelected, onCheckedChange = { onToggleSelect() })
                        Column {
                            Text("#${order.orderSn}", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            val resiText = if (order.trackingNumber.isBlank()) "Resi belum tersedia" else order.trackingNumber
                            Text("${order.courier} • $resiText", fontSize = 10.sp, color = Color.Gray, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Surface(color = Color(0xFFE2EAF2), shape = RoundedCornerShape(6.dp)) {
                            Text("Status Shopee: ${order.marketplaceStatus}", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFF334155), modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                        }
                        Spacer(Modifier.height(3.dp))
                        StatusChip(order.status)
                    }
                }

                Text("Penerima: ${order.customerName}", fontSize = 12.sp, fontWeight = FontWeight.Medium)

                // Items list with thumbnail image
                Surface(color = Color(0xFFF1F5F9), shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        order.items.forEach { item ->
                            val fallbackProduct = OrderRepository.products.firstOrNull { it.name.equals(item.productName, true) || it.sku.equals(item.sku, true) }
                            val imgUrl = item.imageUrl ?: fallbackProduct?.imageUrl

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = Color(0xFFE2EAF2),
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        if (!imgUrl.isNullOrBlank()) {
                                            AsyncImage(
                                                model = imgUrl,
                                                contentDescription = item.productName,
                                                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(6.dp)),
                                                contentScale = ContentScale.Crop
                                            )
                                        } else {
                                            Icon(Icons.Default.Inventory2, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                }

                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = item.productName,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Surface(color = Color(0xFFE2EAF2), shape = RoundedCornerShape(4.dp)) {
                                        Text(
                                            text = order.rackLocation.ifBlank { "Rak -" },
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = NavyMid,
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                        )
                                    }
                                }

                                Text("x${item.qty}", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically) {
                    if (order.status != OrderStatus.DIKIRIM && !isCancelled) {
                        Surface(
                            color = if (sla.late) Color(0xFFFEE2E2) else Color(0xFFFEF3C7),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = if (sla.late) "Terlambat ${sla.text}" else "Sisa ${sla.text}",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (sla.late) Color(0xFFDC2626) else Color(0xFFD97706),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    } else {
                        Spacer(Modifier.width(4.dp))
                    }
                    Text(formatRupiah(order.total), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFFDC2626))
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically) {
                    if (order.status == OrderStatus.DITERIMA || order.status == OrderStatus.DIKEMAS) {
                        OutlinedButton(
                            onClick = onPrintPackingSlip,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, Color(0xFFCBD5E1))
                        ) {
                            Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.action_lembar_kemas), fontSize = 11.sp)
                        }
                    } else {
                        Spacer(Modifier.width(4.dp))
                    }

                    val nextStatus = order.status.next()
                    if (nextStatus != null && !isCancelled) {
                        val btnLabel = when (order.status) {
                            OrderStatus.BELUM_DIPROSES -> stringResource(R.string.action_terima_pesanan)
                            OrderStatus.DITERIMA -> stringResource(R.string.action_mulai_kemas)
                            OrderStatus.DIKEMAS -> stringResource(R.string.action_siap_kirim)
                            OrderStatus.SIAP_KIRIM -> stringResource(R.string.action_serahkan_kurir)
                            else -> nextStatus.label
                        }
                        Button(
                            onClick = onAdvance,
                            colors = ButtonDefaults.buttonColors(containerColor = statusColor(nextStatus)),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 7.dp),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(btnLabel, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    } else if (order.status == OrderStatus.DIKIRIM) {
                        Surface(color = Color(0xFFDDF3E4), shape = RoundedCornerShape(6.dp)) {
                            Text(stringResource(R.string.action_sudah_dikirim), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF16A34A), modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                        }
                    } else if (isCancelled) {
                        Text("🔒 Terkunci (Batal)", fontSize = 11.sp, color = Color.Red, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// ─── RETUR TAB (REFURBISHED SESUAI INSTRUKSI) ───
@Composable
private fun ReturTab(returns: List<OrderReturn>, onVerify: (OrderReturn) -> Unit) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("Semua") } // "Semua", "Menunggu", "Selesai"

    val filteredReturns = returns.filter { ret ->
        val matchesSearch = searchQuery.isBlank() ||
                ret.shopeeReturnSn.contains(searchQuery, true) ||
                ret.orderSn.contains(searchQuery, true) ||
                ret.reason.contains(searchQuery, true)
        val matchesFilter = when (selectedFilter) {
            "Menunggu" -> ret.status == ReturnStatus.MENUNGGU_BARANG
            "Selesai" -> ret.status != ReturnStatus.MENUNGGU_BARANG
            else -> true
        }
        matchesSearch && matchesFilter
    }.sortedWith(compareBy<OrderReturn> { it.status != ReturnStatus.MENUNGGU_BARANG })

    val totalCount = returns.size
    val waitingCount = returns.count { it.status == ReturnStatus.MENUNGGU_BARANG }
    val doneCount = returns.count { it.status != ReturnStatus.MENUNGGU_BARANG }

    Column(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(NavyGradient)
        ) {
            Column(
                modifier = Modifier
                    .safeDrawingPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Verifikasi Retur Gudang", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text("Pemeriksaan kondisi fisik paket retur e-commerce", color = Color.White.copy(alpha = 0.75f), fontSize = 12.sp)

                // Search Bar
                Surface(
                    color = Color.White.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Search, contentDescription = null, tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        BasicSearchField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = "Cari nomor retur atau ref pesanan...",
                            modifier = Modifier.weight(1f)
                        )
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }, modifier = Modifier.size(18.dp)) {
                                Icon(Icons.Default.Close, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                }

                // Stat Chips
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MiniStatChip("Total", "$totalCount", Color(0xFF60A5FA))
                    MiniStatChip("Menunggu", "$waitingCount", Color(0xFFFBBF24))
                    MiniStatChip("Selesai", "$doneCount", Color(0xFF34D399))
                }
            }
        }

        // Filter Tabs
        Surface(color = Color.White, shadowElevation = 2.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Semua", "Menunggu", "Selesai").forEach { tab ->
                    FilterChip(
                        selected = selectedFilter == tab,
                        onClick = { selectedFilter = tab },
                        label = { Text(tab, fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NavyMid,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }
        }

        // Returns List
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            if (filteredReturns.isEmpty()) {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(top = 50.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("📦", fontSize = 36.sp)
                            Spacer(Modifier.height(8.dp))
                            Text("Belum ada retur.", color = Color.Gray, fontSize = 13.sp)
                        }
                    }
                }
            } else {
                items(filteredReturns, key = { it.id }) { ret ->
                    val isWaiting = ret.status == ReturnStatus.MENUNGGU_BARANG
                    val accentColor = when (ret.status) {
                        ReturnStatus.DITERIMA_BAIK -> Color(0xFF16A34A)
                        ReturnStatus.DITERIMA_RUSAK -> Color(0xFFDC2626)
                        ReturnStatus.TIDAK_SESUAI -> Color(0xFF9333EA)
                        else -> Color(0xFFD97706)
                    }
                    val statusBg = accentColor.copy(alpha = 0.15f)

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = RoundedCornerShape(16.dp),
                        elevation = CardDefaults.cardElevation(3.dp)
                    ) {
                        Row {
                            Box(modifier = Modifier.width(5.dp).fillMaxHeight().background(accentColor, RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp)))
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("Retur #${ret.shopeeReturnSn}", fontWeight = FontWeight.Bold, color = NavyMid)
                                    Surface(color = statusBg, shape = RoundedCornerShape(6.dp)) {
                                        Text(ret.status.label, fontSize = 11.sp, fontWeight = FontWeight.Bold,
                                            color = accentColor, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                                    }
                                }

                                Text("Ref Pesanan: #${ret.orderSn}", fontSize = 12.sp, color = Color.Gray)
                                Text("Alasan: \"${ret.reason}\"", fontSize = 12.sp, fontWeight = FontWeight.Medium)

                                val valueLabel = if (ret.jenis == ReturnType.REFUND) "Nilai Refund" else "Nilai Barang Tukar"
                                Text("$valueLabel: ${formatRupiah(ret.refundAmount)}", fontSize = 12.sp, color = Color(0xFFDC2626), fontWeight = FontWeight.Bold)

                                if (ret.physicalNote.isNotEmpty()) {
                                    Surface(color = Color(0xFFF8FAFC), shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        Column(modifier = Modifier.padding(8.dp)) {
                                            Text("Catatan Pemeriksaan:", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                                            Text(ret.physicalNote, fontSize = 11.sp)
                                            if (ret.verifiedBy != null) {
                                                Text("Oleh: ${ret.verifiedBy} (${ret.verifiedAt})", fontSize = 10.sp, color = Color.Gray)
                                            }
                                        }
                                    }
                                }

                                Button(
                                    onClick = { onVerify(ret) },
                                    modifier = Modifier.align(Alignment.End),
                                    colors = ButtonDefaults.buttonColors(containerColor = if (isWaiting) NavyMid else Color(0xFF64748B)),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 7.dp)
                                ) {
                                    Text(if (isWaiting) "Verifikasi Fisik" else "Lihat Detail", fontSize = 11.sp)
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
private fun VerifyReturnDialog(
    ret: OrderReturn,
    onDismiss: () -> Unit,
    onSave: (ReturnStatus, String) -> Unit
) {
    var selectedStatus by remember { mutableStateOf(ret.status) }
    var note by remember { mutableStateOf(ret.physicalNote) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(20.dp), color = Color.White, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Verifikasi Paket Retur", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = NavyMid)
                Text("Retur SN: ${ret.shopeeReturnSn} (${ret.jenis.label})", fontSize = 12.sp, color = Color.Gray)

                Text("Kondisi Fisik Barang:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                listOf(
                    Triple(ReturnStatus.DITERIMA_BAIK, "Diterima Baik (Lolos QC Restock)", Color(0xFF16A34A)),
                    Triple(ReturnStatus.DITERIMA_RUSAK, "Diterima Rusak (Reject / Claim)", Color(0xFFDC2626)),
                    Triple(ReturnStatus.TIDAK_SESUAI, "Tidak Sesuai / Salah Kirim", Color(0xFF9333EA))
                ).forEach { (st, label, col) ->
                    val isSel = selectedStatus == st
                    Surface(
                        onClick = { selectedStatus = st; errorMsg = null },
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSel) col.copy(alpha = 0.15f) else Color(0xFFF8FAFC),
                        border = if (isSel) BorderStroke(1.5.dp, col) else null,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            RadioButton(selected = isSel, onClick = { selectedStatus = st; errorMsg = null })
                            Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = col)
                        }
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it; errorMsg = null },
                    label = { Text("Catatan Pemeriksaan Gudang (Wajib jika Rusak/Tidak Sesuai)") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    maxLines = 3
                )

                errorMsg?.let {
                    Text(it, fontSize = 12.sp, color = Color(0xFFDC2626), fontWeight = FontWeight.Bold)
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f), shape = RoundedCornerShape(10.dp)) { Text("Batal") }
                    Button(
                        onClick = {
                            if ((selectedStatus == ReturnStatus.DITERIMA_RUSAK || selectedStatus == ReturnStatus.TIDAK_SESUAI) && note.isBlank()) {
                                errorMsg = "Catatan wajib diisi untuk barang rusak atau tidak sesuai!"
                                return@Button
                            }
                            onSave(selectedStatus, note)
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = NavyMid),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Simpan Verifikasi")
                    }
                }
            }
        }
    }
}

@Composable
private fun AuditTrailTab(logs: List<com.example.mustika.data.WarehouseLog>) {
    Column(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(NavyGradient)
                .safeDrawingPadding()
                .padding(horizontal = 18.dp, vertical = 16.dp)
        ) {
            Column {
                Text("Audit Trail Pergudangan", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text("Riwayat transisi status (Petugas, IP, Waktu)", color = Color.White.copy(alpha = 0.75f), fontSize = 12.sp)
            }
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
            contentPadding = PaddingValues(top = 14.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            items(logs) { log ->
                Row(modifier = Modifier.fillMaxWidth()) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(32.dp)) {
                        Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(Color(0xFF16A34A)))
                        Box(modifier = Modifier.width(2.dp).height(60.dp).background(Color(0xFFCBD5E1)))
                    }
                    Spacer(Modifier.width(8.dp))
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        elevation = CardDefaults.cardElevation(1.dp)
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("#${log.orderSn}", fontWeight = FontWeight.Bold, color = NavyMid, fontSize = 13.sp)
                                Text(log.time.format(DateTimeFormatter.ofPattern("HH:mm dd-MM")), fontSize = 10.sp, color = Color.Gray)
                            }
                            Text("${log.fromStatus ?: "Baru Masuk"} → ${log.toStatus}",
                                fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = Color(0xFF16A34A))
                            Text("👤 ${log.adminName}  •  🌐 ${log.ipAddress}", fontSize = 10.sp, color = Color.Gray)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PackingSlipDialog(order: Order, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(20.dp), color = Color.White, modifier = Modifier.fillMaxWidth().padding(4.dp)) {
            Column(modifier = Modifier.padding(20.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(NavyGradient).padding(14.dp)) {
                    Column {
                        Text("PT MUSTIKA MAKMUR ABADI", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.White.copy(alpha = 0.8f))
                        Text("LEMBAR KEMAS (PACKING SLIP)", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = Color.White)
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("No. Pesanan: #${order.orderSn}", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Text("Ekspedisi: ${order.courier}", fontSize = 11.sp)
                        Text("No. Resi: ${order.trackingNumber}", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                HorizontalDivider()
                Text("Daftar Item Barang:", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                order.items.forEach { item ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("• ${item.productName}", fontSize = 11.sp, modifier = Modifier.weight(1f))
                        Text("x${item.qty}", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
                HorizontalDivider()
                Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = NavyMid), shape = RoundedCornerShape(12.dp)) {
                    Text("Tutup", color = Color.White)
                }
            }
        }
    }
}

@Composable
private fun MiniStatChip(label: String, value: String, color: Color) {
    Surface(
        color = color.copy(alpha = 0.18f),
        shape = RoundedCornerShape(8.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, fontWeight = FontWeight.ExtraBold, color = Color.White, fontSize = 12.sp)
            Text(label, color = Color.White.copy(alpha = 0.85f), fontSize = 8.sp)
        }
    }
}

@Composable
private fun BasicSearchField(value: String, onValueChange: (String) -> Unit, placeholder: String, modifier: Modifier = Modifier) {
    androidx.compose.foundation.text.BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 13.sp),
        cursorBrush = androidx.compose.ui.graphics.SolidColor(Color.White),
        decorationBox = { inner ->
            if (value.isEmpty()) Text(placeholder, color = Color.White.copy(alpha = 0.6f), fontSize = 13.sp)
            inner()
        },
        modifier = modifier
    )
}
