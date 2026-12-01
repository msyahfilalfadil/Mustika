package com.example.mustika.admin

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
import com.example.mustika.ui.admin.AdminScreen
import com.example.mustika.ui.gudang.OrderDetailScreen
import com.example.mustika.ui.theme.MustikaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Session.currentUser = DummyData.users.firstOrNull { it.role == Role.ADMIN }
        enableEdgeToEdge()
        setContent {
            MustikaTheme {
                AdminApp(onFinish = { finish() })
            }
        }
    }
}

@Composable
fun AdminApp(onFinish: () -> Unit) {
    val nav = rememberNavController()
    NavHost(navController = nav, startDestination = "admin") {
        composable("admin") {
            AdminScreen(
                onOpenOrder = { sn -> nav.navigate("order/$sn") },
                onLogout = onFinish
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
