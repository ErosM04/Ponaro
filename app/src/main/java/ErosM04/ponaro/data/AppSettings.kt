package ErosM04.ponaro.data

/** Criteri di ordinamento disponibili per gli elenchi di galline. */
enum class SortBy(val label: String) {
    NAME("Nome"),
    BIRTH("Data di nascita"),
    ADDED("Data di aggiunta"),
    ZONE("Zona"),
    DEPARTURE("Data di dipartita"),
}

/** Defaults used when Home and Forno open; changed from Settings. */
data class AppDefaults(
    val sortBy: SortBy = SortBy.NAME,
    val ascending: Boolean = true,
    val grid: Boolean = false,
)

/** The screen whose defaults are being edited in Settings. */
enum class DefaultTarget(val label: String) {
    HOME("Home"),
    OVEN("Forno"),
}
