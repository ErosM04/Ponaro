package ErosM04.ponaro

import ErosM04.ponaro.data.Chicken
import ErosM04.ponaro.data.Clutch
import ErosM04.ponaro.data.ClutchSortBy
import ErosM04.ponaro.ui.clutches.ClutchGroup
import ErosM04.ponaro.ui.clutches.sortClutchGroups
import org.junit.Assert.assertEquals
import org.junit.Test

/** JVM tests for the Covate group sorting criteria. */
class ClutchSortingTest {
    private val anna = Chicken(id = 1, name = "Anna", birthDate = 100)
    private val bella = Chicken(id = 2, name = "Bella", birthDate = 50)
    private val carla = Chicken(id = 3, name = "Carla", birthDate = null)

    /** Anna's latest clutch starts on 10 (ends 30), Bella's starts on 20 (default end 40), Carla's ends 50. */
    private val groups = listOf(
        ClutchGroup(
            anna,
            listOf(
                Clutch(id = 2, henId = 1, startDay = 5, endDay = 6),
                Clutch(id = 1, henId = 1, startDay = 10, endDay = 30),
            ),
        ),
        ClutchGroup(bella, listOf(Clutch(id = 3, henId = 2, startDay = 20))),
        ClutchGroup(carla, listOf(Clutch(id = 4, henId = 3, startDay = 15, endDay = 50))),
    )

    /** Returns the hen ids of sorted groups. */
    private fun ids(sortBy: ClutchSortBy, ascending: Boolean): List<Long> =
        sortClutchGroups(groups, sortBy, ascending).map { it.hen!!.id }

    /** Verifies sorting by hen name in both directions. */
    @Test
    fun sortsByName() {
        assertEquals(listOf(1L, 2L, 3L), ids(ClutchSortBy.NAME, true))
        assertEquals(listOf(3L, 2L, 1L), ids(ClutchSortBy.NAME, false))
    }

    /** Verifies sorting by hen birth date, with unknown dates last when ascending. */
    @Test
    fun sortsByHenBirthDate() {
        assertEquals(listOf(2L, 1L, 3L), ids(ClutchSortBy.HEN_BIRTH, true))
        assertEquals(listOf(3L, 1L, 2L), ids(ClutchSortBy.HEN_BIRTH, false))
    }

    /** Verifies sorting by the start date of the latest clutch, independent of list order. */
    @Test
    fun sortsByLatestClutchStart() {
        assertEquals(listOf(1L, 3L, 2L), ids(ClutchSortBy.LAST_START, true))
        assertEquals(listOf(2L, 3L, 1L), ids(ClutchSortBy.LAST_START, false))
    }

    /** Verifies sorting by the effective end date of the latest clutch, including the default 21 days. */
    @Test
    fun sortsByLatestClutchEnd() {
        assertEquals(listOf(1L, 2L, 3L), ids(ClutchSortBy.LAST_END, true))
        assertEquals(listOf(3L, 2L, 1L), ids(ClutchSortBy.LAST_END, false))
    }
}
