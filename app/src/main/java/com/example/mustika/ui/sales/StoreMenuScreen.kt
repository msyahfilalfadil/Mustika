package com.example.mustika.ui.sales

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.mustika.data.*
import com.example.mustika.ui.components.OrderCard
import com.example.mustika.ui.components.StatusChip
import com.example.mustika.ui.components.formatRupiah
import com.example.mustika.ui.components.rememberNow
import kotlinx.coroutines.launch
import java.time.format.DateTimeFormatter

private enum class StoreMenuTab(val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector) {
    MENU("Belanja", Icons.Default.Storefront),
    KERANJANG("Keranjang", Icons.Default.ShoppingCart),
    PESANAN("Pesanan", Icons.Default.ReceiptLong),
    AKUN("Akun", Icons.Default.Person)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StoreMenuScreen(onLogout: () -> Unit) {
    val currentUser = Session.currentUser
    var tab by remember { mutableStateOf(StoreMenuTab.MENU) }

    // Account Sub-Screens: "main", "profile", "addresses", "wishlist", "notifications", "password"
    var accountSubScreen by remember { mutableStateOf("main") }

    // Search & History State
    var searchQuery by remember { mutableStateOf("") }
    var selectedSortChip by remember { mutableStateOf("Semua") }

    // Dialog / Detail States
    var selectedProductForDetail by remember { mutableStateOf<Product?>(null) }
    var showCheckoutDialog by remember { mutableStateOf(false) }
    var selectedOrderForDetail by remember { mutableStateOf<Order?>(null) }
    var showReturnDialogForOrder by remember { mutableStateOf<Order?>(null) }
    var showSuccessOrderDialog by remember { mutableStateOf<Order?>(null) }
    var showAddressSelectorDialog by remember { mutableStateOf(false) }

    // Checkout Form State
    var checkoutAddress by remember { mutableStateOf("") }
    var checkoutPhone by remember { mutableStateOf(currentUser?.phone ?: "081234567890") }
    var checkoutRecipient by remember { mutableStateOf(currentUser?.name ?: "Andi Pembeli") }
    var checkoutCity by remember { mutableStateOf("Jakarta") }
    var selectedCourier by remember { mutableStateOf("SPX Standard") }
    var selectedPayment by remember { mutableStateOf("COD (Bayar di Tempat)") }
    var checkoutError by remember { mutableStateOf<String?>(null) }

    // Order List Filter Tab ("Semua", "Diproses", "Dikemas", "Dikirim", "Selesai", "Dibatalkan")
    var orderFilterTab by remember { mutableStateOf("Semua") }

    val products = OrderRepository.products
    val orders = OrderRepository.orders
    val cartItems = CartManager.items
    val addresses = OrderRepository.userAddresses
    val wishlistIds = OrderRepository.wishlistProductIds
    val searchHistory = OrderRepository.searchHistory
    val notifications = OrderRepository.buyerNotifications
    val unreadNotifCount = notifications.count { !it.isRead }

    // Set default checkout address to primary address if available
    LaunchedEffect(addresses) {
        val primary = addresses.firstOrNull { it.isPrimary } ?: addresses.firstOrNull()
        if (primary != null) {
            checkoutAddress = "${primary.address}, ${primary.city} (${primary.postalCode})"
            checkoutRecipient = primary.recipientName
            checkoutPhone = primary.phone
            checkoutCity = primary.city
        }
    }

    val now = rememberNow()
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    // Available products for buyer
    val availableProducts = products.filter { it.isActive && it.stock > 0 }
    val filteredProducts = availableProducts.filter { prod ->
        val matchesSearch = searchQuery.isBlank() || prod.name.contains(searchQuery, true) || prod.category.contains(searchQuery, true)
        val matchesCategory = when (selectedSortChip) {
            "Step 1" -> prod.category.equals("Step 1", true)
            "Step 2" -> prod.category.equals("Step 2", true)
            "Step 3" -> prod.category.equals("Step 3", true)
            else -> true
        }
        matchesSearch && matchesCategory
    }.let { list ->
        when (selectedSortChip) {
            "Terbaru" -> list.sortedByDescending { it.id }
            "Terlaris" -> list.sortedByDescending { it.soldCount }
            "Harga Terendah" -> list.sortedBy { it.price }
            "Harga Tertinggi" -> list.sortedByDescending { it.price }
            else -> list
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = when {
                            tab == StoreMenuTab.AKUN && accountSubScreen == "profile" -> "Ubah Profil"
                            tab == StoreMenuTab.AKUN && accountSubScreen == "addresses" -> "Buku Alamat"
                            tab == StoreMenuTab.AKUN && accountSubScreen == "wishlist" -> "Produk Favorit"
                            tab == StoreMenuTab.AKUN && accountSubScreen == "notifications" -> "Notifikasi Pembeli"
                            tab == StoreMenuTab.AKUN && accountSubScreen == "password" -> "Ganti Password"
                            else -> "MMA Ops Marketplace"
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = Color.White
                    )
                },
                navigationIcon = {
                    if (tab == StoreMenuTab.AKUN && accountSubScreen != "main") {
                        IconButton(onClick = { accountSubScreen = "main" }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = Color.White)
                        }
                    }
                },
                actions = {
                    if (tab != StoreMenuTab.KERANJANG) {
                        IconButton(onClick = { tab = StoreMenuTab.KERANJANG }) {
                            Box(contentAlignment = Alignment.TopEnd) {
                                Icon(Icons.Default.ShoppingCart, contentDescription = "Keranjang", tint = Color.White)
                                val totalCartQty = cartItems.sumOf { it.qty }
                                if (totalCartQty > 0) {
                                    Surface(color = Color(0xFFDC2626), shape = CircleShape, modifier = Modifier.size(16.dp)) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text("$totalCartQty", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                        }
                                    }
                                }
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF0F2C59))
            )
        },
        bottomBar = {
            NavigationBar(containerColor = Color.White) {
                StoreMenuTab.entries.forEach { tabItem ->
                    val badgeCount = when (tabItem) {
                        StoreMenuTab.KERANJANG -> cartItems.sumOf { it.qty }
                        StoreMenuTab.AKUN -> unreadNotifCount
                        else -> 0
                    }
                    NavigationBarItem(
                        selected = tab == tabItem,
                        onClick = {
                            tab = tabItem
                            if (tabItem == StoreMenuTab.AKUN) accountSubScreen = "main"
                        },
                        icon = {
                            Box(contentAlignment = Alignment.TopEnd) {
                                Icon(tabItem.icon, contentDescription = tabItem.label, modifier = Modifier.size(22.dp))
                                if (badgeCount > 0) {
                                    Surface(color = Color(0xFFDC2626), shape = CircleShape, modifier = Modifier.size(14.dp)) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text("$badgeCount", fontSize = 8.sp, color = Color.White, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        },
                        label = { Text(tabItem.label, fontSize = 10.sp, fontWeight = if (tab == tabItem) FontWeight.Bold else FontWeight.Normal) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Color(0xFF0F2C59),
                            selectedTextColor = Color(0xFF0F2C59),
                            unselectedIconColor = Color(0xFF9CA3AF),
                            unselectedTextColor = Color(0xFF9CA3AF),
                            indicatorColor = Color(0xFFE8F4FD)
                        )
                    )
                }
            }
        }
    ) { inner ->
        Box(Modifier.fillMaxSize().padding(inner).background(Color(0xFFF8FAFC))) {
            when (tab) {
                StoreMenuTab.MENU -> {
                    Column(Modifier.fillMaxSize()) {
                        // Search bar & History & Chips
                        Column(
                            modifier = Modifier.background(Color.White).padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    placeholder = { Text("Cari produk MPASI, Yummy Bites...") },
                                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Color(0xFF0F2C59)) },
                                    trailingIcon = {
                                        if (searchQuery.isNotBlank()) {
                                            IconButton(onClick = { searchQuery = "" }) {
                                                Icon(Icons.Default.Clear, contentDescription = null, tint = Color.Gray)
                                            }
                                        }
                                    },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Color(0xFF0F2C59))
                                )
                            }

                            // Search History dropdown chips if empty
                            if (searchQuery.isBlank() && searchHistory.isNotEmpty()) {
                                Column(modifier = Modifier.fillMaxWidth().background(Color(0xFFF1F5F9), RoundedCornerShape(8.dp)).padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("Riwayat Pencarian", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
                                        TextButton(onClick = { OrderRepository.clearSearchHistory() }, contentPadding = PaddingValues(0.dp)) {
                                            Text("Hapus Riwayat", fontSize = 11.sp, color = Color(0xFFDC2626))
                                        }
                                    }
                                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        searchHistory.forEach { term ->
                                            AssistChip(
                                                onClick = { searchQuery = term },
                                                label = { Text(term, fontSize = 11.sp) },
                                                leadingIcon = { Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(14.dp)) }
                                            )
                                        }
                                    }
                                }
                            }

                            // Sort / Filter chips
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf("Semua", "Terbaru", "Terlaris", "Harga Terendah", "Harga Tertinggi", "Step 1", "Step 2", "Step 3").forEach { sortOption ->
                                    FilterChip(
                                        selected = selectedSortChip == sortOption,
                                        onClick = { selectedSortChip = sortOption },
                                        label = { Text(sortOption, fontSize = 11.sp) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = Color(0xFF0F2C59),
                                            selectedLabelColor = Color.White
                                        )
                                    )
                                }
                            }
                        }

                        // Product Grid
                        if (filteredProducts.isEmpty()) {
                            Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Default.SearchOff, contentDescription = null, modifier = Modifier.size(48.dp), tint = Color.Gray)
                                    Text("Produk tidak ditemukan", color = Color.Gray, fontWeight = FontWeight.Bold)
                                    Button(onClick = { searchQuery = ""; selectedSortChip = "Semua" }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F2C59))) {
                                        Text("Reset Filter", color = Color.White)
                                    }
                                }
                            }
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(2),
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(filteredProducts, key = { it.id }) { product ->
                                    val isFav = wishlistIds.contains(product.id)
                                    BuyerProductCard(
                                        product = product,
                                        isWishlisted = isFav,
                                        onClick = {
                                            if (searchQuery.isNotBlank()) OrderRepository.addSearchQuery(searchQuery)
                                            selectedProductForDetail = product
                                        },
                                        onToggleWishlist = { OrderRepository.toggleWishlist(product.id) },
                                        onAddToCart = {
                                            CartManager.add(product)
                                            scope.launch { snackbarHostState.showSnackbar("Ditambahkan ke keranjang") }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
                StoreMenuTab.KERANJANG -> {
                    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Keranjang Belanja", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color(0xFF0F2C59))
                            if (cartItems.isNotEmpty()) {
                                val allChecked = cartItems.all { it.isSelected }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Checkbox(
                                        checked = allChecked,
                                        onCheckedChange = { checked ->
                                            cartItems.indices.forEach { i -> cartItems[i] = cartItems[i].copy(isSelected = checked) }
                                        },
                                        colors = CheckboxDefaults.colors(checkedColor = Color(0xFF0F2C59))
                                    )
                                    Text("Pilih Semua", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }

                        Spacer(Modifier.height(8.dp))

                        if (cartItems.isEmpty()) {
                            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Icon(Icons.Default.ShoppingCart, contentDescription = null, modifier = Modifier.size(64.dp), tint = Color.Gray)
                                    Text("Keranjang masih kosong", color = Color.Gray, fontWeight = FontWeight.Bold)
                                    Button(
                                        onClick = { tab = StoreMenuTab.MENU },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F2C59)),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text("Mulai Belanja", color = Color.White)
                                    }
                                }
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                contentPadding = PaddingValues(bottom = 24.dp)
                            ) {
                                items(cartItems, key = { it.product.id }) { item ->
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = CardDefaults.cardColors(containerColor = Color.White),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp).fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Checkbox(
                                                checked = item.isSelected,
                                                onCheckedChange = { checked ->
                                                    val idx = cartItems.indexOf(item)
                                                    if (idx >= 0) cartItems[idx] = item.copy(isSelected = checked)
                                                },
                                                colors = CheckboxDefaults.colors(checkedColor = Color(0xFF0F2C59))
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(item.product.name, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text(formatRupiah(item.product.price.toLong()), style = MaterialTheme.typography.bodySmall, color = Color(0xFFEE4D2D), fontWeight = FontWeight.Bold)
                                                Text("Stok: ${item.product.stock}", fontSize = 10.sp, color = Color.Gray)
                                            }
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                IconButton(
                                                    onClick = {
                                                        val idx = cartItems.indexOf(item)
                                                        if (idx >= 0) {
                                                            if (item.qty > 1) cartItems[idx] = item.copy(qty = item.qty - 1)
                                                            else CartManager.remove(item.product)
                                                        }
                                                    },
                                                    modifier = Modifier.size(28.dp)
                                                ) { Text("-", fontWeight = FontWeight.Bold, fontSize = 16.sp) }
                                                Text(item.qty.toString(), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                                IconButton(
                                                    onClick = {
                                                        val idx = cartItems.indexOf(item)
                                                        if (idx >= 0 && item.qty < item.product.stock) {
                                                            cartItems[idx] = item.copy(qty = item.qty + 1)
                                                        }
                                                    },
                                                    modifier = Modifier.size(28.dp)
                                                ) { Text("+", fontWeight = FontWeight.Bold, fontSize = 16.sp) }
                                            }
                                            IconButton(
                                                onClick = { CartManager.remove(item.product) },
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(Icons.Default.Delete, contentDescription = null, tint = Color(0xFFDC2626), modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(Modifier.height(12.dp))

                            val checkedCount = cartItems.count { it.isSelected }
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = Color.White),
                                shape = RoundedCornerShape(16.dp),
                                elevation = CardDefaults.cardElevation(2.dp)
                            ) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Subtotal ($checkedCount produk dipilih):", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        Text(formatRupiah(CartManager.totalAmount.toLong()), fontWeight = FontWeight.Bold, color = Color(0xFFEE4D2D), fontSize = 16.sp)
                                    }
                                    Button(
                                        onClick = { showCheckoutDialog = true },
                                        enabled = checkedCount > 0,
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F2C59)),
                                        shape = RoundedCornerShape(50)
                                    ) {
                                        Text("Checkout ($checkedCount)", color = Color.White, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
                StoreMenuTab.PESANAN -> {
                    Column(Modifier.fillMaxSize()) {
                        ScrollableTabRow(
                            selectedTabIndex = listOf("Semua", "Diproses", "Dikemas", "Dikirim", "Selesai", "Dibatalkan").indexOf(orderFilterTab),
                            edgePadding = 16.dp,
                            containerColor = Color.White,
                            contentColor = Color(0xFF0F2C59)
                        ) {
                            listOf("Semua", "Diproses", "Dikemas", "Dikirim", "Selesai", "Dibatalkan").forEach { filterLabel ->
                                Tab(
                                    selected = orderFilterTab == filterLabel,
                                    onClick = { orderFilterTab = filterLabel },
                                    text = { Text(filterLabel, fontSize = 12.sp, fontWeight = if (orderFilterTab == filterLabel) FontWeight.Bold else FontWeight.Normal) }
                                )
                            }
                        }

                        val filteredOrders = orders.filter { order ->
                            when (orderFilterTab) {
                                "Diproses" -> order.status in listOf(OrderStatus.BELUM_DIPROSES, OrderStatus.PERLU_VALIDASI, OrderStatus.DITERIMA)
                                "Dikemas" -> order.status in listOf(OrderStatus.DIKEMAS, OrderStatus.SIAP_DIKEMAS, OrderStatus.SEDANG_DIKEMAS, OrderStatus.SIAP_KIRIM)
                                "Dikirim" -> order.status == OrderStatus.SIAP_KIRIM
                                "Selesai" -> order.status == OrderStatus.DIKIRIM
                                "Dibatalkan" -> order.status in listOf(OrderStatus.DIBATALKAN, OrderStatus.BERMASALAH) || order.isCancelled
                                else -> true
                            }
                        }

                        if (filteredOrders.isEmpty()) {
                            Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                                Text("Tidak ada pesanan dengan status '$orderFilterTab'.", color = Color.Gray, fontSize = 13.sp)
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(filteredOrders, key = { it.orderSn }) { order ->
                                    OrderCard(
                                        order = order,
                                        now = now,
                                        onClick = { selectedOrderForDetail = order }
                                    )
                                }
                            }
                        }
                    }
                }
                StoreMenuTab.AKUN -> {
                    when (accountSubScreen) {
                        "profile" -> UserProfileEditScreen()
                        "addresses" -> AddressBookScreen(onBack = { accountSubScreen = "main" })
                        "wishlist" -> WishlistScreen(
                            onBack = { accountSubScreen = "main" },
                            onProductClick = { p -> selectedProductForDetail = p }
                        )
                        "notifications" -> BuyerNotificationScreen(onBack = { accountSubScreen = "main" }, onOpenOrder = { sn ->
                            val ord = orders.firstOrNull { it.orderSn == sn }
                            if (ord != null) selectedOrderForDetail = ord
                        })
                        "password" -> ChangePasswordBuyerScreen(onBack = { accountSubScreen = "main" })
                        else -> BuyerAccountMainScreen(
                            onNavigate = { screen -> accountSubScreen = screen },
                            onNavigateOrders = { tab = StoreMenuTab.PESANAN },
                            onLogout = onLogout
                        )
                    }
                }
            }

            // Product Detail Dialog
            selectedProductForDetail?.let { product ->
                ProductDetailDialog(
                    product = product,
                    isWishlisted = wishlistIds.contains(product.id),
                    onDismiss = { selectedProductForDetail = null },
                    onToggleWishlist = { OrderRepository.toggleWishlist(product.id) },
                    onAddToCart = { qty ->
                        repeat(qty) { CartManager.add(product) }
                        selectedProductForDetail = null
                        scope.launch { snackbarHostState.showSnackbar("Ditambahkan ke keranjang") }
                    },
                    onBuyNow = { qty ->
                        CartManager.clear()
                        repeat(qty) { CartManager.add(product) }
                        selectedProductForDetail = null
                        showCheckoutDialog = true
                    }
                )
            }

            // Checkout Dialog
            if (showCheckoutDialog) {
                val checkedCartItems = cartItems.filter { it.isSelected }
                AlertDialog(
                    onDismissRequest = { showCheckoutDialog = false },
                    title = { Text("Checkout Pesanan Pembeli", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
                    text = {
                        Column(
                            modifier = Modifier.verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (checkoutError != null) {
                                Surface(color = Color(0xFFFEE2E2), shape = RoundedCornerShape(8.dp)) {
                                    Text(checkoutError.orEmpty(), color = Color(0xFF991B1B), fontSize = 11.sp, modifier = Modifier.padding(8.dp))
                                }
                            }

                            OutlinedTextField(
                                value = checkoutRecipient,
                                onValueChange = { checkoutRecipient = it },
                                label = { Text("Nama Penerima") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = checkoutPhone,
                                onValueChange = { checkoutPhone = it },
                                label = { Text("Nomor Telepon (10-13 digit)") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = checkoutAddress,
                                onValueChange = { checkoutAddress = it },
                                label = { Text("Alamat Pengiriman Lengkap") },
                                modifier = Modifier.fillMaxWidth(),
                                maxLines = 3
                            )

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Gunakan Alamat Tersimpan", fontSize = 12.sp, color = Color.Gray)
                                TextButton(onClick = { showAddressSelectorDialog = true }) {
                                    Text("Pilih Buku Alamat", fontSize = 12.sp, color = Color(0xFF0F2C59))
                                }
                            }

                            Text("Pilih Kurir Pengiriman:", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(
                                    Triple("SPX Standard", 12000, "Estimasi 1-2 hari"),
                                    Triple("JNE Reguler", 15000, "Estimasi 2-3 hari"),
                                    Triple("J&T Express", 14000, "Estimasi 2-3 hari"),
                                    Triple("SiCepat", 16000, "Estimasi 1-2 hari")
                                ).forEach { (courier, cost, estimasi) ->
                                    val isSelected = selectedCourier == courier
                                    Surface(
                                        onClick = { selectedCourier = courier },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isSelected) Color(0xFFF0F6FF) else Color(0xFFF8FAFC),
                                        border = if (isSelected) BorderStroke(1.5.dp, Color(0xFF0F2C59)) else BorderStroke(1.dp, Color(0xFFE2EAF2)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(10.dp).fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                                                RadioButton(selected = isSelected, onClick = { selectedCourier = courier })
                                                Column {
                                                    Text(courier, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFF0F2C59))
                                                    Text(estimasi, fontSize = 10.sp, color = Color.Gray)
                                                }
                                            }
                                            Text(formatRupiah(cost.toLong()), fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFFEE4D2D))
                                        }
                                    }
                                }
                            }

                            Spacer(Modifier.height(4.dp))
                            Text("Metode Pembayaran:", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(
                                    "COD (Bayar di Tempat)" to "Bayar tunai saat kurir tiba",
                                    "Transfer Bank" to "BCA / Mandiri / BNI",
                                    "E-Wallet" to "ShopeePay / GoPay / OVO"
                                ).forEach { (method, desc) ->
                                    val isSelected = selectedPayment == method
                                    Surface(
                                        onClick = { selectedPayment = method },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isSelected) Color(0xFFF0F6FF) else Color(0xFFF8FAFC),
                                        border = if (isSelected) BorderStroke(1.5.dp, Color(0xFF0F2C59)) else BorderStroke(1.dp, Color(0xFFE2EAF2)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(10.dp).fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                                                RadioButton(selected = isSelected, onClick = { selectedPayment = method })
                                                Column {
                                                    Text(method, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFF0F2C59))
                                                    Text(desc, fontSize = 10.sp, color = Color.Gray)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            Text("Pembayaran simulasi, tidak ada transaksi nyata", fontSize = 10.sp, color = Color.Gray, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic)

                            HorizontalDivider()

                            val subtotal = CartManager.totalAmount
                            val ongkir = when (selectedCourier) {
                                "JNE Reguler" -> 15000
                                "J&T Express" -> 14000
                                "SiCepat" -> 16000
                                else -> 12000
                            }
                            val grandTotal = subtotal + ongkir

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Subtotal Produk:", fontSize = 12.sp)
                                    Text(formatRupiah(subtotal.toLong()), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Biaya Pengiriman:", fontSize = 12.sp)
                                    Text(formatRupiah(ongkir.toLong()), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Total Pembayaran:", fontWeight = FontWeight.Bold, color = Color(0xFF0F2C59))
                                    Text(formatRupiah(grandTotal.toLong()), fontWeight = FontWeight.Bold, color = Color(0xFFEE4D2D), fontSize = 15.sp)
                                }
                            }
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                val cleanPhone = checkoutPhone.trim()
                                if (checkoutRecipient.isBlank() || checkoutAddress.isBlank()) {
                                    checkoutError = "Nama penerima dan alamat lengkap wajib diisi!"
                                    return@Button
                                }
                                if (!cleanPhone.matches(Regex("^[0-9]{10,13}$"))) {
                                    checkoutError = "Nomor telepon harus berupa angka antara 10 sampai 13 digit!"
                                    return@Button
                                }

                                val insufficientItem = checkedCartItems.firstOrNull { it.qty > it.product.stock }
                                if (insufficientItem != null) {
                                    checkoutError = "Stok ${insufficientItem.product.name} tidak mencukupi (Tersisa ${insufficientItem.product.stock}). Silakan sesuaikan jumlah!"
                                    return@Button
                                }

                                val items = checkedCartItems.map { OrderItem(it.product.name, it.qty, it.product.price, it.product.sku) }
                                val newOrder = OrderRepository.createBuyerOrder(
                                    customerName = checkoutRecipient,
                                    phone = cleanPhone,
                                    address = checkoutAddress,
                                    city = checkoutCity,
                                    courier = selectedCourier,
                                    paymentMethod = selectedPayment,
                                    items = items
                                )

                                cartItems.removeIf { it.isSelected }
                                showCheckoutDialog = false
                                checkoutError = null
                                showSuccessOrderDialog = newOrder
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F2C59)),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Buat Pesanan Sekarang", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showCheckoutDialog = false }) { Text("Batal") }
                    }
                )
            }

            // Order Success Dialog
            showSuccessOrderDialog?.let { order ->
                AlertDialog(
                    onDismissRequest = { showSuccessOrderDialog = null },
                    title = {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF16A34A), modifier = Modifier.size(48.dp))
                            Spacer(Modifier.height(8.dp))
                            Text("Pesanan Berhasil Dibuat!", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color(0xFF0F2C59))
                        }
                    },
                    text = {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Nomor Pesanan:", fontSize = 12.sp, color = Color.Gray)
                            Text("#${order.orderSn}", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color(0xFF0B4F8A))
                            Text("Status: Belum Diproses (Diteruskan ke Gudang)", fontSize = 11.sp, color = Color(0xFF16A34A), fontWeight = FontWeight.SemiBold)
                            Text("Total: ${formatRupiah(order.total)}", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                showSuccessOrderDialog = null
                                tab = StoreMenuTab.PESANAN
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F2C59)),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Lihat Pesanan Saya", color = Color.White)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = {
                            showSuccessOrderDialog = null
                            tab = StoreMenuTab.MENU
                        }) {
                            Text("Lanjut Belanja")
                        }
                    }
                )
            }

            // Order Detail Dialog for Buyer
            selectedOrderForDetail?.let { order ->
                AlertDialog(
                    onDismissRequest = { selectedOrderForDetail = null },
                    title = { Text("Detail Pesanan #${order.orderSn}", fontWeight = FontWeight.Bold, fontSize = 15.sp) },
                    text = {
                        Column(
                            modifier = Modifier.verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Status Gudang:", fontSize = 12.sp, color = Color.Gray)
                                StatusChip(order.status)
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Kurir:", fontSize = 12.sp, color = Color.Gray)
                                Text(order.courier, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("No. Resi:", fontSize = 12.sp, color = Color.Gray)
                                Text(order.trackingNumber, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0B4F8A))
                            }

                            HorizontalDivider()

                            Text("Produk Dibeli:", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            order.items.forEach { item ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${item.productName} (x${item.qty})", fontSize = 12.sp, modifier = Modifier.weight(1f))
                                    Text(formatRupiah(item.price.toLong() * item.qty), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            HorizontalDivider()

                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Total Tagihan:", fontWeight = FontWeight.Bold)
                                Text(formatRupiah(order.total.toLong()), fontWeight = FontWeight.Bold, color = Color(0xFFEE4D2D), fontSize = 15.sp)
                            }

                            Spacer(Modifier.height(8.dp))
                            if (order.status == OrderStatus.BELUM_DIPROSES || order.status == OrderStatus.PERLU_VALIDASI) {
                                Button(
                                    onClick = {
                                        OrderRepository.cancelBuyerOrder(order.orderSn)
                                        selectedOrderForDetail = null
                                        scope.launch { snackbarHostState.showSnackbar("Pesanan dibatalkan & stok dikembalikan") }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text("Batalkan Pesanan", color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            }
                            if (order.status == OrderStatus.DIKIRIM) {
                                Button(
                                    onClick = {
                                        showReturnDialogForOrder = order
                                        selectedOrderForDetail = null
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD97706)),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text("Ajukan Retur / Komplain", color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { selectedOrderForDetail = null }) { Text("Tutup") }
                    }
                )
            }

            // Return Request Dialog
            showReturnDialogForOrder?.let { order ->
                var reasonText by remember { mutableStateOf("") }
                var returnType by remember { mutableStateOf(ReturnType.REFUND) }

                AlertDialog(
                    onDismissRequest = { showReturnDialogForOrder = null },
                    title = { Text("Ajukan Retur Pesanan #${order.orderSn}", fontWeight = FontWeight.Bold) },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Pilih Jenis Retur:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ReturnType.entries.forEach { t ->
                                    FilterChip(
                                        selected = returnType == t,
                                        onClick = { returnType = t },
                                        label = { Text(t.label, fontSize = 11.sp) }
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = reasonText,
                                onValueChange = { reasonText = it },
                                label = { Text("Alasan Retur / Kendala") },
                                modifier = Modifier.fillMaxWidth(),
                                maxLines = 3
                            )
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                if (reasonText.isNotBlank()) {
                                    OrderRepository.submitBuyerReturn(order.orderSn, reasonText, returnType)
                                    showReturnDialogForOrder = null
                                    scope.launch { snackbarHostState.showSnackbar("Pengajuan retur berhasil dikirim") }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F2C59)),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("Kirim Pengajuan", color = Color.White)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showReturnDialogForOrder = null }) { Text("Batal") }
                    }
                )
            }

            // Address Selector Dialog
            if (showAddressSelectorDialog) {
                AlertDialog(
                    onDismissRequest = { showAddressSelectorDialog = false },
                    title = { Text("Pilih Alamat Pengiriman", fontWeight = FontWeight.Bold) },
                    text = {
                        Column(
                            modifier = Modifier.heightIn(max = 400.dp).verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            addresses.forEach { addr ->
                                Card(
                                    modifier = Modifier.fillMaxWidth().clickable {
                                        checkoutAddress = "${addr.address}, ${addr.city} (${addr.postalCode})"
                                        checkoutRecipient = addr.recipientName
                                        checkoutPhone = addr.phone
                                        checkoutCity = addr.city
                                        showAddressSelectorDialog = false
                                    },
                                    colors = CardDefaults.cardColors(containerColor = if (addr.isPrimary) Color(0xFFE8F4FD) else Color.White),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Text(addr.label, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF0F2C59))
                                            if (addr.isPrimary) {
                                                Surface(color = Color(0xFF0F2C59), shape = RoundedCornerShape(4.dp)) {
                                                    Text("Utama", color = Color.White, fontSize = 9.sp, modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp))
                                                }
                                            }
                                        }
                                        Text(addr.recipientName + " (${addr.phone})", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                        Text("${addr.address}, ${addr.city} - ${addr.postalCode}", fontSize = 11.sp, color = Color.Gray)
                                    }
                                }
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { showAddressSelectorDialog = false }) { Text("Tutup") }
                    }
                )
            }
        }
    }
}

