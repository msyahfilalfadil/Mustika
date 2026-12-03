package com.example.mustika.data.db

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import com.example.mustika.data.PasswordHasher
import com.example.mustika.data.Role
import com.example.mustika.data.ShopeeStatus
import com.example.mustika.data.WarehouseStatus
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * Sample data for demonstrations, dated relative to the day the app is first opened.
 * Buyer names are masked the way Shopee shows them; nothing here is real customer data.
 */
internal object SeedData {

    const val DEMO_PASSWORD = "password"

    private val users = listOf(
        Triple("Admin Mustika", "admin@mustika.test", Role.ADMIN),
        Triple("Budi (Gudang)", "gudang@mustika.test", Role.GUDANG),
        Triple("Sinta (Marketplace)", "marketplace@mustika.test", Role.MARKETPLACE),
    )

    private val products = listOf(
        Triple("YB-MEAL-POTCHEESE-1", "Yummy Bites Meal Potato & Cheese (Step 1)", "Yummy Bites"),
        Triple("YB-MEAL-CHIXRISOTTO-3", "Yummy Bites Meal Chicken Risotto with Cheese (Step 3)", "Yummy Bites"),
        Triple("YB-CRUNCH-CHOCOMALT", "Yummy Bites Crunchies Chocolate Malt", "Yummy Bites"),
        Triple("YB-CRUNCH-CHEESE", "Yummy Bites Crunchies Cheese", "Yummy Bites"),
        Triple("YB-CRUNCH-STROBERI", "Yummy Bites Crunchies Strawberry", "Yummy Bites"),
        Triple("YB-ROLL-CHEESE", "Yummy Bites BebeRoll Cheese", "Yummy Bites"),
        Triple("YB-ROLL-BLUEBERRY", "Yummy Bites BebeRoll Blueberry", "Yummy Bites"),
        Triple("YB-ROLL-STROBERI", "Yummy Bites BebeRoll Strawberry", "Yummy Bites"),
        Triple("YB-KALDU-AYAM", "Yummy Bites Free Range Chicken Broth", "Yummy Bites"),
        Triple("YB-MADU-FOREST", "Yummy Bites Wild Forest Honey", "Yummy Bites"),
        Triple("YB-PUREE-BBA", "Yummy Bites Purée Blueberry, Banana & Apple", "Yummy Bites"),
        Triple("YB-CRACKER-SAYUR", "Yummy Bites Crackers Vegetables", "Yummy Bites"),
        Triple("BJ-KOSHI-5KG", "Koshikari 5 Kg", "Beras Impor"),
        Triple("BJ-HANARO-5KG", "Hanaro 5 Kg", "Beras Impor"),
        Triple("BJAS-LEON-5KG", "Leon Thai Jasmine 5 Kg", "Beras Impor"),
        Triple("BO-MERAH-2KG", "Merah Organik 2 Kg", "Beras Impor"),
    )

    private class SeedOrder(
        val daysAgo: Long,
        val hour: Int,
        val buyer: String,
        val courier: String,
        val items: List<Pair<String, Int>>,
        val shopeeStatus: String,
        val warehouseStatus: WarehouseStatus?,
        /** Day the warehouse marked it Dikirim, if different from the order day. */
        val shippedDaysAgo: Long? = null,
    )

