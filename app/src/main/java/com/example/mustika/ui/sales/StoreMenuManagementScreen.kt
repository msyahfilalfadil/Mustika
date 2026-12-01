package com.example.mustika.ui.sales

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.mustika.data.*
import com.example.mustika.ui.components.MmaTopBar
import com.example.mustika.ui.components.ProfileScreen
import com.example.mustika.ui.components.formatRupiah
import kotlinx.coroutines.launch

private enum class StoreManagementTab(val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector) {
    ETALASE("Etalase Toko", Icons.Default.Storefront),
    KETERSEDIAAN("Ketersediaan Stok", Icons.Default.Inventory),
    AKUN("Akun", Icons.Default.Person)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StoreMenuManagementScreen(onLogout: () -> Unit) {
    var tab by remember { mutableStateOf(StoreManagementTab.ETALASE) }
    val products = OrderRepository.products
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        OrderRepository.loadProducts(context)
    }

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategoryFilter by remember { mutableStateOf("Semua") }
    var showAddDialog by remember { mutableStateOf(false) }
    var productToEdit by remember { mutableStateOf<Product?>(null) }
    var productToDelete by remember { mutableStateOf<Product?>(null) }
    var isSaving by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val categories = listOf("Semua") + products.map { it.category }.distinct()

