package com.bappi.planningpocket

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.SideEffect
import androidx.core.view.WindowCompat
import com.bappi.planningpocket.data.settings.Appearance
import com.bappi.planningpocket.ui.navigation.PlanningPocketNavHost
import com.bappi.planningpocket.ui.theme.PlanningPocketTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val session by (application as PlanningPocketApp).session.collectAsState()
            androidx.compose.runtime.key(session) {
            val appearance by (application as PlanningPocketApp).container.settings.appearance.collectAsState()
            val dark = when (appearance) { Appearance.SYSTEM -> isSystemInDarkTheme(); Appearance.DARK -> true; Appearance.LIGHT -> false }
            SideEffect {
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !dark
                    isAppearanceLightNavigationBars = !dark
                }
            }
            PlanningPocketTheme(darkTheme = dark) {
                PlanningPocketNavHost(verifiedSession = session != null)
            }
            }
        }
    }
}
