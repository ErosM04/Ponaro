package ErosM04.ponaro.ui.edit

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import coil3.compose.AsyncImage
import ErosM04.ponaro.data.CHICKEN_NAME_MAX_CHARS
import ErosM04.ponaro.data.CHICKEN_NOTES_MAX_CHARS
import ErosM04.ponaro.data.PARTICOLARITA_MAX_CHARS
import ErosM04.ponaro.data.PhotoStore
import ErosM04.ponaro.data.PonaroRepository
import ErosM04.ponaro.data.Sex
import ErosM04.ponaro.ui.clutches.ClutchDialog
import ErosM04.ponaro.ui.components.BreedAvatarSmall
import ErosM04.ponaro.ui.components.ChickenAvatarSmall
import ErosM04.ponaro.ui.components.ConfirmDialog
import ErosM04.ponaro.ui.components.DateField
import ErosM04.ponaro.ui.components.FormSection
import ErosM04.ponaro.ui.components.ImageCropperDialog
import ErosM04.ponaro.ui.components.PickerField
import ErosM04.ponaro.ui.components.PonaroSnackbarHost
import ErosM04.ponaro.ui.components.rememberPonaroSnackbar
import ErosM04.ponaro.ui.components.TriStateField
import ErosM04.ponaro.ui.components.limitText
import ErosM04.ponaro.ui.theme.FemaleRose
import ErosM04.ponaro.ui.theme.MaleBlue
import ErosM04.ponaro.ui.theme.PonaroShape
import ErosM04.ponaro.ui.theme.zoneColor
import ErosM04.ponaro.util.clutchEnd
import ErosM04.ponaro.util.clutchName
import ErosM04.ponaro.util.formatDate
import kotlinx.coroutines.launch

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
            // Photos
            FormSection("Foto (max 3)") {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    state.photos.forEachIndexed { index, path ->
                        Box {
                            AsyncImage(
                                model = PhotoStore.thumbFile(context, path),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(92.dp).clip(PonaroShape),
                            )
                            if (!state.inOven) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(4.dp)
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.9f), CircleShape)
                                        .clickable { viewModel.removePhoto(path) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Rimuovi foto", modifier = Modifier.size(15.dp))
                                }
                                if (index > 0) {
                                    PhotoMoveButton(
                                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                                        description = "Sposta a sinistra",
                                        modifier = Modifier.align(Alignment.BottomStart),
                                        onClick = { viewModel.movePhoto(index, -1) },
                                    )
                                }
                                if (index < state.photos.lastIndex) {
                                    PhotoMoveButton(
                                        icon = Icons.AutoMirrored.Rounded.ArrowForward,
                                        description = "Sposta a destra",
                                        modifier = Modifier.align(Alignment.BottomEnd),
                                        onClick = { viewModel.movePhoto(index, 1) },
                                    )
                                }
                            }
                        }
                    }
                }
                if (!state.inOven && state.photos.size < 3) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            shape = PonaroShape,
                            onClick = {
                                galleryLauncher.launch(arrayOf("image/*"))
                            },
                        ) {
                            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("Galleria")
                        }
                        OutlinedButton(
                            shape = PonaroShape,
                            onClick = {
                                PhotoStore.newCameraUri(context)?.let { uri ->
                                    pendingCamera = uri
                                    cameraLauncher.launch(uri)
                                }
                            },
                        ) {
                            Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("Scatta")
                        }
                    }
                }
            }

            // Identity
            FormSection("Caratteristiche", spacing = 16.dp) {
                OutlinedTextField(
                    value = state.name,
                    onValueChange = {
                        limitText(
                            it,
                            CHICKEN_NAME_MAX_CHARS,
                            viewModel::setName,
                        ) { snackbar.show("Raggiunto il limite di $CHICKEN_NAME_MAX_CHARS caratteri") }
                    },
                    label = { Text("Nome") },
                    placeholder = { Text("Automatico se vuoto") },
                    singleLine = true,
                    shape = PonaroShape,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    if (state.isNew) "Se lasci il nome vuoto verrà generato in automatico."
                    else "Lascia vuoto per rigenerare il nome automatico.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                SexSelector(state.sex, viewModel::setSex)
                DateField(
                    label = "Data di nascita",
                    epochDay = state.birthDate,
                    onPick = { picked ->
                        val departure = state.deathDate
                        if (departure != null && picked > departure) {
                            viewModel.setDeathDate(null)
                            snackbar.show(deathDateError, long = true)
                        }
                        viewModel.setBirthDate(picked)
                    },
                    onClear = { viewModel.setBirthDate(null) },
                    modifier = Modifier.fillMaxWidth(),
                )
                if (state.inOven) {
                    DateField(
                        label = "Data di dipartita",
                        epochDay = state.deathDate,
                        onPick = { picked ->
                            val birth = state.birthDate
                            if (birth != null && picked < birth) {
                                viewModel.setDeathDate(null)
                                snackbar.show(deathDateError, long = true)
                            } else {
                                viewModel.setDeathDate(picked)
                            }
                        },
                        onClear = { viewModel.setDeathDate(null) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Fa uova", style = MaterialTheme.typography.bodyLarge)
                        if (state.sex != Sex.FEMALE) {
                            Text(
                                "Disponibile solo per le femmine.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Switch(
                        checked = state.laysEggs,
                        onCheckedChange = viewModel::setLaysEggs,
                        enabled = state.sex == Sex.FEMALE,
                    )
                }
                val zoneIndex = state.zones.indexOfFirst { it.id == state.zoneId }
                PickerField(
                    label = "Zona",
                    selected = state.zones.getOrNull(zoneIndex)?.name ?: "Nessuna",
                    options = listOf("Nessuna") + state.zones.map { it.name },
                    onSelect = { index ->
                        viewModel.setZone(if (index == 0) null else state.zones[index - 1].id)
                    },
                    modifier = Modifier.padding(top = 4.dp),
                    optionLeading = { index ->
                        val zone = state.zones.getOrNull(index - 1)
                        ZoneSwatch(zone?.colorIndex)
                    },
                    selectedLeading = state.zones.getOrNull(zoneIndex)?.let { zone ->
                        { ZoneSwatch(zone.colorIndex) }
                    },
                )
                OutlinedTextField(
                    value = state.notes,
                    onValueChange = {
                        limitText(
                            it,
                            CHICKEN_NOTES_MAX_CHARS,
                            viewModel::setNotes,
                        ) { snackbar.show("Raggiunto il limite di $CHICKEN_NOTES_MAX_CHARS caratteri") }
                    },
                    label = { Text("Note") },
                    placeholder = { Text("Note sulla gallina") },
                    minLines = 3,
                    shape = PonaroShape,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            // Breed characteristics
            val breed = state.breeds.find { it.id == state.breedId }
            val breedIndex = state.breeds.indexOfFirst { it.id == state.breedId }
            FormSection("Tipo", spacing = 16.dp) {
                PickerField(
                    label = "Razza",
                    selected = state.breeds.getOrNull(breedIndex)?.name ?: "Nessuna",
                    options = listOf("Nessuna") + state.breeds.map { it.name },
                    onSelect = { index ->
                        viewModel.setBreed(if (index == 0) null else state.breeds[index - 1].id)
                    },
                    optionLeading = { index ->
                        state.breeds.getOrNull(index - 1)?.let { breedOption ->
                            BreedAvatarSmall(breedOption)
                        }
                    },
                    selectedLeading = state.breeds.getOrNull(breedIndex)?.let { selectedBreed ->
                        { BreedAvatarSmall(selectedBreed) }
                    },
                )
                TriStateField("Ovaiola", state.ovaiola, viewModel::setOvaiola)
                TriStateField("Da carne", state.carne, viewModel::setCarne)
                TriStateField("Ornamentale", state.ornamentale, viewModel::setOrnamentale)
                TriStateField("Nana", state.nana, viewModel::setNana)
                TriStateField("Gigante", state.gigante, viewModel::setGigante)
                Spacer(Modifier.height(2.dp))
                OutlinedTextField(
                    value = state.particolarita,
                    onValueChange = {
                        limitText(
                            it,
                            PARTICOLARITA_MAX_CHARS,
                            viewModel::setParticolarita,
                        ) { snackbar.show("Raggiunto il limite di $PARTICOLARITA_MAX_CHARS caratteri") }
                    },
                    label = { Text("Particolarità razza") },
                    placeholder = { Text("es. Cresta a farfalla") },
                    singleLine = true,
                    shape = PonaroShape,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    "Le modifiche valgono solo per questa gallina, non per la razza.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // Lineage
            FormSection("Ascendenza", spacing = 16.dp) {
                val hens = state.chickens.filter { it.id != state.id && it.sex == Sex.FEMALE && !it.inOven }
                val selectedHen = state.chickens.find { it.id == state.broodyHenId }
                PickerField(
                    label = "Gallina covatrice",
                    selected = selectedHen?.name ?: "Nessuna",
                    options = listOf("Nessuna") + hens.map { it.name },
                    onSelect = { index ->
                        viewModel.setBroodyHen(if (index == 0) null else hens[index - 1].id)
                    },
                    optionLeading = { index ->
                        hens.getOrNull(index - 1)?.let { ChickenAvatarSmall(it) }
                    },
                    selectedLeading = selectedHen?.let { selected ->
                        { ChickenAvatarSmall(selected) }
                    },
                )
                val clutchOptions = state.allClutches.filter {
                    it.henId != state.id && (state.broodyHenId == null || it.henId == state.broodyHenId)
                }
                val nameById = state.chickens.associateBy { it.id }
                val clutchIndex = clutchOptions.indexOfFirst { it.id == state.originClutchId }
                PickerField(
                    label = "Covata di origine",
                    selected = clutchOptions.getOrNull(clutchIndex)?.let { clutch ->
                        clutchName(nameById[clutch.henId]?.name ?: "?", clutch.startDay, clutchEnd(clutch.startDay, clutch.endDay))
                    } ?: "Nessuna",
                    options = listOf("Nessuna") + clutchOptions.map { clutch ->
                        clutchName(nameById[clutch.henId]?.name ?: "?", clutch.startDay, clutchEnd(clutch.startDay, clutch.endDay)) +
                            " (" + formatDate(clutch.startDay) + ")"
                    },
                    onSelect = { index ->
                        viewModel.setOriginClutch(if (index == 0) null else clutchOptions[index - 1].id)
                        if (index > 0) {
                            val clutch = clutchOptions[index - 1]
                            snackbar.show(
                                "Data di nascita impostata a " +
                                    formatDate(clutchEnd(clutch.startDay, clutch.endDay)),
                            )
                        }
                    },
                    enabled = clutchOptions.isNotEmpty(),
                    optionLeading = if (state.broodyHenId == null) {
                        { index ->
                            clutchOptions.getOrNull(index - 1)?.let { clutch ->
                                nameById[clutch.henId]?.let { ChickenAvatarSmall(it) }
                            }
                        }
                    } else null,
                )
                val ancestryEditable = breed == null || breed.isHybrid
                val ancestry1Selected = if (breed != null && !breed.isHybrid) {
                    breed.name
                } else {
                    state.breeds.find { it.id == state.ancestry1Id }?.name ?: "Nessuna"
                }
                val ancestry2Selected = if (breed != null && !breed.isHybrid) {
                    "Nessuna"
                } else {
                    state.breeds.find { it.id == state.ancestry2Id }?.name ?: "Nessuna"
                }
                val ancestry1Index = state.breeds.indexOfFirst { it.id == state.ancestry1Id }
                PickerField(
                    label = "Prima ascendenza",
                    selected = ancestry1Selected,
                    options = listOf("Nessuna") + state.breeds.map { it.name },
                    onSelect = { index ->
                        viewModel.setAncestry1(if (index == 0) null else state.breeds[index - 1].id)
                    },
                    enabled = ancestryEditable,
                    optionLeading = { index ->
                        state.breeds.getOrNull(index - 1)?.let { BreedAvatarSmall(it) }
                    },
                    selectedLeading = state.breeds.getOrNull(ancestry1Index)?.let { selected ->
                        { BreedAvatarSmall(selected) }
                    },
                )
                val ancestry2Index = state.breeds.indexOfFirst { it.id == state.ancestry2Id }
                PickerField(
                    label = "Seconda ascendenza",
                    selected = ancestry2Selected,
                    options = listOf("Nessuna") + state.breeds.map { it.name },
                    onSelect = { index ->
                        viewModel.setAncestry2(if (index == 0) null else state.breeds[index - 1].id)
                    },
                    enabled = ancestryEditable,
                    optionLeading = { index ->
                        state.breeds.getOrNull(index - 1)?.let { BreedAvatarSmall(it) }
                    },
                    selectedLeading = state.breeds.getOrNull(ancestry2Index)?.let { selected ->
                        { BreedAvatarSmall(selected) }
                    },
                )
            }

            // Clutches
            if (!state.isNew && state.sex == Sex.FEMALE) {
                FormSection("Covate") {
                    if (state.ownClutches.isNotEmpty()) {
                        Text(
                            "Totale: ${state.ownClutches.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    state.ownClutches.forEach { clutch ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    clutchName(state.name.ifBlank { "Gallina" }, clutch.startDay, clutchEnd(clutch.startDay, clutch.endDay)),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    "${formatDate(clutch.startDay)} → ${formatDate(clutchEnd(clutch.startDay, clutch.endDay))}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(onClick = { viewModel.deleteClutch(clutch) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Elimina covata", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = { showClutchDialog = true },
                        shape = PonaroShape,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Aggiungi covata")
                    }
                }
            } else if (state.isNew && state.sex != Sex.MALE) {
                FormSection("Covate") {
                    Text(
                        "Salva la gallina per poter aggiungere le covate.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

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

@Composable
private fun PhotoMoveButton(
    icon: ImageVector,
    description: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .padding(4.dp)
            .size(22.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.9f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = description, modifier = Modifier.size(15.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SexSelector(value: Sex?, onChange: (Sex?) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Sesso", style = MaterialTheme.typography.labelLarge)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SexChip("♂ Maschio", value == Sex.MALE, MaleBlue) { onChange(Sex.MALE) }
            SexChip("♀ Femmina", value == Sex.FEMALE, FemaleRose) { onChange(Sex.FEMALE) }
            SexChip("? Non so", value == null, MaterialTheme.colorScheme.onSurfaceVariant) { onChange(null) }
        }
    }
}

@Composable
private fun SexChip(label: String, selected: Boolean, accent: Color, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (selected) accent else MaterialTheme.colorScheme.surfaceVariant,
        onClick = onClick,
    ) {
        Text(
            label,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 16.sp),
            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

@Composable
private fun ZoneSwatch(colorIndex: Int?) {
    if (colorIndex == null) return
    Box(
        Modifier
            .size(18.dp)
            .background(zoneColor(colorIndex), RoundedCornerShape(5.dp)),
    )
}