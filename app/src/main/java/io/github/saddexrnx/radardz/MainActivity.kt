package io.github.saddexrnx.radardz

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import io.github.saddexrnx.radardz.ui.RadarApp
import io.github.saddexrnx.radardz.ui.RadarTheme

class MainActivity : ComponentActivity() {
    private val model: RadarViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(0),
            navigationBarStyle = SystemBarStyle.dark(0),
        )
        setContent { RadarTheme { RadarApp(model) } }
    }
}
