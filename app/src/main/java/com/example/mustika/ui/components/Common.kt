package com.example.mustika.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.mustika.data.Order
import com.example.mustika.data.OrderStatus
import kotlinx.coroutines.delay
import java.text.NumberFormat
import java.time.Duration
import java.time.LocalDateTime
import java.util.Locale

fun formatRupiah(value: Long): String =
    "Rp " + NumberFormat.getInstance(Locale.forLanguageTag("id-ID")).format(value)

fun formatRupiah(value: Int): String = formatRupiah(value.toLong())

@Composable
fun rememberNow(): LocalDateTime {
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            now = LocalDateTime.now()
        }
    }
    return now
}

data class SlaState(val text: String, val late: Boolean, val urgent: Boolean)

fun slaState(deadline: LocalDateTime, now: LocalDateTime): SlaState {
    val seconds = Duration.between(now, deadline).seconds
    val late = seconds < 0
    val abs = if (late) -seconds else seconds
    val text = "%02d:%02d:%02d".format(abs / 3600, (abs % 3600) / 60, abs % 60)
    return SlaState(text, late, !late && seconds < 30 * 60)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MmaTopBar(
    title: String,
    subtitle: String? = null,
    onLogout: (() -> Unit)? = null,
    onBack: (() -> Unit)? = null
) {
    TopAppBar(
        title = {
            Column {
                Text(title, fontWeight = FontWeight.SemiBold)
                if (subtitle != null) {
                    Text(subtitle, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        navigationIcon = {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                }
            }
        },
        actions = {
            if (onLogout != null) {
                TextButton(onClick = onLogout) { Text("Keluar") }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.primary,
            titleContentColor = MaterialTheme.colorScheme.onPrimary,
            navigationIconContentColor = MaterialTheme.colorScheme.onPrimary,
            actionIconContentColor = MaterialTheme.colorScheme.onPrimary
        )
    )
}

@Composable
fun StatusChip(status: OrderStatus) {
    val (background, foreground) = when (status) {
        OrderStatus.PERLU_VALIDASI, OrderStatus.BELUM_DIPROSES -> Color(0xFFFFF3CD) to Color(0xFF7A5A00)
        OrderStatus.SIAP_DIKEMAS, OrderStatus.DITERIMA -> Color(0xFFDCEBFA) to Color(0xFF0B4F8A)
        OrderStatus.SEDANG_DIKEMAS, OrderStatus.DIKEMAS -> Color(0xFFE8E0FA) to Color(0xFF4B2E9A)
        OrderStatus.SIAP_KIRIM -> Color(0xFFFFE5E0) to Color(0xFFEE4D2D)
        OrderStatus.DIKIRIM -> Color(0xFFDDF3E4) to Color(0xFF1B6B3A)
        OrderStatus.BERMASALAH, OrderStatus.DIBATALKAN -> Color(0xFFFDE2E2) to Color(0xFF9B1C1C)
    }
    Surface(color = background, shape = RoundedCornerShape(50)) {
        Text(
            text = status.label,
            color = foreground,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun SlaBadge(deadline: LocalDateTime, now: LocalDateTime) {
    val sla = slaState(deadline, now)
    val (background, foreground) = when {
        sla.late -> Color(0xFFFDE2E2) to Color(0xFF9B1C1C)
        sla.urgent -> Color(0xFFFFF3CD) to Color(0xFF7A5A00)
        else -> Color(0xFFDDF3E4) to Color(0xFF1B6B3A)
    }
    Surface(color = background, shape = RoundedCornerShape(6.dp)) {
        Text(
            text = (if (sla.late) "Terlambat " else "SLA ") + sla.text,
            color = foreground,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun MarketplaceStatusBadge(status: String) {
    val (bg, fg, label) = when (status) {
        "READY_TO_SHIP" -> Triple(Color(0xFFFFF3CD), Color(0xFF7A5A00), "Shopee: Perlu Dikirim")
        "PROCESSED" -> Triple(Color(0xFFDCEBFA), Color(0xFF0B4F8A), "Shopee: Diproses")
        "SHIPPED" -> Triple(Color(0xFFE8E0FA), Color(0xFF4B2E9A), "Shopee: Dikirim")
        "COMPLETED" -> Triple(Color(0xFFDDF3E4), Color(0xFF1B6B3A), "Shopee: Selesai")
        "CANCELLED" -> Triple(Color(0xFFFDE2E2), Color(0xFF9B1C1C), "Shopee: DIBATALKAN")
        "IN_CANCEL" -> Triple(Color(0xFFFDE2E2), Color(0xFF9B1C1C), "Shopee: Pengajuan Batal")
        else -> Triple(Color(0xFFE2E8F0), Color(0xFF475569), "Shopee: $status")
    }
    Surface(color = bg, shape = RoundedCornerShape(4.dp)) {
        Text(
            text = label,
            color = fg,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
fun OrderCard(
    order: Order,
    now: LocalDateTime,
    onClick: (() -> Unit)? = null,
    actions: @Composable () -> Unit = {}
) {
    val clickModifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
    val working = order.status in listOf(OrderStatus.DITERIMA, OrderStatus.DIKEMAS, OrderStatus.SIAP_DIKEMAS, OrderStatus.SEDANG_DIKEMAS)
    Card(
        modifier = Modifier.fillMaxWidth().then(clickModifier),
        colors = CardDefaults.cardColors(
            containerColor = if (order.isCancelled) Color(0xFFFFF5F5) else MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (order.isCancelled) {
                Surface(
                    color = Color(0xFFFEE2E2),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("⛔", fontSize = MaterialTheme.typography.labelMedium.fontSize)
                        Text(
                            "PESANAN DIBATALKAN DI SHOPEE - JANGAN DIPROSES/DIKIRIM!",
                            color = Color(0xFF991B1B),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("#" + order.orderSn, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MarketplaceStatusBadge(order.marketplaceStatus)
                    StatusChip(order.status)
                }
            }
            Text(order.customerName)
            Text(
                order.courier + " · " + order.trackingNumber,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Lokasi: " + order.rackLocation, style = MaterialTheme.typography.bodySmall)
                if (working && !order.isCancelled) SlaBadge(order.slaDeadline, now)
            }
            Text(
                formatRupiah(order.total),
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
            actions()
        }
    }
}
