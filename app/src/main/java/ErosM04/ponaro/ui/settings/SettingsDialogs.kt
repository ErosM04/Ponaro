package ErosM04.ponaro.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import ErosM04.ponaro.R
import ErosM04.ponaro.data.BackupImportException
import ErosM04.ponaro.data.centsToInput
import ErosM04.ponaro.data.parseEuroToCents
import ErosM04.ponaro.ui.components.DialogConfirmButton
import ErosM04.ponaro.ui.components.DialogDismissButton
import ErosM04.ponaro.ui.components.ErrorMessage
import ErosM04.ponaro.ui.theme.PonaroShape

/** Confirmation dialog for enabling fast mode with thumbnails. */
@Composable
internal fun FastModeConfirmDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = PonaroShape,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(stringResource(R.string.settings_fast_mode_title)) },
        text = {
            Column {
                Text(stringResource(R.string.settings_fast_mode_confirm_text))
                Spacer(Modifier.height(12.dp))
                Text(
                    stringResource(R.string.settings_fast_mode_confirm_warning),
                    color = MaterialTheme.colorScheme.error,
                )
            }
        },
        confirmButton = { DialogConfirmButton(text = stringResource(R.string.settings_proceed), onClick = onConfirm) },
        dismissButton = { DialogDismissButton(stringResource(R.string.settings_cancel), onClick = onDismiss) },
    )
}

/** Dialog for editing the value per kg of eaten chicken meat. */
@Composable
internal fun EatenMeatValueDialog(
    initialCents: Long,
    onConfirm: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    var text by remember { mutableStateOf(centsToInput(initialCents)) }
    var error by remember { mutableStateOf<String?>(null) }
    val errorMessage = stringResource(R.string.settings_eaten_meat_error)
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = PonaroShape,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(stringResource(R.string.settings_section_eaten_meat)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = {
                        text = it
                        error = null
                    },
                    label = { Text(stringResource(R.string.settings_eaten_meat_value_label)) },
                    suffix = { Text(stringResource(R.string.settings_eaten_meat_unit)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = PonaroShape,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (error != null) {
                    Text(
                        error.orEmpty(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            DialogConfirmButton(
                text = stringResource(R.string.settings_ok),
                onClick = {
                    val cents = parseEuroToCents(text)
                    if (cents == null) error = errorMessage else {
                        onConfirm(cents)
                        onDismiss()
                    }
                },
            )
        },
        dismissButton = { DialogDismissButton(stringResource(R.string.settings_cancel), onDismiss) },
    )
}

/** Error dialog for thumbnail creation. */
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

/** Dialog for importing a backup, either replacing current data or merging it into existing data. */
@Composable
internal fun ImportBackupDialog(
    onReplace: () -> Unit,
    onMerge: () -> Unit,
    onDismiss: () -> Unit,
) {
    val text = stringResource(R.string.backup_import_confirm_text)
    val labels = listOf(
        stringResource(R.string.backup_import_confirm_button),
        stringResource(R.string.backup_import_merge_button),
    )
    val formattedText = AnnotatedString(
        text = text,
        spanStyles = labels.mapNotNull { label ->
            val start = text.indexOf(label)
            if (start < 0) null else AnnotatedString.Range(
                SpanStyle(fontWeight = FontWeight.Bold),
                start,
                start + label.length,
            )
        },
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = PonaroShape,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(stringResource(R.string.backup_import_confirm_title)) },
        text = { Text(formattedText) },
        confirmButton = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DialogConfirmButton(
                    text = labels[0],
                    onClick = onReplace,
                    modifier = Modifier.fillMaxWidth(),
                )
                DialogConfirmButton(
                    text = labels[1],
                    onClick = onMerge,
                    modifier = Modifier.fillMaxWidth(),
                )
                DialogDismissButton(
                    text = stringResource(R.string.comp_cancel),
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
    )
}

/** Error dialog for importing an incompatible backup. */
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
