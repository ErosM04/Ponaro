package ErosM04.ponaro.data

import java.math.BigDecimal
import java.time.LocalDate

/** Text labels used when building the movements CSV export. */
data class MovementCsvLabels(
    val headers: List<String>,
    val income: String,
    val expense: String,
    val neutral: String,
    val unitKg: String,
    val unitPieces: String,
    val salePrefix: String,
    val purchasePrefix: String,
)

private const val CSV_SEPARATOR = ";"
private const val CSV_LINE_END = "\r\n"
private const val UTF8_BOM = "\uFEFF"

/** Escapes a CSV field, quoting it when it contains separators, quotes or line breaks. */
internal fun csvField(value: String): String =
    if (value.any { it == ';' || it == '"' || it == '\r' || it == '\n' }) {
        "\"" + value.replace("\"", "\"\"") + "\""
    } else {
        value
    }

/** Formats cents with two decimals and Italian comma, without currency symbol. */
internal fun csvDecimal(cents: Long): String =
    BigDecimal.valueOf(cents, 2).toPlainString().replace('.', ',')

/** Builds the UTF-8-with-BOM semicolon-separated CSV containing every given movement. */
fun movementsCsv(
    movements: List<Movement>,
    labels: MovementCsvLabels,
    categoryLabel: (MovementCategory) -> String,
): String = buildString {
    append(UTF8_BOM)
    append(labels.headers.joinToString(CSV_SEPARATOR, transform = ::csvField))
    append(CSV_LINE_END)
    movements.forEach { movement ->
        val type = when {
            movement.amountCents > 0 -> labels.income
            movement.amountCents < 0 -> labels.expense
            else -> labels.neutral
        }
        val unit = if (movement.isKg) labels.unitKg else labels.unitPieces
        val priceCents = if (movement.isKg) {
            movementPricePerKgCents(movement)
        } else {
            movementUnitPriceCents(movement)
        }
        val fields = listOf(
            LocalDate.ofEpochDay(movement.date).toString(),
            type,
            categoryLabel(movement.category),
            movementDisplayName(movement, labels.salePrefix, labels.purchasePrefix),
            formatQuantityInput(movement.quantity),
            unit,
            priceCents?.let(::csvDecimal).orEmpty(),
            csvDecimal(movement.amountCents),
        )
        append(fields.joinToString(CSV_SEPARATOR, transform = ::csvField))
        append(CSV_LINE_END)
    }
}
