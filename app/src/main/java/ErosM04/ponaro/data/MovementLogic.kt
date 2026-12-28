package ErosM04.ponaro.data

import ErosM04.ponaro.util.naturalNameComparator

import java.math.BigDecimal
import java.text.NumberFormat
import java.time.LocalDate
import java.util.Locale
import kotlin.math.abs
import kotlin.math.round

/** Filter for movement direction. */
enum class MovementTypeFilter { ALL, INCOME, EXPENSE }

/** Active filters in the Conti screen. */
data class MovementFilters(
    val type: MovementTypeFilter = MovementTypeFilter.ALL,
    val categories: Set<MovementCategory> = emptySet(),
    val minAbsCents: Long? = null,
    val maxAbsCents: Long? = null,
    val dateFrom: Long? = null,
    val dateTo: Long? = null,
) {
    /** Returns true when at least one filter narrows the list. */
    val isActive: Boolean
        get() = type != MovementTypeFilter.ALL || categories.isNotEmpty() ||
            minAbsCents != null || maxAbsCents != null ||
            dateFrom != null || dateTo != null
}

/** Result of applying filters to movements. */
data class MovementFilterResult(
    val movements: List<Movement>,
    val filters: MovementFilters,
    val minAbsCents: Long,
    val maxAbsCents: Long,
    val dateMin: Long?,
    val dateMax: Long?,
)

/** Eggs, Meat and Chicken categories default to income; Feed and Other default to expense. */
fun defaultIncome(category: MovementCategory): Boolean = when (category) {
    MovementCategory.EGGS, MovementCategory.MEAT, MovementCategory.CHICKEN -> true
    MovementCategory.FEED, MovementCategory.OTHER -> false
}

/** Meat and Feed use kilograms by default; the other categories use pieces. */
fun defaultIsKg(category: MovementCategory): Boolean =
    category == MovementCategory.MEAT || category == MovementCategory.FEED

/** Lowercase key with collapsed whitespace for a feed type. */
fun normalizeFeedType(input: String): String =
    input.trim().replace(Regex("\\s+"), " ").lowercase(Locale.ITALIAN)

/** Display text for a feed type: first letter of the first word capitalized. */
fun feedTypeDisplay(input: String): String =
    normalizeFeedType(input).replaceFirstChar { it.titlecase(Locale.ITALIAN) }

/** Lowercase key with collapsed whitespace for a hybrid trait. */
fun normalizeHybridTrait(input: String): String = normalizeFeedType(input)

/** Display text for a hybrid trait: first letter of the first word capitalized. */
fun hybridTraitDisplay(input: String): String = feedTypeDisplay(input)

/** Joins product name and feed type into a single name. */
fun feedMovementName(productName: String, feedType: String): String =
    listOf(productName.trim(), feedTypeDisplay(feedType))
        .filter { it.isNotEmpty() }
        .joinToString(" ")

/** Product name of a Feed movement, removing the appended feed type. */
fun feedProductName(name: String, feedType: String): String {
    val type = feedTypeDisplay(feedType)
    return if (type.isNotEmpty() && name.endsWith(" $type", ignoreCase = true)) {
        name.dropLast(type.length + 1).trimEnd()
    } else {
        name
    }
}

/** Ids of chickens already assigned to a movement, excluding [excludeMovementId]. */
fun assignedChickenIds(movements: List<Movement>, excludeMovementId: Long = 0L): Set<Long> =
    movements.asSequence()
        .filter { it.id != excludeMovementId }
        .mapNotNull { it.chickenId }
        .toSet()

/** Income and expense totals (both as absolute values) of the given movements. */
data class MovementTotals(val incomeCents: Long, val expenseCents: Long)

/** Sums income and expenses separately as absolute values. */
fun movementTotals(movements: List<Movement>): MovementTotals {
    var income = 0L
    var expense = 0L
    movements.forEach { movement ->
        if (movement.amountCents > 0) income += movement.amountCents
        else if (movement.amountCents < 0) expense -= movement.amountCents
    }
    return MovementTotals(income, expense)
}

/** Movement count and signed balance of one category in a year. */
data class YearCategorySummary(
    val category: MovementCategory,
    val count: Int,
    val balanceCents: Long,
)

/** Yearly summary of movements, excluding the current year. */
data class YearReport(
    val year: Int,
    val initialBalanceCents: Long,
    val finalBalanceCents: Long,
    val incomeInitialCents: Long,
    val incomeFinalCents: Long,
    val expenseInitialCents: Long,
    val expenseFinalCents: Long,
    val movementCount: Int,
    val categories: List<YearCategorySummary>,
    val movements: List<Movement>,
)

