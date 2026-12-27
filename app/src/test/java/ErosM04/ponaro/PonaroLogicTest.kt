package ErosM04.ponaro

import ErosM04.ponaro.data.BREED_NAME_MAX_CHARS
import androidx.exifinterface.media.ExifInterface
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
import ErosM04.ponaro.data.customCollisionBreedName
import ErosM04.ponaro.data.decodeMovementFilters
import ErosM04.ponaro.data.defaultIncome
import ErosM04.ponaro.data.defaultIsKg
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

/** JVM unit tests for the pure logic helpers used across the app. */
class PonaroLogicTest {

    /** Verifies that clutch name uses the month with most days. */
    @Test
    fun clutchNameUsesTheMonthWithMostDays() {
        val start = LocalDate.of(2026, 1, 20).toEpochDay()
        val end = LocalDate.of(2026, 2, 9).toEpochDay()
        assertEquals("Covata di Nina · Gennaio", clutchName("Nina", start, end, "Covata di %1\$s · %2\$s"))
    }

    /** Verifies that clutch name tie goes to the second month. */
    @Test
    fun clutchNameTieGoesToTheSecondMonth() {
        val start = LocalDate.of(2026, 1, 25).toEpochDay()
        val end = LocalDate.of(2026, 2, 7).toEpochDay() // 7 days in each month
        assertEquals("Covata di Nina · Febbraio", clutchName("Nina", start, end, "Covata di %1\$s · %2\$s"))
    }

    /** Verifies that clutch end defaults to 21 days. */
    @Test
    fun clutchEndDefaultsTo21Days() {
        assertEquals(100L + 20, clutchEnd(100L, null))
        assertEquals(120L, clutchEnd(100L, 120L))
    }

    /** Verifies that automatic names use the first free number. */
    @Test
    fun automaticNamesUseTheFirstFreeNumber() {
        assertEquals("Gallo_2", generateChickenName(Sex.MALE, listOf("Gallo_1", "Gallo_3", "Gallina_1")))
        assertEquals("Gallina_2", generateChickenName(Sex.FEMALE, listOf("Gallina_1", "Gallo_2")))
        assertEquals("Gallx_1", generateChickenName(null, emptyList()))
    }

    /** Verifies that short age rounds months after mid month. */
    @Test
    fun shortAgeRoundsMonthsAfterMidMonth() {
        val birth = LocalDate.of(2024, 1, 1).toEpochDay()
        assertEquals("2A 4M", shortAgeLabel(birth, LocalDate.of(2026, 5, 10)))
        assertEquals("2A 5M", shortAgeLabel(birth, LocalDate.of(2026, 5, 20)))
        assertEquals("?", shortAgeLabel(null))
    }

    /** Verifies that exif orientations map to flip and rotation for all values. */
    @Test
    fun exifOrientationsMapToFlipAndRotationForAllValues() {
        val cases = mapOf(
            ExifInterface.ORIENTATION_UNDEFINED to ExifTransform(0, false),
            ExifInterface.ORIENTATION_NORMAL to ExifTransform(0, false),
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL to ExifTransform(0, true),
            ExifInterface.ORIENTATION_ROTATE_180 to ExifTransform(180, false),
            ExifInterface.ORIENTATION_FLIP_VERTICAL to ExifTransform(180, true),
            ExifInterface.ORIENTATION_TRANSPOSE to ExifTransform(270, true),
            ExifInterface.ORIENTATION_ROTATE_90 to ExifTransform(90, false),
            ExifInterface.ORIENTATION_TRANSVERSE to ExifTransform(90, true),
            ExifInterface.ORIENTATION_ROTATE_270 to ExifTransform(270, false),
            99 to ExifTransform(0, false),
        )
        cases.forEach { (orientation, expected) ->
            assertEquals("orientation $orientation", expected, exifTransform(orientation))
        }
    }

