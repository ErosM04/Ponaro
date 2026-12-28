package ErosM04.ponaro.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import coil3.compose.AsyncImage
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import ErosM04.ponaro.PonaroApp
import ErosM04.ponaro.R
import ErosM04.ponaro.data.Breed
import ErosM04.ponaro.data.Chicken
import ErosM04.ponaro.data.PhotoStore
import ErosM04.ponaro.data.photoDownloadFileName
import ErosM04.ponaro.data.savePhotoToDevice
import ErosM04.ponaro.util.defaultBreedAssetPaths
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** A photo stored in app files (file name only) or shipped inside assets/breeds. */
sealed interface PhotoSource {
    /** Photo saved in the app's files, identified by name. */
    data class Stored(val name: String) : PhotoSource
    /** Photo bundled in the app's assets, identified by path. */
    data class Asset(val path: String) : PhotoSource
}

/** Resolves a breed's photos: default assets for shipped breeds, stored files for user breeds. */
@Composable
fun rememberBreedPhotos(breed: Breed, photos: List<String> = breed.photos): List<PhotoSource> {
    val context = LocalContext.current
    val assets by produceState(emptyList<PhotoSource>(), breed.name, breed.isDefault) {
        value = if (breed.isDefault) {
            defaultBreedAssetPaths(context, breed.name).map { PhotoSource.Asset(it) }
        } else {
            emptyList()
        }
    }
    return if (breed.isDefault) assets else photos.map { PhotoSource.Stored(it) }
}

/** Displays a photo from a stored file or from assets. */
@Composable
fun PhotoImage(
    source: PhotoSource,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    full: Boolean = false,
) {
    val context = LocalContext.current
    when (source) {
        is PhotoSource.Stored -> AsyncImage(
            model = if (full) PhotoStore.file(context, source.name) else PhotoStore.thumbFile(context, source.name),
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier,
        )

        is PhotoSource.Asset -> AsyncImage(
            model = ImageRequest.Builder(context)
                .data("file:///android_asset/${source.path}")
                // Assets are bundled: do not copy them into Coil's disk cache.
                .diskCachePolicy(CachePolicy.DISABLED)
                .build(),
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier,
        )
    }
}

/** Chicken thumbnail for dropdowns: first stored photo or an emoji fallback. */
@Composable
fun ChickenAvatarSmall(chicken: Chicken, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(34.dp)
            .clip(RoundedCornerShape(7.dp))
            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
        contentAlignment = Alignment.Center,
    ) {
        Text("🐔", fontSize = 18.sp)
        chicken.photos.firstOrNull()?.let { path ->
            AsyncImage(
                model = PhotoStore.thumbFile(LocalContext.current, path),
                contentDescription = chicken.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/** Photo opened in the full-screen viewer, with optional chicken name and 1-based number for download naming. */
data class PhotoViewerTarget(
    val source: PhotoSource,
    val subjectName: String? = null,
    val photoNumber: Int? = null,
)

/** Full-screen photo viewer with pinch zoom, download and top/bottom back controls. */
@Composable
fun PhotoViewerDialog(
    source: PhotoSource,
    onDismiss: () -> Unit,
    subjectName: String? = null,
    photoNumber: Int? = null,
) {
    val context = LocalContext.current
    val app = context.applicationContext as PonaroApp
    val snackbar = rememberPonaroSnackbar()
    val scope = rememberCoroutineScope()
    val downloadsLabel = stringResource(R.string.photo_save_folder_downloads)
    val saveErrorMessage = stringResource(R.string.photo_save_error)
    val permissionMessage = stringResource(R.string.photo_save_permission_denied)
    var scale by remember(source) { mutableFloatStateOf(1f) }
    var offset by remember(source) { mutableStateOf(Offset.Zero) }
    var containerSize by remember(source) { mutableStateOf(IntSize.Zero) }

    val savePhoto: () -> Unit = {
        scope.launch {
            val folder = app.photoSaveFolder.value
            val saved = withContext(Dispatchers.IO) {
                val bytes = when (source) {
                    is PhotoSource.Stored -> PhotoStore.file(context, source.name)
                        .takeIf { it.isFile }?.readBytes()
                    is PhotoSource.Asset -> runCatching {
                        context.assets.open(source.path).use { it.readBytes() }
                    }.getOrNull()
                } ?: return@withContext false
                val originalName = when (source) {
                    is PhotoSource.Stored -> source.name
                    is PhotoSource.Asset -> source.path.substringAfterLast('/')
                }
                val fileName = if (subjectName != null && photoNumber != null) {
                    photoDownloadFileName(
                        subjectName = subjectName,
                        photoNumber = photoNumber,
                        date = LocalDate.now(),
                        extension = originalName.substringAfterLast('.', "jpg"),
                    )
                } else {
                    originalName
                }
                savePhotoToDevice(context, bytes, fileName, photoMimeType(fileName), folder)
            }
            if (saved) {
                val folderName = folder.displayName ?: downloadsLabel
                snackbar.show(
                    context.getString(R.string.photo_downloaded_folder, folderName),
                    durationMillis = 5_000L,
                )
            } else {
                snackbar.show(saveErrorMessage)
            }
        }
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) savePhoto() else snackbar.show(permissionMessage)
    }
    val requestDownload = {
        val folder = app.photoSaveFolder.value
        val needsPermission = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
            folder.treeUri == null &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.WRITE_EXTERNAL_STORAGE,
            ) != PackageManager.PERMISSION_GRANTED
        if (needsPermission) {
            permissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        } else {
            savePhoto()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = Color.Black) {
            Box(
                modifier = Modifier.fillMaxSize().onSizeChanged { containerSize = it },
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(source) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val nextScale = (scale * zoom).coerceIn(1f, 5f)
                                scale = nextScale
                                if (nextScale > 1f) {
                                    val maxX = containerSize.width * (nextScale - 1f) / 2f
                                    val maxY = containerSize.height * (nextScale - 1f) / 2f
                                    offset = Offset(
                                        (offset.x + pan.x).coerceIn(-maxX, maxX),
                                        (offset.y + pan.y).coerceIn(-maxY, maxY),
                                    )
                                } else {
                                    offset = Offset.Zero
                                }
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    PhotoImage(
                        source = source,
                        contentDescription = null,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                translationX = offset.x
                                translationY = offset.y
                            },
                        contentScale = ContentScale.Fit,
                        full = true,
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.background(Color.Black.copy(alpha = 0.45f), CircleShape),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.photo_viewer_back),
                            tint = Color.White,
                        )
                    }
                    IconButton(
                        onClick = requestDownload,
                        modifier = Modifier.background(Color.Black.copy(alpha = 0.45f), CircleShape),
                    ) {
                        Icon(
                            Icons.Rounded.Download,
                            contentDescription = stringResource(R.string.photo_download_cd),
                            tint = Color.White,
                        )
                    }
                }
                PonaroSnackbarHost(
                    snackbar.hostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 24.dp),
                )
            }
        }
    }
}

/** Guesses the MIME type of a saved photo from its file extension. */
private fun photoMimeType(name: String): String = when (name.substringAfterLast('.', "").lowercase()) {
    "png" -> "image/png"
    "webp" -> "image/webp"
    else -> "image/jpeg"
}
