package com.example.mustika.data

import java.time.LocalDateTime

object DummyData {

    val users = mutableListOf(
        User("U01", "Pak Owner Demo", "owner@mustika.test", Role.OWNER, "password", true, "Hari ini, 09:30"),
        User("U02", "Budi Gudang Demo", "gudang@mustika.test", Role.ADMIN_GUDANG, "password", true, "Hari ini, 08:00"),
        User("U03", "Siti Marketplace Demo", "marketplace@mustika.test", Role.MARKETPLACE, "password", true, "Hari ini, 09:15"),
        User("U04", "Admin Menu Toko", "menu@mustika.test", Role.STORE_MENU, "password", true, "Hari ini, 10:00"),
        User("U05", "Andi Pembeli", "pembeli@mustika.test", Role.CUSTOMER, "password", true, "Baru saja")
    )

    // Katalog Asli PT Mustika Makmur Abadi (Yummy Bites & Beras Premium)
    val products = mutableListOf(
        Product(
            id = "P01",
            name = "Yummy Bites Meal Potato & Cheese (Step 1)",
            sku = "YB-MEAL-POTCHEESE-1",
            category = "Step 1",
            price = 32000,
            stock = 45,
            weight = 145,
            description = "Bubur MPASI siap santap resep rumahan untuk tahap awal Si Kecil mulai usia 6 bulan. Dibuat dari kentang lembut berpadu keju cheddar gurih. Bebas gluten dan tanpa pengawet.",
            isActive = true,
            imageUrl = "https://images.unsplash.com/photo-1584308666744-24d5c474f2ae?w=500&auto=format&fit=crop",
            rating = 4.9,
            soldCount = 240,
            ageLabel = "6+ bulan"
        ),
        Product(
            id = "P02",
            name = "Yummy Bites Meal Chicken Risotto with Cheese (Step 3)",
            sku = "YB-MEAL-CHIXRISOTTO-3",
            category = "Step 3",
            price = 35000,
            stock = 38,
            weight = 145,
            description = "Risotto ayam dan keju bertekstur lebih kaya untuk usia 10 bulan ke atas. Praktis, higienis, dan kaya gizi alami.",
            isActive = true,
            imageUrl = "https://images.unsplash.com/photo-1546069901-ba9599a7e63c?w=500&auto=format&fit=crop",
            rating = 4.8,
            soldCount = 185,
            ageLabel = "10+ bulan"
        ),
        Product(
            id = "P03",
            name = "Yummy Bites Meal Salmon, Egg & Spinach (Step 3)",
            sku = "YB-MEAL-SALMONEGG-3",
            category = "Step 3",
            price = 36000,
            stock = 28,
            weight = 145,
            description = "Perpaduan ikan salmon segar, telur ayam, dan bayam kaya nutrisi, Omega 3, dan Vitamin K untuk otak dan fisik anak.",
            isActive = true,
            imageUrl = "https://images.unsplash.com/photo-1519708227418-c8fd9a32b7a2?w=500&auto=format&fit=crop",
            rating = 4.9,
            soldCount = 310,
            ageLabel = "10+ bulan"
        ),
        Product(
            id = "P04",
            name = "Yummy Bites Crunchies Chocolate Malt",
            sku = "YB-CRUNCH-CHOCOMALT",
            category = "Step 2",
            price = 18500,
            stock = 60,
            weight = 25,
            description = "Snack stik panggang rasa cokelat malt lezat untuk anak usia 12 bulan ke atas. Dipanggang bukan digoreng, gluten free.",
            isActive = true,
            imageUrl = "https://images.unsplash.com/photo-1621939514649-280e2ee25f60?w=500&auto=format&fit=crop",
            rating = 4.7,
            soldCount = 95,
            ageLabel = "12+ bulan"
        ),
        Product(
            id = "P05",
            name = "Yummy Bites Crunchies Cheese",
            sku = "YB-CRUNCH-CHEESE",
            category = "Step 2",
            price = 18500,
            stock = 3, // Low stock test for red badge "Sisa 3!"
            weight = 25,
            description = "Snack stik jagung dan beras panggang rasa keju gurih renyah lumer di mulut, aman dari risiko tersedak.",
            isActive = true,
            imageUrl = "https://images.unsplash.com/photo-1599490659213-e2b9527bd087?w=500&auto=format&fit=crop",
            rating = 4.8,
            soldCount = 150,
            ageLabel = "12+ bulan"
        ),
        Product(
            id = "P06",
            name = "Yummy Bites BebeRoll Cheese",
            sku = "YB-ROLL-CHEESE",
            category = "Step 2",
            price = 29000,
            stock = 42,
            weight = 40,
            description = "Snack beras multigrain isi krim keju lezat untuk bayi 9 bulan ke atas.",
            isActive = true,
            imageUrl = "https://images.unsplash.com/photo-1563805042-7684c019e1cb?w=500&auto=format&fit=crop",
            rating = 4.6,
            soldCount = 88,
            ageLabel = "9+ bulan"
        ),
        Product(
            id = "P07",
            name = "Koshikari 5 Kg",
            sku = "BJ-KOSHI-5KG",
            category = "Beras Premium",
            price = 175000,
            stock = 30,
            weight = 5000,
            description = "Beras jepang Koshihikari bertekstur pulen legit istimewa. Cocok untuk hidangan sushi, bento, maupun konsumsi harian keluarga.",
            isActive = true,
            imageUrl = "https://images.unsplash.com/photo-1586201375761-83865001e31c?w=500&auto=format&fit=crop",
            rating = 4.9,
            soldCount = 420,
            ageLabel = "Semua usia"
        ),
        Product(
            id = "P08",
            name = "Hanaro 5 Kg",
            sku = "BJ-HANARO-5KG",
            category = "Beras Premium",
            price = 165000,
            stock = 25,
            weight = 5000,
            description = "Beras premium jenis short-grain khas Korea pulen alami tanpa pewangi sintetik.",
            isActive = true,
            imageUrl = "https://images.unsplash.com/photo-1536304929831-ee1ca9d44906?w=500&auto=format&fit=crop",
            rating = 4.8,
            soldCount = 210,
            ageLabel = "Semua usia"
        ),
        Product(
            id = "P09",
            name = "Jasmine Bangkok 5 Kg",
            sku = "BJAS-BANGKOK-5KG",
            category = "Beras Premium",
            price = 140000,
            stock = 0, // Sold out test
            weight = 5000,
            description = "Beras aromatik melati asli Thailand berbulir panjang, pulen dan beraroma harum alami.",
            isActive = true,
            imageUrl = "https://images.unsplash.com/photo-1613758235256-42a98f121d12?w=500&auto=format&fit=crop",
            rating = 4.7,
            soldCount = 175,
            ageLabel = "Semua usia"
        ),
        Product(
            id = "P10",
            name = "Hitam Organik 2 Kg",
            sku = "BO-HITAM-2KG",
            category = "Beras Premium",
            price = 78000,
            stock = 18,
            weight = 2000,
            description = "Beras hitam organik kaya antosianin dan serat tinggi untuk pola makan sehat.",
            isActive = true,
            imageUrl = "https://images.unsplash.com/photo-1551462147-ff29053bfc14?w=500&auto=format&fit=crop",
            rating = 4.9,
            soldCount = 130,
            ageLabel = "Semua usia"
        )
    )

