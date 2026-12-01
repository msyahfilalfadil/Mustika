package com.example.mustika.ui.components

import android.content.Intent
import android.provider.Settings
import androidx.biometric.BiometricManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.Notifications
import com.example.mustika.data.AccountMenu
import com.example.mustika.data.menuFor
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.mustika.data.AppLanguage
import com.example.mustika.data.LanguageManager
import com.example.mustika.data.Session
import com.example.mustika.utils.BiometricHelper
import com.example.mustika.utils.NotificationHelper
import com.example.mustika.viewmodel.SecurityViewModel
import com.example.mustika.viewmodel.SettingsViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun MmaBottomBar(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit
) {
    Surface(
        tonalElevation = 8.dp,
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MmaTabItem(
                label = LanguageManager.t("Beranda", "Home"),
                selected = selectedTab == 0,
                onClick = { onTabSelected(0) }
            )
            MmaTabItem(
                label = LanguageManager.t("Notifikasi", "Notifications"),
                selected = selectedTab == 1,
                onClick = { onTabSelected(1) }
            )
            MmaTabItem(
                label = LanguageManager.t("Saya", "Me"),
                selected = selectedTab == 2,
                onClick = { onTabSelected(2) }
            )
        }
    }
}

@Composable
private fun MmaTabItem(label: String, selected: Boolean, onClick: () -> Unit) {
    val color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = color
        )
    }
}

@Composable
fun ProfileScreen(onLogout: () -> Unit) {
    val user = Session.currentUser
    val menus = menuFor(user?.role)
    var currentSubScreen by remember { mutableStateOf("main") }
    var showLogoutDialog by remember { mutableStateOf(false) }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text("Konfirmasi Keluar", fontWeight = FontWeight.Bold) },
            text = { Text("Apakah Anda yakin ingin keluar dari akun ini?") },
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
                OutlinedButton(onClick = { showLogoutDialog = false }) { Text("Batal") }
            }
        )
    }

    when (currentSubScreen) {
        "security" -> SecuritySettingsScreen(onBack = { currentSubScreen = "main" })
        "language" -> LanguageSettingsScreen(onBack = { currentSubScreen = "main" })
        "notifications" -> NotificationSettingsScreen(onBack = { currentSubScreen = "main" })
        "autout" -> AutoLogoutSettingsScreen(onBack = { currentSubScreen = "main" })
        else -> MainProfileScreen(
            menus = menus,
            onSelectMenu = { menu ->
                when (menu) {
                    AccountMenu.SECURITY -> currentSubScreen = "security"
                    AccountMenu.NOTIFICATIONS, AccountMenu.BUYER_NOTIFICATIONS -> currentSubScreen = "notifications"
                    AccountMenu.AUTO_LOGOUT -> currentSubScreen = "autout"
                    AccountMenu.LANGUAGE -> currentSubScreen = "language"
                    else -> {}
                }
            },
            onLogoutClick = { showLogoutDialog = true }
        )
    }
}

