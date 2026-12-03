package com.example.mustika.data

import android.database.Cursor
import com.example.mustika.data.db.MustikaDatabase
import java.time.LocalDate
import java.time.LocalDateTime

/** Read-only queries over orders, returns, products and the warehouse report. Nothing here changes data. */
class OrderRepository(private val database: MustikaDatabase) {

    /** Filter for the warehouse status; [NotHandled] selects orders the warehouse has not touched. */
    sealed interface WarehouseFilter {
        data object All : WarehouseFilter
        data object NotHandled : WarehouseFilter
        data class Status(val status: WarehouseStatus) : WarehouseFilter
    }

    fun orders(
        search: String = "",
        warehouse: WarehouseFilter = WarehouseFilter.All,
        shopeeStatus: String? = null,
    ): List<Order> {
        val where = mutableListOf<String>()
        val args = mutableListOf<String>()

        if (search.isNotBlank()) {
            where += "(o.shopee_order_sn LIKE ? OR o.buyer_name LIKE ? OR o.tracking_number LIKE ?)"
            repeat(3) { args += "%${search.trim()}%" }
        }
        when (warehouse) {
            WarehouseFilter.All -> Unit
            WarehouseFilter.NotHandled -> where += "o.warehouse_status IS NULL"
            is WarehouseFilter.Status -> {
                where += "o.warehouse_status = ?"
                args += warehouse.status.value
            }
        }
        if (shopeeStatus != null) {
            where += "o.marketplace_status = ?"
            args += shopeeStatus
        }

        val sql = buildString {
            append("SELECT $ORDER_COLUMNS FROM orders o")
            if (where.isNotEmpty()) append(" WHERE ").append(where.joinToString(" AND "))
            append(" ORDER BY o.order_placed_at DESC")
        }

        return database.readableDatabase.rawQuery(sql, args.toTypedArray())
            .use { c -> buildList { while (c.moveToNext()) add(c.toOrder()) } }
    }

    fun detail(orderSn: String): OrderDetail? {
        val db = database.readableDatabase
        val order = db.rawQuery("SELECT $ORDER_COLUMNS FROM orders o WHERE o.shopee_order_sn = ?", arrayOf(orderSn))
            .use { c -> if (c.moveToFirst()) c.toOrder() else null }
            ?: return null

        val items = db.rawQuery(
            "SELECT sku, item_name, quantity FROM order_items WHERE order_id = ? ORDER BY id",
            arrayOf(order.id.toString()),
        ).use { c -> buildList { while (c.moveToNext()) add(OrderItem(c.getString(0), c.getString(1), c.getInt(2))) } }

        val logs = db.rawQuery(
            "SELECT from_status, to_status, user_name, note, created_at FROM warehouse_logs WHERE order_id = ? ORDER BY created_at, id",
            arrayOf(order.id.toString()),
        ).use { c ->
            buildList {
                while (c.moveToNext()) {
                    add(
                        WarehouseLog(
                            fromStatus = WarehouseStatus.from(c.getStringOrNull(0)),
                            toStatus = WarehouseStatus.from(c.getString(1))!!,
                            userName = c.getString(2),
                            note = c.getStringOrNull(3),
                            createdAt = LocalDateTime.parse(c.getString(4)),
                        ),
                    )
                }
            }
        }

        return OrderDetail(order, items, logs, ReconciliationRules.statusFor(order))
    }

    fun returns(): List<OrderReturn> = database.readableDatabase.rawQuery(
        """
        SELECT r.shopee_return_sn, o.shopee_order_sn, r.reason, r.status, r.requested_at
        FROM order_returns r JOIN orders o ON o.id = r.order_id
        ORDER BY r.requested_at DESC
        """.trimIndent(),
        null,
    ).use { c ->
        buildList {
            while (c.moveToNext()) {
                add(OrderReturn(c.getString(0), c.getString(1), c.getString(2), c.getString(3), LocalDateTime.parse(c.getString(4))))
            }
        }
    }

    fun products(): List<Product> = database.readableDatabase
        .rawQuery("SELECT sku, name, category, is_active FROM products ORDER BY category, name", null)
        .use { c -> buildList { while (c.moveToNext()) add(Product(c.getString(0), c.getString(1), c.getString(2), c.getInt(3) == 1)) } }

    /** Days that have a warehouse report, newest first. */
    fun reportDates(): List<LocalDate> = database.readableDatabase
        .rawQuery("SELECT DISTINCT shipped_on FROM warehouse_shipment_lines ORDER BY shipped_on DESC", null)
        .use { c -> buildList { while (c.moveToNext()) add(LocalDate.parse(c.getString(0))) } }

    fun warehouseReport(date: LocalDate): WarehouseReport.Recap {
        val db = database.readableDatabase
        val lines = db.rawQuery(
            "SELECT shipped_on, order_sn, sku, item_name, quantity, note FROM warehouse_shipment_lines WHERE shipped_on = ? ORDER BY id",
            arrayOf(date.toString()),
        ).use { c ->
            buildList {
                while (c.moveToNext()) {
                    add(ShipmentLine(LocalDate.parse(c.getString(0)), c.getString(1), c.getString(2), c.getStringOrNull(3), c.getInt(4), c.getStringOrNull(5)))
                }
            }
        }

        val shopeeOrders = lines.map { it.orderSn }.distinct()
            .mapNotNull { sn -> detail(sn)?.let { sn to (it.order to it.items) } }
            .toMap()

        val productNames = products().associate { it.sku to it.name }

        return WarehouseReport.build(lines, shopeeOrders, productNames)
    }

    data class GoodsOutRow(val sku: String, val name: String, val quantity: Int, val orderCount: Int)

    /** Goods the warehouse marked Dikirim between the two dates (inclusive), per SKU, from the Shopee order items. */
    fun goodsOut(from: LocalDate, to: LocalDate): List<GoodsOutRow> = database.readableDatabase.rawQuery(
        """
        SELECT i.sku, MAX(i.item_name), SUM(i.quantity), COUNT(DISTINCT o.id)
        FROM orders o JOIN order_items i ON i.order_id = o.id
        WHERE o.warehouse_status = 'dikirim' AND o.warehouse_shipped_at >= ? AND o.warehouse_shipped_at < ?
        GROUP BY i.sku
        ORDER BY SUM(i.quantity) DESC, i.sku
        """.trimIndent(),
        arrayOf(from.atStartOfDay().toString(), to.plusDays(1).atStartOfDay().toString()),
    ).use { c -> buildList { while (c.moveToNext()) add(GoodsOutRow(c.getString(0), c.getString(1), c.getInt(2), c.getInt(3))) } }

    private fun Cursor.toOrder() = Order(
        id = getLong(0),
        orderSn = getString(1),
        buyerName = getString(2),
        courier = getString(3),
        trackingNumber = getStringOrNull(4),
        marketplaceStatus = getString(5),
        warehouseStatus = WarehouseStatus.from(getStringOrNull(6)),
        warehouseShippedAt = getStringOrNull(7)?.let(LocalDateTime::parse),
        orderedAt = LocalDateTime.parse(getString(8)),
        itemCount = getInt(9),
    )

    private companion object {
        const val ORDER_COLUMNS = """
            o.id, o.shopee_order_sn, o.buyer_name, o.courier, o.tracking_number, o.marketplace_status,
            o.warehouse_status, o.warehouse_shipped_at, o.order_placed_at,
            (SELECT COALESCE(SUM(quantity), 0) FROM order_items WHERE order_id = o.id)
        """
    }
}
