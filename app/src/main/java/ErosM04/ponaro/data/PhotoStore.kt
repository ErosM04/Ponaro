package ErosM04.ponaro.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.core.graphics.scale
import androidx.exifinterface.media.ExifInterface
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.max
import kotlin.math.min

/** Compresses photos into the app's internal storage and stores only their file names. */
object PhotoStore {
    private const val DIR = "photos"
    private const val MAX_SIDE = 1200
    private const val PREVIEW_SIDE = 1600
    private const val QUALITY = 82

    fun directory(context: Context): File = File(context.filesDir, DIR)

    fun file(context: Context, name: String): File = File(directory(context), name)

    fun import(context: Context, uri: Uri): String? = runCatching {
        val bitmap = decode(context, uri, MAX_SIDE) ?: return null
        saveBitmap(context, bitmap)
    }.getOrNull()

    /** Decodes an oriented bitmap, large enough for the crop preview. */
    fun loadPreview(context: Context, uri: Uri): Bitmap? = runCatching {
        decode(context, uri, PREVIEW_SIDE)
    }.getOrNull()

    fun saveBitmap(context: Context, bitmap: Bitmap): String? = runCatching {
        val maxSide = max(bitmap.width, bitmap.height)
        val value = if (maxSide > MAX_SIDE) {
            val scale = MAX_SIDE.toFloat() / maxSide
            bitmap.scale(
                (bitmap.width * scale).toInt().coerceAtLeast(1),
                (bitmap.height * scale).toInt().coerceAtLeast(1),
            ).also { if (it != bitmap) bitmap.recycle() }
        } else {
            bitmap
        }
        val dir = directory(context).apply { mkdirs() }
        val file = File(dir, "img_${UUID.randomUUID()}.jpg")
        FileOutputStream(file).use { value.compress(Bitmap.CompressFormat.JPEG, QUALITY, it) }
        value.recycle()
        file.name
    }.getOrNull()

    fun newCameraUri(context: Context): Uri? = runCatching {
        val dir = File(context.cacheDir, "camera").apply { mkdirs() }
        val file = File(dir, "shot_${System.currentTimeMillis()}.jpg")
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }.getOrNull()

    fun delete(context: Context, name: String?) {
        if (!name.isNullOrBlank()) runCatching { file(context, name).delete() }
    }

    /** Deletes files in the photo directory that the database no longer references. */
    fun deleteOrphans(context: Context, keep: Set<String>) {
        runCatching {
            directory(context).listFiles()?.forEach { file ->
                if (file.isFile && file.name !in keep) file.delete()
            }
        }
    }

    private fun decode(context: Context, uri: Uri, maxSide: Int): Bitmap? {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxSide) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        val decoded = resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, options)
        } ?: return null

        val scale = min(1f, maxSide.toFloat() / max(decoded.width, decoded.height))
        val scaled = if (scale < 1f) {
            decoded.scale(
                (decoded.width * scale).toInt().coerceAtLeast(1),
                (decoded.height * scale).toInt().coerceAtLeast(1),
            ).also { if (it != decoded) decoded.recycle() }
        } else {
            decoded
        }

        val rotation = runCatching {
            resolver.openInputStream(uri)?.use { stream ->
                when (ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL,
                )) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            } ?: 0f
        }.getOrDefault(0f)

        if (rotation == 0f) return scaled
        val matrix = Matrix().apply { postRotate(rotation) }
        val rotated = Bitmap.createBitmap(scaled, 0, 0, scaled.width, scaled.height, matrix, true)
        if (rotated != scaled) scaled.recycle()
        return rotated
    }
}
