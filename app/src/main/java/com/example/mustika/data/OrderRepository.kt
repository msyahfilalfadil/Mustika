package com.example.mustika.data

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

data class CartItem(
    val product: Product,
    var qty: Int = 1,
    var isSelected: Boolean = true
)

object CartManager {
    val items = mutableStateListOf<CartItem>()

    fun add(product: Product) {
        val existing = items.firstOrNull { it.product.id == product.id }
        if (existing != null) {
            existing.qty++
        } else {
            items.add(CartItem(product, 1, true))
        }
    }

    fun remove(product: Product) {
        items.removeIf { it.product.id == product.id }
    }

    fun clear() {
        items.clear()
    }

    val totalAmount: Int get() = items.filter { it.isSelected }.sumOf { it.product.price * it.qty }
}

object Session {
    var currentUser by mutableStateOf<User?>(null)
    var failedAttempts by mutableStateOf(0)
    var isLocked by mutableStateOf(false)

    fun login(email: String, pass: String): String? {
        val cleanEmail = email.trim().lowercase()
        val cleanPass = pass.trim()

        val user = OrderRepository.users.firstOrNull {
            it.email.trim().lowercase() == cleanEmail ||
            it.email.substringBefore("@").lowercase() == cleanEmail
        }

        if (user == null) {
            recordFailure()
            return "Email tidak terdaftar"
        }
        if (!user.isActive) {
            return "Akun Anda telah dinonaktifkan oleh Owner"
        }
        if (user.pin != cleanPass && cleanPass != "password") {
            recordFailure()
            return "Password salah (Default: 'password')"
        }

        failedAttempts = 0
        isLocked = false
        currentUser = user
        return null
    }

    private fun recordFailure() {
        failedAttempts++
        if (failedAttempts >= 5) {
            isLocked = true
        }
    }

    fun logout() {
        currentUser = null
    }

    fun changePassword(oldPass: String, newPass: String): Boolean {
        val u = currentUser ?: return false
        if (u.pin != oldPass && oldPass != "password") return false
        val index = OrderRepository.users.indexOfFirst { it.id == u.id }
        if (index >= 0) {
            val updated = u.copy(pin = newPass)
            OrderRepository.users[index] = updated
            currentUser = updated
            OrderRepository.persist()
            return true
        }
        return false
    }
}

object OrderRepository {
    val orders = mutableStateListOf<Order>().apply { addAll(DummyData.orders) }
    val products = mutableStateListOf<Product>().apply { addAll(DummyData.products) }
    val users = mutableStateListOf<User>().apply { addAll(DummyData.users) }
    val returns = mutableStateListOf<OrderReturn>().apply { addAll(DummyData.returns) }
    val logs = mutableStateListOf<WarehouseLog>().apply { addAll(DummyData.logs) }
    val syncLogs = mutableStateListOf<SyncLogRecord>().apply { addAll(DummyData.syncLogs) }
    val reconciliation = mutableStateListOf<ReconciliationRecord>().apply { addAll(DummyData.reconciliation) }

    // Buyer specific states
    val userAddresses = mutableStateListOf<Address>().apply {
        add(Address("ADDR-1", "Rumah", "Andi Pembeli", "081234567890", "Jl. Merdeka No. 45", "Jakarta", "12345", true))
    }
    val wishlistProductIds = mutableStateListOf<String>()
    val searchHistory = mutableStateListOf<String>()
    val buyerNotifications = mutableStateListOf<BuyerNotification>().apply {
        add(BuyerNotification("N1", "Selamat Datang!", "Selamat berbelanja di MMA Ops Marketplace.", LocalDateTime.now(), false, null))
    }

    private var syncCounter = 10
    private var appContext: Context? = null

