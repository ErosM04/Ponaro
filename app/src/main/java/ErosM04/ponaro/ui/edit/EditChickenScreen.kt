package ErosM04.ponaro.ui.edit

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import ErosM04.ponaro.data.PhotoStore
import ErosM04.ponaro.data.PonaroRepository
import ErosM04.ponaro.ui.clutches.ClutchDialog
import ErosM04.ponaro.ui.components.ConfirmDialog
import ErosM04.ponaro.ui.components.ImageCropperDialog
import ErosM04.ponaro.ui.components.PonaroSnackbarHost
import ErosM04.ponaro.ui.components.rememberPonaroSnackbar
import ErosM04.ponaro.ui.theme.PonaroShape

/** Schermata di modifica o creazione di una gallina con foto, form e finestre di conferma. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditChickenScreen(
    repository: PonaroRepository,
    chickenId: Long,
    onBack: () -> Unit,
) {
    val viewModel: EditChickenViewModel = viewModel(
        key = "edit_$chickenId",
        factory = viewModelFactory {
            initializer {
                EditChickenViewModel(
                    repository,
                    this[androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY]!!,
                    chickenId,
                )
            }
        },
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbar = rememberPonaroSnackbar()
    val deathDateError = "La data di dipartita deve essere uguale o successiva a quella di nascita"
    var confirmDelete by remember { mutableStateOf(false) }
    var showClutchDialog by remember { mutableStateOf(false) }
    var pendingCamera by remember { mutableStateOf<Uri?>(null) }
    var cropQueue by remember { mutableStateOf<List<Uri>>(emptyList()) }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        val free = (3 - state.photos.size).coerceAtLeast(0)
        cropQueue = cropQueue + uris.take(free)
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture(),
    ) { success ->
        val uri = pendingCamera
        pendingCamera = null
        if (success && uri != null) cropQueue = cropQueue + uri
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            Column {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Indietro")
                    }
                },
                title = {
                    Text(if (state.isNew) "Nuova gallina" else "Modifica gallina", style = MaterialTheme.typography.titleLarge)
                },
                actions = {
                    if (!state.isNew) {
                        IconButton(onClick = { confirmDelete = true }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Elimina")
                        }
                    }
                    if (state.saving) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp).padding(end = 4.dp), strokeWidth = 2.dp)
                    } else {
                        IconButton(onClick = { viewModel.save(onBack) }) {
                            Icon(Icons.Rounded.Check, contentDescription = "Salva", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                },
            )
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize()) {
        if (state.loading) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ChickenPhotoSection(
                photos = state.photos,
                inOven = state.inOven,
                onRemove = viewModel::removePhoto,
                onMove = viewModel::movePhoto,
                onGallery = { galleryLauncher.launch(arrayOf("image/*")) },
                onCamera = {
                    PhotoStore.newCameraUri(context)?.let { uri ->
                        pendingCamera = uri
                        cameraLauncher.launch(uri)
                    }
                },
            )
            ChickenIdentitySection(state, viewModel, snackbar, deathDateError)
            ChickenBreedSection(state, viewModel, snackbar)
            ChickenLineageSection(state, viewModel, snackbar)
            ChickenClutchesSection(state, viewModel) { showClutchDialog = true }

            state.error?.let {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            }

            Button(
                onClick = { viewModel.save(onBack) },
                enabled = !state.saving,
                shape = PonaroShape,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(if (state.isNew) "Aggiungi al pollaio" else "Salva modifiche")
            }
            if (!state.isNew) {
                OutlinedButton(
                    onClick = { confirmDelete = true },
                    shape = PonaroShape,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Elimina gallina", color = MaterialTheme.colorScheme.error)
                }
            }
            Spacer(Modifier.height(24.dp))
        }
        PonaroSnackbarHost(
            snackbar.hostState,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = padding.calculateTopPadding()),
        )
        }
        }
    }

    if (confirmDelete) {
        ConfirmDialog(
            title = "Eliminare ${state.name.ifBlank { "questa gallina" }}?",
            text = "Verranno eliminate anche le sue covate e le foto.",
            onConfirm = { viewModel.delete(onBack) },
            onDismiss = { confirmDelete = false },
        )
    }

    if (state.askSexChange) {
        ConfirmDialog(
            title = "Cambiare sesso a ${state.name.ifBlank { "questa gallina" }}?",
            text = "Se prosegui, le covate associate a questa gallina verranno eliminate. " +
                "Nelle altre galline verranno rimossi i riferimenti a lei come gallina covatrice " +
                "e alle sue covate come covata di origine.",
            confirmLabel = "Transizione 🏳️‍⚧️",
            onConfirm = viewModel::confirmSexChange,
            onDismiss = viewModel::cancelSexChange,
            destructive = false,
        )
    }

    cropQueue.firstOrNull()?.let { uri ->
        ImageCropperDialog(
            uri = uri,
            onDismiss = { cropQueue = cropQueue.drop(1) },
            onCropped = { bitmap ->
                viewModel.addPhoto(bitmap)
                cropQueue = cropQueue.drop(1)
            },
        )
    }

    if (showClutchDialog) {
        val hen = state.chickens.find { it.id == state.id }
        if (hen != null) {
            ClutchDialog(
                hens = listOf(hen),
                initialHenId = hen.id,
                onDismiss = { showClutchDialog = false },
                onSave = { clutch ->
                    viewModel.addClutch(clutch.startDay, clutch.endDay, clutch.eggs, clutch.chicks)
                },
            )
        }
    }
}
