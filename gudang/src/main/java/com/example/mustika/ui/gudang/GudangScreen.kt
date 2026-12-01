package com.example.mustika.ui.gudang

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.mustika.data.OrderRepository
import com.example.mustika.data.OrderStatus
import com.example.mustika.data.Session
import com.example.mustika.ui.components.MmaTopBar
import com.example.mustika.ui.components.OrderCard
import com.example.mustika.ui.components.rememberNow

private enum class GudangFilter(val label: String) {
    SEMUA("Semua"),
    SIAP("Siap Dikemas"),
    SEDANG("Sedang Dikemas"),
    DIKIRIM("Dikirim")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GudangScreen(
    onOpenOrder: (String) -> Unit,
    onScan: () -> Unit,
    onLogout: () -> Unit
) {
    var filter by remember { mutableStateOf(GudangFilter.SEMUA) }
    val now = rememberNow()
    val orders = OrderRepository.orders

    val siapCount = orders.count { it.status == OrderStatus.SIAP_DIKEMAS }
    val sedangCount = orders.count { it.status == OrderStatus.SEDANG_DIKEMAS }

    val shown = orders
        .filter {
            when (filter) {
                GudangFilter.SEMUA ->
                    it.status == OrderStatus.SIAP_DIKEMAS || it.status == OrderStatus.SEDANG_DIKEMAS
                GudangFilter.SIAP -> it.status == OrderStatus.SIAP_DIKEMAS
                GudangFilter.SEDANG -> it.status == OrderStatus.SEDANG_DIKEMAS
                GudangFilter.DIKIRIM -> it.status == OrderStatus.DIKIRIM
            }
        }
        .sortedBy { it.slaDeadline }

    Scaffold(
        topBar = { MmaTopBar("MMA Gudang", Session.currentUser?.name, onLogout) },
        floatingActionButton = {
            ExtendedFloatingActionButton(onClick = onScan) { Text("Scan resi / rak") }
        }
    ) { inner ->
        Column(Modifier.fillMaxSize().padding(inner)) {
            Row(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatCard("Siap Dikemas", siapCount.toString(), Modifier.weight(1f))
                StatCard("Sedang Dikemas", sedangCount.toString(), Modifier.weight(1f))
            }

            Row(
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GudangFilter.values().forEach { option ->
                    FilterChip(
                        selected = filter == option,
                        onClick = { filter = option },
                        label = { Text(option.label) }
                    )
                }
            }

            if (shown.isEmpty()) {
                Text(
                    "Tidak ada pesanan pada filter ini.",
                    modifier = Modifier.padding(16.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(shown, key = { it.orderSn }) { order ->
                    OrderCard(
                        order = order,
                        now = now,
                        onClick = { onOpenOrder(order.orderSn) }
                    )
                }
            }
        }
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Column(Modifier.padding(14.dp), horizontalAlignment = Alignment.Start) {
            Text(label, style = MaterialTheme.typography.bodySmall)
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        }
    }
}
