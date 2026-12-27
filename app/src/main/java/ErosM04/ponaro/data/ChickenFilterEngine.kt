package ErosM04.ponaro.data

import java.time.LocalDate

/** Checks whether a boolean trait satisfies the tri-state filter. */
private fun TriFilter.matches(value: Boolean?): Boolean = when (this) {
    TriFilter.ANY -> true
    TriFilter.YES -> value == true
    TriFilter.NO -> value == false
    TriFilter.UNKNOWN -> value == null
}

/** Checks that the chicken has the selected ancestries regardless of their order. */
private fun ChickenFilters.matchesAncestry(chicken: Chicken, breeds: Map<Long, Breed>): Boolean {
    val first = ancestry1Id ?: return true
    // For normal breeds the first ancestry is the breed itself; hybrids use their explicit ancestries.
    val hybrid = chicken.breedId?.let { breeds[it] }?.isHybrid == true
    val primary = if (hybrid) chicken.ancestry1Id else chicken.breedId ?: chicken.ancestry1Id
    val ancestries = setOfNotNull(primary, chicken.ancestry2Id)
    return first in ancestries && (ancestry2Id == null || ancestry2Id in ancestries)
}

/** Checks the base filters and traits of a chicken. */
private fun ChickenFilters.matchesBase(
    chicken: Chicken,
    clutchCount: Int,
    breeds: Map<Long, Breed>,
): Boolean {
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
        matchesAncestry(chicken, breeds) &&
        ovaiola.matches(chicken.ovaiola) &&
        carne.matches(chicken.carne) &&
        ornamentale.matches(chicken.ornamentale) &&
        nana.matches(chicken.nana) &&
        gigante.matches(chicken.gigante)
}

/** Checks whether the chicken's age falls within the month range. */
private fun ChickenFilters.matchesAge(chicken: Chicken, today: LocalDate): Boolean {
    val months = ageInMonths(chicken.birthDate, today)
    return months >= (ageMinMonths ?: 0) && (ageMaxMonths == null || months <= ageMaxMonths)
}

/** Resolves date bound sentinels using the current bounds. */
private fun resolveFollowDay(value: Long?, min: Long?, max: Long?): Long? = when (value) {
    FILTER_FOLLOW_MIN_DAY -> min
    FILTER_FOLLOW_MAX_DAY -> max
    else -> value
}

/** Normalizes the departure start bound within the current bounds. */
private fun normalizeDeathFrom(value: Long?, min: Long?, max: Long?): Long? {
    if (min == null || max == null || value == null) return null
    if (value == FILTER_FOLLOW_MIN_DAY || value == FILTER_FOLLOW_MAX_DAY) return value
    val clamped = value.coerceIn(min, max)
    return if (clamped == min) FILTER_FOLLOW_MIN_DAY else clamped
}

/** Normalizes the departure end bound within the current bounds. */
private fun normalizeDeathTo(value: Long?, min: Long?, max: Long?): Long? {
    if (min == null || max == null || value == null) return null
    if (value == FILTER_FOLLOW_MIN_DAY || value == FILTER_FOLLOW_MAX_DAY) return value
    val clamped = value.coerceIn(min, max)
    return if (clamped == max) FILTER_FOLLOW_MAX_DAY else clamped
}

/** Checks whether a date falls within the given range. */
private fun matchesDateRange(value: Long?, from: Long?, to: Long?): Boolean {
    if (from == null && to == null) return true
    if (value == null) return false
    return (from == null || value >= from) && (to == null || value <= to)
}

/** Checks whether the birth date falls within the filter. */
private fun ChickenFilters.matchesBirth(chicken: Chicken): Boolean =
    matchesDateRange(chicken.birthDate, birthFrom, birthTo)

/** Checks whether the departure date falls within the filter. */
private fun ChickenFilters.matchesDeath(chicken: Chicken): Boolean =
    matchesDateRange(chicken.deathDate, deathFrom, deathTo)