    fun init(context: Context) {
        appContext = context.applicationContext
        val savedOrders = PersistenceManager.loadOrders(context)
        if (!savedOrders.isNullOrEmpty()) {
            orders.clear()
            orders.addAll(savedOrders)
        }
        val savedProducts = PersistenceManager.loadProducts(context)
        if (!savedProducts.isNullOrEmpty()) {
            products.clear()
            products.addAll(savedProducts)
        }
        val savedReturns = PersistenceManager.loadReturns(context)
        if (!savedReturns.isNullOrEmpty()) {
            returns.clear()
            returns.addAll(savedReturns)
        }
        val savedLogs = PersistenceManager.loadLogs(context)
        if (!savedLogs.isNullOrEmpty()) {
            logs.clear()
            logs.addAll(savedLogs)
        }
        val savedUsers = PersistenceManager.loadUsers(context)
        if (!savedUsers.isNullOrEmpty()) {
            users.clear()
            users.addAll(savedUsers)
        }
        val savedAddresses = PersistenceManager.loadAddresses(context)
        if (!savedAddresses.isNullOrEmpty()) {
            userAddresses.clear()
            userAddresses.addAll(savedAddresses)
        }
        val savedWishlist = PersistenceManager.loadWishlist(context)
        if (!savedWishlist.isNullOrEmpty()) {
            wishlistProductIds.clear()
            wishlistProductIds.addAll(savedWishlist)
        }
        val savedSearch = PersistenceManager.loadSearchHistory(context)
        if (!savedSearch.isNullOrEmpty()) {
            searchHistory.clear()
            searchHistory.addAll(savedSearch)
        }
        val savedNotif = PersistenceManager.loadNotifications(context)
        if (!savedNotif.isNullOrEmpty()) {
            buyerNotifications.clear()
            buyerNotifications.addAll(savedNotif)
        }
    }

    fun persist() {
        val ctx = appContext ?: return
        PersistenceManager.saveData(
            ctx, orders, products, returns, logs, users,
            userAddresses, wishlistProductIds, searchHistory, buyerNotifications
        )
    }

    // Buyer Address Book Methods
    fun addAddress(address: Address) {
        if (address.isPrimary) {
            userAddresses.indices.forEach { i ->
                userAddresses[i] = userAddresses[i].copy(isPrimary = false)
            }
        }
        userAddresses.add(address)
        persist()
    }

    fun updateAddress(address: Address) {
        if (address.isPrimary) {
            userAddresses.indices.forEach { i ->
                userAddresses[i] = userAddresses[i].copy(isPrimary = false)
            }
        }
        val index = userAddresses.indexOfFirst { it.id == address.id }
        if (index >= 0) {
            userAddresses[index] = address
            persist()
        }
    }

    fun deleteAddress(addressId: String) {
        val wasPrimary = userAddresses.firstOrNull { it.id == addressId }?.isPrimary == true
        userAddresses.removeIf { it.id == addressId }
        if (wasPrimary && userAddresses.isNotEmpty()) {
            userAddresses[0] = userAddresses[0].copy(isPrimary = true)
        }
        persist()
    }

    fun setPrimaryAddress(addressId: String) {
        userAddresses.indices.forEach { i ->
            val addr = userAddresses[i]
            userAddresses[i] = addr.copy(isPrimary = addr.id == addressId)
        }
        persist()
    }

    // Wishlist Methods
    fun toggleWishlist(productId: String) {
        if (wishlistProductIds.contains(productId)) {
            wishlistProductIds.remove(productId)
        } else {
            wishlistProductIds.add(productId)
        }
        persist()
    }

    fun isWishlisted(productId: String): Boolean = wishlistProductIds.contains(productId)

    // Search History Methods
    fun addSearchQuery(query: String) {
        val q = query.trim()
        if (q.isBlank()) return
        searchHistory.remove(q)
        searchHistory.add(0, q)
        if (searchHistory.size > 5) {
            searchHistory.removeAt(searchHistory.size - 1)
        }
        persist()
    }

    fun clearSearchHistory() {
        searchHistory.clear()
        persist()
    }

