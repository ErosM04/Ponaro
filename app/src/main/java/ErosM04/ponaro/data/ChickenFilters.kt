package ErosM04.ponaro.data

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Filtro sul sesso delle galline. */
enum class SexFilter { ANY, MALE, FEMALE, UNKNOWN }

/** Filtro tri-stato per i tratti booleani. */
enum class TriFilter { ANY, YES, NO, UNKNOWN }

/** Sentinel for the "no zone" / "no breed" filter choices. */
const val FILTER_NO_ID = -1L

/** Date sentinels that keep the departure boundary aligned with the current list bounds. */
const val FILTER_FOLLOW_MIN_DAY = Long.MIN_VALUE
const val FILTER_FOLLOW_MAX_DAY = Long.MAX_VALUE

/** Insieme dei filtri applicabili all'elenco delle galline. */
data class ChickenFilters(
    val sex: SexFilter = SexFilter.ANY,
    val laysEggs: Boolean? = null,
    /** null = any zone, [FILTER_NO_ID] = chickens without a zone. */
    val zoneId: Long? = null,
    val minClutches: Int = 0,
    /** null = any breed, [FILTER_NO_ID] = chickens without a breed. */
    val breedId: Long? = null,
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

/** Risultato del filtraggio con filtri normalizzati e limiti correnti. */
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

/** Formatta i mesi in anni e mesi, ad esempio "2A 4M". */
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

/** Serializza i filtri in una stringa per la persistenza. */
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
).joinToString(";")

/** Ricostruisce i filtri da una stringa serializzata, con valori predefiniti. */
fun decodeChickenFilters(value: String): ChickenFilters {
    val parts = value.split(";")
    /** Restituisce la parte all'indice dato o stringa vuota. */
    fun part(index: Int): String = parts.getOrNull(index).orEmpty()
    /** Restituisce la parte all'indice dato se non vuota. */
    fun text(index: Int): String? = part(index).takeIf { it.isNotEmpty() }
    /** Restituisce la parte all'indice dato convertita in Long, se valida. */
    fun long(index: Int): Long? = text(index)?.toLongOrNull()
    /** Converte la parte all'indice dato in un TriFilter, con fallback ANY. */
    fun tri(index: Int): TriFilter =
        TriFilter.entries.firstOrNull { it.name == part(index) } ?: TriFilter.ANY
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
    )
}

/** Verifica se un tratto booleano soddisfa il filtro tri-stato. */
private fun TriFilter.matches(value: Boolean?): Boolean = when (this) {
    TriFilter.ANY -> true
    TriFilter.YES -> value == true
    TriFilter.NO -> value == false
    TriFilter.UNKNOWN -> value == null
}

/** Verifica i filtri base e i tratti di una gallina. */
private fun ChickenFilters.matchesBase(chicken: Chicken, clutchCount: Int): Boolean {
    val sexMatches = when (sex) {
        SexFilter.ANY -> true
        SexFilter.MALE -> chicken.sex == Sex.MALE
        SexFilter.FEMALE -> chicken.sex == Sex.FEMALE
        SexFilter.UNKNOWN -> chicken.sex == null
    }
    val zoneMatches = when (zoneId) {
        null -> true
        FILTER_NO_ID -> chicken.zoneId == null
        else -> chicken.zoneId == zoneId
    }
    val breedMatches = when (breedId) {
        null -> true
        FILTER_NO_ID -> chicken.breedId == null
        else -> chicken.breedId == breedId
    }
    return sexMatches &&
        (laysEggs == null || chicken.laysEggs == laysEggs) &&
        zoneMatches &&
        clutchCount >= minClutches &&
        breedMatches &&
        ovaiola.matches(chicken.ovaiola) &&
        carne.matches(chicken.carne) &&
        ornamentale.matches(chicken.ornamentale) &&
        nana.matches(chicken.nana) &&
        gigante.matches(chicken.gigante)
}

/** Verifica se l'età della gallina rientra nell'intervallo di mesi. */
private fun ChickenFilters.matchesAge(chicken: Chicken, today: LocalDate): Boolean {
    val months = ageInMonths(chicken.birthDate, today)
    return months >= (ageMinMonths ?: 0) && (ageMaxMonths == null || months <= ageMaxMonths)
}

/** Risolve i valori sentinella dei limiti data con i limiti correnti. */
private fun resolveFollowDay(value: Long?, min: Long?, max: Long?): Long? = when (value) {
    FILTER_FOLLOW_MIN_DAY -> min
    FILTER_FOLLOW_MAX_DAY -> max
    else -> value
}