    val orders = mutableListOf(
        // Order 1: Belum Diproses
        Order(
            orderSn = "2410269ABC01",
            customerName = "Dewi Lestari (Surabaya)",
            courier = "SPX Standard",
            trackingNumber = "SPXID029182910",
            rackLocation = "RAK-A1",
            status = OrderStatus.BELUM_DIPROSES,
            marketplaceStatus = "READY_TO_SHIP",
            orderDate = LocalDateTime.now().minusHours(3),
            slaDeadline = LocalDateTime.now().plusHours(21),
            items = listOf(
                OrderItem("Yummy Bites Meal Potato & Cheese (Step 1)", 3, 32000, "YB-MEAL-POTCHEESE-1"),
                OrderItem("Yummy Bites Crunchies Cheese", 2, 18500, "YB-CRUNCH-CHEESE")
            )
        ),
        // Order 2: Diterima Gudang
        Order(
            orderSn = "2410269ABC02",
            customerName = "Ahmad Faiz (Sidoarjo)",
            courier = "J&T Express",
            trackingNumber = "JT9283749201",
            rackLocation = "RAK-B2",
            status = OrderStatus.DITERIMA,
            marketplaceStatus = "PROCESSED",
            orderDate = LocalDateTime.now().minusHours(8),
            slaDeadline = LocalDateTime.now().plusHours(16),
            items = listOf(
                OrderItem("Koshikari 5 Kg", 1, 175000, "BJ-KOSHI-5KG")
            )
        ),
        // Order 3: Sedang Dikemas
        Order(
            orderSn = "2410269ABC03",
            customerName = "Rini Kusuma (Malang)",
            courier = "SiCepat Ekspres",
            trackingNumber = "004928172910",
            rackLocation = "RAK-C1",
            status = OrderStatus.DIKEMAS,
            marketplaceStatus = "PROCESSED",
            orderDate = LocalDateTime.now().minusHours(14),
            slaDeadline = LocalDateTime.now().plusHours(10),
            items = listOf(
                OrderItem("Yummy Bites Meal Chicken Risotto with Cheese (Step 3)", 2, 35000, "YB-MEAL-CHIXRISOTTO-3"),
                OrderItem("Yummy Bites BebeRoll Cheese", 2, 29000, "YB-ROLL-CHEESE")
            )
        ),
        // Order 4: Siap Kirim (Menunggu Pick-up Kurir)
        Order(
            orderSn = "2410269ABC04",
            customerName = "Budi Santoso (Gresik)",
            courier = "JNE Reguler",
            trackingNumber = "JNE9182740192",
            rackLocation = "RAK-A3",
            status = OrderStatus.SIAP_KIRIM,
            marketplaceStatus = "PROCESSED",
            orderDate = LocalDateTime.now().minusHours(18),
            slaDeadline = LocalDateTime.now().plusHours(6),
            items = listOf(
                OrderItem("Jasmine Bangkok 5 Kg", 1, 140000, "BJAS-BANGKOK-5KG"),
                OrderItem("Yummy Bites Crunchies Chocolate Malt", 3, 18500, "YB-CRUNCH-CHOCOMALT")
            )
        ),
        // Order 5: Sudah Dikirim
        Order(
            orderSn = "2410269ABC05",
            customerName = "Hendra Wijaya (Jakarta Barat)",
            courier = "SPX Standard",
            trackingNumber = "SPXID918204918",
            rackLocation = "RAK-D1",
            status = OrderStatus.DIKIRIM,
            marketplaceStatus = "SHIPPED",
            orderDate = LocalDateTime.now().minusDays(1),
            slaDeadline = LocalDateTime.now().minusHours(2),
            items = listOf(
                OrderItem("Hanaro 5 Kg", 1, 165000, "BJ-HANARO-5KG")
            )
        ),
        // Order 6: PERINGATAN SLA GUDANG (> 24 Jam Belum Dikirim)
        Order(
            orderSn = "2410258ZZZ06",
            customerName = "Ratna Sari (Bandung)",
            courier = "J&T Express",
            trackingNumber = "JT0192847291",
            rackLocation = "RAK-B1",
            status = OrderStatus.DITERIMA,
            marketplaceStatus = "READY_TO_SHIP",
            orderDate = LocalDateTime.now().minusHours(29),
            slaDeadline = LocalDateTime.now().minusHours(5),
            items = listOf(
                OrderItem("Hitam Organik 2 Kg", 2, 78000, "BO-HITAM-2KG")
            )
        ),
        // Order 7: PROTEKSI BATAL (Buyer Cancelled di Shopee)
        Order(
            orderSn = "2410267CAN07",
            customerName = "Eko Prasetyo (Semarang)",
            courier = "SPX Standard",
            trackingNumber = "SPXID827104920",
            rackLocation = "RAK-A2",
            status = OrderStatus.BELUM_DIPROSES,
            marketplaceStatus = "CANCELLED",
            orderDate = LocalDateTime.now().minusHours(6),
            slaDeadline = LocalDateTime.now().plusHours(18),
            items = listOf(
                OrderItem("Yummy Bites Meal Salmon, Egg & Spinach (Step 3)", 4, 36000, "YB-MEAL-SALMONEGG-3")
            )
        ),
        // Order 8: KASUS SELISIH REKONSILIASI (Shopee COMPLETED, tapi Gudang belum set Dikirim)
        Order(
            orderSn = "2410245SEL08",
            customerName = "Anita Putri (Tangerang)",
            courier = "SiCepat Ekspres",
            trackingNumber = "004829104928",
            rackLocation = "RAK-C2",
            status = OrderStatus.DIKEMAS,
            marketplaceStatus = "COMPLETED",
            orderDate = LocalDateTime.now().minusDays(3),
            slaDeadline = LocalDateTime.now().minusDays(2),
            items = listOf(
                OrderItem("Yummy Bites Meal Potato & Cheese (Step 1)", 2, 32000, "YB-MEAL-POTCHEESE-1"),
                OrderItem("Yummy Bites Crunchies Chocolate Malt", 2, 18500, "YB-CRUNCH-CHOCOMALT")
            )
        )
    )


