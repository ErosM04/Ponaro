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
 * or null when the name is not automatic or already matches the sex. The same number is kept when
 * free; otherwise the first free number for the new prefix is returned.
 */
fun sexMatchedAutoName(
    name: String,
    sex: Sex?,
    existingNames: Collection<String> = emptyList(),
): String? {
    val trimmed = name.trim()
    val match = automaticNamePattern.matchEntire(trimmed) ?: return null
    val prefix = chickenNamePrefix(sex)
    if (match.groupValues[1] == prefix) return null
    val used = existingNames.map { it.trim() }.toSet()
    val candidate = "${prefix}_${match.groupValues[2]}"
    if (candidate !in used) return candidate
    var number = 1
    while ("${prefix}_$number" in used) number++
    return "${prefix}_$number"
}
