package ErosM04.ponaro.ui.edit

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import ErosM04.ponaro.R
import ErosM04.ponaro.data.Breed
import ErosM04.ponaro.data.Chicken
import ErosM04.ponaro.data.Clutch
import ErosM04.ponaro.data.PhotoStore
import ErosM04.ponaro.data.PonaroRepository
import ErosM04.ponaro.data.Sex
import ErosM04.ponaro.data.Zone
import ErosM04.ponaro.data.hybridTraitDisplay
import ErosM04.ponaro.util.clutchEnd
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Stato dell'editor della gallina con dati del form, liste di supporto e flag di UI. */
data class EditState(
    val loading: Boolean = true,
    val id: Long = 0,
    val addedAt: Long = System.currentTimeMillis(),
    val name: String = "",
    val sex: Sex? = null,
    val birthDate: Long? = null,
    val deathDate: Long? = null,
    val inOven: Boolean = false,
    val laysEggs: Boolean = false,
    val breedId: Long? = null,
    val zoneId: Long? = null,
    val photos: List<String> = emptyList(),
    val ovaiola: Boolean? = null,
    val carne: Boolean? = null,
    val ornamentale: Boolean? = null,
    val nana: Boolean? = null,
    val gigante: Boolean? = null,
    val particolarita: String = "",
    val hybridTraitSuggestions: List<String> = emptyList(),
    val notes: String = "",
    val broodyHenId: Long? = null,
    val originClutchId: Long? = null,
    val ancestry1Id: Long? = null,
    val ancestry2Id: Long? = null,
    val breeds: List<Breed> = emptyList(),
    val zones: List<Zone> = emptyList(),
    val chickens: List<Chicken> = emptyList(),
    val ownClutches: List<Clutch> = emptyList(),
    val allClutches: List<Clutch> = emptyList(),
    /** A female with clutches asked to become male or unknown: wait for the confirmation. */
    val askSexChange: Boolean = false,
    val saving: Boolean = false,
    val error: String? = null,
) {
    /** Indica se la gallina è nuova e non ancora salvata. */
    val isNew: Boolean get() = id == 0L
}

