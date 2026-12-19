package ErosM04.ponaro.ui.settings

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
import ErosM04.ponaro.data.DefaultTarget
import ErosM04.ponaro.data.MovementSortBy
import ErosM04.ponaro.data.PhotoStore
import ErosM04.ponaro.data.SortBy
import ErosM04.ponaro.ui.components.ConfirmDialog
import ErosM04.ponaro.ui.components.FormSection
import ErosM04.ponaro.ui.components.PonaroIcons
import ErosM04.ponaro.ui.theme.PonaroShape
import ErosM04.ponaro.ui.theme.ThemeMode
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Schermata delle impostazioni dell'app: tema, ordinamento, prestazioni, backup e info. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val app = context.applicationContext as PonaroApp
    val current by app.theme.collectAsState()
    val homeDefaults by app.homeDefaults.collectAsState()
    val ovenDefaults by app.ovenDefaults.collectAsState()
    val contiDefaults by app.contiDefaults.collectAsState()
    var target by remember { mutableStateOf(DefaultTarget.HOME) }
    val defaults = if (target == DefaultTarget.OVEN) ovenDefaults else homeDefaults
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
                onSuccess = { context.getString(R.string.backup_exported) },
                onFailure = { context.getString(R.string.backup_export_failed, it.message) },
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            FormSection(stringResource(R.string.settings_section_theme), spacing = 2.dp) {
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
                            Text(stringResource(mode.labelRes), style = MaterialTheme.typography.bodyLarge)
                            if (mode == ThemeMode.SYSTEM) {
                                Text(
                                    stringResource(R.string.settings_theme_system_subtitle),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                FormSection(stringResource(R.string.settings_section_screen), spacing = 2.dp) {
                    DefaultTarget.entries.forEach { option ->
                        SettingsRadio(
                            selected = target == option,
                            title = stringResource(option.labelRes),
                            subtitle = stringResource(
                                when (option) {
                                    DefaultTarget.HOME -> R.string.settings_target_home_subtitle
                                    DefaultTarget.OVEN -> R.string.settings_target_oven_subtitle
                                    DefaultTarget.CONTI -> R.string.settings_target_conti_subtitle
                                },
                            ),
                            onClick = { target = option },
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(bottomStart = 22.dp, bottomEnd = 22.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp, bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        val subSectionModifier = Modifier.fillMaxWidth(0.93f)
                        FormSection(
                            stringResource(R.string.settings_section_sort),
                            modifier = subSectionModifier,
                            spacing = 2.dp,
                        ) {
                            if (target == DefaultTarget.CONTI) {
                                MovementSortBy.entries.forEach { option ->
                                    SettingsRadio(
                                        selected = contiDefaults.sortBy == option,
                                        title = stringResource(option.labelRes),
                                        onClick = { app.setDefaultMovementSort(option) },
                                    )
                                }
                            } else {
                                SortBy.entries.filter {
                                    if (target == DefaultTarget.OVEN) it != SortBy.ADDED else it != SortBy.DEPARTURE
                                }.forEach { option ->
                                    SettingsRadio(
                                        selected = defaults.sortBy == option,
                                        title = stringResource(option.labelRes),
                                        onClick = { app.setDefaultSort(target, option) },
                                    )
                                }
                            }
                        }
                        FormSection(
                            stringResource(R.string.settings_section_order),
                            modifier = subSectionModifier,
                            spacing = 2.dp,
                        ) {
                            val ascending = if (target == DefaultTarget.CONTI) contiDefaults.ascending else defaults.ascending
                            SettingsRadio(
                                selected = ascending,
                                title = stringResource(R.string.settings_order_ascending),
                                onClick = {
                                    if (target == DefaultTarget.CONTI) app.setDefaultMovementOrder(true)
                                    else app.setDefaultOrder(target, true)
                                },
                            )
                            SettingsRadio(
                                selected = !ascending,
                                title = stringResource(R.string.settings_order_descending),
                                onClick = {
                                    if (target == DefaultTarget.CONTI) app.setDefaultMovementOrder(false)
                                    else app.setDefaultOrder(target, false)
                                },
                            )
                        }
                        if (target != DefaultTarget.CONTI) {
                            FormSection(
                                stringResource(R.string.settings_section_layout),
                                modifier = subSectionModifier,
                                spacing = 2.dp,
                            ) {
                                SettingsRadio(
                                    selected = !defaults.grid,
                                    title = stringResource(R.string.settings_layout_list),
                                    subtitle = stringResource(R.string.settings_layout_list_subtitle),
                                    onClick = { app.setDefaultLayout(target, false) },
                                )
                                SettingsRadio(
                                    selected = defaults.grid,
                                    title = stringResource(R.string.settings_layout_grid),
                                    subtitle = stringResource(R.string.settings_layout_grid_subtitle),
                                    onClick = { app.setDefaultLayout(target, true) },
                                )
                            }
                        }
                    }
                }
            }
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
        OptimizingDialog()
    }

    thumbnailError?.let { message ->
        ThumbnailErrorDialog(message = message, onDismiss = { thumbnailError = null })
    }

    importing?.let { uri ->
        ConfirmDialog(
            title = stringResource(R.string.backup_import_confirm_title),
            text = stringResource(R.string.backup_import_confirm_text),
            confirmLabel = stringResource(R.string.backup_import_confirm_button),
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
        ImportErrorDialog(
            error = error,
            currentVersion = loadPackageInfo(context)?.versionName ?: stringResource(R.string.backup_unknown_version),
            onDismiss = { importError = null },
        )
    }
}
