package com.example.mustika.data

import java.time.LocalDateTime

enum class Role(val label: String) {
    OWNER("Owner / Manajer"),
    ADMIN_GUDANG("Admin Gudang"),
    MARKETPLACE("Admin Marketplace"),
    STORE_MENU("Daftar Menu Toko"),
    CUSTOMER("Pembeli / Customer")
}

// Status alur gudang PT Mustika Makmur Abadi (selaras dengan WarehouseStatus Laravel)
enum class OrderStatus(val label: String, val rawValue: String) {
    BELUM_DIPROSES("Belum Diproses", "belum_diproses"),
    DITERIMA("Diterima", "diterima"),
    DIKEMAS("Dikemas", "dikemas"),
    SIAP_KIRIM("Siap Kirim", "siap_kirim"),
    DIKIRIM("Dikirim", "dikirim"),
    DIBATALKAN("Dibatalkan", "dibatalkan"),

    // Kompatibilitas
    PERLU_VALIDASI("Belum Diproses", "perlu_validasi"),
    SIAP_DIKEMAS("Dikemas", "siap_dikemas"),
    SEDANG_DIKEMAS("Dikemas", "sedang_dikemas"),
    BERMASALAH("Belum Diproses", "bermasalah");

    val buyerLabel: String get() = when (this) {
        BELUM_DIPROSES, PERLU_VALIDASI -> "Menunggu Diproses"
        DITERIMA -> "Diproses"
        DIKEMAS, SIAP_DIKEMAS, SEDANG_DIKEMAS -> "Dikemas"
        SIAP_KIRIM -> "Dalam Pengiriman"
        DIKIRIM -> "Selesai"
        DIBATALKAN, BERMASALAH -> "Dibatalkan"
    }

    fun next(): OrderStatus? = when (this) {
        BELUM_DIPROSES, PERLU_VALIDASI, BERMASALAH -> DITERIMA
        DITERIMA, SIAP_DIKEMAS, SEDANG_DIKEMAS -> DIKEMAS
        DIKEMAS -> SIAP_KIRIM
        SIAP_KIRIM -> DIKIRIM
        DIKIRIM, DIBATALKAN -> null
    }
}

enum class ReconciliationStatus(val label: String) {
    SESUAI("Sesuai"),
    SELISIH("Selisih"),
    BELUM_DICEK("Belum Dicek")
}

enum class ReturnStatus(val label: String, val rawValue: String) {
    DIAJUKAN("Diajukan", "diajukan"),
    DITOLAK("Ditolak", "ditolak"),
    MENUNGGU_BARANG("Menunggu Barang", "menunggu_barang"),
    DITERIMA_BAIK("Diterima Baik", "diterima_baik"),
    DITERIMA_RUSAK("Diterima Rusak", "diterima_rusak"),
    TIDAK_SESUAI("Tidak Sesuai", "tidak_sesuai")
}

enum class ReturnType(val label: String) {
    REFUND("Refund"),
    TUKAR("Tukar Barang")
}

enum class AccountMenu(val title: String) {
    SECURITY("Keamanan & Biometrik"),
    NOTIFICATIONS("Pengaturan Notifikasi"),
    AUTO_LOGOUT("Auto-Logout Timeout"),
    LANGUAGE("Bahasa Aplikasi"),
    PROFILE("Ubah Profil"),
    ADDRESS("Buku Alamat"),
    FAVORITES("Favorit (Wishlist)"),
    BUYER_NOTIFICATIONS("Notifikasi"),
    CHANGE_PASSWORD("Ganti Password")
}

fun menuFor(role: Role?): List<AccountMenu> = when (role) {
    Role.OWNER -> listOf(AccountMenu.SECURITY, AccountMenu.AUTO_LOGOUT, AccountMenu.LANGUAGE)
    Role.ADMIN_GUDANG -> listOf(AccountMenu.NOTIFICATIONS, AccountMenu.SECURITY, AccountMenu.AUTO_LOGOUT, AccountMenu.LANGUAGE)
    Role.MARKETPLACE -> listOf(AccountMenu.SECURITY, AccountMenu.AUTO_LOGOUT, AccountMenu.LANGUAGE)
    Role.STORE_MENU -> listOf(AccountMenu.SECURITY, AccountMenu.AUTO_LOGOUT, AccountMenu.LANGUAGE)
    Role.CUSTOMER -> listOf(AccountMenu.PROFILE, AccountMenu.ADDRESS, AccountMenu.FAVORITES, AccountMenu.BUYER_NOTIFICATIONS, AccountMenu.CHANGE_PASSWORD)
    else -> emptyList()
}

data class User(
    val id: String,
    val name: String,
    val email: String,
    val role: Role,
    val pin: String,
    val isActive: Boolean = true,
    val lastLogin: String = "Hari ini, 08:00",
    val isLocked: Boolean = false,
    val phone: String = "081234567890"
)

data class Product(
    val id: String,
    val name: String = "Produk",
    val sku: String = "SKU-001",
    val category: String = "Umum",
    val price: Int = 10000,
    val stock: Int = 10,
    val weight: Int = 100,
    val description: String = "Deskripsi produk",
    val isActive: Boolean = true,
    val imageUrl: String? = null,
    val rating: Double = 4.8,
    val soldCount: Int = 120,
    val ageLabel: String = "6+ bulan",
    val rackLocation: String = "Rak A-01",
    val isArchived: Boolean = false
)

data class OrderItem(
    val productName: String = "Produk",
    val qty: Int = 1,
    val price: Int = 10000,
    val sku: String = "",
    val imageUrl: String? = null,
    val productId: String? = null
)