    /** Verifies that thumbnail side follows screen width with a 600 floor. */
    @Test
    fun thumbnailSideFollowsScreenWidthWithA600Floor() {
        assertEquals(600, PhotoStore.thumbnailSidePx(720))
        assertEquals(600, PhotoStore.thumbnailSidePx(1080))
        assertEquals(720, PhotoStore.thumbnailSidePx(1440))
        assertEquals(1200, PhotoStore.thumbnailSidePx(3000))
    }

    /** Verifies that moving an item reorders the list and ignores invalid indexes. */
    @Test
    fun movingAnItemReordersTheListAndIgnoresInvalidIndexes() {
        val photos = listOf("a", "b", "c")
        assertEquals(listOf("b", "a", "c"), photos.withItemMoved(0, 1))
        assertEquals(listOf("a", "c", "b"), photos.withItemMoved(2, 1))
        assertEquals(photos, photos.withItemMoved(0, -1))
        assertEquals(photos, photos.withItemMoved(2, 3))
    }

    /** Verifies that newer versions compare numerically and ignore the tag prefix. */
    @Test
    fun newerVersionsCompareNumericallyAndIgnoreTheTagPrefix() {
        assertTrue(isNewerVersion("v0.2.0", "0.1.0"))
        assertTrue(isNewerVersion("0.10.0", "0.9.9"))
        assertFalse(isNewerVersion("v0.1.0", "0.1.0"))
        assertFalse(isNewerVersion("1.0.0-beta", "1.0.0"))
    }

    /** Verifies that pinned zones come first in pin order and the others keep their order. */
    @Test
    fun pinnedZonesComeFirstInPinOrderAndTheOthersKeepTheirOrder() {
        val unpinned = Zone(id = 1, name = "A")
        val pinnedLater = Zone(id = 2, name = "B", pinned = true, pinOrder = 5)
        val pinnedFirst = Zone(id = 3, name = "C", pinned = true, pinOrder = 2)
        assertEquals(
            listOf(pinnedFirst, pinnedLater, unpinned),
            listOf(pinnedLater, unpinned, pinnedFirst).sortedWith(pinnedZonesFirst { it }),
        )
        // "Senza zona" can't be pinned and stays after the real zones.
        assertEquals(
            listOf(pinnedLater, unpinned, null),
            listOf<Zone?>(unpinned, null, pinnedLater).sortedWith(pinnedZonesFirst { it }),
        )
    }

    /** Verifies that limit text caps input and reports the limit. */
    @Test
    fun limitTextCapsInputAndReportsTheLimit() {
        var value = ""
        var hits = 0
        limitText("abc", 5, { value = it }) { hits++ }
        assertEquals("abc", value)
        assertEquals(0, hits)
        limitText("abcdef", 5, { value = it }) { hits++ }
        assertEquals("abcde", value)
        assertEquals(1, hits)
    }

    /** Verifies that custom breed collision gets suffix and stays within the name limit. */
    @Test
    fun customBreedCollisionGetsSuffixAndStaysWithinTheNameLimit() {
        assertEquals(50, BREED_NAME_MAX_CHARS)
        assertEquals("Livorno custom", customCollisionBreedName("Livorno"))
        val longName = "x".repeat(BREED_NAME_MAX_CHARS)
        val renamed = customCollisionBreedName(longName)
        assertEquals(BREED_NAME_MAX_CHARS, renamed.length)
        assertEquals("x".repeat(43) + " custom", renamed)
        assertEquals("Livorno_1", breedNameWithSuffix("Livorno", "_1"))
        val numbered = breedNameWithSuffix(longName, "_1")
        assertEquals(BREED_NAME_MAX_CHARS, numbered.length)
        assertEquals("x".repeat(48) + "_1", numbered)
    }

