package ErosM04.ponaro.ui.edit

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import ErosM04.ponaro.R
import ErosM04.ponaro.data.PhotoStore
import ErosM04.ponaro.ui.components.ConfirmDialog
import ErosM04.ponaro.ui.components.FormSection
import ErosM04.ponaro.ui.theme.PonaroShape

/** Section to manage the chicken's photos: removal, reordering and adding or replacing. */
@Composable
internal fun ChickenPhotoSection(
    photos: List<String>,
    inOven: Boolean,
    onRemove: (String) -> Unit,
    onMove: (Int, Int) -> Unit,
    onGallery: () -> Unit,
    onCamera: () -> Unit,
) {
    val context = LocalContext.current
    var pendingChange by remember { mutableStateOf<(() -> Unit)?>(null) }
    val requestChange: (() -> Unit) -> Unit = { action ->
        if (inOven && photos.isNotEmpty()) pendingChange = action else action()
    }
    FormSection(stringResource(if (inOven) R.string.edit_section_photo else R.string.edit_section_photos)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            photos.forEachIndexed { index, path ->
                Box {
                    AsyncImage(
                        model = PhotoStore.thumbFile(context, path),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(92.dp).clip(PonaroShape),
                    )
                    if (!inOven) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(4.dp)
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.9f), CircleShape)
                                .clickable { onRemove(path) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.edit_remove_photo_cd), modifier = Modifier.size(15.dp))
                        }
                        if (index > 0) {
                            PhotoMoveButton(
                                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                                description = stringResource(R.string.edit_move_left_cd),
                                modifier = Modifier.align(Alignment.BottomStart),
                                onClick = { onMove(index, -1) },
                            )
                        }
                        if (index < photos.lastIndex) {
                            PhotoMoveButton(
                                icon = Icons.AutoMirrored.Rounded.ArrowForward,
                                description = stringResource(R.string.edit_move_right_cd),
                                modifier = Modifier.align(Alignment.BottomEnd),
                                onClick = { onMove(index, 1) },
                            )
                        }
                    }
                }
            }
        }
        if (inOven || photos.size < 3) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(shape = PonaroShape, onClick = { requestChange(onGallery) }) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text(stringResource(R.string.edit_gallery))
                }
                OutlinedButton(shape = PonaroShape, onClick = { requestChange(onCamera) }) {
                    Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text(stringResource(R.string.edit_camera))
                }
            }
        }
    }
    pendingChange?.let { action ->
        ConfirmDialog(
            title = stringResource(R.string.edit_photo_change_title),
            text = stringResource(R.string.edit_photo_change_text),
            confirmLabel = stringResource(R.string.edit_photo_change_confirm),
            onConfirm = {
                pendingChange = null
                action()
            },
            onDismiss = { pendingChange = null },
        )
    }
}
