package com.example.mustika

import android.content.Intent
import android.os.Bundle
import android.view.MotionEvent
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.fragment.app.FragmentActivity
import com.example.mustika.data.OrderRepository
import com.example.mustika.data.Session
import com.example.mustika.data.SettingsRepository
import com.example.mustika.navigation.AppNavigation
import com.example.mustika.ui.theme.MustikaTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class MainActivity : FragmentActivity() {
    private var lastInteractionTime = System.currentTimeMillis()
    private var autoLogoutJob: Job? = null
    private lateinit var settingsRepo: SettingsRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        OrderRepository.init(applicationContext)
        settingsRepo = SettingsRepository(applicationContext)
        enableEdgeToEdge()
        setContent {
            MustikaTheme {
                AppNavigation()
            }
        }
        startAutoLogoutChecker()
    }

    override fun dispatchTouchEvent(ev: MotionEvent?): Boolean {
        if (ev?.action == MotionEvent.ACTION_DOWN) {
            lastInteractionTime = System.currentTimeMillis()
        }
        return super.dispatchTouchEvent(ev)
    }

    override fun onResume() {
        super.onResume()
        lastInteractionTime = System.currentTimeMillis()
    }

    private fun startAutoLogoutChecker() {
        autoLogoutJob?.cancel()
        autoLogoutJob = CoroutineScope(Dispatchers.Main).launch {
            while (isActive) {
                delay(10_000) // check every 10 seconds
                if (Session.currentUser != null) {
                    val minutes = settingsRepo.autoLogoutMinutesFlow.first()
                    if (minutes > 0) {
                        val timeoutMillis = minutes * 60 * 1000L
                        val elapsed = System.currentTimeMillis() - lastInteractionTime
                        if (elapsed >= timeoutMillis) {
                            // Auto logout triggered
                            Session.currentUser = null
                            val intent = Intent(this@MainActivity, MainActivity::class.java).apply {
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                            }
                            startActivity(intent)
                            finish()
                            break
                        }
                    }
                } else {
                    lastInteractionTime = System.currentTimeMillis()
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        autoLogoutJob?.cancel()
    }
}