/** Year of a movement's epoch day. */
internal fun movementYear(movement: Movement): Int = LocalDate.ofEpochDay(movement.date).year

/** Summary for a single year: cumulative balances at start/end and per-category counts/balances. */
private fun buildYearReport(year: Int, movements: List<Movement>): YearReport {
    val before = movements.filter { movementYear(it) < year }
    val inYear = movements.filter { movementYear(it) == year }
    val incomeBefore = before.filter { it.amountCents > 0 }.sumOf { it.amountCents }
    val expenseBefore = before.filter { it.amountCents < 0 }.sumOf { it.amountCents }
    val incomeYear = inYear.filter { it.amountCents > 0 }.sumOf { it.amountCents }
    val expenseYear = inYear.filter { it.amountCents < 0 }.sumOf { it.amountCents }
    val categories = MovementCategory.entries.mapNotNull { category ->
        val list = inYear.filter { it.category == category }
        if (list.isEmpty()) null
        else YearCategorySummary(category, list.size, list.sumOf { it.amountCents })
    }
    return YearReport(
        year = year,
        initialBalanceCents = incomeBefore + expenseBefore,
        finalBalanceCents = incomeBefore + expenseBefore + incomeYear + expenseYear,
        incomeInitialCents = incomeBefore,
        incomeFinalCents = incomeBefore + incomeYear,
        expenseInitialCents = expenseBefore,
        expenseFinalCents = expenseBefore + expenseYear,
        movementCount = inYear.size,
        categories = categories,
        movements = inYear,
    )
}

/** Builds one report per past year (current year excluded), newest first. */
fun movementYearReports(movements: List<Movement>, currentYear: Int): List<YearReport> =
    movements.map(::movementYear).filter { it < currentYear }.distinct().sortedDescending()
        .map { buildYearReport(it, movements) }

/** Builds the displayed name: sale/purchase prefix only when the movement is not zero. */
fun movementDisplayName(movement: Movement, salePrefix: String, purchasePrefix: String): String =
    when {
        movement.amountCents > 0 -> "$salePrefix ${movement.name}"
        movement.amountCents < 0 -> "$purchasePrefix ${movement.name}"
        else -> movement.name
    }

/** Price per kg in cents for movements in kg; null for pieces or invalid quantities. */
fun movementPricePerKgCents(movement: Movement): Long? =
    if (!movement.isKg || movement.quantity <= 0.0) null
    else round(abs(movement.amountCents) / movement.quantity).toLong()

/** Unit price in cents for movements counted in pieces; null for kg or invalid quantities. */
fun movementUnitPriceCents(movement: Movement): Long? =
    if (movement.isKg || movement.quantity <= 0.0) null
    else round(abs(movement.amountCents) / movement.quantity).toLong()

/** Applies the slider-selected sign to the absolute value in cents. */
fun movementSignedCents(absCents: Long, income: Boolean): Long =
    if (income) abs(absCents) else -abs(absCents)

/** Converts a text amount to cents; accepts comma or dot and up to 2 decimals. */
fun parseEuroToCents(input: String): Long? {
    val cleaned = input.trim().replace(',', '.')
    if (!Regex("""\d+([.]\d{0,2})?""").matches(cleaned)) return null
    return runCatching { BigDecimal(cleaned).movePointRight(2).longValueExact() }.getOrNull()
}

/** Formats cents as Italian currency. */
fun formatEuro(cents: Long): String {
    val format = NumberFormat.getCurrencyInstance(Locale.ITALY)
    return format.format(BigDecimal.valueOf(cents, 2))
}

/** Compact amount for Forno: no decimals when .00, one digit when the second decimal is 0. */
fun formatCompactEuro(cents: Long): String {
    val absCents = abs(cents)
    val sign = if (cents < 0) "-" else ""
    val euros = absCents / 100
    val rem = (absCents % 100).toInt()
    return when {
        rem == 0 -> "$sign$euros€"
        rem % 10 == 0 -> "$sign$euros,${rem / 10}€"
        else -> "$sign$euros,${rem.toString().padStart(2, '0')}€"
    }
}

/** Formats an amount with an explicit sign for income and expenses. */
fun formatSignedEuro(cents: Long): String = when {
    cents > 0 -> "+" + formatEuro(cents)
    cents < 0 -> "-" + formatEuro(-cents)
    else -> formatEuro(0)
}