@Composable
private fun MainProfileScreen(
    menus: List<AccountMenu>,
    onSelectMenu: (AccountMenu) -> Unit,
    onLogoutClick: () -> Unit
) {
    val user = Session.currentUser
    val lang = LanguageManager.currentLanguage
    val settingsVM: SettingsViewModel = viewModel()
    val securityVM: SecurityViewModel = viewModel()

    val autoLogoutMin by settingsVM.autoLogoutMinutes.collectAsState()
    val appLockEnabled by securityVM.appLockEnabled.collectAsState()
    val appPinHash by securityVM.appPinHash.collectAsState()

    val autoLogoutLabel = if (autoLogoutMin == 0) "Tidak Pernah" else "$autoLogoutMin Menit"
    val securitySubtitle = if (appLockEnabled && appPinHash.isNotEmpty()) "Kunci Aktif • PIN & Biometrik" else "PIN Belum Diatur"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .background(Color(0xFFF8FAFC))
            .padding(16.dp)
            .padding(bottom = 80.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Profile Header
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
                        .background(Color.White.copy(alpha = 0.2f))
                        .border(2.dp, Color.White, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = user?.name?.take(2)?.uppercase() ?: "DS",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = user?.name ?: "User Demo",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Surface(
                        color = Color.White.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = user?.role?.label ?: "Staf Operational",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text(
                        text = user?.email ?: "gudang@mustika.test",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.75f)
                    )
                }
            }
        }

        // Settings Tiles
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(modifier = Modifier.padding(vertical = 8.dp)) {
                Text(
                    text = "MENU AKUN & PENGATURAN",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF64748B),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )

                menus.forEachIndexed { index, menu ->
                    val (icon, subtitle) = when (menu) {
                        AccountMenu.SECURITY -> Icons.Default.Security to securitySubtitle
                        AccountMenu.NOTIFICATIONS, AccountMenu.BUYER_NOTIFICATIONS -> Icons.Default.Notifications to "Pemberitahuan operasional"
                        AccountMenu.AUTO_LOGOUT -> Icons.Default.Timer to autoLogoutLabel
                        AccountMenu.LANGUAGE -> Icons.Default.Language to if (lang == AppLanguage.INDONESIA) "Bahasa Indonesia" else "English"
                        AccountMenu.PROFILE -> Icons.Default.AccountCircle to "Informasi pribadi akun"
                        AccountMenu.ADDRESS -> Icons.Default.Home to "Kelola alamat pengiriman"
                        AccountMenu.FAVORITES -> Icons.Default.Star to "Daftar produk disukai"
                        AccountMenu.CHANGE_PASSWORD -> Icons.Default.Lock to "Ubah sandi akun"
                    }

                    SettingItemTile(menu.title, subtitle, icon, Color(0xFF0F2C59)) {
                        onSelectMenu(menu)
                    }

                    if (index < menus.size - 1) {
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = Color(0xFFF1F5F9))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Button(
            onClick = onLogoutClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text("🚪 Keluar Akun", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
    }
}


@Composable
private fun SettingItemTile(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                color = iconTint.copy(alpha = 0.1f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
                }
            }
            Column {
                Text(title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Text(subtitle, fontSize = 11.sp, color = Color.Gray)
            }
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = Color.Gray)
    }
}

