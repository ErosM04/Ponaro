package ErosM04.ponaro.data

import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs
import kotlin.math.round

/** Filtro per direzione di un movimento. */
enum class MovementTypeFilter { ALL, INCOME, EXPENSE }

/** Filtri attivi nella schermata Conti. */
data class MovementFilters(
    val type: MovementTypeFilter = MovementTypeFilter.ALL,
    val categories: Set<MovementCategory> = emptySet(),
    val minAbsCents: Long? = null,
    val maxAbsCents: Long? = null,
    val dateFrom: Long? = null,
    val dateTo: Long? = null,
) {
    /** Indica se almeno un filtro restringe la lista. */
    val isActive: Boolean
        get() = type != MovementTypeFilter.ALL || categories.isNotEmpty() ||
            minAbsCents != null || maxAbsCents != null ||
            dateFrom != null || dateTo != null
}

/** Risultato dell'applicazione dei filtri ai movimenti. */
data class MovementFilterResult(
    val movements: List<Movement>,
    val filters: MovementFilters,
    val minAbsCents: Long,
    val maxAbsCents: Long,
    val dateMin: Long?,
    val dateMax: Long?,
)

/** Le categorie Uova, Carne e Pollo sono entrate di default; Mangime e Altro uscite. */
fun defaultIncome(category: MovementCategory): Boolean = when (category) {
    MovementCategory.EGGS, MovementCategory.MEAT, MovementCategory.CHICKEN -> true
    MovementCategory.FEED, MovementCategory.OTHER -> false
}

/** Carne e Mangime usano i kg di default; le altre categorie i pezzi. */
fun defaultIsKg(category: MovementCategory): Boolean =
    category == MovementCategory.MEAT || category == MovementCategory.FEED

/** Chiave minuscola e senza spazi doppi di un tipo di mangime. */
fun normalizeFeedType(input: String): String =
    input.trim().replace(Regex("\\s+"), " ").lowercase(Locale.ITALIAN)

/** Testo mostrato di un tipo di mangime: iniziale della prima parola maiuscola. */
fun feedTypeDisplay(input: String): String =
    normalizeFeedType(input).replaceFirstChar { it.titlecase(Locale.ITALIAN) }

/** Chiave minuscola e senza spazi doppi di una particolarita ibrida. */
fun normalizeHybridTrait(input: String): String = normalizeFeedType(input)

/** Testo mostrato di una particolarita ibrida: iniziale della prima parola maiuscola. */
fun hybridTraitDisplay(input: String): String = feedTypeDisplay(input)

/** Unisce nome prodotto e tipo di mangime in un unico nome. */
fun feedMovementName(productName: String, feedType: String): String =
    listOf(productName.trim(), feedTypeDisplay(feedType))
        .filter { it.isNotEmpty() }
        .joinToString(" ")

/** Nome prodotto di un movimento Mangime, togliendo il tipo di mangime accodato. */
fun feedProductName(name: String, feedType: String): String {
    val type = feedTypeDisplay(feedType)
    return if (type.isNotEmpty() && name.endsWith(" $type", ignoreCase = true)) {
        name.dropLast(type.length + 1).trimEnd()
    } else {
        name
    }
}

/** Id delle galline gia assegnate a un movimento, escluso [excludeMovementId]. */
fun assignedChickenIds(movements: List<Movement>, excludeMovementId: Long = 0L): Set<Long> =
    movements.asSequence()
        .filter { it.id != excludeMovementId }
        .mapNotNull { it.chickenId }
        .toSet()

/** Totali di entrate e uscite (entrambi in valore assoluto) dei movimenti indicati. */
data class MovementTotals(val incomeCents: Long, val expenseCents: Long)

/** Somma separatamente entrate e uscite in valore assoluto. */
fun movementTotals(movements: List<Movement>): MovementTotals {
    var income = 0L
    var expense = 0L
    movements.forEach { movement ->
        if (movement.amountCents > 0) income += movement.amountCents
        else if (movement.amountCents < 0) expense -= movement.amountCents
    }
    return MovementTotals(income, expense)
}

