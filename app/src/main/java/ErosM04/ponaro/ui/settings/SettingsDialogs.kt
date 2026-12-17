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
import androidx.compose.ui.unit.dp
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
        title = { Text("Velocizza app") },
        text = {
            Text(
                "Verrà creata una seconda versione più piccola di ogni foto: le liste si caricheranno " +
                    "più velocemente, ma ogni immagine salvata occuperà dal 20 al 60% in più di spazio sul dispositivo.",
            )
        },
        confirmButton = { DialogConfirmButton(text = "Procedi", onClick = onConfirm) },
        dismissButton = { DialogDismissButton("Annulla", onClick = onDismiss) },
    )
}

/** Dialogo di attesa mostrato durante la creazione delle miniature. */
@Composable
internal fun OptimizingDialog() {
    AlertDialog(
        onDismissRequest = {},
        shape = PonaroShape,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("Ottimizzazione in corso") },
        text = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CircularProgressIndicator(modifier = Modifier.size(26.dp), strokeWidth = 2.dp)
                Text("Creazione delle versioni ridotte delle foto…")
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
        title = { Text("Errore di ottimizzazione") },
        text = { Text(message) },
        confirmButton = { DialogConfirmButton("OK", onClick = onDismiss) },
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
        error !is BackupImportException -> error.message ?: "Impossibile importare il backup."
        error.backupAppVersion != null && error.backupAppVersion != currentVersion ->
            "Il backup importato è specificato per la versione ${error.backupAppVersion} dell'app, mentre l'app attuale è alla versione $currentVersion. Installa la versione ${error.backupAppVersion} dell'app per leggere il backup, ri-effettua l'export e poi riprova con l'app in versione $currentVersion."
        error.backupAppVersion != null ->
            "Il backup importato non è compatibile con l'app attuale (versione $currentVersion). Prova ad aprire il backup con una versione differente dell'app."
        else ->
            "Il backup importato non è compatibile con l'app attuale (versione $currentVersion). Il backup non indica la versione dell'app con cui è stato creato: prova ad aprire il backup con una versione differente dell'app."
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = PonaroShape,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("Errore nell'import del backup") },
        text = {
            if (error is BackupImportException) {
                Text(message)
            } else {
                ErrorMessage(message)
            }
        },
        confirmButton = { DialogConfirmButton("OK", onClick = onDismiss) },
    )
}