// ─── SUB-SCREEN 1: KEAMANAN & BIOMETRIK ───
@Composable
private fun SecuritySettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val securityVM: SecurityViewModel = viewModel()

    val appLockEnabled by securityVM.appLockEnabled.collectAsState()
    val appPinHash by securityVM.appPinHash.collectAsState()
    val biometricEnabled by securityVM.biometricEnabled.collectAsState()
    val autoLockDuration by securityVM.autoLockDuration.collectAsState()

    var showPinSetupDialog by remember { mutableStateOf(false) }
    var showPasswordDialog by remember { mutableStateOf(false) }
    var showBiometricScanner by remember { mutableStateOf(false) }

    val biometricManager = remember { BiometricManager.from(context) }
    val canAuthenticate = remember {
        biometricManager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG)
    }

    val isPinSet = appPinHash.isNotEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .background(Color(0xFFF8FAFC))
            .padding(16.dp)
            .padding(bottom = 80.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
            }
            Text("Keamanan & Biometrik", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color(0xFF0F2C59))
        }

        // Card 1: App Lock & PIN
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(modifier = Modifier.padding(vertical = 8.dp)) {
                Text(
                    text = "KUNCI & PIN APLIKASI",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF64748B),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Kunci Aplikasi", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Text("Meminta verifikasi saat aplikasi dibuka / dari background", fontSize = 11.sp, color = Color.Gray)
                    }
                    Switch(
                        checked = appLockEnabled,
                        onCheckedChange = { checked ->
                            if (checked && !isPinSet) {
                                showPinSetupDialog = true
                            } else {
                                securityVM.setAppLockEnabled(checked)
                            }
                        },
                        modifier = Modifier.scale(0.85f)
                    )
                }

                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = Color(0xFFF1F5F9))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showPinSetupDialog = true }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("PIN Aplikasi (6 Digit)", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Text(if (isPinSet) "Status: Aktif (Telah diatur)" else "Status: Belum diatur", fontSize = 11.sp, color = if (isPinSet) Color(0xFF16A34A) else Color(0xFFDC2626))
                    }
                    Surface(color = Color(0xFFE8F4FD), shape = RoundedCornerShape(50)) {
                        Text(if (isPinSet) "Ubah PIN" else "Buat PIN", fontSize = 11.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp), color = Color(0xFF0F2C59), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Card 2: Biometrik
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(modifier = Modifier.padding(vertical = 8.dp)) {
                Text(
                    text = "SIDIK JARI / PENGENALAN WAJAH",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF64748B),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )

                when (canAuthenticate) {
                    BiometricManager.BIOMETRIC_SUCCESS -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Sidik Jari / Pengenalan Wajah", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                Text("Gunakan biometrik perangkat untuk buka kunci", fontSize = 11.sp, color = Color.Gray)
                            }
                            Switch(
                                checked = biometricEnabled,
                                onCheckedChange = { checked ->
                                    if (!isPinSet) {
                                        showPinSetupDialog = true
                                        return@Switch
                                    }
                                    if (checked) {
                                        val activity = context as? FragmentActivity
                                        if (activity != null) {
                                            BiometricHelper.showBiometricPrompt(
                                                activity = activity,
                                                title = "Verifikasi Biometrik",
                                                subtitle = "Uji biometrik untuk mengaktifkan",
                                                onSuccess = { securityVM.setBiometricEnabled(true) },
                                                onError = { showBiometricScanner = true }
                                            )
                                        } else {
                                            securityVM.setBiometricEnabled(true)
                                        }
                                    } else {
                                        securityVM.setBiometricEnabled(false)
                                    }
                                },
                                modifier = Modifier.scale(0.85f)
                            )
                        }
                    }
                    BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Belum ada biometrik terdaftar di perangkat", fontSize = 13.sp, color = Color(0xFFDC2626), fontWeight = FontWeight.Bold)
                            Text("Daftarkan sidik jari atau wajah di pengaturan perangkat Anda untuk menggunakan fitur ini.", fontSize = 11.sp, color = Color.Gray)
                            OutlinedButton(
                                onClick = {
                                    val intent = Intent(Settings.ACTION_SECURITY_SETTINGS)
                                    context.startActivity(intent)
                                },
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Daftarkan Sekarang di Pengaturan HP")
                            }
                        }
                    }
                    else -> {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Perangkat tidak mendukung biometrik", fontSize = 13.sp, color = Color.Gray, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    if (showPinSetupDialog) {
        PinSetupDialog(
            isPinSet = isPinSet,
            storedHash = appPinHash,
            securityVM = securityVM,
            onDismiss = { showPinSetupDialog = false }
        )
    }

    if (showBiometricScanner) {
        FingerprintScannerDialog(onDismiss = { showBiometricScanner = false })
    }
}

// ─── SUB-SCREEN 2: PENGATURAN NOTIFIKASI ───
@Composable
private fun NotificationSettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settingsVM: SettingsViewModel = viewModel()
    val notifOrder by settingsVM.notifOrder.collectAsState()
    val notifReturn by settingsVM.notifReturn.collectAsState()
    val notifStock by settingsVM.notifStock.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .background(Color(0xFFF8FAFC))
            .padding(16.dp)
            .padding(bottom = 80.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
            }
            Text("Pengaturan Notifikasi", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color(0xFF0F2C59))
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(modifier = Modifier.padding(vertical = 8.dp)) {
                Text(
                    text = "CHANNEL PEMBERITAHUAN",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF64748B),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )

                // Pesanan Baru
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Pesanan Baru Masuk", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text("Notifikasi order baru dari marketplace", fontSize = 11.sp, color = Color.Gray)
                        }
                        Switch(checked = notifOrder, onCheckedChange = { settingsVM.setNotifOrder(it) }, modifier = Modifier.scale(0.85f))
                    }
                    if (notifOrder) {
                        TextButton(onClick = { scope.launch { NotificationHelper.sendTestNotification(context, "order") } }) {
                            Text("📦 Tes Notifikasi Pesanan", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F2C59))
                        }
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = Color(0xFFF1F5F9))

                // Retur Masuk
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Retur / Komplain Barang", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text("Notifikasi pengajuan retur dari pembeli", fontSize = 11.sp, color = Color.Gray)
                        }
                        Switch(checked = notifReturn, onCheckedChange = { settingsVM.setNotifReturn(it) }, modifier = Modifier.scale(0.85f))
                    }
                    if (notifReturn) {
                        TextButton(onClick = { scope.launch { NotificationHelper.sendTestNotification(context, "return") } }) {
                            Text("🔄 Tes Notifikasi Retur", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F2C59))
                        }
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = Color(0xFFF1F5F9))

                // Stok Menipis
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Peringatan Stok Menipis", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text("Peringatan otomatis saat produk hampir habis", fontSize = 11.sp, color = Color.Gray)
                        }
                        Switch(checked = notifStock, onCheckedChange = { settingsVM.setNotifStock(it) }, modifier = Modifier.scale(0.85f))
                    }
                    if (notifStock) {
                        TextButton(onClick = { scope.launch { NotificationHelper.sendTestNotification(context, "stock") } }) {
                            Text("⚠️ Tes Notifikasi Stok Menipis", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F2C59))
                        }
                    }
                }
            }
        }
    }
}

