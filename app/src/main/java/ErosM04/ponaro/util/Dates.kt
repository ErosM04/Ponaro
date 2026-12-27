package ErosM04.ponaro.util

import android.content.Context
import android.content.Intent
import android.provider.CalendarContract
import ErosM04.ponaro.data.Clutch
import java.time.LocalDate
import java.time.Month
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

private val italian = Locale.ITALIAN
private val shortDate = DateTimeFormatter.ofPattern("d MMM yyyy", italian)

/** Formats an epoch day as an Italian date, or "?". */
fun formatDate(epochDay: Long?): String =
    epochDay?.let { LocalDate.ofEpochDay(it).format(shortDate) } ?: "?"

/** Compact age for badges, e.g. "2A 4M" or "7M"; months round up past mid-month. */
fun shortAgeLabel(birthDay: Long?, today: LocalDate = LocalDate.now()): String {
    if (birthDay == null) return "?"
    val birth = LocalDate.ofEpochDay(birthDay)
    if (birth.isAfter(today)) return "?"
    var months = ChronoUnit.MONTHS.between(birth, today)
    val anchor = birth.plusMonths(months)
    val next = anchor.plusMonths(1)
    val elapsed = ChronoUnit.DAYS.between(anchor, today)
    val total = ChronoUnit.DAYS.between(anchor, next)
    if (total > 0 && elapsed * 2 > total) months++
    val years = months / 12
    val rest = months % 12
    return when {
        years == 0L && rest == 0L -> "0M"
        years == 0L -> "${rest}M"
        rest == 0L -> "${years}A"
        else -> "${years}A ${rest}M"
    }
}

/** Returns true when changing the birth date to [newBirthDay] changes the displayed age label. */
fun ageLabelChanged(oldBirthDay: Long?, newBirthDay: Long?, today: LocalDate = LocalDate.now()): Boolean =
    shortAgeLabel(oldBirthDay, today) != shortAgeLabel(newBirthDay, today)

/** Returns the clutch end day, or 20 days after the start. */
fun clutchEnd(start: Long, endDay: Long?): Long = endDay ?: start + 20

/** Returns true when editing [previous] into [updated] changes the birth day of its chicks. */
fun clutchBirthDayChanged(previous: Clutch, updated: Clutch): Boolean =
    clutchEnd(previous.startDay, previous.endDay) != clutchEnd(updated.startDay, updated.endDay)

/** Name is [henName] and the month with the most days, ties go to the later month, formatted with [format]. */
fun clutchName(henName: String, start: Long, end: Long, format: String): String {
    val from = LocalDate.ofEpochDay(start)
    val to = LocalDate.ofEpochDay(end.coerceAtLeast(start))
    val daysPerMonth = mutableMapOf<Month, Int>()
    var day = from
    while (!day.isAfter(to)) {
        daysPerMonth.merge(day.month, 1, Int::plus)
        day = day.plusDays(1)
    }
    val max = daysPerMonth.values.maxOrNull() ?: 1
    val month = daysPerMonth.filterValues { it == max }.keys.maxBy { it.value }
    val monthName = month.getDisplayName(TextStyle.FULL, italian)
        .replaceFirstChar { it.uppercase(italian) }
    return String.format(format, henName, monthName)
}

/** Opens the calendar prefilled; no calendar permission is needed. */
fun addClutchToCalendar(context: Context, title: String, start: Long, end: Long) {
    val zone = ZoneId.systemDefault()
    val begin = LocalDate.ofEpochDay(start).atStartOfDay(zone).toInstant().toEpochMilli()
    val finish = LocalDate.ofEpochDay(end).plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
    val intent = Intent(Intent.ACTION_INSERT)
        .setData(CalendarContract.Events.CONTENT_URI)
        .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, begin)
        .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, finish)
        .putExtra(CalendarContract.EXTRA_EVENT_ALL_DAY, true)
        .putExtra(CalendarContract.Events.TITLE, title)
    runCatching { context.startActivity(intent) }
}
