package ErosM04.ponaro.data.merge

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import ErosM04.ponaro.data.Breed
import ErosM04.ponaro.data.Chicken
import ErosM04.ponaro.data.Clutch
import ErosM04.ponaro.data.DEFAULT_EATEN_MEAT_VALUE_CENTS
import ErosM04.ponaro.data.Movement
import ErosM04.ponaro.data.MovementCategory
import ErosM04.ponaro.data.Zone
import ErosM04.ponaro.data.eatenMeatAmountCents

/** Inserts imported rows in foreign-key order, remapping ids and reusing existing named zones/breeds. */
internal fun insertMerged(db: SupportSQLiteDatabase, imported: ImportedData) {
    val zoneIds = mergeZones(db, imported.zones)
    val breedIds = mergeBreeds(db, imported.breeds)
    val chickenIds = mergeChickens(db, imported.chickens, zoneIds, breedIds)
    val clutchIds = mergeClutches(db, imported.clutches, chickenIds)
    linkChickenReferences(db, imported.chickens, chickenIds, clutchIds)
    mergeMovements(db, imported.movements, chickenIds)
}

/** Reuses zones with the same normalized name and inserts the others. */
private fun mergeZones(db: SupportSQLiteDatabase, imported: List<Zone>): MergeIdMap {
    val ids = MergeIdMap()
    val byName = mutableMapOf<String, Long>()
    var hasMain = db.query("SELECT 1 FROM zones WHERE isMain = 1 LIMIT 1").use { it.moveToFirst() }
    db.query("SELECT id, name FROM zones ORDER BY id").use { c ->
        while (c.moveToNext()) byName.putIfAbsent(mergeNameKey(c.getString(1)), c.getLong(0))
    }
    imported.forEach { zone ->
        val existing = byName[mergeNameKey(zone.name)]
        if (existing != null) {
            ids.link(zone.id, existing)
        } else {
            val isMain = zone.isMain && !hasMain
            val values = ContentValues().apply {
                put("name", zone.name)
                put("colorIndex", zone.colorIndex)
                put("isMain", if (isMain) 1 else 0)
                put("pinned", if (zone.pinned) 1 else 0)
                put("pinOrder", zone.pinOrder)
            }
            val id = db.insert("zones", SQLiteDatabase.CONFLICT_ABORT, values)
            if (isMain) hasMain = true
            byName[mergeNameKey(zone.name)] = id
            ids.link(zone.id, id)
        }
    }
    return ids
}

/** Reuses breeds with the same normalized name and inserts the others with mapped ancestries. */
private fun mergeBreeds(db: SupportSQLiteDatabase, imported: List<Breed>): MergeIdMap {
    val ids = MergeIdMap()
    val byName = mutableMapOf<String, Long>()
    db.query("SELECT id, name FROM breeds ORDER BY id").use { c ->
        while (c.moveToNext()) byName.putIfAbsent(mergeNameKey(c.getString(1)), c.getLong(0))
    }
    val inserted = mutableListOf<Pair<Long, Breed>>()
    imported.forEach { breed ->
        val existing = byName[mergeNameKey(breed.name)]
        if (existing != null) {
            ids.link(breed.id, existing)
        } else {
            val values = ContentValues().apply {
                put("name", breed.name)
                putNullableString("photo", breed.photo)
                put("photos", breed.photos.joinToString("\n"))
                putNullableFlag("ovaiola", breed.ovaiola)
                putNullableFlag("carne", breed.carne)
                putNullableFlag("ornamentale", breed.ornamentale)
                putNullableFlag("nana", breed.nana)
                putNullableFlag("gigante", breed.gigante)
                putNullableString("particolarita", breed.particolarita)
                put("isHybrid", if (breed.isHybrid) 1 else 0)
                putNull("ancestry1Id")
                putNull("ancestry2Id")
                put("isDefault", if (breed.isDefault) 1 else 0)
            }
            val id = db.insert("breeds", SQLiteDatabase.CONFLICT_ABORT, values)
            byName[mergeNameKey(breed.name)] = id
            ids.link(breed.id, id)
            inserted += id to breed
        }
    }
    inserted.forEach { (id, breed) ->
        val (ancestry1, ancestry2) = resolveImportedAncestry(breed.ancestry1Id, breed.ancestry2Id, ids)
        db.execSQL(
            "UPDATE breeds SET ancestry1Id = ?, ancestry2Id = ? WHERE id = ?",
            arrayOf<Any?>(ancestry1, ancestry2, id),
        )
    }
    return ids
}

