package ErosM04.ponaro

import ErosM04.ponaro.util.naturalCompare
import ErosM04.ponaro.util.naturalNameComparator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** JVM tests for natural name ordering with whole numbers. */
class NaturalSortTest {

    /** Verifies that numbers embedded in names are compared by numeric value. */
    @Test
    fun namesSortNumbersAsWholeValues() {
        val names = listOf("Gallina_12", "Gallina_3", "Gallina_100", "Gallina_2")
        assertEquals(
            listOf("Gallina_2", "Gallina_3", "Gallina_12", "Gallina_100"),
            names.sortedWith(naturalNameComparator { it }),
        )
        assertTrue(naturalCompare("Abc12", "Abc4") > 0)
        assertTrue(naturalCompare("Abc12", "Abc04") > 0)
        assertTrue(naturalCompare("abc4", "Abc12") < 0)
        assertEquals(0, naturalCompare("Abc04", "abc04"))
    }
}
