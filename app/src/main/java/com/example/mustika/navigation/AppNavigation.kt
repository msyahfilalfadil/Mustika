package com.example.mustika.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.mustika.data.Role
import com.example.mustika.data.Session
import com.example.mustika.ui.gudang.GudangScreen
import com.example.mustika.ui.gudang.OrderDetailScreen
import com.example.mustika.ui.gudang.ScanScreen
import com.example.mustika.ui.login.LoginScreen
import com.example.mustika.ui.marketplace.MarketplaceScreen
import com.example.mustika.ui.owner.OwnerScreen
import com.example.mustika.ui.sales.StoreMenuManagementScreen
import com.example.mustika.ui.sales.StoreMenuScreen

private fun homeFor(role: Role): String = when (role) {
    Role.ADMIN_GUDANG -> "gudang"
    Role.MARKETPLACE -> "marketplace"
    Role.OWNER -> "owner"
    Role.STORE_MENU -> "store_management"
    Role.CUSTOMER -> "buyer_store"
}

// Penjaga akses: layar hanya tampil bila role pengguna termasuk yang diizinkan.
// Kalau bukan tempatnya, pengguna dikembalikan ke halaman miliknya sendiri
// (atau ke login bila belum masuk).
@Composable
private fun RoleGuard(
    nav: NavHostController,
    allowed: Set<Role>,
    content: @Composable () -> Unit
) {
    val user = Session.currentUser
    if (user != null && user.role in allowed) {
        content()
    } else {
        LaunchedEffect(user) {
            val target = if (user == null) "login" else homeFor(user.role)
            nav.navigate(target) {
                popUpTo(nav.graph.id) { inclusive = true }
            }
        }
    }
}

@Composable
fun AppNavigation() {
    val nav = rememberNavController()

    val logout: () -> Unit = {
        Session.currentUser = null
        nav.navigate("login") {
            popUpTo(nav.graph.id) { inclusive = true }
        }
    }

    NavHost(navController = nav, startDestination = "login") {
        composable("login") {
            LoginScreen(
                onLoginSuccess = { user ->
                    nav.navigate(homeFor(user.role)) {
                        popUpTo("login") { inclusive = true }
                    }
                }
            )
        }

        composable("gudang") {
            RoleGuard(nav, setOf(Role.ADMIN_GUDANG)) {
                GudangScreen(
                    onOpenOrder = { sn -> nav.navigate("order/$sn") },
                    onScan = { nav.navigate("scan") },
                    onLogout = logout
                )
            }
        }
        composable("scan") {
            RoleGuard(nav, setOf(Role.ADMIN_GUDANG)) {
                ScanScreen(
                    onBack = { nav.popBackStack() },
                    onFound = { sn ->
                        nav.navigate("order/$sn") {
                            popUpTo("scan") { inclusive = true }
                        }
                    }
                )
            }
        }
        composable(
            route = "order/{sn}",
            arguments = listOf(navArgument("sn") { type = NavType.StringType })
        ) { entry ->
            RoleGuard(nav, setOf(Role.ADMIN_GUDANG)) {
                OrderDetailScreen(
                    sn = entry.arguments?.getString("sn").orEmpty(),
                    onBack = { nav.popBackStack() }
                )
            }
        }
        composable("marketplace") {
            RoleGuard(nav, setOf(Role.MARKETPLACE)) { MarketplaceScreen(onLogout = logout) }
        }
        composable("owner") {
            RoleGuard(nav, setOf(Role.OWNER)) { OwnerScreen(onLogout = logout) }
        }
        composable("buyer_store") {
            RoleGuard(nav, setOf(Role.CUSTOMER)) { StoreMenuScreen(onLogout = logout) }
        }
        composable("store_management") {
            RoleGuard(nav, setOf(Role.STORE_MENU)) { StoreMenuManagementScreen(onLogout = logout) }
        }
    }
}