    /** Verifies that editing a clutch changes chick birth days only when the effective end day changes. */
    @Test
    fun clutchEditChangesChickBirthDaysOnlyWhenEffectiveEndChanges() {
        val original = Clutch(id = 1, henId = 2, startDay = 100, endDay = null)
        assertFalse(clutchBirthDayChanged(original, original.copy(eggs = 5)))
        assertFalse(clutchBirthDayChanged(original, original.copy(endDay = 120)))
        assertTrue(clutchBirthDayChanged(original, original.copy(startDay = 101)))
        assertTrue(clutchBirthDayChanged(original, original.copy(endDay = 121)))
        assertFalse(
            clutchBirthDayChanged(
                original.copy(endDay = 130),
                original.copy(startDay = 110, endDay = 130),
            ),
        )
    }

    /** Verifies that only chickens whose departure is before the new birth day are selected. */
    @Test
    fun chickensWithDepartureBeforeFiltersOnlyDepartedChickens() {
        val base = listOf(
            chicken(1, Sex.FEMALE, LocalDate.of(2026, 5, 1), birthMonths = 12).copy(deathDate = 100),
            chicken(2, Sex.FEMALE, LocalDate.of(2026, 5, 1), birthMonths = 12).copy(deathDate = 110),
            chicken(3, Sex.FEMALE, LocalDate.of(2026, 5, 1), birthMonths = 12).copy(deathDate = null),
        )
        assertEquals(listOf(1L), chickensWithDepartureBefore(base, 105).map { it.id })
        assertEquals(emptyList<Long>(), chickensWithDepartureBefore(base, 100).map { it.id })
        assertEquals(listOf(1L, 2L), chickensWithDepartureBefore(base, 111).map { it.id })
    }

    /** Verifies that adding a chicken to a full clutch increments its chick count by one. */
    @Test
    fun fullClutchGrowsByOneWhenAddingAChicken() {
        val full = Clutch(id = 1, henId = 2, startDay = 100, chicks = 2)
        assertEquals(3, clutchChicksAfterAdding(full, 2))
        assertEquals(3, clutchChicksAfterAdding(full, 3))
        assertEquals(null, clutchChicksAfterAdding(full, 1))
        assertEquals(null, clutchChicksAfterAdding(full.copy(chicks = null), 5))
        assertEquals(1, clutchChicksAfterAdding(full.copy(chicks = 0), 0))
    }

    /** Verifies that the age label change is detected only when the short age text differs. */
    @Test
    fun ageLabelChangedOnlyWhenShortAgeTextDiffers() {
        val today = LocalDate.of(2026, 5, 1)
        val oneMonth = today.minusMonths(1).toEpochDay()
        val twoMonths = today.minusMonths(2).toEpochDay()
        assertFalse(ageLabelChanged(oneMonth, oneMonth + 1, today))
        assertTrue(ageLabelChanged(oneMonth, twoMonths, today))
        assertTrue(ageLabelChanged(null, twoMonths, today))
        assertFalse(ageLabelChanged(null, null, today))
    }

    /** Verifies that clutch is full when associated chickens reach chicks. */
    @Test
    fun clutchIsFullWhenAssociatedChickensReachChicks() {
        assertFalse(clutchIsFull(null, 5))
        assertFalse(clutchIsFull(3, 2))
        assertTrue(clutchIsFull(3, 3))
        assertTrue(clutchIsFull(3, 4))
        assertTrue(clutchIsFull(0, 0))
    }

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

