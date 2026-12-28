package ErosM04.ponaro.data

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate

/** Destination for downloaded photos: a SAF tree [treeUri], or null for the public Downloads folder. */
data class PhotoSaveFolder(val treeUri: String? = null, val displayName: String? = null)

/** Builds the download file name "<subject>_N<number>_<yyyy-MM-dd>.<extension>". */
fun photoDownloadFileName(
    subjectName: String,
    photoNumber: Int,
    date: LocalDate,
    extension: String,
): String {
    val safeName = subjectName.trim()
        .replace(Regex("""[\\/:*?"<>|\p{Cntrl}]"""), "_")
        .ifBlank { "foto" }
    val cleanExtension = extension.trimStart('.').ifBlank { "jpg" }
    return "${safeName}_N${photoNumber}_${date}.$cleanExtension"
}

/** Saves [bytes] as [fileName] in [folder] or public Downloads. Returns true on success. */
fun savePhotoToDevice(
    context: Context,
    bytes: ByteArray,
    fileName: String,
    mimeType: String,
    folder: PhotoSaveFolder,
): Boolean = runCatching {
    val treeUri = folder.treeUri
    if (treeUri != null) {
        saveToTree(context, Uri.parse(treeUri), bytes, fileName, mimeType)
    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        saveToMediaStore(context, bytes, fileName, mimeType)
    } else {
        saveToLegacyDownloads(bytes, fileName)
    }
}.getOrDefault(false)

/** Creates a document in the selected SAF tree and writes [bytes] into it. */
private fun saveToTree(
    context: Context,
    treeUri: Uri,
    bytes: ByteArray,
    fileName: String,
    mimeType: String,
): Boolean {
    val resolver = context.contentResolver
    val parent = DocumentsContract.buildDocumentUriUsingTree(
        treeUri,
        DocumentsContract.getTreeDocumentId(treeUri),
    )
    val document = DocumentsContract.createDocument(resolver, parent, mimeType, fileName) ?: return false
    val output = resolver.openOutputStream(document)
    if (output == null) {
        runCatching { DocumentsContract.deleteDocument(resolver, document) }
        return false
    }
    output.use { it.write(bytes) }
    return true
}

/** Saves to public Downloads through MediaStore on Android 10+, where no storage permission is needed. */
@RequiresApi(Build.VERSION_CODES.Q)
private fun saveToMediaStore(
    context: Context,
    bytes: ByteArray,
    fileName: String,
    mimeType: String,
): Boolean {
    val resolver = context.contentResolver
    val values = ContentValues().apply {
        put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
        put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
        put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
        put(MediaStore.MediaColumns.IS_PENDING, 1)
    }
    val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return false
    return try {
        resolver.openOutputStream(uri)?.use { it.write(bytes) } ?: error("No output stream")
        val done = ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }
        resolver.update(uri, done, null, null)
        true
    } catch (error: Exception) {
        runCatching { resolver.delete(uri, null, null) }
        false
    }
}

/** Saves directly into public Downloads on Android 8-9, where WRITE_EXTERNAL_STORAGE is required. */
@Suppress("DEPRECATION")
private fun saveToLegacyDownloads(bytes: ByteArray, fileName: String): Boolean {
    val directory = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
    if (!directory.exists() && !directory.mkdirs()) return false
    FileOutputStream(uniqueFile(directory, fileName)).use { it.write(bytes) }
    return true
}

/** Adds a numeric suffix before the extension when [name] already exists in [directory]. */
private fun uniqueFile(directory: File, name: String): File {
    var candidate = File(directory, name)
    if (!candidate.exists()) return candidate
    val dot = name.lastIndexOf('.')
    val base = if (dot > 0) name.substring(0, dot) else name
    val extension = if (dot > 0) name.substring(dot) else ""
    var index = 1
    while (candidate.exists()) {
        candidate = File(directory, "${base}_$index$extension")
        index++
    }
    return candidate
}

/** Returns the display name of a SAF tree URI, falling back to the last part of its document id. */
fun treeFolderDisplayName(context: Context, uri: Uri): String {
    val documentId = runCatching { DocumentsContract.getTreeDocumentId(uri) }.getOrNull().orEmpty()
    var resolved: String? = null
    val documentUri = runCatching {
        DocumentsContract.buildDocumentUriUsingTree(uri, documentId)
    }.getOrNull()
    if (documentUri != null) {
        runCatching {
            context.contentResolver.query(
                documentUri,
                arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) resolved = cursor.getString(0)
            }
        }
    }
    return resolved?.takeIf { it.isNotBlank() }
        ?: documentId.substringAfterLast('/').substringAfter(':').ifBlank { documentId }
}
