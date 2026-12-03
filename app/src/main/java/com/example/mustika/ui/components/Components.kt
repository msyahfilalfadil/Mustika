package com.example.mustika.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.mustika.data.Order
import com.example.mustika.data.ReconciliationRules
import com.example.mustika.data.ReconciliationStatus
import com.example.mustika.data.ShopeeStatus
import com.example.mustika.data.WarehouseStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val ID = Locale.forLanguageTag("id-ID")
private val DATE_TIME = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", ID)
private val DATE = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", ID)
private val SHORT_DATE = DateTimeFormatter.ofPattern("d MMM yyyy", ID)

fun LocalDateTime.formatted(): String = format(DATE_TIME)
fun LocalDate.formattedLong(): String = format(DATE)
fun LocalDate.formattedShort(): String = format(SHORT_DATE)

/**
 * Runs a database query off the main thread and returns its result, or null while it loads.
 * The query runs again whenever one of [keys] changes.
 */
@Composable
fun <T> rememberQuery(vararg keys: Any?, query: () -> T): State<T?> =
    produceState<T?>(initialValue = null, *keys) {
        value = withContext(Dispatchers.IO) { query() }
    }

enum class Tone(val container: Color, val content: Color) {
    NEUTRAL(Color(0xFFE8EDF3), Color(0xFF3B4754)),
    INFO(Color(0xFFDCEBFB), Color(0xFF174A85)),
    SUCCESS(Color(0xFFDDF3E4), Color(0xFF17663A)),
    WARNING(Color(0xFFFCEFD2), Color(0xFF8A5300)),
    DANGER(Color(0xFFFBE0DE), Color(0xFF9B1C1C)),
}

@Composable
fun Badge(text: String, tone: Tone, modifier: Modifier = Modifier) {
    Text(
        text = text,
        color = tone.content,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        modifier = modifier
            .background(tone.container, RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp),
    )
}

fun warehouseTone(status: WarehouseStatus?): Tone = when (status) {
    null -> Tone.WARNING
    WarehouseStatus.DIKIRIM -> Tone.SUCCESS
    else -> Tone.INFO
}

fun shopeeTone(status: String): Tone = when (status) {
    ShopeeStatus.COMPLETED, ShopeeStatus.SHIPPED -> Tone.SUCCESS
    ShopeeStatus.CANCELLED, ShopeeStatus.IN_CANCEL, ShopeeStatus.TO_RETURN -> Tone.DANGER
    ShopeeStatus.READY_TO_SHIP, ShopeeStatus.PROCESSED -> Tone.INFO
    else -> Tone.NEUTRAL
}

fun reconciliationTone(status: ReconciliationStatus): Tone = when (status) {
    ReconciliationStatus.SESUAI -> Tone.SUCCESS
    ReconciliationStatus.BELUM_DICATAT -> Tone.WARNING
    ReconciliationStatus.SELISIH -> Tone.DANGER
    ReconciliationStatus.BELUM_DICEK -> Tone.NEUTRAL
}

/** A labelled number. Tapping it is optional. */
@Composable
fun StatCard(label: String, value: Int, tone: Tone, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    Card(
        modifier = modifier.then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        colors = CardDefaults.cardColors(containerColor = tone.container),
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(value.toString(), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = tone.content)
            Text(label, style = MaterialTheme.typography.bodySmall, color = tone.content)
        }
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, supporting: String? = null) {
    Column(modifier.padding(top = 8.dp, bottom = 4.dp)) {
        Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        if (supporting != null) {
            Text(supporting, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun EmptyState(title: String, body: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth().padding(vertical = 48.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(title, style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center)
        Spacer(Modifier.height(4.dp))
        Text(
            body,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun Loading(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
        Text("Memuat…", color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun SearchField(value: String, onValueChange: (String) -> Unit, placeholder: String, modifier: Modifier = Modifier) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { Text(placeholder) },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
        trailingIcon = {
            if (value.isNotEmpty()) {
                IconButton(onClick = { onValueChange("") }) { Icon(Icons.Default.Clear, contentDescription = "Hapus pencarian") }
            }
        },
        singleLine = true,
        modifier = modifier.fillMaxWidth(),
    )
}

/** One choice out of several, as a scrolling row of chips. */
@Composable
fun <T> ChipRow(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEach { (value, label) ->
            FilterChip(selected = value == selected, onClick = { onSelect(value) }, label = { Text(label) })
        }
    }
}

/** An order in a list: SN, buyer, item count and both statuses. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OrderRow(order: Order, onClick: () -> Unit, modifier: Modifier = Modifier, showReconciliation: Boolean = false) {
    Card(modifier = modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(order.orderSn, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Text(order.orderedAt.formatted(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(
                "${order.buyerName} · ${order.itemCount} barang · ${order.courier}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Badge("Shopee: ${ShopeeStatus.label(order.marketplaceStatus)}", shopeeTone(order.marketplaceStatus))
                Badge("Gudang: ${WarehouseStatus.labelOf(order.warehouseStatus)}", warehouseTone(order.warehouseStatus))
            }
            if (showReconciliation) {
                val status = ReconciliationRules.statusFor(order)
                Badge(status.label, reconciliationTone(status))
            }
        }
    }
}