    private val orders = listOf(
        // Three days ago: everything has left, one parcel was never recorded by the warehouse.
        SeedOrder(3, 8, "r****a", "SPX Standard", listOf("YB-CRUNCH-CHEESE" to 2), ShopeeStatus.COMPLETED, WarehouseStatus.DIKIRIM),
        SeedOrder(3, 9, "d***s", "J&T Express", listOf("BJ-KOSHI-5KG" to 1), ShopeeStatus.COMPLETED, WarehouseStatus.DIKIRIM),
        SeedOrder(3, 11, "a****i", "SPX Standard", listOf("YB-ROLL-BLUEBERRY" to 3), ShopeeStatus.SHIPPED, WarehouseStatus.DIKEMAS),
        SeedOrder(3, 14, "s***a", "SiCepat REG", listOf("YB-KALDU-AYAM" to 1, "YB-MADU-FOREST" to 1), ShopeeStatus.TO_RETURN, WarehouseStatus.DIKIRIM),
        // Sent three days ago, but no courier has picked it up.
        SeedOrder(4, 15, "w****o", "Anteraja", listOf("BJAS-LEON-5KG" to 1), ShopeeStatus.PROCESSED, WarehouseStatus.DIKIRIM, shippedDaysAgo = 3),

        // Two days ago: one variant swap and one cancelled order that still left.
        SeedOrder(2, 8, "n***a", "SPX Standard", listOf("YB-ROLL-CHEESE" to 2), ShopeeStatus.SHIPPED, WarehouseStatus.DIKIRIM),
        SeedOrder(2, 9, "f****h", "J&T Express", listOf("YB-CRUNCH-CHOCOMALT" to 1, "YB-PUREE-BBA" to 2), ShopeeStatus.COMPLETED, WarehouseStatus.DIKIRIM),
        SeedOrder(2, 10, "y***i", "SPX Standard", listOf("YB-MEAL-POTCHEESE-1" to 4), ShopeeStatus.SHIPPED, WarehouseStatus.DIKIRIM),
        SeedOrder(2, 13, "h****n", "SiCepat REG", listOf("BJ-HANARO-5KG" to 1), ShopeeStatus.CANCELLED, WarehouseStatus.DIKIRIM),
        SeedOrder(2, 16, "m***a", "SPX Standard", listOf("YB-CRACKER-SAYUR" to 2), ShopeeStatus.CANCELLED, null),

        // Yesterday: a quantity difference and a buyer who asked to cancel.
        SeedOrder(1, 8, "t****a", "SPX Standard", listOf("YB-CRUNCH-STROBERI" to 2, "YB-CRUNCH-CHEESE" to 1), ShopeeStatus.SHIPPED, WarehouseStatus.DIKIRIM),
        SeedOrder(1, 9, "b***i", "J&T Express", listOf("BO-MERAH-2KG" to 2), ShopeeStatus.SHIPPED, WarehouseStatus.DIKIRIM),
        SeedOrder(1, 10, "l****a", "SPX Standard", listOf("YB-MEAL-CHIXRISOTTO-3" to 3), ShopeeStatus.SHIPPED, WarehouseStatus.DIKIRIM),
        SeedOrder(1, 12, "k***n", "Anteraja", listOf("YB-ROLL-STROBERI" to 1, "YB-ROLL-CHEESE" to 1), ShopeeStatus.SHIPPED, WarehouseStatus.DIKIRIM),
        SeedOrder(1, 15, "p****r", "SPX Standard", listOf("YB-KALDU-AYAM" to 2), ShopeeStatus.IN_CANCEL, WarehouseStatus.DIKEMAS),

        // Today: orders still being handled.
        SeedOrder(0, 7, "e***a", "SPX Standard", listOf("YB-CRUNCH-CHEESE" to 1, "YB-CRUNCH-CHOCOMALT" to 1), ShopeeStatus.PROCESSED, WarehouseStatus.SIAP_KIRIM),
        SeedOrder(0, 8, "g****l", "J&T Express", listOf("BJ-KOSHI-5KG" to 2), ShopeeStatus.PROCESSED, WarehouseStatus.DIKEMAS),
        SeedOrder(0, 9, "i***h", "SPX Standard", listOf("YB-PUREE-BBA" to 3), ShopeeStatus.READY_TO_SHIP, WarehouseStatus.DITERIMA),
        SeedOrder(0, 10, "o****a", "SiCepat REG", listOf("YB-ROLL-BLUEBERRY" to 2), ShopeeStatus.READY_TO_SHIP, null),
        SeedOrder(0, 11, "u***t", "SPX Standard", listOf("YB-MADU-FOREST" to 1), ShopeeStatus.READY_TO_SHIP, null),
        SeedOrder(0, 12, "c****a", "Anteraja", listOf("BJAS-LEON-5KG" to 1, "BO-MERAH-2KG" to 1), ShopeeStatus.UNPAID, null),
    )

    fun insert(db: SQLiteDatabase) {
        val now = LocalDateTime.now().withSecond(0).withNano(0)
        val today = now.toLocalDate()

        val passwordHash = PasswordHasher.hash(DEMO_PASSWORD)
        users.forEach { (name, email, role) ->
            db.insertOrThrow("users", null, ContentValues().apply {
                put("name", name)
                put("email", email)
                put("password_hash", passwordHash)
                put("role", role.value)
                put("created_at", now.toString())
            })
        }

        val productNames = products.associate { it.first to it.second }
        products.forEach { (sku, name, category) ->
            db.insertOrThrow("products", null, ContentValues().apply {
                put("sku", sku)
                put("name", name)
                put("category", category)
            })
        }

        val orderSns = orders.mapIndexed { index, seed ->
            // Opened early in the morning, today's orders would lie in the future: keep them in the past.
            val placedAt = today.minusDays(seed.daysAgo).atTime(seed.hour, (index * 7) % 60)
                .coerceAtMost(now.minusMinutes(5L * (orders.size - index)))
            val orderSn = placedAt.format(DateTimeFormatter.ofPattern("yyMMdd")) + snSuffix(index)
            val shippedAt = if (seed.warehouseStatus == WarehouseStatus.DIKIRIM) {
                (seed.shippedDaysAgo?.let { today.minusDays(it).atTime(16, 0) } ?: placedAt.plusHours(5)).coerceAtMost(now)
            } else {
                null
            }
            val hasTracking = seed.shopeeStatus !in setOf(ShopeeStatus.UNPAID, ShopeeStatus.READY_TO_SHIP, ShopeeStatus.CANCELLED)

            val orderId = db.insertOrThrow("orders", null, ContentValues().apply {
                put("shopee_order_sn", orderSn)
                put("buyer_name", seed.buyer)
                put("courier", seed.courier)
                put("tracking_number", if (hasTracking) trackingNumber(seed.courier, index) else null)
                put("marketplace_status", seed.shopeeStatus)
                put("warehouse_status", seed.warehouseStatus?.value)
                put("warehouse_shipped_at", shippedAt?.toString())
                put("order_placed_at", placedAt.toString())
            })

            seed.items.forEach { (sku, quantity) ->
                db.insertOrThrow("order_items", null, ContentValues().apply {
                    put("order_id", orderId)
                    put("sku", sku)
                    put("item_name", productNames.getValue(sku))
                    put("quantity", quantity)
                })
            }

            insertWarehouseLogs(db, orderId, seed.warehouseStatus, placedAt, shippedAt, now)

            if (seed.shopeeStatus == ShopeeStatus.TO_RETURN) {
                db.insertOrThrow("order_returns", null, ContentValues().apply {
                    put("order_id", orderId)
                    put("shopee_return_sn", "R$orderSn")
                    put("reason", "Kemasan penyok saat diterima")
                    put("status", "PROCESSING")
                    put("requested_at", placedAt.plusDays(2).coerceAtMost(now).toString())
                })
            }

            orderSn
        }

        insertWarehouseReport(db, today, orderSns, productNames)
    }