/** Inserts every imported chicken with a new id and remapped breed, zone and ancestry references. */
private fun mergeChickens(
    db: SupportSQLiteDatabase,
    imported: List<Chicken>,
    zoneIds: MergeIdMap,
    breedIds: MergeIdMap,
): MergeIdMap {
    val ids = MergeIdMap()
    imported.forEach { chicken ->
        val (ancestry1, ancestry2) = resolveImportedAncestry(chicken.ancestry1Id, chicken.ancestry2Id, breedIds)
        val values = ContentValues().apply {
            put("name", chicken.name)
            putNullableString("sex", chicken.sex?.name)
            putNullableLong("birthDate", chicken.birthDate)
            put("addedAt", chicken.addedAt)
            put("laysEggs", if (chicken.laysEggs) 1 else 0)
            putNullableLong("breedId", breedIds.resolve(chicken.breedId))
            putNullableLong("zoneId", zoneIds.resolve(chicken.zoneId))
            put("photos", chicken.photos.joinToString("\n"))
            putNullableFlag("ovaiola", chicken.ovaiola)
            putNullableFlag("carne", chicken.carne)
            putNullableFlag("ornamentale", chicken.ornamentale)
            putNullableFlag("nana", chicken.nana)
            putNullableFlag("gigante", chicken.gigante)
            putNullableString("particolarita", chicken.particolarita)
            putNull("broodyHenId")
            put("broodyIsIncubator", if (chicken.broodyIsIncubator) 1 else 0)
            putNull("originClutchId")
            putNullableLong("ancestry1Id", ancestry1)
            putNullableLong("ancestry2Id", ancestry2)
            put("notes", chicken.notes)
            put("inOven", if (chicken.inOven) 1 else 0)
            putNullableLong("deathDate", chicken.deathDate)
        }
        val id = db.insert("chickens", SQLiteDatabase.CONFLICT_ABORT, values)
        ids.link(chicken.id, id)
    }
    return ids
}

/** Inserts imported clutches remapping their hen id; clutches of unknown hens are skipped, incubator ones kept. */
private fun mergeClutches(
    db: SupportSQLiteDatabase,
    imported: List<Clutch>,
    chickenIds: MergeIdMap,
): MergeIdMap {
    val ids = MergeIdMap()
    imported.forEach { clutch ->
        val henId = clutch.henId?.let { chickenIds.resolve(it) ?: return@forEach }
        val values = ContentValues().apply {
            putNullableLong("henId", henId)
            put("startDay", clutch.startDay)
            putNullableLong("endDay", clutch.endDay)
            putNullableInt("eggs", clutch.eggs)
            putNullableInt("chicks", clutch.chicks)
        }
        val id = db.insert("clutches", SQLiteDatabase.CONFLICT_ABORT, values)
        ids.link(clutch.id, id)
    }
    return ids
}

/** Sets broody-hen and origin-clutch links after all chickens and clutches have new ids. */
private fun linkChickenReferences(
    db: SupportSQLiteDatabase,
    imported: List<Chicken>,
    chickenIds: MergeIdMap,
    clutchIds: MergeIdMap,
) {
    imported.forEach { chicken ->
        val broody = chickenIds.resolve(chicken.broodyHenId)
        val clutch = clutchIds.resolve(chicken.originClutchId)
        if (broody != null || clutch != null) {
            val id = chickenIds.resolve(chicken.id) ?: return@forEach
            db.execSQL(
                "UPDATE chickens SET broodyHenId = ?, originClutchId = ? WHERE id = ?",
                arrayOf<Any?>(broody, clutch, id),
            )
        }
    }
}

/** Inserts imported movements with remapped chicken ids, keeping Eaten amounts aligned with current settings. */
private fun mergeMovements(
    db: SupportSQLiteDatabase,
    imported: List<Movement>,
    chickenIds: MergeIdMap,
) {
    val eatenPrice = db.query("SELECT eatenMeatValueCents FROM app_settings WHERE id = 1").use { c ->
        if (c.moveToFirst()) c.getLong(0) else DEFAULT_EATEN_MEAT_VALUE_CENTS
    }
    imported.forEach { movement ->
        val amountCents = if (movement.category == MovementCategory.EATEN) {
            eatenMeatAmountCents(movement.quantity, eatenPrice)
        } else {
            movement.amountCents
        }
        val values = ContentValues().apply {
            put("category", movement.category.name)
            put("name", movement.name)
            put("quantity", movement.quantity)
            put("isKg", if (movement.category == MovementCategory.EATEN || movement.isKg) 1 else 0)
            put("amountCents", amountCents)
            put("date", movement.date)
            putNullableLong("chickenId", chickenIds.resolve(movement.chickenId))
            putNullableString("feedType", movement.feedType)
        }
        db.insert("movements", SQLiteDatabase.CONFLICT_ABORT, values)
    }
}

/** Writes a nullable text column. */
private fun ContentValues.putNullableString(key: String, value: String?) {
    if (value == null) putNull(key) else put(key, value)
}

/** Writes a nullable long column. */
private fun ContentValues.putNullableLong(key: String, value: Long?) {
    if (value == null) putNull(key) else put(key, value)
}

/** Writes a nullable int column. */
private fun ContentValues.putNullableInt(key: String, value: Int?) {
    if (value == null) putNull(key) else put(key, value)
}

/** Writes a nullable boolean flag as an integer. */
private fun ContentValues.putNullableFlag(key: String, value: Boolean?) {
    if (value == null) putNull(key) else put(key, if (value) 1 else 0)
}
