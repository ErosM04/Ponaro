package ErosM04.ponaro.data

import ErosM04.ponaro.util.clutchEnd
import java.time.LocalDate
import java.time.Month

/** Number of half-month buckets in a year: 12 months with two halves each. */
const val TREND_BUCKET_COUNT = 24

/** Returns the 0..23 half-month bucket of [epochDay]: days 1-15 first half, 16-end second half. */
fun halfMonthBucket(epochDay: Long): Int {
    val date = LocalDate.ofEpochDay(epochDay)
    val half = if (date.dayOfMonth <= 15) 0 else 1
    return (date.monthValue - 1) * 2 + half
}

/** Returns the day-range text of a half-month: "1-15" or "16-<last day>" (February uses 28). */
fun halfMonthDayRange(month: Int, secondHalf: Boolean): String {
    val days = Month.of(month).length(false)
    return if (secondHalf) "16-$days" else "1-15"
}

/** Counts all clutches per half-month across every year, using their start date. */
fun clutchCountTrend(clutches: List<Clutch>): List<Int> {
    val buckets = IntArray(TREND_BUCKET_COUNT)
    clutches.forEach { buckets[halfMonthBucket(it.startDay)]++ }
    return buckets.toList()
}

/** Sums the chicks born per half-month across every year, using the effective clutch end date. */
fun clutchChicksTrend(clutches: List<Clutch>): List<Int> {
    val buckets = IntArray(TREND_BUCKET_COUNT)
    clutches.forEach { clutch ->
        val end = clutchEnd(clutch.startDay, clutch.endDay)
        buckets[halfMonthBucket(end)] += (clutch.chicks ?: 0).coerceAtLeast(0)
    }
    return buckets.toList()
}
