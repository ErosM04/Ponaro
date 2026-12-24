package ErosM04.ponaro.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import androidx.sqlite.db.SupportSQLiteDatabase
import ErosM04.ponaro.R
import ErosM04.ponaro.data.merge.BackupMerge
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlin.system.exitProcess
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/** Thrown when an imported backup cannot be read by the current app version. */
class BackupImportException(
    val backupAppVersion: String?,
    message: String,
) : Exception(message)

/** How an imported backup is applied: replace current data or merge it into existing data. */
enum class BackupImportMode {
    /** Replaces database, photos and settings with the backup content. */
    REPLACE,

    /** Adds backup data to the existing database without removing current rows. */
    MERGE,
}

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
    private const val MIN_DB_VERSION = 8

    /** Exports database, photos, and settings into a ZIP archive. */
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
                                .put("appVersion", appVersion(context))
                                .put("createdAt", System.currentTimeMillis())
                                .put("photos", names.size)
                                .put("settings", settings)
                            zip.putNextEntry(ZipEntry(MANIFEST))
                            zip.write(manifest.toString().toByteArray())
                            zip.closeEntry()
                        }
                    } ?: error(context.getString(R.string.backup_error_write))
                } finally {
                    snapshot.delete()
                }
            }
        }

    /** Imports a ZIP backup replacing or merging database and photos, then restarts the app. */
    suspend fun import(
        context: Context,
        database: PonaroDatabase,
        uri: Uri,
        applySettings: (JSONObject?) -> Unit = {},
        mode: BackupImportMode = BackupImportMode.REPLACE,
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
                    } ?: error(context.getString(R.string.backup_error_read))
                    val content = extract(context, raw, staging)
                    val dbFile = File(staging, DB_ENTRY)
                    validate(context, database, dbFile, content.appVersion)

                    if (mode == BackupImportMode.MERGE) {
                        BackupMerge.merge(
                            context,
                            database,
                            dbFile,
                            content.photos.associateWith { File(staging, PHOTOS + it) },
                        )
                    } else {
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
                    }
                } finally {
                    raw.delete()
                    staging.deleteRecursively()
                }
                restart(context)
            }
        }

    /** Content extracted from a backup archive. */
    private data class Content(
        val photos: Set<String>,
        val settings: JSONObject?,
        val appVersion: String?,
    )

    /** Extracts and validates the contents of the backup ZIP. */
    private fun extract(context: Context, zipFile: File, dir: File): Content {
        val photos = linkedSetOf<String>()
        var manifest: JSONObject? = null
        var total = 0L
        ZipInputStream(zipFile.inputStream().buffered()).use { zip ->
            generateSequence { zip.nextEntry }.forEach { entry ->
                val name = entry.name
                when {
                    entry.isDirectory -> Unit
                    name == MANIFEST -> manifest = JSONObject(zip.readEntry(context, 1_000_000).decodeToString())
                    name == DB_ENTRY -> total += zip.writeEntry(File(dir, DB_ENTRY))
                    name.startsWith(PHOTOS) -> {
                        val fileName = name.removePrefix(PHOTOS)
                        require(
                            fileName.isNotEmpty() && '/' !in fileName && '\\' !in fileName && fileName != "..",
                        ) { context.getString(R.string.backup_error_invalid_archive) }
                        total += zip.writeEntry(File(dir, PHOTOS + fileName))
                        photos += fileName
                    }
                    else -> error(context.getString(R.string.backup_error_invalid_archive))
                }
                require(total <= MAX_UNPACKED) { context.getString(R.string.backup_error_too_large) }
                zip.closeEntry()
            }
        }
        val backupAppVersion = manifest?.optString("appVersion")?.takeIf { it.isNotBlank() }
        if (manifest?.optInt("format", 0) != FORMAT) {
            throw BackupImportException(backupAppVersion, context.getString(R.string.backup_error_unsupported_format))
        }
        require(File(dir, DB_ENTRY).isFile) { context.getString(R.string.backup_error_no_database) }
        return Content(photos, manifest?.optJSONObject("settings"), backupAppVersion)
    }

    /** Copies the current ZIP entry to the destination file and returns its size. */
    private fun ZipInputStream.writeEntry(dest: File): Long {
        dest.parentFile?.mkdirs()
        dest.outputStream().use { copyTo(it, 64 * 1024) }
        return dest.length()
    }

    /** Reads the current ZIP entry up to the given limit. */
    private fun ZipInputStream.readEntry(context: Context, limit: Int): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(8 * 1024)
        while (true) {
            val read = read(buffer)
            if (read <= 0) break
            out.write(buffer, 0, read)
            require(out.size() <= limit) { context.getString(R.string.backup_error_invalid_archive) }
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

    /** Validates the backup database version, compatibility, and tables. */
    private fun validate(context: Context, database: PonaroDatabase, file: File, backupAppVersion: String?) {
        val currentVersion = database.openHelper.readableDatabase.version
        val currentHash = identityHash(database.openHelper.readableDatabase)
        SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READONLY).use { db ->
            if (db.version !in MIN_DB_VERSION..currentVersion) {
                throw BackupImportException(backupAppVersion, context.getString(R.string.backup_error_unsupported_db_version))
            }
            if (db.version == currentVersion && identityHash(db) != currentHash) {
                throw BackupImportException(backupAppVersion, context.getString(R.string.backup_error_incompatible_db))
            }
            val tables = db.rawQuery("SELECT name FROM sqlite_master WHERE type = 'table'", null)
                .use { cursor -> buildSet { while (cursor.moveToNext()) add(cursor.getString(0)) } }
            val required = if (db.version >= 12) {
                listOf("chickens", "breeds", "zones", "clutches", "movements")
            } else {
                listOf("chickens", "breeds", "zones", "clutches")
            }
            require(tables.containsAll(required)) {
                context.getString(R.string.backup_error_not_ponaro_db)
            }
        }
    }

    /** Returns Room's identity hash of the database, if present. */
    private fun identityHash(db: SQLiteDatabase): String? = runCatching {
        db.rawQuery("SELECT identity_hash FROM room_master_table WHERE id = 42", null).use {
            if (it.moveToFirst()) it.getString(0) else null
        }
    }.getOrNull()

    /** Returns Room's identity hash of the SupportSQLite database, if present. */
    private fun identityHash(db: SupportSQLiteDatabase): String? = runCatching {
        db.query("SELECT identity_hash FROM room_master_table WHERE id = 42").use {
            if (it.moveToFirst()) it.getString(0) else null
        }
    }.getOrNull()

    /** Returns the app version name, if available. */
    @Suppress("DEPRECATION")
    private fun appVersion(context: Context): String? = runCatching {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName
    }.getOrNull()

    /** Restarts the app after a successful import. */
    private fun restart(context: Context) {
        val intent = context.packageManager.getLaunchIntentForPackage(context.packageName)
            ?.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK)
        if (intent != null) context.startActivity(intent)
        exitProcess(0)
    }
}
