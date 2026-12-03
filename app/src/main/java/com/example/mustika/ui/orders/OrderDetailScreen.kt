package com.example.mustika.ui.orders

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.mustika.data.AppData
import com.example.mustika.data.OrderDetail
import com.example.mustika.data.ShopeeStatus
import com.example.mustika.data.WarehouseStatus
import com.example.mustika.ui.components.Badge
import com.example.mustika.ui.components.EmptyState
import com.example.mustika.ui.components.Loading
import com.example.mustika.ui.components.SectionTitle
import com.example.mustika.ui.components.formatted
import com.example.mustika.ui.components.reconciliationTone
import com.example.mustika.ui.components.rememberQuery
import com.example.mustika.ui.components.shopeeTone
import com.example.mustika.ui.components.warehouseTone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderDetailScreen(orderSn: String, onBack: () -> Unit) {
    // Wrapped so "still loading" (null) differs from "no such order" (Lookup with null detail).
    val lookup by rememberQuery(orderSn) { Lookup(AppData.orders.detail(orderSn)) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(orderSn) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali") }
                },
            )
        },
    ) { padding ->
        val result = lookup
        if (result == null) {
            Loading(Modifier.padding(padding))
            return@Scaffold
        }
        val current = result.detail
        if (current == null) {
            EmptyState("Pesanan tidak ditemukan", "Nomor pesanan $orderSn tidak ada di data.", Modifier.padding(padding))
            return@Scaffold
        }
        val order = current.order

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Field("Pembeli", order.buyerName)
                        Field("Dipesan", order.orderedAt.formatted())
                        Field("Kurir", order.courier)
                        Field("No. resi", order.trackingNumber ?: "Belum ada")
                        order.warehouseShippedAt?.let { Field("Dikirim gudang", it.formatted()) }
                    }
                }
            }

            item {
                SectionTitle("Status")
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatusLine("Shopee") { Badge(ShopeeStatus.label(order.marketplaceStatus), shopeeTone(order.marketplaceStatus)) }
                        StatusLine("Gudang") { Badge(WarehouseStatus.labelOf(order.warehouseStatus), warehouseTone(order.warehouseStatus)) }
                        StatusLine("Rekonsiliasi") { Badge(current.reconciliation.label, reconciliationTone(current.reconciliation)) }
                        Text(
                            current.reconciliation.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            item { SectionTitle("Barang (${current.items.sumOf { it.quantity }})") }
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                        current.items.forEachIndexed { index, item ->
                            if (index > 0) HorizontalDivider()
                            Row(Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(item.name, style = MaterialTheme.typography.bodyMedium)
                                    Text(item.sku, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text("${item.quantity} pcs", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            item { SectionTitle("Riwayat gudang") }
            if (current.logs.isEmpty()) {
                item { EmptyState("Belum ada catatan", "Gudang belum memproses pesanan ini.") }
            }
            items(current.logs) { log ->
                Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Text(
                        "${WarehouseStatus.labelOf(log.fromStatus)} → ${log.toStatus.label}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        "${log.userName} · ${log.createdAt.formatted()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    log.note?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                }
            }
        }
    }
}

private class Lookup(val detail: OrderDetail?)

@Composable
private fun Field(label: String, value: String) {
    Row {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(0.4f))
        Text(value, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(0.6f))
    }
}

@Composable
private fun StatusLine(label: String, badge: @Composable () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(0.4f))
        Row(Modifier.weight(0.6f)) { badge() }
    }
}
