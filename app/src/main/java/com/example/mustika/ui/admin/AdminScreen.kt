package com.example.mustika.ui.admin

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.mustika.data.OrderRepository
import com.example.mustika.data.Role
import com.example.mustika.data.Session
import com.example.mustika.data.User
import com.example.mustika.ui.components.MmaTopBar
import java.time.format.DateTimeFormatter

private enum class AdminTab(val label: String) {
    USER("Pengguna (RBAC)"),
    LOG("Audit Log Sistem"),
    MASTER("Data Master")
}

@Composable
fun AdminScreen(
    onLogout: () -> Unit
) {
    var tab by remember { mutableStateOf(AdminTab.USER) }
    var showAddUserDialog by remember { mutableStateOf(false) }
    val users = OrderRepository.users
    val logs = OrderRepository.logs

    Scaffold(
        topBar = {
            MmaTopBar(
                title = "Administrator PT Mustika Makmur Abadi",
                subtitle = (Session.currentUser?.name ?: "") + " · Kontrol Akses Sistem (RBAC)",
                onLogout = onLogout
            )
        },
        bottomBar = {
            NavigationBar(containerColor = Color.White) {
                AdminTab.entries.forEach { item ->
                    NavigationBarItem(
                        selected = tab == item,
                        onClick = { tab = item },
                        icon = {},
                        label = { Text(item.label, fontWeight = FontWeight.SemiBold, fontSize = 12.sp) }
                    )
                }
            }
        }
    ) { inner ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(inner)
                .padding(16.dp)
        ) {
            when (tab) {
                AdminTab.USER -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Kelola Pengguna Sistem", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Button(
                                onClick = { showAddUserDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF104A80))
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Tambah Staf")
                            }
                        }

                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(users, key = { it.id }) { user ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column {
                                                Text(user.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                                                Text(user.email, style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                                            }
                                            Surface(
                                                color = when (user.role) {
                                                    Role.OWNER -> Color(0xFFDCEBFA)
                                                    Role.ADMIN_GUDANG -> Color(0xFFFEF3C7)
                                                    Role.MARKETPLACE -> Color(0xFFFFEBE8)
                                                    else -> Color(0xFFF1F5F9)
                                                },
                                                shape = RoundedCornerShape(4.dp)
                                            ) {
                                                Text(
                                                    user.role.label,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = when (user.role) {
                                                        Role.OWNER -> Color(0xFF104A80)
                                                        Role.ADMIN_GUDANG -> Color(0xFFB45309)
                                                        Role.MARKETPLACE -> Color(0xFFEE4D2D)
                                                        else -> Color.Gray
                                                    },
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                )
                                            }
                                        }

                                        HorizontalDivider()

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    if (user.isActive) "Akun Aktif" else "Dinonaktifkan",
                                                    fontSize = 12.sp,
                                                    color = if (user.isActive) Color(0xFF16A34A) else Color.Red,
                                                    fontWeight = FontWeight.Medium
                                                )
                                                Switch(
                                                    checked = user.isActive,
                                                    onCheckedChange = { OrderRepository.toggleUserStatus(user.id) },
                                                    modifier = Modifier.scale(0.8f)
                                                )
                                            }

                                            if (user.isLocked) {
                                                Button(
                                                    onClick = { OrderRepository.unlockUser(user.id) },
                                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A)),
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                                ) {
                                                    Text("Buka Kunci", fontSize = 11.sp)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                AdminTab.LOG -> {
                    val logTimeFormat = DateTimeFormatter.ofPattern("HH:mm:ss dd-MM-yyyy")
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Audit Trail Alur Pergudangan", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        if (logs.isEmpty()) {
                            Text("Belum ada log aktivitas tercatat.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(logs) { log ->
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                    ) {
                                        Column(Modifier.padding(14.dp)) {
                                            Text("#" + log.orderSn, fontWeight = FontWeight.Bold, color = Color(0xFF104A80))
                                            Text("Aksi: ${log.fromStatus ?: "Baru Masuk"} ➔ ${log.toStatus} oleh " + log.adminName, style = MaterialTheme.typography.bodyMedium)
                                            Text(log.time.format(logTimeFormat) + " • IP: " + log.ipAddress, style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                AdminTab.MASTER -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Data Master Konfigurasi", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        MasterSection("Katalog Produk", listOf("Yummy Bites (Makanan & MPASI Bayi)", "Beras Premium (Jepang, Jasmine, Organik)"))
                        MasterSection("Kurir Ekspedisi Logistik", listOf("SPX Standard", "JNE Reguler", "J&T Express", "SiCepat Ekspres"))
                        MasterSection("Marketplace Terintegrasi", listOf("Shopee Open API V2 (Live Sync)"))
                        MasterSection("Hak Akses Peran (RBAC)", listOf("Owner / Manajer", "Admin Gudang", "Admin Marketplace"))
                    }
                }
            }

            if (showAddUserDialog) {
                AddAdminUserDialog(
                    onDismiss = { showAddUserDialog = false },
                    onSave = { newUser ->
                        OrderRepository.addUser(newUser)
                        showAddUserDialog = false
                    }
                )
            }
        }
    }
}

@Composable
private fun MasterSection(title: String, items: List<String>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, fontWeight = FontWeight.Bold, color = Color(0xFF104A80))
            items.forEach { item ->
                Text("• $item", style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun AddAdminUserDialog(
    onDismiss: () -> Unit,
    onSave: (User) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var role by remember { mutableStateOf(Role.ADMIN_GUDANG) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = Color.White,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Tambah Staf Baru", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color(0xFF104A80))

                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nama Lengkap") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Alamat Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                Text("Pilih Peran Akses:", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                listOf(Role.OWNER, Role.ADMIN_GUDANG, Role.MARKETPLACE).forEach { r ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = role == r, onClick = { role = r })
                        Text(r.label, fontSize = 12.sp)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text("Batal") }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val u = User(
                                id = "U" + (OrderRepository.users.size + 1).toString().padStart(2, '0'),
                                name = name.ifBlank { "Staf Baru" },
                                email = email.ifBlank { "staf@mustika.test" },
                                role = role,
                                pin = "password",
                                isActive = true,
                                lastLogin = "Belum pernah login"
                            )
                            onSave(u)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF104A80))
                    ) {
                        Text("Simpan")
                    }
                }
            }
        }
    }
}
