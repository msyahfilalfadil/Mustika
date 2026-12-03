package com.example.mustika.ui.home

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.AssignmentReturn
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.mustika.data.ReconciliationStatus
import com.example.mustika.data.Role
import com.example.mustika.data.User
import com.example.mustika.ui.admin.UserListScreen
import com.example.mustika.ui.orders.OrderListMode
import com.example.mustika.ui.orders.OrderListScreen
import com.example.mustika.ui.reports.DashboardScreen
import com.example.mustika.ui.reports.GoodsOutScreen
import com.example.mustika.ui.reports.ProductsScreen
import com.example.mustika.ui.reports.ReconciliationScreen
import com.example.mustika.ui.reports.ReturnsScreen
import com.example.mustika.ui.reports.WarehouseReportScreen

/** Every tab in the app. Each role gets its own subset, see [tabsFor]. */
enum class HomeTab(val label: String, val title: String, val icon: ImageVector) {
    DASHBOARD("Ringkasan", "Ringkasan", Icons.Default.Dashboard),
    ORDERS("Pesanan", "Pesanan masuk", Icons.AutoMirrored.Filled.ReceiptLong),
    RECONCILIATION("Rekonsiliasi", "Rekonsiliasi", Icons.AutoMirrored.Filled.CompareArrows),
    WAREHOUSE_REPORT("Laporan", "Laporan gudang harian", Icons.AutoMirrored.Filled.Assignment),
    GOODS_OUT("Barang Keluar", "Barang keluar", Icons.Default.LocalShipping),
    RETURNS("Pengembalian", "Pengembalian", Icons.AutoMirrored.Filled.AssignmentReturn),
    PRODUCTS("Produk", "Produk", Icons.Default.Inventory2),
    USERS("Akun", "Kelola akun", Icons.Default.Group),
}

fun tabsFor(role: Role): List<HomeTab> = when (role) {
    Role.ADMIN -> listOf(HomeTab.DASHBOARD, HomeTab.ORDERS, HomeTab.RECONCILIATION, HomeTab.WAREHOUSE_REPORT, HomeTab.USERS)
    Role.GUDANG -> listOf(HomeTab.ORDERS, HomeTab.WAREHOUSE_REPORT, HomeTab.GOODS_OUT)
    Role.MARKETPLACE -> listOf(HomeTab.ORDERS, HomeTab.RETURNS, HomeTab.PRODUCTS)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    user: User,
    onOpenOrder: (String) -> Unit,
    onCreateUser: () -> Unit,
    onEditUser: (Long) -> Unit,
    onSignOut: () -> Unit,
) {
    val tabs = tabsFor(user.role)
    var current by rememberSaveable(user.role) { mutableStateOf(tabs.first()) }
    var reconciliationFilter by rememberSaveable { mutableStateOf<ReconciliationStatus?>(null) }
    var confirmSignOut by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(current.title)
                        Text(
                            "${user.name} · ${user.role.label}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { confirmSignOut = true }) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Keluar")
                    }
                },
            )
        },
        bottomBar = {
            NavigationBar {
                tabs.forEach { tab ->
                    NavigationBarItem(
                        selected = tab == current,
                        onClick = {
                            if (tab == HomeTab.RECONCILIATION) reconciliationFilter = null
                            current = tab
                        },
                        icon = { Icon(tab.icon, contentDescription = null) },
                        label = { Text(tab.label, maxLines = 1) },
                    )
                }
            }
        },
    ) { padding ->
        val modifier = Modifier.padding(padding)
        when (current) {
            HomeTab.DASHBOARD -> DashboardScreen(
                onOpenReconciliation = {
                    reconciliationFilter = it
                    current = HomeTab.RECONCILIATION
                },
                modifier = modifier,
            )
            HomeTab.ORDERS -> OrderListScreen(
                mode = if (user.role == Role.MARKETPLACE) OrderListMode.SHOPEE else OrderListMode.WAREHOUSE,
                onOpenOrder = onOpenOrder,
                modifier = modifier,
            )
            HomeTab.RECONCILIATION -> ReconciliationScreen(reconciliationFilter, onOpenOrder, modifier)
            HomeTab.WAREHOUSE_REPORT -> WarehouseReportScreen(onOpenOrder, modifier)
            HomeTab.GOODS_OUT -> GoodsOutScreen(modifier)
            HomeTab.RETURNS -> ReturnsScreen(onOpenOrder, modifier)
            HomeTab.PRODUCTS -> ProductsScreen(modifier)
            HomeTab.USERS -> UserListScreen(onCreateUser, onEditUser, modifier)
        }
    }

    if (confirmSignOut) {
        AlertDialog(
            onDismissRequest = { confirmSignOut = false },
            title = { Text("Keluar dari aplikasi?") },
            confirmButton = { TextButton(onClick = onSignOut) { Text("Keluar") } },
            dismissButton = { TextButton(onClick = { confirmSignOut = false }) { Text("Batal") } },
        )
    }
}
