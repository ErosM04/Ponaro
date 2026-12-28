package ErosM04.ponaro.data

import androidx.room.withTransaction
import ErosM04.ponaro.util.clutchBirthDayChanged
import ErosM04.ponaro.util.clutchEnd
import ErosM04.ponaro.util.generateChickenName

/** Central repository for data access and modifications. */
class PonaroRepository(private val db: PonaroDatabase) {
    private val dao = db.dao()

    /** Observes all chickens. */
    fun chickens() = dao.chickens()
    /** Observes all breeds. */
    fun breeds() = dao.breeds()
    /** Observes all zones. */
    fun zones() = dao.zones()
    /** Observes all clutches. */
    fun clutches() = dao.clutches()
    /** Observes a chicken by identifier. */
    fun chicken(id: Long) = dao.chicken(id)
    /** Observes the clutches of a hen. */
    fun clutchesOf(henId: Long) = dao.clutchesOf(henId)
    /** Observes all movements. */
    fun movements() = dao.movements()
    /** Observes feed types already used. */
    fun feedTypes() = dao.feedTypes()
    /** Observes particularities already used for hybrid chickens. */
    fun hybridTraits() = dao.hybridTraits()

    /** Returns a movement by identifier. */
    suspend fun movementOnce(id: Long) = dao.movementOnce(id)

    /** Saves a new or existing movement, remembers the feed type used, and removes those no longer referenced. */
    suspend fun saveMovement(movement: Movement): Long = db.withTransaction {
        val feedType = if (movement.category == MovementCategory.FEED) {
            normalizeFeedType(movement.feedType.orEmpty()).takeIf { it.isNotEmpty() }
        } else {
            null
        }
        val value = movement.copy(feedType = feedType)
        if (feedType != null) {
            dao.insertFeedType(FeedType(feedType))
        }
        val id = if (value.id == 0L) dao.insertMovement(value) else {
            dao.updateMovement(value)
            value.id
        }
        dao.deleteUnusedFeedTypes()
        id
    }

    /** Deletes a movement and feed types left without movements. */
    suspend fun deleteMovement(movement: Movement) = db.withTransaction {
        dao.deleteMovement(movement)
        dao.deleteUnusedFeedTypes()
    }

    /** Observes global settings. */
    fun settings() = dao.settings()
    /** Returns whether fast mode is enabled. */
    suspend fun fastModeEnabled(): Boolean = dao.settingsOnce()?.fastMode == true
    /** Enables or disables fast mode. */
    suspend fun setFastMode(enabled: Boolean) {
        val current = dao.settingsOnce()
        if (current == null) dao.insertSettings(AppSettings(fastMode = enabled))
        else if (current.fastMode != enabled) dao.updateSettings(current.copy(fastMode = enabled))
    }
    /** Returns a chicken by identifier. */
    suspend fun chickenOnce(id: Long) = dao.chickenOnce(id)
    /** Returns a clutch by identifier. */
    suspend fun clutchOnce(id: Long) = dao.clutchOnce(id)
    /** Returns the clutches of a hen. */
    suspend fun clutchesOfOnce(henId: Long) = dao.clutchesOfOnce(henId)

    /** File names referenced by chickens and breeds, including the legacy breed photo. */
    suspend fun referencedPhotoNames(): Set<String> = buildSet {
        dao.allChickensOnce().forEach { addAll(it.photos) }
        dao.allBreedsOnce().forEach { breed ->
            addAll(breed.photos)
            breed.photo?.let(::add)
        }
    }

    /** Saves a chicken applying default name, egg laying, zone and hybrid particularities. */
    suspend fun saveChicken(chicken: Chicken): Long = db.withTransaction {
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
        val hybrid = value.breedId?.let { dao.breedOnce(it) }?.isHybrid == true
        val trait = if (hybrid) normalizeHybridTrait(value.particolarita.orEmpty()).takeIf { it.isNotEmpty() } else null
        if (trait != null) dao.insertHybridTrait(HybridTrait(trait))
        val originClutchId = value.originClutchId
        if (originClutchId != null) {
            val clutch = dao.clutchOnce(originClutchId)
            if (clutch != null) {
                val otherChicks = dao.countChicksOfClutch(originClutchId, value.id)
                val newChicks = clutchChicksAfterAdding(clutch, otherChicks)
                if (newChicks != null) dao.updateClutch(clutch.copy(chicks = newChicks))
            }
        }
        val id = if (value.id == 0L) {
            dao.insertChicken(value)
        } else {
            dao.updateChicken(value)
            value.id
        }
        deleteUnusedHybridTraits()
        id
    }

