package ErosM04.ponaro.ui.breeds

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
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
import ErosM04.ponaro.ui.components.DialogConfirmButton
import ErosM04.ponaro.ui.components.ImageCropperDialog
import ErosM04.ponaro.ui.components.NoSearchResults
import ErosM04.ponaro.ui.components.PhotoImage
import ErosM04.ponaro.ui.components.PhotoSource
import ErosM04.ponaro.ui.components.PhotoViewerDialog
import ErosM04.ponaro.ui.components.SearchField
import ErosM04.ponaro.ui.components.SearchIconButton
import ErosM04.ponaro.ui.components.SettingsIconButton
import ErosM04.ponaro.ui.components.TriStateField
import ErosM04.ponaro.ui.components.matchesSearch
import ErosM04.ponaro.ui.components.rememberBreedPhotos
import ErosM04.ponaro.ui.theme.PonaroShape
import ErosM04.ponaro.ui.theme.ponaroFabColors
import ErosM04.ponaro.util.breedAssetFolder

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BreedsScreen(repository: PonaroRepository, onOpenSettings: () -> Unit) {
    val viewModel: BreedsViewModel = viewModel(factory = viewModelFactory {
        initializer {
            BreedsViewModel(
                repository,
                this[androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY]!!,
            )
        }
    })
    val breeds by viewModel.breeds.collectAsStateWithLifecycle()
    val catalog = breeds.filter { !it.isHybrid }
    var searchActive by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    val visibleBreeds = catalog.filter { matchesSearch(it.name, query) }
    val (fabContainer, fabContent) = ponaroFabColors()
    var editor by remember { mutableStateOf<Breed?>(null) }
    var expanded by remember { mutableStateOf(setOf<Long>()) }
    var viewer by remember { mutableStateOf<PhotoSource?>(null) }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            Column {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                title = {
                    Column {
                        Text("Razze", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            "${catalog.size} ${if (catalog.size == 1) "razza" else "razze"} nel catalogo",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                actions = {
                    SearchIconButton(searchActive) {
                        searchActive = !searchActive
                        if (!searchActive) query = ""
                    }
                    SettingsIconButton(onOpenSettings)
                },
            )
            if (searchActive) {
                SearchField(
                    query = query,
                    onQueryChange = { query = it },
                    placeholder = "Cerca razze",
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                )
            }
            }
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { editor = Breed(name = "") },
                containerColor = fabContainer,
                contentColor = fabContent,
                shape = PonaroShape,
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("Nuova razza") },
            )
        },
    ) { padding ->
        if (catalog.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("Nessuna razza: aggiungine una.", color = Color.Black)
            }
        } else if (visibleBreeds.isEmpty()) {
            NoSearchResults("Nessuna razza trovata.", Modifier.padding(padding))
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 100.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(visibleBreeds, key = { it.id }) { breed ->
                    BreedCard(
                        breed = breed,
                        expanded = breed.id in expanded,
                        onToggle = {
                            expanded = if (breed.id in expanded) expanded - breed.id else expanded + breed.id
                        },
                        onEdit = { editor = breed },
                        onOpenPhoto = { viewer = it },
                    )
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

    viewer?.let { source ->
        PhotoViewerDialog(source = source, onDismiss = { viewer = null })
    }
}

@Composable
private fun BreedCard(
    breed: Breed,
    expanded: Boolean,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onOpenPhoto: (PhotoSource) -> Unit,
) {
    val photos = rememberBreedPhotos(breed)
    val expandable = photos.isNotEmpty()
    Surface(
        shape = PonaroShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        onClick = {
            if (expandable) onToggle() else if (!breed.isDefault) onEdit()
        },
        modifier = Modifier.fillMaxWidth().animateContentSize(),
    ) {
        Column {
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
                        gigante = breed.gigante,
                    )
                }
                if (!breed.isDefault) {
                    IconButton(onClick = onEdit, modifier = Modifier.size(32.dp).clip(CircleShape)) {
                        Icon(
                            Icons.Rounded.Settings,
                            contentDescription = "Modifica",
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                if (expandable) {
                    Icon(
                        Icons.Rounded.KeyboardArrowDown,
                        contentDescription = if (expanded) "Riduci" else "Espandi",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.rotate(if (expanded) 180f else 0f),
                    )
                }
            }
            AnimatedVisibility(visible = expanded && expandable) {
                Column {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    FlowRow(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        photos.forEach { source ->
                            Box(
                                modifier = Modifier
                                    .size(76.dp)
                                    .clip(PonaroShape)
                                    .clickable { onOpenPhoto(source) },
                            ) {
                                PhotoImage(
                                    source = source,
                                    contentDescription = breed.name,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                    }
                }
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
    var photos by remember(breed.id) { mutableStateOf(breed.photos) }
    var ovaiola by remember(breed.id) { mutableStateOf(breed.ovaiola) }
    var carne by remember(breed.id) { mutableStateOf(breed.carne) }
    var ornamentale by remember(breed.id) { mutableStateOf(breed.ornamentale) }
    var nana by remember(breed.id) { mutableStateOf(breed.nana) }
    var gigante by remember(breed.id) { mutableStateOf(breed.gigante) }
    var particolarita by remember(breed.id) { mutableStateOf(breed.particolarita.orEmpty()) }
    var confirmDelete by remember { mutableStateOf(false) }
    var showSaveInfo by remember { mutableStateOf(false) }
    var showDeleteInfo by remember { mutableStateOf(false) }
    var cropQueue by remember { mutableStateOf<List<Uri>>(emptyList()) }

    val photoLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        val free = (3 - photos.size).coerceAtLeast(0)
        cropQueue = cropQueue + uris.take(free)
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

            if (breed.isDefault) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    BreedAvatar(breed = breed, modifier = Modifier.size(76.dp), emojiSize = 34.sp)
                    Text(
                        "Immagini predefinite (assets/breeds/${breedAssetFolder(breed.name)}/)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                if (photos.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        photos.forEach { path ->
                            Box {
                                PhotoImage(
                                    source = PhotoSource.Stored(path),
                                    contentDescription = null,
                                    modifier = Modifier.size(92.dp).clip(PonaroShape),
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(4.dp)
                                        .size(24.dp)
                                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.9f), CircleShape)
                                        .clickable {
                                            photos = photos - path
                                            if (path !in breed.photos) onDeletePhoto(path)
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Rimuovi foto", modifier = Modifier.size(15.dp))
                                }
                            }
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (photos.size < 3) {
                        OutlinedButton(
                            shape = PonaroShape,
                            onClick = { photoLauncher.launch(arrayOf("image/*")) },
                        ) {
                            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (photos.isEmpty()) "Aggiungi foto" else "Aggiungi foto (${photos.size}/3)")
                        }
                    } else {
                        Text(
                            "Hai raggiunto il massimo di 3 foto.",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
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
            TriStateField("Nana", nana, { value ->
                nana = value
                if (value == true) gigante = false
            })
            TriStateField("Gigante", gigante, { value ->
                gigante = value
                if (value == true) nana = false
            })
            Spacer(Modifier.height(2.dp))
            OutlinedTextField(
                value = particolarita,
                onValueChange = { particolarita = it },
                label = { Text("Particolarità") },
                singleLine = true,
                shape = PonaroShape,
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Button(
                    onClick = {
                        onSave(
                            Breed(
                                id = breed.id,
                                name = name.trim(),
                                photo = photos.firstOrNull(),
                                photos = photos,
                                ovaiola = ovaiola,
                                carne = carne,
                                ornamentale = ornamentale,
                                nana = nana,
                                gigante = gigante,
                                particolarita = particolarita.trim().takeIf { it.isNotBlank() },
                                isHybrid = breed.isHybrid,
                                ancestry1Id = breed.ancestry1Id,
                                ancestry2Id = breed.ancestry2Id,
                                isDefault = breed.isDefault,
                            ),
                        )
                        (breed.photos - photos.toSet()).forEach(onDeletePhoto)
                    },
                    enabled = name.isNotBlank(),
                    shape = PonaroShape,
                    modifier = Modifier.weight(1f),
                ) { Text(if (breed.id == 0L) "Aggiungi razza" else "Salva razza") }
                IconButton(onClick = { showSaveInfo = true }) {
                    Icon(
                        Icons.Rounded.Info,
                        contentDescription = "Informazioni sul salvataggio",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (breed.id != 0L) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    OutlinedButton(
                        onClick = { confirmDelete = true },
                        shape = PonaroShape,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Elimina razza", color = MaterialTheme.colorScheme.error)
                    }
                    IconButton(onClick = { showDeleteInfo = true }) {
                        Icon(
                            Icons.Rounded.Info,
                            contentDescription = "Informazioni sull'eliminazione",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }

    cropQueue.firstOrNull()?.let { uri ->
        ImageCropperDialog(
            uri = uri,
            onDismiss = { cropQueue = cropQueue.drop(1) },
            onCropped = { bitmap ->
                onSaveCroppedPhoto(bitmap) { path ->
                    if (path != null) photos = (photos + path).take(3)
                }
                cropQueue = cropQueue.drop(1)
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

    if (showSaveInfo) {
        AlertDialog(
            onDismissRequest = { showSaveInfo = false },
            shape = PonaroShape,
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Salva razza") },
            text = {
                Text(
                    "Le caratteristiche aggiornate vengono applicate alle galline che non hanno personalizzazioni. " +
                        "Le modifiche fatte nella singola gallina restano invariate.",
                )
            },
            confirmButton = {
                DialogConfirmButton("Ok", onClick = { showSaveInfo = false })
            },
        )
    }

    if (showDeleteInfo) {
        AlertDialog(
            onDismissRequest = { showDeleteInfo = false },
            shape = PonaroShape,
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Elimina razza") },
            text = { Text("Le galline di questa razza avranno “Nessuna” come razza.") },
            confirmButton = {
                DialogConfirmButton("Ok", onClick = { showDeleteInfo = false })
            },
        )
    }
}
