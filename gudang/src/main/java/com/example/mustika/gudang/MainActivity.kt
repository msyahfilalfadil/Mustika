package com.example.mustika.gudang

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.mustika.data.DummyData
import com.example.mustika.data.Role
import com.example.mustika.data.Session
import com.example.mustika.ui.gudang.GudangScreen
import com.example.mustika.ui.gudang.OrderDetailScreen
import com.example.mustika.ui.gudang.ScanScreen
import com.example.mustika.ui.theme.MustikaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Session.currentUser = DummyData.users.firstOrNull { it.role == Role.ADMIN_GUDANG }
        enableEdgeToEdge()
        setContent {
            MustikaTheme {
                GudangApp(onFinish = { finish() })
            }
        }
    }
}

@Composable
fun GudangApp(onFinish: () -> Unit) {
    val nav = rememberNavController()
    NavHost(navController = nav, startDestination = "gudang") {
        composable("gudang") {
            GudangScreen(
                onOpenOrder = { sn -> nav.navigate("order/$sn") },
                onScan = { nav.navigate("scan") },
                onLogout = onFinish
            )
        }
        composable("scan") {
            ScanScreen(
                onBack = { nav.popBackStack() },
                onFound = { sn ->
                    nav.navigate("order/$sn") {
                        popUpTo("scan") { inclusive = true }
                    }
                }
            )
        }
        composable(
            route = "order/{sn}",
            arguments = listOf(navArgument("sn") { type = NavType.StringType })
        ) { entry ->
            OrderDetailScreen(
                sn = entry.arguments?.getString("sn").orEmpty(),
                onBack = { nav.popBackStack() }
            )
        }
    }
}