/** Computes the maximum age in months among chickens compatible with the filters. */
private fun ageMaxFor(
    base: List<Chicken>,
    filters: ChickenFilters,
    clutchCounts: Map<Long, Int>,
    today: LocalDate,
    includeDeath: Boolean,
    breeds: Map<Long, Breed>,
): Int = base.filter { chicken ->
    filters.matchesBase(chicken, clutchCounts[chicken.id] ?: 0, breeds) &&
        filters.matchesBirth(chicken) &&
        (!includeDeath || filters.matchesDeath(chicken))
}.maxOfOrNull { ageInMonths(it.birthDate, today) } ?: 0

/** Computes the minimum and maximum bounds of compatible birth dates. */
private fun birthBoundsFor(
    base: List<Chicken>,
    filters: ChickenFilters,
    clutchCounts: Map<Long, Int>,
    today: LocalDate,
    includeDeath: Boolean,
    breeds: Map<Long, Breed>,
): Pair<Long?, Long?> {
    val dates = base.filter { chicken ->
        filters.matchesBase(chicken, clutchCounts[chicken.id] ?: 0, breeds) &&
            filters.matchesAge(chicken, today) &&
            (!includeDeath || filters.matchesDeath(chicken))
    }.mapNotNull { it.birthDate }
    return dates.minOrNull() to dates.maxOrNull()
}

/** Computes the minimum and maximum bounds of compatible departure dates. */
private fun deathBoundsFor(
    base: List<Chicken>,
    filters: ChickenFilters,
    clutchCounts: Map<Long, Int>,
    today: LocalDate,
    includeDeath: Boolean,
    breeds: Map<Long, Breed>,
): Pair<Long?, Long?> {
    if (!includeDeath) return null to null
    val dates = base.filter { chicken ->
        filters.matchesBase(chicken, clutchCounts[chicken.id] ?: 0, breeds) &&
            filters.matchesAge(chicken, today) &&
            filters.matchesBirth(chicken)
    }.mapNotNull { it.deathDate }
    return dates.minOrNull() to dates.maxOrNull()
}

/** Computes the maximum number of clutches among compatible chickens. */
private fun maxClutchesFor(
    base: List<Chicken>,
    filters: ChickenFilters,
    clutchCounts: Map<Long, Int>,
    today: LocalDate,
    includeDeath: Boolean,
    breeds: Map<Long, Breed>,
): Int = base.filter { chicken ->
    filters.copy(minClutches = 0).matchesBase(chicken, clutchCounts[chicken.id] ?: 0, breeds) &&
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
    breeds: Map<Long, Breed> = emptyMap(),
): FilterResult {
    var current = filters.copy(
        ancestry2Id = if (filters.ancestry1Id == null) null else filters.ancestry2Id,
        deathFrom = if (includeDeath) filters.deathFrom else null,
        deathTo = if (includeDeath) filters.deathTo else null,
    )
    var bounds = FilterBounds()

    var rounds = 0
    while (rounds < 8) {
        rounds++
        val ageMax = ageMaxFor(base, current, clutchCounts, today, includeDeath, breeds)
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

        val (birthMin, birthMax) = birthBoundsFor(base, current, clutchCounts, today, includeDeath, breeds)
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

        val (deathMin, deathMax) = deathBoundsFor(base, current, clutchCounts, today, includeDeath, breeds)
        val deathFrom = normalizeDeathFrom(current.deathFrom, deathMin, deathMax)
        var deathTo = normalizeDeathTo(current.deathTo, deathMin, deathMax)
        val resolvedFrom = resolveFollowDay(deathFrom, deathMin, deathMax)
        val resolvedTo = resolveFollowDay(deathTo, deathMin, deathMax)
        if (resolvedFrom != null && resolvedTo != null && resolvedFrom > resolvedTo) {
            deathTo = normalizeDeathTo(resolvedFrom, deathMin, deathMax)
        }

        val maxClutches = maxClutchesFor(base, current, clutchCounts, today, includeDeath, breeds)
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
    val finalAgeMax = ageMaxFor(base, current, clutchCounts, today, includeDeath, breeds)
    val finalBirth = birthBoundsFor(base, current, clutchCounts, today, includeDeath, breeds)
    val finalDeath = deathBoundsFor(base, current, clutchCounts, today, includeDeath, breeds)
    val finalClutches = maxClutchesFor(base, current, clutchCounts, today, includeDeath, breeds)
    val filtered = base.filter { chicken ->
        current.matchesBase(chicken, clutchCounts[chicken.id] ?: 0, breeds) &&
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