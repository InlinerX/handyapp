package de.myhub.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.setValue
import de.myhub.app.navigation.AppRoot
import de.myhub.app.settings.SettingsViewModel
import de.myhub.app.ui.links.LinksViewModel
import de.myhub.app.ui.theme.MyHubTheme

class MainActivity : ComponentActivity() {
    private val settingsVm: SettingsViewModel by viewModels()
    private val linksVm: LinksViewModel by viewModels()
    private var sharedUrl by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) handleIntent(intent)

        setContent {
            val settings by settingsVm.settings.collectAsState()
            MyHubTheme(themeMode = settings.themeMode, accentIndex = settings.accentIndex) {
                AppRoot(
                    settingsVm = settingsVm,
                    linksVm = linksVm,
                    sharedUrl = sharedUrl,
                    onSharedConsumed = { sharedUrl = null },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val text = intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
            val url = Regex("https?://\\S+").find(text)?.value ?: text.trim()
            if (url.isNotBlank()) sharedUrl = url
        }
    }
}
