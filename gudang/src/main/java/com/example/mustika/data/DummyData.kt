package com.example.mustika.data

import java.time.LocalDateTime

object DummyData {
    private fun inMinutes(minutes: Long): LocalDateTime = LocalDateTime.now().plusMinutes(minutes)

    val users = listOf(
        User("U01", "Admin Gudang", Role.ADMIN_GUDANG, "111111"),
        User("U02", "Admin Marketplace", Role.MARKETPLACE, "222222"),
        User("U03", "Owner", Role.OWNER, "333333"),
        User("U04", "Administrator", Role.ADMIN, "555555")
    )

    val products = listOf(
        Product("P01", "Yummy Bites Pisang", "Snack Bayi", 28000, 240),
        Product("P02", "Yummy Bites Keju", "Snack Bayi", 30000, 180),
        Product("P03", "Yummy Bites Bayam", "Snack Bayi", 30000, 150),
        Product("P04", "Beras Koshihikari 5kg", "Beras Impor", 120000, 90),
        Product("P05", "Beras Thai Jasmine 5kg", "Beras Impor", 95000, 130)
    )

    val orders = listOf(
        Order(
            "2609A1B2C3", "Rina Aprilia", "SPX Standard", "SPX-2609-8812", "Rak A-04",
            OrderStatus.SIAP_DIKEMAS, inMinutes(25),
            listOf(OrderItem("Yummy Bites Pisang", 3, 28000), OrderItem("Yummy Bites Keju", 2, 30000))
        ),
        Order(
            "2609D4E5F6", "Budi Santoso", "JNE Reguler", "JNE-2609-4471", "Rak C-02",
            OrderStatus.SEDANG_DIKEMAS, inMinutes(95),
            listOf(OrderItem("Beras Koshihikari 5kg", 2, 120000))
        ),
        Order(
            "2609G7H8I9", "Sari Wulandari", "J&T Express", "JT-2609-3390", "Rak B-01",
            OrderStatus.PERLU_VALIDASI, inMinutes(180),
            listOf(OrderItem("Beras Thai Jasmine 5kg", 1, 95000), OrderItem("Yummy Bites Bayam", 4, 30000))
        ),
        Order(
            "2609J1K2L3", "Dewi Lestari", "SPX Standard", "SPX-2609-9025", "Rak A-02",
            OrderStatus.DIKIRIM, inMinutes(-120),
            listOf(OrderItem("Yummy Bites Keju", 6, 30000))
        ),
        Order(
            "2609M4N5O6", "Agus Prasetyo", "SPX Standard", "SPX-2609-7741", "Rak D-01",
            OrderStatus.SIAP_DIKEMAS, inMinutes(140),
            listOf(OrderItem("Yummy Bites Pisang", 5, 28000))
        ),
        Order(
            "2609P7Q8R9", "Lina Marlina", "JNE Reguler", "JNE-2609-5530", "Rak B-03",
            OrderStatus.SIAP_DIKEMAS, inMinutes(210),
            listOf(OrderItem("Beras Thai Jasmine 5kg", 3, 95000))
        ),
        Order(
            "2609S1T2U3", "Hendra Wijaya", "J&T Express", "JT-2609-6612", "Rak C-01",
            OrderStatus.PERLU_VALIDASI, inMinutes(240),
            listOf(OrderItem("Yummy Bites Bayam", 2, 30000), OrderItem("Yummy Bites Pisang", 2, 28000))
        )
    )

    val reconciliation = listOf(
        ReconciliationRecord("2609A1B2C3", 5, 5),
        ReconciliationRecord("2609D4E5F6", 2, 2),
        ReconciliationRecord("2609J1K2L3", 6, 6),
        ReconciliationRecord("2608X9Y8Z7", 3, 2)
    )

    val salesSummary = SalesSummary(
        revenueThisMonth = 148_500_000,
        revenueLastMonth = 131_200_000,
        orderCount = 412,
        slaSuccessPercent = 96,
        pendingBalance = 12_350_000,
        weeklyTrend = listOf(4_200_000, 5_100_000, 4_800_000, 6_300_000, 5_700_000, 7_200_000, 6_500_000)
    )
}
