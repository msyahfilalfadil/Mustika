package com.example.mustika.ui.login

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.fragment.app.FragmentActivity
import com.example.mustika.utils.BiometricHelper
import androidx.compose.material.icons.filled.NightlightRound
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import com.example.mustika.data.ProductRemoteRepository
import com.example.mustika.data.ServerConfig
import androidx.compose.material.icons.filled.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mustika.R
import com.example.mustika.data.OrderItem
import com.example.mustika.data.OrderRepository
import com.example.mustika.data.Role
import com.example.mustika.data.Session
import com.example.mustika.data.User

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(onLoginSuccess: (User) -> Unit) {
    val focusManager = LocalFocusManager.current

    var email by remember { mutableStateOf("gudang@mustika.test") }
    var password by remember { mutableStateOf("password") }
    var rememberMe by remember { mutableStateOf(true) }
    var isPasswordVisible by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showQuickRoleSheet by remember { mutableStateOf(false) }
    var showSimulationSheet by remember { mutableStateOf(false) }
    var isDarkModeDemo by remember { mutableStateOf(false) }
    var showServerSettingsDialog by remember { mutableStateOf(false) }
    var currentServerUrl by remember { mutableStateOf(ServerConfig.DEFAULT_URL) }
    var testConnectionResult by remember { mutableStateOf<String?>(null) }
    var isTestingConnection by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        currentServerUrl = ServerConfig.getBaseUrl(context)
    }

    fun handleLogin() {
        focusManager.clearFocus()
        val err = Session.login(email, password)
        if (err == null && Session.currentUser != null) {
            onLoginSuccess(Session.currentUser!!)
        } else {
            errorMessage = err ?: "Login gagal. Silakan periksa kembali."
        }
    }

    // Palette Colors matching Neumorphic UI
    val bgColor = Color(0xFFF1F5F9)
    val textPrimary = Color(0xFF0F1E36)
    val textSecondary = Color(0xFF6B7C93)
    val brandBlue = Color(0xFF1F66FF)
    val brandBlueDark = Color(0xFF144EC9)
    val inputBorderColor = Color(0xFFE2EAF2)
    val shadowAmbient = Color(0xFFC7D6E6)
    val shadowSpot = Color(0xFFA5BAD2)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
    ) {
        // Decorative Neumorphic background circles / waves
        NeumorphicBackgroundDecor()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 28.dp, vertical = 24.dp)
                .safeDrawingPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Bar with Server Settings & Moon
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .shadow(
                            elevation = 8.dp,
                            shape = CircleShape,
                            ambientColor = shadowAmbient,
                            spotColor = shadowSpot
                        )
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(Color.White, Color(0xFFE6EEF8))
                            )
                        )
                        .border(1.5.dp, Color.White, CircleShape)
                        .clickable { showServerSettingsDialog = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Alamat Server",
                        tint = textPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .shadow(
                            elevation = 8.dp,
                            shape = CircleShape,
                            ambientColor = shadowAmbient,
                            spotColor = shadowSpot
                        )
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(Color.White, Color(0xFFE6EEF8))
                            )
                        )
                        .border(1.5.dp, Color.White, CircleShape)
                        .clickable { isDarkModeDemo = !isDarkModeDemo },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.NightlightRound,
                        contentDescription = "Theme Toggle",
                        tint = if (isDarkModeDemo) brandBlue else textPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Logo Box Container (Keep the logo the same as requested!)
            Box(
                modifier = Modifier
                    .size(112.dp)
                    .shadow(
                        elevation = 14.dp,
                        shape = RoundedCornerShape(32.dp),
                        ambientColor = shadowAmbient,
                        spotColor = shadowSpot
                    )
                    .clip(RoundedCornerShape(32.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.White, Color(0xFFEDF4FC))
                        )
                    )
                    .border(2.dp, Color.White, RoundedCornerShape(32.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "MMA",
                    color = Color(0xFF0F2C59),
                    fontWeight = FontWeight.Bold,
                    fontSize = 24.sp
                )
            }

            Spacer(modifier = Modifier.height(28.dp))

            // Titles
            Text(
                text = "Welcome Back",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 28.sp,
                    color = textPrimary
                )
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Sign in to continue",
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 13.sp,
                    letterSpacing = 2.sp,
                    color = textSecondary,
                    fontWeight = FontWeight.Normal
                )
            )

            Spacer(modifier = Modifier.height(30.dp))

            // Input 1: Username or Email (Pill Shape Neumorphic)
            NeumorphicInputField(
                value = email,
                onValueChange = {
                    email = it
                    errorMessage = null
                },
                placeholder = "Username or Email",
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = "User",
                        tint = textSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Next
                )
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Input 2: Password (Pill Shape Neumorphic)
            NeumorphicInputField(
                value = password,
                onValueChange = {
                    password = it
                    errorMessage = null
                },
                placeholder = "Password",
                isPassword = true,
                isPasswordVisible = isPasswordVisible,
                onTogglePasswordVisibility = { isPasswordVisible = !isPasswordVisible },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "Password",
                        tint = textSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { handleLogin() })
            )

            // Error Message
            AnimatedVisibility(visible = errorMessage != null) {
                errorMessage?.let {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp),
                        color = Color(0xFFFFECEC),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = it,
                            color = Color(0xFFD32F2F),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Remember Me & Forgot Password Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Remember Me Checkbox
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { rememberMe = !rememberMe }
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .shadow(
                                elevation = if (rememberMe) 4.dp else 2.dp,
                                shape = RoundedCornerShape(6.dp),
                                spotColor = if (rememberMe) brandBlue else shadowSpot
                            )
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (rememberMe) brandBlue else Color.White)
                            .border(
                                1.5.dp,
                                if (rememberMe) brandBlue else inputBorderColor,
                                RoundedCornerShape(6.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (rememberMe) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Checked",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Text(
                        text = "Remember Me",
                        fontSize = 13.sp,
                        color = textPrimary,
                        fontWeight = FontWeight.Medium
                    )
                }

                // Forgot Password Button
                Text(
                    text = "Forgot Password?",
                    fontSize = 13.sp,
                    color = brandBlue,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable {
                        errorMessage = "Hubungi Admin/Owner untuk mereset kata sandi (Default: 'password')"
                    }
                )
            }

            Spacer(modifier = Modifier.height(28.dp))

            // Login Button (Gradient Blue Pill with circular Arrow)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .shadow(
                        elevation = 12.dp,
                        shape = RoundedCornerShape(50),
                        spotColor = brandBlue.copy(alpha = 0.5f),
                        ambientColor = brandBlue.copy(alpha = 0.2f)
                    )
                    .clip(RoundedCornerShape(50))
                    .background(
                        Brush.horizontalGradient(
                            listOf(brandBlue, brandBlueDark)
                        )
                    )
                    .clickable { handleLogin() },
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Spacer for centering title
                    Spacer(modifier = Modifier.size(38.dp))

                    Text(
                        text = "Login",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )

                    // Circular Indicator with Arrow
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Submit",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Biometric Login Button (Fingerprint & Face ID)
            var showBiometricModal by remember { mutableStateOf(false) }
            val context = androidx.compose.ui.platform.LocalContext.current
            OutlinedCard(
                onClick = {
                    val activity = context as? FragmentActivity
                    if (activity != null && BiometricHelper.isBiometricAvailable(context)) {
                        BiometricHelper.showBiometricPrompt(
                            activity = activity,
                            title = "Login Biometrik MMA Ops",
                            subtitle = "Sidik Jari (Fingerprint) / Face ID",
                            onSuccess = {
                                if (email.isBlank()) email = "gudang@mustika.test"
                                if (password.isBlank()) password = "password"
                                handleLogin()
                            },
                            onError = {
                                showBiometricModal = true
                            }
                        )
                    } else {
                        showBiometricModal = true
                    }
                },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(50),
                colors = CardDefaults.outlinedCardColors(containerColor = Color(0xFFF1F5F9))
            ) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Fingerprint,
                        contentDescription = "Fingerprint",
                        tint = brandBlue,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Login dengan Sidik Jari / Face ID",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = brandBlue
                    )
                }
            }

            if (showBiometricModal) {
                BiometricScannerLoginDialog(
                    onSuccess = {
                        showBiometricModal = false
                        if (email.isBlank()) email = "gudang@mustika.test"
                        if (password.isBlank()) password = "password"
                        handleLogin()
                    },
                    onDismiss = { showBiometricModal = false }
                )
            }

            Spacer(modifier = Modifier.height(30.dp))

            // Divider: — OR CONTINUE WITH —
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HorizontalDivider(
                    modifier = Modifier.weight(1f),
                    color = Color(0xFFCAD7E5),
                    thickness = 1.dp
                )

                Text(
                    text = "OR CONTINUE WITH",
                    modifier = Modifier.padding(horizontal = 12.dp),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        letterSpacing = 1.5.sp,
                        color = Color(0xFF7E8E9F),
                        fontWeight = FontWeight.SemiBold
                    )
                )

                HorizontalDivider(
                    modifier = Modifier.weight(1f),
                    color = Color(0xFFCAD7E5),
                    thickness = 1.dp
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Social / Portal Quick Access Buttons (3 soft neumorphic tiles)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 1. Google Button
                NeumorphicSquareTile(
                    onClick = {
                        email = "gudang@mustika.test"
                        password = "password"
                        handleLogin()
                    }
                ) {
                    GoogleLogo(modifier = Modifier.size(24.dp))
                }

                Spacer(modifier = Modifier.width(20.dp))

                // 2. Discord / Quick Staff Role Selector
                NeumorphicSquareTile(
                    onClick = { showQuickRoleSheet = true }
                ) {
                    DiscordLogo(modifier = Modifier.size(24.dp))
                }

                Spacer(modifier = Modifier.width(20.dp))

                // 3. Facebook / Order Simulation Portal
                NeumorphicSquareTile(
                    onClick = { showSimulationSheet = true }
                ) {
                    FacebookLogo(modifier = Modifier.size(24.dp))
                }
            }

            Spacer(modifier = Modifier.height(36.dp))

            // Footer Tagline
            Text(
                text = "PLAY   •   COMPETE   •   GROW TOGETHER",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    letterSpacing = 2.sp,
                    color = Color(0xFF8897A9),
                    fontWeight = FontWeight.Medium
                )
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Corner decorative note
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "MORE\nTHAN\nA SYSTEM",
                        fontSize = 9.sp,
                        lineHeight = 11.sp,
                        letterSpacing = 1.sp,
                        color = Color(0xFF9AAABF),
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.End
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .width(18.dp)
                            .height(2.dp)
                            .background(Color(0xFF9AAABF), RoundedCornerShape(1.dp))
                    )
                }
            }
        }
    }

    // Modal Bottom Sheet: Quick Role Demo Selector (Gudang, Marketplace, Owner)
    if (showQuickRoleSheet) {
        ModalBottomSheet(
            onDismissRequest = { showQuickRoleSheet = false },
            containerColor = Color.White
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Pilih Akun Demo Staf (PBL)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = textPrimary
                )
                Text(
                    text = "Pilih salah satu peran di bawah untuk otomatis mengisi form login:",
                    style = MaterialTheme.typography.bodySmall,
                    color = textSecondary
                )

                QuickRoleItem(
                    roleName = "Admin Gudang (Kirim & Fisik)",
                    userEmail = "gudang@mustika.test",
                    badge = "Warehouse Ops",
                    badgeColor = Color(0xFF1E88E5)
                ) {
                    email = "gudang@mustika.test"
                    password = "password"
                    showQuickRoleSheet = false
                }

                QuickRoleItem(
                    roleName = "Admin Marketplace (Validasi Order)",
                    userEmail = "marketplace@mustika.test",
                    badge = "Marketplace Sync",
                    badgeColor = Color(0xFFFB8C00)
                ) {
                    email = "marketplace@mustika.test"
                    password = "password"
                    showQuickRoleSheet = false
                }

                QuickRoleItem(
                    roleName = "Owner / Lead (Audit & Rekonsiliasi)",
                    userEmail = "owner@mustika.test",
                    badge = "Executive",
                    badgeColor = Color(0xFF43A047)
                ) {
                    email = "owner@mustika.test"
                    password = "password"
                    showQuickRoleSheet = false
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showServerSettingsDialog) {
        AlertDialog(
            onDismissRequest = { showServerSettingsDialog = false },
            title = { Text("Pengaturan Alamat Server", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Masukkan Base URL API XAMPP (mma_api):", fontSize = 12.sp, color = Color.Gray)
                    OutlinedTextField(
                        value = currentServerUrl,
                        onValueChange = { currentServerUrl = it },
                        label = { Text("Base URL Server") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    testConnectionResult?.let { res ->
                        Surface(
                            color = if (res.startsWith("Berhasil")) Color(0xFFDDF3E4) else Color(0xFFFEE2E2),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(res, color = if (res.startsWith("Berhasil")) Color(0xFF16A34A) else Color(0xFF991B1B), fontSize = 11.sp, modifier = Modifier.padding(8.dp))
                        }
                    }
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            isTestingConnection = true
                            testConnectionResult = "Menguji koneksi..."
                            scope.launch(Dispatchers.IO) {
                                try {
                                    ServerConfig.setBaseUrl(context, currentServerUrl)
                                    val result = ProductRemoteRepository.fetchProducts(context)
                                    withContext(Dispatchers.Main) {
                                        isTestingConnection = false
                                        if (result.isSuccess) {
                                            testConnectionResult = "Berhasil! Terhubung ke server (${result.getOrNull()?.size ?: 0} produk ditemukan)."
                                        } else {
                                            testConnectionResult = "Gagal: ${result.exceptionOrNull()?.localizedMessage}"
                                        }
                                    }
                                } catch (e: Exception) {
                                    withContext(Dispatchers.Main) {
                                        isTestingConnection = false
                                        testConnectionResult = "Gagal: ${e.localizedMessage}"
                                    }
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        if (isTestingConnection) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White)
                        } else {
                            Text("Tes Koneksi", color = Color.White)
                        }
                    }
                    Button(
                        onClick = {
                            scope.launch {
                                ServerConfig.setBaseUrl(context, currentServerUrl)
                                showServerSettingsDialog = false
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F2C59)),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Simpan", color = Color.White)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showServerSettingsDialog = false }) { Text("Batal") }
            }
        )
    }

    // Modal Bottom Sheet: Simulasi Order Marketplace (Shopee/Tokopedia/TikTok)
    if (showSimulationSheet) {
        var selectedMarketplace by remember { mutableStateOf("Shopee") }
        var simCustomer by remember { mutableStateOf("Budi Pembeli") }
        var simProductIndex by remember { mutableStateOf(0) }
        var simSuccessMsg by remember { mutableStateOf<String?>(null) }
        val products = OrderRepository.products

        ModalBottomSheet(
            onDismissRequest = { showSimulationSheet = false },
            containerColor = Color.White
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Simulasi Pesanan Marketplace",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = textPrimary
                    )
                    IconButton(onClick = { showSimulationSheet = false }) {
                        Icon(Icons.Default.Close, contentDescription = "Tutup")
                    }
                }

                Text(
                    text = "Buat pesanan simulasi baru agar langsung masuk ke dashboard Marketplace & Admin Gudang.",
                    style = MaterialTheme.typography.bodySmall,
                    color = textSecondary
                )

                Text("Pilih Sumber Marketplace:", fontWeight = FontWeight.Medium, fontSize = 13.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Shopee", "Tokopedia", "TikTok Shop").forEach { m ->
                        FilterChip(
                            selected = selectedMarketplace == m,
                            onClick = { selectedMarketplace = m },
                            label = { Text(m) }
                        )
                    }
                }

                OutlinedTextField(
                    value = simCustomer,
                    onValueChange = { simCustomer = it },
                    label = { Text("Nama Pembeli") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )

                Text("Pilih Produk:", fontWeight = FontWeight.Medium, fontSize = 13.sp)
                products.forEachIndexed { index, product ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { simProductIndex = index },
                        color = if (simProductIndex == index) Color(0xFFF0F6FF) else Color(0xFFFAFAFA),
                        shape = RoundedCornerShape(10.dp),
                        border = borderStrokeOrNull(simProductIndex == index, brandBlue)
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = simProductIndex == index,
                                onClick = { simProductIndex = index }
                            )
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(product.name, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                Text("Rp ${product.price} · Stok: ${product.stock}", fontSize = 12.sp, color = textSecondary)
                            }
                        }
                    }
                }

                simSuccessMsg?.let {
                    Text(it, color = Color(0xFF2E7D32), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }

                Button(
                    onClick = {
                        if (simCustomer.isBlank()) return@Button
                        val p = products.getOrNull(simProductIndex) ?: products[0]
                        val newOrder = OrderRepository.createOrder(
                            customerName = "${simCustomer.trim()} ($selectedMarketplace)",
                            courier = "SPX Standard",
                            items = listOf(OrderItem(p.name, 1, p.price)),
                            rackLocation = "Rak A-03"
                        )
                        simSuccessMsg = "Sukses! Order #${newOrder.orderSn} berhasil disimulasikan."
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = brandBlue),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Kirim Simulasi Order", color = Color.White, fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun BiometricScannerLoginDialog(onSuccess: () -> Unit, onDismiss: () -> Unit) {
    var step by remember { mutableStateOf(0) }

    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(600)
        step = 1
        kotlinx.coroutines.delay(1000)
        step = 2
        kotlinx.coroutines.delay(500)
        onSuccess()
    }

    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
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
                Text("AUTENTIKASI BIOMETRIK MMA", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, color = Color(0xFF0F2C59))

                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .clip(CircleShape)
                        .background(if (step == 2) Color(0xFFDDF3E4) else Color(0xFFE8F4FD)),
                    contentAlignment = Alignment.Center
                ) {
                    if (step == 2) {
                        Icon(Icons.Default.Check, contentDescription = null, tint = Color(0xFF1B6B3A), modifier = Modifier.size(52.dp))
                    } else {
                        Icon(Icons.Default.Fingerprint, contentDescription = null, tint = Color(0xFF0F2C59), modifier = Modifier.size(52.dp))
                    }
                }

                when (step) {
                    0 -> Text("Menghubungkan sensor sidik jari / Face ID...", style = MaterialTheme.typography.bodyMedium, color = Color.Gray)
                    1 -> Text("Memindai sidik jari & struktur wajah...", style = MaterialTheme.typography.bodyMedium, color = Color(0xFF10739E), fontWeight = FontWeight.Bold)
                    2 -> Text("Verifikasi Berhasil! Masuk ke sistem...", style = MaterialTheme.typography.bodyMedium, color = Color(0xFF1B6B3A), fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F2C59)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Batal", color = Color.White)
                }
            }
        }
    }
}

