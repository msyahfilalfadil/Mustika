package com.example.mustika.data

import com.example.mustika.data.WarehouseReport.Result
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class WarehouseReportTest {
    private val day = LocalDate.of(2026, 12, 1)

    private fun order(sn: String, status: String = ShopeeStatus.SHIPPED) =
        Order(0, sn, "a***i", "SPX", null, status, WarehouseStatus.DIKIRIM, null, LocalDateTime.of(2026, 12, 1, 8, 0), 0)

    private fun line(sn: String, sku: String, qty: Int, note: String? = null) = ShipmentLine(day, sn, sku, null, qty, note)

    @Test
    fun `classifies each order against Shopee`() {
        val shopee = mapOf(
            "A" to (order("A") to listOf(OrderItem("SKU1", "Satu", 2))),
            "B" to (order("B") to listOf(OrderItem("YBRC23", "Varian 23", 1))),
            "C" to (order("C") to listOf(OrderItem("SKU1", "Satu", 3))),
            "D" to (order("D", ShopeeStatus.CANCELLED) to listOf(OrderItem("SKU1", "Satu", 1))),
        )
        val lines = listOf(
            line("A", "sku1 ", 2),
            line("B", "YBRC24", 1, "stok 23 habis"),
            line("C", "SKU1", 1),
            line("D", "SKU1", 1),
            line("E", "SKU9", 1),
        )

        val recap = WarehouseReport.build(lines, shopee, mapOf("SKU1" to "Produk Satu"))
        val results = recap.orders.associate { it.orderSn to it.result }

        assertEquals(Result.COCOK, results["A"])
        assertEquals(Result.GANTI_VARIAN, results["B"])
        assertEquals(Result.JUMLAH_BEDA, results["C"])
        assertEquals(Result.PESANAN_BATAL, results["D"])
        assertEquals(Result.TIDAK_ADA_DI_SHOPEE, results["E"])
        assertEquals(listOf(WarehouseReport.Swap("YBRC23", "YBRC24", 1)), recap.orders.first { it.orderSn == "B" }.swaps)
        assertEquals(listOf("stok 23 habis"), recap.orders.first { it.orderSn == "B" }.notes)
    }

    @Test
    fun `sku recap keeps the warehouse quantity and explains differences`() {
        val shopee = mapOf("B" to (order("B") to listOf(OrderItem("YBRC23", "Varian 23", 2))))
        val recap = WarehouseReport.build(listOf(line("B", "YBRC24", 2)), shopee, emptyMap())

        val rows = recap.skus.associateBy { it.sku }
        assertEquals(2, rows.getValue("YBRC23").shopeeQty)
        assertEquals(0, rows.getValue("YBRC23").warehouseQty)
        assertEquals("diganti ke YBRC24 (2)", rows.getValue("YBRC23").explanation)
        assertEquals(2, rows.getValue("YBRC24").warehouseQty)
        assertEquals("pengganti YBRC23 (2)", rows.getValue("YBRC24").explanation)
        assertEquals(2, recap.totalWarehouseQty)
    }
}
