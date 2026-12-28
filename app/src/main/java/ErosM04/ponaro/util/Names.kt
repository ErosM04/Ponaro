package ErosM04.ponaro.util

import ErosM04.ponaro.data.Sex

/** Prefix used by automatic chicken names for [sex]. */
fun chickenNamePrefix(sex: Sex?): String = when (sex) {
    Sex.MALE -> "Gallo"
    Sex.FEMALE -> "Gallina"
    null -> "Gallx"
}

/** Matches the automatic name pattern "Gallina_X" / "Gallo_X" / "Gallx_X". */
private val automaticNamePattern = Regex("^(Gallina|Gallo|Gallx)_(\\d+)$")

/** "Gallina_X" / "Gallo_X" / "Gallx_X"; X is the first free number for that prefix. */
fun generateChickenName(sex: Sex?, names: List<String>): String {
    val prefix = chickenNamePrefix(sex)
    val pattern = Regex("^${Regex.escape(prefix)}_(\\d+)$")
    val used = names.mapNotNull { pattern.find(it)?.groupValues?.get(1)?.toIntOrNull() }.toSet()
    var n = 1
    while (n in used) n++
    return "${prefix}_$n"
}

/**
 * Returns the automatic name matching [sex] when [name] is an automatic name with another prefix,
 * or null when the name is not automatic or already matches the sex.
 */
fun sexMatchedAutoName(name: String, sex: Sex?): String? {
    val trimmed = name.trim()
    val match = automaticNamePattern.matchEntire(trimmed) ?: return null
    val prefix = chickenNamePrefix(sex)
    return if (match.groupValues[1] == prefix) null else "${prefix}_${match.groupValues[2]}"
}
