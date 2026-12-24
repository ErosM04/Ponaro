package ErosM04.ponaro.data.merge

import android.content.Context
import androidx.room.withTransaction
import ErosM04.ponaro.data.PhotoStore
import ErosM04.ponaro.data.PonaroDatabase
import java.io.File

/** Merges a backup database into the current one without replacing existing rows. */
internal object BackupMerge {
    private const val TEMP_DB = "ponaro-merge-temp.db"

    /**
     * Migrates the staged backup database, copies its photos and inserts its rows into [database].
     * Existing zones and breeds with the same name are reused; all imported chickens, clutches,
     * movements, feed types and hybrid traits are added with remapped ids. Current settings remain.
     */
    suspend fun merge(
        context: Context,
        database: PonaroDatabase,
        stagedDb: File,
        photoSources: Map<String, File>,
    ) {
        val imported = loadMigrated(context, stagedDb)
        val copiedPhotos = copyPhotos(context, photoSources)
        try {
            database.withTransaction {
                insertMerged(database.openHelper.writableDatabase, imported)
            }
        } catch (error: Throwable) {
            copiedPhotos.forEach { PhotoStore.delete(context, it) }
            throw error
        }
    }

    /** Copies the staged database to a temporary Room database so Room runs its migrations. */
    private fun loadMigrated(context: Context, stagedDb: File): ImportedData {
        val temp = context.getDatabasePath(TEMP_DB)
        deleteDatabaseFiles(temp)
        temp.parentFile?.mkdirs()
        stagedDb.copyTo(temp, overwrite = true)
        val database = PonaroDatabase.build(context, TEMP_DB)
        try {
            return readImported(database.openHelper.writableDatabase)
        } finally {
            runCatching { database.close() }
            deleteDatabaseFiles(temp)
        }
    }

    /** Deletes a database file and its SQLite sidecar files. */
    private fun deleteDatabaseFiles(file: File) {
        listOf("", "-wal", "-shm", "-journal").forEach { File(file.path + it).delete() }
    }

    /** Copies backup photos that are missing from the current photo directory. */
    private fun copyPhotos(context: Context, photoSources: Map<String, File>): List<String> {
        val photosDir = PhotoStore.directory(context).apply { mkdirs() }
        val copied = mutableListOf<String>()
        try {
            photoSources.forEach { (name, source) ->
                val target = File(photosDir, name)
                if (!target.exists() && source.isFile) {
                    source.copyTo(target, overwrite = false)
                    copied += name
                }
            }
        } catch (error: Throwable) {
            copied.forEach { File(photosDir, it).delete() }
            throw error
        }
        return copied
    }
}
