package com.example.mustika.marketplace

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.mustika.data.DummyData
import com.example.mustika.data.Role
import com.example.mustika.data.Session
import com.example.mustika.ui.marketplace.MarketplaceScreen
import com.example.mustika.ui.theme.MustikaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Session.currentUser = DummyData.users.firstOrNull { it.role == Role.MARKETPLACE }
        enableEdgeToEdge()
        setContent {
            MustikaTheme {
                MarketplaceScreen(onLogout = { finish() })
            }
        }
    }
}
