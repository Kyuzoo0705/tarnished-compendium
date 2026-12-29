package com.kyuzoo.tarnishedcompendium

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.kyuzoo.tarnishedcompendium.ui.AppRoot
import com.kyuzoo.tarnishedcompendium.ui.CompendiumTheme

class MainActivity : ComponentActivity() {
    private val viewModel: CompendiumViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            CompendiumTheme {
                AppRoot(viewModel)
            }
        }
    }
}
