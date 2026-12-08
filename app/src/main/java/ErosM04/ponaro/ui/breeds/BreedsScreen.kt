package ErosM04.ponaro.ui.breeds

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import ErosM04.ponaro.data.Breed
import ErosM04.ponaro.data.PonaroRepository
import ErosM04.ponaro.ui.components.BreedAvatar
import ErosM04.ponaro.ui.components.CharacteristicChips
import ErosM04.ponaro.ui.components.ConfirmDialog
import ErosM04.ponaro.ui.components.ImageCropperDialog
import ErosM04.ponaro.ui.components.TriStateField
import ErosM04.ponaro.ui.theme.PonaroShape
import ErosM04.ponaro.util.breedAssetFile

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BreedsScreen(repository: PonaroRepository) {
    val viewModel: BreedsViewModel = viewModel(factory = viewModelFactory {
        initializer {
            BreedsViewModel(
                repository,
                this[androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY]!!,
            )
        }
    })
    val breeds by viewModel.breeds.collectAsStateWithLifecycle()
    val visibleBreeds = breeds.filter { !it.isHybrid }
    var editor by remember { mutableStateOf<Breed?>(null) }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                title = {
                    Column {
                        Text("Razze", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            "${visibleBreeds.size} ${if (visibleBreeds.size == 1) "razza" else "razze"} nel catalogo",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { editor = Breed(name = "") },
                shape = PonaroShape,
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("Nuova razza") },
            )
        },
    ) { padding ->
        if (visibleBreeds.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("Nessuna razza: aggiungine una.", color = Color.Black)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 100.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(visibleBreeds, key = { it.id }) { breed ->
                    BreedCard(breed = breed, onClick = { if (!breed.isDefault) editor = breed })
                }
            }
        }
    }

    editor?.let { breed ->
        BreedEditorSheet(
            breed = breed,
            onDismiss = { editor = null },
            onSaveCroppedPhoto = viewModel::saveCroppedPhoto,
            onSave = { saved -> viewModel.save(saved) { editor = null } },
            onDelete = { viewModel.delete(it) },
            onDeletePhoto = viewModel::deletePhoto,
        )
    }
}

@Composable
private fun BreedCard(breed: Breed, onClick: () -> Unit) {
    Surface(
        shape = PonaroShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        onClick = onClick,
        enabled = !breed.isDefault,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            BreedAvatar(breed, Modifier.size(58.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    breed.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (breed.isDefault) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                CharacteristicChips(
                    ovaiola = breed.ovaiola,
                    carne = breed.carne,
                    ornamentale = breed.ornamentale,
                    nana = breed.nana,
                    particolarita = breed.particolarita,
                    onlyActive = true,
                )
            }
            if (!breed.isDefault) {
                Icon(
                    Icons.Rounded.Settings,
                    contentDescription = "Modifica",
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BreedEditorSheet(
    breed: Breed,
    onDismiss: () -> Unit,
    onSaveCroppedPhoto: (android.graphics.Bitmap, (String?) -> Unit) -> Unit,
    onSave: (Breed) -> Unit,
    onDelete: (Breed) -> Unit,
    onDeletePhoto: (String?) -> Unit,
) {
    var name by remember(breed.id) { mutableStateOf(breed.name) }
    var photo by remember(breed.id) { mutableStateOf(breed.photo) }
    var ovaiola by remember(breed.id) { mutableStateOf(breed.ovaiola) }
    var carne by remember(breed.id) { mutableStateOf(breed.carne) }
    var ornamentale by remember(breed.id) { mutableStateOf(breed.ornamentale) }
    var nana by remember(breed.id) { mutableStateOf(breed.nana) }
    var particolarita by remember(breed.id) { mutableStateOf(breed.particolarita.orEmpty()) }
    var confirmDelete by remember { mutableStateOf(false) }
    var cropUri by remember { mutableStateOf<Uri?>(null) }

    val photoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) cropUri = uri
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                if (breed.id == 0L) "Nuova razza" else "Modifica razza",
                style = MaterialTheme.typography.headlineSmall,
            )

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                BreedAvatar(
                    breed = breed,
                    modifier = Modifier.size(76.dp),
                    emojiSize = 34.sp,
                    photo = photo,
                )
                if (breed.isDefault) {
                    Text(
                        "Immagine predefinita (assets/breeds/${breedAssetFile(breed.name)})",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            shape = PonaroShape,
                            onClick = { photoLauncher.launch(arrayOf("image/*")) },
                        ) {
                            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (photo == null) "Aggiungi foto" else "Cambia foto")
                        }
                        if (photo != null) {
                            OutlinedButton(shape = PonaroShape, onClick = { photo = null }) {
                                Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Rimuovi")
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Nome della razza") },
                singleLine = true,
                shape = PonaroShape,
                modifier = Modifier.fillMaxWidth(),
            )

            TriStateField("Ovaiola", ovaiola, { ovaiola = it })
            TriStateField("Da carne", carne, { carne = it })
            TriStateField("Ornamentale", ornamentale, { ornamentale = it })
            TriStateField("Nana", nana, { nana = it })
            Spacer(Modifier.height(2.dp))
            OutlinedTextField(
                value = particolarita,
                onValueChange = { particolarita = it },
                label = { Text("Particolarità") },
                singleLine = true,
                shape = PonaroShape,
                modifier = Modifier.fillMaxWidth(),
            )

            Button(
                onClick = {
                    onSave(
                        Breed(
                            id = breed.id,
                            name = name.trim(),
                            photo = if (breed.isDefault) null else photo,
                            ovaiola = ovaiola,
                            carne = carne,
                            ornamentale = ornamentale,
                            nana = nana,
                            particolarita = particolarita.trim().takeIf { it.isNotBlank() },
                            isHybrid = breed.isHybrid,
                            ancestry1Id = breed.ancestry1Id,
                            ancestry2Id = breed.ancestry2Id,
                            isDefault = breed.isDefault,
                        ),
                    )
                    if (!breed.isDefault && breed.photo != photo) onDeletePhoto(breed.photo)
                },
                enabled = name.isNotBlank(),
                shape = PonaroShape,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(if (breed.id == 0L) "Aggiungi razza" else "Salva razza") }

            if (breed.id != 0L) {
                OutlinedButton(
                    onClick = { confirmDelete = true },
                    shape = PonaroShape,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Elimina razza", color = MaterialTheme.colorScheme.error)
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }

    cropUri?.let { uri ->
        ImageCropperDialog(
            uri = uri,
            onDismiss = { cropUri = null },
            onCropped = { bitmap ->
                onSaveCroppedPhoto(bitmap) { path -> if (path != null) photo = path }
                cropUri = null
            },
        )
    }

    if (confirmDelete) {
        ConfirmDialog(
            title = "Eliminare ${breed.name}?",
            text = "Le galline e le razze che la usano resteranno senza riferimento.",
            onConfirm = {
                onDelete(breed)
                onDismiss()
            },
            onDismiss = { confirmDelete = false },
        )
    }
}
