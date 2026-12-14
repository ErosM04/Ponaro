package ErosM04.ponaro.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import ErosM04.ponaro.data.Breed
import ErosM04.ponaro.data.Chicken
import ErosM04.ponaro.data.PhotoStore
import ErosM04.ponaro.util.defaultBreedAssetPaths
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** A photo stored in app files (file name only) or shipped inside assets/breeds. */
sealed interface PhotoSource {
    data class Stored(val name: String) : PhotoSource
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

        is PhotoSource.Asset -> {
            val bitmap by produceState<ImageBitmap?>(initialValue = null, source.path) {
                value = withContext(Dispatchers.IO) {
                    runCatching { decodeAsset(context, source.path)?.asImageBitmap() }.getOrNull()
                }
            }
            bitmap?.let {
                Image(
                    bitmap = it,
                    contentDescription = contentDescription,
                    contentScale = contentScale,
                    modifier = modifier,
                )
            }
        }
    }
}

private fun decodeAsset(context: Context, path: String, maxSide: Int = 1024): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.assets.open(path).use { BitmapFactory.decodeStream(it, null, bounds) }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sample = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxSide) sample *= 2
    val options = BitmapFactory.Options().apply { inSampleSize = sample }
    return context.assets.open(path).use { BitmapFactory.decodeStream(it, null, options) }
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

@Composable
fun PhotoViewerDialog(source: PhotoSource, onDismiss: () -> Unit) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = Color.Black) {
            Box(
                modifier = Modifier.fillMaxSize().clickable(onClick = onDismiss),
                contentAlignment = Alignment.Center,
            ) {
                PhotoImage(
                    source = source,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit,
                    full = true,
                )
            }
        }
    }
}
