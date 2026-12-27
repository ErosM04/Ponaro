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

/** JVM unit tests for chicken filter range bounds. */
class ChickenFiltersRangesTest {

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

}