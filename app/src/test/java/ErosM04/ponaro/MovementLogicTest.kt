package ErosM04.ponaro

import ErosM04.ponaro.data.BREED_NAME_MAX_CHARS
import androidx.exifinterface.media.ExifInterface
import ErosM04.ponaro.data.AppSettings
import ErosM04.ponaro.data.Breed
import ErosM04.ponaro.data.Chicken
import ErosM04.ponaro.data.ChickenFilters
import ErosM04.ponaro.data.Clutch
import ErosM04.ponaro.data.ExifTransform
import ErosM04.ponaro.data.FILTER_FOLLOW_MAX_DAY
import ErosM04.ponaro.data.FILTER_FOLLOW_MIN_DAY
import ErosM04.ponaro.data.FILTER_NO_ID
import ErosM04.ponaro.data.Movement
import ErosM04.ponaro.data.MovementCategory
import ErosM04.ponaro.data.MovementFilters
import ErosM04.ponaro.data.MovementSortBy
import ErosM04.ponaro.data.MovementTypeFilter

import ErosM04.ponaro.data.PhotoStore
import ErosM04.ponaro.data.Sex
import ErosM04.ponaro.data.SexFilter
import ErosM04.ponaro.data.TriFilter
import ErosM04.ponaro.data.Zone
import ErosM04.ponaro.data.ageInMonths
import ErosM04.ponaro.data.breedNameWithSuffix
import ErosM04.ponaro.data.chickensWithDepartureBefore
import ErosM04.ponaro.data.clutchChicksAfterAdding
import ErosM04.ponaro.data.clutchIsFull
import ErosM04.ponaro.data.centsToInput
import ErosM04.ponaro.data.chickenMovementName
import ErosM04.ponaro.data.customCollisionBreedName
import ErosM04.ponaro.data.decodeMovementFilters
import ErosM04.ponaro.data.defaultIncome
import ErosM04.ponaro.data.defaultIsKg
import ErosM04.ponaro.data.eatenMeatAmountCents
import ErosM04.ponaro.data.eatenMeatPriceCents
import ErosM04.ponaro.data.filterMovements
import ErosM04.ponaro.data.formatCompactEuro
import ErosM04.ponaro.data.formatQuantityInput
import ErosM04.ponaro.data.formatSignedEuro
import ErosM04.ponaro.data.movementDisplayName
import ErosM04.ponaro.data.assignedChickenIds
import ErosM04.ponaro.data.feedMovementName
import ErosM04.ponaro.data.feedProductName
import ErosM04.ponaro.data.feedTypeDisplay
import ErosM04.ponaro.data.movementPricePerKgCents
import ErosM04.ponaro.data.movementSignedCents
import ErosM04.ponaro.data.movementTotals
import ErosM04.ponaro.data.movementUnitPriceCents
import ErosM04.ponaro.data.movementYearReports
import ErosM04.ponaro.data.YearCategorySummary
import ErosM04.ponaro.data.YearReport
import ErosM04.ponaro.data.hybridTraitDisplay
import ErosM04.ponaro.data.merge.MergeIdMap
import ErosM04.ponaro.data.merge.mergeNameKey
import ErosM04.ponaro.data.normalizeFeedType
import ErosM04.ponaro.data.normalizeHybridTrait
import ErosM04.ponaro.data.normalizeSuggestions
import ErosM04.ponaro.data.normalizedMovementName
import ErosM04.ponaro.data.parseEuroToCents
import ErosM04.ponaro.data.parseQuantity
import ErosM04.ponaro.data.merge.resolveImportedAncestry
import ErosM04.ponaro.data.resolveMovementFilterDay
import ErosM04.ponaro.data.sortMovements
import ErosM04.ponaro.data.exifTransform
import ErosM04.ponaro.data.decodeChickenFilters
import ErosM04.ponaro.data.encode
import ErosM04.ponaro.data.filterChickens
import ErosM04.ponaro.data.monthsLabel
import ErosM04.ponaro.data.pinnedZonesFirst
import ErosM04.ponaro.ui.components.limitText
import ErosM04.ponaro.ui.edit.withItemMoved
import ErosM04.ponaro.update.NoteSpan
import ErosM04.ponaro.update.isNewerVersion
import ErosM04.ponaro.update.parseNoteSpans
import ErosM04.ponaro.update.parseReleaseNotes
import ErosM04.ponaro.util.ageLabelChanged
import ErosM04.ponaro.util.clutchBirthDayChanged
import ErosM04.ponaro.util.clutchEnd
import ErosM04.ponaro.util.clutchName
import ErosM04.ponaro.util.generateChickenName
import ErosM04.ponaro.util.shortAgeLabel
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** JVM unit tests for movement and naming logic helpers. */
class MovementLogicTest {

