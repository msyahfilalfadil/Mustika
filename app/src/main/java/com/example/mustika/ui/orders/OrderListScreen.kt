package com.example.mustika.ui.orders

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.mustika.data.AppData
import com.example.mustika.data.OrderRepository.WarehouseFilter
import com.example.mustika.data.ShopeeStatus
import com.example.mustika.data.WarehouseStatus
import com.example.mustika.ui.components.ChipRow
import com.example.mustika.ui.components.EmptyState
import com.example.mustika.ui.components.Loading
import com.example.mustika.ui.components.OrderRow
import com.example.mustika.ui.components.SearchField
import com.example.mustika.ui.components.rememberQuery

/** Which status the list filters on: the warehouse's own (Gudang, Admin) or Shopee's (Marketplace). */
enum class OrderListMode { WAREHOUSE, SHOPEE }

private const val ALL = "all"
private const val NOT_HANDLED = "none"

/** Incoming Shopee orders, newest first. Read-only: tapping an order opens its details. */
@Composable
fun OrderListScreen(mode: OrderListMode, onOpenOrder: (String) -> Unit, modifier: Modifier = Modifier) {
    var search by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf(ALL) }

    val options = when (mode) {
        OrderListMode.WAREHOUSE -> listOf(ALL to "Semua", NOT_HANDLED to WarehouseStatus.NOT_HANDLED_LABEL) +
            WarehouseStatus.entries.map { it.value to it.label }
        OrderListMode.SHOPEE -> listOf(ALL to "Semua") + ShopeeStatus.ALL.map { it to ShopeeStatus.label(it) }
    }

    val orders by rememberQuery(search, filter, mode) {
        when (mode) {
            OrderListMode.WAREHOUSE -> AppData.orders.orders(
                search = search,
                warehouse = when (filter) {
                    ALL -> WarehouseFilter.All
                    NOT_HANDLED -> WarehouseFilter.NotHandled
                    else -> WarehouseFilter.Status(WarehouseStatus.from(filter)!!)
                },
            )
            OrderListMode.SHOPEE -> AppData.orders.orders(search = search, shopeeStatus = filter.takeIf { it != ALL })
        }
    }

    Column(modifier.fillMaxSize()) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SearchField(search, { search = it }, "Cari no. pesanan, pembeli, atau resi")
            ChipRow(options, filter, { filter = it })
        }

        val list = orders
        when {
            list == null -> Loading()
            list.isEmpty() -> EmptyState(
                "Tidak ada pesanan",
                if (search.isBlank() && filter == ALL) "Belum ada pesanan masuk." else "Ubah pencarian atau filter untuk melihat pesanan lain.",
            )
            else -> LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    Text(
                        "${list.size} pesanan",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                items(list, key = { it.id }) { order ->
                    OrderRow(order, onClick = { onOpenOrder(order.orderSn) })
                }
            }
        }
    }
}