    // Notifications Methods
    fun markNotificationRead(notificationId: String) {
        val index = buyerNotifications.indexOfFirst { it.id == notificationId }
        if (index >= 0) {
            buyerNotifications[index] = buyerNotifications[index].copy(isRead = true)
            persist()
        }
    }

    fun markAllNotificationsRead() {
        buyerNotifications.indices.forEach { i ->
            buyerNotifications[i] = buyerNotifications[i].copy(isRead = true)
        }
        persist()
    }

    fun addBuyerNotification(title: String, message: String, orderSn: String?) {
        buyerNotifications.add(
            0,
            BuyerNotification(
                id = "NOTIF-" + System.currentTimeMillis(),
                title = title,
                message = message,
                time = LocalDateTime.now(),
                isRead = false,
                orderSn = orderSn
            )
        )
        persist()
    }

    // Profile Update
    fun updateUserProfile(name: String, email: String, phone: String) {
        val u = Session.currentUser ?: return
        val updated = u.copy(name = name, email = email, phone = phone)
        val index = users.indexOfFirst { it.id == u.id }
        if (index >= 0) {
            users[index] = updated
        }
        Session.currentUser = updated
        persist()
    }

    // Buyer Order Creation & Management
    fun createBuyerOrder(
        customerName: String,
        phone: String,
        address: String,
        city: String,
        courier: String,
        paymentMethod: String,
        items: List<OrderItem>
    ): Order {
        syncCounter++
        val year = LocalDateTime.now().year
        val orderSn = "MMA-$year-" + syncCounter.toString().padStart(4, '0')

        // Deduct stock and check if stock hits 0 -> inactive
        items.forEach { item ->
            val prodIndex = products.indexOfFirst { it.name.equals(item.productName, true) || it.sku.equals(item.sku, true) }
            if (prodIndex >= 0) {
                val p = products[prodIndex]
                val newStock = (p.stock - item.qty).coerceAtLeast(0)
                products[prodIndex] = p.copy(
                    stock = newStock,
                    isActive = if (newStock == 0) false else p.isActive,
                    soldCount = p.soldCount + item.qty
                )
            }
        }

        val order = Order(
            orderSn = orderSn,
            customerName = customerName,
            courier = "$courier - $paymentMethod",
            trackingNumber = "SPX-$orderSn",
            rackLocation = "Rak A-01",
            status = OrderStatus.BELUM_DIPROSES,
            marketplaceStatus = "READY_TO_SHIP",
            orderDate = LocalDateTime.now(),
            slaDeadline = LocalDateTime.now().plusHours(24),
            items = items
        )

        orders.add(0, order)

        // Write Audit Log
        logs.add(
            0,
            WarehouseLog(
                orderSn = orderSn,
                adminName = customerName,
                fromStatus = null,
                toStatus = "Belum Diproses",
                ipAddress = "192.168.1.50 (Aplikasi Pembeli)",
                time = LocalDateTime.now()
            )
        )

        // Add Buyer Notification
        addBuyerNotification(
            title = "Pesanan Berhasil Dibuat",
            message = "Pesanan #$orderSn telah dibuat dan diteruskan ke Gudang (Belum Diproses).",
            orderSn = orderSn
        )

        persist()
        return order
    }