// Sub-screens for Buyer Account & Features
@Composable
private fun BuyerAccountMainScreen(
    onNavigate: (String) -> Unit,
    onNavigateOrders: () -> Unit,
    onLogout: () -> Unit
) {
    val user = Session.currentUser
    val unreadCount = OrderRepository.buyerNotifications.count { !it.isRead }
    var showLogoutDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0F2C59))
        ) {
            Row(
                modifier = Modifier.padding(20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = user?.name?.take(2)?.uppercase() ?: "AP",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(user?.name ?: "Andi Pembeli", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
                    Text(user?.phone ?: "081234567890", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.8f))
                    Text(user?.email ?: "pembeli@mustika.test", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.7f))
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(modifier = Modifier.padding(vertical = 8.dp)) {
                Text("MENU AKUN PEMBELI", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Gray, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))

                AccountMenuRow("Ubah Profil", "Perbarui nama, email, dan telepon", Icons.Default.Edit, onClick = { onNavigate("profile") })
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = Color(0xFFF1F5F9))
                AccountMenuRow("Alamat Saya", "Kelola buku alamat pengiriman", Icons.Default.LocationOn, onClick = { onNavigate("addresses") })
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = Color(0xFFF1F5F9))
                AccountMenuRow("Pesanan Saya", "Lihat status pesanan & retur", Icons.Default.Receipt, onClick = onNavigateOrders)
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = Color(0xFFF1F5F9))
                AccountMenuRow("Favorit / Wishlist", "Produk yang Anda simpan", Icons.Default.Favorite, onClick = { onNavigate("wishlist") })
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = Color(0xFFF1F5F9))
                AccountMenuRow("Notifikasi Pembeli", if (unreadCount > 0) "$unreadCount belum dibaca" else "Semua dibaca", Icons.Default.Notifications, badgeCount = unreadCount, onClick = { onNavigate("notifications") })
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = Color(0xFFF1F5F9))
                AccountMenuRow("Ganti Password", "Keamanan akun pembeli", Icons.Default.Lock, onClick = { onNavigate("password") })
            }
        }

        Button(
            onClick = { showLogoutDialog = true },
            modifier = Modifier.fillMaxWidth().height(50.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text("Keluar Akun", color = Color.White, fontWeight = FontWeight.Bold)
        }
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text("Konfirmasi Keluar", fontWeight = FontWeight.Bold) },
            text = { Text("Apakah Anda yakin ingin keluar dari akun pembeli?") },
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutDialog = false
                        onLogout()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
                ) {
                    Text("Keluar", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun AccountMenuRow(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    badgeCount: Int = 0,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(modifier = Modifier.size(36.dp).background(Color(0xFFE8F4FD), CircleShape), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = Color(0xFF0F2C59), modifier = Modifier.size(18.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF0F2C59))
            Text(subtitle, fontSize = 11.sp, color = Color.Gray)
        }
        if (badgeCount > 0) {
            Surface(color = Color(0xFFDC2626), shape = CircleShape, modifier = Modifier.size(20.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Text("$badgeCount", fontSize = 10.sp, color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Color.Gray)
    }
}

@Composable
private fun UserProfileEditScreen() {
    val user = Session.currentUser
    var name by remember { mutableStateOf(user?.name ?: "") }
    var email by remember { mutableStateOf(user?.email ?: "") }
    var phone by remember { mutableStateOf(user?.phone ?: "081234567890") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var successMsg by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (errorMsg != null) {
            Surface(color = Color(0xFFFEE2E2), shape = RoundedCornerShape(8.dp)) {
                Text(errorMsg.orEmpty(), color = Color(0xFF991B1B), fontSize = 12.sp, modifier = Modifier.padding(10.dp))
            }
        }
        if (successMsg != null) {
            Surface(color = Color(0xFFDDF3E4), shape = RoundedCornerShape(8.dp)) {
                Text(successMsg.orEmpty(), color = Color(0xFF1B6B3A), fontSize = 12.sp, modifier = Modifier.padding(10.dp))
            }
        }

        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nama Lengkap") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Nomor Telepon") }, modifier = Modifier.fillMaxWidth(), singleLine = true)

        Spacer(Modifier.height(8.dp))
        Button(
            onClick = {
                if (name.isBlank() || email.isBlank()) {
                    errorMsg = "Nama dan email tidak boleh kosong!"
                    return@Button
                }
                OrderRepository.updateUserProfile(name, email, phone)
                successMsg = "Profil berhasil diperbarui! ✨"
                errorMsg = null
            },
            modifier = Modifier.fillMaxWidth().height(48.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F2C59)),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("Simpan Perubahan", color = Color.White, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun AddressBookScreen(onBack: () -> Unit) {
    val addresses = OrderRepository.userAddresses
    var showAddDialog by remember { mutableStateOf(false) }
    var editingAddress by remember { mutableStateOf<Address?>(null) }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Daftar Alamat Pengiriman", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color(0xFF0F2C59))
            Button(
                onClick = { editingAddress = null; showAddDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F2C59)),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("+ Tambah Alamat", fontSize = 12.sp, color = Color.White)
            }
        }

        if (addresses.isEmpty()) {
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Text("Belum ada alamat tersimpan.", color = Color.Gray)
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(addresses, key = { it.id }) { addr ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(addr.label, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF0F2C59))
                                    if (addr.isPrimary) {
                                        Surface(color = Color(0xFF0F2C59), shape = RoundedCornerShape(4.dp)) {
                                            Text("Utama", color = Color.White, fontSize = 9.sp, modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp))
                                        }
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    TextButton(onClick = { editingAddress = addr; showAddDialog = true }) { Text("Edit", fontSize = 11.sp) }
                                    TextButton(onClick = { OrderRepository.deleteAddress(addr.id) }) { Text("Hapus", fontSize = 11.sp, color = Color(0xFFDC2626)) }
                                }
                            }
                            Text(addr.recipientName + " (${addr.phone})", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                            Text("${addr.address}, ${addr.city} - ${addr.postalCode}", fontSize = 11.sp, color = Color.Gray)

                            if (!addr.isPrimary) {
                                TextButton(onClick = { OrderRepository.setPrimaryAddress(addr.id) }) {
                                    Text("Jadikan Alamat Utama", fontSize = 11.sp, color = Color(0xFF0B4F8A))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddressFormDialog(
            existing = editingAddress,
            onDismiss = { showAddDialog = false },
            onSave = { newAddr ->
                if (editingAddress == null) {
                    OrderRepository.addAddress(newAddr)
                } else {
                    OrderRepository.updateAddress(newAddr)
                }
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun AddressFormDialog(
    existing: Address?,
    onDismiss: () -> Unit,
    onSave: (Address) -> Unit
) {
    var label by remember { mutableStateOf(existing?.label ?: "Rumah") }
    var recipient by remember { mutableStateOf(existing?.recipientName ?: "") }
    var phone by remember { mutableStateOf(existing?.phone ?: "") }
    var address by remember { mutableStateOf(existing?.address ?: "") }
    var city by remember { mutableStateOf(existing?.city ?: "Jakarta") }
    var postal by remember { mutableStateOf(existing?.postalCode ?: "12345") }
    var isPrimary by remember { mutableStateOf(existing?.isPrimary ?: false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Tambah Alamat Baru" else "Edit Alamat", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Label Alamat (Rumah/Kantor/Lainnya)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = recipient, onValueChange = { recipient = it }, label = { Text("Nama Penerima") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Nomor Telepon (10-13 digit)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Alamat Lengkap") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("Kota / Kabupaten") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = postal, onValueChange = { postal = it }, label = { Text("Kode Pos") }, modifier = Modifier.fillMaxWidth())

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Checkbox(checked = isPrimary, onCheckedChange = { isPrimary = it })
                    Text("Jadikan Alamat Utama", fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (recipient.isNotBlank() && address.isNotBlank()) {
                        onSave(
                            Address(
                                id = existing?.id ?: ("ADDR-" + System.currentTimeMillis()),
                                label = label,
                                recipientName = recipient,
                                phone = phone,
                                address = address,
                                city = city,
                                postalCode = postal,
                                isPrimary = isPrimary
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F2C59))
            ) {
                Text("Simpan", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@Composable
private fun WishlistScreen(onBack: () -> Unit, onProductClick: (Product) -> Unit) {
    val wishlistIds = OrderRepository.wishlistProductIds
    val products = OrderRepository.products
    val favoriteProducts = products.filter { wishlistIds.contains(it.id) }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("Produk Favorit Anda", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color(0xFF0F2C59))
        Spacer(Modifier.height(8.dp))

        if (favoriteProducts.isEmpty()) {
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Text("Belum ada produk dalam wishlist.", color = Color.Gray)
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(favoriteProducts, key = { it.id }) { product ->
                    BuyerProductCard(
                        product = product,
                        isWishlisted = true,
                        onClick = { onProductClick(product) },
                        onToggleWishlist = { OrderRepository.toggleWishlist(product.id) },
                        onAddToCart = {
                            CartManager.add(product)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun BuyerNotificationScreen(onBack: () -> Unit, onOpenOrder: (String) -> Unit) {
    val notifs = OrderRepository.buyerNotifications

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Notifikasi Pembeli", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color(0xFF0F2C59))
            TextButton(onClick = { OrderRepository.markAllNotificationsRead() }) {
                Text("Tandai Semua Dibaca", fontSize = 11.sp, color = Color(0xFF0F2C59))
            }
        }

        Spacer(Modifier.height(8.dp))

        if (notifs.isEmpty()) {
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Text("Belum ada notifikasi.", color = Color.Gray)
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(notifs, key = { it.id }) { n ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                OrderRepository.markNotificationRead(n.id)
                                if (n.orderSn != null) onOpenOrder(n.orderSn)
                            },
                        colors = CardDefaults.cardColors(containerColor = if (n.isRead) Color.White else Color(0xFFE8F4FD)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(n.title, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF0F2C59))
                                Text(n.time.format(DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm")), fontSize = 10.sp, color = Color.Gray)
                            }
                            Text(n.message, fontSize = 12.sp, color = Color.DarkGray)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChangePasswordBuyerScreen(onBack: () -> Unit) {
    var oldPass by remember { mutableStateOf("") }
    var newPass by remember { mutableStateOf("") }
    var confirmPass by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var successMsg by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (errorMsg != null) {
            Surface(color = Color(0xFFFEE2E2), shape = RoundedCornerShape(8.dp)) {
                Text(errorMsg.orEmpty(), color = Color(0xFF991B1B), fontSize = 12.sp, modifier = Modifier.padding(10.dp))
            }
        }
        if (successMsg != null) {
            Surface(color = Color(0xFFDDF3E4), shape = RoundedCornerShape(8.dp)) {
                Text(successMsg.orEmpty(), color = Color(0xFF1B6B3A), fontSize = 12.sp, modifier = Modifier.padding(10.dp))
            }
        }

        OutlinedTextField(value = oldPass, onValueChange = { oldPass = it }, label = { Text("Password Lama") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        OutlinedTextField(value = newPass, onValueChange = { newPass = it }, label = { Text("Password Baru (Min 8 karakter)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        OutlinedTextField(value = confirmPass, onValueChange = { confirmPass = it }, label = { Text("Konfirmasi Password Baru") }, modifier = Modifier.fillMaxWidth(), singleLine = true)

        Spacer(Modifier.height(8.dp))
        Button(
            onClick = {
                if (oldPass.isBlank() || newPass.isBlank() || confirmPass.isBlank()) {
                    errorMsg = "Semua kolom password wajib diisi!"
                    return@Button
                }
                if (newPass.length < 8) {
                    errorMsg = "Password baru minimal 8 karakter!"
                    return@Button
                }
                if (newPass != confirmPass) {
                    errorMsg = "Konfirmasi password baru tidak cocok!"
                    return@Button
                }
                val success = Session.changePassword(oldPass, newPass)
                if (success) {
                    successMsg = "Password berhasil diubah! ✨"
                    errorMsg = null
                } else {
                    errorMsg = "Password lama salah!"
                }
            },
            modifier = Modifier.fillMaxWidth().height(48.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F2C59)),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("Simpan Password Baru", color = Color.White, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun BuyerProductCard(
    product: Product,
    isWishlisted: Boolean,
    onClick: () -> Unit,
    onToggleWishlist: () -> Unit,
    onAddToCart: () -> Unit
) {
    val outOfStock = !product.isActive || product.stock == 0

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFF1F5F9)),
                contentAlignment = Alignment.Center
            ) {
                if (!product.imageUrl.isNullOrBlank()) {
                    AsyncImage(model = product.imageUrl, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                } else {
                    Icon(Icons.Default.ShoppingBag, contentDescription = null, tint = Color(0xFF94A3B8), modifier = Modifier.size(32.dp))
                }

                IconButton(
                    onClick = onToggleWishlist,
                    modifier = Modifier.align(Alignment.TopEnd).size(32.dp).background(Color.White.copy(alpha = 0.8f), CircleShape)
                ) {
                    Icon(
                        imageVector = if (isWishlisted) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = null,
                        tint = if (isWishlisted) Color(0xFFDC2626) else Color.Gray,
                        modifier = Modifier.size(16.dp)
                    )
                }

                Surface(
                    color = Color.Black.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(bottomEnd = 8.dp),
                    modifier = Modifier.align(Alignment.TopStart)
                ) {
                    Text(product.ageLabel, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                }

                if (outOfStock) {
                    Surface(
                        color = Color(0xFFDC2626).copy(alpha = 0.85f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.align(Alignment.Center)
                    ) {
                        Text("Stok Habis", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                    }
                } else if (product.stock in 1..5) {
                    Surface(
                        color = Color(0xFFDC2626),
                        shape = RoundedCornerShape(bottomStart = 8.dp),
                        modifier = Modifier.align(Alignment.TopStart).padding(top = 24.dp)
                    ) {
                        Text("Sisa ${product.stock}!", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                    }
                }
            }

            Text(product.name, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(formatRupiah(product.price.toLong()), fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFFEE4D2D))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("⭐ ${product.rating} | ${product.soldCount}", fontSize = 10.sp, color = Color.Gray)

                IconButton(
                    onClick = onAddToCart,
                    enabled = !outOfStock,
                    modifier = Modifier.size(28.dp).background(if (outOfStock) Color.LightGray else Color(0xFFE8F4FD), CircleShape)
                ) {
                    Icon(Icons.Default.AddShoppingCart, contentDescription = null, tint = if (outOfStock) Color.DarkGray else Color(0xFF0F2C59), modifier = Modifier.size(14.dp))
                }
            }
        }
    }
}

@Composable
private fun ProductDetailDialog(
    product: Product,
    isWishlisted: Boolean,
    onDismiss: () -> Unit,
    onToggleWishlist: () -> Unit,
    onAddToCart: (Int) -> Unit,
    onBuyNow: (Int) -> Unit
) {
    var qty by remember { mutableStateOf(1) }
    val outOfStock = !product.isActive || product.stock == 0

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color.White,
            modifier = Modifier.fillMaxWidth().heightIn(max = 650.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Detail Produk", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color(0xFF0F2C59))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(onClick = onToggleWishlist, modifier = Modifier.size(32.dp)) {
                            Icon(
                                imageVector = if (isWishlisted) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = null,
                                tint = if (isWishlisted) Color(0xFFDC2626) else Color.Gray
                            )
                        }
                        IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) { Icon(Icons.Default.Close, contentDescription = null) }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFF1F5F9)),
                    contentAlignment = Alignment.Center
                ) {
                    if (!product.imageUrl.isNullOrBlank()) {
                        AsyncImage(model = product.imageUrl, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    } else {
                        Icon(Icons.Default.ShoppingBag, contentDescription = null, modifier = Modifier.size(48.dp), tint = Color.Gray)
                    }
                }

                Text(product.name, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text(formatRupiah(product.price.toLong()), fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color(0xFFEE4D2D))

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(color = Color(0xFFEEF4FF), shape = RoundedCornerShape(6.dp)) {
                        Text("Usia: ${product.ageLabel}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F2C59), modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                    }
                    Surface(color = if (outOfStock) Color(0xFFFEE2E2) else Color(0xFFDDF3E4), shape = RoundedCornerShape(6.dp)) {
                        Text(if (outOfStock) "Stok Habis" else "Stok: ${product.stock}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (outOfStock) Color(0xFF991B1B) else Color(0xFF16A34A), modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                    }
                }

                Text("⭐ ${product.rating} · ${product.soldCount} terjual", fontSize = 11.sp, color = Color.Gray)

                HorizontalDivider()

                Text("Deskripsi Produk:", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Text(product.description, fontSize = 12.sp, color = Color.DarkGray)

                HorizontalDivider()

                if (!outOfStock) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Atur Jumlah:", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            IconButton(onClick = { if (qty > 1) qty-- }, modifier = Modifier.size(32.dp).background(Color(0xFFF1F5F9), CircleShape)) { Text("-", fontWeight = FontWeight.Bold) }
                            Text(qty.toString(), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            IconButton(onClick = { if (qty < product.stock) qty++ }, modifier = Modifier.size(32.dp).background(Color(0xFFF1F5F9), CircleShape)) { Text("+", fontWeight = FontWeight.Bold) }
                        }
                    }

                    Spacer(Modifier.height(4.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = { onAddToCart(qty) },
                            modifier = Modifier.weight(1f).height(46.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF0F2C59))
                        ) {
                            Icon(Icons.Default.AddShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Keranjang", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }

                        Button(
                            onClick = { onBuyNow(qty) },
                            modifier = Modifier.weight(1f).height(46.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F2C59))
                        ) {
                            Text("Beli Sekarang", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.White)
                        }
                    }
                } else {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = Color(0xFFFEE2E2),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = "Produk saat ini sedang kosong atau tidak aktif.",
                            color = Color(0xFF991B1B),
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(12.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}
