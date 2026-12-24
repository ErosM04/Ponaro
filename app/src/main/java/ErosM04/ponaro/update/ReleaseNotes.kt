package ErosM04.ponaro.update

/** Text fragment of a note with recognized inline formatting. */
data class NoteSpan(
    val text: String,
    val bold: Boolean = false,
    val italic: Boolean = false,
    val code: Boolean = false,
)

/** Entry of a notes section, made of formatted spans. */
data class NoteItem(val spans: List<NoteSpan>) {
    /** Plain text of the entry, without formatting. */
    val text: String get() = spans.joinToString("") { it.text }
}

/** Release notes section with title and items. */
data class NoteSection(val title: String, val items: List<NoteItem>)

/** Temporary section used while parsing the notes. */
private class RawSection(val title: String, val level: Int) {
    val items = mutableListOf<NoteItem>()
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

/** Cleans links from a note item and recognizes its inline formatting. */
private fun cleanNoteItem(text: String): NoteItem =
    NoteItem(parseNoteSpans(text.replace(Regex("\\[([^]]*)]\\([^)]*\\)"), "\$1").trim()))

/** Parses bold (`**...**`), italic (`*...*`) and code (`` `...` `` or ``` ``...`` ```). */
fun parseNoteSpans(text: String): List<NoteSpan> {
    val spans = mutableListOf<NoteSpan>()
    /** Appends a span, merging it with the previous one when the formatting matches. */
    fun emit(value: String, bold: Boolean, italic: Boolean, code: Boolean) {
        if (value.isEmpty()) return
        val last = spans.lastOrNull()
        if (last != null && last.bold == bold && last.italic == italic && last.code == code) {
            spans[spans.lastIndex] = last.copy(text = last.text + value)
        } else {
            spans += NoteSpan(value, bold, italic, code)
        }
    }
    /** Parses inline markers in the given range, recursing into nested formatting. */
    fun parse(from: Int, to: Int, bold: Boolean, italic: Boolean) {
        var i = from
        val buffer = StringBuilder()
        /** Emits the buffered text and clears the buffer. */
        fun flush() {
            emit(buffer.toString(), bold, italic, false)
            buffer.clear()
        }
        while (i < to) {
            val c = text[i]
            if (c == '`') {
                var run = 0
                while (i + run < to && text[i + run] == '`') run++
                val delimiter = "`".repeat(run)
                val close = text.indexOf(delimiter, i + run)
                if (close >= 0 && close + run <= to) {
                    flush()
                    emit(text.substring(i + run, close), bold, italic, true)
                    i = close + run
                    continue
                }
            }
            if (c == '*') {
                val boldDelimiter = i + 1 < to && text[i + 1] == '*'
                val delimiter = if (boldDelimiter) "**" else "*"
                val start = i + delimiter.length
                val close = if (boldDelimiter) {
                    text.indexOf("**", start).takeIf { it in start until to } ?: -1
                } else {
                    findItalicClose(text, start, to)
                }
                if (close >= 0) {
                    flush()
                    if (boldDelimiter) parse(start, close, bold = true, italic = italic)
                    else parse(start, close, bold = bold, italic = true)
                    i = close + delimiter.length
                    continue
                }
            }
            buffer.append(c)
            i++
        }
        flush()
    }
    parse(0, text.length, bold = false, italic = false)
    return spans
}

/** Finds the asterisk that closes italic text, skipping any bold portions. */
private fun findItalicClose(text: String, start: Int, limit: Int): Int {
    var i = start
    while (i < limit) {
        if (text[i] == '*') {
            if (i + 1 < limit && text[i + 1] == '*') {
                val doubleClose = text.indexOf("**", i + 2)
                if (doubleClose in (i + 2) until limit) {
                    i = doubleClose + 2
                    continue
                }
            }
            return i
        }
        i++
    }
    return -1
}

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

/** Extracts the numeric components of a version. */
private fun versionParts(version: String): List<Int> =
    version.trim().removePrefix("v").substringBefore('-').substringBefore('+')
        .split('.').map { it.takeWhile(Char::isDigit).toIntOrNull() ?: 0 }
