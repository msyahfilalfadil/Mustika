package com.example.mustika.ui.gudang

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.mustika.data.OrderRepository
import com.example.mustika.data.OrderStatus
import com.example.mustika.ui.components.MmaTopBar
import com.example.mustika.ui.components.StatusChip
import com.example.mustika.ui.components.formatRupiah
import com.example.mustika.ui.components.rememberNow
import com.example.mustika.ui.components.slaState
import kotlinx.coroutines.launch
import java.time.format.DateTimeFormatter

@Composable
fun OrderDetailScreen(sn: String, onBack: () -> Unit) {
    val order = OrderRepository.orders.firstOrNull { it.orderSn == sn }
    val now = rememberNow()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val timeFormat = DateTimeFormatter.ofPattern("HH:mm")
    val logTimeFormat = DateTimeFormatter.ofPattern("HH:mm:ss")

    Scaffold(
        topBar = { MmaTopBar(title = "Detail pesanan", subtitle = "#$sn", onBack = onBack) },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { inner ->
        if (order == null) {
            Box(Modifier.fillMaxSize().padding(inner), contentAlignment = Alignment.Center) {
                Text("Pesanan tidak ditemukan")
            }
        } else {
            val working = order.status == OrderStatus.SIAP_DIKEMAS || order.status == OrderStatus.SEDANG_DIKEMAS
            val logs = OrderRepository.logs.filter { it.orderSn == order.orderSn }

            Column(
                modifier = Modifier
                    .padding(inner)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Informasi pesanan", style = MaterialTheme.typography.titleMedium)
                            StatusChip(order.status)
                        }
                        InfoRow("Pelanggan", order.customerName)
                        InfoRow("Kurir", order.courier)
                        InfoRow("No. resi", order.trackingNumber)
                        InfoRow("Lokasi rak", order.rackLocation)
                    }
                }

                if (working) {
                    val sla = slaState(order.slaDeadline, now)
                    val bg = when {
                        sla.late -> Color(0xFFFDE2E2)
                        sla.urgent -> Color(0xFFFFF3CD)
                        else -> MaterialTheme.colorScheme.primaryContainer
                    }
                    Card(colors = CardDefaults.cardColors(containerColor = bg)) {
                        Column(Modifier.padding(16.dp).fillMaxWidth()) {
                            Text(
                                "Batas SLA handover " + order.slaDeadline.format(timeFormat),
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text(
                                (if (sla.late) "Terlambat " else "") + sla.text,
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Produk", style = MaterialTheme.typography.titleMedium)
                        order.items.forEach { item ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(item.qty.toString() + "× " + item.productName)
                                Text(formatRupiah(item.qty * item.price))
                            }
                        }
                        HorizontalDivider()
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Total", fontWeight = FontWeight.SemiBold)
                            Text(
                                formatRupiah(order.total),
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                if (logs.isNotEmpty()) {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Riwayat proses gudang", style = MaterialTheme.typography.titleMedium)
                            logs.forEach { log ->
                                Text(
                                    log.time.format(logTimeFormat) + " · " + log.status.label + " oleh " + log.adminName,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }

                if (working) {
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                snackbar.showSnackbar("Resi " + order.trackingNumber + " dikirim ke printer (simulasi)")
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Cetak resi") }
                }

                when (order.status) {
                    OrderStatus.SIAP_DIKEMAS, OrderStatus.DITERIMA -> Button(
                        onClick = { OrderRepository.updateStatus(order.orderSn, OrderStatus.SEDANG_DIKEMAS) },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Mulai packing") }

                    OrderStatus.SEDANG_DIKEMAS, OrderStatus.DIKEMAS -> Button(
                        onClick = { OrderRepository.updateStatus(order.orderSn, OrderStatus.DIKIRIM) },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Handover ke kurir") }

                    OrderStatus.SIAP_KIRIM -> Button(
                        onClick = { OrderRepository.updateStatus(order.orderSn, OrderStatus.DIKIRIM) },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Kirim") }

                    OrderStatus.DIKIRIM -> Text(
                        "Pesanan sudah diserahkan ke kurir.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OrderStatus.PERLU_VALIDASI, OrderStatus.BELUM_DIPROSES -> Text(
                        "Menunggu proses gudang.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OrderStatus.BERMASALAH, OrderStatus.DIBATALKAN -> Text(
                        "Pesanan bermasalah / dibatalkan.",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontWeight = FontWeight.Medium)
    }
}
