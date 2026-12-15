package ErosM04.ponaro.ui.update

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Construction
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ErosM04.ponaro.ui.components.DialogConfirmButton
import ErosM04.ponaro.ui.components.DialogDismissButton
import ErosM04.ponaro.ui.components.PonaroIcons
import ErosM04.ponaro.ui.theme.PonaroShape
import ErosM04.ponaro.ui.theme.ponaroDarkTheme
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
            title = { Text("Nuova versione disponibile \uD83C\uDF89🐔") },
            text = { UpdateNotes(state) },
            confirmButton = { DialogConfirmButton("Aggiorna", viewModel::update) },
            dismissButton = { DialogDismissButton("Annulla", viewModel::dismiss) },
        )

        UpdatePhase.NEED_PERMISSION -> AlertDialog(
            onDismissRequest = viewModel::dismiss,
            shape = PonaroShape,
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Permesso richiesto") },
            text = {
                InfoBox(
                    "Per installare l'aggiornamento devi consentire a Ponaro di installare app sconosciute. " +
                        "Concedi il permesso e torna nell'app: il download partirà da solo.",
                )
            },
            confirmButton = { DialogConfirmButton("Apri impostazioni", viewModel::openInstallSettings) },
            dismissButton = { DialogDismissButton("Annulla", viewModel::dismiss) },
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

        UpdatePhase.ERROR -> {
            val message = state.error ?: "Download non riuscito"
            val clipboard = LocalClipboardManager.current
            AlertDialog(
                onDismissRequest = viewModel::dismiss,
                shape = PonaroShape,
                containerColor = MaterialTheme.colorScheme.surface,
                title = { Text("Aggiornamento non riuscito") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        ErrorBox(message)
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
                                Text("Copia", modifier = Modifier.padding(start = 6.dp))
                            }
                        }
                    }
                },
                confirmButton = { DialogConfirmButton("Riprova", viewModel::update) },
                dismissButton = { DialogDismissButton("Chiudi", viewModel::dismiss) },
            )
        }

        UpdatePhase.IDLE -> Unit
    }
}

@Composable
private fun UpdateNotes(state: UpdateState) {
    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = PonaroShape,
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            ) {
                VersionBox("v${state.current}", highlighted = false)
                Icon(
                    PonaroIcons.LineEndArrowNotch,
                    contentDescription = "verso",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp),
                )
                VersionBox("v${state.latest}", highlighted = true)
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 340.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            state.notes.forEach { NoteSectionBox(it) }
        }
    }
}

@Composable
private fun VersionBox(text: String, highlighted: Boolean) {
    Surface(
        shape = PonaroShape,
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (highlighted) 1f else 0.35f),
    ) {
        Text(
            text,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            style = MaterialTheme.typography.titleLarge.copy(fontSize = 18.sp),
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
    }
}

private const val VISIBLE_NOTES = 5

@Composable
private fun NoteSectionBox(section: NoteSection) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = PonaroShape,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 6.dp, end = 6.dp, top = 4.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SectionIcon(section.title)
                Text(
                    section.title,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary,
                )
                CountBadge(section.items.size)
            }
            val items = if (expanded) section.items else section.items.take(VISIBLE_NOTES)
            items.forEach { item -> NoteItemBox(item) }
            if (section.items.size > VISIBLE_NOTES) {
                Surface(
                    onClick = { expanded = !expanded },
                    color = Color.Transparent,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    ) {
                        Text(
                            if (expanded) {
                                "Mostra meno"
                            } else {
                                "Mostra tutto (${section.items.size - VISIBLE_NOTES})"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Icon(
                            if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

/** Single entry: a darker card over the section, so the rows stand apart. */
@Composable
private fun NoteItemBox(text: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        // A black scrim stays darker than the section in both themes, which no scheme role guarantees.
        // Dark theme needs more of it: surfaceVariant sits close to the tinted section background.
        color = Color.Black.copy(alpha = if (ponaroDarkTheme()) 0.35f else 0.10f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .padding(top = 7.dp)
                    .size(7.dp)
                    .background(MaterialTheme.colorScheme.primary, CircleShape),
            )
            Text(
                text,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun CountBadge(count: Int) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
    ) {
        Text(
            count.toString(),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

private fun sectionIcon(title: String): ImageVector? = when {
    title.contains("problemi noti", ignoreCase = true) ||
        title.contains("known problem", ignoreCase = true) ||
        title.contains("known bug", ignoreCase = true) -> PonaroIcons.FrameBug
    title.contains("funzional", ignoreCase = true) -> PonaroIcons.FeaturedSeasonalAndGifts
    title.contains("modific", ignoreCase = true) ||
        title.contains("cambiament", ignoreCase = true) ||
        title.contains("changes", ignoreCase = true) -> Icons.Rounded.Construction
    title.contains("bug", ignoreCase = true) -> Icons.Rounded.BugReport
    else -> null
}

@Composable
private fun SectionIcon(title: String) {
    val icon = sectionIcon(title) ?: return
    Icon(
        icon,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(22.dp),
    )
}

@Composable
private fun InfoBox(text: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = PonaroShape,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
    ) {
        Text(
            text,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun ErrorBox(text: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = PonaroShape,
        color = MaterialTheme.colorScheme.errorContainer,
    ) {
        Text(
            text,
            modifier = Modifier
                .heightIn(max = 330.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 12.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onErrorContainer,
        )
    }
}

