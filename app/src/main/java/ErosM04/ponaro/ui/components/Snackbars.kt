package ErosM04.ponaro.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import ErosM04.ponaro.ui.theme.PonaroShape
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Snackbar state shared by a screen: [show] replaces the current message instead of queueing it.
 */
class PonaroSnackbar internal constructor(
    val hostState: SnackbarHostState,
    private val scope: CoroutineScope,
) {
    /** Mostra un messaggio, sostituendo quello eventualmente visibile; [durationMillis] forza una durata precisa. */
    fun show(message: String, long: Boolean = false, durationMillis: Long? = null) {
        scope.launch {
            hostState.currentSnackbarData?.dismiss()
            if (durationMillis != null) {
                withTimeoutOrNull(durationMillis) {
                    hostState.showSnackbar(message, duration = SnackbarDuration.Indefinite)
                }
            } else {
                hostState.showSnackbar(
                    message,
                    duration = if (long) SnackbarDuration.Long else SnackbarDuration.Short,
                )
            }
        }
    }
}

/** Ricorda un PonaroSnackbar legato alla composizione corrente. */
@Composable
fun rememberPonaroSnackbar(): PonaroSnackbar {
    val hostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    return remember(hostState, scope) { PonaroSnackbar(hostState, scope) }
}

/** Snackbar themed like the rest of the app, with the launcher icon on the left. */
@Composable
fun PonaroSnackbarHost(hostState: SnackbarHostState, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val icon = remember(context) {
        context.packageManager.getApplicationIcon(context.packageName).toBitmap().asImageBitmap()
    }
    SnackbarHost(hostState, modifier) { data ->
        Snackbar(
            shape = PonaroShape,
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Image(
                    bitmap = icon,
                    contentDescription = null,
                    modifier = Modifier.size(28.dp).clip(CircleShape),
                )
                Text(
                    data.visuals.message,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
