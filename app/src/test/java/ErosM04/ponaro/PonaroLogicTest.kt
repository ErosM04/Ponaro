package ErosM04.ponaro

import ErosM04.ponaro.data.PhotoStore
import ErosM04.ponaro.data.Sex
import ErosM04.ponaro.data.Zone
import ErosM04.ponaro.data.pinnedZonesFirst
import ErosM04.ponaro.ui.components.limitText
import ErosM04.ponaro.ui.edit.withItemMoved
import ErosM04.ponaro.update.isNewerVersion
import ErosM04.ponaro.update.parseReleaseNotes
import ErosM04.ponaro.util.clutchEnd
import ErosM04.ponaro.util.clutchName
import ErosM04.ponaro.util.generateChickenName
import ErosM04.ponaro.util.shortAgeLabel
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PonaroLogicTest {

    @Test
    fun clutchNameUsesTheMonthWithMostDays() {
        val start = LocalDate.of(2026, 1, 20).toEpochDay()
        val end = LocalDate.of(2026, 2, 9).toEpochDay()
        assertEquals("Covata di Nina · Gennaio", clutchName("Nina", start, end))
    }

    @Test
    fun clutchNameTieGoesToTheSecondMonth() {
        val start = LocalDate.of(2026, 1, 25).toEpochDay()
        val end = LocalDate.of(2026, 2, 7).toEpochDay() // 7 days in each month
        assertEquals("Covata di Nina · Febbraio", clutchName("Nina", start, end))
    }

    @Test
    fun clutchEndDefaultsTo21Days() {
        assertEquals(100L + 20, clutchEnd(100L, null))
        assertEquals(120L, clutchEnd(100L, 120L))
    }

    @Test
    fun automaticNamesUseTheFirstFreeNumber() {
        assertEquals("Gallo_2", generateChickenName(Sex.MALE, listOf("Gallo_1", "Gallo_3", "Gallina_1")))
        assertEquals("Gallina_2", generateChickenName(Sex.FEMALE, listOf("Gallina_1", "Gallo_2")))
        assertEquals("Gallx_1", generateChickenName(null, emptyList()))
    }

    @Test
    fun shortAgeRoundsMonthsAfterMidMonth() {
        val birth = LocalDate.of(2024, 1, 1).toEpochDay()
        assertEquals("2A 4M", shortAgeLabel(birth, LocalDate.of(2026, 5, 10)))
        assertEquals("2A 5M", shortAgeLabel(birth, LocalDate.of(2026, 5, 20)))
        assertEquals("?", shortAgeLabel(null))
    }

    @Test
    fun thumbnailSideFollowsScreenWidthWithA600Floor() {
        assertEquals(600, PhotoStore.thumbnailSidePx(720))
        assertEquals(600, PhotoStore.thumbnailSidePx(1080))
        assertEquals(720, PhotoStore.thumbnailSidePx(1440))
        assertEquals(1200, PhotoStore.thumbnailSidePx(3000))
    }

    @Test
    fun movingAnItemReordersTheListAndIgnoresInvalidIndexes() {
        val photos = listOf("a", "b", "c")
        assertEquals(listOf("b", "a", "c"), photos.withItemMoved(0, 1))
        assertEquals(listOf("a", "c", "b"), photos.withItemMoved(2, 1))
        assertEquals(photos, photos.withItemMoved(0, -1))
        assertEquals(photos, photos.withItemMoved(2, 3))
    }

    @Test
    fun newerVersionsCompareNumericallyAndIgnoreTheTagPrefix() {
        assertTrue(isNewerVersion("v0.2.0", "0.1.0"))
        assertTrue(isNewerVersion("0.10.0", "0.9.9"))
        assertFalse(isNewerVersion("v0.1.0", "0.1.0"))
        assertFalse(isNewerVersion("1.0.0-beta", "1.0.0"))
    }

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
        val sections = parseReleaseNotes(body)
        assertEquals(listOf("Funzionalità", "Modifiche", "Bug fixes"), sections.map { it.title })
        assertEquals(listOf("Riscritto il codice da capo", "Gestione interna dell'apk"), sections[0].items)
        assertEquals("Risolto errore nel calcolo del punteggio", sections[2].items[0])
    }

    @Test
    fun releaseNotesDropTheTitleWhenRealSectionsUseLevelThree() {
        val body = """
            ## Ponaro - v0.1.0
            Android app per tenere traccia delle galline.

            ### Funzionalità
            - Gestione di galline e galli
        """.trimIndent()
        val sections = parseReleaseNotes(body)
        assertEquals(listOf("Funzionalità"), sections.map { it.title })
    }
}