    /** Verifies that filters match sex eggs zone clutches breed and characteristics. */
    @Test
    fun filtersMatchSexEggsZoneClutchesBreedAndCharacteristics() {
        val today = LocalDate.of(2026, 5, 1)
        val old = chicken(1, Sex.FEMALE, today, birthMonths = 36, laysEggs = true, breedId = 10, zoneId = 1)
            .copy(ovaiola = true, ornamentale = false)
        val mid = chicken(2, Sex.FEMALE, today, birthMonths = 29, breedId = 10, zoneId = 2)
            .copy(nana = true)
        val young = chicken(3, Sex.MALE, today, birthMonths = 5)
        val noAge = chicken(4, null, today, birthMonths = null, breedId = 20, zoneId = 1)
        val base = listOf(old, mid, young, noAge)
        val counts = mapOf(1L to 3, 2L to 1, 3L to 0, 4L to 2)

        /** Returns the ids of the chickens matching [filters] in display order. */
        fun ids(filters: ChickenFilters): List<Long> =
            filterChickens(base, filters, counts, today).chickens.map { it.id }

        assertEquals(listOf(1L, 2L, 3L, 4L), ids(ChickenFilters()))
        assertEquals(listOf(1L, 2L), ids(ChickenFilters(sex = SexFilter.FEMALE)))
        assertEquals(listOf(4L), ids(ChickenFilters(sex = SexFilter.UNKNOWN)))
        assertEquals(listOf(1L), ids(ChickenFilters(laysEggs = true)))
        assertEquals(listOf(2L), ids(ChickenFilters(zoneId = 2)))
        assertEquals(listOf(3L), ids(ChickenFilters(zoneId = FILTER_NO_ID)))
        assertEquals(listOf(1L, 4L), ids(ChickenFilters(minClutches = 2)))
        assertEquals(listOf(3L), ids(ChickenFilters(breedId = FILTER_NO_ID)))
        assertEquals(listOf(1L), ids(ChickenFilters(ovaiola = TriFilter.YES)))
        assertEquals(listOf(2L), ids(ChickenFilters(nana = TriFilter.YES)))
        assertEquals(listOf(1L), ids(ChickenFilters(ornamentale = TriFilter.NO)))
        assertEquals(listOf(1L, 2L, 3L, 4L), ids(ChickenFilters(gigante = TriFilter.UNKNOWN)))
    }

    /** Verifies that ancestry filters match either field and ignore the order when both are set. */
    @Test
    fun ancestryFilterChecksBothFieldsAndIsOrderIndependent() {
        val today = LocalDate.of(2026, 5, 1)
        val pure = chicken(1, Sex.FEMALE, today, birthMonths = 12)
            .copy(ancestry1Id = 10, ancestry2Id = null)
        val hybridA = chicken(2, Sex.FEMALE, today, birthMonths = 12)
            .copy(ancestry1Id = 30, ancestry2Id = 10)
        val hybridB = chicken(3, Sex.FEMALE, today, birthMonths = 12)
            .copy(ancestry1Id = 10, ancestry2Id = 30)
        val other = chicken(4, Sex.FEMALE, today, birthMonths = 12)
            .copy(ancestry1Id = 20, ancestry2Id = 30)
        val base = listOf(pure, hybridA, hybridB, other)

        /** Returns the ids of the chickens matching [filters]. */
        fun ids(filters: ChickenFilters): List<Long> =
            filterChickens(base, filters, today = today).chickens.map { it.id }

        assertEquals(listOf(1L, 2L, 3L), ids(ChickenFilters(ancestry1Id = 10)))
        assertEquals(listOf(2L, 3L), ids(ChickenFilters(ancestry1Id = 30, ancestry2Id = 10)))
        assertEquals(listOf(2L, 3L), ids(ChickenFilters(ancestry1Id = 10, ancestry2Id = 30)))
        assertEquals(listOf(1L, 2L, 3L), ids(ChickenFilters(ancestry1Id = 10, ancestry2Id = 10)))

        val normalized = filterChickens(base, ChickenFilters(ancestry2Id = 10), today = today)
        assertEquals(null, normalized.filters.ancestry2Id)
        assertEquals(listOf(1L, 2L, 3L, 4L), normalized.chickens.map { it.id })
        assertTrue(ChickenFilters(ancestry1Id = 10).isActive)
    }

