package ErosM04.ponaro.ui.edit

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import ErosM04.ponaro.R
import ErosM04.ponaro.data.Breed
import ErosM04.ponaro.data.Chicken
import ErosM04.ponaro.data.Clutch
import ErosM04.ponaro.data.INCUBATOR_HEN_ID
import ErosM04.ponaro.data.PhotoStore
import ErosM04.ponaro.data.PonaroRepository
import ErosM04.ponaro.data.Sex
import ErosM04.ponaro.data.Zone
import ErosM04.ponaro.data.hybridTraitDisplay
import ErosM04.ponaro.util.clutchEnd
import ErosM04.ponaro.util.sexMatchedAutoName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** ViewModel managing loading, editing, photos, clutches and saving of the chicken. */
class EditChickenViewModel(
    private val repository: PonaroRepository,
    application: Application,
    private val chickenId: Long,
) : AndroidViewModel(application) {

    private val _state = MutableStateFlow(EditState(loading = chickenId != 0L))
    val state = _state.asStateFlow()
    private var originalPhotos: List<String> = emptyList()
    private var originalSex: Sex? = null
    private var pendingSex: Sex? = null
    private var breedTouched = false
    private var photoCommitted = false

    init {
        viewModelScope.launch {
            launch {
                repository.breeds().collect { list ->
                    _state.update { s ->
                        if (chickenId == 0L && !breedTouched && s.breedId == null) {
                            val hybrid = list.find { it.isHybrid }
                            s.copy(
                                breeds = list,
                                breedId = hybrid?.id,
                                ovaiola = hybrid?.ovaiola,
                                carne = hybrid?.carne,
                                ornamentale = hybrid?.ornamentale,
                                nana = hybrid?.nana,
                                gigante = hybrid?.gigante,
                                particolarita = hybrid?.particolarita.orEmpty(),
                            )
                        } else {
                            s.copy(breeds = list)
                        }
                    }
                }
            }
            launch {
                repository.zones().collect { list ->
                    _state.update { s ->
                        s.copy(
                            zones = list,
                            zoneId = s.zoneId ?: list.firstOrNull { it.isMain }?.id
                                ?: list.firstOrNull()?.id,
                        )
                    }
                }
            }
            launch {
                repository.chickens().collect { list -> _state.update { it.copy(chickens = list) } }
            }
            launch {
                repository.clutches().collect { list -> _state.update { it.copy(allClutches = list) } }
            }
            launch {
                repository.hybridTraits().collect { list ->
                    _state.update { it.copy(hybridTraitSuggestions = list.map(::hybridTraitDisplay)) }
                }
            }
            if (chickenId != 0L) {
                repository.chickenOnce(chickenId)?.let { chicken ->
                    originalPhotos = chicken.photos
                    originalSex = chicken.sex
                    val originClutch = chicken.originClutchId?.takeIf { chicken.broodyHenId == null }
                        ?.let { repository.clutchOnce(it) }
                    _state.update {
                        it.copy(
                            loading = false,
                            id = chicken.id,
                            addedAt = chicken.addedAt,
                            name = chicken.name,
                            sex = chicken.sex,
                            birthDate = chicken.birthDate,
                            deathDate = chicken.deathDate,
                            inOven = chicken.inOven,
                            laysEggs = chicken.laysEggs,
                            breedId = chicken.breedId,
                            zoneId = chicken.zoneId,
                            photos = chicken.photos,
                            ovaiola = chicken.ovaiola,
                            carne = chicken.carne,
                            ornamentale = chicken.ornamentale,
                            nana = chicken.nana,
                            gigante = chicken.gigante,
                            particolarita = chicken.particolarita.orEmpty(),
                            notes = chicken.notes,
                            broodyHenId = if (chicken.broodyHenId == null && originClutch?.henId == null && originClutch != null) {
                                INCUBATOR_HEN_ID
                            } else {
                                chicken.broodyHenId
                            },
                            originClutchId = chicken.originClutchId,
                            ancestry1Id = chicken.ancestry1Id,
                            ancestry2Id = chicken.ancestry2Id,
                        )
                    }
                }
                launch {
                    repository.clutchesOf(chickenId).collect { list ->
                        _state.update { it.copy(ownClutches = list) }
                    }
                }
            }
            _state.update { it.copy(loading = false) }
        }
    }

    /** Sets the chicken's name. */
    fun setName(value: String) = _state.update { it.copy(name = value) }

    /** Sets the sex, asking for confirmation if the female has clutches. */
    fun setSex(value: Sex?) {
        val s = _state.value
        if (s.sex == Sex.FEMALE && value != Sex.FEMALE && s.ownClutches.isNotEmpty()) {
            pendingSex = value
            _state.update { it.copy(askSexChange = true) }
            return
        }
        applySex(value)
    }

    /** Confirms the change: the clutches are cleared when saving, so cancelling the form keeps them. */
    fun confirmSexChange() {
        applySex(pendingSex)
        pendingSex = null
        _state.update { it.copy(askSexChange = false) }
    }

    /** Cancels the pending sex change. */
    fun cancelSexChange() {
        pendingSex = null
        _state.update { it.copy(askSexChange = false) }
    }

    /** Applies the sex and turns off the "Lays eggs" flag if not female. */
    private fun applySex(value: Sex?) {
        val current = _state.value
        if (value == current.sex) return
        val renamed = current.name.takeIf { it.isNotBlank() }?.let {
            sexMatchedAutoName(it, value, current.chickens.map { chicken -> chicken.name })
        }
        _state.update {
            it.copy(
                sex = value,
                laysEggs = if (value == Sex.FEMALE) it.laysEggs else false,
                nameChange = renamed?.let { newName -> NameChangeSuggestion(current.sex, value, newName) },
            )
        }
    }

    /** Applies the suggested automatic name after the sex change. */
    fun confirmNameChange() = _state.update { s ->
        s.nameChange?.let { s.copy(name = it.newName, nameChange = null) } ?: s
    }

    /** Keeps the current name and closes the rename suggestion. */
    fun dismissNameChange() = _state.update { it.copy(nameChange = null) }

    /** Sets the birth date. */
    fun setBirthDate(value: Long?) = _state.update { it.copy(birthDate = value) }

    /** Sets the death date. */
    fun setDeathDate(value: Long?) = _state.update { it.copy(deathDate = value) }

    /** Enables or disables "Lays eggs" only for females. */
    fun setLaysEggs(value: Boolean) = _state.update {
        if (it.sex != Sex.FEMALE) it else it.copy(laysEggs = value)
    }

    /** Sets the selected zone. */
    fun setZone(id: Long?) = _state.update { it.copy(zoneId = id) }

    /** Sets the breed, copying its traits and ancestry. */
    fun setBreed(id: Long?) {
        breedTouched = true
        val breed = _state.value.breeds.find { it.id == id }
        _state.update {
            it.copy(
                breedId = id,
                ovaiola = breed?.ovaiola,
                carne = breed?.carne,
                ornamentale = breed?.ornamentale,
                nana = breed?.nana,
                gigante = breed?.gigante,
                particolarita = breed?.particolarita.orEmpty(),
                ancestry1Id = when {
                    breed == null -> null
                    !breed.isHybrid -> breed.id
                    else -> it.ancestry1Id
                },
                ancestry2Id = when {
                    breed == null -> null
                    !breed.isHybrid -> null
                    else -> it.ancestry2Id
                },
            )
        }
    }

    /** Sets the first ancestry. */
    fun setAncestry1(id: Long?) = _state.update { it.copy(ancestry1Id = id) }
    /** Sets the second ancestry. */
    fun setAncestry2(id: Long?) = _state.update { it.copy(ancestry2Id = id) }

    /** Sets the "Laying hen" trait. */
    fun setOvaiola(value: Boolean?) = _state.update { it.copy(ovaiola = value) }
    /** Sets the "Meat" trait. */
    fun setCarne(value: Boolean?) = _state.update { it.copy(carne = value) }
    /** Sets the "Ornamental" trait. */
    fun setOrnamentale(value: Boolean?) = _state.update { it.copy(ornamentale = value) }
    /** Sets the bantam trait, turning off the giant trait if enabled. */
    fun setNana(value: Boolean?) = _state.update {
        it.copy(nana = value, gigante = if (value == true) false else it.gigante)
    }

    /** Sets the giant trait, turning off the bantam trait if enabled. */
    fun setGigante(value: Boolean?) = _state.update {
        it.copy(gigante = value, nana = if (value == true) false else it.nana)
    }
    /** Sets the breed peculiarity. */
    fun setParticolarita(value: String) = _state.update { it.copy(particolarita = value) }
    /** Sets the chicken's notes. */
    fun setNotes(value: String) = _state.update { it.copy(notes = value) }

    /** Returns true when [clutchHenId] is compatible with the selected [broodyId] (null = any). */
    private fun broodyMatches(broodyId: Long?, clutchHenId: Long?): Boolean = when (broodyId) {
        null -> true
        INCUBATOR_HEN_ID -> clutchHenId == null
        else -> clutchHenId == broodyId
    }

    /** Sets the broody hen (or incubator), clearing the origin clutch if it is no longer consistent. */
    fun setBroodyHen(id: Long?) = _state.update { s ->
        val stillValid = s.originClutchId != null && s.allClutches.any { clutch ->
            clutch.id == s.originClutchId && broodyMatches(id, clutch.henId)
        }
        s.copy(broodyHenId = id, originClutchId = if (stillValid) s.originClutchId else null)
    }

    /** Sets the origin clutch and updates the broody hen or incubator and birth date. */
    fun setOriginClutch(id: Long?) = _state.update { s ->
        val clutch = s.allClutches.find { it.id == id }
        if (clutch != null && clutch.henId == s.id) {
            s
        } else {
            s.copy(
                originClutchId = id,
                broodyHenId = when {
                    id == null || clutch == null -> s.broodyHenId
                    clutch.henId == null -> INCUBATOR_HEN_ID
                    else -> clutch.henId
                },
                // The chick is born when its clutch ended.
                birthDate = clutch?.let { clutchEnd(it.startDay, it.endDay) } ?: s.birthDate,
            )
        }
    }

    /** Saves a photo to disk and adds it to the chicken. */
    fun addPhoto(bitmap: Bitmap) {
        // shortcut: photos added to a new chicken stay on disk if the form is abandoned.
        viewModelScope.launch(Dispatchers.IO) {
            val path = PhotoStore.saveBitmap(
                getApplication(),
                bitmap,
                withThumbnail = repository.fastModeEnabled(),
            )
            if (path != null) {
                var discarded = emptyList<String>()
                _state.update { current ->
                    if (current.inOven) {
                        discarded = current.photos.filter { it !in originalPhotos }
                        current.copy(photos = listOf(path))
                    } else {
                        current.copy(photos = (current.photos + path).take(3))
                    }
                }
                discarded.forEach { PhotoStore.delete(getApplication(), it) }
            }
        }
    }

    /** Removes a photo and deletes it from disk if it was not already saved. */
    fun removePhoto(path: String) {
        _state.update { it.copy(photos = it.photos - path) }
        if (path !in originalPhotos) PhotoStore.delete(getApplication(), path)
    }

    /** Moves a photo by [offset] positions in the list. */
    fun movePhoto(index: Int, offset: Int) {
        _state.update { s ->
            s.copy(photos = s.photos.withItemMoved(index, index + offset))
        }
    }

    /** Saves a new clutch, either for the current chicken or for the incubator. */
    fun addClutch(clutch: Clutch) {
        if (_state.value.id == 0L) return
        viewModelScope.launch { repository.saveClutch(clutch) }
    }

    /** Deletes a clutch. */
    fun deleteClutch(clutch: Clutch) {
        viewModelScope.launch { repository.deleteClutch(clutch) }
    }

    /** Validates and saves the chicken, cleaning up removed photos and handling the sex change. */
    fun save(onSaved: () -> Unit) {
        val s = _state.value
        if (s.saving) return
        _state.update { it.copy(saving = true, error = null) }
        val breed = s.breeds.find { it.id == s.breedId }
        val ancestry1 = if (breed != null && !breed.isHybrid) breed.id else s.ancestry1Id
        val ancestry2 = if (breed != null && !breed.isHybrid) null else s.ancestry2Id?.takeIf { it != ancestry1 }
        viewModelScope.launch {
            try {
                val chicken = Chicken(
                    id = s.id,
                    name = s.name.trim(),
                    sex = s.sex,
                    birthDate = s.birthDate,
                    deathDate = s.deathDate,
                    inOven = s.inOven,
                    addedAt = s.addedAt,
                    laysEggs = if (s.sex == Sex.FEMALE) s.laysEggs else false,
                    breedId = s.breedId,
                    zoneId = s.zoneId,
                    photos = s.photos,
                    ovaiola = s.ovaiola,
                    carne = s.carne,
                    ornamentale = s.ornamentale,
                    nana = s.nana,
                    gigante = s.gigante,
                    particolarita = s.particolarita.trim().takeIf { it.isNotBlank() },
                    broodyHenId = s.broodyHenId?.takeIf { it != INCUBATOR_HEN_ID },
                    originClutchId = s.originClutchId,
                    ancestry1Id = ancestry1,
                    ancestry2Id = ancestry2,
                    notes = s.notes.trim(),
                )
                // A female turned male/unknown: her clutches and the references to them go away.
                if (s.id != 0L && originalSex == Sex.FEMALE && s.sex != Sex.FEMALE) {
                    repository.saveChickenClearingClutches(chicken)
                } else {
                    repository.saveChicken(chicken)
                }
                photoCommitted = true
                (originalPhotos - s.photos.toSet()).forEach { PhotoStore.delete(getApplication(), it) }
                withContext(Dispatchers.Main) { onSaved() }
            } catch (e: Exception) {
                _state.update { it.copy(saving = false, error = e.message ?: getApplication<Application>().getString(R.string.edit_save_failed)) }
            }
        }
    }

    /** Deletes temporary photos if the form is abandoned without saving. */
    override fun onCleared() {
        // Photos are written to disk before saving, so drop the staged ones if the form is abandoned.
        if (!photoCommitted) {
            (_state.value.photos - originalPhotos.toSet()).forEach { PhotoStore.delete(getApplication(), it) }
        }
        super.onCleared()
    }

    /** Deletes the chicken and its photos from the database and disk. */
    fun delete(onDeleted: () -> Unit) {
        val s = _state.value
        if (s.id == 0L) return
        viewModelScope.launch {
            val paths = repository.deleteChicken(s.id)
            paths.forEach { PhotoStore.delete(getApplication(), it) }
            withContext(Dispatchers.Main) { onDeleted() }
        }
    }
}

/** Returns a copy with the item at [from] moved to [to]; unchanged if either index is invalid. */
internal fun <T> List<T>.withItemMoved(from: Int, to: Int): List<T> =
    if (from !in indices || to !in indices) this
    else toMutableList().apply { add(to, removeAt(from)) }