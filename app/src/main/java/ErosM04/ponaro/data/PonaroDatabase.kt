package ErosM04.ponaro.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [Chicken::class, Breed::class, Zone::class, Clutch::class],
    version = 4,
    exportSchema = false,
)
@TypeConverters(Converters::class)
abstract class PonaroDatabase : RoomDatabase() {
    abstract fun dao(): PonaroDao

    companion object {
        const val NAME = "ponaro.db"

        fun build(context: Context): PonaroDatabase =
            Room.databaseBuilder(context, PonaroDatabase::class.java, NAME)
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                .addCallback(Seed)
                .build()

        private data class SeedBreed(
            val name: String,
            val ovaiola: Boolean?,
            val carne: Boolean?,
            val ornamentale: Boolean?,
            val nana: Boolean?,
            val particolarita: String?,
            val hybrid: Boolean = false,
        )

        private val seedBreeds = listOf(
            SeedBreed("Padovana", false, false, true, false, "Grande ciuffo"),
            SeedBreed("Ardennese", false, true, false, false, "Robusta razza da carne"),
            SeedBreed("Livorno", true, false, false, false, "Ottima produttrice di uova"),
            SeedBreed("Orpington", false, true, true, false, "Piumaggio folto e morbido"),
            SeedBreed("Moroseta", false, false, true, false, "Piumaggio setoso"),
            SeedBreed("Andalusa blu", true, false, false, false, "Uova bianche e piumaggio blu"),
            SeedBreed("Brahma", false, true, true, false, "Taglia molto grande"),
            SeedBreed("Cocincina", false, true, true, false, "Piumaggio abbondante"),
            SeedBreed("Amrocks", true, true, false, false, "Manto barrato"),
            SeedBreed("New Hampshire", true, true, false, false, "Crescita rapida"),
            SeedBreed("Marans", true, false, false, false, "Uova dal guscio scuro"),
            SeedBreed("Sussex", true, true, false, false, "Razza docile"),
            SeedBreed("Serama", false, false, true, true, "La più piccola razza nana"),
            SeedBreed("Ibrido", null, null, null, null, null, hybrid = true),
        )

        private fun insertDefaultBreeds(db: SupportSQLiteDatabase) {
            fun flag(value: Boolean?): Any? = value?.let { if (it) 1 else 0 }
            seedBreeds.forEach { breed ->
                db.execSQL(
                    "UPDATE breeds SET isDefault = 1 WHERE name = ?",
                    arrayOf<Any?>(breed.name),
                )
                db.execSQL(
                    "INSERT INTO breeds (name, ovaiola, carne, ornamentale, nana, particolarita, isHybrid, isDefault) " +
                        "SELECT ?, ?, ?, ?, ?, ?, ?, 1 " +
                        "WHERE NOT EXISTS (SELECT 1 FROM breeds WHERE name = ?)",
                    arrayOf<Any?>(
                        breed.name,
                        flag(breed.ovaiola),
                        flag(breed.carne),
                        flag(breed.ornamentale),
                        flag(breed.nana),
                        breed.particolarita,
                        if (breed.hybrid) 1 else 0,
                        breed.name,
                    ),
                )
            }
        }

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE breeds ADD COLUMN isDefault INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE chickens ADD COLUMN ancestry1Id INTEGER")
                db.execSQL("ALTER TABLE chickens ADD COLUMN ancestry2Id INTEGER")
                insertDefaultBreeds(db)
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE chickens ADD COLUMN notes TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE breeds ADD COLUMN photos TEXT NOT NULL DEFAULT ''")
                db.execSQL("UPDATE breeds SET photos = photo WHERE photo IS NOT NULL AND photo != ''")
            }
        }
    }

    private object Seed : Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            db.execSQL("INSERT INTO zones (name, colorIndex) VALUES ('Zona principale', 0)")
            insertDefaultBreeds(db)
        }
    }
}
