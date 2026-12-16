package ErosM04.ponaro.data

import androidx.room.withTransaction
import ErosM04.ponaro.util.generateChickenName

class PonaroRepository(private val db: PonaroDatabase) {
    private val dao = db.dao()

    fun chickens() = dao.chickens()
    fun breeds() = dao.breeds()
    fun zones() = dao.zones()
    fun clutches() = dao.clutches()
    fun chicken(id: Long) = dao.chicken(id)
    fun clutchesOf(henId: Long) = dao.clutchesOf(henId)
    fun settings() = dao.settings()
    suspend fun fastModeEnabled(): Boolean = dao.settingsOnce()?.fastMode == true
    suspend fun setFastMode(enabled: Boolean) {
        val current = dao.settingsOnce()
        if (current == null) dao.insertSettings(AppSettings(fastMode = enabled))
        else if (current.fastMode != enabled) dao.updateSettings(current.copy(fastMode = enabled))
    }
    suspend fun chickenOnce(id: Long) = dao.chickenOnce(id)
    suspend fun clutchesOfOnce(henId: Long) = dao.clutchesOfOnce(henId)

    /** File names referenced by chickens and breeds, including the legacy breed photo. */
    suspend fun referencedPhotoNames(): Set<String> = buildSet {
        dao.allChickensOnce().forEach { addAll(it.photos) }
        dao.allBreedsOnce().forEach { breed ->
            addAll(breed.photos)
            breed.photo?.let(::add)
        }
    }

    suspend fun saveChicken(chicken: Chicken): Long {
        var value = chicken
        if (value.name.isBlank()) {
            value = value.copy(name = generateChickenName(value.sex, dao.allNames()))
        }
        if (value.sex != Sex.FEMALE) {
            value = value.copy(laysEggs = false)
        }
        if (value.zoneId == null) {
            value = value.copy(zoneId = dao.mainZoneId() ?: dao.firstZoneId())
        }
        return if (value.id == 0L) {
            dao.insertChicken(value)
        } else {
            dao.updateChicken(value)
            value.id
        }
    }

    /**
     * Saves the chicken and removes its clutches in one transaction: a female turned male/unknown
     * must not lose the clutches if the save fails.
     */
    suspend fun saveChickenClearingClutches(chicken: Chicken): Long = db.withTransaction {
        clearClutchesOf(chicken.id)
        saveChicken(chicken)
    }

    /**
     * Marks a chicken as eaten/sold, keeping only its main photo.
     * Returns the extra photo file names the caller must delete.
     */
    suspend fun sendToOven(chicken: Chicken, day: Long): List<String> {
        val extra = chicken.photos.drop(1)
        dao.updateChicken(chicken.copy(inOven = true, deathDate = day, photos = chicken.photos.take(1)))
        return extra
    }

    suspend fun resurrect(chicken: Chicken) =
        dao.updateChicken(chicken.copy(inOven = false, deathDate = null))

    /** Returns the photo file names of the deleted chicken so the caller can clean up files. */
    suspend fun deleteChicken(id: Long): List<String> = db.withTransaction {
        val chicken = dao.chickenOnce(id) ?: return@withTransaction emptyList()
        dao.clutchesOfOnce(id).forEach { dao.clearOriginClutch(it.id) }
        dao.deleteClutchesOf(id)
        dao.clearBroodyHen(id)
        dao.deleteChicken(id)
        chicken.photos
    }

    suspend fun saveClutch(clutch: Clutch): Long {
        val fixed = if (clutch.endDay != null && clutch.endDay < clutch.startDay) {
            clutch.copy(endDay = clutch.startDay)
        } else {
            clutch
        }
        return if (fixed.id == 0L) dao.insertClutch(fixed) else {
            dao.updateClutch(fixed)
            fixed.id
        }
    }

    /** Removes every clutch of [henId] and the references other chickens keep to her and to them. */
    suspend fun clearClutchesOf(henId: Long) = db.withTransaction {
        dao.clearOriginClutchesOf(henId)
        dao.clearBroodyHen(henId)
        dao.deleteClutchesOf(henId)
    }

    suspend fun deleteClutch(clutch: Clutch) = db.withTransaction {
        dao.clearOriginClutch(clutch.id)
        dao.deleteClutch(clutch)
    }

    suspend fun saveBreed(breed: Breed): Long {
        val value = if (breed.isHybrid) breed.copy(
            ovaiola = null, carne = null, ornamentale = null, nana = null, gigante = null,
            particolarita = null,
        ) else breed
        if (value.id == 0L) return dao.insertBreed(value)
        return db.withTransaction {
            val previous = dao.breedOnce(value.id)
            dao.updateBreed(value)
            // Push the new traits only to chickens that still have the old breed values;
            // per-chicken customizations are left untouched.
            if (previous != null && !value.isDefault && !value.isHybrid) {
                dao.chickensOfBreed(value.id).forEach { chicken ->
                    val updated = chicken.copy(
                        ovaiola = inherited(chicken.ovaiola, previous.ovaiola, value.ovaiola),
                        carne = inherited(chicken.carne, previous.carne, value.carne),
                        ornamentale = inherited(chicken.ornamentale, previous.ornamentale, value.ornamentale),
                        nana = inherited(chicken.nana, previous.nana, value.nana),
                        gigante = inherited(chicken.gigante, previous.gigante, value.gigante),
                        particolarita = inherited(
                            chicken.particolarita, previous.particolarita, value.particolarita,
                        ),
                    )
                    if (updated != chicken) dao.updateChicken(updated)
                }
            }
            value.id
        }
    }

    /** Keeps a chicken's own value when it differs from the previous breed value. */
    private fun <T> inherited(current: T, previous: T, next: T): T =
        if (current == previous) next else current

    suspend fun deleteBreed(breed: Breed) = db.withTransaction {
        dao.clearBreed(breed.id)
        dao.clearAncestry1(breed.id)
        dao.clearAncestry2(breed.id)
        dao.deleteBreed(breed)
    }

    suspend fun saveZone(zone: Zone): Long =
        if (zone.id == 0L) dao.insertZone(zone) else {
            dao.updateZone(zone)
            zone.id
        }

    /** Pinned zones move to the bottom of the pinned list when pinned again. */
    suspend fun toggleZonePin(zone: Zone) = dao.updateZone(
        if (zone.pinned) {
            zone.copy(pinned = false, pinOrder = 0)
        } else {
            zone.copy(pinned = true, pinOrder = System.currentTimeMillis())
        },
    )

    /** The main zone can't be deleted. Chickens of a removed zone move to the main zone. */
    suspend fun deleteZone(zone: Zone): Boolean {
        if (zone.isMain) return false
        db.withTransaction {
            val target = dao.mainZoneId()?.takeIf { it != zone.id } ?: dao.firstOtherZone(zone.id)
            if (target != null) dao.reassignZone(zone.id, target)
            dao.deleteZone(zone)
        }
        return true
    }
}
