package ErosM04.ponaro.data.merge

import android.database.Cursor
import androidx.sqlite.db.SupportSQLiteDatabase
import ErosM04.ponaro.data.Breed
import ErosM04.ponaro.data.Chicken
import ErosM04.ponaro.data.Clutch
import ErosM04.ponaro.data.Movement
import ErosM04.ponaro.data.MovementCategory
import ErosM04.ponaro.data.Sex
import ErosM04.ponaro.data.Zone

/** Data read from an imported backup database after migrating it to the current schema. */
internal data class ImportedData(
    val zones: List<Zone>,
    val breeds: List<Breed>,
    val clutches: List<Clutch>,
    val chickens: List<Chicken>,
    val movements: List<Movement>,
    val feedTypes: List<String>,
    val hybridTraits: List<String>,
)

/** Reads every row of the migrated import database. */
internal fun readImported(db: SupportSQLiteDatabase): ImportedData {
    val zones = mutableListOf<Zone>()
    db.query("SELECT * FROM zones ORDER BY id").use { c ->
        val id = c.getColumnIndexOrThrow("id")
        val name = c.getColumnIndexOrThrow("name")
        val colorIndex = c.getColumnIndexOrThrow("colorIndex")
        val isMain = c.getColumnIndexOrThrow("isMain")
        val pinned = c.getColumnIndexOrThrow("pinned")
        val pinOrder = c.getColumnIndexOrThrow("pinOrder")
        while (c.moveToNext()) {
            zones += Zone(
                id = c.getLong(id),
                name = c.getString(name),
                colorIndex = c.getInt(colorIndex),
                isMain = c.getInt(isMain) != 0,
                pinned = c.getInt(pinned) != 0,
                pinOrder = c.getLong(pinOrder),
            )
        }
    }
    val breeds = mutableListOf<Breed>()
    db.query("SELECT * FROM breeds ORDER BY id").use { c ->
        val id = c.getColumnIndexOrThrow("id")
        val name = c.getColumnIndexOrThrow("name")
        val photo = c.getColumnIndexOrThrow("photo")
        val photos = c.getColumnIndexOrThrow("photos")
        val ovaiola = c.getColumnIndexOrThrow("ovaiola")
        val carne = c.getColumnIndexOrThrow("carne")
        val ornamentale = c.getColumnIndexOrThrow("ornamentale")
        val nana = c.getColumnIndexOrThrow("nana")
        val gigante = c.getColumnIndexOrThrow("gigante")
        val particolarita = c.getColumnIndexOrThrow("particolarita")
        val isHybrid = c.getColumnIndexOrThrow("isHybrid")
        val ancestry1Id = c.getColumnIndexOrThrow("ancestry1Id")
        val ancestry2Id = c.getColumnIndexOrThrow("ancestry2Id")
        val isDefault = c.getColumnIndexOrThrow("isDefault")
        while (c.moveToNext()) {
            breeds += Breed(
                id = c.getLong(id),
                name = c.getString(name),
                photo = c.stringOrNull(photo),
                photos = c.photosAt(photos),
                ovaiola = c.flagOrNull(ovaiola),
                carne = c.flagOrNull(carne),
                ornamentale = c.flagOrNull(ornamentale),
                nana = c.flagOrNull(nana),
                gigante = c.flagOrNull(gigante),
                particolarita = c.stringOrNull(particolarita),
                isHybrid = c.getInt(isHybrid) != 0,
                ancestry1Id = c.longOrNull(ancestry1Id),
                ancestry2Id = c.longOrNull(ancestry2Id),
                isDefault = c.getInt(isDefault) != 0,
            )
        }
    }
    val clutches = mutableListOf<Clutch>()
    db.query("SELECT * FROM clutches ORDER BY id").use { c ->
        val id = c.getColumnIndexOrThrow("id")
        val henId = c.getColumnIndexOrThrow("henId")
        val startDay = c.getColumnIndexOrThrow("startDay")
        val endDay = c.getColumnIndexOrThrow("endDay")
        val eggs = c.getColumnIndexOrThrow("eggs")
        val chicks = c.getColumnIndexOrThrow("chicks")
        while (c.moveToNext()) {
            clutches += Clutch(
                id = c.getLong(id),
                henId = c.longOrNull(henId),
                startDay = c.getLong(startDay),
                endDay = c.longOrNull(endDay),
                eggs = c.intOrNull(eggs),
                chicks = c.intOrNull(chicks),
            )
        }
    }
    val chickens = mutableListOf<Chicken>()
    db.query("SELECT * FROM chickens ORDER BY id").use { c ->
        val id = c.getColumnIndexOrThrow("id")
        val name = c.getColumnIndexOrThrow("name")
        val sex = c.getColumnIndexOrThrow("sex")
        val birthDate = c.getColumnIndexOrThrow("birthDate")
        val addedAt = c.getColumnIndexOrThrow("addedAt")
        val laysEggs = c.getColumnIndexOrThrow("laysEggs")
        val breedId = c.getColumnIndexOrThrow("breedId")
        val zoneId = c.getColumnIndexOrThrow("zoneId")
        val photos = c.getColumnIndexOrThrow("photos")
        val ovaiola = c.getColumnIndexOrThrow("ovaiola")
        val carne = c.getColumnIndexOrThrow("carne")
        val ornamentale = c.getColumnIndexOrThrow("ornamentale")
        val nana = c.getColumnIndexOrThrow("nana")
        val gigante = c.getColumnIndexOrThrow("gigante")
        val particolarita = c.getColumnIndexOrThrow("particolarita")
        val broodyHenId = c.getColumnIndexOrThrow("broodyHenId")
        val broodyIsIncubator = c.getColumnIndexOrThrow("broodyIsIncubator")
        val originClutchId = c.getColumnIndexOrThrow("originClutchId")
        val ancestry1Id = c.getColumnIndexOrThrow("ancestry1Id")
        val ancestry2Id = c.getColumnIndexOrThrow("ancestry2Id")
        val notes = c.getColumnIndexOrThrow("notes")
        val inOven = c.getColumnIndexOrThrow("inOven")
        val deathDate = c.getColumnIndexOrThrow("deathDate")
        while (c.moveToNext()) {
            val incubator = c.getInt(broodyIsIncubator) != 0
            chickens += Chicken(
                id = c.getLong(id),
                name = c.getString(name),
                sex = c.stringOrNull(sex)?.let { runCatching { Sex.valueOf(it) }.getOrNull() },
                birthDate = c.longOrNull(birthDate),
                addedAt = c.getLong(addedAt),
                laysEggs = c.getInt(laysEggs) != 0,
                breedId = c.longOrNull(breedId),
                zoneId = c.longOrNull(zoneId),
                photos = c.photosAt(photos),
                ovaiola = c.flagOrNull(ovaiola),
                carne = c.flagOrNull(carne),
                ornamentale = c.flagOrNull(ornamentale),
                nana = c.flagOrNull(nana),
                gigante = c.flagOrNull(gigante),
                particolarita = c.stringOrNull(particolarita),
                broodyHenId = if (incubator) null else c.longOrNull(broodyHenId),
                broodyIsIncubator = incubator,
                originClutchId = c.longOrNull(originClutchId),
                ancestry1Id = c.longOrNull(ancestry1Id),
                ancestry2Id = c.longOrNull(ancestry2Id),
                notes = c.getString(notes),
                inOven = c.getInt(inOven) != 0,
                deathDate = c.longOrNull(deathDate),
            )
        }
    }
    val movements = mutableListOf<Movement>()
    db.query("SELECT * FROM movements ORDER BY id").use { c ->
        val id = c.getColumnIndexOrThrow("id")
        val category = c.getColumnIndexOrThrow("category")
        val name = c.getColumnIndexOrThrow("name")
        val quantity = c.getColumnIndexOrThrow("quantity")
        val isKg = c.getColumnIndexOrThrow("isKg")
        val amountCents = c.getColumnIndexOrThrow("amountCents")
        val date = c.getColumnIndexOrThrow("date")
        val chickenId = c.getColumnIndexOrThrow("chickenId")
        val feedType = c.getColumnIndexOrThrow("feedType")
        while (c.moveToNext()) {
            movements += Movement(
                id = c.getLong(id),
                category = MovementCategory.valueOf(c.getString(category)),
                name = c.getString(name),
                quantity = c.getDouble(quantity),
                isKg = c.getInt(isKg) != 0,
                amountCents = c.getLong(amountCents),
                date = c.getLong(date),
                chickenId = c.longOrNull(chickenId),
                feedType = c.stringOrNull(feedType),
            )
        }
    }
    val feedTypes = mutableListOf<String>()
    db.query("SELECT name FROM feed_types ORDER BY name").use { c ->
        while (c.moveToNext()) feedTypes += c.getString(0)
    }
    val hybridTraits = mutableListOf<String>()
    db.query("SELECT name FROM hybrid_traits ORDER BY name").use { c ->
        while (c.moveToNext()) hybridTraits += c.getString(0)
    }
    return ImportedData(zones, breeds, clutches, chickens, movements, feedTypes, hybridTraits)
}

/** Reads a nullable long column. */
private fun Cursor.longOrNull(index: Int): Long? = if (isNull(index)) null else getLong(index)

/** Reads a nullable int column. */
private fun Cursor.intOrNull(index: Int): Int? = if (isNull(index)) null else getInt(index)

/** Reads a nullable text column. */
private fun Cursor.stringOrNull(index: Int): String? = if (isNull(index)) null else getString(index)

/** Reads a nullable boolean flag stored as an integer. */
private fun Cursor.flagOrNull(index: Int): Boolean? = if (isNull(index)) null else getInt(index) != 0

/** Reads the newline-separated photo list column. */
private fun Cursor.photosAt(index: Int): List<String> =
    getString(index).split('\n').filter { it.isNotBlank() }
