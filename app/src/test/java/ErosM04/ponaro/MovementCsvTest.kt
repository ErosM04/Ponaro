package ErosM04.ponaro

import ErosM04.ponaro.data.Movement
import ErosM04.ponaro.data.MovementCategory
import ErosM04.ponaro.data.MovementCsvLabels
import ErosM04.ponaro.data.csvDecimal
import ErosM04.ponaro.data.csvField
import ErosM04.ponaro.data.movementsCsv
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** JVM unit tests for the movements CSV export. */
class MovementCsvTest {
    private val labels = MovementCsvLabels(
        headers = listOf(
            "Data",
            "Tipo",
            "Categoria",
            "Nome",
            "Quantità",
            "Unità",
            "Prezzo unitario",
            "Importo (€)",
        ),
        income = "Entrata",
        expense = "Uscita",
        neutral = "Neutro",
        unitKg = "kg",
        unitPieces = "pz",
        salePrefix = "Vend.",
        purchasePrefix = "Acq.",
    )
    private val categoryLabels = MovementCategory.entries.associateWith { category ->
        when (category) {
            MovementCategory.EGGS -> "Uova"
            MovementCategory.FEED -> "Mangime"
            MovementCategory.MEAT -> "Carne"
            MovementCategory.EATEN -> "Mangiato"
            MovementCategory.CHICKEN -> "Pollo"
            MovementCategory.OTHER -> "Altro"
        }
    }

    /** Verifies BOM, header, semicolon separator, types, units, prices and amount formatting. */
    @Test
    fun movementsCsvUsesBomSemicolonsAndItalianDecimals() {
        val day = LocalDate.of(2026, 3, 5).toEpochDay()
        val csv = movementsCsv(
            listOf(
                Movement(
                    id = 1,
                    category = MovementCategory.MEAT,
                    name = "Carne di Gallina_1",
                    quantity = 1.5,
                    isKg = true,
                    amountCents = 900,
                    date = day,
                ),
                Movement(
                    id = 2,
                    category = MovementCategory.FEED,
                    name = "Mangime Mais",
                    quantity = 3.0,
                    isKg = true,
                    amountCents = -1200,
                    date = day,
                ),
                Movement(
                    id = 3,
                    category = MovementCategory.EGGS,
                    name = "Uova",
                    quantity = 6.0,
                    isKg = false,
                    amountCents = 0,
                    date = day,
                ),
            ),
            labels,
        ) { categoryLabels.getValue(it) }

        assertTrue(csv.startsWith("\uFEFF"))
        val lines = csv.removePrefix("\uFEFF").split("\r\n")
        assertEquals("Data;Tipo;Categoria;Nome;Quantità;Unità;Prezzo unitario;Importo (€)", lines[0])
        assertEquals("2026-03-05;Entrata;Carne;Vend. Carne di Gallina_1;1,5;kg;6,00;9,00", lines[1])
        assertEquals("2026-03-05;Uscita;Mangime;Acq. Mangime Mais;3;kg;4,00;-12,00", lines[2])
        assertEquals("2026-03-05;Neutro;Uova;Uova;6;pz;0,00;0,00", lines[3])
        assertEquals("", lines[4])
    }

    /** Verifies that Eaten keeps its name without prefix and that special characters are escaped. */
    @Test
    fun movementsCsvEscapesFieldsAndKeepsEatenName() {
        val day = LocalDate.of(2026, 1, 2).toEpochDay()
        val csv = movementsCsv(
            listOf(
                Movement(
                    id = 1,
                    category = MovementCategory.EATEN,
                    name = "Pranzo con Gallina \"2\"; bio",
                    quantity = 2.0,
                    isKg = true,
                    amountCents = 1200,
                    date = day,
                ),
            ),
            labels,
        ) { categoryLabels.getValue(it) }

        val lines = csv.removePrefix("\uFEFF").split("\r\n")
        assertEquals(
            "2026-01-02;Entrata;Mangiato;\"Pranzo con Gallina \"\"2\"\"; bio\";2;kg;6,00;12,00",
            lines[1],
        )
    }

    /** Verifies that an empty movement list still produces the header and BOM. */
    @Test
    fun movementsCsvWithNoMovementsContainsHeaderOnly() {
        val csv = movementsCsv(emptyList(), labels) { categoryLabels.getValue(it) }
        assertEquals(
            "\uFEFFData;Tipo;Categoria;Nome;Quantità;Unità;Prezzo unitario;Importo (€)\r\n",
            csv,
        )
    }

    /** Verifies field escaping and decimal formatting helpers directly. */
    @Test
    fun csvHelpersEscapeAndFormatValues() {
        assertEquals("plain", csvField("plain"))
        assertEquals("\"a;b\"", csvField("a;b"))
        assertEquals("\"a\"\"b\"", csvField("a\"b"))
        assertEquals("\"a\nb\"", csvField("a\nb"))
        assertEquals("0,05", csvDecimal(5))
        assertEquals("-12,50", csvDecimal(-1250))
        assertEquals("12,00", csvDecimal(1200))
    }
}
