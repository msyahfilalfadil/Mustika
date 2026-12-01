package com.example.mustika.owner

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.mustika.data.DummyData
import com.example.mustika.data.Role
import com.example.mustika.data.Session
import com.example.mustika.ui.owner.OwnerScreen
import com.example.mustika.ui.theme.MustikaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Session.currentUser = DummyData.users.firstOrNull { it.role == Role.OWNER }
        enableEdgeToEdge()
        setContent {
            MustikaTheme {
                OwnerScreen(onLogout = { finish() })
            }
        }
    }
}
