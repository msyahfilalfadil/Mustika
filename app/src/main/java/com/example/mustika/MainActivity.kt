package com.example.mustika

import android.os.Bundle
import android.view.MotionEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.lifecycleScope
import com.example.mustika.data.AppData
import com.example.mustika.data.Session
import com.example.mustika.navigation.AppNavigation
import com.example.mustika.ui.theme.MustikaTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private var lastTouchAt = System.currentTimeMillis()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppData.init(this)
        enableEdgeToEdge()
        setContent {
            MustikaTheme {
                AppNavigation()
            }
        }
        signOutWhenIdle()
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (ev.action == MotionEvent.ACTION_DOWN) lastTouchAt = System.currentTimeMillis()
        return super.dispatchTouchEvent(ev)
    }

    /** Signs out after [IDLE_MINUTES] without a touch, so a phone left on a desk does not stay signed in. */
    private fun signOutWhenIdle() {
        lifecycleScope.launch {
            while (isActive) {
                delay(30_000)
                val idle = System.currentTimeMillis() - lastTouchAt
                if (Session.user != null && idle >= IDLE_MINUTES * 60_000) Session.signOut()
            }
        }
    }

    private companion object {
        const val IDLE_MINUTES = 15L
    }
}
