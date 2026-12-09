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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.unit.dp
import ErosM04.ponaro.PonaroApp
import ErosM04.ponaro.data.Backup
import ErosM04.ponaro.ui.components.ConfirmDialog
import ErosM04.ponaro.ui.components.FormSection
import ErosM04.ponaro.ui.theme.PonaroShape
import ErosM04.ponaro.ui.theme.ThemeMode
import java.time.LocalDate
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen() {
    val context = LocalContext.current
    val app = context.applicationContext as PonaroApp
    val current by app.theme.collectAsState()
    val scope = rememberCoroutineScope()
    var importing by remember { mutableStateOf<Uri?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream"),
    ) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            val message = Backup.export(context, app.database, uri).fold(
                onSuccess = { "Database esportato" },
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
            FormSection("Backup", spacing = 2.dp) {
                SettingsAction(
                    icon = Icons.Rounded.FileUpload,
                    title = "Esporta database",
                    subtitle = "Salva un file .db con tutti i dati",
                    onClick = { exportLauncher.launch("ponaro-backup-${LocalDate.now()}.db") },
                )
                SettingsAction(
                    icon = Icons.Rounded.FileDownload,
                    title = "Importa database",
                    subtitle = "Sostituisce i dati attuali e riavvia l'app",
                    onClick = { importLauncher.launch(arrayOf("*/*")) },
                )
                Text(
                    "Il backup contiene solo il database: le foto non sono incluse.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp, bottom = 6.dp),
                )
            }
            Spacer(Modifier.height(100.dp))
        }
    }

    importing?.let { uri ->
        ConfirmDialog(
            title = "Importare il database?",
            text = "Tutte le galline, razze, zone e covate attuali verranno sostituite dai dati del file. L'app si riavvierà.",
            confirmLabel = "Importa",
            onConfirm = {
                scope.launch {
                    Backup.import(context, app.database, uri).onFailure {
                        Toast.makeText(context, "Importazione non riuscita: ${it.message}", Toast.LENGTH_LONG).show()
                    }
                }
            },
            onDismiss = { importing = null },
        )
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
