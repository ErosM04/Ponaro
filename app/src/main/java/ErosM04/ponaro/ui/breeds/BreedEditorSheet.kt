package ErosM04.ponaro.ui.breeds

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ErosM04.ponaro.data.Breed
import ErosM04.ponaro.data.PARTICOLARITA_MAX_CHARS
import ErosM04.ponaro.ui.components.BreedAvatar
import ErosM04.ponaro.ui.components.ConfirmDialog
import ErosM04.ponaro.ui.components.ImageCropperDialog
import ErosM04.ponaro.ui.components.PhotoImage
import ErosM04.ponaro.ui.components.PhotoSource
import ErosM04.ponaro.ui.components.PonaroSnackbarHost
import ErosM04.ponaro.ui.components.TriStateField
import ErosM04.ponaro.ui.components.limitText
import ErosM04.ponaro.ui.components.rememberPonaroSnackbar
import ErosM04.ponaro.ui.theme.PonaroShape
import ErosM04.ponaro.util.breedAssetFolder

/** Sheet per creare o modificare una razza con foto e caratteristiche. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun BreedEditorSheet(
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
    var showSaveConfirm by remember { mutableStateOf(false) }
    var cropQueue by remember { mutableStateOf<List<Uri>>(emptyList()) }
    val snackbar = rememberPonaroSnackbar()

    val saveBreed = {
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
    }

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
        Box(Modifier.fillMaxWidth()) {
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
                                        .clip(CircleShape)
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
                onValueChange = {
                    limitText(
                        it,
                        PARTICOLARITA_MAX_CHARS,
                        { value -> particolarita = value },
                    ) { snackbar.show("Raggiunto il limite di $PARTICOLARITA_MAX_CHARS caratteri") }
                },
                label = { Text("Particolarità") },
                singleLine = true,
                shape = PonaroShape,
                modifier = Modifier.fillMaxWidth(),
            )

            Button(
                onClick = {
                    if (breed.id == 0L) saveBreed() else showSaveConfirm = true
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
        PonaroSnackbarHost(snackbar.hostState, Modifier.align(Alignment.BottomCenter))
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
            text = "Le galline di questa razza avranno “Nessuna” come razza.",
            onConfirm = {
                onDelete(breed)
                onDismiss()
            },
            onDismiss = { confirmDelete = false },
        )
    }

    if (showSaveConfirm) {
        ConfirmDialog(
            title = "Salvare ${name.trim()}?",
            text = "Le caratteristiche aggiornate vengono applicate alle galline che non hanno personalizzazioni. " +
                "Le modifiche fatte nella singola gallina restano invariate.",
            confirmLabel = "Salva",
            onConfirm = saveBreed,
            onDismiss = { showSaveConfirm = false },
            destructive = false,
        )
    }
}
