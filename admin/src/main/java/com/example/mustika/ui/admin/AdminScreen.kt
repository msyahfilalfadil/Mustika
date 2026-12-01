package com.example.mustika.ui.admin

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.mustika.data.OrderRepository
import com.example.mustika.data.OrderStatus
import com.example.mustika.data.Session
import com.example.mustika.ui.components.MmaTopBar
import com.example.mustika.ui.components.OrderCard
import com.example.mustika.ui.components.rememberNow
import com.example.mustika.ui.owner.OwnerContent

private enum class AdminView(val label: String) {
    SEMUA("Semua"),
    GUDANG("Gudang"),
    MARKETPLACE("Marketplace"),
    OWNER("Owner")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminScreen(
    onOpenOrder: (String) -> Unit,
    onLogout: () -> Unit
) {
    var view by remember { mutableStateOf(AdminView.SEMUA) }
    val now = rememberNow()
    val orders = OrderRepository.orders

    val siap = orders.count { it.status == OrderStatus.SIAP_DIKEMAS }
    val sedang = orders.count { it.status == OrderStatus.SEDANG_DIKEMAS }
    val perluValidasi = orders.filter { it.status == OrderStatus.PERLU_VALIDASI }.sortedBy { it.slaDeadline }
    val dikerjakan = orders
        .filter { it.status == OrderStatus.SIAP_DIKEMAS || it.status == OrderStatus.SEDANG_DIKEMAS }
        .sortedBy { it.slaDeadline }

    val showGudang = view == AdminView.SEMUA || view == AdminView.GUDANG
    val showMarketplace = view == AdminView.SEMUA || view == AdminView.MARKETPLACE
    val showOwner = view == AdminView.SEMUA || view == AdminView.OWNER

    Scaffold(
        topBar = { MmaTopBar("MMA Admin", Session.currentUser?.name, onLogout) }
    ) { inner ->
        Column(Modifier.padding(inner).fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AdminView.values().forEach { option ->
                    FilterChip(
                        selected = view == option,
                        onClick = { view = option },
                        label = { Text(option.label) }
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (showGudang) {
                    if (view == AdminView.SEMUA) SectionTitle("Gudang")
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        MiniStat("Siap Dikemas", siap.toString(), Modifier.weight(1f))
                        MiniStat("Sedang Dikemas", sedang.toString(), Modifier.weight(1f))
                    }
                    if (dikerjakan.isEmpty()) EmptyText("Tidak ada pesanan yang sedang dikerjakan gudang.")
                    dikerjakan.forEach { order ->
                        OrderCard(order = order, now = now, onClick = { onOpenOrder(order.orderSn) })
                    }
                }

                if (showMarketplace) {
                    if (view == AdminView.SEMUA) SectionTitle("Marketplace")
                    MiniStat("Perlu validasi", perluValidasi.size.toString() + " pesanan", Modifier.fillMaxWidth())
                    if (perluValidasi.isEmpty()) EmptyText("Semua pesanan sudah divalidasi.")
                    perluValidasi.forEach { order ->
                        OrderCard(order = order, now = now, onClick = { onOpenOrder(order.orderSn) })
                    }
                }

                if (showOwner) {
                    if (view == AdminView.SEMUA) SectionTitle("Owner")
                    OwnerContent()
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 8.dp)
    )
}

@Composable
private fun EmptyText(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun MiniStat(label: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Column(Modifier.padding(14.dp).fillMaxWidth()) {
            Text(label, style = MaterialTheme.typography.bodySmall)
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        }
    }
}