    val filteredProducts = products.filter { prod ->
        val matchesSearch = searchQuery.isBlank() || prod.name.contains(searchQuery, true) || prod.sku.contains(searchQuery, true)
        val matchesCat = selectedCategoryFilter == "Semua" || prod.category.equals(selectedCategoryFilter, true)
        matchesSearch && matchesCat
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            MmaTopBar(
                title = "Manajemen Menu Toko",
                subtitle = "${products.size} produk terdaftar",
                onLogout = null
            )
        },
        floatingActionButton = {
            if (tab == StoreManagementTab.ETALASE) {
                ExtendedFloatingActionButton(
                    onClick = { showAddDialog = true },
                    containerColor = Color(0xFF0F2C59),
                    contentColor = Color.White,
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text("Tambah Produk", fontWeight = FontWeight.Bold) }
                )
            }
        },
        bottomBar = {
            NavigationBar(containerColor = Color.White) {
                StoreManagementTab.entries.forEach { tabItem ->
                    NavigationBarItem(
                        selected = tab == tabItem,
                        onClick = { tab = tabItem },
                        icon = { Icon(tabItem.icon, contentDescription = tabItem.label) },
                        label = { Text(tabItem.label, fontSize = 11.sp, fontWeight = if (tab == tabItem) FontWeight.Bold else FontWeight.Normal) },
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
                StoreManagementTab.ETALASE -> {
                    Column(Modifier.fillMaxSize().padding(16.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text("Atur Etalase Produk", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color(0xFF0F2C59))
                                Text("Kelola visibilitas, tambah, ubah, atau hapus produk.", fontSize = 12.sp, color = Color.Gray)
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("Cari nama produk atau SKU...") },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Color(0xFF0F2C59)) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp)
                        )

                        Spacer(Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            categories.forEach { cat ->
                                FilterChip(
                                    selected = selectedCategoryFilter == cat,
                                    onClick = { selectedCategoryFilter = cat },
                                    label = { Text(cat, fontSize = 11.sp) },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Color(0xFF0F2C59), selectedLabelColor = Color.White)
                                )
                            }
                        }

                        Spacer(Modifier.height(8.dp))

                        if (OrderRepository.isOfflineBannerVisible) {
                            Surface(
                                color = Color(0xFFFEF3C7),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                            ) {
                                Text("Tidak terhubung ke server. Menampilkan data offline/terakhir.", color = Color(0xFFB45309), fontSize = 11.sp, modifier = Modifier.padding(8.dp))
                            }
                        }

                        if (filteredProducts.isEmpty()) {
                            Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Default.Inventory2, contentDescription = null, modifier = Modifier.size(48.dp), tint = Color.Gray)
                                    Text(if (searchQuery.isNotBlank()) "Tidak ada hasil untuk '$searchQuery'" else "Belum ada produk", color = Color.Gray, fontWeight = FontWeight.Bold)
                                    Button(onClick = { showAddDialog = true }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F2C59)), shape = RoundedCornerShape(10.dp)) {
                                        Text("Tambah Produk", color = Color.White)
                                    }
                                }
                            }
                        } else {
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                contentPadding = PaddingValues(bottom = 90.dp)
                            ) {
                                items(filteredProducts, key = { it.id }) { product ->
                                    StoreProductCard(
                                        product = product,
                                        onToggleActive = { active ->
                                            scope.launch {
                                                OrderRepository.updateProductRemote(context, product.copy(isActive = active), null)
                                            }
                                        },
                                        onClickCard = { productToEdit = product },
                                        onDelete = { productToDelete = product }
                                    )
                                }
                            }
                        }
                    }
                }
                StoreManagementTab.KETERSEDIAAN -> {
                    Column(Modifier.fillMaxSize().padding(16.dp)) {
                        Text("Ketersediaan Stok Gudang", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color(0xFF0F2C59))
                        Text("Pantau ketersediaan stok produk secara real-time (Hanya Baca).", fontSize = 12.sp, color = Color.Gray)
                        Spacer(Modifier.height(12.dp))

                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(bottom = 80.dp)
                        ) {
                            items(products, key = { it.id }) { product ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = CardDefaults.cardColors(containerColor = Color.White)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp).fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(product.name, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                            Text("SKU: ${product.sku} · Kategori: ${product.category}", fontSize = 11.sp, color = Color.Gray)
                                        }
                                        Surface(
                                            color = if (product.stock > 10) Color(0xFFDDF3E4) else Color(0xFFFEE2E2),
                                            shape = RoundedCornerShape(50)
                                        ) {
                                            Text(
                                                text = if (product.stock > 0) "Stok: ${product.stock}" else "Habis",
                                                color = if (product.stock > 10) Color(0xFF16A34A) else Color(0xFFDC2626),
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                StoreManagementTab.AKUN -> {
                    ProfileScreen(onLogout = onLogout)
                }
            }

            // Add Product Sheet/Dialog
            if (showAddDialog) {
                ProductFormScreen(
                    product = null,
                    existingProducts = products,
                    isSaving = isSaving,
                    onDismiss = { showAddDialog = false },
                    onSave = { newProd, imgUri ->
                        isSaving = true
                        scope.launch {
                            val res = OrderRepository.addProductRemote(context, newProd, imgUri)
                            isSaving = false
                            if (res.isSuccess) {
                                showAddDialog = false
                                snackbarHostState.showSnackbar("Produk berhasil ditambahkan!")
                            } else {
                                snackbarHostState.showSnackbar("Gagal: ${res.exceptionOrNull()?.localizedMessage}")
                            }
                        }
                    },
                    onDelete = null
                )
            }

            // Edit Product Sheet/Dialog
            productToEdit?.let { prod ->
                ProductFormScreen(
                    product = prod,
                    existingProducts = products,
                    isSaving = isSaving,
                    onDismiss = { productToEdit = null },
                    onSave = { updatedProd, imgUri ->
                        isSaving = true
                        scope.launch {
                            val res = OrderRepository.updateProductRemote(context, updatedProd, imgUri)
                            isSaving = false
                            if (res.isSuccess) {
                                productToEdit = null
                                snackbarHostState.showSnackbar("Produk diperbarui. Stok baru tercatat di audit log.")
                            } else {
                                snackbarHostState.showSnackbar("Gagal: ${res.exceptionOrNull()?.localizedMessage}")
                            }
                        }
                    },
                    onDelete = {
                        productToEdit = null
                        productToDelete = prod
                    }
                )
            }

            // Delete Confirm Dialog
            productToDelete?.let { prod ->
                var isDeleting by remember { mutableStateOf(false) }
                AlertDialog(
                    onDismissRequest = { if (!isDeleting) productToDelete = null },
                    title = { Text("Hapus Produk", fontWeight = FontWeight.Bold) },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Hapus ${prod.name}? Tindakan ini tidak bisa dibatalkan.")
                            if (OrderRepository.isOfflineBannerVisible) {
                                Text("Tidak bisa menghapus saat offline", color = Color(0xFFDC2626), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                if (OrderRepository.isOfflineBannerVisible) {
                                    scope.launch { snackbarHostState.showSnackbar("Tidak bisa menghapus saat offline") }
                                    productToDelete = null
                                    return@Button
                                }
                                isDeleting = true
                                val prodId = prod.id
                                scope.launch {
                                    val res = ProductRemoteRepository.deleteProduct(context, prodId)
                                    isDeleting = false
                                    productToDelete = null
                                    if (res.isSuccess) {
                                        products.removeIf { it.id == prodId }
                                        OrderRepository.loadProducts(context)
                                        snackbarHostState.showSnackbar("Produk dihapus")
                                    } else {
                                        val err = res.exceptionOrNull()?.localizedMessage ?: "Gagal menghapus produk"
                                        snackbarHostState.showSnackbar(err)
                                    }
                                }
                            },
                            enabled = !isDeleting && !OrderRepository.isOfflineBannerVisible,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            if (isDeleting) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White)
                            } else {
                                Text("Hapus", color = Color.White)
                            }
                        }
                    },
                    dismissButton = {
                        OutlinedButton(onClick = { productToDelete = null }, enabled = !isDeleting, shape = RoundedCornerShape(10.dp)) { Text("Batal") }
                    }
                )
            }
        }
    }
}

