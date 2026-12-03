package com.example.mustika.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.example.mustika.data.AppData
import com.example.mustika.data.Session
import com.example.mustika.navigation.AppNavigation
import com.example.mustika.ui.home.tabsFor
import com.example.mustika.ui.theme.MustikaTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Opens every tab of every role with the sample data, to catch screens that crash.
 * Screenshots go to build/screenshots for a visual check.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w393dp-h852dp-xxhdpi")
class ScreensSmokeTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val output = File("build/screenshots").apply { mkdirs() }

    private fun shot(name: String) {
        compose.waitForIdle()
        // Drawn from the window's view: captureToImage times out under Robolectric.
        val view = compose.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread { view.draw(Canvas(bitmap)) }
        File(output, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun `every tab of every role renders`() {
        AppData.init(RuntimeEnvironment.getApplication())
        compose.setContent { MustikaTheme { AppNavigation() } }
        shot("00-login")

        listOf("admin", "gudang", "marketplace").forEach { account ->
            signIn("$account@mustika.test")
            val user = Session.user!!

            tabsFor(user.role).forEachIndexed { index, tab ->
                compose.onNode(hasText(tab.label) and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)).performClick()
                // Queries run on a background thread, which the test clock does not wait for.
                Thread.sleep(300)
                shadowOf(Looper.getMainLooper()).idle()
                shot("${user.role.value}-$index-${tab.name.lowercase()}")
            }

            compose.runOnUiThread { Session.signOut() }
            compose.waitForIdle()
        }
    }

    private fun signIn(email: String) {
        compose.waitForIdle()
        compose.onNodeWithText("Email").performTextInput(email)
        compose.onNodeWithText("Password").performTextInput("password")
        compose.onNodeWithText("Masuk").performClick()
        compose.waitUntil(10_000) {
            Thread.sleep(50)
            shadowOf(Looper.getMainLooper()).idle()
            Session.user != null
        }
        compose.waitForIdle()
    }
}