// Helper border stroke
private fun borderStrokeOrNull(isSelected: Boolean, color: Color) =
    if (isSelected) androidx.compose.foundation.BorderStroke(1.5.dp, color) else null

// Neumorphic Input Field
@Composable
private fun NeumorphicInputField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    leadingIcon: @Composable () -> Unit,
    isPassword: Boolean = false,
    isPasswordVisible: Boolean = false,
    onTogglePasswordVisibility: (() -> Unit)? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default
) {
    val textPrimary = Color(0xFF0F1E36)
    val textPlaceholder = Color(0xFF8E9EAF)
    val inputBorderColor = Color(0xFFE2EAF2)
    val shadowAmbient = Color(0xFFD4E1EF)
    val shadowSpot = Color(0xFFBDD0E4)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .shadow(
                elevation = 6.dp,
                shape = RoundedCornerShape(50),
                ambientColor = shadowAmbient,
                spotColor = shadowSpot
            )
            .clip(RoundedCornerShape(50))
            .background(Color.White)
            .border(1.2.dp, inputBorderColor, RoundedCornerShape(50))
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            leadingIcon()

            Spacer(modifier = Modifier.width(14.dp))

            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        color = textPlaceholder,
                        fontSize = 14.sp
                    )
                }

                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        color = textPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    cursorBrush = SolidColor(Color(0xFF1F66FF)),
                    visualTransformation = if (isPassword && !isPasswordVisible) PasswordVisualTransformation() else VisualTransformation.None,
                    keyboardOptions = keyboardOptions,
                    keyboardActions = keyboardActions,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (isPassword && onTogglePasswordVisibility != null) {
                IconButton(
                    onClick = onTogglePasswordVisibility,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = if (isPasswordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                        contentDescription = "Toggle visibility",
                        tint = Color(0xFF8E9EAF),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

// Neumorphic Square Tile (For Social and Portal Buttons)
@Composable
private fun NeumorphicSquareTile(
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    val shadowAmbient = Color(0xFFCAD8E8)
    val shadowSpot = Color(0xFFA6BDD5)

    Box(
        modifier = Modifier
            .size(56.dp)
            .shadow(
                elevation = 8.dp,
                shape = RoundedCornerShape(18.dp),
                ambientColor = shadowAmbient,
                spotColor = shadowSpot
            )
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color.White, Color(0xFFEEF5FD))
                )
            )
            .border(1.5.dp, Color.White, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

// Background soft organic 3D shapes decor
@Composable
private fun NeumorphicBackgroundDecor() {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val width = size.width
        val height = size.height

        // Top-left soft embossed circle ring
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFE4EDF7), Color(0xFFF1F5F9)),
                center = Offset(0f, height * 0.12f),
                radius = width * 0.42f
            ),
            radius = width * 0.42f,
            center = Offset(0f, height * 0.12f)
        )

        drawCircle(
            color = Color.White.copy(alpha = 0.7f),
            radius = width * 0.35f,
            center = Offset(0f, height * 0.12f),
            style = Stroke(width = 6f)
        )

        // Top-right soft outer circle
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFE0EBF7), Color(0xFFF1F5F9)),
                center = Offset(width * 1.05f, height * 0.28f),
                radius = width * 0.25f
            ),
            radius = width * 0.25f,
            center = Offset(width * 1.05f, height * 0.28f)
        )

        // Bottom-right soft organic wave
        val path = Path().apply {
            moveTo(width * 0.65f, height)
            cubicTo(
                width * 0.75f, height * 0.88f,
                width * 0.95f, height * 0.85f,
                width, height * 0.82f
            )
            lineTo(width, height)
            close()
        }
        drawPath(
            path = path,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFE3EDF8), Color(0xFFEFF5FA)),
                start = Offset(width * 0.7f, height * 0.85f),
                end = Offset(width, height)
            )
        )
        drawPath(
            path = path,
            color = Color.White.copy(alpha = 0.8f),
            style = Stroke(width = 4f)
        )
    }
}

