package ErosM04.ponaro.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ErosM04.ponaro.R
import ErosM04.ponaro.data.BackupImportException
import ErosM04.ponaro.ui.components.DialogConfirmButton
import ErosM04.ponaro.ui.components.DialogDismissButton
import ErosM04.ponaro.ui.components.ErrorMessage
import ErosM04.ponaro.ui.theme.PonaroShape

/** Dialogo di conferma per attivare la modalità veloce con le miniature. */
@Composable
internal fun FastModeConfirmDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = PonaroShape,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(stringResource(R.string.settings_fast_mode_title)) },
        text = {
            Text(stringResource(R.string.settings_fast_mode_confirm_text))
        },
        confirmButton = { DialogConfirmButton(text = stringResource(R.string.settings_proceed), onClick = onConfirm) },
        dismissButton = { DialogDismissButton(stringResource(R.string.settings_cancel), onClick = onDismiss) },
    )
}

/** Dialogo di attesa mostrato durante la creazione delle miniature. */
@Composable
internal fun OptimizingDialog() {
    AlertDialog(
        onDismissRequest = {},
        shape = PonaroShape,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(stringResource(R.string.settings_optimizing_title)) },
        text = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CircularProgressIndicator(modifier = Modifier.size(26.dp), strokeWidth = 2.dp)
                Text(stringResource(R.string.settings_optimizing_text))
            }
        },
        confirmButton = {},
    )
}

/** Dialogo di errore per la creazione delle miniature. */
@Composable
internal fun ThumbnailErrorDialog(message: String, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = PonaroShape,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(stringResource(R.string.settings_optimization_error_title)) },
        text = { Text(message) },
        confirmButton = { DialogConfirmButton(stringResource(R.string.settings_ok), onClick = onDismiss) },
    )
}

/** Dialogo di errore per l'importazione di un backup non compatibile. */
@Composable
internal fun ImportErrorDialog(
    error: Throwable,
    currentVersion: String,
    onDismiss: () -> Unit,
) {
    val message = when {
        error !is BackupImportException -> error.message ?: stringResource(R.string.backup_import_error_generic)
        error.backupAppVersion != null && error.backupAppVersion != currentVersion ->
            stringResource(
                R.string.backup_import_error_version_mismatch,
                error.backupAppVersion,
                currentVersion,
            )
        error.backupAppVersion != null ->
            stringResource(R.string.backup_import_error_incompatible, currentVersion)
        else ->
            stringResource(R.string.backup_import_error_no_version, currentVersion)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = PonaroShape,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(stringResource(R.string.backup_import_error_title)) },
        text = {
            if (error is BackupImportException) {
                Text(message)
            } else {
                ErrorMessage(message)
            }
        },
        confirmButton = { DialogConfirmButton(stringResource(R.string.settings_ok), onClick = onDismiss) },
    )
}
