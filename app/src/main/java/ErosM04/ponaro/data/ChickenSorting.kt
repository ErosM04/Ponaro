package ErosM04.ponaro.data

import ErosM04.ponaro.util.naturalNameComparator

/**
 * Sorts [chickens] with the Home/Forno criteria.
 * [departureSorts] is false in Home; [addedSortsByName] covers old Forno defaults with ADDED.
 */
fun sortChickens(
    chickens: List<Chicken>,
    sortBy: SortBy,
    ascending: Boolean,
    zones: Map<Long, Zone>,
    departureSorts: Boolean = true,
    addedSortsByName: Boolean = false,
): List<Chicken> {
    val sorted = when (sortBy) {
        SortBy.NAME -> chickens.sortedWith(naturalNameComparator { it.name })
        SortBy.BIRTH -> chickens.sortedBy { it.birthDate ?: Long.MAX_VALUE }
        SortBy.ADDED -> if (addedSortsByName) {
            chickens.sortedWith(naturalNameComparator { it.name })
        } else {
            chickens.sortedBy { it.addedAt }
        }
        SortBy.ZONE -> chickens.sortedWith(
            naturalNameComparator<Chicken> { zones[it.zoneId]?.name ?: "\uFFFF" }
                .then(naturalNameComparator { it.name }),
        )
        SortBy.DEPARTURE -> if (departureSorts) {
            chickens.sortedBy { it.deathDate ?: Long.MAX_VALUE }
        } else {
            chickens
        }
    }
    return if (ascending) sorted else sorted.reversed()
}

/** A zone (null = no zone) with its chickens in display order. */
data class ZoneGroup(val zone: Zone?, val chickens: List<Chicken>)

/** Splits already ordered chickens into zone groups, pinned zones first. */
fun zoneGroupsOf(ordered: List<Chicken>, zones: Map<Long, Zone>): List<ZoneGroup> =
    ordered.groupBy { it.zoneId }
        .map { (zoneId, list) -> ZoneGroup(zones[zoneId], list) }
        .sortedWith(pinnedZonesFirst { it.zone })
