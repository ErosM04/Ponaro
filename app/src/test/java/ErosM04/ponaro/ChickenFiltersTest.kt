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

/** JVM unit tests for chicken filters. */
class ChickenFiltersTest {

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