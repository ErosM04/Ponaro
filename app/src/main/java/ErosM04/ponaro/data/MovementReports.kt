package ErosM04.ponaro.data

import java.time.LocalDate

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
