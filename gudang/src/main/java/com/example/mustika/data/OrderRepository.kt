package com.example.mustika.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.time.LocalDateTime

object Session {
    var currentUser by mutableStateOf<User?>(null)
}

object OrderRepository {
    val orders = mutableStateListOf<Order>().apply { addAll(DummyData.orders) }
    val logs = mutableStateListOf<WarehouseLog>()
    private var syncCounter = 0

    fun find(query: String): Order? {
        val q = query.trim()
        if (q.isEmpty()) return null
        return orders.firstOrNull {
            it.orderSn.equals(q, ignoreCase = true) || it.trackingNumber.equals(q, ignoreCase = true)
        }
    }

    fun updateStatus(orderSn: String, newStatus: OrderStatus) {
        val index = orders.indexOfFirst { it.orderSn == orderSn }
        if (index < 0) return
        orders[index] = orders[index].copy(status = newStatus)
        logs.add(
            WarehouseLog(
                orderSn = orderSn,
                adminName = Session.currentUser?.name ?: "-",
                status = newStatus,
                time = LocalDateTime.now()
            )
        )
    }

    fun syncFromShopee(): Order {
        syncCounter++
        val names = listOf("Maya Putri", "Fajar Nugroho", "Citra Dewi", "Yoga Pratama")
        val couriers = listOf("SPX Standard", "JNE Reguler", "J&T Express")
        val racks = listOf("A", "B", "C", "D")
        val product = DummyData.products.random()
        val order = Order(
            orderSn = "2610N" + syncCounter.toString().padStart(4, '0'),
            customerName = names.random(),
            courier = couriers.random(),
            trackingNumber = "SPX-2610-" + (1000 + syncCounter),
            rackLocation = "Rak " + racks.random() + "-0" + (1..5).random(),
            status = OrderStatus.PERLU_VALIDASI,
            slaDeadline = LocalDateTime.now().plusHours(4),
            items = listOf(OrderItem(product.name, (1..4).random(), product.price))
        )
        orders.add(0, order)
        return order
    }
}
