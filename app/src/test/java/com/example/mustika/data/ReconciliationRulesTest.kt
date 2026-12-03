package com.example.mustika.data

import com.example.mustika.data.ReconciliationStatus.BELUM_DICATAT
import com.example.mustika.data.ReconciliationStatus.BELUM_DICEK
import com.example.mustika.data.ReconciliationStatus.SELISIH
import com.example.mustika.data.ReconciliationStatus.SESUAI
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime

class ReconciliationRulesTest {
    private val now = LocalDateTime.of(2026, 12, 3, 12, 0)

    private fun status(shopee: String, warehouse: WarehouseStatus?, shippedDaysAgo: Long? = null) =
        ReconciliationRules.statusFor(shopee, warehouse, shippedDaysAgo?.let { now.minusDays(it) }, now)

    @Test
    fun `shipped on Shopee and recorded by the warehouse matches`() {
        assertEquals(SESUAI, status(ShopeeStatus.SHIPPED, WarehouseStatus.DIKIRIM))
        assertEquals(SESUAI, status(ShopeeStatus.COMPLETED, WarehouseStatus.DIKIRIM))
    }

    @Test
    fun `shipped on Shopee but not recorded by the warehouse`() {
        assertEquals(BELUM_DICATAT, status(ShopeeStatus.SHIPPED, WarehouseStatus.DIKEMAS))
        assertEquals(BELUM_DICATAT, status(ShopeeStatus.TO_RETURN, null))
    }

    @Test
    fun `cancelled order that left the warehouse is a problem`() {
        assertEquals(SELISIH, status(ShopeeStatus.CANCELLED, WarehouseStatus.DIKIRIM))
        assertEquals(SESUAI, status(ShopeeStatus.CANCELLED, null))
        assertEquals(SELISIH, status(ShopeeStatus.IN_CANCEL, WarehouseStatus.DIKIRIM))
        assertEquals(BELUM_DICEK, status(ShopeeStatus.IN_CANCEL, WarehouseStatus.DIKEMAS))
    }

    @Test
    fun `parcel waiting for the courier becomes a problem after the grace period`() {
        assertEquals(BELUM_DICEK, status(ShopeeStatus.PROCESSED, WarehouseStatus.DIKIRIM, shippedDaysAgo = 2))
        assertEquals(SELISIH, status(ShopeeStatus.PROCESSED, WarehouseStatus.DIKIRIM, shippedDaysAgo = 3))
        assertEquals(BELUM_DICEK, status(ShopeeStatus.READY_TO_SHIP, null))
    }
}
