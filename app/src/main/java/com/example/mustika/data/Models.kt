package com.example.mustika.data

import java.time.LocalDate
import java.time.LocalDateTime

/** The three staff roles, with the same stored values as the web app. */
enum class Role(val value: String, val label: String) {
    ADMIN("admin", "Admin"),
    GUDANG("admin_gudang", "Admin Gudang"),
    MARKETPLACE("admin_marketplace", "Admin Marketplace");

    companion object {
        fun from(value: String): Role = entries.first { it.value == value }
    }
}

/** Warehouse handling of an order. An order the warehouse has not touched yet has no status (null). */
enum class WarehouseStatus(val value: String, val label: String) {
    DITERIMA("diterima", "Diterima"),
    DIKEMAS("dikemas", "Dikemas"),
    SIAP_KIRIM("siap_kirim", "Siap Kirim"),
    DIKIRIM("dikirim", "Dikirim");

    companion object {
        const val NOT_HANDLED_LABEL = "Belum Diproses"

        fun from(value: String?): WarehouseStatus? = entries.firstOrNull { it.value == value }

        fun labelOf(status: WarehouseStatus?): String = status?.label ?: NOT_HANDLED_LABEL
    }
}

/** Shopee order statuses as the Shopee API names them, with the wording Seller Centre shows. */
object ShopeeStatus {
    const val UNPAID = "UNPAID"
    const val READY_TO_SHIP = "READY_TO_SHIP"
    const val PROCESSED = "PROCESSED"
    const val SHIPPED = "SHIPPED"
    const val COMPLETED = "COMPLETED"
    const val IN_CANCEL = "IN_CANCEL"
    const val CANCELLED = "CANCELLED"
    const val TO_RETURN = "TO_RETURN"

    val ALL = listOf(UNPAID, READY_TO_SHIP, PROCESSED, SHIPPED, COMPLETED, IN_CANCEL, CANCELLED, TO_RETURN)

    fun label(status: String): String = when (status) {
        UNPAID -> "Belum Bayar"
        READY_TO_SHIP -> "Perlu Dikirim"
        PROCESSED -> "Resi Dicetak"
        SHIPPED -> "Sedang Dikirim"
        COMPLETED -> "Selesai"
        IN_CANCEL -> "Minta Batal"
        CANCELLED -> "Batal"
        TO_RETURN -> "Pengembalian"
        else -> status
    }

    fun isCancelled(status: String): Boolean = status == CANCELLED || status == IN_CANCEL
}

enum class ReconciliationStatus(val label: String, val description: String) {
    SESUAI("Sesuai", "Status Shopee dan gudang sudah cocok."),
    BELUM_DICATAT("Gudang Belum Mencatat", "Shopee sudah mengirim, gudang belum menandai Dikirim."),
    SELISIH("Bermasalah", "Status Shopee dan gudang bertentangan, perlu dicek."),
    BELUM_DICEK("Belum Dicek", "Pesanan masih berjalan, belum bisa dinilai."),
}

data class User(
    val id: Long,
    val name: String,
    val email: String,
    val role: Role,
    val isActive: Boolean,
    val lastLoginAt: LocalDateTime?,
)

data class Order(
    val id: Long,
    val orderSn: String,
    val buyerName: String,
    val courier: String,
    val trackingNumber: String?,
    val marketplaceStatus: String,
    val warehouseStatus: WarehouseStatus?,
    val warehouseShippedAt: LocalDateTime?,
    val orderedAt: LocalDateTime,
    val itemCount: Int,
)

data class OrderItem(val sku: String, val name: String, val quantity: Int)

data class WarehouseLog(
    val fromStatus: WarehouseStatus?,
    val toStatus: WarehouseStatus,
    val userName: String,
    val note: String?,
    val createdAt: LocalDateTime,
)

data class OrderDetail(
    val order: Order,
    val items: List<OrderItem>,
    val logs: List<WarehouseLog>,
    val reconciliation: ReconciliationStatus,
)

/** One row of the warehouse's daily report: what physically left, per order and SKU. */
data class ShipmentLine(
    val shippedOn: LocalDate,
    val orderSn: String,
    val sku: String,
    val itemName: String?,
    val quantity: Int,
    val note: String?,
)

data class OrderReturn(
    val returnSn: String,
    val orderSn: String,
    val reason: String,
    val status: String,
    val requestedAt: LocalDateTime,
) {
    val statusLabel: String
        get() = when (status) {
            "REQUESTED" -> "Diajukan pembeli"
            "PROCESSING" -> "Diproses Shopee"
            "ACCEPTED" -> "Disetujui"
            "REFUND_PAID" -> "Dana dikembalikan"
            "REJECTED" -> "Ditolak"
            else -> status
        }
}

data class Product(val sku: String, val name: String, val category: String, val isActive: Boolean)
