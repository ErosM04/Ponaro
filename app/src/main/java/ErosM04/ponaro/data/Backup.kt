package ErosM04.ponaro.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import java.io.File
import kotlin.system.exitProcess
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Export/import of the Room database file. Photos live outside the database and are not included;
 * an import replaces every table and restarts the app.
 */
object Backup {

    suspend fun export(context: Context, database: PonaroDatabase, uri: Uri): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                // Move pending WAL pages into the main file before copying it.
                database.openHelper.writableDatabase.query("PRAGMA wal_checkpoint(FULL)").close()
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    context.getDatabasePath(PonaroDatabase.NAME).inputStream().use { it.copyTo(out) }
                } ?: error("Impossibile scrivere il file scelto")
                Unit
            }
        }

    suspend fun import(context: Context, database: PonaroDatabase, uri: Uri): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val staging = File(context.cacheDir, "ponaro-import.db")
                try {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        staging.outputStream().use { input.copyTo(it) }
                    } ?: error("Impossibile leggere il file scelto")
                    validate(database, staging)
                    database.close()
                    val target = context.getDatabasePath(PonaroDatabase.NAME)
                    staging.copyTo(target, overwrite = true)
                    listOf("-wal", "-shm", "-journal").forEach { suffix ->
                        File(target.path + suffix).delete()
                    }
                } finally {
                    staging.delete()
                }
                restart(context)
            }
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