    /** Verifies that movement amount parsing quantity and sign work. */
    @Test
    fun movementAmountParsingQuantityAndSignWork() {
        assertEquals(1250L, parseEuroToCents("12,50"))
        assertEquals(1250L, parseEuroToCents("12.5"))
        assertEquals(0L, parseEuroToCents("0"))
        assertEquals(null, parseEuroToCents(""))
        assertEquals(null, parseEuroToCents("12,345"))
        assertEquals(null, parseEuroToCents("-5"))
        assertEquals(null, parseEuroToCents("abc"))
        assertEquals(1.0, parseQuantity("1")!!, 0.0)
        assertEquals(1.5, parseQuantity("1,5")!!, 0.0)
        assertEquals(null, parseQuantity("0"))
        assertEquals(null, parseQuantity("x"))
        assertEquals("1", formatQuantityInput(1.0))
        assertEquals("1,5", formatQuantityInput(1.5))
        assertEquals("12", centsToInput(1200))
        assertEquals("12,50", centsToInput(1250))
        assertEquals("12,05", centsToInput(-1205))
        assertEquals(1250L, movementSignedCents(1250L, true))
        assertEquals(-1250L, movementSignedCents(1250L, false))
        assertEquals(333L, movementPricePerKgCents(Movement(category = MovementCategory.MEAT, name = "x", quantity = 3.0, isKg = true, amountCents = -1000)))
        assertEquals(500L, movementPricePerKgCents(Movement(category = MovementCategory.FEED, name = "x", quantity = 2.0, isKg = true, amountCents = 1000)))
        assertEquals(null, movementPricePerKgCents(Movement(category = MovementCategory.EGGS, name = "x", quantity = 2.0, isKg = false, amountCents = 1000)))
        assertEquals(null, movementPricePerKgCents(Movement(category = MovementCategory.MEAT, name = "x", quantity = 0.0, isKg = true, amountCents = 1000)))
        assertEquals(625L, movementUnitPriceCents(Movement(category = MovementCategory.EGGS, name = "x", quantity = 2.0, isKg = false, amountCents = 1250)))
        assertEquals(500L, movementUnitPriceCents(Movement(category = MovementCategory.OTHER, name = "x", quantity = 3.0, isKg = false, amountCents = -1500)))
        assertEquals(null, movementUnitPriceCents(Movement(category = MovementCategory.EGGS, name = "x", quantity = 2.0, isKg = true, amountCents = 1000)))
        assertEquals(null, movementUnitPriceCents(Movement(category = MovementCategory.EGGS, name = "x", quantity = 0.0, isKg = false, amountCents = 1000)))
        assertTrue(formatSignedEuro(1250L).startsWith("+"))
        assertTrue(formatSignedEuro(-1250L).startsWith("-"))
        assertFalse(formatSignedEuro(0L).startsWith("+"))
        assertFalse(formatSignedEuro(0L).startsWith("-"))
    }