/** ViewModel che gestisce caricamento, modifica, foto, covate e salvataggio della gallina. */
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
                            broodyHenId = chicken.broodyHenId,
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

    /** Imposta il nome della gallina. */
    fun setName(value: String) = _state.update { it.copy(name = value) }

    /** Imposta il sesso, chiedendo conferma se la femmina ha covate. */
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

    /** Annulla il cambio di sesso in attesa. */
    fun cancelSexChange() {
        pendingSex = null
        _state.update { it.copy(askSexChange = false) }
    }

    /** Applica il sesso e disattiva "Fa uova" se non è femmina. */
    private fun applySex(value: Sex?) = _state.update {
        it.copy(sex = value, laysEggs = if (value == Sex.FEMALE) it.laysEggs else false)
    }

    /** Imposta la data di nascita. */
    fun setBirthDate(value: Long?) = _state.update { it.copy(birthDate = value) }

    /** Imposta la data di dipartita. */
    fun setDeathDate(value: Long?) = _state.update { it.copy(deathDate = value) }

    /** Attiva o disattiva "Fa uova" solo per le femmine. */
    fun setLaysEggs(value: Boolean) = _state.update {
        if (it.sex != Sex.FEMALE) it else it.copy(laysEggs = value)
    }

    /** Imposta la zona selezionata. */
    fun setZone(id: Long?) = _state.update { it.copy(zoneId = id) }

    /** Imposta la razza copiandone caratteristiche e ascendenze. */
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

    /** Imposta la prima ascendenza. */
    fun setAncestry1(id: Long?) = _state.update { it.copy(ancestry1Id = id) }
    /** Imposta la seconda ascendenza. */
    fun setAncestry2(id: Long?) = _state.update { it.copy(ancestry2Id = id) }

    /** Imposta la caratteristica "Ovaiola". */
    fun setOvaiola(value: Boolean?) = _state.update { it.copy(ovaiola = value) }
    /** Imposta la caratteristica "Da carne". */
    fun setCarne(value: Boolean?) = _state.update { it.copy(carne = value) }
    /** Imposta la caratteristica "Ornamentale". */
    fun setOrnamentale(value: Boolean?) = _state.update { it.copy(ornamentale = value) }
    /** Imposta "Nana" disattivando "Gigante" se attivata. */
    fun setNana(value: Boolean?) = _state.update {
        it.copy(nana = value, gigante = if (value == true) false else it.gigante)
    }

    /** Imposta "Gigante" disattivando "Nana" se attivata. */
    fun setGigante(value: Boolean?) = _state.update {
        it.copy(gigante = value, nana = if (value == true) false else it.nana)
    }
    /** Imposta la particolarità della razza. */
    fun setParticolarita(value: String) = _state.update { it.copy(particolarita = value) }
    /** Imposta le note della gallina. */
    fun setNotes(value: String) = _state.update { it.copy(notes = value) }

    /** Imposta la gallina covatrice invalidando la covata di origine se non più coerente. */
    fun setBroodyHen(id: Long?) = _state.update { s ->
        val stillValid = s.originClutchId != null && s.allClutches.any { it.id == s.originClutchId && (id == null || it.henId == id) }
        s.copy(broodyHenId = id, originClutchId = if (stillValid) s.originClutchId else null)
    }

    /** Imposta la covata di origine e aggiorna covatrice e data di nascita. */
    fun setOriginClutch(id: Long?) = _state.update { s ->
        val clutch = s.allClutches.find { it.id == id }
        if (clutch != null && clutch.henId == s.id) {
            s
        } else {
            s.copy(
                originClutchId = id,
                broodyHenId = if (id == null) s.broodyHenId else clutch?.henId ?: s.broodyHenId,
                // The chick is born when its clutch ended.
                birthDate = clutch?.let { clutchEnd(it.startDay, it.endDay) } ?: s.birthDate,
            )
        }
    }

    /** Salva una foto su disco e la aggiunge alla gallina. */
    fun addPhoto(bitmap: Bitmap) {
        // shortcut: photos added to a new chicken stay on disk if the form is abandoned.
        viewModelScope.launch(Dispatchers.IO) {
            val path = PhotoStore.saveBitmap(
                getApplication(),
                bitmap,
                withThumbnail = repository.fastModeEnabled(),
            )
            if (path != null) {
                _state.update { it.copy(photos = (it.photos + path).take(3)) }
            }
        }
    }

    /** Rimuove una foto e la elimina dal disco se non era già salvata. */
    fun removePhoto(path: String) {
        _state.update { it.copy(photos = it.photos - path) }
        if (path !in originalPhotos) PhotoStore.delete(getApplication(), path)
    }

    /** Sposta una foto di [offset] posizioni nella lista. */
    fun movePhoto(index: Int, offset: Int) {
        _state.update { s ->
            s.copy(photos = s.photos.withItemMoved(index, index + offset))
        }
    }

    /** Salva una nuova covata per la gallina corrente. */
    fun addClutch(start: Long, end: Long?, eggs: Int?, chicks: Int?) {
        val id = _state.value.id
        if (id == 0L) return
        viewModelScope.launch {
            repository.saveClutch(
                Clutch(henId = id, startDay = start, endDay = end, eggs = eggs, chicks = chicks),
            )
        }
    }

    /** Elimina una covata. */
    fun deleteClutch(clutch: Clutch) {
        viewModelScope.launch { repository.deleteClutch(clutch) }
    }

    /** Valida e salva la gallina, pulendo le foto rimosse e gestendo il cambio di sesso. */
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
                    broodyHenId = s.broodyHenId,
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

    /** Elimina le foto temporanee se il form viene abbandonato senza salvare. */
    override fun onCleared() {
        // Photos are written to disk before saving, so drop the staged ones if the form is abandoned.
        if (!photoCommitted) {
            (_state.value.photos - originalPhotos.toSet()).forEach { PhotoStore.delete(getApplication(), it) }
        }
        super.onCleared()
    }

    /** Elimina la gallina e le sue foto dal database e dal disco. */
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
