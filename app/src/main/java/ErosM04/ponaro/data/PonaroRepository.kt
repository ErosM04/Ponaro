package ErosM04.ponaro.data

import androidx.room.withTransaction
import ErosM04.ponaro.util.generateChickenName

/** Repository centrale per l'accesso e le modifiche ai dati. */
class PonaroRepository(private val db: PonaroDatabase) {
    private val dao = db.dao()

    /** Osserva tutte le galline. */
    fun chickens() = dao.chickens()
    /** Osserva tutte le razze. */
    fun breeds() = dao.breeds()
    /** Osserva tutte le zone. */
    fun zones() = dao.zones()
    /** Osserva tutte le covate. */
    fun clutches() = dao.clutches()
    /** Osserva una gallina per identificativo. */
    fun chicken(id: Long) = dao.chicken(id)
    /** Osserva le covate di una gallina. */
    fun clutchesOf(henId: Long) = dao.clutchesOf(henId)
    /** Osserva tutti i movimenti. */
    fun movements() = dao.movements()
    /** Osserva i tipi di mangime gia usati. */
    fun feedTypes() = dao.feedTypes()
    /** Osserva le particolarita gia usate per le galline ibride. */
    fun hybridTraits() = dao.hybridTraits()

    /** Restituisce un movimento per identificativo. */
    suspend fun movementOnce(id: Long) = dao.movementOnce(id)

    /** Salva un movimento nuovo o esistente, ricorda il tipo di mangime usato e rimuove quelli non piu referenziati. */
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

    /** Elimina un movimento e i tipi di mangime rimasti senza movimenti. */
    suspend fun deleteMovement(movement: Movement) = db.withTransaction {
        dao.deleteMovement(movement)
        dao.deleteUnusedFeedTypes()
    }

    /** Osserva le impostazioni globali. */
    fun settings() = dao.settings()
    /** Indica se la modalità veloce è attiva. */
    suspend fun fastModeEnabled(): Boolean = dao.settingsOnce()?.fastMode == true
    /** Attiva o disattiva la modalità veloce. */
    suspend fun setFastMode(enabled: Boolean) {
        val current = dao.settingsOnce()
        if (current == null) dao.insertSettings(AppSettings(fastMode = enabled))
        else if (current.fastMode != enabled) dao.updateSettings(current.copy(fastMode = enabled))
    }
    /** Restituisce una gallina per identificativo. */
    suspend fun chickenOnce(id: Long) = dao.chickenOnce(id)
    /** Restituisce le covate di una gallina. */
    suspend fun clutchesOfOnce(henId: Long) = dao.clutchesOfOnce(henId)

    /** File names referenced by chickens and breeds, including the legacy breed photo. */
    suspend fun referencedPhotoNames(): Set<String> = buildSet {
        dao.allChickensOnce().forEach { addAll(it.photos) }
        dao.allBreedsOnce().forEach { breed ->
            addAll(breed.photos)
            breed.photo?.let(::add)
        }
    }

    /** Salva una gallina applicando nome, uova, zona e particolarita ibride predefinite. */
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
        val id = if (value.id == 0L) {
            dao.insertChicken(value)
        } else {
            dao.updateChicken(value)
            value.id
        }
        deleteUnusedHybridTraits()
        id
    }

    /** Elimina le particolarita ibride non referenziate da nessuna gallina ibrida. */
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
     * Marks a chicken as eaten/sold, keeping only its main photo.
     * Returns the extra photo file names the caller must delete.
     */
    suspend fun sendToOven(chicken: Chicken, day: Long): List<String> {
        val extra = chicken.photos.drop(1)
        dao.updateChicken(chicken.copy(inOven = true, deathDate = day, photos = chicken.photos.take(1)))
        return extra
    }

    /** Riporta una gallina dal Forno all'elenco attivo eliminando il movimento associato. */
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

    /** Salva una covata correggendo un intervallo di date non valido. */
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

    /** Elimina una covata e azzera i riferimenti alla stessa. */
    suspend fun deleteClutch(clutch: Clutch) = db.withTransaction {
        dao.clearOriginClutch(clutch.id)
        dao.deleteClutch(clutch)
    }

    /** Salva una razza propagando gli aggiornamenti dei tratti alle galline. */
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

    /** Elimina una razza azzerando i riferimenti da galline e razze. */
    suspend fun deleteBreed(breed: Breed) = db.withTransaction {
        dao.clearBreed(breed.id)
        dao.clearAncestry1(breed.id)
        dao.clearAncestry2(breed.id)
        dao.deleteBreed(breed)
        deleteUnusedHybridTraits()
    }

    /** Salva una zona nuova o esistente. */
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