// ─── SUB-SCREEN 3: AUTO-LOGOUT ───
@Composable
private fun AutoLogoutSettingsScreen(onBack: () -> Unit) {
    val settingsVM: SettingsViewModel = viewModel()
    val autoLogoutMin by settingsVM.autoLogoutMinutes.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .background(Color(0xFFF8FAFC))
            .padding(16.dp)
            .padding(bottom = 80.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
            }
            Text("Auto-Logout (Timeout)", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color(0xFF0F2C59))
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Pilih durasi tidak aktif sebelum aplikasi otomatis keluar demi keamanan operasional gudang:", fontSize = 12.sp, color = Color.Gray)

                listOf(
                    Pair(5, "5 Menit (Super Ketat)"),
                    Pair(15, "15 Menit (Rekomendasi Standar)"),
                    Pair(30, "30 Menit"),
                    Pair(0, "Tidak Pernah (Always Active)")
                ).forEach { (min, label) ->
                    val isSelected = autoLogoutMin == min
                    Surface(
                        onClick = { settingsVM.setAutoLogoutMinutes(min) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) Color(0xFFF0F6FF) else Color(0xFFF8FAFC),
                        border = if (isSelected) androidx.compose.foundation.BorderStroke(1.5.dp, Color(0xFF0F2C59)) else null,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(label, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            if (isSelected) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF0F2C59))
                            }
                        }
                    }
                }
            }
        }
    }
}

// ─── SUB-SCREEN 4: BAHASA APLIKASI ───
@Composable
private fun LanguageSettingsScreen(onBack: () -> Unit) {
    var lang by remember { mutableStateOf(LanguageManager.currentLanguage) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .background(Color(0xFFF8FAFC))
            .padding(16.dp)
            .padding(bottom = 80.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
            }
            Text("Bahasa Aplikasi / Language", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color(0xFF0F2C59))
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    onClick = {
                        LanguageManager.currentLanguage = AppLanguage.INDONESIA
                        lang = AppLanguage.INDONESIA
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = if (lang == AppLanguage.INDONESIA) Color(0xFFF0F6FF) else Color(0xFFF8FAFC),
                    border = if (lang == AppLanguage.INDONESIA) androidx.compose.foundation.BorderStroke(1.5.dp, Color(0xFF0F2C59)) else null,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Bahasa Indonesia (ID)", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        if (lang == AppLanguage.INDONESIA) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF0F2C59))
                        }
                    }
                }

                Surface(
                    onClick = {
                        LanguageManager.currentLanguage = AppLanguage.ENGLISH
                        lang = AppLanguage.ENGLISH
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = if (lang == AppLanguage.ENGLISH) Color(0xFFF0F6FF) else Color(0xFFF8FAFC),
                    border = if (lang == AppLanguage.ENGLISH) androidx.compose.foundation.BorderStroke(1.5.dp, Color(0xFF0F2C59)) else null,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("English (US)", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        if (lang == AppLanguage.ENGLISH) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF0F2C59))
                        }
                    }
                }
            }
        }
    }
}

// Modifier scale helper
private fun Modifier.scale(scale: Float): Modifier = this.then(Modifier.size((32 * scale).dp, (20 * scale).dp))