    /** Verifies that Eaten meat defaults, price lookup and income calculation work. */
    @Test
    fun eatenMeatValueAndAmountWork() {
        assertEquals(MovementCategory.MEAT.ordinal + 1, MovementCategory.EATEN.ordinal)
        assertTrue(defaultIncome(MovementCategory.EATEN))
        assertTrue(defaultIsKg(MovementCategory.EATEN))
        assertEquals(600L, eatenMeatPriceCents(null))
        assertEquals(600L, eatenMeatPriceCents(AppSettings()))
        assertEquals(1250L, eatenMeatPriceCents(AppSettings(eatenMeatValueCents = 1250)))
        assertEquals(900L, eatenMeatAmountCents(1.5, 600))
        assertEquals(0L, eatenMeatAmountCents(0.0001, 600))
        assertEquals("Carne di Gallina_1", chickenMovementName(MovementCategory.MEAT, "Gallina_1"))
        assertEquals("Pranzo con Gallina_1", chickenMovementName(MovementCategory.EATEN, "Gallina_1"))
        assertEquals("Gallina_1", chickenMovementName(MovementCategory.CHICKEN, "Gallina_1"))
        assertEquals("Carne di Gallina_1", normalizedMovementName(MovementCategory.MEAT, "Gallina_1"))
        assertEquals("Carne di Gallina_1", normalizedMovementName(MovementCategory.MEAT, "Carne di Gallina_1"))
        assertEquals("Pranzo con Gallina_1", normalizedMovementName(MovementCategory.EATEN, "Gallina_1"))
        assertEquals("Pranzo con Gallina_1", normalizedMovementName(MovementCategory.EATEN, "Pranzo con Gallina_1"))
        val eaten = Movement(category = MovementCategory.EATEN, name = "Pranzo con Gallina_1", amountCents = 900)
        assertEquals("Pranzo con Gallina_1", movementDisplayName(eaten, "Vend.", "Acq."))
        val meatSold = Movement(category = MovementCategory.MEAT, name = "Carne di Gallina_1", amountCents = 900)
        assertEquals("Vend. Carne di Gallina_1", movementDisplayName(meatSold, "Vend.", "Acq."))
        val meatBought = Movement(category = MovementCategory.MEAT, name = "Carne di Gallina_1", amountCents = -900)
        assertEquals("Acq. Carne di Gallina_1", movementDisplayName(meatBought, "Vend.", "Acq."))
    }

    /** Verifies that feed type names normalize and combine. */
    @Test
    fun feedTypeNamesNormalizeAndCombine() {
        assertEquals("mais", normalizeFeedType("  MAIS  "))
        assertEquals("mais bio", normalizeFeedType(" Mais   Bio "))
        assertEquals("", normalizeFeedType("   "))
        assertEquals("Mais", feedTypeDisplay("MAIS"))
        assertEquals("Mais bio", feedTypeDisplay("mais BIO"))
        assertEquals("", feedTypeDisplay(""))
        assertEquals("Mangime Mais", feedMovementName("Mangime", "  mais "))
        assertEquals("Mangime", feedMovementName(" Mangime ", ""))
        assertEquals("Mangime", feedProductName("Mangime Mais", "mais"))
        assertEquals("Mangime bio", feedProductName("Mangime bio Mais", "MAIS"))
        assertEquals("Mangime", feedProductName("Mangime", "mais"))
    }