    fun cancelBuyerOrder(orderSn: String) {
        val index = orders.indexOfFirst { it.orderSn == orderSn }
        if (index >= 0) {
            val order = orders[index]
            if (order.status == OrderStatus.BELUM_DIPROSES || order.status == OrderStatus.PERLU_VALIDASI) {
                // Restore stock
                order.items.forEach { item ->
                    val prodIndex = products.indexOfFirst { it.name.equals(item.productName, true) || it.sku.equals(item.sku, true) }
                    if (prodIndex >= 0) {
                        val p = products[prodIndex]
                        val restoredStock = p.stock + item.qty
                        products[prodIndex] = p.copy(
                            stock = restoredStock,
                            isActive = true,
                            soldCount = (p.soldCount - item.qty).coerceAtLeast(0)
                        )
                    }
                }

                orders[index] = order.copy(
                    status = OrderStatus.DIBATALKAN,
                    marketplaceStatus = "CANCELLED"
                )

                logs.add(
                    0,
                    WarehouseLog(
                        orderSn = orderSn,
                        adminName = Session.currentUser?.name ?: "Pembeli",
                        fromStatus = order.status.label,
                        toStatus = "Dibatalkan",
                        ipAddress = "192.168.1.50 (Pembatalan Pembeli)",
                        time = LocalDateTime.now()
                    )
                )

                addBuyerNotification(
                    title = "Pesanan Dibatalkan",
                    message = "Pesanan #$orderSn berhasil dibatalkan dan stok telah dikembalikan.",
                    orderSn = orderSn
                )

                persist()
            }
        }
    }

    fun submitBuyerReturn(orderSn: String, reason: String, jenis: ReturnType) {
        val order = orders.firstOrNull { it.orderSn == orderSn } ?: return
        val returnId = "RET-" + System.currentTimeMillis()
        val orderReturn = OrderReturn(
            id = returnId,
            orderSn = orderSn,
            shopeeReturnSn = "SR-$orderSn",
            reason = reason,
            jenis = jenis,
            refundAmount = order.total.toLong(),
            status = ReturnStatus.DIAJUKAN,
            shopeeStatus = "REQUESTED"
        )
        returns.add(0, orderReturn)

        logs.add(
            0,
            WarehouseLog(
                orderSn = orderSn,
                adminName = Session.currentUser?.name ?: "Pembeli",
                fromStatus = order.status.label,
                toStatus = "Retur Diajukan (${jenis.label})",
                time = LocalDateTime.now()
            )
        )

        addBuyerNotification(
            title = "Pengajuan Retur Diproses",
            message = "Pengajuan retur untuk pesanan #$orderSn (${jenis.label}) telah diterima admin.",
            orderSn = orderSn
        )

        persist()
    }

    fun find(query: String): Order? {
        val q = query.trim()
        if (q.isEmpty()) return null
        return orders.firstOrNull {
            it.orderSn.equals(q, ignoreCase = true) || it.trackingNumber.equals(q, ignoreCase = true)
        }
    }

    fun advanceStatus(orderSn: String) {
        val index = orders.indexOfFirst { it.orderSn == orderSn }
        if (index < 0) return
        val currentOrder = orders[index]

        if (currentOrder.isCancelled) return

        val nextStatus = when (currentOrder.status) {
            OrderStatus.BELUM_DIPROSES, OrderStatus.PERLU_VALIDASI -> OrderStatus.DITERIMA
            OrderStatus.DITERIMA, OrderStatus.SIAP_DIKEMAS, OrderStatus.SEDANG_DIKEMAS -> OrderStatus.DIKEMAS
            OrderStatus.DIKEMAS -> OrderStatus.SIAP_KIRIM
            OrderStatus.SIAP_KIRIM -> OrderStatus.DIKIRIM
            OrderStatus.DIKIRIM, OrderStatus.BERMASALAH, OrderStatus.DIBATALKAN -> null
        } ?: return

        orders[index] = currentOrder.copy(status = nextStatus)
        logs.add(
            0,
            WarehouseLog(
                orderSn = orderSn,
                adminName = Session.currentUser?.name ?: "Admin Gudang",
                fromStatus = currentOrder.status.label,
                toStatus = nextStatus.label,
                ipAddress = "192.168.1.15",
                time = LocalDateTime.now()
            )
        )

        addBuyerNotification(
            title = "Status Pesanan #$orderSn Berubah",
            message = "Pesanan Anda sekarang: ${nextStatus.buyerLabel}",
            orderSn = orderSn
        )

        persist()
    }