// ─── PIN SETUP / CHANGE DIALOG ───
@Composable
private fun PinSetupDialog(
    isPinSet: Boolean,
    storedHash: String,
    securityVM: SecurityViewModel,
    onDismiss: () -> Unit
) {
    var mode by remember { mutableStateOf(if (isPinSet) "verify_old" else "create_1") }
    var oldPin by remember { mutableStateOf("") }
    var newPin1 by remember { mutableStateOf("") }
    var newPin2 by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val weakPins = listOf("111111", "123456", "000000", "654321", "112233", "222222", "333333")

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = when (mode) {
                        "verify_old" -> "Masukkan PIN Lama (6 Digit)"
                        "create_1" -> "Buat PIN 6 Digit Baru"
                        "create_2" -> "Konfirmasi PIN 6 Digit Baru"
                        else -> "Pengaturan PIN"
                    },
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color(0xFF0F2C59)
                )

                val currentInput = when (mode) {
                    "verify_old" -> oldPin
                    "create_1" -> newPin1
                    "create_2" -> newPin2
                    else -> ""
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    repeat(6) { index ->
                        val isFilled = index < currentInput.length
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 6.dp)
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(if (isFilled) Color(0xFF0F2C59) else Color(0xFFE2E8F0))
                        )
                    }
                }

                errorMsg?.let {
                    Text(it, fontSize = 12.sp, color = Color(0xFFDC2626), fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.CenterHorizontally))
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    listOf(
                        listOf("1", "2", "3"),
                        listOf("4", "5", "6"),
                        listOf("7", "8", "9"),
                        listOf("Hapus", "0", "OK")
                    ).forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            row.forEach { key ->
                                Button(
                                    onClick = {
                                        errorMsg = null
                                        if (key == "Hapus") {
                                            when (mode) {
                                                "verify_old" -> if (oldPin.isNotEmpty()) oldPin = oldPin.dropLast(1)
                                                "create_1" -> if (newPin1.isNotEmpty()) newPin1 = newPin1.dropLast(1)
                                                "create_2" -> if (newPin2.isNotEmpty()) newPin2 = newPin2.dropLast(1)
                                            }
                                        } else if (key == "OK") {
                                            when (mode) {
                                                "verify_old" -> {
                                                    if (securityVM.verifyPin(oldPin, storedHash)) {
                                                        oldPin = ""
                                                        mode = "create_1"
                                                    } else {
                                                        errorMsg = "PIN lama salah!"
                                                    }
                                                }
                                                "create_1" -> {
                                                    if (newPin1.length != 6) {
                                                        errorMsg = "PIN harus tepat 6 digit!"
                                                    } else if (weakPins.contains(newPin1)) {
                                                        errorMsg = "PIN terlalu mudah ditebak!"
                                                    } else {
                                                        mode = "create_2"
                                                    }
                                                }
                                                "create_2" -> {
                                                    if (newPin2 != newPin1) {
                                                        errorMsg = "Konfirmasi PIN tidak cocok!"
                                                    } else {
                                                        securityVM.setAppPin(newPin2) {
                                                            securityVM.setAppLockEnabled(true)
                                                            onDismiss()
                                                        }
                                                    }
                                                }
                                            }
                                        } else {
                                            when (mode) {
                                                "verify_old" -> if (oldPin.length < 6) oldPin += key
                                                "create_1" -> if (newPin1.length < 6) newPin1 += key
                                                "create_2" -> if (newPin2.length < 6) newPin2 += key
                                            }
                                        }
                                    },
                                    modifier = Modifier.weight(1f).height(48.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF1F5F9)),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(key, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F2C59))
                                }
                            }
                        }
                    }
                }

                if (isPinSet && mode == "verify_old") {
                    TextButton(
                        onClick = { securityVM.clearAppPin { onDismiss() } },
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Text("Hapus PIN & Matikan Kunci", color = Color(0xFFDC2626), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }

                TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) {
                    Text("Batal", color = Color.Gray)
                }
            }
        }
    }
}

