package ErosM04.ponaro.ui.settings

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LogoDev
import androidx.compose.material.icons.rounded.Report
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.pm.PackageInfoCompat
import ErosM04.ponaro.PonaroApp
import ErosM04.ponaro.R
import ErosM04.ponaro.data.Backup
import ErosM04.ponaro.data.BackupImportMode
import ErosM04.ponaro.data.DefaultTarget
import ErosM04.ponaro.data.MovementSortBy
import ErosM04.ponaro.data.PhotoStore
import ErosM04.ponaro.data.SortBy
import ErosM04.ponaro.data.eatenMeatPriceCents
import ErosM04.ponaro.data.treeFolderDisplayName
import ErosM04.ponaro.ui.components.FormSection
import ErosM04.ponaro.ui.components.InfoDialog
import ErosM04.ponaro.ui.components.LoadingDialog
import ErosM04.ponaro.ui.components.PonaroIcons
import ErosM04.ponaro.ui.components.PonaroSnackbarHost
import ErosM04.ponaro.ui.components.rememberPonaroSnackbar
import ErosM04.ponaro.ui.theme.PonaroShape
import ErosM04.ponaro.ui.theme.ThemeMode
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** App settings screen: theme, sorting, performance, backup and info. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val app = context.applicationContext as PonaroApp
    val current by app.theme.collectAsState()
    val homeDefaults by app.homeDefaults.collectAsState()
    val ovenDefaults by app.ovenDefaults.collectAsState()
    val contiDefaults by app.contiDefaults.collectAsState()
    val clutchesDefaults by app.clutchesDefaults.collectAsState()
    val photoFolder by app.photoSaveFolder.collectAsState()
    var target by remember { mutableStateOf(DefaultTarget.HOME) }
    val defaults = if (target == DefaultTarget.OVEN) ovenDefaults else homeDefaults
    val scope = rememberCoroutineScope()
    val snackbar = rememberPonaroSnackbar()
    var importing by remember { mutableStateOf<Uri?>(null) }
    var importError by remember { mutableStateOf<Throwable?>(null) }
    val settings by app.repository.settings().collectAsState(initial = null)
    val fastMode = settings?.fastMode == true
    var showFastModeDialog by remember { mutableStateOf(false) }
    var fastModeBusy by remember { mutableStateOf(false) }
    var optimizing by remember { mutableStateOf(false) }
    var thumbnailError by remember { mutableStateOf<String?>(null) }
    var editingEatenValue by remember { mutableStateOf(false) }
    var showEatenInfo by remember { mutableStateOf(false) }
    val eatenMeatValueCents = eatenMeatPriceCents(settings)

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip"),
    ) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            val message = Backup.export(context, app.database, uri, app.exportSettings()).fold(
                onSuccess = { context.getString(R.string.backup_exported) },
                onFailure = { context.getString(R.string.backup_export_failed, it.message) },
            )
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
        }
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri -> importing = uri }
    val folderPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        if (uri != null) {
            app.setPhotoSaveFolder(uri.toString(), treeFolderDisplayName(context, uri))
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.settings_back))
                    }
                },
                title = {
                    Column {
                        Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.headlineMedium)
                        Text(
                            stringResource(R.string.settings_subtitle),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ThemeSettingsSection(current = current, onSelect = app::setTheme)
            DefaultSettingsSection(
                app = app,
                target = target,
                onTargetChange = { target = it },
                homeDefaults = homeDefaults,
                ovenDefaults = ovenDefaults,
                contiDefaults = contiDefaults,
                clutchesDefaults = clutchesDefaults,
            )
            PhotoSaveSettingsSection(
                folderName = photoFolder.displayName ?: stringResource(R.string.photo_save_folder_downloads),
                custom = photoFolder.treeUri != null,
                onChoose = { folderPicker.launch(null) },
                onReset = { app.setPhotoSaveFolder(null, null) },
                onInfo = {
                    snackbar.show(
                        context.getString(R.string.settings_photo_info_text),
                        durationMillis = 10_000L,
                    )
                },
            )
            EatenMeatSettingsSection(
                valueCents = eatenMeatValueCents,
                onEdit = { editingEatenValue = true },
                onInfo = { showEatenInfo = true },
            )
            FormSection(stringResource(R.string.settings_section_performance), spacing = 2.dp) {
                SettingsSwitch(
                    selected = fastMode,
                    title = stringResource(R.string.settings_fast_mode_title),
                    subtitle = stringResource(R.string.settings_fast_mode_subtitle),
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
                                Toast.makeText(context, context.getString(R.string.settings_thumbnails_deleted), Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                )
            }
            FormSection(stringResource(R.string.settings_section_backup), spacing = 2.dp) {
                SettingsAction(
                    icon = Icons.Rounded.FileUpload,
                    title = stringResource(R.string.settings_export_backup),
                    subtitle = stringResource(R.string.settings_export_subtitle),
                    onClick = { exportLauncher.launch("ponaro-backup-${LocalDate.now()}.zip") },
                )
                SettingsAction(
                    icon = Icons.Rounded.FileDownload,
                    title = stringResource(R.string.settings_import_backup),
                    subtitle = stringResource(R.string.settings_import_subtitle),
                    onClick = { importLauncher.launch(arrayOf("*/*")) },
                )
            }
            FormSection(stringResource(R.string.settings_section_about), spacing = 12.dp) {
                val info = remember(context) { loadPackageInfo(context) }
                InfoRow(
                    icon = PonaroIcons.Mobile,
                    label = stringResource(R.string.settings_app_name),
                    value = context.applicationInfo.loadLabel(context.packageManager).toString(),
                    // 12dp gap + 3dp here = 15dp between the title and the first row.
                    modifier = Modifier.padding(top = 3.dp),
                )
                InfoRow(
                    icon = PonaroIcons.Steppers,
                    label = stringResource(R.string.settings_version),
                    value = stringResource(R.string.settings_version_value, info?.versionName ?: "?"),
                )
                InfoRow(
                    icon = PonaroIcons.Steppers,
                    label = stringResource(R.string.settings_build_number),
                    value = info?.let { PackageInfoCompat.getLongVersionCode(it).toString() } ?: "?",
                )
                InfoRow(
                    icon = PonaroIcons.GitHub,
                    label = stringResource(R.string.settings_github_project),
                    onClick = { openUrl(context, "https://github.com/ErosM04/Ponaro") },
                    trailing = Icons.Rounded.Link,
                )
                InfoRow(
                    icon = Icons.Rounded.LogoDev,
                    label = stringResource(R.string.settings_creator),
                    value = "ErosM04",
                    onClick = { openUrl(context, "https://github.com/ErosM04") },
                    link = true,
                )
                InfoRow(
                    icon = Icons.Rounded.Report,
                    label = stringResource(R.string.settings_report_issues),
                    onClick = { openUrl(context, "https://github.com/ErosM04/Ponaro/issues") },
                    trailing = Icons.Rounded.Link,
                )
            }
            Spacer(Modifier.height(100.dp))
        }
        PonaroSnackbarHost(
            snackbar.hostState,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = padding.calculateTopPadding()),
        )
        }
    }

    if (showFastModeDialog) {
        FastModeConfirmDialog(
            onConfirm = {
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
                        failures < 0 -> context.getString(R.string.settings_thumbnail_error)
                        failures > 0 -> context.getString(R.string.settings_thumbnail_partial_error, failures)
                        else -> null
                    }
                    if (thumbnailError == null) {
                        Toast.makeText(context, context.getString(R.string.settings_images_optimized), Toast.LENGTH_SHORT).show()
                    }
                }
            },
            onDismiss = { showFastModeDialog = false },
        )
    }

    if (optimizing) {
        LoadingDialog(
            title = stringResource(R.string.settings_optimizing_title),
            text = stringResource(R.string.settings_optimizing_text),
        )
    }

    thumbnailError?.let { message ->
        ThumbnailErrorDialog(message = message, onDismiss = { thumbnailError = null })
    }

    if (editingEatenValue) {
        EatenMeatValueDialog(
            initialCents = eatenMeatValueCents,
            onConfirm = { cents -> scope.launch { app.repository.setEatenMeatValueCents(cents) } },
            onDismiss = { editingEatenValue = false },
        )
    }

    if (showEatenInfo) {
        InfoDialog(
            title = stringResource(R.string.settings_section_eaten_meat),
            text = stringResource(R.string.eaten_meat_info_short),
            onDismiss = { showEatenInfo = false },
        )
    }

    importing?.let { uri ->
        ImportBackupDialog(
            onReplace = {
                importing = null
                scope.launch {
                    Backup.import(
                        context,
                        app.database,
                        uri,
                        app::importSettings,
                        BackupImportMode.REPLACE,
                    ).onFailure { importError = it }
                }
            },
            onMerge = {
                importing = null
                scope.launch {
                    Backup.import(
                        context,
                        app.database,
                        uri,
                        app::importSettings,
                        BackupImportMode.MERGE,
                    ).onFailure { importError = it }
                }
            },
            onDismiss = { importing = null },
        )
    }

    importError?.let { error ->
        ImportErrorDialog(
            error = error,
            currentVersion = loadPackageInfo(context)?.versionName ?: stringResource(R.string.backup_unknown_version),
            onDismiss = { importError = null },
        )
    }
}