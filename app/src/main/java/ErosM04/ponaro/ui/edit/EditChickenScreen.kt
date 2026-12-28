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
import androidx.compose.ui.res.stringResource
import ErosM04.ponaro.R
import ErosM04.ponaro.data.PhotoStore
import ErosM04.ponaro.data.PonaroRepository
import ErosM04.ponaro.ui.components.ClutchDialog
import ErosM04.ponaro.ui.components.ConfirmDialog
import ErosM04.ponaro.ui.components.ImageCropperDialog
import ErosM04.ponaro.ui.components.PonaroSnackbarHost
import ErosM04.ponaro.ui.components.rememberPonaroSnackbar
import ErosM04.ponaro.ui.theme.PonaroShape

/** Label for the sex value shown in the sex-change and rename dialogs. */
@Composable
private fun sexLabel(sex: ErosM04.ponaro.data.Sex?): String = stringResource(
    when (sex) {
        ErosM04.ponaro.data.Sex.MALE -> R.string.comp_male
        ErosM04.ponaro.data.Sex.FEMALE -> R.string.comp_female
        null -> R.string.comp_unknown
    },
)

/** Screen to edit or create a chicken with photos, form and confirmation dialogs. */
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
    val deathDateError = stringResource(R.string.edit_death_date_error)
    val thisChicken = stringResource(R.string.edit_this_chicken)
    var confirmDelete by remember { mutableStateOf(false) }
    var showClutchDialog by remember { mutableStateOf(false) }
    var pendingCamera by remember { mutableStateOf<Uri?>(null) }
    var cropQueue by remember { mutableStateOf<List<Uri>>(emptyList()) }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        val free = if (state.inOven) 1 else (3 - state.photos.size).coerceAtLeast(0)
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
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.edit_back))
                    }
                },
                title = {
                    Text(if (state.isNew) stringResource(R.string.edit_title_new) else stringResource(R.string.edit_title_edit), style = MaterialTheme.typography.titleLarge)
                },
                actions = {
                    if (!state.isNew) {
                        IconButton(onClick = { confirmDelete = true }) {
                            Icon(Icons.Rounded.Delete, contentDescription = stringResource(R.string.edit_delete_cd))
                        }
                    }
                    if (state.saving) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp).padding(end = 4.dp), strokeWidth = 2.dp)
                    } else {
                        IconButton(onClick = { viewModel.save(onBack) }) {
                            Icon(Icons.Rounded.Check, contentDescription = stringResource(R.string.edit_save_cd), tint = MaterialTheme.colorScheme.primary)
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
                Text(if (state.isNew) stringResource(R.string.edit_add_to_coop) else stringResource(R.string.edit_save_changes))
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
                    Text(stringResource(R.string.edit_delete_chicken), color = MaterialTheme.colorScheme.error)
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
            title = stringResource(R.string.edit_delete_dialog_title, state.name.ifBlank { thisChicken }),
            text = stringResource(R.string.edit_delete_dialog_text),
            onConfirm = { viewModel.delete(onBack) },
            onDismiss = { confirmDelete = false },
        )
    }

    if (state.askSexChange) {
        ConfirmDialog(
            title = stringResource(R.string.edit_sex_change_title, state.name.ifBlank { thisChicken }),
            text = stringResource(R.string.edit_sex_change_text),
            confirmLabel = stringResource(R.string.edit_sex_change_confirm),
            onConfirm = viewModel::confirmSexChange,
            onDismiss = viewModel::cancelSexChange,
            destructive = false,
        )
    }

    state.nameChange?.let { prompt ->
        val oldSex = sexLabel(prompt.oldSex)
        val newSex = sexLabel(prompt.newSex)
        ConfirmDialog(
            title = stringResource(R.string.edit_rename_title),
            text = stringResource(R.string.edit_rename_text, oldSex, newSex, prompt.newName),
            confirmLabel = stringResource(R.string.edit_rename_confirm),
            onConfirm = viewModel::confirmNameChange,
            onDismiss = viewModel::dismissNameChange,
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