    /** Verifies that a normal breed acts as first ancestry while hybrids use their explicit ancestries. */
    @Test
    fun firstAncestryFilterUsesBreedUnlessItIsHybrid() {
        val today = LocalDate.of(2026, 5, 1)
        val breeds = mapOf(
            10L to Breed(id = 10, name = "Serama"),
            30L to Breed(id = 30, name = "Ibrido", isHybrid = true),
            40L to Breed(id = 40, name = "Padovana"),
        )
        val pure = chicken(1, Sex.FEMALE, today, birthMonths = 12, breedId = 10)
            .copy(ancestry1Id = null, ancestry2Id = null)
        val hybrid = chicken(2, Sex.FEMALE, today, birthMonths = 12, breedId = 30)
            .copy(ancestry1Id = 40, ancestry2Id = 10)
        val base = listOf(pure, hybrid)

        /** Returns the ids of the chickens matching [filters] with breed info. */
        fun ids(filters: ChickenFilters): List<Long> =
            filterChickens(base, filters, today = today, breeds = breeds).chickens.map { it.id }

        assertEquals(listOf(1L, 2L), ids(ChickenFilters(ancestry1Id = 10)))
        assertEquals(listOf(2L), ids(ChickenFilters(ancestry1Id = 10, ancestry2Id = 40)))
        assertEquals(emptyList<Long>(), ids(ChickenFilters(ancestry1Id = 30)))
    }

    /** Verifies that age filter treats missing birth date as zero months. */
    @Test
    fun ageFilterTreatsMissingBirthDateAsZeroMonths() {
        val today = LocalDate.of(2026, 5, 1)
        val base = listOf(
            chicken(1, Sex.FEMALE, today, birthMonths = 36),
            chicken(2, Sex.FEMALE, today, birthMonths = 5),
            chicken(3, Sex.MALE, today, birthMonths = null),
        )

        assertEquals(0, ageInMonths(null, today))
        assertEquals("2A 4M", monthsLabel(28))

        val raisedMin = filterChickens(base, ChickenFilters(ageMinMonths = 1), today = today)
        assertEquals(listOf(1L, 2L), raisedMin.chickens.map { it.id })
        // Age bounds ignore the age filter itself, so it can always be widened again.
        assertEquals(36, raisedMin.bounds.ageMaxMonths)

        val capped = filterChickens(base, ChickenFilters(ageMaxMonths = 10), today = today)
        assertEquals(listOf(2L, 3L), capped.chickens.map { it.id })
    }

    /** Verifies that range filters clamp to the new bounds when other filters shrink the list. */
    @Test
    fun rangeFiltersClampToTheNewBoundsWhenOtherFiltersShrinkTheList() {
        val today = LocalDate.of(2026, 5, 1)
        val old = chicken(1, Sex.FEMALE, today, birthMonths = 36, zoneId = 1)
        val mid = chicken(2, Sex.FEMALE, today, birthMonths = 29, zoneId = 2)
        val young = chicken(3, Sex.MALE, today, birthMonths = 5, zoneId = 2)
        val base = listOf(old, mid, young)

        // Zone 2 drops the 36-month chicken, so the age max goes from 36 to 29.
        val clamped = filterChickens(
            base,
            ChickenFilters(zoneId = 2, ageMinMonths = 10, ageMaxMonths = 36),
            today = today,
        )
        assertEquals(29, clamped.bounds.ageMaxMonths)
        assertEquals(null, clamped.filters.ageMaxMonths)

        // A previously chosen max below the new bound is left alone.
        val kept = filterChickens(
            base,
            ChickenFilters(zoneId = 2, ageMaxMonths = 20),
            today = today,
        )
        assertEquals(29, kept.bounds.ageMaxMonths)
        assertEquals(20, kept.filters.ageMaxMonths)
        assertEquals(listOf(3L), kept.chickens.map { it.id })

        // Birth date range bounds follow the filtered list and clamp the chosen dates.
        val midBirth = mid.birthDate!!
        val youngBirth = young.birthDate!!
        val dated = filterChickens(
            base,
            ChickenFilters(
                zoneId = 2,
                birthFrom = old.birthDate,
                birthTo = youngBirth,
            ),
            today = today,
        )
        assertEquals(midBirth, dated.bounds.birthMin)
        assertEquals(youngBirth, dated.bounds.birthMax)
        assertEquals(midBirth, dated.filters.birthFrom)
        assertEquals(youngBirth, dated.filters.birthTo)
        assertEquals(listOf(2L, 3L), dated.chickens.map { it.id })
    }

