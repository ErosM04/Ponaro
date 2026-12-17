package ErosM04.ponaro.ui.settings

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LogoDev
import androidx.compose.material.icons.rounded.Report
import androidx.compose.material3.IconButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.core.content.pm.PackageInfoCompat
import ErosM04.ponaro.PonaroApp
import ErosM04.ponaro.data.Backup
import ErosM04.ponaro.data.BackupImportException
import ErosM04.ponaro.data.DefaultTarget
import ErosM04.ponaro.data.PhotoStore
import ErosM04.ponaro.data.SortBy
import ErosM04.ponaro.ui.components.ConfirmDialog
import ErosM04.ponaro.ui.components.DialogConfirmButton
import ErosM04.ponaro.ui.components.DialogDismissButton
import ErosM04.ponaro.ui.components.ErrorMessage
import ErosM04.ponaro.ui.components.FormSection
import ErosM04.ponaro.ui.components.PonaroIcons
import ErosM04.ponaro.ui.theme.PonaroShape
import ErosM04.ponaro.ui.theme.ThemeMode
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val app = context.applicationContext as PonaroApp
    val current by app.theme.collectAsState()
    val homeDefaults by app.homeDefaults.collectAsState()
    val ovenDefaults by app.ovenDefaults.collectAsState()
    var target by remember { mutableStateOf(DefaultTarget.HOME) }
    val defaults = if (target == DefaultTarget.HOME) homeDefaults else ovenDefaults
    val scope = rememberCoroutineScope()
    var importing by remember { mutableStateOf<Uri?>(null) }
    var importError by remember { mutableStateOf<Throwable?>(null) }
    val settings by app.repository.settings().collectAsState(initial = null)
    val fastMode = settings?.fastMode == true
    var showFastModeDialog by remember { mutableStateOf(false) }
    var fastModeBusy by remember { mutableStateOf(false) }
    var optimizing by remember { mutableStateOf(false) }
    var thumbnailError by remember { mutableStateOf<String?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip"),
    ) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            val message = Backup.export(context, app.database, uri, app.exportSettings()).fold(
                onSuccess = { "Backup esportato" },
                onFailure = { "Esportazione non riuscita: ${it.message}" },
            )
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
        }
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri -> importing = uri }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Indietro")
                    }
                },
                title = {
                    Column {
                        Text("Impostazioni", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            "Preferenze dell'app",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            FormSection("Tema", spacing = 2.dp) {
                ThemeMode.entries.forEach { mode ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(PonaroShape)
                            .clickable { app.setTheme(mode) }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        RadioButton(
                            selected = current == mode,
                            onClick = { app.setTheme(mode) },
                        )
                        Column(Modifier.weight(1f)) {
                            Text(mode.label, style = MaterialTheme.typography.bodyLarge)
                            if (mode == ThemeMode.SYSTEM) {
                                Text(
                                    "Segue l'impostazione del dispositivo",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
            FormSection("Schermata", spacing = 2.dp) {
                DefaultTarget.entries.forEach { option ->
                    SettingsRadio(
                        selected = target == option,
                        title = option.label,
                        subtitle = if (option == DefaultTarget.HOME) "Ordinamento della Home"
                        else "Ordinamento del Forno, con data di dipartita",
                        onClick = { target = option },
                    )
                }
            }
            FormSection("Ordinamento predefinito", spacing = 2.dp) {
                SortBy.entries.filter {
                    if (target == DefaultTarget.OVEN) it != SortBy.ADDED else it != SortBy.DEPARTURE
                }.forEach { option ->
                    SettingsRadio(
                        selected = defaults.sortBy == option,
                        title = option.label,
                        onClick = { app.setDefaultSort(target, option) },
                    )
                }
            }
            FormSection("Ordine predefinito", spacing = 2.dp) {
                SettingsRadio(
                    selected = defaults.ascending,
                    title = "Crescente",
                    onClick = { app.setDefaultOrder(target, true) },
                )
                SettingsRadio(
                    selected = !defaults.ascending,
                    title = "Decrescente",
                    onClick = { app.setDefaultOrder(target, false) },
                )
            }
            FormSection("Disposizione predefinita", spacing = 2.dp) {
                SettingsRadio(
                    selected = !defaults.grid,
                    title = "Elenco",
                    subtitle = "Una gallina per riga",
                    onClick = { app.setDefaultLayout(target, false) },
                )
                SettingsRadio(
                    selected = defaults.grid,
                    title = "Griglia",
                    subtitle = "Due galline per riga",
                    onClick = { app.setDefaultLayout(target, true) },
                )
            }
            FormSection("Prestazioni", spacing = 2.dp) {
                SettingsSwitch(
                    selected = fastMode,
                    title = "Velocizza app",
                    subtitle = "Consigliato per telefoni molto lenti",
                    enabled = !fastModeBusy,
                    onCheckedChange = { enabled ->
                        if (enabled) {
                            showFastModeDialog = true
                        } else {
                            fastModeBusy = true
                            scope.launch {
                                app.repository.setFastMode(false)
                                withContext(Dispatchers.IO) { PhotoStore.deleteAllThumbnails(context) }
                                fastModeBusy = false
                                Toast.makeText(context, "Thumbnail eliminate", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                )
            }
            FormSection("Backup", spacing = 2.dp) {
                SettingsAction(
                    icon = Icons.Rounded.FileUpload,
                    title = "Esporta backup",
                    subtitle = "Salva un archivio .zip con dati e foto",
                    onClick = { exportLauncher.launch("ponaro-backup-${LocalDate.now()}.zip") },
                )
                SettingsAction(
                    icon = Icons.Rounded.FileDownload,
                    title = "Importa backup",
                    subtitle = "Ripristina dati e foto da un archivio .zip",
                    onClick = { importLauncher.launch(arrayOf("*/*")) },
                )
            }
            FormSection("Informazioni sull'app", spacing = 12.dp) {
                val info = remember(context) { loadPackageInfo(context) }
                InfoRow(
                    icon = PonaroIcons.Mobile,
                    label = "Nome app",
                    value = context.applicationInfo.loadLabel(context.packageManager).toString(),
                    // 12dp gap + 3dp here = 15dp between the title and the first row.
                    modifier = Modifier.padding(top = 3.dp),
                )
                InfoRow(
                    icon = PonaroIcons.Steppers,
                    label = "Versione",
                    value = "v${info?.versionName ?: "?"}",
                )
                InfoRow(
                    icon = PonaroIcons.Steppers,
                    label = "Numero di build",
                    value = info?.let { PackageInfoCompat.getLongVersionCode(it).toString() } ?: "?",
                )
                InfoRow(
                    icon = PonaroIcons.GitHub,
                    label = "Progetto GitHub",
                    onClick = { openUrl(context, "https://github.com/ErosM04/Ponaro") },
                    trailing = Icons.Rounded.Link,
                )
                InfoRow(
                    icon = Icons.Rounded.LogoDev,
                    label = "Creatore",
                    value = "ErosM04",
                    onClick = { openUrl(context, "https://github.com/ErosM04") },
                    link = true,
                )
                InfoRow(
                    icon = Icons.Rounded.Report,
                    label = "Segnalazione problemi",
                    onClick = { openUrl(context, "https://github.com/ErosM04/Ponaro/issues") },
                    trailing = Icons.Rounded.Link,
                )
            }
            Spacer(Modifier.height(100.dp))
        }
    }

    if (showFastModeDialog) {
        AlertDialog(
            onDismissRequest = { showFastModeDialog = false },
            shape = PonaroShape,
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Velocizza app") },
            text = {
                Text(
                    "Verrà creata una seconda versione più piccola di ogni foto: le liste si caricheranno " +
                        "più velocemente, ma ogni immagine salvata occuperà dal 20 al 60% in più di spazio sul dispositivo.",
                )
            },
            confirmButton = {
                DialogConfirmButton(
                    text = "Procedi",
                    onClick = {
                        showFastModeDialog = false
                        fastModeBusy = true
                        optimizing = true
                        scope.launch {
                            app.repository.setFastMode(true)
                            val failures = try {
                                withContext(Dispatchers.IO) {
                                    PhotoStore.createThumbnails(
                                        context,
                                        app.repository.referencedPhotoNames(),
                                        overwrite = true,
                                    )
                                }
                            } catch (_: Exception) {
                                -1
                            }
                            fastModeBusy = false
                            optimizing = false
                            thumbnailError = when {
                                failures < 0 -> "Non è stato possibile creare le versioni ridotte delle foto. " +
                                    "Le foto originali restano intatte."
                                failures > 0 -> "Non è stato possibile creare $failures thumbnail. " +
                                    "Le foto originali restano intatte e verranno usate al loro posto."
                                else -> null
                            }
                            if (thumbnailError == null) {
                                Toast.makeText(context, "Immagini ottimizzate", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                )
            },
            dismissButton = {
                DialogDismissButton("Annulla", onClick = { showFastModeDialog = false })
            },
        )
    }

    if (optimizing) {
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

    thumbnailError?.let { message ->
        AlertDialog(
            onDismissRequest = { thumbnailError = null },
            shape = PonaroShape,
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Errore di ottimizzazione") },
            text = { Text(message) },
            confirmButton = {
                DialogConfirmButton("OK", onClick = { thumbnailError = null })
            },
        )
    }

    importing?.let { uri ->
        ConfirmDialog(
            title = "Importare il backup?",
            text = "Tutte le galline, razze, zone, covate e foto attuali verranno sostituite dai dati dell'archivio. L'app si riavvierà.",
            confirmLabel = "Importa",
            onConfirm = {
                scope.launch {
                    Backup.import(context, app.database, uri, app::importSettings).onFailure {
                        importError = it
                    }
                }
            },
            onDismiss = { importing = null },
            destructive = false,
        )
    }

    importError?.let { error ->
        val currentVersion = loadPackageInfo(context)?.versionName ?: "sconosciuta"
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
            onDismissRequest = { importError = null },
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
            confirmButton = {
                DialogConfirmButton("OK", onClick = { importError = null })
            },
        )
    }
}

@Composable
private fun SettingsRadio(
    selected: Boolean,
    title: String,
    subtitle: String? = null,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(PonaroShape)
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun SettingsSwitch(
    selected: Boolean,
    title: String,
    subtitle: String? = null,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(PonaroShape)
            .clickable(enabled = enabled) { onCheckedChange(!selected) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Column(Modifier.weight(1f).padding(start = 16.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Switch(checked = selected, onCheckedChange = onCheckedChange, enabled = enabled)
    }
}

@Composable
private fun SettingsAction(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(PonaroShape)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun InfoRow(
    icon: ImageVector,
    label: String,
    value: String? = null,
    onClick: (() -> Unit)? = null,
    link: Boolean = false,
    trailing: ImageVector? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text(label, style = MaterialTheme.typography.bodyLarge)
        if (value != null || trailing != null) {
            HorizontalDivider(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 6.dp),
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
            )
        }
        if (value != null) {
            Text(
                value,
                modifier = if (link && onClick != null) Modifier.clip(PonaroShape).clickable(onClick = onClick) else Modifier,
                style = MaterialTheme.typography.bodyMedium,
                color = if (link) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                textDecoration = if (link) TextDecoration.Underline else null,
            )
        }
        if (trailing != null && onClick != null) {
            IconButton(onClick = onClick, modifier = Modifier.size(32.dp)) {
                Icon(
                    trailing,
                    contentDescription = "Apri $label",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Suppress("DEPRECATION")
private fun loadPackageInfo(context: Context): PackageInfo? =
    runCatching { context.packageManager.getPackageInfo(context.packageName, 0) }.getOrNull()

private fun openUrl(context: Context, url: String) {
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
}
