package ErosM04.ponaro.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase

/** Database Room dell'app. */
@Database(
    entities = [Chicken::class, Breed::class, Zone::class, Clutch::class, AppSettings::class, Movement::class],
    version = 12,
    exportSchema = true,
) 
@TypeConverters(Converters::class)
abstract class PonaroDatabase : RoomDatabase() {
    /** Restituisce il DAO di accesso ai dati. */
    abstract fun dao(): PonaroDao

    /** Costruzione del database e dati iniziali. */
    companion object {
        const val NAME = "ponaro.db"

        // Testing phase: schema changes reset the database instead of migrating old installs.
        fun build(context: Context): PonaroDatabase =
            Room.databaseBuilder(context, PonaroDatabase::class.java, NAME)
                // Only pre-8 test installs are reset; from 8 on every version must migrate.
                .fallbackToDestructiveMigrationFrom(dropAllTables = true, 1, 2, 3, 4, 5, 6, 7)
                .addMigrations(MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11, MIGRATION_11_12)
                .addCallback(Seed)
                .build()

        /** Dati iniziali di una razza predefinita. */
        private data class SeedBreed(
            val name: String,
            val ovaiola: Boolean?,
            val carne: Boolean?,
            val ornamentale: Boolean?,
            val nana: Boolean?,
            val gigante: Boolean?,
            val particolarita: String?,
            val hybrid: Boolean = false,
        )

        private val seedBreeds = listOf(
            SeedBreed("Padovana", false, false, true, false, false, "Grande ciuffo"),
            SeedBreed("Ardennese", false, true, false, false, false, "Robusta razza da carne"),
            SeedBreed("Livorno", true, false, false, false, false, "Ottima produttrice di uova"),
            SeedBreed("Orpington", false, true, true, false, false, "Piumaggio folto e morbido"),
            SeedBreed("Moroseta", false, false, true, false, false, "Piumaggio setoso"),
            SeedBreed("Andalusa blu", true, false, false, false, false, "Uova bianche e piumaggio blu"),
            SeedBreed("Brahma", false, true, true, false, true, "Taglia molto grande"),
            SeedBreed("Cocincina", false, true, true, false, true, "Piumaggio abbondante"),
            SeedBreed("Amrocks", true, true, false, false, false, "Manto barrato"),
            SeedBreed("New Hampshire", true, true, false, false, false, "Crescita rapida"),
            SeedBreed("Marans", true, false, false, false, false, "Uova dal guscio scuro"),
            SeedBreed("Sussex", true, true, false, false, false, "Razza docile"),
            SeedBreed("Serama", false, false, true, true, false, "La più piccola razza nana"),
            SeedBreed("Ibrido", null, null, null, null, null, null, hybrid = true),
        )

        /** Nomi delle razze predefinite, usati anche dalla migrazione per evitare collisioni. */
        internal fun defaultBreedNames(): List<String> = seedBreeds.map { it.name }

        /** Inserisce nel database le razze predefinite mancanti. */
        private fun insertDefaultBreeds(db: SupportSQLiteDatabase) {
            /** Converte un flag booleano nullable in valore SQL. */
            fun flag(value: Boolean?): Any? = value?.let { if (it) 1 else 0 }
            resolveBreedNameCollisions(db, defaultBreedNames())
            seedBreeds.forEach { breed ->
                db.execSQL(
                    "UPDATE breeds SET isDefault = 1 WHERE name = ?",
                    arrayOf<Any?>(breed.name),
                )
                db.execSQL(
                    "INSERT INTO breeds (name, ovaiola, carne, ornamentale, nana, gigante, particolarita, isHybrid, isDefault) " +
                        "SELECT ?, ?, ?, ?, ?, ?, ?, ?, 1 " +
                        "WHERE NOT EXISTS (SELECT 1 FROM breeds WHERE name = ?)",
                    arrayOf(
                        breed.name,
                        flag(breed.ovaiola),
                        flag(breed.carne),
                        flag(breed.ornamentale),
                        flag(breed.nana),
                        flag(breed.gigante),
                        breed.particolarita,
                        if (breed.hybrid) 1 else 0,
                        breed.name,
                    ),
                )
            }
        }
    }

    /** Callback Room che popola zone e razze predefinite. */
    private object Seed : Callback() {
        /** Crea la zona principale e inserisce le razze predefinite. */
        override fun onCreate(db: SupportSQLiteDatabase) {
            db.execSQL("INSERT INTO zones (name, colorIndex, isMain, pinned, pinOrder) VALUES ('Zona principale', 0, 1, 1, 1)")
            insertDefaultBreeds(db)
        }

        // Destructive schema resets skip onCreate, so make sure the defaults exist on every open.
        override fun onOpen(db: SupportSQLiteDatabase) {
            val hasZone = db.query("SELECT COUNT(*) FROM zones").use { it.moveToFirst() && it.getInt(0) > 0 }
            if (!hasZone) {
                db.execSQL("INSERT INTO zones (name, colorIndex, isMain, pinned, pinOrder) VALUES ('Zona principale', 0, 1, 1, 1)")
            }
            insertDefaultBreeds(db)
        }
    }
}

/**
 * Rinomina le razze custom in collisione con [defaultNames] con il suffisso " custom" e poi
 * risolve le collisioni tra razze custom con suffissi "_1", "_2", ecc.
 * Se più righe hanno lo stesso nome predefinito, la prima marcata default resta quella di sistema.
 */
internal fun resolveBreedNameCollisions(db: SupportSQLiteDatabase, defaultNames: Collection<String>) {
    defaultNames.forEach { defaultName ->
        val rows = mutableListOf<Triple<Long, String, Boolean>>()
        db.query(
            "SELECT id, name, isDefault FROM breeds WHERE name = ? ORDER BY id",
            arrayOf(defaultName),
        ).use { cursor ->
            while (cursor.moveToNext()) {
                rows += Triple(cursor.getLong(0), cursor.getString(1), cursor.getInt(2) != 0)
            }
        }
        val defaultId = rows.firstOrNull { it.third }?.first
        rows.filter { it.first != defaultId }.forEach { (id, name, _) ->
            db.execSQL(
                "UPDATE breeds SET name = ?, isDefault = 0 WHERE id = ?",
                arrayOf(customCollisionBreedName(name), id),
            )
        }
    }
    val rows = mutableListOf<Triple<Long, String, Boolean>>()
    db.query("SELECT id, name, isDefault FROM breeds ORDER BY id").use { cursor ->
        while (cursor.moveToNext()) {
            rows += Triple(cursor.getLong(0), cursor.getString(1), cursor.getInt(2) != 0)
        }
    }
    val used = mutableSetOf<String>()
    val reserved = rows.map { it.second }.toSet()
    rows.forEach { (id, name, isDefault) ->
        if (isDefault || name !in used) {
            used += name
        } else {
            var index = 1
            var candidate: String
            do {
                candidate = breedNameWithSuffix(name, "_$index")
                index++
            } while (candidate in used || candidate in reserved)
            db.execSQL("UPDATE breeds SET name = ? WHERE id = ?", arrayOf(candidate, id))
            used += candidate
        }
    }
}