    /** Verifies that age at the current maximum follows later changes and full range is inactive. */
    @Test
    fun ageAtTheCurrentMaximumFollowsLaterChangesAndFullRangeIsInactive() {
        val today = LocalDate.of(2026, 5, 1)
        val base = listOf(
            chicken(1, Sex.FEMALE, today, birthMonths = 36, zoneId = 1),
            chicken(2, Sex.FEMALE, today, birthMonths = 29, zoneId = 2),
            chicken(3, Sex.MALE, today, birthMonths = 5, zoneId = 2),
        )

        // Moving the spring back to the full range restores the "no filter" state.
        val full = filterChickens(base, ChickenFilters(ageMinMonths = 0, ageMaxMonths = 36), today = today)
        assertEquals(null, full.filters.ageMinMonths)
        assertEquals(null, full.filters.ageMaxMonths)
        assertFalse(full.filters.isActive)

        // Any concrete minimum at 0 follows the minimum again (0 months).
        val minAtZero = filterChickens(base, ChickenFilters(ageMinMonths = 0), today = today)
        assertEquals(null, minAtZero.filters.ageMinMonths)
        assertFalse(minAtZero.filters.isActive)

        // With a smaller list the max sits at 29; removing the zone filter raises it to 36 and must be followed.
        val narrowed = filterChickens(
            base,
            ChickenFilters(zoneId = 2, ageMinMonths = 10, ageMaxMonths = 29),
            today = today,
        )
        assertEquals(29, narrowed.bounds.ageMaxMonths)
        assertEquals(null, narrowed.filters.ageMaxMonths)
        assertTrue(narrowed.filters.isActive)
        val widened = filterChickens(base, narrowed.filters.copy(zoneId = null), today = today)
        assertEquals(36, widened.bounds.ageMaxMonths)
        assertEquals(null, widened.filters.ageMaxMonths)
    }

    /** Verifies that departure range only applies for oven and range filters round trip. */
    @Test
    fun departureRangeOnlyAppliesForOvenAndRangeFiltersRoundTrip() {
        val today = LocalDate.of(2026, 5, 1)
        val alive = chicken(1, Sex.FEMALE, today, birthMonths = 12)
        val departed = chicken(2, Sex.MALE, today, birthMonths = 8)
            .copy(inOven = true, deathDate = today.minusDays(2).toEpochDay())
        val base = listOf(alive, departed)
        val filters = ChickenFilters(
            sex = SexFilter.MALE,
            laysEggs = false,
            zoneId = 2,
            minClutches = 1,
            breedId = 3,
            ancestry1Id = 4,
            ancestry2Id = 5,
            ovaiola = TriFilter.NO,
            carne = TriFilter.YES,
            ornamentale = TriFilter.UNKNOWN,
            nana = TriFilter.NO,
            gigante = TriFilter.YES,
            ageMinMonths = 4,
            ageMaxMonths = 20,
            birthFrom = 100,
            birthTo = 200,
            deathFrom = 300,
            deathTo = 400,
        )

        assertEquals(filters, decodeChickenFilters(filters.encode()))
        assertEquals(
            listOf(1L, 2L),
            filterChickens(
                base,
                ChickenFilters(deathFrom = today.toEpochDay()),
                today = today,
                includeDeath = false,
            ).chickens.map { it.id },
        )
        val oven = filterChickens(
            base,
            ChickenFilters(deathFrom = today.minusDays(3).toEpochDay()),
            today = today,
            includeDeath = true,
        )
        assertEquals(listOf(2L), oven.chickens.map { it.id })
        assertEquals(departed.deathDate, oven.bounds.deathMin)
        assertEquals(departed.deathDate, oven.bounds.deathMax)
    }

