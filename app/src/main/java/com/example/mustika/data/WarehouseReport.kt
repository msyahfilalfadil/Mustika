package com.example.mustika.data

/**
 * Compares one day of the warehouse report with the Shopee orders it names, per order and per SKU.
 * The warehouse report is what physically left, so it is never adjusted; differences are explained instead.
 * Same rules as WarehouseReportRecap in the web app.
 */
object WarehouseReport {

    enum class Result(val label: String) {
        COCOK("Cocok"),
        GANTI_VARIAN("Ganti varian"),
        JUMLAH_BEDA("Jumlah beda"),
        TIDAK_ADA_DI_SHOPEE("Tidak ada di data Shopee"),
        PESANAN_BATAL("Pesanan batal tapi barang keluar"),
    }

    data class Swap(val from: String, val to: String, val quantity: Int)

    data class OrderResult(
        val orderSn: String,
        val buyerName: String?,
        val result: Result,
        val shopee: Map<String, Int>,
        val warehouse: Map<String, Int>,
        val swaps: List<Swap>,
        val notes: List<String>,
    )

    data class SkuRow(
        val sku: String,
        val name: String?,
        val shopeeQty: Int,
        val warehouseQty: Int,
        val explanation: String,
    ) {
        val difference: Int get() = warehouseQty - shopeeQty
    }

    data class Recap(val orders: List<OrderResult>, val skus: List<SkuRow>) {
        fun count(result: Result): Int = orders.count { it.result == result }
        val totalWarehouseQty: Int get() = skus.sumOf { it.warehouseQty }
    }

    /**
     * @param lines warehouse lines of one day
     * @param shopeeOrders Shopee orders named by those lines, with their items, keyed by order SN
     * @param productNames product name per SKU
     */
    fun build(
        lines: List<ShipmentLine>,
        shopeeOrders: Map<String, Pair<Order, List<OrderItem>>>,
        productNames: Map<String, String>,
    ): Recap {
        val results = lines.groupBy { it.orderSn }.map { (orderSn, orderLines) ->
            val shopeeOrder = shopeeOrders[orderSn]
            val warehouse = sumBySku(orderLines.map { it.sku to it.quantity })
            val shopee = if (shopeeOrder != null && !ShopeeStatus.isCancelled(shopeeOrder.first.marketplaceStatus)) {
                sumBySku(shopeeOrder.second.map { it.sku to it.quantity })
            } else {
                emptyMap()
            }

            val (result, swaps) = when {
                shopeeOrder == null -> Result.TIDAK_ADA_DI_SHOPEE to emptyList()
                shopee.isEmpty() -> Result.PESANAN_BATAL to emptyList()
                else -> compare(shopee, warehouse)
            }

            OrderResult(
                orderSn = orderSn,
                buyerName = shopeeOrder?.first?.buyerName,
                result = result,
                shopee = shopee,
                warehouse = warehouse,
                swaps = swaps,
                notes = orderLines.mapNotNull { it.note?.trim()?.ifEmpty { null } }.distinct(),
            )
        }

        val names = buildMap {
            shopeeOrders.values.flatMap { it.second }.forEach { put(it.sku.normalizedSku(), it.name) }
            lines.forEach { line -> line.itemName?.let { put(line.sku.normalizedSku(), it) } }
            productNames.forEach { (sku, name) -> put(sku.normalizedSku(), name) }
        }

        return Recap(results, skuRows(results, names))
    }

    /** Ordered A, sent B in the same amount: the warehouse swapped a variant that ran out. */
    private fun compare(shopee: Map<String, Int>, warehouse: Map<String, Int>): Pair<Result, List<Swap>> {
        val missing = linkedMapOf<String, Int>()
        val extra = linkedMapOf<String, Int>()

        (shopee.keys + warehouse.keys).toSortedSet().forEach { sku ->
            val difference = (warehouse[sku] ?: 0) - (shopee[sku] ?: 0)
            if (difference < 0) missing[sku] = -difference
            if (difference > 0) extra[sku] = difference
        }

        if (missing.isEmpty() && extra.isEmpty()) return Result.COCOK to emptyList()

        if (missing.isEmpty() || extra.isEmpty() || missing.values.sum() != extra.values.sum()) {
            return Result.JUMLAH_BEDA to emptyList()
        }

        val swaps = mutableListOf<Swap>()
        for ((from, wanted) in missing) {
            var needed = wanted
            for ((to, available) in extra) {
                if (needed == 0) break
                val quantity = minOf(needed, available)
                if (quantity > 0) {
                    swaps += Swap(from, to, quantity)
                    needed -= quantity
                    extra[to] = available - quantity
                }
            }
        }

        return Result.GANTI_VARIAN to swaps
    }

    private fun skuRows(results: List<OrderResult>, names: Map<String, String>): List<SkuRow> {
        val shopeeQty = mutableMapOf<String, Int>()
        val warehouseQty = mutableMapOf<String, Int>()
        val explain = mutableMapOf<String, LinkedHashMap<String, Int>>()
        val explained = setOf(Result.TIDAK_ADA_DI_SHOPEE, Result.PESANAN_BATAL, Result.JUMLAH_BEDA)

        fun note(sku: String, reason: String, count: Int) {
            val reasons = explain.getOrPut(sku) { linkedMapOf() }
            reasons[reason] = (reasons[reason] ?: 0) + count
        }

        for (result in results) {
            result.shopee.forEach { (sku, qty) -> shopeeQty[sku] = (shopeeQty[sku] ?: 0) + qty }
            result.warehouse.forEach { (sku, qty) ->
                warehouseQty[sku] = (warehouseQty[sku] ?: 0) + qty
                if (result.result in explained) note(sku, result.result.label, 1)
            }
            result.swaps.forEach { swap ->
                note(swap.from, "diganti ke ${swap.to}", swap.quantity)
                note(swap.to, "pengganti ${swap.from}", swap.quantity)
            }
        }

        return (shopeeQty.keys + warehouseQty.keys).toSortedSet().map { sku ->
            SkuRow(
                sku = sku,
                name = names[sku],
                shopeeQty = shopeeQty[sku] ?: 0,
                warehouseQty = warehouseQty[sku] ?: 0,
                explanation = explain[sku].orEmpty().entries.joinToString(", ") { "${it.key} (${it.value})" },
            )
        }
    }

    private fun sumBySku(pairs: List<Pair<String, Int>>): Map<String, Int> =
        pairs.groupBy({ it.first.normalizedSku() }, { it.second })
            .mapValues { it.value.sum() }
            .toSortedMap()

    private fun String.normalizedSku(): String = trim().uppercase()
}
