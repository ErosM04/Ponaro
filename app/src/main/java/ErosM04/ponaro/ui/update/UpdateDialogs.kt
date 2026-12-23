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
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ErosM04.ponaro.R
import ErosM04.ponaro.ui.components.DialogConfirmButton
import ErosM04.ponaro.ui.components.DialogDismissButton
import ErosM04.ponaro.ui.components.ErrorMessage
import ErosM04.ponaro.ui.components.PonaroIcons
import ErosM04.ponaro.ui.theme.PonaroShape
import ErosM04.ponaro.ui.theme.ponaroDarkTheme
import ErosM04.ponaro.update.NoteItem
import ErosM04.ponaro.update.NoteSection
import ErosM04.ponaro.update.UpdatePhase
import ErosM04.ponaro.update.UpdateState
import ErosM04.ponaro.update.UpdateViewModel

/** Mostra i dialoghi di aggiornamento in base alla fase corrente. */
@Composable
fun UpdateDialogs(viewModel: UpdateViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    // Returning from the "install unknown apps" screen: continue the download if it was granted.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onResume() }
    val maxDialogHeight = LocalConfiguration.current.screenHeightDp.dp * 0.9f

    when (state.phase) {
        UpdatePhase.AVAILABLE -> AlertDialog(
            onDismissRequest = viewModel::dismiss,
            modifier = Modifier.heightIn(max = maxDialogHeight),
            shape = PonaroShape,
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(stringResource(R.string.update_available_title)) },
            text = { UpdateNotes(state) },
            confirmButton = { DialogConfirmButton(stringResource(R.string.update_update), viewModel::update) },
            dismissButton = { DialogDismissButton(stringResource(R.string.settings_cancel), viewModel::dismiss) },
        )

        UpdatePhase.NEED_PERMISSION -> AlertDialog(
            onDismissRequest = viewModel::dismiss,
            modifier = Modifier.heightIn(max = maxDialogHeight),
            shape = PonaroShape,
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(stringResource(R.string.update_permission_title)) },
            text = {
                InfoBox(stringResource(R.string.update_permission_text))
            },
            confirmButton = { DialogConfirmButton(stringResource(R.string.update_open_settings), viewModel::openInstallSettings) },
            dismissButton = { DialogDismissButton(stringResource(R.string.settings_cancel), viewModel::dismiss) },
        )

        UpdatePhase.DOWNLOADING -> AlertDialog(
            onDismissRequest = {},
            modifier = Modifier.heightIn(max = maxDialogHeight),
            shape = PonaroShape,
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(stringResource(R.string.update_downloading_title)) },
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
                            progress?.let { stringResource(R.string.update_progress_percent, (it * 100).toInt()) }
                                ?: stringResource(R.string.update_progress_unknown),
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
            val message = state.error ?: stringResource(R.string.update_download_failed)
            AlertDialog(
                onDismissRequest = viewModel::dismiss,
                modifier = Modifier.heightIn(max = maxDialogHeight),
                shape = PonaroShape,
                containerColor = MaterialTheme.colorScheme.surface,
                title = { Text(stringResource(R.string.update_failed_title)) },
                text = { ErrorMessage(message) },
                confirmButton = { DialogConfirmButton(stringResource(R.string.update_retry), viewModel::update) },
                dismissButton = { DialogDismissButton(stringResource(R.string.update_close), viewModel::dismiss) },
            )
        }

        UpdatePhase.IDLE -> Unit
    }
}

/** Mostra il confronto tra versioni e le note di rilascio con sezioni espandibili. */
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
                VersionBox(stringResource(R.string.update_version_label, state.current), highlighted = false)
                Icon(
                    PonaroIcons.LineEndArrowNotch,
                    contentDescription = stringResource(R.string.update_arrow_description),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp),
                )
                VersionBox(stringResource(R.string.update_version_label, state.latest), highlighted = true)
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            state.notes.forEach { NoteSectionBox(it) }
        }
    }
}

/** Etichetta che mostra un numero di versione, evidenziabile. */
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

/** Sezione delle note di rilascio con elenco limitato ed espandibile. */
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
                    shape = RoundedCornerShape(12.dp),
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
                                stringResource(R.string.update_show_less)
                            } else {
                                stringResource(R.string.update_show_all, section.items.size - VISIBLE_NOTES)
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
private fun NoteItemBox(item: NoteItem) {
    val codeBackground = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
    val annotated = buildAnnotatedString {
        item.spans.forEach { span ->
            withStyle(
                SpanStyle(
                    fontWeight = if (span.bold) FontWeight.Bold else null,
                    fontStyle = if (span.italic) FontStyle.Italic else null,
                    fontFamily = if (span.code) FontFamily.Monospace else null,
                    background = if (span.code) codeBackground else Color.Unspecified,
                ),
            ) { append(span.text) }
        }
    }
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
                annotated,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Badge circolare con il numero di elementi di una sezione. */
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

/** Restituisce l'icona adatta al titolo di una sezione delle note. */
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

/** Mostra l'icona associata al titolo della sezione, se esiste. */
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

/** Riquadro informativo con testo su sfondo attenuato. */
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



