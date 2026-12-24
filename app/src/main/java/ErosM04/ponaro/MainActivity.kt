package ErosM04.ponaro

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import ErosM04.ponaro.ui.PonaroRoot
import ErosM04.ponaro.ui.theme.PonaroTheme
import ErosM04.ponaro.ui.update.UpdateDialogs
import ErosM04.ponaro.update.UpdateViewModel
import kotlinx.coroutines.flow.MutableStateFlow

/** Main activity hosting the app's Compose UI. */
class MainActivity : ComponentActivity() {
    private val deepLink = MutableStateFlow<Uri?>(null)

    /** Initializes the UI, theme, update dialog, and any initial deep link. */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        deepLink.value = if (savedInstanceState == null) intent?.data else null
        val app = application as PonaroApp
        setContent {
            val themeMode by app.theme.collectAsState()
            val link by deepLink.collectAsState()
            PonaroTheme(themeMode) {
                PonaroRoot(deepLink = link, onDeepLinkHandled = { deepLink.value = null })
                UpdateDialogs(viewModel<UpdateViewModel>())
            }
        }
    }

    /** Receives a new deep link when the app is already open. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        deepLink.value = intent.data
    }
}
