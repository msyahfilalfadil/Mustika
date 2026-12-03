package com.example.mustika.data

import java.time.LocalDateTime

/**
 * Compares the Shopee status of an order with the warehouse status.
 * Same rules as RunReconciliationJob::matchStatusFor in the web app.
 */
object ReconciliationRules {
    /** Shopee statuses where the parcel has already left the warehouse. */
    private val SHIPPED_ON_SHOPEE = setOf(ShopeeStatus.SHIPPED, ShopeeStatus.COMPLETED, ShopeeStatus.TO_RETURN)

    /** Days a parcel the warehouse marked as sent may wait for the courier before it counts as a problem. */
    const val PICKUP_GRACE_DAYS = 3L

    fun statusFor(
        marketplaceStatus: String,
        warehouseStatus: WarehouseStatus?,
        warehouseShippedAt: LocalDateTime?,
        now: LocalDateTime = LocalDateTime.now(),
    ): ReconciliationStatus {
        val shipped = warehouseStatus == WarehouseStatus.DIKIRIM

        return when {
            // Goods should never have left the warehouse for a cancelled order.
            marketplaceStatus == ShopeeStatus.CANCELLED ->
                if (shipped) ReconciliationStatus.SELISIH else ReconciliationStatus.SESUAI

            // The buyer asked to cancel: shipping now needs a look, waiting is fine.
            marketplaceStatus == ShopeeStatus.IN_CANCEL ->
                if (shipped) ReconciliationStatus.SELISIH else ReconciliationStatus.BELUM_DICEK

            // Shopee says it left: the warehouse only still has to record it.
            marketplaceStatus in SHIPPED_ON_SHOPEE ->
                if (shipped) ReconciliationStatus.SESUAI else ReconciliationStatus.BELUM_DICATAT

            // Still in progress on Shopee. Fine, unless the warehouse sent it days ago and no courier came.
            shipped && warehouseShippedAt != null && !warehouseShippedAt.isAfter(now.minusDays(PICKUP_GRACE_DAYS)) ->
                ReconciliationStatus.SELISIH

            else -> ReconciliationStatus.BELUM_DICEK
        }
    }

    fun statusFor(order: Order, now: LocalDateTime = LocalDateTime.now()): ReconciliationStatus =
        statusFor(order.marketplaceStatus, order.warehouseStatus, order.warehouseShippedAt, now)
}