    val returns = mutableListOf(
        OrderReturn(
            id = "RET-01",
            orderSn = "2410245SEL08",
            shopeeReturnSn = "241026RET001",
            reason = "Kemasan penyok bocor saat dalam perjalanan ekspedisi kurir",
            jenis = ReturnType.REFUND,
            refundAmount = 101000,
            status = ReturnStatus.MENUNGGU_BARANG,
            physicalNote = "Paket sedang dalam perjalanan ekspedisi retur ke gudang",
            verifiedBy = null,
            verifiedAt = null
        ),
        OrderReturn(
            id = "RET-02",
            orderSn = "2410269ABC05",
            shopeeReturnSn = "241026RET002",
            reason = "Pembeli mengajukan tukar karena salah varian kemasan",
            jenis = ReturnType.TUKAR,
            refundAmount = 165000,
            status = ReturnStatus.DITERIMA_BAIK,
            physicalNote = "Barang sudah sampai gudang, segel utuh, lolos QC untuk restock.",
            verifiedBy = "Budi Gudang Demo",
            verifiedAt = "Hari ini, 11:20"
        )
    )

    val logs = mutableListOf(
        WarehouseLog(
            orderSn = "2410269ABC02",
            adminName = "Budi Gudang Demo",
            fromStatus = "Belum Diproses",
            toStatus = "Diterima",
            ipAddress = "192.168.1.15",
            time = LocalDateTime.now().minusHours(5)
        ),
        WarehouseLog(
            orderSn = "2410269ABC03",
            adminName = "Budi Gudang Demo",
            fromStatus = "Diterima",
            toStatus = "Dikemas",
            ipAddress = "192.168.1.15",
            time = LocalDateTime.now().minusHours(3)
        ),
        WarehouseLog(
            orderSn = "2410269ABC04",
            adminName = "Budi Gudang Demo",
            fromStatus = "Dikemas",
            toStatus = "Siap Kirim",
            ipAddress = "192.168.1.15",
            time = LocalDateTime.now().minusHours(1)
        ),
        WarehouseLog(
            orderSn = "2410269ABC05",
            adminName = "Budi Gudang Demo",
            fromStatus = "Siap Kirim",
            toStatus = "Dikirim",
            ipAddress = "192.168.1.15",
            time = LocalDateTime.now().minusHours(18)
        )
    )

