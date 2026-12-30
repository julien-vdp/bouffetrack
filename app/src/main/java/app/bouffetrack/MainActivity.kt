package app.bouffetrack

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import app.bouffetrack.data.local.AppThemeMode
import app.bouffetrack.data.local.UserPreferencesRepository
import app.bouffetrack.data.local.UserSettings
import app.bouffetrack.ui.navigation.BouffetrackAppRoot
import app.bouffetrack.ui.theme.BouffetrackTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var preferencesRepository: UserPreferencesRepository

    private val pendingShortcut = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        pendingShortcut.value = intent?.getStringExtra(EXTRA_SHORTCUT_ACTION)

        setContent {
            val settings by preferencesRepository.settingsFlow.collectAsState(initial = UserSettings())
            val systemDark = isSystemInDarkTheme()
            val useDarkTheme = when (settings.themeMode) {
                AppThemeMode.DARK -> true
                AppThemeMode.LIGHT -> false
                AppThemeMode.SYSTEM -> systemDark
            }

            LaunchedEffect(useDarkTheme) {
                val barStyle = if (useDarkTheme) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
            }

            BouffetrackTheme(darkTheme = useDarkTheme) {
                BouffetrackAppRoot(
                    shortcutAction = pendingShortcut.value,
                    onConsumeShortcut = { pendingShortcut.value = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingShortcut.value = intent.getStringExtra(EXTRA_SHORTCUT_ACTION)
    }

    companion object {
        const val EXTRA_SHORTCUT_ACTION = "extra_shortcut_action"
    }
}
