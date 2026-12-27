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
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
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
    /**
     * Shows a message, replacing any currently visible one; [durationMillis] forces an exact
     * duration and [boldText] is rendered in bold inside [message].
     */
    fun show(
        message: String,
        long: Boolean = false,
        durationMillis: Long? = null,
        boldText: String? = null,
    ) {
        scope.launch {
            hostState.currentSnackbarData?.dismiss()
            val visuals = PonaroSnackbarVisuals(message, boldText, SnackbarDuration.Indefinite)
            if (durationMillis != null) {
                withTimeoutOrNull(durationMillis) {
                    hostState.showSnackbar(visuals)
                }
            } else {
                hostState.showSnackbar(
                    visuals.copy(
                        duration = if (long) SnackbarDuration.Long else SnackbarDuration.Short,
                    ),
                )
            }
        }
    }
}

/** Snackbar visuals carrying an optional substring of the message to render in bold. */
private data class PonaroSnackbarVisuals(
    override val message: String,
    val boldText: String?,
    override val duration: SnackbarDuration,
) : SnackbarVisuals {
    override val actionLabel: String? = null
    override val withDismissAction: Boolean = false
}

/** Remembers a PonaroSnackbar tied to the current composition. */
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
        val message = data.visuals.message
        val boldText = (data.visuals as? PonaroSnackbarVisuals)?.boldText
        val boldStart = boldText?.let { message.indexOf(it) } ?: -1
        val text = if (boldText != null && boldStart >= 0) {
            AnnotatedString(
                text = message,
                spanStyles = listOf(
                    AnnotatedString.Range(
                        SpanStyle(fontWeight = FontWeight.Bold),
                        boldStart,
                        boldStart + boldText.length,
                    ),
                ),
            )
        } else {
            AnnotatedString(message)
        }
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
                    text,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
