package ErosM04.ponaro.ui.components

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import ErosM04.ponaro.R
import ErosM04.ponaro.data.PhotoStore
import ErosM04.ponaro.ui.theme.PonaroShape
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Full-screen 4:3 cropper with pinch-to-zoom and drag. The cropped bitmap is returned at the
 * frame's aspect ratio and then compressed by the caller.
 */
@Composable
fun ImageCropperDialog(
    uri: Uri,
    onDismiss: () -> Unit,
    onCropped: (Bitmap) -> Unit,
) {
    val context = LocalContext.current
    val bitmap by produceState<Bitmap?>(initialValue = null, uri) {
        value = withContext(Dispatchers.IO) { PhotoStore.loadPreview(context, uri) }
    }
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var frameSize by remember { mutableStateOf(IntSize.Zero) }

    LaunchedEffect(bitmap, frameSize) {
        val bmp = bitmap
        if (bmp != null && frameSize != IntSize.Zero) {
            offset = clampOffset(offset, frameSize, bmp, scale)
        }
    }

    /** Conferma il ritaglio e restituisce il bitmap selezionato. */
    fun confirm() {
        val bmp = bitmap ?: return
        if (frameSize == IntSize.Zero) return
        val frameW = frameSize.width.toFloat()
        val frameH = frameSize.height.toFloat()
        val base = max(frameW / bmp.width, frameH / bmp.height)
        val s = base * scale
        val left = (frameW - bmp.width * s) / 2f + offset.x
        val top = (frameH - bmp.height * s) / 2f + offset.y
        val srcW = (frameW / s).roundToInt().coerceIn(1, bmp.width)
        val srcH = (frameH / s).roundToInt().coerceIn(1, bmp.height)
        val srcX = ((-left) / s).roundToInt().coerceIn(0, bmp.width - srcW)
        val srcY = ((-top) / s).roundToInt().coerceIn(0, bmp.height - srcH)
        runCatching { Bitmap.createBitmap(bmp, srcX, srcY, srcW, srcH) }
            .getOrNull()
            ?.let(onCropped)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color(0xFF20150F),
        ) {
            Column(Modifier.fillMaxSize().systemBarsPadding()) {
                Text(
                    stringResource(R.string.comp_crop_photo),
                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.titleMedium,
                )

                Spacer(Modifier.weight(1f))

                Box(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.92f)
                            .aspectRatio(4f / 3f)
                            .clip(PonaroShape)
                            .background(Color.Black)
                            .onSizeChanged { size ->
                                frameSize = size
                                bitmap?.let { offset = clampOffset(offset, size, it, scale) }
                            }
                            .pointerInput(bitmap, frameSize) {
                                val bmp = bitmap ?: return@pointerInput
                                detectTransformGestures { _, pan, zoom, _ ->
                                    val newScale = (scale * zoom).coerceIn(1f, 5f)
                                    scale = newScale
                                    offset = clampOffset(offset + pan, frameSize, bmp, newScale)
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (bitmap == null) {
                            CircularProgressIndicator(color = Color.White)
                        } else {
                            val image = remember(bitmap) { bitmap!!.asImageBitmap() }
                            Canvas(Modifier.fillMaxSize()) {
                                val bmp = bitmap ?: return@Canvas
                                val base = max(size.width / bmp.width, size.height / bmp.height)
                                val s = base * scale
                                val width = bmp.width * s
                                val height = bmp.height * s
                                val left = (size.width - width) / 2f + offset.x
                                val top = (size.height - height) / 2f + offset.y
                                drawImage(
                                    image = image,
                                    dstOffset = IntOffset(left.roundToInt(), top.roundToInt()),
                                    dstSize = IntSize(width.roundToInt(), height.roundToInt()),
                                    filterQuality = FilterQuality.High,
                                )
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        stringResource(R.string.comp_crop_hint),
                        textAlign = TextAlign.Center,
                        color = Color(0xFFD9C2B1),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = PonaroShape,
                        border = BorderStroke(1.dp, Color(0xFFD9C2B1)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFEADBCE)),
                        modifier = Modifier.weight(1f),
                    ) { Text(stringResource(R.string.comp_cancel)) }
                    Button(
                        onClick = { confirm() },
                        enabled = bitmap != null && frameSize != IntSize.Zero,
                        shape = PonaroShape,
                        modifier = Modifier.weight(1f),
                    ) { Text(stringResource(R.string.comp_done)) }
                }
            }
        }
    }
}

/** Limita lo spostamento dell'immagine così da non scoprire mai la cornice. */
private fun clampOffset(offset: Offset, frame: IntSize, bitmap: Bitmap, scale: Float): Offset {
    if (frame == IntSize.Zero) return offset
    val base = max(frame.width / bitmap.width.toFloat(), frame.height / bitmap.height.toFloat())
    val s = base * scale
    val maxX = ((bitmap.width * s - frame.width) / 2f).coerceAtLeast(0f)
    val maxY = ((bitmap.height * s - frame.height) / 2f).coerceAtLeast(0f)
    return Offset(
        offset.x.coerceIn(-maxX, maxX),
        offset.y.coerceIn(-maxY, maxY),
    )
}
