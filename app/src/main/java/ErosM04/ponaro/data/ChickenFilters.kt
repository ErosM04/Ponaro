package ErosM04.ponaro.data

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Filter on chicken sex. */
enum class SexFilter { ANY, MALE, FEMALE, UNKNOWN }

/** Tri-state filter for boolean traits. */
enum class TriFilter { ANY, YES, NO, UNKNOWN }

/** Sentinel for the "no zone" / "no breed" filter choices. */
const val FILTER_NO_ID = -1L

/** Date sentinels that keep the departure boundary aligned with the current list bounds. */
const val FILTER_FOLLOW_MIN_DAY = Long.MIN_VALUE
const val FILTER_FOLLOW_MAX_DAY = Long.MAX_VALUE

/** Set of filters applicable to the chicken list. */
data class ChickenFilters(
    val sex: SexFilter = SexFilter.ANY,
    val laysEggs: Boolean? = null,
    /** null = any zone, [FILTER_NO_ID] = chickens without a zone. */
    val zoneId: Long? = null,
    val minClutches: Int = 0,
    /** null = any breed, [FILTER_NO_ID] = chickens without a breed. */
    val breedId: Long? = null,
    /** Ancestry breed filter: matches either ancestry field. null = any. */
    val ancestry1Id: Long? = null,
    /** Additional required ancestry breed, order-independent. Ignored when [ancestry1Id] is null. */
    val ancestry2Id: Long? = null,
    val ovaiola: TriFilter = TriFilter.ANY,
    val carne: TriFilter = TriFilter.ANY,
    val ornamentale: TriFilter = TriFilter.ANY,
    val nana: TriFilter = TriFilter.ANY,
    val gigante: TriFilter = TriFilter.ANY,
    /** null = no lower bound, so it follows the minimum (0 months). */
    val ageMinMonths: Int? = null,
    /** null = no upper bound, so it follows the oldest current chicken. */
    val ageMaxMonths: Int? = null,
    val birthFrom: Long? = null,
    val birthTo: Long? = null,
    val deathFrom: Long? = null,
    val deathTo: Long? = null,
) {
    val isActive: Boolean
        get() = sex != SexFilter.ANY ||
            laysEggs != null ||
            zoneId != null ||
            minClutches > 0 ||
            breedId != null ||
            ancestry1Id != null ||
            ancestry2Id != null ||
            ovaiola != TriFilter.ANY ||
            carne != TriFilter.ANY ||
            ornamentale != TriFilter.ANY ||
            nana != TriFilter.ANY ||
            gigante != TriFilter.ANY ||
            (ageMinMonths ?: 0) > 0 ||
            ageMaxMonths != null ||
            birthFrom != null ||
            birthTo != null ||
            deathFrom != null ||
            deathTo != null
}

/** Bounds derived from the current list; used to constrain the filter controls. */
data class FilterBounds(
    val ageMaxMonths: Int = 0,
    val birthMin: Long? = null,
    val birthMax: Long? = null,
    val deathMin: Long? = null,
    val deathMax: Long? = null,
    val maxClutches: Int = 0,
)

/** Filtering result with normalized filters and current bounds. */
data class FilterResult(
    val chickens: List<Chicken>,
    /** Filters after clamping range values to the bounds of the current list. */
    val filters: ChickenFilters,
    val bounds: FilterBounds,
)

/** Whole months since birth; missing or future birth dates count as 0 months. */
fun ageInMonths(birthDay: Long?, today: LocalDate): Int {
    if (birthDay == null) return 0
    val birth = LocalDate.ofEpochDay(birthDay)
    if (birth.isAfter(today)) return 0
    return ChronoUnit.MONTHS.between(birth, today).toInt().coerceAtLeast(0)
}

/** Formats months into years and months, for example "2A 4M". */
fun monthsLabel(months: Int): String {
    val safe = months.coerceAtLeast(0)
    val years = safe / 12
    val rest = safe % 12
    return when {
        years == 0 -> "${rest}M"
        rest == 0 -> "${years}A"
        else -> "${years}A ${rest}M"
    }
}

/** Serializes the filters into a string for persistence. */
fun ChickenFilters.encode(): String = listOf(
    sex.name,
    laysEggs?.let { if (it) "1" else "0" } ?: "",
    zoneId?.toString() ?: "",
    minClutches.toString(),
    breedId?.toString() ?: "",
    ovaiola.name,
    carne.name,
    ornamentale.name,
    nana.name,
    gigante.name,
    ageMinMonths?.takeIf { it > 0 }?.toString() ?: "",
    ageMaxMonths?.toString() ?: "",
    birthFrom?.toString() ?: "",
    birthTo?.toString() ?: "",
    deathFrom?.toString() ?: "",
    deathTo?.toString() ?: "",
    ancestry1Id?.toString() ?: "",
    ancestry2Id?.toString() ?: "",
).joinToString(";")

/** Rebuilds the filters from a serialized string, using defaults. */
fun decodeChickenFilters(value: String): ChickenFilters {
    val parts = value.split(";")
    /** Returns the part at the given index or an empty string. */
    fun part(index: Int): String = parts.getOrNull(index).orEmpty()
    /** Returns the part at the given index if not empty. */
    fun text(index: Int): String? = part(index).takeIf { it.isNotEmpty() }
    /** Returns the part at the given index converted to Long, if valid. */
    fun long(index: Int): Long? = text(index)?.toLongOrNull()
    /** Converts the part at the given index to a TriFilter, falling back to ANY. */
    fun tri(index: Int): TriFilter =
        TriFilter.entries.firstOrNull { it.name == part(index) } ?: TriFilter.ANY
    val ancestry1 = long(16)
    val ancestry2 = ancestry1?.let { long(17) }
    return ChickenFilters(
        sex = SexFilter.entries.firstOrNull { it.name == part(0) } ?: SexFilter.ANY,
        laysEggs = when (part(1)) {
            "1" -> true
            "0" -> false
            else -> null
        },
        zoneId = long(2),
        minClutches = part(3).toIntOrNull()?.coerceAtLeast(0) ?: 0,
        breedId = long(4),
        ovaiola = tri(5),
        carne = tri(6),
        ornamentale = tri(7),
        nana = tri(8),
        gigante = tri(9),
        ageMinMonths = text(10)?.toIntOrNull()?.takeIf { it > 0 },
        ageMaxMonths = text(11)?.toIntOrNull()?.coerceAtLeast(0),
        birthFrom = long(12),
        birthTo = long(13),
        deathFrom = long(14),
        deathTo = long(15),
        ancestry1Id = ancestry1,
        ancestry2Id = ancestry2,
    )
}
