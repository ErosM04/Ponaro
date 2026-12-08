package ErosM04.ponaro.util

import ErosM04.ponaro.data.Sex

/** "Gallina_X" / "Gallo_X" / "Gallx_X"; X is the first free number for that prefix. */
fun generateChickenName(sex: Sex?, names: List<String>): String {
    val prefix = when (sex) {
        Sex.MALE -> "Gallo"
        Sex.FEMALE -> "Gallina"
        null -> "Gallx"
    }
    val pattern = Regex("^${Regex.escape(prefix)}_(\\d+)$")
    val used = names.mapNotNull { pattern.find(it)?.groupValues?.get(1)?.toIntOrNull() }.toSet()
    var n = 1
    while (n in used) n++
    return "${prefix}_$n"
}
