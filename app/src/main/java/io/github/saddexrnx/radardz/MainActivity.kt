package io.github.saddexrnx.radardz

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.saddexrnx.radardz.ui.RadarApp
import io.github.saddexrnx.radardz.ui.RadarTheme

class MainActivity : ComponentActivity() {
    private val model: RadarViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val state by model.state.collectAsStateWithLifecycle()
            RadarTheme(state.shade) { RadarApp(model) }
        }
    }
}
