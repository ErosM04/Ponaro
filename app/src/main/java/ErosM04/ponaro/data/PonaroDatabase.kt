package ErosM04.ponaro.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [Chicken::class, Breed::class, Zone::class, Clutch::class, AppSettings::class],
    version = 11,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class PonaroDatabase : RoomDatabase() {
    abstract fun dao(): PonaroDao

    companion object {
        const val NAME = "ponaro.db"

        // Testing phase: schema changes reset the database instead of migrating old installs.
        fun build(context: Context): PonaroDatabase =
            Room.databaseBuilder(context, PonaroDatabase::class.java, NAME)
                // Only pre-8 test installs are reset; 8→9 onward must migrate.
                .fallbackToDestructiveMigrationFrom(dropAllTables = true, 1, 2, 3, 4, 5, 6, 7)
                .addMigrations(MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11)
                .addCallback(Seed)
                .build()

        /** Adds the main-zone flag and marks the current "Zona principale" (or the first zone). */
        private val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `zones` ADD COLUMN `isMain` INTEGER NOT NULL DEFAULT 0")
                db.execSQL(
                    "UPDATE `zones` SET `isMain` = 1 WHERE `id` = " +
                        "(SELECT `id` FROM `zones` WHERE `name` = 'Zona principale' ORDER BY `id` LIMIT 1)",
                )
                db.execSQL(
                    "UPDATE `zones` SET `isMain` = 1 WHERE `id` = (SELECT `id` FROM `zones` ORDER BY `id` LIMIT 1) " +
                        "AND NOT EXISTS (SELECT 1 FROM `zones` WHERE `isMain` = 1)",
                )
            }
        }

        /** Adds the single-row settings table used by the fast mode. */
        private val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `app_settings` (`id` INTEGER NOT NULL, `fastMode` INTEGER NOT NULL DEFAULT 0, PRIMARY KEY(`id`))",
                )
            }
        }

        /** Adds foreign keys and their indices; SQLite needs the tables recreated. */
        private val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Keep FK checks until the replaced tables are back in place.
                db.execSQL("PRAGMA defer_foreign_keys = ON")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `breeds_new` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `photo` TEXT, `photos` TEXT NOT NULL DEFAULT '', `ovaiola` INTEGER, `carne` INTEGER, `ornamentale` INTEGER, `nana` INTEGER, `gigante` INTEGER, `particolarita` TEXT, `isHybrid` INTEGER NOT NULL, `ancestry1Id` INTEGER, `ancestry2Id` INTEGER, `isDefault` INTEGER NOT NULL DEFAULT 0, FOREIGN KEY(`ancestry1Id`) REFERENCES `breeds`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL , FOREIGN KEY(`ancestry2Id`) REFERENCES `breeds`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `chickens_new` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `sex` TEXT, `birthDate` INTEGER, `addedAt` INTEGER NOT NULL, `laysEggs` INTEGER NOT NULL, `breedId` INTEGER, `zoneId` INTEGER, `photos` TEXT NOT NULL, `ovaiola` INTEGER, `carne` INTEGER, `ornamentale` INTEGER, `nana` INTEGER, `gigante` INTEGER, `particolarita` TEXT, `broodyHenId` INTEGER, `originClutchId` INTEGER, `ancestry1Id` INTEGER, `ancestry2Id` INTEGER, `notes` TEXT NOT NULL DEFAULT '', `inOven` INTEGER NOT NULL DEFAULT 0, `deathDate` INTEGER, FOREIGN KEY(`breedId`) REFERENCES `breeds`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL , FOREIGN KEY(`zoneId`) REFERENCES `zones`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL , FOREIGN KEY(`originClutchId`) REFERENCES `clutches`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL , FOREIGN KEY(`broodyHenId`) REFERENCES `chickens`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL , FOREIGN KEY(`ancestry1Id`) REFERENCES `breeds`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL , FOREIGN KEY(`ancestry2Id`) REFERENCES `breeds`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `clutches_new` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `henId` INTEGER NOT NULL, `startDay` INTEGER NOT NULL, `endDay` INTEGER, `eggs` INTEGER, `chicks` INTEGER, FOREIGN KEY(`henId`) REFERENCES `chickens`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )
                    """.trimIndent(),
                )

                db.execSQL(
                    "INSERT INTO breeds_new (id, name, photo, photos, ovaiola, carne, ornamentale, nana, gigante, particolarita, isHybrid, ancestry1Id, ancestry2Id, isDefault) " +
                        "SELECT id, name, photo, photos, ovaiola, carne, ornamentale, nana, gigante, particolarita, isHybrid, ancestry1Id, ancestry2Id, isDefault FROM breeds",
                )
                db.execSQL(
                    "INSERT INTO chickens_new (id, name, sex, birthDate, addedAt, laysEggs, breedId, zoneId, photos, ovaiola, carne, ornamentale, nana, gigante, particolarita, broodyHenId, originClutchId, ancestry1Id, ancestry2Id, notes, inOven, deathDate) " +
                        "SELECT id, name, sex, birthDate, addedAt, laysEggs, breedId, zoneId, photos, ovaiola, carne, ornamentale, nana, gigante, particolarita, broodyHenId, originClutchId, ancestry1Id, ancestry2Id, notes, inOven, deathDate FROM chickens",
                )
                db.execSQL(
                    "INSERT INTO clutches_new (id, henId, startDay, endDay, eggs, chicks) " +
                        "SELECT id, henId, startDay, endDay, eggs, chicks FROM clutches",
                )

                db.execSQL("DROP TABLE IF EXISTS `chickens`")
                db.execSQL("DROP TABLE IF EXISTS `breeds`")
                db.execSQL("DROP TABLE IF EXISTS `clutches`")
                db.execSQL("ALTER TABLE `breeds_new` RENAME TO `breeds`")
                db.execSQL("ALTER TABLE `chickens_new` RENAME TO `chickens`")
                db.execSQL("ALTER TABLE `clutches_new` RENAME TO `clutches`")

                db.execSQL("CREATE INDEX IF NOT EXISTS `index_chickens_breedId` ON `chickens` (`breedId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_chickens_zoneId` ON `chickens` (`zoneId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_chickens_originClutchId` ON `chickens` (`originClutchId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_chickens_broodyHenId` ON `chickens` (`broodyHenId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_chickens_ancestry1Id` ON `chickens` (`ancestry1Id`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_chickens_ancestry2Id` ON `chickens` (`ancestry2Id`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_breeds_ancestry1Id` ON `breeds` (`ancestry1Id`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_breeds_ancestry2Id` ON `breeds` (`ancestry2Id`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_clutches_henId` ON `clutches` (`henId`)")

                // Orphans from the old repository-only integrity cannot satisfy the new foreign keys.
                db.execSQL("UPDATE chickens SET breedId = NULL WHERE breedId IS NOT NULL AND breedId NOT IN (SELECT id FROM breeds)")
                db.execSQL("UPDATE chickens SET zoneId = NULL WHERE zoneId IS NOT NULL AND zoneId NOT IN (SELECT id FROM zones)")
                db.execSQL("UPDATE chickens SET broodyHenId = NULL WHERE broodyHenId IS NOT NULL AND broodyHenId NOT IN (SELECT id FROM chickens)")
                db.execSQL("DELETE FROM clutches WHERE henId NOT IN (SELECT id FROM chickens)")
                db.execSQL("UPDATE chickens SET originClutchId = NULL WHERE originClutchId IS NOT NULL AND originClutchId NOT IN (SELECT id FROM clutches)")
                db.execSQL("UPDATE chickens SET ancestry1Id = NULL WHERE ancestry1Id IS NOT NULL AND ancestry1Id NOT IN (SELECT id FROM breeds)")
                db.execSQL("UPDATE chickens SET ancestry2Id = NULL WHERE ancestry2Id IS NOT NULL AND ancestry2Id NOT IN (SELECT id FROM breeds)")
                db.execSQL("UPDATE breeds SET ancestry1Id = NULL WHERE ancestry1Id IS NOT NULL AND ancestry1Id NOT IN (SELECT id FROM breeds)")
                db.execSQL("UPDATE breeds SET ancestry2Id = NULL WHERE ancestry2Id IS NOT NULL AND ancestry2Id NOT IN (SELECT id FROM breeds)")
            }
        }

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

        private fun insertDefaultBreeds(db: SupportSQLiteDatabase) {
            fun flag(value: Boolean?): Any? = value?.let { if (it) 1 else 0 }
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

    private object Seed : Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            db.execSQL("INSERT INTO zones (name, colorIndex, isMain) VALUES ('Zona principale', 0, 1)")
            insertDefaultBreeds(db)
        }

        // Destructive schema resets skip onCreate, so make sure the defaults exist on every open.
        override fun onOpen(db: SupportSQLiteDatabase) {
            val hasZone = db.query("SELECT COUNT(*) FROM zones").use { it.moveToFirst() && it.getInt(0) > 0 }
            if (!hasZone) {
                db.execSQL("INSERT INTO zones (name, colorIndex, isMain) VALUES ('Zona principale', 0, 1)")
            }
            insertDefaultBreeds(db)
        }
    }
}