    /** Verifies that movement titles categories and filters work. */
    @Test
    fun movementTitlesCategoriesAndFiltersWork() {
        assertTrue(defaultIncome(MovementCategory.EGGS))
        assertTrue(defaultIncome(MovementCategory.MEAT))
        assertTrue(defaultIncome(MovementCategory.CHICKEN))
        assertFalse(defaultIncome(MovementCategory.FEED))
        assertFalse(defaultIncome(MovementCategory.OTHER))
        assertTrue(defaultIsKg(MovementCategory.MEAT))
        assertTrue(defaultIsKg(MovementCategory.FEED))
        assertFalse(defaultIsKg(MovementCategory.EGGS))

        val assigned = listOf(
            Movement(id = 10, category = MovementCategory.MEAT, name = "A", chickenId = 5),
            Movement(id = 11, category = MovementCategory.CHICKEN, name = "B", chickenId = 6),
            Movement(id = 12, category = MovementCategory.EGGS, name = "Uova"),
        )
        assertEquals(setOf(5L, 6L), assignedChickenIds(assigned))
        assertEquals(setOf(6L), assignedChickenIds(assigned, excludeMovementId = 10))
        assertEquals(emptySet<Long>(), assignedChickenIds(emptyList()))

        val eggs = Movement(id = 1, category = MovementCategory.EGGS, name = "Uova", amountCents = 500, date = 10)
        val feed = Movement(id = 2, category = MovementCategory.FEED, name = "Mangime", amountCents = -1200, date = 11)
        val zero = Movement(id = 3, category = MovementCategory.OTHER, name = "Regalo", amountCents = 0, date = 12)
        assertEquals("Vend. Uova", movementDisplayName(eggs, "Vend.", "Acq."))
        assertEquals("Acq. Mangime", movementDisplayName(feed, "Vend.", "Acq."))
        assertEquals("Regalo", movementDisplayName(zero, "Vend.", "Acq."))

        val titleOf = { m: Movement -> movementDisplayName(m, "Vend.", "Acq.") }
        val all = listOf(eggs, feed, zero)
        assertEquals(500L, movementTotals(all).incomeCents)
        assertEquals(1200L, movementTotals(all).expenseCents)
        assertEquals(0L, movementTotals(emptyList()).incomeCents)
        assertEquals(0L, movementTotals(emptyList()).expenseCents)
        assertEquals(listOf(1L), filterMovements(all, MovementFilters(type = MovementTypeFilter.INCOME), "", titleOf).movements.map { it.id })
        assertEquals(listOf(2L), filterMovements(all, MovementFilters(type = MovementTypeFilter.EXPENSE), "", titleOf).movements.map { it.id })
        assertEquals(listOf(1L, 3L), filterMovements(all, MovementFilters(maxAbsCents = 600), "", titleOf).movements.map { it.id })
        assertEquals(listOf(2L), filterMovements(all, MovementFilters(minAbsCents = 600), "", titleOf).movements.map { it.id })
        assertEquals(listOf(2L), filterMovements(all, MovementFilters(categories = setOf(MovementCategory.FEED)), "", titleOf).movements.map { it.id })
        assertEquals(listOf(1L), filterMovements(all, MovementFilters(), "uova", titleOf).movements.map { it.id })

        val labels = { c: MovementCategory -> c.name }
        assertEquals(listOf(3L, 2L, 1L), sortMovements(all, MovementSortBy.DATE, false, titleOf, labels).map { it.id })
        assertEquals(listOf(2L, 3L, 1L), sortMovements(all, MovementSortBy.NAME, true, titleOf, labels).map { it.id })
        assertEquals(listOf(1L, 2L, 3L), sortMovements(all, MovementSortBy.CATEGORY, true, titleOf, labels).map { it.id })

        val filters = MovementFilters(
            MovementTypeFilter.INCOME,
            setOf(MovementCategory.EGGS),
            100,
            900,
            dateFrom = 5,
            dateTo = FILTER_FOLLOW_MAX_DAY,
        )
        assertEquals(filters, decodeMovementFilters(filters.encode()))
    }