/** Normalizza il limite iniziale di dipartita entro i limiti correnti. */
private fun normalizeDeathFrom(value: Long?, min: Long?, max: Long?): Long? {
    if (min == null || max == null || value == null) return null
    if (value == FILTER_FOLLOW_MIN_DAY || value == FILTER_FOLLOW_MAX_DAY) return value
    val clamped = value.coerceIn(min, max)
    return if (clamped == min) FILTER_FOLLOW_MIN_DAY else clamped
}

/** Normalizza il limite finale di dipartita entro i limiti correnti. */
private fun normalizeDeathTo(value: Long?, min: Long?, max: Long?): Long? {
    if (min == null || max == null || value == null) return null
    if (value == FILTER_FOLLOW_MIN_DAY || value == FILTER_FOLLOW_MAX_DAY) return value
    val clamped = value.coerceIn(min, max)
    return if (clamped == max) FILTER_FOLLOW_MAX_DAY else clamped
}

/** Verifica se una data rientra nell'intervallo indicato. */
private fun matchesDateRange(value: Long?, from: Long?, to: Long?): Boolean {
    if (from == null && to == null) return true
    if (value == null) return false
    return (from == null || value >= from) && (to == null || value <= to)
}

/** Verifica se la data di nascita rientra nel filtro. */
private fun ChickenFilters.matchesBirth(chicken: Chicken): Boolean =
    matchesDateRange(chicken.birthDate, birthFrom, birthTo)

/** Verifica se la data di dipartita rientra nel filtro. */
private fun ChickenFilters.matchesDeath(chicken: Chicken): Boolean =
    matchesDateRange(chicken.deathDate, deathFrom, deathTo)

/** Calcola l'età massima in mesi tra le galline compatibili con i filtri. */
private fun ageMaxFor(
    base: List<Chicken>,
    filters: ChickenFilters,
    clutchCounts: Map<Long, Int>,
    today: LocalDate,
    includeDeath: Boolean,
): Int = base.filter { chicken ->
    filters.matchesBase(chicken, clutchCounts[chicken.id] ?: 0) &&
        filters.matchesBirth(chicken) &&
        (!includeDeath || filters.matchesDeath(chicken))
}.maxOfOrNull { ageInMonths(it.birthDate, today) } ?: 0

/** Calcola i limiti minimo e massimo delle date di nascita compatibili. */
private fun birthBoundsFor(
    base: List<Chicken>,
    filters: ChickenFilters,
    clutchCounts: Map<Long, Int>,
    today: LocalDate,
    includeDeath: Boolean,
): Pair<Long?, Long?> {
    val dates = base.filter { chicken ->
        filters.matchesBase(chicken, clutchCounts[chicken.id] ?: 0) &&
            filters.matchesAge(chicken, today) &&
            (!includeDeath || filters.matchesDeath(chicken))
    }.mapNotNull { it.birthDate }
    return dates.minOrNull() to dates.maxOrNull()
}

/** Calcola i limiti minimo e massimo delle date di dipartita compatibili. */
private fun deathBoundsFor(
    base: List<Chicken>,
    filters: ChickenFilters,
    clutchCounts: Map<Long, Int>,
    today: LocalDate,
    includeDeath: Boolean,
): Pair<Long?, Long?> {
    if (!includeDeath) return null to null
    val dates = base.filter { chicken ->
        filters.matchesBase(chicken, clutchCounts[chicken.id] ?: 0) &&
            filters.matchesAge(chicken, today) &&
            filters.matchesBirth(chicken)
    }.mapNotNull { it.deathDate }
    return dates.minOrNull() to dates.maxOrNull()
}

/** Calcola il numero massimo di covate tra le galline compatibili. */
private fun maxClutchesFor(
    base: List<Chicken>,
    filters: ChickenFilters,
    clutchCounts: Map<Long, Int>,
    today: LocalDate,
    includeDeath: Boolean,
): Int = base.filter { chicken ->
    filters.copy(minClutches = 0).matchesBase(chicken, clutchCounts[chicken.id] ?: 0) &&
        filters.matchesAge(chicken, today) &&
        filters.matchesBirth(chicken) &&
        (!includeDeath || filters.matchesDeath(chicken))
}.maxOfOrNull { clutchCounts[it.id] ?: 0 } ?: 0