/** Compone il nome mostrato: prefisso di vendita/acquisto solo se il movimento non e a zero. */
fun movementDisplayName(movement: Movement, salePrefix: String, purchasePrefix: String): String =
    when {
        movement.amountCents > 0 -> "$salePrefix ${movement.name}"
        movement.amountCents < 0 -> "$purchasePrefix ${movement.name}"
        else -> movement.name
    }

/** Valore al kg in centesimi per i movimenti in kg; null per pezzi o quantita non valide. */
fun movementPricePerKgCents(movement: Movement): Long? =
    if (!movement.isKg || movement.quantity <= 0.0) null
    else round(abs(movement.amountCents) / movement.quantity).toLong()

/** Valore al pezzo in centesimi per i movimenti a numero; null per kg o quantita non valide. */
fun movementUnitPriceCents(movement: Movement): Long? =
    if (movement.isKg || movement.quantity <= 0.0) null
    else round(abs(movement.amountCents) / movement.quantity).toLong()

/** Applica il segno scelto dallo slider al valore assoluto in centesimi. */
fun movementSignedCents(absCents: Long, income: Boolean): Long =
    if (income) abs(absCents) else -abs(absCents)

/** Converte un importo testuale in centesimi; accetta virgola o punto e fino a 2 decimali. */
fun parseEuroToCents(input: String): Long? {
    val cleaned = input.trim().replace(',', '.')
    if (!Regex("""\d+([.]\d{0,2})?""").matches(cleaned)) return null
    return runCatching { BigDecimal(cleaned).movePointRight(2).longValueExact() }.getOrNull()
}

/** Formatta i centesimi come valuta italiana. */
fun formatEuro(cents: Long): String {
    val format = NumberFormat.getCurrencyInstance(Locale.ITALY)
    return format.format(BigDecimal.valueOf(cents, 2))
}

/** Importo compatto per il Forno: niente decimali se .00, una cifra se la seconda decimale e 0. */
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

/** Formatta un importo con segno esplicito per entrate e uscite. */
fun formatSignedEuro(cents: Long): String = when {
    cents > 0 -> "+" + formatEuro(cents)
    cents < 0 -> "-" + formatEuro(-cents)
    else -> formatEuro(0)
}

/** Converte il testo dell'importo (senza segno) in un valore per il campo di modifica. */
fun centsToInput(cents: Long): String {
    val absCents = abs(cents)
    return if (absCents % 100 == 0L) (absCents / 100).toString()
    else "%d,%02d".format(absCents / 100, absCents % 100)
}

/** Converte il testo della quantita in un numero positivo, accettando virgola o punto. */
fun parseQuantity(input: String): Double? {
    val cleaned = input.trim().replace(',', '.')
    if (!Regex("""\d+([.]\d+)?""").matches(cleaned)) return null
    return cleaned.toDoubleOrNull()?.takeIf { it.isFinite() && it > 0.0 }
}

/** Formatta la quantita senza zeri decimali superflui, con la virgola italiana. */
fun formatQuantityInput(value: Double): String =
    BigDecimal.valueOf(value).stripTrailingZeros().toPlainString().replace('.', ',')

/** Risolve i sentinella dei limiti data del filtro movimenti. */
fun resolveMovementFilterDay(value: Long?, min: Long?, max: Long?): Long? = when (value) {
    FILTER_FOLLOW_MIN_DAY -> min
    FILTER_FOLLOW_MAX_DAY -> max
    else -> value
}

/** Verifica tipo e categoria del movimento. */
private fun MovementFilters.matchesTypeAndCategory(movement: Movement): Boolean {
    val typeOk = when (type) {
        MovementTypeFilter.ALL -> true
        MovementTypeFilter.INCOME -> movement.amountCents > 0
        MovementTypeFilter.EXPENSE -> movement.amountCents < 0
    }
    return typeOk && (categories.isEmpty() || movement.category in categories)
}