    /** Verifies that departure range follows its min and max bounds. */
    @Test
    fun departureRangeFollowsItsMinAndMaxBounds() {
        val today = LocalDate.of(2026, 5, 1)
        val base = listOf(
            chicken(1, Sex.FEMALE, today, birthMonths = 12).copy(deathDate = 10L),
            chicken(2, Sex.FEMALE, today, birthMonths = 12).copy(deathDate = 20L),
            chicken(3, Sex.FEMALE, today, birthMonths = 12).copy(deathDate = 30L),
        )
        val counts = mapOf(2L to 1, 3L to 1)

        // With only hens 2 and 3 the bounds are 20..30; the chosen min/max become follow sentinels.
        val narrowed = filterChickens(
            base,
            ChickenFilters(minClutches = 1, deathFrom = 10L, deathTo = 30L),
            counts,
            today,
            includeDeath = true,
        )
        assertEquals(listOf(2L, 3L), narrowed.chickens.map { it.id })
        assertEquals(20L, narrowed.bounds.deathMin)
        assertEquals(30L, narrowed.bounds.deathMax)
        assertEquals(FILTER_FOLLOW_MIN_DAY, narrowed.filters.deathFrom)
        assertEquals(FILTER_FOLLOW_MAX_DAY, narrowed.filters.deathTo)

        // Removing the clutch filter widens the bounds back to 10..30 and the sentinels follow them.
        val widened = filterChickens(
            base,
            narrowed.filters.copy(minClutches = 0),
            counts,
            today,
            includeDeath = true,
        )
        assertEquals(10L, widened.bounds.deathMin)
        assertEquals(30L, widened.bounds.deathMax)
        assertEquals(listOf(1L, 2L, 3L), widened.chickens.map { it.id })
        assertEquals(FILTER_FOLLOW_MIN_DAY, widened.filters.deathFrom)
        assertEquals(FILTER_FOLLOW_MAX_DAY, widened.filters.deathTo)

        // A concrete date inside the bounds is kept as-is; clearing stays cleared.
        val inside = filterChickens(
            base,
            ChickenFilters(deathFrom = 20L, deathTo = 29L),
            today = today,
            includeDeath = true,
        )
        assertEquals(20L, inside.filters.deathFrom)
        assertEquals(29L, inside.filters.deathTo)
        assertEquals(listOf(2L), inside.chickens.map { it.id })

        val home = filterChickens(
            base,
            ChickenFilters(deathFrom = FILTER_FOLLOW_MIN_DAY, deathTo = FILTER_FOLLOW_MAX_DAY),
            today = today,
            includeDeath = false,
        )
        assertEquals(null, home.filters.deathFrom)
        assertEquals(null, home.filters.deathTo)
        assertEquals(listOf(1L, 2L, 3L), home.chickens.map { it.id })
    }

    /** Builds a chicken fixture with a birth date relative to [today]. */
    private fun chicken(
        id: Long,
        sex: Sex?,
        today: LocalDate,
        birthMonths: Int?,
        laysEggs: Boolean = false,
        breedId: Long? = null,
        zoneId: Long? = null,
    ) = Chicken(
        id = id,
        name = "C$id",
        sex = sex,
        birthDate = birthMonths?.let { today.minusMonths(it.toLong()).toEpochDay() },
        laysEggs = laysEggs,
        breedId = breedId,
        zoneId = zoneId,
    )

