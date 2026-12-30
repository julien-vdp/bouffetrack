package app.bouffetrack

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import app.bouffetrack.ui.navigation.BouffetrackAppRoot
import app.bouffetrack.ui.theme.BouffetrackTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BouffetrackTheme {
                BouffetrackAppRoot()
            }
        }
    }
}