    val syncLogs = mutableListOf(
        SyncLogRecord(
            id = "SYNC-01",
            time = "Hari ini, 09:15:20",
            type = "SyncShopeeOrdersJob",
            result = "SUCCESS",
            recordsCount = 8,
            message = "Sinkronisasi pesanan Shopee Open API berhasil.",
            rawPayload = """{"code":0,"message":"success","response":{"order_list":[{"order_sn":"2410269ABC01","order_status":"READY_TO_SHIP"},{"order_sn":"2410267CAN07","order_status":"CANCELLED"}]}}""",
            jobName = "Sinkron Pesanan",
            newCount = 3,
            updatedCount = 2,
            durationMs = 1420,
            isFailed = false
        ),
        SyncLogRecord(
            id = "SYNC-02",
            time = "Hari ini, 09:15:24",
            type = "SyncShopeeLogisticsJob",
            result = "FAILED",
            recordsCount = 0,
            message = "Gagal terhubung ke server Shopee: Connection Timeout (504)",
            rawPayload = """{"code":504,"message":"Gateway Timeout","response":null}""",
            jobName = "Sinkron Logistik",
            newCount = 0,
            updatedCount = 0,
            durationMs = 3000,
            isFailed = true
        ),
        SyncLogRecord(
            id = "SYNC-03",
            time = "Hari ini, 09:15:28",
            type = "SyncShopeeReturnsJob",
            result = "SUCCESS",
            recordsCount = 2,
            message = "Sinkronisasi data pengajuan retur pembeli Shopee tercatat.",
            rawPayload = """{"code":0,"message":"success","response":{"return_list":[{"return_sn":"241026RET001","status":"REQUESTED","refund_amount":101000}]}}""",
            jobName = "Sinkron Retur",
            newCount = 1,
            updatedCount = 1,
            durationMs = 980,
            isFailed = false
        )
    )