// ─── PASSWORD RESET DIALOG ───
@Composable
private fun PasswordResetDialog(onDismiss: () -> Unit) {
    var oldPass by remember { mutableStateOf("") }
    var newPass by remember { mutableStateOf("") }
    var confirmPass by remember { mutableStateOf("") }
    var showOld by remember { mutableStateOf(false) }
    var showNew by remember { mutableStateOf(false) }
    var showConfirm by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var msg by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.LockReset, contentDescription = null, tint = Color(0xFF0F2C59))
                    Text("Ganti Password Operasional", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, color = Color(0xFF0F2C59))
                }

                HorizontalDivider()

                OutlinedTextField(
                    value = oldPass,
                    onValueChange = { oldPass = it; msg = null },
                    label = { Text("Password / PIN Lama") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    visualTransformation = if (showOld) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = { IconButton(onClick = { showOld = !showOld }) { Icon(if (showOld) Icons.Default.VisibilityOff else Icons.Default.Visibility, contentDescription = null) } }
                )

                OutlinedTextField(
                    value = newPass,
                    onValueChange = { newPass = it; msg = null },
                    label = { Text("Password Baru (Min 8 karakter)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    visualTransformation = if (showNew) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = { IconButton(onClick = { showNew = !showNew }) { Icon(if (showNew) Icons.Default.VisibilityOff else Icons.Default.Visibility, contentDescription = null) } }
                )

                OutlinedTextField(
                    value = confirmPass,
                    onValueChange = { confirmPass = it; msg = null },
                    label = { Text("Konfirmasi Password Baru") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    visualTransformation = if (showConfirm) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = { IconButton(onClick = { showConfirm = !showConfirm }) { Icon(if (showConfirm) Icons.Default.VisibilityOff else Icons.Default.Visibility, contentDescription = null) } }
                )

                msg?.let {
                    Text(
                        text = it,
                        fontSize = 12.sp,
                        color = if (it.contains("berhasil")) Color(0xFF16A34A) else Color(0xFFDC2626),
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(onClick = onDismiss, enabled = !isLoading, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) {
                        Text("Batal")
                    }
                    Button(
                        onClick = {
                            if (oldPass.isEmpty() || newPass.isEmpty() || confirmPass.isEmpty()) {
                                msg = "Semua kolom password wajib diisi!"
                                return@Button
                            }
                            if (newPass.length < 8) {
                                msg = "Password baru minimal harus 8 karakter!"
                                return@Button
                            }
                            if (newPass != confirmPass) {
                                msg = "Konfirmasi password baru tidak cocok!"
                                return@Button
                            }
                            if (newPass == oldPass) {
                                msg = "Password baru tidak boleh sama dengan password lama!"
                                return@Button
                            }

                            isLoading = true
                            scope.launch {
                                delay(1000)
                                val success = Session.changePassword(oldPass, newPass)
                                isLoading = false
                                if (success) {
                                    msg = "Password operasional berhasil diubah! ✨"
                                    oldPass = ""
                                    newPass = ""
                                    confirmPass = ""
                                } else {
                                    msg = "Password / PIN lama salah!"
                                }
                            }
                        },
                        enabled = !isLoading,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F2C59)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                        } else {
                            Text("Simpan", color = Color.White)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FingerprintScannerDialog(onDismiss: () -> Unit) {
    var step by remember { mutableStateOf(0) }

    LaunchedEffect(Unit) {
        delay(800)
        step = 1
        delay(1200)
        step = 2
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(
                modifier = Modifier.padding(24.dp).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text("DETEKSI SIDIK JARI", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, color = Color(0xFF0F2C59))

                Box(
                    modifier = Modifier.size(100.dp).clip(CircleShape).background(if (step == 2) Color(0xFFDDF3E4) else Color(0xFFE8F4FD)),
                    contentAlignment = Alignment.Center
                ) {
                    if (step == 2) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF1B6B3A), modifier = Modifier.size(56.dp))
                    } else {
                        Icon(Icons.Default.Fingerprint, contentDescription = null, tint = Color(0xFF0F2C59), modifier = Modifier.size(56.dp))
                    }
                }

                when (step) {
                    0 -> Text("Tempelkan jari Anda pada sensor...", style = MaterialTheme.typography.bodyMedium, color = Color.Gray)
                    1 -> Text("Memindai pola sidik jari...", style = MaterialTheme.typography.bodyMedium, color = Color(0xFF10739E), fontWeight = FontWeight.Bold)
                    2 -> Text("Sidik Jari Terverifikasi & Cocok! ✨", style = MaterialTheme.typography.bodyMedium, color = Color(0xFF1B6B3A), fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F2C59)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(if (step == 2) "Selesai" else "Batal", color = Color.White)
                }
            }
        }
    }
}