    /** Verifies that release notes split headings bullets and keep only filled sections. */
    @Test
    fun releaseNotesSplitHeadingsBulletsAndKeepOnlyFilledSections() {
        val body = """
            ## Cards Against Humanity - v1.0.0

            ### Funzionalità
            Prosa ignorata prima dell'elenco
            - Riscritto il codice da capo
            - Gestione **interna** dell'apk
            Prosa ignorata dopo l'elenco

            ### Modifiche
            - Ridisegnati tutti gli elementi grafici e i banner

            ### Bug fixes
            - Risolto errore nel [calcolo](https://example.com) del punteggio
        """.trimIndent()
        val sections = parseReleaseNotes(body, "Novità")
        assertEquals(listOf("Funzionalità", "Modifiche", "Bug fixes"), sections.map { it.title })
        assertEquals(listOf("Riscritto il codice da capo", "Gestione interna dell'apk"), sections[0].items.map { it.text })
        assertEquals("Risolto errore nel calcolo del punteggio", sections[2].items[0].text)
        assertEquals(
            listOf(
                NoteSpan("Gestione "),
                NoteSpan("interna", bold = true),
                NoteSpan(" dell'apk"),
            ),
            sections[0].items[1].spans,
        )
    }

    /** Verifies that release notes recognize bold italic and code. */
    @Test
    fun releaseNotesRecognizeBoldItalicAndCode() {
        val item = parseReleaseNotes("- **Forte** e *corsivo* con `codice` e ``cod`ice``", "Novita").single().items.single()
        assertEquals("Forte e corsivo con codice e cod`ice", item.text)
        assertEquals(
            listOf(
                NoteSpan("Forte", bold = true),
                NoteSpan(" e "),
                NoteSpan("corsivo", italic = true),
                NoteSpan(" con "),
                NoteSpan("codice", code = true),
                NoteSpan(" e "),
                NoteSpan("cod`ice", code = true),
            ),
            item.spans,
        )
        assertEquals(listOf(NoteSpan("2 * 3 non e corsivo")), parseNoteSpans("2 * 3 non e corsivo"))
    }

    /** Verifies that hybrid trait names normalize and display. */
    @Test
    fun hybridTraitNamesNormalizeAndDisplay() {
        assertEquals("cresta a farfalla", normalizeHybridTrait("  Cresta   A Farfalla "))
        assertEquals("Cresta a farfalla", hybridTraitDisplay("CRESTA a farfalla"))
        assertEquals("", normalizeHybridTrait("   "))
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

    /** Verifies that release notes drop the title when real sections use level three. */
    @Test
    fun releaseNotesDropTheTitleWhenRealSectionsUseLevelThree() {
        val body = """
            ## Ponaro - v0.1.0
            Android app per tenere traccia delle galline.

            ### Funzionalità
            - Gestione di galline e galli
        """.trimIndent()
        val sections = parseReleaseNotes(body, "Novità")
        assertEquals(listOf("Funzionalità"), sections.map { it.title })
    }

    /** Verifies that merge name keys ignore case and surrounding spaces. */
    @Test
    fun mergeNameKeyTrimsAndIgnoresCase() {
        assertEquals("zona principale", mergeNameKey("  Zona Principale "))
        assertEquals("marans", mergeNameKey("MARANS"))
    }

    /** Verifies that merged ids resolve remapped references and keep unmapped ones null. */
    @Test
    fun mergeIdMapResolvesLinkedAndMissingIds() {
        val ids = MergeIdMap()
        ids.link(3, 10)
        assertEquals(10L, ids.resolve(3))
        assertEquals(null, ids.resolve(4))
        assertEquals(null, ids.resolve(null))
    }

    /** Verifies that merged ancestries are remapped and a repeated second ancestry is dropped. */
    @Test
    fun importedAncestryDropsDuplicateSecondValue() {
        val ids = MergeIdMap()
        ids.link(1, 11)
        ids.link(2, 22)
        assertEquals(11L to 22L, resolveImportedAncestry(1, 2, ids))
        assertEquals(11L to null, resolveImportedAncestry(1, 1, ids))
        assertEquals(null to null, resolveImportedAncestry(7, null, ids))
    }
}
