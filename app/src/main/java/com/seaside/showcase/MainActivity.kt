package com.seaside.showcase

import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.view.WindowCompat
import com.seaside.showcase.ui.i18n.AppPrefs

/**
 * The only Activity. Edge-to-edge, one Compose tree, nothing else.
 *
 * System bars are transparent in both styles and the app never paints them:
 * legibility is the app's own top/bottom scrims, drawn in Compose. The styles
 * are re-asserted on every resume, so no surface (sheet, dialog, detail) can
 * leave an opaque bar behind after it closes (N-4).
 */
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Language and surface style are read before the first frame, so a cold
        // start never flashes English or the wrong panel material.
        AppPrefs.init(applicationContext)
        // Both styles transparent, icon appearance still following dark mode.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        setContent {
            SeasideApp()
        }
    }

    override fun onResume() {
        super.onResume()
        // Defensive re-assertion: anything that touched the window (a platform
        // dialog, a system transition) is overwritten before the frame is drawn.
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT
        WindowCompat.setDecorFitsSystemWindows(window, false)
        // The interface is always white type on a photograph, so the bars never
        // take the system's dark icons — they would vanish into the sea.
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
            window.isStatusBarContrastEnforced = false
        }
    }
}
