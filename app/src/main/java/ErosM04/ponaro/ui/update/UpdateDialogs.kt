package ErosM04.ponaro.ui.update

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ErosM04.ponaro.ui.theme.PonaroShape
import ErosM04.ponaro.update.NoteSection
import ErosM04.ponaro.update.UpdatePhase
import ErosM04.ponaro.update.UpdateState
import ErosM04.ponaro.update.UpdateViewModel

@Composable
fun UpdateDialogs(viewModel: UpdateViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    // Returning from the "install unknown apps" screen: continue the download if it was granted.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onResume() }

    when (state.phase) {
        UpdatePhase.AVAILABLE -> AlertDialog(
            onDismissRequest = viewModel::dismiss,
            shape = PonaroShape,
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Nuova versione disponibile") },
            text = { UpdateNotes(state) },
            confirmButton = { TextButton(onClick = viewModel::update) { Text("Aggiorna") } },
            dismissButton = { TextButton(onClick = viewModel::dismiss) { Text("Annulla") } },
        )

        UpdatePhase.NEED_PERMISSION -> AlertDialog(
            onDismissRequest = viewModel::dismiss,
            shape = PonaroShape,
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Permesso richiesto") },
            text = {
                Text(
                    "Per installare l'aggiornamento devi consentire a Ponaro di installare app sconosciute. " +
                        "Concedi il permesso e torna nell'app: il download partirà da solo.",
                )
            },
            confirmButton = { TextButton(onClick = viewModel::openInstallSettings) { Text("Apri impostazioni") } },
            dismissButton = { TextButton(onClick = viewModel::dismiss) { Text("Annulla") } },
        )

        UpdatePhase.DOWNLOADING -> AlertDialog(
            onDismissRequest = {},
            shape = PonaroShape,
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Download in corso") },
            text = {
                val progress = state.progress
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier.size(120.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (progress == null) {
                            CircularProgressIndicator(modifier = Modifier.fillMaxSize(), strokeWidth = 8.dp)
                        } else {
                            CircularProgressIndicator(
                                progress = { progress },
                                modifier = Modifier.fillMaxSize(),
                                strokeWidth = 8.dp,
                            )
                        }
                        Text(
                            progress?.let { "${(it * 100).toInt()}%" } ?: "…",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            },
            confirmButton = {},
        )

        UpdatePhase.ERROR -> AlertDialog(
            onDismissRequest = viewModel::dismiss,
            shape = PonaroShape,
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Aggiornamento non riuscito") },
            text = { Text(state.error ?: "Download non riuscito") },
            confirmButton = { TextButton(onClick = viewModel::update) { Text("Riprova") } },
            dismissButton = { TextButton(onClick = viewModel::dismiss) { Text("Chiudi") } },
        )

        UpdatePhase.IDLE -> Unit
    }
}

@Composable
private fun UpdateNotes(state: UpdateState) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(state.current, style = MaterialTheme.typography.titleMedium)
            Icon(
                Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = "verso",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
            Text(
                state.latest,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 320.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            state.notes.forEach { NoteSectionBlock(it) }
        }
    }
}

@Composable
private fun NoteSectionBlock(section: NoteSection) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            section.title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
        )
        section.items.forEach { item ->
            Row {
                Text("• ", style = MaterialTheme.typography.bodySmall)
                Text(item, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(end = 2.dp))
            }
        }
    }
}