// Quick Role Select Item inside BottomSheet
@Composable
private fun QuickRoleItem(
    roleName: String,
    userEmail: String,
    badge: String,
    badgeColor: Color,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFFF8FAFC),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0))
    ) {
        Row(
            modifier = Modifier
                .padding(14.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(roleName, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A), fontSize = 14.sp)
                Text(userEmail, color = Color(0xFF64748B), fontSize = 12.sp)
            }
            Surface(
                color = badgeColor.copy(alpha = 0.12f),
                shape = RoundedCornerShape(50)
            ) {
                Text(
                    text = badge,
                    color = badgeColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

// Custom Drawn Brand Logos for Google, Discord, and Facebook
@Composable
private fun GoogleLogo(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Colorful Google 'G' styling
        val strokeWidth = w * 0.18f
        val radius = (w - strokeWidth) / 2f
        val center = Offset(w / 2f, h / 2f)

        // Blue right-top & horizontal bar
        drawArc(
            color = Color(0xFF4285F4),
            startAngle = 0f,
            sweepAngle = -65f,
            useCenter = false,
            topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f),
            size = Size(radius * 2, radius * 2),
            style = Stroke(width = strokeWidth)
        )

        // Red top
        drawArc(
            color = Color(0xFFEA4335),
            startAngle = -65f,
            sweepAngle = -105f,
            useCenter = false,
            topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f),
            size = Size(radius * 2, radius * 2),
            style = Stroke(width = strokeWidth)
        )

        // Yellow left
        drawArc(
            color = Color(0xFFFBBC05),
            startAngle = -170f,
            sweepAngle = -75f,
            useCenter = false,
            topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f),
            size = Size(radius * 2, radius * 2),
            style = Stroke(width = strokeWidth)
        )

        // Green bottom
        drawArc(
            color = Color(0xFF34A853),
            startAngle = 45f,
            sweepAngle = 70f,
            useCenter = false,
            topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f),
            size = Size(radius * 2, radius * 2),
            style = Stroke(width = strokeWidth)
        )

        // Horizontal bar of G
        drawRect(
            color = Color(0xFF4285F4),
            topLeft = Offset(w * 0.45f, h * 0.42f),
            size = Size(w * 0.5f, strokeWidth)
        )
    }
}