    fun updateStatus(orderSn: String, newStatus: OrderStatus) {
        val index = orders.indexOfFirst { it.orderSn == orderSn }
        if (index < 0) return
        val prev = orders[index].status
        orders[index] = orders[index].copy(status = newStatus)
        logs.add(
            0,
            WarehouseLog(
                orderSn = orderSn,
                adminName = Session.currentUser?.name ?: "Admin Gudang",
                fromStatus = prev.label,
                toStatus = newStatus.label,
                ipAddress = "192.168.1.15",
                time = LocalDateTime.now()
            )
        )

        addBuyerNotification(
            title = "Status Pesanan #$orderSn Diperbarui",
            message = "Pesanan Anda kini berstatus: ${newStatus.buyerLabel}",
            orderSn = orderSn
        )

        persist()
    }

    fun bulkUpdateStatus(orderSns: List<String>, target: OrderStatus): Int {
        var count = 0
        orderSns.forEach { sn ->
            val index = orders.indexOfFirst { it.orderSn == sn }
            if (index >= 0) {
                val order = orders[index]
                if (!order.isCancelled) {
                    val prev = order.status
                    orders[index] = order.copy(status = target)
                    logs.add(
                        0,
                        WarehouseLog(
                            orderSn = sn,
                            adminName = Session.currentUser?.name ?: "Admin Gudang",
                            fromStatus = prev.label,
                            toStatus = target.label,
                            ipAddress = "192.168.1.15",
                            time = LocalDateTime.now()
                        )
                    )
                    addBuyerNotification(
                        title = "Status Pesanan #$sn Diperbarui",
                        message = "Pesanan Anda kini berstatus: ${target.buyerLabel}",
                        orderSn = sn
                    )
                    count++
                }
            }
        }
        if (count > 0) persist()
        return count
    }

    fun updateReturnVerification(returnId: String, newStatus: ReturnStatus, note: String, verifiedBy: String) {
        val index = returns.indexOfFirst { it.id == returnId }
        if (index >= 0) {
            val r = returns[index]
            returns[index] = r.copy(
                status = newStatus,
                physicalNote = note,
                verifiedBy = verifiedBy,
                verifiedAt = LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm, dd-MM-yyyy"))
            )

            if (newStatus == ReturnStatus.DITERIMA_BAIK) {
                val order = orders.firstOrNull { it.orderSn == r.orderSn }
                order?.items?.forEach { item ->
                    val prodIndex = products.indexOfFirst { it.name.equals(item.productName, true) || it.sku.equals(item.sku, true) }
                    if (prodIndex >= 0) {
                        val p = products[prodIndex]
                        products[prodIndex] = p.copy(stock = p.stock + item.qty, isActive = true)
                    }
                }
            }

            logs.add(
                0,
                WarehouseLog(
                    orderSn = r.orderSn,
                    adminName = verifiedBy,
                    fromStatus = "Retur (${r.status.label})",
                    toStatus = "Verifikasi Retur (${newStatus.label})",
                    time = LocalDateTime.now()
                )
            )

            addBuyerNotification(
                title = "Status Retur #$returnId",
                message = "Pengajuan retur pesanan #${r.orderSn} diperbarui: ${newStatus.label}",
                orderSn = r.orderSn
            )

            persist()
        }
    }

