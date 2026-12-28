package ErosM04.ponaro.ui.edit

import ErosM04.ponaro.data.Breed
import ErosM04.ponaro.data.Chicken
import ErosM04.ponaro.data.Clutch
import ErosM04.ponaro.data.Sex
import ErosM04.ponaro.data.Zone

/** Pending automatic name change offered after editing the chicken sex. */
data class NameChangeSuggestion(
    val oldSex: Sex?,
    val newSex: Sex?,
    val newName: String,
)

/** State of the chicken editor with form data, supporting lists and UI flags. */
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
    /** Automatic name change offered after the sex changed. */
    val nameChange: NameChangeSuggestion? = null,
    val saving: Boolean = false,
    val error: String? = null,
) {
    /** Whether the chicken is new and not yet saved. */
    val isNew: Boolean get() = id == 0L
}