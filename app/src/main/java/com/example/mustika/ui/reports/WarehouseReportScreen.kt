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
import com.example.mustika.data.WarehouseReport
import com.example.mustika.ui.components.Badge
import com.example.mustika.ui.components.ChipRow
import com.example.mustika.ui.components.EmptyState
import com.example.mustika.ui.components.Loading
import com.example.mustika.ui.components.SectionTitle
import com.example.mustika.ui.components.StatCard
import com.example.mustika.ui.components.Tone
import com.example.mustika.ui.components.formattedLong
import com.example.mustika.ui.components.formattedShort
import com.example.mustika.ui.components.rememberQuery
import java.time.LocalDate

private fun tone(result: WarehouseReport.Result): Tone = when (result) {
    WarehouseReport.Result.COCOK -> Tone.SUCCESS
    WarehouseReport.Result.GANTI_VARIAN -> Tone.INFO
    WarehouseReport.Result.JUMLAH_BEDA -> Tone.WARNING
    WarehouseReport.Result.TIDAK_ADA_DI_SHOPEE, WarehouseReport.Result.PESANAN_BATAL -> Tone.DANGER
}

/**
 * The warehouse's daily report compared with Shopee, per order and per SKU.
 * The report itself is uploaded on the web; here it can only be read.
 */
@Composable
fun WarehouseReportScreen(onOpenOrder: (String) -> Unit, modifier: Modifier = Modifier) {
    val dates by rememberQuery { AppData.orders.reportDates() }
    var selected by rememberSaveable { mutableStateOf<String?>(null) }

    val available = dates
    if (available == null) {
        Loading(modifier)
        return
    }
    if (available.isEmpty()) {
        EmptyState("Belum ada laporan gudang", "Laporan gudang harian diunggah lewat web oleh Admin Gudang.", modifier)
        return
    }

    val date = selected?.let(LocalDate::parse) ?: available.first()
    val recap by rememberQuery(date) { AppData.orders.warehouseReport(date) }

    Column(modifier.fillMaxSize()) {
        ChipRow(
            options = available.map { it.toString() to it.formattedShort() },
            selected = date.toString(),
            onSelect = { selected = it },
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )

        val current = recap
        if (current == null) {
            Loading()
            return@Column
        }

        val problems = current.orders.filter { it.result != WarehouseReport.Result.COCOK }

        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                Text(date.formattedLong(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    "${current.orders.size} pesanan, ${current.totalWarehouseQty} pcs keluar menurut gudang",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatCard("Cocok", current.count(WarehouseReport.Result.COCOK), Tone.SUCCESS, Modifier.weight(1f))
                    StatCard("Ganti varian", current.count(WarehouseReport.Result.GANTI_VARIAN), Tone.INFO, Modifier.weight(1f))
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatCard("Jumlah beda", current.count(WarehouseReport.Result.JUMLAH_BEDA), Tone.WARNING, Modifier.weight(1f))
                    StatCard(
                        "Tidak ada di Shopee / batal",
                        current.count(WarehouseReport.Result.TIDAK_ADA_DI_SHOPEE) + current.count(WarehouseReport.Result.PESANAN_BATAL),
                        Tone.DANGER,
                        Modifier.weight(1f),
                    )
                }
            }

            item {
                SectionTitle(
                    "Pesanan yang tidak sama persis",
                    supporting = "Data gudang tidak diubah. Perbedaannya hanya dijelaskan di sini.",
                )
            }
            if (problems.isEmpty()) {
                item { EmptyState("Semua cocok", "Setiap pesanan di laporan gudang sama dengan data Shopee.") }
            }
            items(problems, key = { it.orderSn }) { result ->
                ProblemCard(result, onOpen = { onOpenOrder(result.orderSn) })
            }

            item { SectionTitle("Rekap per SKU", supporting = "Jumlah gudang adalah yang masuk ke Accurate.") }
            items(current.skus, key = { it.sku }) { row -> SkuCard(row) }
        }
    }
}

@Composable
private fun ProblemCard(result: WarehouseReport.OrderResult, onOpen: () -> Unit) {
    val known = result.result != WarehouseReport.Result.TIDAK_ADA_DI_SHOPEE
    Card(
        onClick = onOpen,
        enabled = known,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(result.orderSn, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                Badge(result.result.label, tone(result.result))
            }
            result.swaps.forEach { swap ->
                Text("Dipesan ${swap.from}, dikirim ${swap.to} (${swap.quantity} pcs)", style = MaterialTheme.typography.bodySmall)
            }
            if (result.result == WarehouseReport.Result.JUMLAH_BEDA) {
                Text("Shopee: ${result.shopee.describe()}", style = MaterialTheme.typography.bodySmall)
                Text("Gudang: ${result.warehouse.describe()}", style = MaterialTheme.typography.bodySmall)
            }
            if (!known || result.result == WarehouseReport.Result.PESANAN_BATAL) {
                Text("Keluar dari gudang: ${result.warehouse.describe()}", style = MaterialTheme.typography.bodySmall)
            }
            result.notes.forEach { note ->
                Text("Catatan gudang: $note", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun SkuCard(row: WarehouseReport.SkuRow) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(row.name ?: row.sku, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            if (row.name != null) {
                Text(row.sku, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("Shopee ${row.shopeeQty}", style = MaterialTheme.typography.bodySmall)
                Text("Gudang ${row.warehouseQty}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                if (row.difference != 0) {
                    Text(
                        "Selisih ${if (row.difference > 0) "+" else ""}${row.difference}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
            if (row.explanation.isNotEmpty()) {
                Text(row.explanation, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

private fun Map<String, Int>.describe(): String =
    if (isEmpty()) "tidak ada" else entries.joinToString(", ") { "${it.key} ${it.value} pcs" }
