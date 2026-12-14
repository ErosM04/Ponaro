package ErosM04.ponaro.update

data class NoteSection(val title: String, val items: List<String>)

private class RawSection(val title: String, val level: Int) {
    val items = mutableListOf<String>()
}

/**
 * Splits a GitHub release body into sections. Headings (`#`, `##`, `###` or a line that is only
 * bold) start a section, every other non-empty line is an item. Empty sections are dropped.
 */
fun parseReleaseNotes(markdown: String): List<NoteSection> {
    val sections = mutableListOf<RawSection>()
    markdown.lineSequence().forEach { raw ->
        val line = raw.trim()
        val level = line.takeWhile { it == '#' }.length
        when {
            level in 1..3 && line.length > level ->
                sections += RawSection(line.substring(level).trim().trim('*').trim(), level)
            line.length > 4 && line.startsWith("**") && line.endsWith("**") ->
                sections += RawSection(line.trim('*').trim(), 0)
            line.isNotEmpty() -> {
                if (sections.isEmpty()) sections += RawSection("Novità", 0)
                sections.last().items += cleanNoteItem(line)
            }
        }
    }
    // "###" is used for the real sections but "##" only for the document title, so prefer "###".
    val keepLevel = when {
        sections.any { it.level == 3 } -> 3
        sections.any { it.level == 2 } -> 2
        else -> 0
    }
    return sections
        .filter { it.items.isNotEmpty() && (it.level == keepLevel || it.level == 0) }
        .map { NoteSection(it.title, it.items) }
}

private fun cleanNoteItem(line: String): String =
    line.removePrefix("- ").removePrefix("* ").removePrefix("+ ").trim()
        .replace(Regex("\\[([^]]*)]\\([^)]*\\)"), "\$1")
        .replace("**", "")
        .replace("`", "")
        .trim()

/** True when [latest] is strictly greater than [current]: "v0.2.0" > "0.1.0", "0.10.0" > "0.9.9". */
fun isNewerVersion(latest: String, current: String): Boolean {
    val a = versionParts(latest)
    val b = versionParts(current)
    for (i in 0 until maxOf(a.size, b.size)) {
        val left = a.getOrElse(i) { 0 }
        val right = b.getOrElse(i) { 0 }
        if (left != right) return left > right
    }
    return false
}

private fun versionParts(version: String): List<Int> =
    version.trim().removePrefix("v").substringBefore('-').substringBefore('+')
        .split('.').map { it.takeWhile(Char::isDigit).toIntOrNull() ?: 0 }
