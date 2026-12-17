package ErosM04.ponaro.update

/** Sezione delle note di rilascio con titolo ed elementi. */
data class NoteSection(val title: String, val items: List<String>)

/** Sezione temporanea usata durante l'analisi delle note. */
private class RawSection(val title: String, val level: Int) {
    val items = mutableListOf<String>()
}

/**
 * Splits a GitHub release body into sections. Headings (`#`, `##`, `###` or a line that is only
 * bold) start a section, every other non-empty line is an item. Empty sections are dropped.
 */
fun parseReleaseNotes(markdown: String, defaultTitle: String): List<NoteSection> {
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
                // Only list entries are shown: prose before or after a list is ignored.
                val marker = listMarker.find(line) ?: return@forEach
                if (sections.isEmpty()) sections += RawSection(defaultTitle, 0)
                sections.last().items += cleanNoteItem(line.substring(marker.range.last + 1))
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

private val listMarker = Regex("^([-*+]|\\d+[.)])\\s+")

/** Pulisce un elemento delle note da link e formattazione Markdown. */
private fun cleanNoteItem(text: String): String =
    text.replace(Regex("\\[([^]]*)]\\([^)]*\\)"), "\$1")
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

/** Estrae le componenti numeriche di una versione. */
private fun versionParts(version: String): List<Int> =
    version.trim().removePrefix("v").substringBefore('-').substringBefore('+')
        .split('.').map { it.takeWhile(Char::isDigit).toIntOrNull() ?: 0 }
