package ErosM04.ponaro.data

import androidx.annotation.StringRes
import ErosM04.ponaro.R

/** Sort criteria available for chicken lists. */
enum class SortBy(@StringRes val labelRes: Int) {
    NAME(R.string.data_sort_name),
    BIRTH(R.string.data_sort_birth),
    ADDED(R.string.data_sort_added),
    ZONE(R.string.data_sort_zone),
    DEPARTURE(R.string.data_sort_departure),
}

/** Sort criteria available for the Conti screen. */
enum class MovementSortBy(@StringRes val labelRes: Int) {
    DATE(R.string.data_sort_date),
    NAME(R.string.data_sort_name),
    CATEGORY(R.string.data_sort_category),
}

/** Defaults used when Home and Forno open; changed from Settings. Home defaults unless overridden. */
data class AppDefaults(
    val sortBy: SortBy = SortBy.NAME,
    val ascending: Boolean = true,
    val grid: Boolean = true,
)

/** Defaults for Forno when no saved preference exists. */
val OvenAppDefaults = AppDefaults(
    sortBy = SortBy.DEPARTURE,
    ascending = false,
    grid = false,
)

/** Defaults used when Conti opens; changed from Settings. */
data class MovementDefaults(
    val sortBy: MovementSortBy = MovementSortBy.DATE,
    val ascending: Boolean = false,
)

/** Sort criteria available for the Covate screen. */
enum class ClutchSortBy(@StringRes val labelRes: Int) {
    NAME(R.string.data_sort_name),
    HEN_BIRTH(R.string.data_sort_birth),
    LAST_START(R.string.data_sort_last_clutch_start),
    LAST_END(R.string.data_sort_last_clutch_end),
}

/** Defaults used when Covate opens; changed from Settings. */
data class ClutchDefaults(
    val sortBy: ClutchSortBy = ClutchSortBy.LAST_START,
    val ascending: Boolean = false,
)

/** The screen whose defaults are being edited in Settings. */
enum class DefaultTarget(@StringRes val labelRes: Int) {
    HOME(R.string.data_target_home),
    OVEN(R.string.data_target_oven),
    CLUTCHES(R.string.data_target_clutches),
    CONTI(R.string.data_target_conti),
}