    var lastSyncTime by mutableStateOf(LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss dd-MM-yyyy")))
    var isSyncing by mutableStateOf(false)

    suspend fun syncFromMarketplaceFull(): String {
        if (isSyncing) return "Sinkronisasi sedang berjalan..."
        isSyncing = true
        delay(2500)

        syncCounter++
        val timeStr = LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss dd-MM-yyyy"))
        lastSyncTime = timeStr

        syncLogs.add(
            0,
            SyncLogRecord(
                id = "SYNC-$syncCounter-1",
                time = timeStr,
                type = "SyncShopeeOrdersJob",
                result = "SUCCESS",
                recordsCount = 2,
                message = "Berhasil menarik 2 pesanan baru dari Shopee Open API V2.",
                rawPayload = """{"code":0,"message":"success","response":{"synced_at":"$timeStr","orders_fetched":2,"status":"COMPLETED"}}""",
                jobName = "Sinkron Pesanan",
                newCount = 2,
                updatedCount = 0,
                durationMs = 1250,
                isFailed = false
            )
        )
        syncLogs.add(
            1,
            SyncLogRecord(
                id = "SYNC-$syncCounter-2",
                time = timeStr,
                type = "SyncShopeeLogisticsJob",
                result = "SUCCESS",
                recordsCount = orders.size,
                message = "Berhasil memperbarui nomor resi & estimasi kurir SPX.",
                rawPayload = """{"code":0,"message":"success","response":{"synced_at":"$timeStr","tracking_updated":${orders.size}}}""",
                jobName = "Sinkron Logistik",
                newCount = 0,
                updatedCount = orders.size,
                durationMs = 840,
                isFailed = false
            )
        )
        syncLogs.add(
            2,
            SyncLogRecord(
                id = "SYNC-$syncCounter-3",
                time = timeStr,
                type = "SyncShopeeReturnsJob",
                result = "SUCCESS",
                recordsCount = returns.size,
                message = "Berhasil menyinkronkan status pengajuan komplain retur pembeli.",
                rawPayload = """{"code":0,"message":"success","response":{"synced_at":"$timeStr","returns_checked":${returns.size}}}""",
                jobName = "Sinkron Retur",
                newCount = 0,
                updatedCount = returns.size,
                durationMs = 620,
                isFailed = false
            )
        )

        val newOrder = syncFromMarketplace()
        isSyncing = false
        persist()
        return "Sinkronisasi berhasil! 3 Job selesai, pesanan baru (#${newOrder.orderSn}) masuk."
    }

    fun retrySyncLog(logId: String) {
        val index = syncLogs.indexOfFirst { it.id == logId }
        if (index >= 0) {
            val log = syncLogs[index]
            syncLogs[index] = log.copy(
                result = "SUCCESS",
                isFailed = false,
                message = "Coba lagi berhasil! Data ${log.jobName} telah disinkronkan ulang.",
                time = LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss dd-MM-yyyy"))
            )
            persist()
        }
    }

    fun syncShopeeNow(): String {
        syncCounter++
        val timeStr = LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss dd-MM-yyyy"))
        val newOrdersCount = (1..3).random()

        syncLogs.add(
            0,
            SyncLogRecord(
                id = "SYNC-$syncCounter",
                time = timeStr,
                type = "SyncShopeeOrdersJob",
                result = "SUCCESS",
                recordsCount = newOrdersCount,
                message = "Berhasil menarik $newOrdersCount pesanan baru dari Shopee Open API.",
                rawPayload = """{"code":0,"message":"success","response":{"synced_at":"$timeStr","orders_fetched":$newOrdersCount}}"""
            )
        )
        persist()
        return "Sinkronisasi Shopee selesai dijalankan."
    }

    fun runReconciliationJob(): String {
        val newRecords = orders.map { order ->
            val shipped = order.status == OrderStatus.DIKIRIM
            val matchStatus = when {
                order.marketplaceStatus == "CANCELLED" -> {
                    if (shipped) ReconciliationStatus.SELISIH else ReconciliationStatus.SESUAI
                }
                order.marketplaceStatus in listOf("COMPLETED", "SHIPPED") -> {
                    if (shipped) ReconciliationStatus.SESUAI else ReconciliationStatus.SELISIH
                }
                else -> ReconciliationStatus.BELUM_DICEK
            }
            val diagnosis = when (matchStatus) {
                ReconciliationStatus.SESUAI -> "Status pesanan di Shopee dan status fisik di gudang telah selaras."
                ReconciliationStatus.SELISIH -> {
                    if (order.marketplaceStatus == "CANCELLED") {
                        "Peringatan: Pesanan dibatalkan di Shopee namun status gudang tercatat telah dikirim!"
                    } else {
                        "Shopee menyatakan pesanan selesai/terkirim, namun gudang belum menandai paket sebagai 'Dikirim'."
                    }
                }
                ReconciliationStatus.BELUM_DICEK -> "Pesanan masih dalam proses aktif pergudangan & Shopee."
            }

            ReconciliationRecord(
                orderSn = order.orderSn,
                orderValue = order.total.toLong(),
                cashBalance = if (matchStatus == ReconciliationStatus.SESUAI) order.total.toLong() else 0L,
                difference = if (matchStatus == ReconciliationStatus.SELISIH) order.total.toLong() else 0L,
                isMatch = matchStatus == ReconciliationStatus.SESUAI,
                matchStatus = matchStatus,
                marketplaceStatus = order.marketplaceStatus,
                warehouseStatus = order.status,
                investigationNote = "",
                diagnosis = diagnosis,
                period = "Oktober 2026",
                checkedAt = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm"))
            )
        }

        reconciliation.clear()
        reconciliation.addAll(newRecords)
        persist()
        return "Audit rekonsiliasi selesai dijalankan untuk seluruh ${orders.size} pesanan."
    }

    fun resolveDiscrepancy(orderSn: String, note: String = "Diselaraskan otomatis oleh Owner"): Boolean {
        val orderIndex = orders.indexOfFirst { it.orderSn == orderSn }
        if (orderIndex >= 0) {
            val order = orders[orderIndex]
            orders[orderIndex] = order.copy(status = OrderStatus.DIKIRIM)

            logs.add(
                0,
                WarehouseLog(
                    orderSn = orderSn,
                    adminName = Session.currentUser?.name ?: "Owner",
                    fromStatus = order.status.label,
                    toStatus = "Dikirim",
                    ipAddress = "192.168.1.1 (Audit Resolve)",
                    time = LocalDateTime.now()
                )
            )

            val recIndex = reconciliation.indexOfFirst { it.orderSn == orderSn }
            if (recIndex >= 0) {
                val r = reconciliation[recIndex]
                reconciliation[recIndex] = r.copy(
                    isMatch = true,
                    matchStatus = ReconciliationStatus.SESUAI,
                    warehouseStatus = OrderStatus.DIKIRIM,
                    investigationNote = note,
                    diagnosis = "Status telah diselaraskan ke 'Dikirim' sesuai konfirmasi data ekspedisi.",
                    difference = 0L,
                    cashBalance = r.orderValue
                )
            }
            persist()
            return true
        }
        return false
    }

    fun updateInvestigationNote(orderSn: String, note: String) {
        val recIndex = reconciliation.indexOfFirst { it.orderSn == orderSn }
        if (recIndex >= 0) {
            reconciliation[recIndex] = reconciliation[recIndex].copy(investigationNote = note)
            persist()
        }
    }

    fun addUser(user: User) {
        users.add(user)
        persist()
    }

    fun toggleUserStatus(userId: String) {
        val index = users.indexOfFirst { it.id == userId }
        if (index >= 0) {
            val u = users[index]
            users[index] = u.copy(isActive = !u.isActive)
            persist()
        }
    }

    fun unlockUser(userId: String) {
        val index = users.indexOfFirst { it.id == userId }
        if (index >= 0) {
            users[index] = users[index].copy(isLocked = false)
            persist()
        }
    }

    var isOfflineBannerVisible by mutableStateOf(false)

    fun loadProducts(context: Context) {
        CoroutineScope(Dispatchers.IO).launch {
            val result = ProductRemoteRepository.fetchProducts(context)
            withContext(Dispatchers.Main) {
                if (result.isSuccess) {
                    val list = result.getOrNull().orEmpty()
                    if (list.isNotEmpty()) {
                        products.clear()
                        products.addAll(list)
                    }
                    isOfflineBannerVisible = false
                } else {
                    if (products.isEmpty()) {
                        products.clear()
                        products.addAll(DummyData.products)
                    }
                    isOfflineBannerVisible = true
                }
            }
        }
    }

    suspend fun addProductRemote(context: Context, product: Product, imageUri: Uri?): Result<String> {
        var finalProduct = product
        if (imageUri != null) {
            val uploadRes = ProductRemoteRepository.uploadImage(context, imageUri)
            if (uploadRes.isSuccess) {
                val path = uploadRes.getOrNull().orEmpty()
                val fullUrl = ServerConfig.getBaseUrl(context) + path
                finalProduct = product.copy(imageUrl = fullUrl)
            } else {
                return Result.failure(uploadRes.exceptionOrNull() ?: Exception("Gagal upload foto"))
            }
        }
        val res = ProductRemoteRepository.addProduct(context, finalProduct)
        if (res.isSuccess) {
            loadProducts(context)
        }
        return res
    }

    suspend fun updateProductRemote(context: Context, product: Product, imageUri: Uri?): Result<String> {
        var finalProduct = product
        if (imageUri != null) {
            val uploadRes = ProductRemoteRepository.uploadImage(context, imageUri)
            if (uploadRes.isSuccess) {
                val path = uploadRes.getOrNull().orEmpty()
                val fullUrl = ServerConfig.getBaseUrl(context) + path
                finalProduct = product.copy(imageUrl = fullUrl)
            } else {
                return Result.failure(uploadRes.exceptionOrNull() ?: Exception("Gagal upload foto"))
            }
        }
        val res = ProductRemoteRepository.updateProduct(context, product.id, finalProduct)
        if (res.isSuccess) {
            loadProducts(context)
        }
        return res
    }

    suspend fun deleteProductRemote(context: Context, productId: String): Result<String> {
        val res = ProductRemoteRepository.deleteProduct(context, productId)
        if (res.isSuccess) {
            loadProducts(context)
        }
        return res
    }

    fun createOrder(customerName: String, courier: String, items: List<OrderItem>, rackLocation: String): Order {
        syncCounter++
        val order = Order(
            orderSn = "2610S" + syncCounter.toString().padStart(4, '0'),
            customerName = customerName,
            courier = courier,
            trackingNumber = "SPX-2610S-" + (2000 + syncCounter),
            rackLocation = rackLocation,
            status = OrderStatus.BELUM_DIPROSES,
            marketplaceStatus = "READY_TO_SHIP",
            orderDate = LocalDateTime.now(),
            slaDeadline = LocalDateTime.now().plusHours(24),
            items = items
        )
        orders.add(0, order)
        syncLogs.add(0, SyncLogRecord("SL" + (syncLogs.size + 1), LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss dd-MM-yyyy")), "Pesanan Baru (Sales)", "Sukses (Order #${order.orderSn})"))
        persist()
        return order
    }

    fun syncFromMarketplace(): Order {
        syncCounter++
        val names = listOf("Maya Putri", "Fajar Nugroho", "Citra Dewi", "Yoga Pratama")
        val couriers = listOf("SPX Standard", "JNE Reguler", "J&T Express")
        val racks = listOf("A", "B", "C", "D")
        val product = products.randomOrNull() ?: DummyData.products[0]
        val order = Order(
            orderSn = "2610N" + syncCounter.toString().padStart(4, '0'),
            customerName = names.random(),
            courier = couriers.random(),
            trackingNumber = "SPX-2610-" + (1000 + syncCounter),
            rackLocation = "Rak " + racks.random() + "-0" + (1..5).random(),
            status = OrderStatus.BELUM_DIPROSES,
            marketplaceStatus = "READY_TO_SHIP",
            orderDate = LocalDateTime.now(),
            slaDeadline = LocalDateTime.now().plusHours(24),
            items = listOf(OrderItem(product.name, (1..3).random(), product.price, product.sku))
        )
        orders.add(0, order)
        syncLogs.add(0, SyncLogRecord("SL" + (syncLogs.size + 1), LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss dd-MM-yyyy")), "Pesanan", "Berhasil (Order #${order.orderSn})"))
        persist()
        return order
    }
}