/**
 * Filters [base] and clamps the range filters to the bounds of the current list.
 * Each range's bounds are computed from the list filtered by all the other filters,
 * so tightening one range never hides the values needed to widen it again.
 */
fun filterChickens(
    base: List<Chicken>,
    filters: ChickenFilters,
    clutchCounts: Map<Long, Int> = emptyMap(),
    today: LocalDate = LocalDate.now(),
    includeDeath: Boolean = false,
): FilterResult {
    var current = if (includeDeath) filters else filters.copy(deathFrom = null, deathTo = null)
    var bounds = FilterBounds()

    var rounds = 0
    while (rounds < 8) {
        rounds++
        val ageMax = ageMaxFor(base, current, clutchCounts, today, includeDeath)
        val ageMin = current.ageMinMonths?.let { min ->
            val bounded = min.coerceAtLeast(0).coerceAtMost(ageMax)
            // Sitting on the current minimum (0) means "follow the minimum".
            if (bounded == 0) null else bounded
        }
        val ageMaxValue = current.ageMaxMonths?.let { max ->
            val clamped = if (max > ageMax) ageMax else max.coerceAtLeast(0)
            val bounded = if (clamped < (ageMin ?: 0)) ageMin ?: 0 else clamped
            // Sitting on the current maximum means "follow the maximum", so a later larger bound is adopted.
            if (bounded >= ageMax) null else bounded
        }

        val (birthMin, birthMax) = birthBoundsFor(base, current, clutchCounts, today, includeDeath)
        val birthFrom = if (birthMin == null || birthMax == null) {
            null
        } else {
            current.birthFrom?.coerceIn(birthMin, birthMax)
        }
        var birthTo = if (birthMin == null || birthMax == null) {
            null
        } else {
            current.birthTo?.coerceIn(birthMin, birthMax)
        }
        if (birthFrom != null && birthTo != null && birthFrom > birthTo) birthTo = birthFrom

        val (deathMin, deathMax) = deathBoundsFor(base, current, clutchCounts, today, includeDeath)
        val deathFrom = normalizeDeathFrom(current.deathFrom, deathMin, deathMax)
        var deathTo = normalizeDeathTo(current.deathTo, deathMin, deathMax)
        val resolvedFrom = resolveFollowDay(deathFrom, deathMin, deathMax)
        val resolvedTo = resolveFollowDay(deathTo, deathMin, deathMax)
        if (resolvedFrom != null && resolvedTo != null && resolvedFrom > resolvedTo) {
            deathTo = normalizeDeathTo(resolvedFrom, deathMin, deathMax)
        }

        val maxClutches = maxClutchesFor(base, current, clutchCounts, today, includeDeath)
        val minClutches = current.minClutches.coerceIn(0, maxClutches)

        val next = current.copy(
            ageMinMonths = ageMin,
            ageMaxMonths = ageMaxValue,
            birthFrom = birthFrom,
            birthTo = birthTo,
            deathFrom = deathFrom,
            deathTo = deathTo,
            minClutches = minClutches,
        )
        bounds = FilterBounds(
            ageMaxMonths = ageMax,
            birthMin = birthMin,
            birthMax = birthMax,
            deathMin = deathMin,
            deathMax = deathMax,
            maxClutches = maxClutches,
        )
        if (next == current) break
        current = next
    }

    // Recompute the displayed bounds against the final normalized filters.
    val finalAgeMax = ageMaxFor(base, current, clutchCounts, today, includeDeath)
    val finalBirth = birthBoundsFor(base, current, clutchCounts, today, includeDeath)
    val finalDeath = deathBoundsFor(base, current, clutchCounts, today, includeDeath)
    val finalClutches = maxClutchesFor(base, current, clutchCounts, today, includeDeath)
    val filtered = base.filter { chicken ->
        current.matchesBase(chicken, clutchCounts[chicken.id] ?: 0) &&
            current.matchesAge(chicken, today) &&
            current.matchesBirth(chicken) &&
            (!includeDeath || current.matchesDeath(chicken))
    }
    return FilterResult(
        chickens = filtered,
        filters = current,
        bounds = FilterBounds(
            ageMaxMonths = finalAgeMax,
            birthMin = finalBirth.first,
            birthMax = finalBirth.second,
            deathMin = finalDeath.first,
            deathMax = finalDeath.second,
            maxClutches = finalClutches,
        ),
    )
}
