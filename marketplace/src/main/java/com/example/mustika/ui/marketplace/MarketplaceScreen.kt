package com.example.mustika.ui.marketplace

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.mustika.data.Order
import com.example.mustika.data.OrderRepository
import com.example.mustika.data.OrderStatus
import com.example.mustika.data.Session
import com.example.mustika.ui.components.MmaTopBar
import com.example.mustika.ui.components.OrderCard
import com.example.mustika.ui.components.rememberNow
import kotlinx.coroutines.launch

@Composable
fun MarketplaceScreen(onLogout: () -> Unit) {
    val now = rememberNow()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val orders = OrderRepository.orders

    val pending = orders.count { it.status == OrderStatus.PERLU_VALIDASI }
    val sorted = orders.sortedWith(
        compareBy<Order> { if (it.status == OrderStatus.PERLU_VALIDASI) 0 else 1 }
            .thenBy { it.slaDeadline }
    )

    Scaffold(
        topBar = { MmaTopBar("MMA Marketplace", Session.currentUser?.name, onLogout) },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { inner ->
        Column(Modifier.fillMaxSize().padding(inner)) {
            Row(
                Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        "Perlu validasi",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        pending.toString() + " pesanan",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Button(onClick = {
                    val newOrder = OrderRepository.syncFromShopee()
                    scope.launch {
                        snackbar.showSnackbar("Pesanan baru dari Shopee: #" + newOrder.orderSn)
                    }
                }) { Text("Sinkron Shopee") }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(sorted, key = { it.orderSn }) { order ->
                    OrderCard(
                        order = order,
                        now = now,
                        actions = {
                            if (order.status == OrderStatus.PERLU_VALIDASI) {
                                Button(
                                    onClick = {
                                        OrderRepository.updateStatus(order.orderSn, OrderStatus.SIAP_DIKEMAS)
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text("Validasi order") }
                            }
                        }
                    )
                }
            }
        }
    }
}
