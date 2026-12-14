package ErosM04.ponaro.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlin.system.exitProcess
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * Full backup: a ZIP with the Room database, the referenced photos and a manifest.
 * Import replaces every table and the photo files, then restarts the app.
 */
object Backup {
    private const val FORMAT = 1
    private const val DB_ENTRY = "ponaro.db"
    private const val MANIFEST = "manifest.json"
    private const val PHOTOS = "photos/"
    private const val MAX_UNPACKED = 1_000_000_000L

    suspend fun export(
        context: Context,
        database: PonaroDatabase,
        uri: Uri,
        settings: JSONObject,
    ): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                // Move pending WAL pages into the main file before copying it.
                database.openHelper.writableDatabase
                    .query("PRAGMA wal_checkpoint(TRUNCATE)")
                    .use { it.moveToFirst() }
                val snapshot = File(context.cacheDir, "ponaro-export.db")
                try {
                    context.getDatabasePath(PonaroDatabase.NAME).copyTo(snapshot, overwrite = true)
                    val names = photoNames(snapshot)
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        ZipOutputStream(stream.buffered()).use { zip ->
                            zip.putNextEntry(ZipEntry(DB_ENTRY))
                            snapshot.inputStream().use { it.copyTo(zip) }
                            zip.closeEntry()
                            names.forEach { name ->
                                val file = PhotoStore.file(context, name)
                                if (file.isFile) {
                                    zip.putNextEntry(ZipEntry(PHOTOS + name))
                                    file.inputStream().use { it.copyTo(zip) }
                                    zip.closeEntry()
                                }
                            }
                            val manifest = JSONObject()
                                .put("format", FORMAT)
                                .put("dbVersion", database.openHelper.readableDatabase.version)
                                .put("createdAt", System.currentTimeMillis())
                                .put("photos", names.size)
                                .put("settings", settings)
                            zip.putNextEntry(ZipEntry(MANIFEST))
                            zip.write(manifest.toString().toByteArray())
                            zip.closeEntry()
                        }
                    } ?: error("Impossibile scrivere il file scelto")
                } finally {
                    snapshot.delete()
                }
            }
        }

    suspend fun import(
        context: Context,
        database: PonaroDatabase,
        uri: Uri,
        applySettings: (JSONObject?) -> Unit = {},
    ): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val staging = File(context.cacheDir, "ponaro-import")
                staging.deleteRecursively()
                staging.mkdirs()
                val raw = File(context.cacheDir, "ponaro-import.zip")
                try {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        raw.outputStream().use { input.copyTo(it) }
                    } ?: error("Impossibile leggere il file scelto")
                    val content = extract(raw, staging)
                    val dbFile = File(staging, DB_ENTRY)
                    validate(database, dbFile)

                    // Photos first: if this fails, the current database is still untouched.
                    val photosDir = PhotoStore.directory(context).apply { mkdirs() }
                    val existing = photosDir.list()?.toSet().orEmpty()
                    content.photos.forEach { name ->
                        File(staging, PHOTOS + name).copyTo(File(photosDir, name), overwrite = true)
                    }

                    database.close()
                    val target = context.getDatabasePath(PonaroDatabase.NAME)
                    dbFile.copyTo(target, overwrite = true)
                    listOf("-wal", "-shm", "-journal").forEach { File(target.path + it).delete() }
                    val imported = content.photos.toSet()
                    runCatching { (existing - imported).forEach { File(photosDir, it).delete() } }
                    // Thumbnails are not in the backup: they are rebuilt after the restart if fast mode is on.
                    PhotoStore.deleteAllThumbnails(context)
                    // Old backups have no settings: keep the current ones.
                    applySettings(content.settings)
                } finally {
                    raw.delete()
                    staging.deleteRecursively()
                }
                restart(context)
            }
        }

    private data class Content(val photos: Set<String>, val settings: JSONObject?)

    private fun extract(zipFile: File, dir: File): Content {
        val photos = linkedSetOf<String>()
        var manifest: JSONObject? = null
        var total = 0L
        ZipInputStream(zipFile.inputStream().buffered()).use { zip ->
            generateSequence { zip.nextEntry }.forEach { entry ->
                val name = entry.name
                when {
                    entry.isDirectory -> Unit
                    name == MANIFEST -> manifest = JSONObject(zip.readEntry(1_000_000).decodeToString())
                    name == DB_ENTRY -> total += zip.writeEntry(File(dir, DB_ENTRY))
                    name.startsWith(PHOTOS) -> {
                        val fileName = name.removePrefix(PHOTOS)
                        require(
                            fileName.isNotEmpty() && '/' !in fileName && '\\' !in fileName && fileName != "..",
                        ) { "Archivio non valido" }
                        total += zip.writeEntry(File(dir, PHOTOS + fileName))
                        photos += fileName
                    }
                    else -> error("Archivio non valido")
                }
                require(total <= MAX_UNPACKED) { "Archivio troppo grande" }
                zip.closeEntry()
            }
        }
        require(manifest?.optInt("format", 0) == FORMAT) { "Formato di backup non supportato" }
        require(File(dir, DB_ENTRY).isFile) { "Archivio senza database" }
        return Content(photos, manifest?.optJSONObject("settings"))
    }

    private fun ZipInputStream.writeEntry(dest: File): Long {
        dest.parentFile?.mkdirs()
        dest.outputStream().use { copyTo(it, 64 * 1024) }
        return dest.length()
    }

    private fun ZipInputStream.readEntry(limit: Int): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(8 * 1024)
        while (true) {
            val read = read(buffer)
            if (read <= 0) break
            out.write(buffer, 0, read)
            require(out.size() <= limit) { "Archivio non valido" }
        }
        return out.toByteArray()
    }

    /** Photo file names referenced by the database. */
    private fun photoNames(dbFile: File): List<String> {
        val names = linkedSetOf<String>()
        SQLiteDatabase.openDatabase(dbFile.path, null, SQLiteDatabase.OPEN_READONLY).use { db ->
            listOf("chickens", "breeds").forEach { table ->
                db.rawQuery("SELECT photos FROM $table", null).use { cursor ->
                    while (cursor.moveToNext()) {
                        cursor.getString(0)?.split('\n')?.forEach { if (it.isNotBlank()) names += it }
                    }
                }
            }
            db.rawQuery("SELECT photo FROM breeds WHERE photo IS NOT NULL AND photo != ''", null).use { cursor ->
                while (cursor.moveToNext()) cursor.getString(0)?.takeIf { it.isNotBlank() }?.let { names += it }
            }
        }
        return names.toList()
    }

    private fun validate(database: PonaroDatabase, file: File) {
        val currentVersion = database.openHelper.readableDatabase.version
        SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READONLY).use { db ->
            require(db.version in 1..currentVersion) { "Versione del database non supportata" }
            val tables = db.rawQuery("SELECT name FROM sqlite_master WHERE type = 'table'", null)
                .use { cursor -> buildSet { while (cursor.moveToNext()) add(cursor.getString(0)) } }
            require(tables.containsAll(listOf("chickens", "breeds", "zones", "clutches"))) {
                "Il file non è un database di Ponaro"
            }
        }
    }

    private fun restart(context: Context) {
        val intent = context.packageManager.getLaunchIntentForPackage(context.packageName)
            ?.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK)
        if (intent != null) context.startActivity(intent)
        exitProcess(0)
    }
}
