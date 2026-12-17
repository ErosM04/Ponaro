package ErosM04.ponaro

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

/** Attività principale che ospita l'interfaccia Compose dell'app. */
class MainActivity : ComponentActivity() {
    /** Inizializza l'interfaccia, il tema e la finestra di aggiornamento. */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as PonaroApp
        setContent {
            val themeMode by app.theme.collectAsState()
            PonaroTheme(themeMode) {
                PonaroRoot()
                UpdateDialogs(viewModel<UpdateViewModel>())
            }
        }
    }
}
