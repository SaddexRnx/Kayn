package io.github.saddexrnx.kayn

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.saddexrnx.kayn.ui.KaynApp
import io.github.saddexrnx.kayn.ui.KaynTheme

class MainActivity : ComponentActivity() {
    private val model: KaynViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val state by model.state.collectAsStateWithLifecycle()
            KaynTheme(state.shade, state.bigText) { KaynApp(model) }
        }
    }
}