/** Converts the amount text (unsigned) into a value for the edit field. */
fun centsToInput(cents: Long): String {
    val absCents = abs(cents)
    return if (absCents % 100 == 0L) (absCents / 100).toString()
    else "%d,%02d".format(absCents / 100, absCents % 100)
}

/** Converts the quantity text into a positive number, accepting comma or dot. */
fun parseQuantity(input: String): Double? {
    val cleaned = input.trim().replace(',', '.')
    if (!Regex("""\d+([.]\d+)?""").matches(cleaned)) return null
    return cleaned.toDoubleOrNull()?.takeIf { it.isFinite() && it > 0.0 }
}

/** Formats the quantity without trailing decimal zeros, using the Italian comma. */
fun formatQuantityInput(value: Double): String =
    BigDecimal.valueOf(value).stripTrailingZeros().toPlainString().replace('.', ',')

/** Resolves the movement filter date bound sentinels. */
fun resolveMovementFilterDay(value: Long?, min: Long?, max: Long?): Long? = when (value) {
    FILTER_FOLLOW_MIN_DAY -> min
    FILTER_FOLLOW_MAX_DAY -> max
    else -> value
}

/** Checks the movement type and category. */
private fun MovementFilters.matchesTypeAndCategory(movement: Movement): Boolean {
    val typeOk = when (type) {
        MovementTypeFilter.ALL -> true
        MovementTypeFilter.INCOME -> movement.amountCents > 0
        MovementTypeFilter.EXPENSE -> movement.amountCents < 0
    }
    return typeOk && (categories.isEmpty() || movement.category in categories)
}

/** Checks the movement's absolute amount range. */
private fun MovementFilters.matchesAmount(movement: Movement): Boolean {
    val absCents = abs(movement.amountCents)
    return (minAbsCents == null || absCents >= minAbsCents) &&
        (maxAbsCents == null || absCents <= maxAbsCents)
}

/** Checks the movement's date range; sentinels allow all dates. */
private fun MovementFilters.matchesDate(movement: Movement): Boolean =
    (dateFrom == null || movement.date >= dateFrom) &&
        (dateTo == null || movement.date <= dateTo)

/** Absolute amount bounds of the list filtered by all other filters. */
private fun amountBoundsFor(base: List<Movement>, filters: MovementFilters): Pair<Long, Long>? {
    val amounts = base.filter { filters.matchesTypeAndCategory(it) && filters.matchesDate(it) }
        .map { abs(it.amountCents) }
    if (amounts.isEmpty()) return null
    return amounts.min() to amounts.max()
}

/** Date bounds of the list filtered by all other filters. */
private fun dateBoundsFor(base: List<Movement>, filters: MovementFilters): Pair<Long, Long>? {
    val dates = base.filter { filters.matchesTypeAndCategory(it) && filters.matchesAmount(it) }
        .map { it.date }
    if (dates.isEmpty()) return null
    return dates.min() to dates.max()
}

/** Normalizes the amount range: values at the current bounds follow them. */
private fun normalizeAmountRange(
    filters: MovementFilters,
    minBound: Long?,
    maxBound: Long?,
): Pair<Long?, Long?> {
    if (minBound == null || maxBound == null) return null to null
    val min = filters.minAbsCents?.coerceIn(minBound, maxBound)?.takeIf { it > minBound }
    val resolvedMin = min ?: minBound
    val max = filters.maxAbsCents?.coerceIn(resolvedMin, maxBound)?.takeIf { it < maxBound }
    return min to max
}

/** Normalizes the start date bound; the current minimum becomes a sentinel. */
private fun normalizeDateFrom(value: Long?, min: Long?, max: Long?): Long? {
    if (min == null || max == null || value == null) return null
    if (value == FILTER_FOLLOW_MIN_DAY || value == FILTER_FOLLOW_MAX_DAY) return value
    val clamped = value.coerceIn(min, max)
    return if (clamped == min) FILTER_FOLLOW_MIN_DAY else clamped
}

/** Normalizes the end date bound; the current maximum becomes a sentinel. */
private fun normalizeDateTo(value: Long?, min: Long?, max: Long?): Long? {
    if (min == null || max == null || value == null) return null
    if (value == FILTER_FOLLOW_MIN_DAY || value == FILTER_FOLLOW_MAX_DAY) return value
    val clamped = value.coerceIn(min, max)
    return if (clamped == max) FILTER_FOLLOW_MAX_DAY else clamped
}