/** Verifica il range di importo assoluto del movimento. */
private fun MovementFilters.matchesAmount(movement: Movement): Boolean {
    val absCents = abs(movement.amountCents)
    return (minAbsCents == null || absCents >= minAbsCents) &&
        (maxAbsCents == null || absCents <= maxAbsCents)
}

/** Verifica il range data del movimento; i sentinella passano tutte le date. */
private fun MovementFilters.matchesDate(movement: Movement): Boolean =
    (dateFrom == null || movement.date >= dateFrom) &&
        (dateTo == null || movement.date <= dateTo)

/** Limiti di importo assoluto della lista filtrata con tutti gli altri filtri. */
private fun amountBoundsFor(base: List<Movement>, filters: MovementFilters): Pair<Long, Long>? {
    val amounts = base.filter { filters.matchesTypeAndCategory(it) && filters.matchesDate(it) }
        .map { abs(it.amountCents) }
    if (amounts.isEmpty()) return null
    return amounts.min() to amounts.max()
}

/** Limiti data della lista filtrata con tutti gli altri filtri. */
private fun dateBoundsFor(base: List<Movement>, filters: MovementFilters): Pair<Long, Long>? {
    val dates = base.filter { filters.matchesTypeAndCategory(it) && filters.matchesAmount(it) }
        .map { it.date }
    if (dates.isEmpty()) return null
    return dates.min() to dates.max()
}

/** Normalizza il range importo: gli estremi sui limiti correnti li seguono. */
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

/** Normalizza il limite iniziale data; il minimo corrente diventa sentinella. */
private fun normalizeDateFrom(value: Long?, min: Long?, max: Long?): Long? {
    if (min == null || max == null || value == null) return null
    if (value == FILTER_FOLLOW_MIN_DAY || value == FILTER_FOLLOW_MAX_DAY) return value
    val clamped = value.coerceIn(min, max)
    return if (clamped == min) FILTER_FOLLOW_MIN_DAY else clamped
}

/** Normalizza il limite finale data; il massimo corrente diventa sentinella. */
private fun normalizeDateTo(value: Long?, min: Long?, max: Long?): Long? {
    if (min == null || max == null || value == null) return null
    if (value == FILTER_FOLLOW_MIN_DAY || value == FILTER_FOLLOW_MAX_DAY) return value
    val clamped = value.coerceIn(min, max)
    return if (clamped == max) FILTER_FOLLOW_MAX_DAY else clamped
}

/**
 * Applica ricerca per nome, tipo, categoria, periodo e range di importo assoluto.
 * I limiti dei range sono calcolati dalla lista filtrata con gli altri filtri,
 * così restringere un range non nasconde i valori per riaprirlo.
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

/** Ordina i movimenti per data, nome (gia composto) o categoria. */
fun sortMovements(
    list: List<Movement>,
    sortBy: MovementSortBy,
    ascending: Boolean,
    titleOf: (Movement) -> String,
    categoryLabel: (MovementCategory) -> String,
): List<Movement> {
    val comparator: Comparator<Movement> = when (sortBy) {
        MovementSortBy.DATE -> compareBy<Movement> { it.date }.thenBy { it.id }
        MovementSortBy.NAME -> compareBy<Movement> { titleOf(it).lowercase() }.thenBy { it.id }
        MovementSortBy.CATEGORY -> compareBy<Movement> { categoryLabel(it.category).lowercase() }
            .thenBy { titleOf(it).lowercase() }
            .thenBy { it.id }
    }
    return if (ascending) list.sortedWith(comparator) else list.sortedWith(comparator.reversed())
}

/** Serializza i filtri per rememberSaveable. */
fun MovementFilters.encode(): String = listOf(
    type.name,
    minAbsCents?.toString().orEmpty(),
    maxAbsCents?.toString().orEmpty(),
    categories.joinToString(",") { it.name },
    dateFrom?.toString().orEmpty(),
    dateTo?.toString().orEmpty(),
).joinToString("|")

/** Ripristina i filtri serializzati, ignorando valori non validi. */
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