    /** Verifies yearly reports: past years only, cumulative balances, category stats. */
    @Test
    fun movementYearReportsSummarizePastYears() {
        val d = { y: Int, m: Int, day: Int -> LocalDate.of(y, m, day).toEpochDay() }
        val list = listOf(
            Movement(id = 1, category = MovementCategory.EGGS, name = "Uova", amountCents = 500, date = d(2023, 5, 1)),
            Movement(id = 2, category = MovementCategory.FEED, name = "Mangime", amountCents = -1200, date = d(2023, 6, 1)),
            Movement(id = 3, category = MovementCategory.EGGS, name = "Uova", amountCents = 700, date = d(2024, 1, 10)),
            Movement(id = 4, category = MovementCategory.MEAT, name = "Carne", amountCents = 2000, date = d(2024, 3, 10)),
            Movement(id = 5, category = MovementCategory.OTHER, name = "Altro", amountCents = -300, date = d(2024, 4, 10)),
            Movement(id = 6, category = MovementCategory.EGGS, name = "Uova", amountCents = 900, date = d(2025, 2, 1)),
        )
        val reports = movementYearReports(list, 2025)
        assertEquals(listOf(2024, 2023), reports.map { it.year })
        val y2024 = reports[0]
        assertEquals(-700L, y2024.initialBalanceCents)
        assertEquals(1700L, y2024.finalBalanceCents)
        assertEquals(500L, y2024.incomeInitialCents)
        assertEquals(3200L, y2024.incomeFinalCents)
        assertEquals(-1200L, y2024.expenseInitialCents)
        assertEquals(-1500L, y2024.expenseFinalCents)
        assertEquals(3, y2024.movementCount)
        assertEquals(listOf(3L, 4L, 5L), y2024.movements.map { it.id })
        assertEquals(
            listOf(
                YearCategorySummary(MovementCategory.EGGS, 1, 700),
                YearCategorySummary(MovementCategory.MEAT, 1, 2000),
                YearCategorySummary(MovementCategory.OTHER, 1, -300),
            ),
            y2024.categories,
        )
        val y2023 = reports[1]
        assertEquals(0L, y2023.initialBalanceCents)
        assertEquals(-700L, y2023.finalBalanceCents)
        assertEquals(0L, y2023.expenseInitialCents)
        assertEquals(0L, y2023.incomeInitialCents)
        assertEquals(emptyList<YearReport>(), movementYearReports(list, 2023))
    }

    /** Verifies that movement range bounds follow the list and its extremes. */
    @Test
    fun movementRangeBoundsFollowTheListAndItsExtremes() {
        val titleOf = { m: Movement -> movementDisplayName(m, "Vend.", "Acq.") }
        val eggs = Movement(id = 1, category = MovementCategory.EGGS, name = "Uova", amountCents = 500, date = 10)
        val feed = Movement(id = 2, category = MovementCategory.FEED, name = "Mangime", amountCents = -1200, date = 11)
        val meat = Movement(id = 3, category = MovementCategory.MEAT, name = "Pollo", amountCents = 3000, date = 20)
        val other = Movement(id = 4, category = MovementCategory.OTHER, name = "Altro", amountCents = -5000, date = 25)
        val base = listOf(eggs, feed, meat, other)

        // Applying a type filter recomputes both range bounds from the remaining list.
        val income = filterMovements(base, MovementFilters(type = MovementTypeFilter.INCOME), "", titleOf)
        assertEquals(500L, income.minAbsCents)
        assertEquals(3000L, income.maxAbsCents)
        assertEquals(10L, income.dateMin)
        assertEquals(20L, income.dateMax)
        assertEquals(listOf(1L, 3L), income.movements.map { it.id })

        // A max sitting on the old upper bound follows the new upper bound when the filter is removed.
        val atMax = filterMovements(
            base,
            MovementFilters(type = MovementTypeFilter.INCOME, maxAbsCents = 3000),
            "",
            titleOf,
        )
        assertEquals(null, atMax.filters.maxAbsCents)
        assertEquals(3000L, atMax.maxAbsCents)
        val widened = filterMovements(base, atMax.filters.copy(type = MovementTypeFilter.ALL), "", titleOf)
        assertEquals(5000L, widened.maxAbsCents)
        assertEquals(null, widened.filters.maxAbsCents)
        assertEquals(listOf(1L, 2L, 3L, 4L), widened.movements.map { it.id })

        // A concrete max inside the bounds stays put; a min below a raised bound follows the new min.
        val inside = filterMovements(base, MovementFilters(maxAbsCents = 2000), "", titleOf)
        assertEquals(2000L, inside.filters.maxAbsCents)
        val expense = filterMovements(
            base,
            MovementFilters(type = MovementTypeFilter.EXPENSE, minAbsCents = 1000),
            "",
            titleOf,
        )
        assertEquals(1200L, expense.minAbsCents)
        assertEquals(5000L, expense.maxAbsCents)
        assertEquals(null, expense.filters.minAbsCents)
        assertEquals(listOf(2L, 4L), expense.movements.map { it.id })
    }

