package com.example.mustika.data

import java.time.LocalDateTime

enum class Role(val label: String) {
    ADMIN_GUDANG("Admin Gudang"),
    MARKETPLACE("Admin Marketplace"),
    OWNER("Owner"),
    ADMIN("Administrator")
}

enum class OrderStatus(val label: String) {
    PERLU_VALIDASI("Perlu Validasi"),
    SIAP_DIKEMAS("Siap Dikemas"),
    SEDANG_DIKEMAS("Sedang Dikemas"),
    DIKIRIM("Dikirim")
}

data class User(
    val id: String,
    val name: String,
    val role: Role,
    val pin: String
)

data class Product(
    val id: String,
    val name: String,
    val category: String,
    val price: Int,
    val stock: Int
)

data class OrderItem(
    val productName: String,
    val qty: Int,
    val price: Int
)

data class Order(
    val orderSn: String,
    val customerName: String,
    val courier: String,
    val trackingNumber: String,
    val rackLocation: String,
    val status: OrderStatus,
    val slaDeadline: LocalDateTime,
    val items: List<OrderItem>
) {
    val total: Int get() = items.sumOf { it.qty * it.price }
}

data class WarehouseLog(
    val orderSn: String,
    val adminName: String,
    val status: OrderStatus,
    val time: LocalDateTime
)

data class ReconciliationRecord(
    val orderSn: String,
    val marketplaceQty: Int,
    val warehouseQty: Int
) {
    val isMatch: Boolean get() = marketplaceQty == warehouseQty
    val statusLabel: String get() = if (isMatch) "Sesuai" else "Perlu Dicek"
}

data class SalesSummary(
    val revenueThisMonth: Long,
    val revenueLastMonth: Long,
    val orderCount: Int,
    val slaSuccessPercent: Int,
    val pendingBalance: Long,
    val weeklyTrend: List<Long>
) {
    val growthPercent: Int
        get() = if (revenueLastMonth == 0L) 0
        else (((revenueThisMonth - revenueLastMonth) * 100) / revenueLastMonth).toInt()
}
