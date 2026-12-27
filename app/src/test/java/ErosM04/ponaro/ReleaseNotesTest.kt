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

/** JVM unit tests for release notes parsing and formatting. */
class ReleaseNotesTest {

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

}