    val reconciliation = mutableListOf(
        ReconciliationRecord(
            orderSn = "2410269ABC01",
            orderValue = 133000,
            cashBalance = 133000,
            difference = 0,
            isMatch = true,
            matchStatus = ReconciliationStatus.BELUM_DICEK,
            marketplaceStatus = "READY_TO_SHIP",
            warehouseStatus = OrderStatus.BELUM_DIPROSES,
            investigationNote = "",
            diagnosis = "Pesanan masih dalam proses aktif pergudangan & Shopee.",
            period = "Oktober 2026"
        ),
        ReconciliationRecord(
            orderSn = "2410269ABC05",
            orderValue = 165000,
            cashBalance = 165000,
            difference = 0,
            isMatch = true,
            matchStatus = ReconciliationStatus.SESUAI,
            marketplaceStatus = "SHIPPED",
            warehouseStatus = OrderStatus.DIKIRIM,
            investigationNote = "Data fisik gudang dan status resi Shopee telah sinkron sempurna.",
            diagnosis = "Status gudang (Dikirim) selaras dengan status Shopee (SHIPPED).",
            period = "Oktober 2026"
        ),
        ReconciliationRecord(
            orderSn = "2410267CAN07",
            orderValue = 144000,
            cashBalance = 144000,
            difference = 0,
            isMatch = true,
            matchStatus = ReconciliationStatus.SESUAI,
            marketplaceStatus = "CANCELLED",
            warehouseStatus = OrderStatus.BELUM_DIPROSES,
            investigationNote = "Pesanan berhasil dibendung di gudang sebelum dikemas.",
            diagnosis = "Shopee CANCELLED & Gudang tidak mengirim paket. Aman.",
            period = "Oktober 2026"
        ),
        ReconciliationRecord(
            orderSn = "2410245SEL08",
            orderValue = 101000,
            cashBalance = 0,
            difference = 101000,
            isMatch = false,
            matchStatus = ReconciliationStatus.SELISIH,
            marketplaceStatus = "COMPLETED",
            warehouseStatus = OrderStatus.DIKEMAS,
            investigationNote = "Perlu verifikasi fisik ke tim ekspedisi apakah paket sudah diserahkan.",
            diagnosis = "Shopee menyatakan pesanan COMPLETED, namun status fisik gudang masih tercatat DIKEMAS (belum diserahkan ke kurir).",
            period = "Oktober 2026"
        )
    )

    val salesSummary = SalesSummary(
        revenueThisMonth = 158_400_000,
        revenueLastMonth = 134_200_000,
        orderCount = 428,
        slaSuccessPercent = 98,
        pendingBalance = 101_000,
        weeklyTrend = listOf(14_200_000, 18_100_000, 21_800_000, 24_300_000, 22_700_000, 29_200_000, 28_100_000),
        activeOrderCount = 8,
        reconciliationPercent = 92,
        monthlyTrend = listOf(115_000_000, 122_000_000, 134_200_000, 141_000_000, 149_000_000, 158_400_000)
    )
}