/**
 * Applies name, type, category, period and absolute amount range search.
 * Range bounds are computed from the list filtered by the other filters,
 * so tightening one range never hides the values needed to widen it again.
 */
fun filterMovements(
    base: List<Movement>,
    filters: MovementFilters,
    query: String,
    titleOf: (Movement) -> String,
): MovementFilterResult {
    val trimmed = query.trim()
    var current = filters.copy(
        categories = filters.categories.filterTo(mutableSetOf()) { it in MovementCategory.entries },
    )
    var rounds = 0
    while (rounds < 8) {
        rounds++
        val amountBounds = amountBoundsFor(base, current)
        val (minAbs, maxAbs) = normalizeAmountRange(current, amountBounds?.first, amountBounds?.second)
        val dateBounds = dateBoundsFor(base, current)
        val dateFrom = normalizeDateFrom(current.dateFrom, dateBounds?.first, dateBounds?.second)
        var dateTo = normalizeDateTo(current.dateTo, dateBounds?.first, dateBounds?.second)
        val resolvedFrom = resolveMovementFilterDay(dateFrom, dateBounds?.first, dateBounds?.second)
        val resolvedTo = resolveMovementFilterDay(dateTo, dateBounds?.first, dateBounds?.second)
        if (resolvedFrom != null && resolvedTo != null && resolvedFrom > resolvedTo) {
            dateTo = normalizeDateTo(resolvedFrom, dateBounds?.first, dateBounds?.second)
        }
        val next = current.copy(
            minAbsCents = minAbs,
            maxAbsCents = maxAbs,
            dateFrom = dateFrom,
            dateTo = dateTo,
        )
        if (next == current) break
        current = next
    }
    val finalAmountBounds = amountBoundsFor(base, current)
    val finalDateBounds = dateBoundsFor(base, current)
    val filtered = base.filter { movement ->
        current.matchesTypeAndCategory(movement) &&
            current.matchesAmount(movement) &&
            current.matchesDate(movement) &&
            (trimmed.isEmpty() || titleOf(movement).contains(trimmed, ignoreCase = true))
    }
    return MovementFilterResult(
        movements = filtered,
        filters = current,
        minAbsCents = finalAmountBounds?.first ?: 0L,
        maxAbsCents = finalAmountBounds?.second ?: 0L,
        dateMin = finalDateBounds?.first,
        dateMax = finalDateBounds?.second,
    )
}

/** Sorts movements by date, name (already composed) or category. */
fun sortMovements(
    list: List<Movement>,
    sortBy: MovementSortBy,
    ascending: Boolean,
    titleOf: (Movement) -> String,
    categoryLabel: (MovementCategory) -> String,
): List<Movement> {
    val comparator: Comparator<Movement> = when (sortBy) {
        MovementSortBy.DATE -> compareBy<Movement> { it.date }.thenBy { it.id }
        MovementSortBy.NAME -> naturalNameComparator<Movement> { titleOf(it) }.thenBy { it.id }
        MovementSortBy.CATEGORY -> naturalNameComparator<Movement> { categoryLabel(it.category) }
            .then(naturalNameComparator { titleOf(it) })
            .thenBy { it.id }
    }
    return if (ascending) list.sortedWith(comparator) else list.sortedWith(comparator.reversed())
}

/** Serializes the filters for rememberSaveable. */
fun MovementFilters.encode(): String = listOf(
    type.name,
    minAbsCents?.toString().orEmpty(),
    maxAbsCents?.toString().orEmpty(),
    categories.joinToString(",") { it.name },
    dateFrom?.toString().orEmpty(),
    dateTo?.toString().orEmpty(),
).joinToString("|")

/** Restores serialized filters, ignoring invalid values. */
fun decodeMovementFilters(value: String): MovementFilters {
    val parts = value.split("|")
    val type = parts.getOrNull(0)?.let { runCatching { MovementTypeFilter.valueOf(it) }.getOrNull() }
        ?: MovementTypeFilter.ALL
    val min = parts.getOrNull(1)?.toLongOrNull()
    val max = parts.getOrNull(2)?.toLongOrNull()
    val categories = parts.getOrNull(3).orEmpty().split(",").mapNotNull {
        runCatching { MovementCategory.valueOf(it) }.getOrNull()
    }.toSet()
    val dateFrom = parts.getOrNull(4)?.toLongOrNull()
    val dateTo = parts.getOrNull(5)?.toLongOrNull()
    return MovementFilters(type, categories, min, max, dateFrom, dateTo)
}