    /** The status history the warehouse would have produced to reach the order's current status. */
    private fun insertWarehouseLogs(
        db: SQLiteDatabase,
        orderId: Long,
        status: WarehouseStatus?,
        placedAt: LocalDateTime,
        shippedAt: LocalDateTime?,
        now: LocalDateTime,
    ) {
        if (status == null) return
        val steps = WarehouseStatus.entries.take(status.ordinal + 1)
        steps.forEachIndexed { step, toStatus ->
            val at = if (toStatus == WarehouseStatus.DIKIRIM && shippedAt != null) shippedAt else placedAt.plusMinutes(30L + step * 40L)
            db.insertOrThrow("warehouse_logs", null, ContentValues().apply {
                put("order_id", orderId)
                put("user_name", "Budi (Gudang)")
                put("from_status", steps.getOrNull(step - 1)?.value)
                put("to_status", toStatus.value)
                put("created_at", at.coerceAtMost(now).toString())
            })
        }
    }

    /**
     * Daily warehouse reports for two days ago and yesterday, as the warehouse would upload them on the web.
     * They include a variant swap, a quantity difference, a cancelled order that left and an order Shopee does not know.
     */
    private fun insertWarehouseReport(db: SQLiteDatabase, today: LocalDate, orderSns: List<String>, names: Map<String, String>) {
        fun line(daysAgo: Long, orderSn: String, sku: String, quantity: Int, note: String? = null) {
            db.insertOrThrow("warehouse_shipment_lines", null, ContentValues().apply {
                put("shipped_on", today.minusDays(daysAgo).toString())
                put("order_sn", orderSn)
                put("sku", sku)
                put("item_name", names[sku])
                put("quantity", quantity)
                put("note", note)
            })
        }

        // Two days ago (orders 5 to 8).
        line(2, orderSns[5], "YB-ROLL-STROBERI", 2, "Stok BebeRoll Cheese habis, diganti Strawberry")
        line(2, orderSns[6], "YB-CRUNCH-CHOCOMALT", 1)
        line(2, orderSns[6], "YB-PUREE-BBA", 2)
        line(2, orderSns[7], "YB-MEAL-POTCHEESE-1", 4)
        line(2, orderSns[8], "BJ-HANARO-5KG", 1)

        // Yesterday (orders 10 to 13, plus one order from another channel).
        line(1, orderSns[10], "YB-CRUNCH-STROBERI", 2)
        line(1, orderSns[10], "YB-CRUNCH-CHEESE", 1)
        line(1, orderSns[11], "BO-MERAH-2KG", 1, "Sisa 1 pcs, kekurangan menyusul")
        line(1, orderSns[12], "YB-MEAL-CHIXRISOTTO-3", 3)
        line(1, orderSns[13], "YB-ROLL-STROBERI", 1)
        line(1, orderSns[13], "YB-ROLL-CHEESE", 1)
        line(1, today.minusDays(1).format(DateTimeFormatter.ofPattern("yyMMdd")) + "ZZTEST01", "YB-MADU-FOREST", 1)
    }

    private fun snSuffix(index: Int): String {
        val alphabet = "ABCDEFGHJKMNPQRSTUVWXYZ23456789"
        var n = (index + 1) * 2_654_435_761L % 1_000_000_000_000L
        return buildString {
            repeat(8) {
                append(alphabet[(n % alphabet.length).toInt()])
                n /= alphabet.length
            }
        }
    }

    private fun trackingNumber(courier: String, index: Int): String {
        val prefix = when {
            courier.startsWith("SPX") -> "SPXID0"
            courier.startsWith("J&T") -> "JT"
            courier.startsWith("SiCepat") -> "00"
            else -> "TSA"
        }
        return prefix + (4_100_000_000L + index * 7_919L).toString()
    }
}
