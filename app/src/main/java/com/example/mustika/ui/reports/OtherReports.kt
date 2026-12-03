package com.example.mustika.ui.reports

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.mustika.data.AppData
import com.example.mustika.data.ReconciliationRules
import com.example.mustika.data.ReconciliationStatus
import com.example.mustika.data.ShopeeStatus
import com.example.mustika.data.WarehouseStatus
import com.example.mustika.ui.components.Badge
import com.example.mustika.ui.components.ChipRow
import com.example.mustika.ui.components.EmptyState
import com.example.mustika.ui.components.Loading
import com.example.mustika.ui.components.OrderRow
import com.example.mustika.ui.components.SectionTitle
import com.example.mustika.ui.components.StatCard
import com.example.mustika.ui.components.Tone
import com.example.mustika.ui.components.formatted
import com.example.mustika.ui.components.formattedShort
import com.example.mustika.ui.components.reconciliationTone
import com.example.mustika.ui.components.rememberQuery
import java.time.LocalDate
import java.time.LocalDateTime

/** Counts the Admin needs each day: what waits on the warehouse and what does not match Shopee. No money values. */
@Composable
fun DashboardScreen(onOpenReconciliation: (ReconciliationStatus) -> Unit, modifier: Modifier = Modifier) {
    val orders by rememberQuery { AppData.orders.orders() }
    val list = orders
    if (list == null) {
        Loading(modifier)
        return
    }

    val today = LocalDate.now()
    // Paid on Shopee and not yet sent by the warehouse.
    val waiting = list.filter {
        it.marketplaceStatus in setOf(ShopeeStatus.READY_TO_SHIP, ShopeeStatus.PROCESSED) && it.warehouseStatus != WarehouseStatus.DIKIRIM
    }
    val overdue = waiting.count { it.orderedAt.isBefore(LocalDateTime.now().minusHours(24)) }
    val reconciliation = list.groupingBy { ReconciliationRules.statusFor(it) }.eachCount()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Text(
                "Data per ${LocalDateTime.now().formatted()}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        item { SectionTitle("Pesanan hari ini") }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatCard("Pesanan masuk", list.count { it.orderedAt.toLocalDate() == today }, Tone.INFO, Modifier.weight(1f))
                StatCard(
                    "Dikirim gudang",
                    list.count { it.warehouseShippedAt?.toLocalDate() == today },
                    Tone.SUCCESS,
                    Modifier.weight(1f),
                )
            }
        }

        item { SectionTitle("Menunggu gudang", supporting = "Pesanan Shopee yang sudah dibayar dan belum dikirim gudang.") }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatCard(
                    WarehouseStatus.NOT_HANDLED_LABEL,
                    waiting.count { it.warehouseStatus == null },
                    Tone.WARNING,
                    Modifier.weight(1f),
                )
                StatCard(
                    "Sedang diproses",
                    waiting.count { it.warehouseStatus != null },
                    Tone.INFO,
                    Modifier.weight(1f),
                )
            }
        }
        item {
            StatCard("Lebih dari 24 jam belum dikirim", overdue, if (overdue > 0) Tone.DANGER else Tone.NEUTRAL, Modifier.fillMaxWidth())
        }

        item { SectionTitle("Rekonsiliasi Shopee dan gudang", supporting = "Ketuk angka untuk melihat pesanannya.") }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReconciliationStat(ReconciliationStatus.SELISIH, reconciliation, onOpenReconciliation, Modifier.weight(1f))
                ReconciliationStat(ReconciliationStatus.BELUM_DICATAT, reconciliation, onOpenReconciliation, Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReconciliationStat(ReconciliationStatus.SESUAI, reconciliation, onOpenReconciliation, Modifier.weight(1f))
                ReconciliationStat(ReconciliationStatus.BELUM_DICEK, reconciliation, onOpenReconciliation, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ReconciliationStat(
    status: ReconciliationStatus,
    counts: Map<ReconciliationStatus, Int>,
    onOpen: (ReconciliationStatus) -> Unit,
    modifier: Modifier,
) {
    StatCard(status.label, counts[status] ?: 0, reconciliationTone(status), modifier, onClick = { onOpen(status) })
}

/** Orders grouped by how their Shopee status compares with the warehouse status. */
@Composable
fun ReconciliationScreen(
    initialStatus: ReconciliationStatus?,
    onOpenOrder: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var filter by rememberSaveable(initialStatus) { mutableStateOf(initialStatus?.name ?: "ALL") }
    val orders by rememberQuery { AppData.orders.orders() }

    val list = orders
    if (list == null) {
        Loading(modifier)
        return
    }

    val withStatus = list.map { it to ReconciliationRules.statusFor(it) }
    val counts = withStatus.groupingBy { it.second }.eachCount()
    val shown = withStatus.filter { filter == "ALL" || it.second.name == filter }.map { it.first }

    Column(modifier.fillMaxSize()) {
        ChipRow(
            options = listOf("ALL" to "Semua (${list.size})") +
                ReconciliationStatus.entries.map { it.name to "${it.label} (${counts[it] ?: 0})" },
            selected = filter,
            onSelect = { filter = it },
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
        val description = ReconciliationStatus.entries.firstOrNull { it.name == filter }?.description
        if (description != null) {
            Text(
                description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
        if (shown.isEmpty()) {
            EmptyState("Tidak ada pesanan", "Tidak ada pesanan dengan status ini.")
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(shown, key = { it.id }) { order ->
                    OrderRow(order, onClick = { onOpenOrder(order.orderSn) }, showReconciliation = true)
                }
            }
        }
    }
}

private enum class Period(val label: String, val days: Long) {
    TODAY("Hari ini", 0),
    WEEK("7 hari", 6),
    MONTH("30 hari", 29),
}

/** Goods the warehouse marked as sent, per SKU, for a period. */
@Composable
fun GoodsOutScreen(modifier: Modifier = Modifier) {
    var period by rememberSaveable { mutableStateOf(Period.WEEK) }
    val to = LocalDate.now()
    val from = to.minusDays(period.days)
    val rows by rememberQuery(period) { AppData.orders.goodsOut(from, to) }

    Column(modifier.fillMaxSize()) {
        ChipRow(
            options = Period.entries.map { it to it.label },
            selected = period,
            onSelect = { period = it },
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
        val list = rows
        when {
            list == null -> Loading()
            list.isEmpty() -> EmptyState("Belum ada barang keluar", "Tidak ada pesanan yang ditandai Dikirim pada periode ini.")
            else -> LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    Text(
                        "${from.formattedShort()} – ${to.formattedShort()}: ${list.sumOf { it.quantity }} pcs dari ${list.size} SKU",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                items(list, key = { it.sku }) { row ->
                    Card(Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(row.name, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    "${row.sku} · ${row.orderCount} pesanan",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text("${row.quantity} pcs", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

/** Return requests from Shopee buyers. Handling them happens in Shopee Seller Centre. */
@Composable
fun ReturnsScreen(onOpenOrder: (String) -> Unit, modifier: Modifier = Modifier) {
    val returns by rememberQuery { AppData.orders.returns() }
    val list = returns
    when {
        list == null -> Loading(modifier)
        list.isEmpty() -> EmptyState("Tidak ada pengembalian", "Belum ada pembeli yang mengajukan pengembalian.", modifier)
        else -> LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(list, key = { it.returnSn }) { item ->
                Card(onClick = { onOpenOrder(item.orderSn) }, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(item.orderSn, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            Badge(item.statusLabel, Tone.WARNING)
                        }
                        Text(item.reason, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "Diajukan ${item.requestedAt.formatted()}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

/** The product catalogue with SKUs, so marketplace staff can match Shopee items to warehouse stock. */
@Composable
fun ProductsScreen(modifier: Modifier = Modifier) {
    val products by rememberQuery { AppData.orders.products() }
    val list = products
    when {
        list == null -> Loading(modifier)
        list.isEmpty() -> EmptyState("Belum ada produk", "Data produk dikelola lewat web.", modifier)
        else -> LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            list.groupBy { it.category }.forEach { (category, items) ->
                item(key = category) { SectionTitle("$category (${items.size})") }
                items(items, key = { it.sku }) { product ->
                    Card(Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(product.name, style = MaterialTheme.typography.bodyMedium)
                                Text(product.sku, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (!product.isActive) Badge("Tidak aktif", Tone.NEUTRAL)
                        }
                    }
                }
            }
        }
    }
}
