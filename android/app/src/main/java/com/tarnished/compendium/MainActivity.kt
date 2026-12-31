package com.tarnished.compendium

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.tarnished.compendium.ui.AppRoot
import com.tarnished.compendium.ui.CompendiumTheme
import com.tarnished.compendium.ui.applyDisplayMode

class MainActivity : ComponentActivity() {
    private val viewModel: CompendiumViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            val state = viewModel.ui.value
            val dark = when (state.themeMode) {
                ThemeMode.Light -> false
                ThemeMode.Adaptive -> isSystemInDarkTheme()
                ThemeMode.Dark -> true
            }
            LaunchedEffect(state.frameRate) {
                val result = applyDisplayMode(this@MainActivity, state.frameRate)
                viewModel.updateDisplayInfo(
                    currentHz = result.summary.currentHz,
                    maxHz = result.summary.maxHz,
                    supports120 = result.supports120
                )
            }
            LaunchedEffect(dark) {
                enableEdgeToEdge(
                    statusBarStyle = if (dark) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    },
                    navigationBarStyle = if (dark) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    }
                )
            }
            val baseDensity = LocalDensity.current
            val scaledDensity = remember(baseDensity.density, baseDensity.fontScale, state.uiScale) {
                val factor = state.uiScale / 100f
                Density(baseDensity.density * factor, baseDensity.fontScale * factor)
            }
            CompositionLocalProvider(LocalDensity provides scaledDensity) {
                CompendiumTheme(themeMode = state.themeMode.name.lowercase()) {
                    AppRoot(viewModel)
                }
            }
        }
    }
}