@Composable
private fun DiscordLogo(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val discordColor = Color(0xFF5865F2)

        // Discord controller body
        val path = Path().apply {
            moveTo(w * 0.15f, h * 0.3f)
            cubicTo(w * 0.35f, h * 0.22f, w * 0.65f, h * 0.22f, w * 0.85f, h * 0.3f)
            cubicTo(w * 0.95f, h * 0.5f, w * 0.92f, h * 0.75f, w * 0.85f, h * 0.85f)
            lineTo(w * 0.75f, h * 0.75f)
            cubicTo(w * 0.6f, h * 0.82f, w * 0.4f, h * 0.82f, w * 0.25f, h * 0.75f)
            lineTo(w * 0.15f, h * 0.85f)
            cubicTo(w * 0.08f, h * 0.75f, w * 0.05f, h * 0.5f, w * 0.15f, h * 0.3f)
            close()
        }
        drawPath(path = path, color = discordColor, style = Fill)

        // Eyes
        drawCircle(color = Color.White, radius = w * 0.08f, center = Offset(w * 0.36f, h * 0.52f))
        drawCircle(color = Color.White, radius = w * 0.08f, center = Offset(w * 0.64f, h * 0.52f))
    }
}

@Composable
private fun FacebookLogo(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val fbColor = Color(0xFF1877F2)

        drawCircle(color = fbColor, radius = w / 2f, center = Offset(w / 2f, h / 2f))

        // 'f' character path
        val path = Path().apply {
            moveTo(w * 0.58f, h * 0.92f)
            lineTo(w * 0.58f, h * 0.55f)
            lineTo(w * 0.72f, h * 0.55f)
            lineTo(w * 0.75f, h * 0.40f)
            lineTo(w * 0.58f, h * 0.40f)
            lineTo(w * 0.58f, h * 0.30f)
            cubicTo(w * 0.58f, h * 0.23f, w * 0.62f, h * 0.20f, w * 0.70f, h * 0.20f)
            lineTo(w * 0.76f, h * 0.20f)
            lineTo(w * 0.76f, h * 0.08f)
            cubicTo(w * 0.68f, h * 0.07f, w * 0.57f, h * 0.07f, w * 0.50f, h * 0.14f)
            cubicTo(w * 0.43f, h * 0.21f, w * 0.43f, h * 0.31f, w * 0.43f, h * 0.40f)
            lineTo(w * 0.30f, h * 0.40f)
            lineTo(w * 0.30f, h * 0.55f)
            lineTo(w * 0.43f, h * 0.55f)
            lineTo(w * 0.43f, h * 0.92f)
            close()
        }
        drawPath(path = path, color = Color.White, style = Fill)
    }
}
