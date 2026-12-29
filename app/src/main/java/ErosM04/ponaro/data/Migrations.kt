package ErosM04.ponaro.data

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** Adds foreign keys and their indices; SQLite needs the tables recreated. */
internal val MIGRATION_8_9 = object : Migration(8, 9) {
    /** Recreates the tables with foreign keys and indices and cleans up orphan references. */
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

/** Adds the single-row settings table, the fast mode and the main-zone flag. */
internal val MIGRATION_9_10 = object : Migration(9, 10) {
    /** Adds settings and the main zone flag. */
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `app_settings` (`id` INTEGER NOT NULL, `fastMode` INTEGER NOT NULL DEFAULT 0, PRIMARY KEY(`id`))",
        )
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

/** Adds the zone pin columns; old databases start with the main zone pinned. */
internal val MIGRATION_10_11 = object : Migration(10, 11) {
    /** Adds zone pin fields, pins the main zone, and renames colliding custom breeds. */
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `zones` ADD COLUMN `pinned` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE `zones` ADD COLUMN `pinOrder` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("UPDATE `zones` SET `pinned` = 1, `pinOrder` = 1 WHERE `isMain` = 1")
        resolveBreedNameCollisions(db, PonaroDatabase.defaultBreedNames())
    }
}

/** Adds the movements table used by the Conti screen. */
internal val MIGRATION_11_12 = object : Migration(11, 12) {
    /** Creates economic movements with oven chicken and feed type, plus the feed types table. */
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `feed_types` (`name` TEXT NOT NULL, PRIMARY KEY(`name`))")
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `movements` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`category` TEXT NOT NULL, " +
                "`name` TEXT NOT NULL, " +
                "`quantity` REAL NOT NULL, " +
                "`isKg` INTEGER NOT NULL, " +
                "`amountCents` INTEGER NOT NULL, " +
                "`date` INTEGER NOT NULL, " +
                "`chickenId` INTEGER, " +
                "`feedType` TEXT, " +
                "FOREIGN KEY(`chickenId`) REFERENCES `chickens`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL, " +
                "FOREIGN KEY(`feedType`) REFERENCES `feed_types`(`name`) ON UPDATE NO ACTION ON DELETE NO ACTION)",
        )
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_movements_chickenId` ON `movements` (`chickenId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_movements_feedType` ON `movements` (`feedType`)")
    }
}

/** Adds the table of hybrid chicken trait suggestions and clears duplicate chicken ancestries. */
internal val MIGRATION_12_13 = object : Migration(12, 13) {
    /** Creates the hybrid particularity suggestion table, empty for migrated databases. */
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `hybrid_traits` (`name` TEXT NOT NULL, PRIMARY KEY(`name`))")
        db.execSQL(
            "UPDATE `chickens` SET `ancestry2Id` = NULL " +
                "WHERE `ancestry2Id` IS NOT NULL AND `ancestry2Id` = `ancestry1Id`",
        )
    }
}

/** Allows incubator clutches and broody incubator, and derives suggestions from source rows. */
internal val MIGRATION_13_14 = object : Migration(13, 14) {
    /** Rebuilds clutches and movements, adds the incubator flag and eaten meat value, and drops suggestion tables. */
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `chickens` ADD COLUMN `broodyIsIncubator` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE `app_settings` ADD COLUMN `eatenMeatValueCents` INTEGER NOT NULL DEFAULT 600")
        db.execSQL("PRAGMA defer_foreign_keys = ON")
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `clutches_new` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`henId` INTEGER, `startDay` INTEGER NOT NULL, `endDay` INTEGER, `eggs` INTEGER, `chicks` INTEGER, " +
                "FOREIGN KEY(`henId`) REFERENCES `chickens`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
        )
        db.execSQL(
            "INSERT INTO `clutches_new` (`id`, `henId`, `startDay`, `endDay`, `eggs`, `chicks`) " +
                "SELECT `id`, `henId`, `startDay`, `endDay`, `eggs`, `chicks` FROM `clutches`",
        )
        db.execSQL("DROP TABLE IF EXISTS `clutches`")
        db.execSQL("ALTER TABLE `clutches_new` RENAME TO `clutches`")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_clutches_henId` ON `clutches` (`henId`)")
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `movements_new` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`category` TEXT NOT NULL, `name` TEXT NOT NULL, `quantity` REAL NOT NULL, `isKg` INTEGER NOT NULL, " +
                "`amountCents` INTEGER NOT NULL, `date` INTEGER NOT NULL, `chickenId` INTEGER, `feedType` TEXT, " +
                "FOREIGN KEY(`chickenId`) REFERENCES `chickens`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL )",
        )
        db.execSQL(
            "INSERT INTO `movements_new` (`id`, `category`, `name`, `quantity`, `isKg`, `amountCents`, `date`, `chickenId`, `feedType`) " +
                "SELECT `id`, `category`, `name`, `quantity`, `isKg`, `amountCents`, `date`, `chickenId`, `feedType` FROM `movements`",
        )
        db.execSQL("DROP TABLE IF EXISTS `movements`")
        db.execSQL("ALTER TABLE `movements_new` RENAME TO `movements`")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_movements_chickenId` ON `movements` (`chickenId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_movements_feedType` ON `movements` (`feedType`)")
        db.execSQL("DROP TABLE IF EXISTS `feed_types`")
        db.execSQL("DROP TABLE IF EXISTS `hybrid_traits`")
        db.execSQL(
            "UPDATE `movements` SET `name` = 'Carne di ' || `name` " +
                "WHERE `category` = 'MEAT' AND `name` NOT LIKE 'Carne di %' " +
                "AND `name` NOT LIKE 'Vend. Carne di %' AND `name` NOT LIKE 'Acq. Carne di %'",
        )
        db.execSQL(
            "UPDATE `movements` SET `name` = 'Pranzo con ' || `name` " +
                "WHERE `category` = 'EATEN' AND `name` NOT LIKE 'Pranzo con %'",
        )
    }
}
