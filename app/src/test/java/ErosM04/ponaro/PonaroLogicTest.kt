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
import ErosM04.ponaro.data.ovenKeptPhotos
import ErosM04.ponaro.data.normalizeHybridTrait
import ErosM04.ponaro.data.parseEuroToCents
import ErosM04.ponaro.data.parseQuantity
import ErosM04.ponaro.data.photoDownloadFileName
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
import ErosM04.ponaro.util.sexMatchedAutoName
import ErosM04.ponaro.util.shortAgeLabel
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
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

    /** Verifies that downloaded chicken photos are named with name, photo number and date. */
    @Test
    fun downloadedPhotosUseChickenNameNumberAndDate() {
        val date = LocalDate.of(2026, 12, 28)
        assertEquals("Gallina_1_N2_2026-12-28.jpg", photoDownloadFileName("Gallina_1", 2, date, "jpg"))
        assertEquals("Nina_2_N1_2026-12-28.png", photoDownloadFileName("Nina/2", 1, date, ".png"))
    }

    /** Verifies that the oven keeps at least the main photo and at most all photos. */
    @Test
    fun ovenKeepsRequestedPhotosWithinBounds() {
        val photos = listOf("a.jpg", "b.jpg", "c.jpg")
        assertEquals(listOf("a.jpg"), ovenKeptPhotos(photos, 1))
        assertEquals(listOf("a.jpg", "b.jpg"), ovenKeptPhotos(photos, 2))
        assertEquals(photos, ovenKeptPhotos(photos, 99))
        assertEquals(listOf("a.jpg"), ovenKeptPhotos(photos, 0))
        assertEquals(emptyList<String>(), ovenKeptPhotos(emptyList(), 3))
    }

    /** Verifies that automatic names are renamed to the prefix matching the new sex. */
    @Test
    fun automaticNamesFollowSexChanges() {
        assertEquals("Gallina_12", sexMatchedAutoName("Gallo_12", Sex.FEMALE))
        assertEquals("Gallina_12", sexMatchedAutoName("Gallx_12", Sex.FEMALE))
        assertEquals("Gallo_3", sexMatchedAutoName("Gallina_3", Sex.MALE))
        assertEquals("Gallx_3", sexMatchedAutoName("Gallo_3", null))
        assertEquals(
            "Gallina_2",
            sexMatchedAutoName("Gallx_1", Sex.FEMALE, listOf("Gallina_1")),
        )
        assertEquals(
            "Gallina_3",
            sexMatchedAutoName("Gallx_1", Sex.FEMALE, listOf("Gallina_1", "Gallina_2")),
        )
        assertEquals(
            "Gallina_12",
            sexMatchedAutoName("Gallx_12", Sex.FEMALE, listOf("Gallina_1", "Gallina_3")),
        )
        assertNull(sexMatchedAutoName("Gallina_12", Sex.FEMALE))
        assertNull(sexMatchedAutoName("Nina_12", Sex.FEMALE))
        assertNull(sexMatchedAutoName("Gallo_abc", Sex.FEMALE))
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