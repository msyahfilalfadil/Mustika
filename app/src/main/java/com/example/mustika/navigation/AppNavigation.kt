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
import com.example.mustika.data.User
import com.example.mustika.ui.admin.UserFormScreen
import com.example.mustika.ui.home.HomeScreen
import com.example.mustika.ui.login.LoginScreen
import com.example.mustika.ui.orders.OrderDetailScreen

private object Routes {
    const val LOGIN = "login"
    const val HOME = "home"
    const val ORDER = "order/{sn}"
    const val USER_NEW = "user/new"
    const val USER_EDIT = "user/{id}"

    fun order(sn: String) = "order/$sn"
    fun userEdit(id: Long) = "user/$id"
}

/**
 * Shows [content] only to a signed-in user whose role is in [allowed] (any role when null).
 * Anyone else is sent back to the login screen.
 */
@Composable
private fun Guarded(nav: NavHostController, allowed: Set<Role>? = null, content: @Composable (User) -> Unit) {
    val user = Session.user
    if (user != null && (allowed == null || user.role in allowed)) {
        content(user)
    } else {
        LaunchedEffect(user) {
            nav.navigate(Routes.LOGIN) { popUpTo(0) { inclusive = true } }
        }
    }
}

@Composable
fun AppNavigation() {
    val nav = rememberNavController()

    NavHost(navController = nav, startDestination = Routes.LOGIN) {
        composable(Routes.LOGIN) {
            LoginScreen(onSignedIn = { user ->
                Session.signIn(user)
                nav.navigate(Routes.HOME) { popUpTo(Routes.LOGIN) { inclusive = true } }
            })
        }

        composable(Routes.HOME) {
            Guarded(nav) { user ->
                HomeScreen(
                    user = user,
                    onOpenOrder = { nav.navigate(Routes.order(it)) },
                    onCreateUser = { nav.navigate(Routes.USER_NEW) },
                    onEditUser = { nav.navigate(Routes.userEdit(it)) },
                    onSignOut = {
                        Session.signOut()
                        nav.navigate(Routes.LOGIN) { popUpTo(0) { inclusive = true } }
                    },
                )
            }
        }

        composable(Routes.ORDER, arguments = listOf(navArgument("sn") { type = NavType.StringType })) { entry ->
            Guarded(nav) {
                OrderDetailScreen(orderSn = entry.arguments?.getString("sn").orEmpty(), onBack = { nav.popBackStack() })
            }
        }

        composable(Routes.USER_NEW) {
            Guarded(nav, setOf(Role.ADMIN)) { UserFormScreen(userId = null, onDone = { nav.popBackStack() }) }
        }

        composable(Routes.USER_EDIT, arguments = listOf(navArgument("id") { type = NavType.LongType })) { entry ->
            Guarded(nav, setOf(Role.ADMIN)) {
                UserFormScreen(userId = entry.arguments?.getLong("id"), onDone = { nav.popBackStack() })
            }
        }
    }
}
