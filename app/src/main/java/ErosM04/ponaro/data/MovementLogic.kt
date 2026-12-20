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
) {
    /** Indica se almeno un filtro restringe la lista. */
    val isActive: Boolean
        get() = type != MovementTypeFilter.ALL || categories.isNotEmpty() ||
            minAbsCents != null || maxAbsCents != null
}

/** Risultato dell'applicazione dei filtri ai movimenti. */
data class MovementFilterResult(
    val movements: List<Movement>,
    val filters: MovementFilters,
    val maxAbsCents: Long,
)

/** Le categorie Uova, Carne e Pollo sono entrate di default; Mangime e Altro uscite. */
fun defaultIncome(category: MovementCategory): Boolean = when (category) {
    MovementCategory.EGGS, MovementCategory.MEAT, MovementCategory.CHICKEN -> true
    MovementCategory.FEED, MovementCategory.OTHER -> false
}

/** Carne e Mangime usano i kg di default; le altre categorie i pezzi. */
fun defaultIsKg(category: MovementCategory): Boolean =
    category == MovementCategory.MEAT || category == MovementCategory.FEED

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

/** Normalizza i filtri rispetto al massimo importo presente nella lista. */
private fun normalizeMovementFilters(filters: MovementFilters, maxAbs: Long): MovementFilters {
    if (maxAbs <= 0L) return filters.copy(minAbsCents = null, maxAbsCents = null)
    val min = filters.minAbsCents?.coerceIn(0L, maxAbs)?.takeIf { it > 0L }
    val max = filters.maxAbsCents?.coerceIn(0L, maxAbs)?.takeIf { it < maxAbs }
    return filters.copy(
        minAbsCents = min,
        maxAbsCents = max,
        categories = filters.categories.filterTo(mutableSetOf()) { it in MovementCategory.entries },
    )
}

/** Applica ricerca per nome, tipo, categoria e range di importo assoluto ai movimenti. */
fun filterMovements(
    base: List<Movement>,
    filters: MovementFilters,
    query: String,
    titleOf: (Movement) -> String,
): MovementFilterResult {
    val maxAbs = base.maxOfOrNull { abs(it.amountCents) } ?: 0L
    val normalized = normalizeMovementFilters(filters, maxAbs)
    val trimmed = query.trim()
    val filtered = base.filter { movement ->
        val typeOk = when (normalized.type) {
            MovementTypeFilter.ALL -> true
            MovementTypeFilter.INCOME -> movement.amountCents > 0
            MovementTypeFilter.EXPENSE -> movement.amountCents < 0
        }
        val categoryOk = normalized.categories.isEmpty() || movement.category in normalized.categories
        val absCents = abs(movement.amountCents)
        val minOk = normalized.minAbsCents?.let { absCents >= it } ?: true
        val maxOk = normalized.maxAbsCents?.let { absCents <= it } ?: true
        val queryOk = trimmed.isEmpty() || titleOf(movement).contains(trimmed, ignoreCase = true)
        typeOk && categoryOk && minOk && maxOk && queryOk
    }
    return MovementFilterResult(filtered, normalized, maxAbs)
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
    return MovementFilters(type, categories, min, max)
}
