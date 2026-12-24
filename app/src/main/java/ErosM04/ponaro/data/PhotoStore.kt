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

/** Transform needed to straighten a photo based on the EXIF Orientation tag. */
data class ExifTransform(val rotationDegrees: Int, val flipHorizontal: Boolean)

/** Converts the EXIF Orientation value into a horizontal flip followed by a clockwise rotation. */
internal fun exifTransform(orientation: Int): ExifTransform = when (orientation) {
    ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> ExifTransform(0, true)
    ExifInterface.ORIENTATION_ROTATE_180 -> ExifTransform(180, false)
    ExifInterface.ORIENTATION_FLIP_VERTICAL -> ExifTransform(180, true)
    ExifInterface.ORIENTATION_TRANSPOSE -> ExifTransform(270, true)
    ExifInterface.ORIENTATION_ROTATE_90 -> ExifTransform(90, false)
    ExifInterface.ORIENTATION_TRANSVERSE -> ExifTransform(90, true)
    ExifInterface.ORIENTATION_ROTATE_270 -> ExifTransform(270, false)
    else -> ExifTransform(0, false)
}

/** Compresses photos into the app's internal storage and stores only their file names. */
object PhotoStore {
    private const val DIR = "photos"
    private const val THUMB_DIR = "thumbnails"
    private const val MAX_SIDE = 1200
    private const val PREVIEW_SIDE = 1600
    private const val QUALITY = 82
    private const val THUMB_QUALITY = 80
    private const val MIN_THUMB_SIDE = 600

    /** Directory of original photos. */
    fun directory(context: Context): File = File(context.filesDir, DIR)

    /** File of an original photo given its name. */
    fun file(context: Context, name: String): File = File(directory(context), name)

    /** Thumbnails directory. */
    private fun thumbnailDirectory(context: Context): File = File(context.filesDir, THUMB_DIR)

    /** Thumbnail file given the photo name. */
    private fun thumbnailFile(context: Context, name: String): File = File(thumbnailDirectory(context), name)

    /** The smaller copy when it exists, otherwise the original. Use [file] for full screen and crop. */
    fun thumbFile(context: Context, name: String): File {
        val thumb = thumbnailFile(context, name)
        return if (thumb.isFile) thumb else file(context, name)
    }

    /** Longest side for thumbnails: half the screen width, at least 600 px and no more than the original. */
    fun thumbnailSidePx(screenWidthPx: Int): Int = (screenWidthPx / 2).coerceIn(MIN_THUMB_SIDE, MAX_SIDE)

    /** Maximum thumbnail side based on screen width. */
    fun thumbnailSide(context: Context): Int = thumbnailSidePx(context.resources.displayMetrics.widthPixels)

    /** Builds (or refreshes) the thumbnail of a stored photo. Returns false if the original is missing. */
    @Synchronized
    fun createThumbnail(context: Context, name: String, overwrite: Boolean = false): Boolean = runCatching {
        val source = file(context, name)
        if (!source.isFile) return false
        val target = thumbnailFile(context, name)
        if (!overwrite && target.isFile) return true
        val side = thumbnailSide(context)

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(source.path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return false

        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= side) sample *= 2
        val decoded = BitmapFactory.decodeFile(source.path, BitmapFactory.Options().apply { inSampleSize = sample })
            ?: return false
        val scale = min(1f, side.toFloat() / max(decoded.width, decoded.height))
        val scaled = if (scale < 1f) {
            decoded.scale(
                (decoded.width * scale).toInt().coerceAtLeast(1),
                (decoded.height * scale).toInt().coerceAtLeast(1),
            ).also { if (it !== decoded) decoded.recycle() }
        } else {
            decoded
        }
        target.parentFile?.mkdirs()
        FileOutputStream(target).use { scaled.compress(Bitmap.CompressFormat.JPEG, THUMB_QUALITY, it) }
        scaled.recycle()
        true
    }.getOrDefault(false)

    /** Returns how many existing originals could not be converted. Missing originals are skipped. */
    @Synchronized
    fun createThumbnails(context: Context, names: Collection<String>, overwrite: Boolean = false): Int {
        var failures = 0
        names.forEach { name ->
            if (file(context, name).isFile && !createThumbnail(context, name, overwrite)) failures++
        }
        return failures
    }

    /** Deletes all stored thumbnails. */
    @Synchronized
    fun deleteAllThumbnails(context: Context) {
        runCatching { thumbnailDirectory(context).listFiles()?.forEach { it.delete() } }
    }

    /** Imports an image from a URI and saves it to internal storage. */
    fun import(context: Context, uri: Uri): String? = runCatching {
        val bitmap = decode(context, uri, MAX_SIDE) ?: return null
        saveBitmap(context, bitmap)
    }.getOrNull()

    /** Decodes an oriented bitmap, large enough for the crop preview. */
    fun loadPreview(context: Context, uri: Uri): Bitmap? = runCatching {
        decode(context, uri, PREVIEW_SIDE)
    }.getOrNull()

    /** Saves a resized bitmap as JPEG and returns the file name. */
    fun saveBitmap(context: Context, bitmap: Bitmap, withThumbnail: Boolean = false): String? = runCatching {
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
        if (withThumbnail) createThumbnail(context, file.name)
        file.name
    }.getOrNull()

    /** Creates a temporary URI for taking a photo with the camera. */
    fun newCameraUri(context: Context): Uri? = runCatching {
        val dir = File(context.cacheDir, "camera").apply { mkdirs() }
        val file = File(dir, "shot_${System.currentTimeMillis()}.jpg")
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }.getOrNull()

    /** Deletes a photo and its thumbnail. */
    fun delete(context: Context, name: String?) {
        if (!name.isNullOrBlank()) runCatching {
            file(context, name).delete()
            thumbnailFile(context, name).delete()
        }
    }

    /** Deletes files in the photo directory that the database no longer references, plus their thumbnails. */
    fun deleteOrphans(context: Context, keep: Set<String>) {
        runCatching {
            directory(context).listFiles()?.forEach { file ->
                if (file.isFile && file.name !in keep) {
                    file.delete()
                    thumbnailFile(context, file.name).delete()
                }
            }
            thumbnailDirectory(context).listFiles()?.forEach { thumb ->
                if (thumb.isFile && thumb.name !in keep) thumb.delete()
            }
        }
    }

    /** Decodes an image from a URI, resizing it and correcting its orientation. */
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

        val orientation = runCatching {
            resolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL,
                )
            } ?: ExifInterface.ORIENTATION_NORMAL
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
        val transform = exifTransform(orientation)
        if (!transform.flipHorizontal && transform.rotationDegrees == 0) return scaled
        val matrix = Matrix().apply {
            if (transform.flipHorizontal) setScale(-1f, 1f)
            if (transform.rotationDegrees != 0) {
                if (transform.flipHorizontal) postRotate(transform.rotationDegrees.toFloat())
                else setRotate(transform.rotationDegrees.toFloat())
            }
        }
        val rotated = Bitmap.createBitmap(scaled, 0, 0, scaled.width, scaled.height, matrix, true)
        if (rotated != scaled) scaled.recycle()
        return rotated
    }
}
