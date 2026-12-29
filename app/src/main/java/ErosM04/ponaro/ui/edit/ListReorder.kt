package ErosM04.ponaro.ui.edit

/** Returns a copy with the item at [from] moved to [to]; unchanged if either index is invalid. */
internal fun <T> List<T>.withItemMoved(from: Int, to: Int): List<T> =
    if (from !in indices || to !in indices) this
    else toMutableList().apply { add(to, removeAt(from)) }
