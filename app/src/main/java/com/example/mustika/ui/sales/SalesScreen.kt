package com.example.mustika.ui.sales

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.mustika.data.OrderRepository
import com.example.mustika.data.OrderItem
import com.example.mustika.data.Session
import com.example.mustika.ui.components.MmaTopBar
import com.example.mustika.ui.components.OrderCard
import com.example.mustika.ui.components.ProfileScreen
import com.example.mustika.ui.components.rememberNow

private enum class SalesTab(val label: String) {
    BUAT_ORDER("Buat Order"),
    DAFTAR_ORDER("Daftar Order"),
    AKUN("Akun")
}

@Composable
fun SalesScreen(onLogout: () -> Unit) {
    var tab by remember { mutableStateOf(SalesTab.BUAT_ORDER) }
    var customerName by remember { mutableStateOf("") }
    var selectedCourier by remember { mutableStateOf("SPX Standard") }
    var selectedProductIndex by remember { mutableStateOf(0) }
    var qtyText by remember { mutableStateOf("1") }
    var successMsg by remember { mutableStateOf<String?>(null) }

    val now = rememberNow()
    val products = OrderRepository.products
    val orders = OrderRepository.orders

    Scaffold(
        topBar = {
            MmaTopBar(
                title = "Kasir & Pembuat Order",
                subtitle = (Session.currentUser?.name ?: "") + " · Sales / Kasir",
                onLogout = null
            )
        },
        bottomBar = {
            NavigationBar {
                SalesTab.entries.forEach { item ->
                    NavigationBarItem(
                        selected = tab == item,
                        onClick = { tab = item },
                        icon = {},
                        label = { Text(item.label, fontWeight = FontWeight.Medium) }
                    )
                }
            }
        }
    ) { inner ->
        Box(Modifier.fillMaxSize().padding(inner)) {
            when (tab) {
                SalesTab.BUAT_ORDER -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp)
                            .padding(bottom = 72.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                        ) {
                            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                Text("Form Pembuatan Order Baru", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)

                                OutlinedTextField(
                                    value = customerName,
                                    onValueChange = { customerName = it; successMsg = null },
                                    label = { Text("Nama Pelanggan") },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true
                                )

                                Text("Pilih Kurir Pengiriman:", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("SPX Standard", "JNE Reguler", "J&T Express").forEach { courier ->
                                        FilterChip(
                                            selected = selectedCourier == courier,
                                            onClick = { selectedCourier = courier },
                                            label = { Text(courier) }
                                        )
                                    }
                                }

                                Text("Pilih Produk:", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                products.forEachIndexed { index, product ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { selectedProductIndex = index }
                                            .padding(vertical = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        RadioButton(
                                            selected = selectedProductIndex == index,
                                            onClick = { selectedProductIndex = index }
                                        )
                                        Column(modifier = Modifier.weight(1f).padding(start = 8.dp)) {
                                            Text(product.name, fontWeight = FontWeight.Medium)
                                            Text("Stok: " + product.stock + " · SKU: " + product.sku, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }

                                OutlinedTextField(
                                    value = qtyText,
                                    onValueChange = { qtyText = it },
                                    label = { Text("Jumlah (Qty)") },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true
                                )

                                successMsg?.let {
                                    Text(it, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                }

                                Button(
                                    onClick = {
                                        if (customerName.isBlank()) {
                                            successMsg = "Nama pelanggan harus diisi!"
                                            return@Button
                                        }
                                        val qty = qtyText.toIntOrNull() ?: 1
                                        val p = products.getOrElse(selectedProductIndex) { products[0] }
                                        val newOrder = OrderRepository.createOrder(
                                            customerName = customerName.trim(),
                                            courier = selectedCourier,
                                            items = listOf(OrderItem(p.name, qty, p.price)),
                                            rackLocation = "Rak A-01"
                                        )
                                        successMsg = "Sukses! Order #${newOrder.orderSn} dibuat & dikirim ke Marketplace & Gudang."
                                        customerName = ""
                                        qtyText = "1"
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEE4D2D)),
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text("Buat Pesanan Baru & Kirim ke Pipeline", color = Color.White, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
                SalesTab.DAFTAR_ORDER -> {
                    Column(Modifier.fillMaxSize()) {
                        if (orders.isEmpty()) {
                            Text("Belum ada order.", modifier = Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(orders, key = { it.orderSn }) { order ->
                                OrderCard(order = order, now = now)
                            }
                        }
                    }
                }
                SalesTab.AKUN -> {
                    ProfileScreen(onLogout = onLogout)
                }
            }

            // Logout button at bottom left
            OutlinedButton(
                onClick = onLogout,
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.error
                ),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(16.dp)
            ) {
                Text("Keluar")
            }
        }
    }
}
