package ErosM04.ponaro.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ErosM04.ponaro.R
import ErosM04.ponaro.ui.theme.PonaroShape

/** Confirmation dialog that takes a plain-text title. */
@Composable
fun ConfirmDialog(
    title: String,
    text: String,
    confirmLabel: String? = null,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    destructive: Boolean = true,
) = ConfirmDialog(
    title = AnnotatedString(title),
    text = text,
    confirmLabel = confirmLabel,
    onConfirm = onConfirm,
    onDismiss = onDismiss,
    destructive = destructive,
)

/** Confirmation dialog that takes a formatted title. */
@Composable
fun ConfirmDialog(
    title: AnnotatedString,
    text: String,
    confirmLabel: String? = null,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    destructive: Boolean = true,
) {
    val resolvedConfirmLabel = confirmLabel ?: stringResource(R.string.comp_delete)
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = PonaroShape,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = {
            DialogConfirmButton(
                text = resolvedConfirmLabel,
                onClick = {
                    onConfirm()
                    onDismiss()
                },
                destructive = destructive,
            )
        },
        dismissButton = { DialogDismissButton(stringResource(R.string.comp_cancel), onDismiss) },
    )
}

/** Blocking loading dialog with a spinner, shared by startup data loading and thumbnail creation. */
@Composable
fun LoadingDialog(title: String, text: String) {
    AlertDialog(
        onDismissRequest = {},
        shape = PonaroShape,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(title) },
        text = {
            Row(
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CircularProgressIndicator(modifier = Modifier.size(26.dp), strokeWidth = 2.dp)
                Text(text)
            }
        },
        confirmButton = {},
    )
}

/** Informational dialog with a single OK action and an optional bold phrase in the body. */
@Composable
fun InfoDialog(title: String, text: String, boldText: String? = null, onDismiss: () -> Unit) {
    val start = boldText?.takeIf { it.isNotEmpty() }?.let(text::indexOf)?.takeIf { it >= 0 }
    val formatted = if (start == null || boldText == null) {
        AnnotatedString(text)
    } else {
        AnnotatedString(
            text,
            spanStyles = listOf(
                AnnotatedString.Range(
                    SpanStyle(fontWeight = FontWeight.Bold),
                    start,
                    start + boldText.length,
                ),
            ),
        )
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = PonaroShape,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(title) },
        text = { Text(formatted) },
        confirmButton = { DialogConfirmButton(stringResource(R.string.settings_ok), onDismiss) },
    )
}

/** Error message in the red box with a copy action, shared by update and backup dialogs. */
@Composable
fun ErrorMessage(message: String) {
    val clipboard = LocalClipboardManager.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = PonaroShape,
            color = MaterialTheme.colorScheme.errorContainer,
        ) {
            Text(
                message,
                modifier = Modifier
                    .heightIn(max = 330.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            TextButton(onClick = { clipboard.setText(AnnotatedString(message)) }) {
                Icon(
                    Icons.Rounded.ContentCopy,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Text(stringResource(R.string.comp_copy), modifier = Modifier.padding(start = 6.dp))
            }
        }
    }
}

/** Filled button used by every dialog, so the action always sits on a colored box. */
@Composable
fun DialogConfirmButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    destructive: Boolean = false,
) {
    Button(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = PonaroShape,
        colors = if (destructive) {
            ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.error,
                contentColor = MaterialTheme.colorScheme.onError,
            )
        } else {
            ButtonDefaults.buttonColors()
        },
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
    }
}

/** Tonal cancel button used by dialogs. */
@Composable
fun DialogDismissButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    FilledTonalButton(onClick = onClick, modifier = modifier, shape = PonaroShape) {
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}