@Composable
private fun StoreProductCard(
    product: Product,
    onToggleActive: (Boolean) -> Unit,
    onClickCard: () -> Unit,
    onDelete: () -> Unit
) {
    val cardAlpha = if (product.isActive) 1f else 0.6f

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(cardAlpha)
            .clickable(onClick = onClickCard),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                // Product Thumbnail
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFFF1F5F9),
                    modifier = Modifier.size(60.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (!product.imageUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = product.imageUrl,
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp)),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Icon(Icons.Default.ShoppingBag, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(26.dp))
                        }
                    }
                }

                // Info Column
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(product.name, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text("SKU: ${product.sku} · ${formatRupiah(product.price.toLong())}", fontSize = 11.sp, color = Color.Gray)
                    Text("Stok: ${product.stock} · Kategori: ${product.category} · Rak: ${product.rackLocation}", fontSize = 11.sp, color = Color.DarkGray)
                }

                // Switch Tampil on Top Right
                Column(horizontalAlignment = Alignment.End) {
                    Switch(
                        checked = product.isActive,
                        onCheckedChange = onToggleActive,
                        modifier = Modifier.scale(0.75f)
                    )
                    Text(if (product.isActive) "Tampil" else "Disembunyikan", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = if (product.isActive) Color(0xFF16A34A) else Color.Gray)
                }
            }

            HorizontalDivider(color = Color(0xFFF1F5F9))

            // Bottom Action Buttons: [Ubah] [Hapus]
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onClickCard,
                    modifier = Modifier.weight(1f).height(40.dp),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, Color(0xFF0F2C59))
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color(0xFF0F2C59))
                    Spacer(Modifier.width(4.dp))
                    Text("Ubah", fontSize = 12.sp, color = Color(0xFF0F2C59), fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = onDelete,
                    modifier = Modifier.weight(1f).height(40.dp),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, Color(0xFFDC2626)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFDC2626))
                ) {
                    Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color(0xFFDC2626))
                    Spacer(Modifier.width(4.dp))
                    Text("Hapus", fontSize = 12.sp, color = Color(0xFFDC2626), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

private fun Modifier.scale(scale: Float): Modifier = this.then(Modifier.size((32 * scale).dp, (20 * scale).dp))

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProductFormScreen(
    product: Product?,
    existingProducts: List<Product>,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (Product, Uri?) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    val isEditing = product != null

    var name by remember { mutableStateOf(product?.name ?: "") }
    var sku by remember { mutableStateOf(product?.sku ?: "") }
    var category by remember { mutableStateOf(product?.category ?: "Yummy Bites") }
    var priceStr by remember { mutableStateOf(product?.price?.toString() ?: "") }
    var stockStr by remember { mutableStateOf(product?.stock?.toString() ?: "20") }
    var rack by remember { mutableStateOf(product?.rackLocation ?: "Rak A-01") }
    var description by remember { mutableStateOf(product?.description ?: "") }
    var isActive by remember { mutableStateOf(product?.isActive ?: true) }
    var imageUri by remember { mutableStateOf<Uri?>(null) }
    var removeImage by remember { mutableStateOf(false) }

    val launcher = rememberLauncherForActivityResult(contract = ActivityResultContracts.GetContent()) { uri: Uri? ->
        imageUri = uri
        if (uri != null) removeImage = false
    }

    var showDiscardDialog by remember { mutableStateOf(false) }
    val isModified = isEditing && (
        name != product?.name ||
        sku != product?.sku ||
        category != product?.category ||
        priceStr != product?.price?.toString() ||
        stockStr != product?.stock?.toString() ||
        rack != product?.rackLocation ||
        description != product?.description ||
        isActive != product?.isActive ||
        imageUri != null || removeImage
    ) || !isEditing && (name.isNotBlank() || sku.isNotBlank() || priceStr.isNotBlank() || imageUri != null)

    val onBackClick: () -> Unit = {
        if (isModified) showDiscardDialog = true else onDismiss()
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text("Buang perubahan?", fontWeight = FontWeight.Bold) },
            text = { Text("Anda memiliki perubahan yang belum disimpan. Yakin ingin keluar?") },
            confirmButton = {
                Button(onClick = { showDiscardDialog = false; onDismiss() }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)), shape = RoundedCornerShape(10.dp)) {
                    Text("Buang", color = Color.White)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showDiscardDialog = false }, shape = RoundedCornerShape(10.dp)) { Text("Lanjut Edit") }
            }
        )
    }

    var nameError by remember { mutableStateOf<String?>(null) }
    var skuError by remember { mutableStateOf<String?>(null) }
    var priceError by remember { mutableStateOf<String?>(null) }
    var stockError by remember { mutableStateOf<String?>(null) }

    val previewUrl = if (removeImage) "" else (imageUri?.toString() ?: product?.imageUrl ?: "")
    val isFormValid = name.trim().length >= 3 && sku.isNotBlank() && skuError == null && priceStr.toIntOrNull() != null && (priceStr.toIntOrNull() ?: 0) > 0 && stockStr.toIntOrNull() != null && (stockStr.toIntOrNull() ?: -1) >= 0 && !isSaving

    Dialog(onDismissRequest = onBackClick, properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(if (isEditing) "Ubah Produk" else "Tambah Produk Baru", fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onBackClick) { Icon(Icons.Default.Close, contentDescription = "Tutup") }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
                )
            },
            bottomBar = {
                Surface(
                    modifier = Modifier.fillMaxWidth().imePadding(),
                    color = Color.White,
                    shadowElevation = 8.dp
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                if (!isFormValid) return@Button
                                val finalPrice = priceStr.toIntOrNull() ?: 10000
                                val finalStock = stockStr.toIntOrNull() ?: 10

                                val updatedOrNew = Product(
                                    id = product?.id ?: ("P" + (System.currentTimeMillis() % 10000)),
                                    name = name.trim(),
                                    sku = sku.trim(),
                                    category = category.ifBlank { "Umum" },
                                    price = finalPrice,
                                    stock = finalStock,
                                    weight = product?.weight ?: 100,
                                    description = description.trim(),
                                    isActive = isActive,
                                    imageUrl = product?.imageUrl,
                                    rackLocation = rack.ifBlank { "Rak A-01" }
                                )
                                onSave(updatedOrNew, if (removeImage) Uri.EMPTY else imageUri)
                            },
                            enabled = isFormValid,
                            modifier = Modifier.fillMaxWidth().height(52.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F2C59)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            if (isSaving) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White)
                            } else {
                                Text(if (isEditing) "Simpan Perubahan" else "Simpan", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            }
                        }

                        if (isEditing && onDelete != null) {
                            OutlinedButton(
                                onClick = onDelete,
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, Color(0xFFDC2626)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFDC2626))
                            ) {
                                Text("Hapus Produk", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            },
            containerColor = Color(0xFFF8FAFC)
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .imePadding()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Image Picker Box
                Surface(
                    onClick = { launcher.launch("image/*") },
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFF1F5F9),
                    border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
                    modifier = Modifier.fillMaxWidth().height(140.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (previewUrl.isNotBlank()) {
                            AsyncImage(
                                model = previewUrl,
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp)),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Default.Image, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(36.dp))
                                Spacer(Modifier.height(4.dp))
                                Text("Pilih Foto dari Galeri", fontSize = 12.sp, color = Color.Gray, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }

                if (previewUrl.isNotBlank()) {
                    TextButton(onClick = { imageUri = null; removeImage = true }, contentPadding = PaddingValues(0.dp)) {
                        Text("Hapus Foto", fontSize = 11.sp, color = Color(0xFFDC2626))
                    }
                }

                // Name
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        nameError = if (it.trim().length < 3) "Nama produk minimal 3 karakter" else null
                    },
                    label = { Text("Nama Produk") },
                    isError = nameError != null,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp)
                )
                nameError?.let { Text(it, color = Color(0xFFDC2626), fontSize = 10.sp) }

                // SKU
                OutlinedTextField(
                    value = sku,
                    onValueChange = {
                        sku = it
                        val cleanSku = it.trim()
                        val duplicate = existingProducts.any { p -> p.sku.equals(cleanSku, true) && p.id != product?.id }
                        skuError = when {
                            cleanSku.isBlank() -> "SKU wajib diisi"
                            duplicate -> "SKU sudah dipakai produk lain"
                            else -> null
                        }
                    },
                    label = { Text("SKU (Unik)") },
                    isError = skuError != null,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp)
                )
                skuError?.let { Text(it, color = Color(0xFFDC2626), fontSize = 10.sp) }

                // Category
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("Kategori") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp)
                )

                // Price
                OutlinedTextField(
                    value = priceStr,
                    onValueChange = {
                        priceStr = it
                        val p = it.toIntOrNull()
                        priceError = if (p == null || p <= 0) "Harga harus berupa angka > 0" else null
                    },
                    label = { Text("Harga (Rp)") },
                    isError = priceError != null,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp)
                )
                priceError?.let { Text(it, color = Color(0xFFDC2626), fontSize = 10.sp) }

                // Stock (Editable with audit log note)
                OutlinedTextField(
                    value = stockStr,
                    onValueChange = {
                        stockStr = it
                        val s = it.toIntOrNull()
                        stockError = if (s == null || s < 0) "Stok minimal 0" else null
                    },
                    label = { Text("Stok") },
                    isError = stockError != null,
                    supportingText = { Text("Mengubah stok manual akan tercatat di audit log.", fontSize = 10.sp, color = Color.Gray) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp)
                )
                stockError?.let { Text(it, color = Color(0xFFDC2626), fontSize = 10.sp) }

                // Rack
                OutlinedTextField(
                    value = rack,
                    onValueChange = { rack = it },
                    label = { Text("Lokasi Rak (opsional)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp)
                )

                // Description
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Deskripsi Produk") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                )

                // Active Switch
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Tampilkan di toko", fontWeight = FontWeight.Medium, fontSize = 13.sp)
                    Switch(checked = isActive, onCheckedChange = { isActive = it })
                }
            }
        }
    }
}
