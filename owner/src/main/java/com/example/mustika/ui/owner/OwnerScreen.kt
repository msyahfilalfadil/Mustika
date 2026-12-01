package com.example.mustika.ui.owner

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mustika.data.DummyData
import com.example.mustika.data.Session
import com.example.mustika.ui.components.MmaTopBar
import com.example.mustika.ui.components.formatRupiah

@Composable
fun OwnerScreen(onLogout: () -> Unit) {
    Scaffold(
        topBar = { MmaTopBar("MMA Owner", Session.currentUser?.name, onLogout) }
    ) { inner ->
        Column(
            modifier = Modifier
                .padding(inner)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OwnerContent()
        }
    }
}

@Composable
fun OwnerContent() {
    val summary = DummyData.salesSummary
    val records = DummyData.reconciliation
    val okCount = records.count { it.isMatch }
    val sign = if (summary.growthPercent >= 0) "+" else ""

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)
        ) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "Omzet bulan ini",
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                )
                Text(
                    formatRupiah(summary.revenueThisMonth),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimary
                )
                Text(
                    sign + summary.growthPercent + "% dibanding bulan lalu",
                    color = MaterialTheme.colorScheme.onPrimary
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MetricCard("Volume order", summary.orderCount.toString(), Modifier.weight(1f))
            MetricCard("SLA sukses", summary.slaSuccessPercent.toString() + "%", Modifier.weight(1f))
        }

        MetricCard(
            "Saldo siap cair (H+1)",
            formatRupiah(summary.pendingBalance),
            Modifier.fillMaxWidth()
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Tren penjualan 7 hari (juta Rp)", style = MaterialTheme.typography.titleMedium)
                WeeklyBarChart(summary.weeklyTrend)
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Rekonsiliasi", style = MaterialTheme.typography.titleMedium)
                Text(
                    okCount.toString() + " Sesuai · " + (records.size - okCount) + " Perlu Dicek",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                records.forEach { record ->
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("#" + record.orderSn, fontWeight = FontWeight.Medium)
                            Text(
                                "Shopee " + record.marketplaceQty + " · Gudang " + record.warehouseQty,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        val (bg, fg) = if (record.isMatch) {
                            Color(0xFFDDF3E4) to Color(0xFF1B6B3A)
                        } else {
                            Color(0xFFFFF3CD) to Color(0xFF7A5A00)
                        }
                        Surface(color = bg, shape = RoundedCornerShape(50)) {
                            Text(
                                record.statusLabel,
                                color = fg,
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Column(Modifier.padding(16.dp).fillMaxWidth()) {
            Text(label, style = MaterialTheme.typography.bodySmall)
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun WeeklyBarChart(values: List<Long>) {
    val labels = listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min")
    val max = (values.maxOrNull() ?: 1L).coerceAtLeast(1L)
    val primary = MaterialTheme.colorScheme.primary
    val muted = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)

    Row(
        modifier = Modifier.fillMaxWidth().height(150.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        values.forEachIndexed { index, value ->
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom
            ) {
                Text(
                    String.format("%.1f", value / 1_000_000f),
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height((100f * value / max).dp)
                        .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                        .background(if (index == values.lastIndex) primary else muted)
                )
                Text(labels.getOrElse(index) { "" }, fontSize = 11.sp)
            }
        }
    }
}