data class Address(
    val id: String = "ADDR-" + System.currentTimeMillis(),
    val label: String = "Rumah", // Rumah, Kantor, Lainnya
    val recipientName: String = "",
    val phone: String = "",
    val address: String = "",
    val city: String = "Jakarta",
    val postalCode: String = "12345",
    val isPrimary: Boolean = false
)

data class BuyerNotification(
    val id: String = "NOTIF-" + System.currentTimeMillis(),
    val title: String,
    val message: String,
    val time: LocalDateTime = LocalDateTime.now(),
    val isRead: Boolean = false,
    val orderSn: String? = null
)

data class Order(
    val orderSn: String,
    val customerName: String,
    val courier: String,
    val trackingNumber: String,
    val rackLocation: String,
    val status: OrderStatus,
    val marketplaceStatus: String = "READY_TO_SHIP", // UNPAID, READY_TO_SHIP, PROCESSED, SHIPPED, COMPLETED, CANCELLED, IN_CANCEL
    val orderDate: LocalDateTime = LocalDateTime.now(),
    val slaDeadline: LocalDateTime = LocalDateTime.now().plusHours(24),
    val items: List<OrderItem>,
    val diprosesOleh: String? = null,
    val dikirimPada: LocalDateTime? = null,
    val selesaiDikemasPada: LocalDateTime? = null
) {
    val total: Int get() = items.sumOf { it.qty * it.price }
    val isCancelled: Boolean get() = marketplaceStatus == "CANCELLED" || marketplaceStatus == "IN_CANCEL"
    val isOverdue24h: Boolean get() = status != OrderStatus.DIKIRIM && !isCancelled && orderDate.isBefore(LocalDateTime.now().minusHours(24))
}

data class WarehouseProcessLog(
    val id: Int = 0,
    val orderId: String? = null,
    val userId: String? = null,
    val fromStatus: String? = null,
    val toStatus: String,
    val createdAt: LocalDateTime = LocalDateTime.now()
)

data class ReconciliationRecordDb(
    val id: Int = 0,
    val orderId: String,
    val matchStatus: String = "SESUAI",
    val checkedAt: LocalDateTime = LocalDateTime.now()
)

data class OrderReturn(
    val id: String,
    val orderSn: String,
    val shopeeReturnSn: String,
    val reason: String,
    val jenis: ReturnType = ReturnType.REFUND,
    val refundAmount: Long,
    val status: ReturnStatus = ReturnStatus.MENUNGGU_BARANG,
    val physicalNote: String = "",
    val verifiedBy: String? = null,
    val verifiedAt: String? = null,
    val shopeeStatus: String = "REQUESTED"
) {
    val physicalStatus: String get() = status.rawValue
    val physicalStatusLabel: String get() = status.label
    val receivedAt: String? get() = verifiedAt
}

data class WarehouseLog(
    val id: String = "LOG-" + System.currentTimeMillis(),
    val orderSn: String,
    val adminName: String,
    val fromStatus: String? = null,
    val toStatus: String,
    val ipAddress: String = "192.168.1.15",
    val time: LocalDateTime = LocalDateTime.now()
) {
    val status: OrderStatus get() = when (toStatus) {
        "Diterima" -> OrderStatus.DITERIMA
        "Dikemas" -> OrderStatus.DIKEMAS
        "Siap Kirim" -> OrderStatus.SIAP_KIRIM
        "Dikirim" -> OrderStatus.DIKIRIM
        else -> OrderStatus.BELUM_DIPROSES
    }
}

data class SyncLogRecord(
    val id: String,
    val time: String,
    val type: String, // "SyncShopeeOrdersJob", "SyncShopeeLogisticsJob", "SyncShopeeReturnsJob"
    val result: String, // "SUCCESS", "FAILED"
    val recordsCount: Int = 1,
    val message: String = "Sinkronisasi berhasil",
    val rawPayload: String = "",
    val jobName: String = "Sinkron Pesanan",
    val newCount: Int = 3,
    val updatedCount: Int = 1,
    val durationMs: Long = 1240,
    val isFailed: Boolean = false
)

data class ReconciliationRecord(
    val orderSn: String,
    val orderValue: Long = 0,
    val cashBalance: Long = 0,
    val difference: Long = 0,
    val isMatch: Boolean = true,
    val matchStatus: ReconciliationStatus = if (isMatch) ReconciliationStatus.SESUAI else ReconciliationStatus.SELISIH,
    val marketplaceStatus: String = "COMPLETED",
    val warehouseStatus: OrderStatus? = OrderStatus.DIKIRIM,
    var investigationNote: String = "",
    val diagnosis: String = "",
    val period: String = "Oktober 2026",
    val checkedAt: String = "Hari ini, 14:00"
) {
    val statusLabel: String get() = matchStatus.label
}

data class SalesSummary(
    val revenueThisMonth: Long,
    val revenueLastMonth: Long = 131_200_000,
    val orderCount: Int = 412,
    val slaSuccessPercent: Int = 96,
    val pendingBalance: Long = 12_350_000,
    val weeklyTrend: List<Long> = listOf(4_200_000, 5_100_000, 4_800_000, 6_300_000, 5_700_000, 7_200_000, 6_500_000),
    val activeOrderCount: Int = 28,
    val reconciliationPercent: Int = 97,
    val monthlyTrend: List<Long> = listOf(110_000_000, 125_000_000, 134_000_000, 142_000_000, 150_000_000, 158_400_000)
) {
    val growthPercent: Int
        get() = if (revenueLastMonth == 0L) 0
        else (((revenueThisMonth - revenueLastMonth) * 100) / revenueLastMonth).toInt()
}