    /** Verifies that movement period filter clamps and follows date bounds. */
    @Test
    fun movementPeriodFilterClampsAndFollowsDateBounds() {
        val titleOf = { m: Movement -> movementDisplayName(m, "Vend.", "Acq.") }
        val eggs = Movement(id = 1, category = MovementCategory.EGGS, name = "Uova", amountCents = 500, date = 10)
        val feed = Movement(id = 2, category = MovementCategory.FEED, name = "Mangime", amountCents = -1200, date = 11)
        val meat = Movement(id = 3, category = MovementCategory.MEAT, name = "Pollo", amountCents = 3000, date = 20)
        val base = listOf(eggs, feed, meat)

        val later = filterMovements(base, MovementFilters(dateFrom = 12), "", titleOf)
        assertEquals(10L, later.dateMin)
        assertEquals(20L, later.dateMax)
        assertEquals(12L, later.filters.dateFrom)
        assertEquals(listOf(3L), later.movements.map { it.id })

        // A range set on the current bounds becomes sentinels and follows the list when other filters change.
        val full = filterMovements(base, MovementFilters(dateFrom = 10, dateTo = 20), "", titleOf)
        assertEquals(FILTER_FOLLOW_MIN_DAY, full.filters.dateFrom)
        assertEquals(FILTER_FOLLOW_MAX_DAY, full.filters.dateTo)
        assertEquals(listOf(1L, 2L, 3L), full.movements.map { it.id })

        val narrowed = filterMovements(base, full.filters.copy(type = MovementTypeFilter.EXPENSE), "", titleOf)
        assertEquals(11L, narrowed.dateMin)
        assertEquals(11L, narrowed.dateMax)
        assertEquals(11L, resolveMovementFilterDay(narrowed.filters.dateFrom, narrowed.dateMin, narrowed.dateMax))
        assertEquals(listOf(2L), narrowed.movements.map { it.id })

        // Removing the type filter widens the bounds and the sentinels move with them.
        val widened = filterMovements(base, narrowed.filters.copy(type = MovementTypeFilter.ALL), "", titleOf)
        assertEquals(10L, widened.dateMin)
        assertEquals(20L, widened.dateMax)
        assertEquals(10L, resolveMovementFilterDay(widened.filters.dateFrom, widened.dateMin, widened.dateMax))
        assertEquals(20L, resolveMovementFilterDay(widened.filters.dateTo, widened.dateMin, widened.dateMax))
        assertEquals(listOf(1L, 2L, 3L), widened.movements.map { it.id })

        val limited = filterMovements(base, MovementFilters(dateTo = 11), "", titleOf)
        assertEquals(11L, limited.filters.dateTo)
        assertEquals(listOf(1L, 2L), limited.movements.map { it.id })
    }

    /** Verifies that hybrid trait names normalize and display. */
    @Test
    fun hybridTraitNamesNormalizeAndDisplay() {
        assertEquals("cresta a farfalla", normalizeHybridTrait("  Cresta   A Farfalla "))
        assertEquals("Cresta a farfalla", hybridTraitDisplay("CRESTA a farfalla"))
        assertEquals("", normalizeHybridTrait("   "))
    }

    /** Verifies that derived suggestions are normalized, deduplicated and sorted. */
    @Test
    fun suggestionsAreNormalizedDeduplicatedAndSorted() {
        assertEquals(
            listOf("mais", "mais bio"),
            normalizeSuggestions(listOf(" Mais ", "MAIS", "mais bio", "   "), ::normalizeFeedType),
        )
        assertEquals(
            listOf("cresta a farfalla", "piumaggio riccio"),
            normalizeSuggestions(
                listOf("Cresta A Farfalla", " piumaggio   riccio", "cresta  a farfalla"),
                ::normalizeHybridTrait,
            ),
        )
    }

    /** Verifies that compact euro omits zero decimals. */
    @Test
    fun compactEuroOmitsZeroDecimals() {
        assertEquals("10€", formatCompactEuro(1000))
        assertEquals("-4,3€", formatCompactEuro(-430))
        assertEquals("-4€", formatCompactEuro(-400))
        assertEquals("0€", formatCompactEuro(0))
        assertEquals("4,05€", formatCompactEuro(405))
        assertEquals("-0,05€", formatCompactEuro(-5))
    }

}