    /** Deletes hybrid particularities not referenced by any hybrid chicken. */
    private suspend fun deleteUnusedHybridTraits() {
        val referenced = dao.hybridChickenParticolarita()
            .map(::normalizeHybridTrait)
            .filter { it.isNotEmpty() }
            .toSet()
        dao.allHybridTraitsOnce().filter { it !in referenced }.forEach { dao.deleteHybridTrait(it) }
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
     * Marks a chicken as eaten/sold, keeping the first [keepCount] photos (default 1, the main photo).
     * Returns the extra photo file names the caller must delete.
     */
    suspend fun sendToOven(chicken: Chicken, day: Long, keepCount: Int = 1): List<String> {
        val kept = ovenKeptPhotos(chicken.photos, keepCount)
        val extra = chicken.photos.drop(kept.size)
        dao.updateChicken(chicken.copy(inOven = true, deathDate = day, photos = kept))
        return extra
    }

    /** Brings a chicken back from Forno to the active list, deleting the associated movement. */
    suspend fun resurrect(chicken: Chicken) = db.withTransaction {
        dao.deleteMovementByChicken(chicken.id)
        dao.updateChicken(chicken.copy(inOven = false, deathDate = null))
    }

    /** Returns the photo file names of the deleted chicken so the caller can clean up files. */
    suspend fun deleteChicken(id: Long): List<String> = db.withTransaction {
        val chicken = dao.chickenOnce(id) ?: return@withTransaction emptyList()
        dao.clutchesOfOnce(id).forEach { dao.clearOriginClutch(it.id) }
        dao.deleteClutchesOf(id)
        dao.clearBroodyHen(id)
        dao.deleteChicken(id)
        deleteUnusedHybridTraits()
        chicken.photos
    }

    /** Saves a clutch fixing an invalid date range and moving its chicks' birth and departure dates when needed. */
    suspend fun saveClutch(clutch: Clutch): Long {
        val fixed = if (clutch.endDay != null && clutch.endDay < clutch.startDay) {
            clutch.copy(endDay = clutch.startDay)
        } else {
            clutch
        }
        if (fixed.id == 0L) return dao.insertClutch(fixed)
        return db.withTransaction {
            val previous = dao.clutchOnce(fixed.id)
            dao.updateClutch(fixed)
            if (previous != null && clutchBirthDayChanged(previous, fixed)) {
                val birthDay = clutchEnd(fixed.startDay, fixed.endDay)
                dao.updateClutchChicksBirthDate(fixed.id, birthDay)
                dao.updateClutchChicksDeparture(fixed.id, birthDay)
            }
            fixed.id
        }
    }

    /** Removes every clutch of [henId] and the references other chickens keep to her and to them. */
    suspend fun clearClutchesOf(henId: Long) = db.withTransaction {
        dao.clearOriginClutchesOf(henId)
        dao.clearBroodyHen(henId)
        dao.deleteClutchesOf(henId)
    }

    /** Deletes a clutch and clears references to it. */
    suspend fun deleteClutch(clutch: Clutch) = db.withTransaction {
        dao.clearOriginClutch(clutch.id)
        dao.deleteClutch(clutch)
    }

    /** Saves a breed propagating trait updates to chickens. */
    suspend fun saveBreed(breed: Breed): Long {
        val value = if (breed.isHybrid) breed.copy(
            ovaiola = null, carne = null, ornamentale = null, nana = null, gigante = null,
            particolarita = null,
        ) else breed
        if (value.id == 0L) return dao.insertBreed(value)
        return db.withTransaction {
            val previous = dao.breedOnce(value.id)
            val saved = if (previous?.isDefault == true) value.copy(name = previous.name) else value
            dao.updateBreed(saved)
            // Push the new traits only to chickens that still have the old breed values;
            // per-chicken customizations are left untouched.
            if (previous != null && !saved.isDefault && !saved.isHybrid) {
                dao.chickensOfBreed(saved.id).forEach { chicken ->
                    val updated = chicken.copy(
                        ovaiola = inherited(chicken.ovaiola, previous.ovaiola, saved.ovaiola),
                        carne = inherited(chicken.carne, previous.carne, saved.carne),
                        ornamentale = inherited(chicken.ornamentale, previous.ornamentale, saved.ornamentale),
                        nana = inherited(chicken.nana, previous.nana, saved.nana),
                        gigante = inherited(chicken.gigante, previous.gigante, saved.gigante),
                        particolarita = inherited(
                            chicken.particolarita, previous.particolarita, saved.particolarita,
                        ),
                    )
                    if (updated != chicken) dao.updateChicken(updated)
                }
            }
            saved.id
        }
    }

    /** Keeps a chicken's own value when it differs from the previous breed value. */
    private fun <T> inherited(current: T, previous: T, next: T): T =
        if (current == previous) next else current

    /** Deletes a breed clearing references from chickens and breeds. */
    suspend fun deleteBreed(breed: Breed) = db.withTransaction {
        dao.clearBreed(breed.id)
        dao.clearAncestry1(breed.id)
        dao.clearAncestry2(breed.id)
        dao.deleteBreed(breed)
        deleteUnusedHybridTraits()
    }

    /** Saves a new or existing zone. */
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
