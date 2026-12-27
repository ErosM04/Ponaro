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

/** JVM unit tests for backup merge rules. */
class BackupMergeTest {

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