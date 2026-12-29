package ErosM04.ponaro

import ErosM04.ponaro.data.Clutch
import ErosM04.ponaro.data.TREND_BUCKET_COUNT
import ErosM04.ponaro.data.clutchChicksTrend
import ErosM04.ponaro.data.clutchCountTrend
import ErosM04.ponaro.data.halfMonthBucket
import ErosM04.ponaro.data.halfMonthDayRange
import ErosM04.ponaro.ui.trend.nearestTrendPoint
import ErosM04.ponaro.ui.trend.trendAxisTicks
import androidx.compose.ui.geometry.Offset
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** JVM tests for the half-month clutch trend aggregation. */
class ClutchTrendsTest {

    /** Verifies half-month buckets split each month on day 15/16. */
    @Test
    fun halfMonthBucketsSplitMonthsInTwo() {
        assertEquals(0, halfMonthBucket(LocalDate.of(2026, 1, 1).toEpochDay()))
        assertEquals(0, halfMonthBucket(LocalDate.of(2026, 1, 15).toEpochDay()))
        assertEquals(1, halfMonthBucket(LocalDate.of(2026, 1, 16).toEpochDay()))
        assertEquals(1, halfMonthBucket(LocalDate.of(2026, 1, 31).toEpochDay()))
        assertEquals(23, halfMonthBucket(LocalDate.of(2026, 12, 16).toEpochDay()))
    }

    /** Verifies half-month day ranges and the extra day on odd-length second halves. */
    @Test
    fun halfMonthDayRangesShowBothHalves() {
        assertEquals("1-15", halfMonthDayRange(11, false))
        assertEquals("16-30", halfMonthDayRange(11, true))
        assertEquals("16-31", halfMonthDayRange(1, true))
        assertEquals("16-28", halfMonthDayRange(2, true))
    }

    /** Verifies clutch counts sum the same half-month across different years by start date. */
    @Test
    fun clutchCountsUseStartDateAcrossYears() {
        val clutches = listOf(
            Clutch(id = 1, henId = 1, startDay = LocalDate.of(2025, 3, 10).toEpochDay()),
            Clutch(id = 2, henId = 1, startDay = LocalDate.of(2026, 3, 15).toEpochDay()),
            Clutch(id = 3, henId = 1, startDay = LocalDate.of(2026, 3, 20).toEpochDay()),
        )
        val trend = clutchCountTrend(clutches)
        assertEquals(TREND_BUCKET_COUNT, trend.size)
        assertEquals(2, trend[4])
        assertEquals(1, trend[5])
        assertEquals(3, trend.sum())
    }

    /** Verifies chick counts use the effective end date and sum chicks by half-month. */
    @Test
    fun chickCountsUseEndDateAndChicks() {
        val clutches = listOf(
            // Starts in March, default 21 days ends in April first half.
            Clutch(id = 1, henId = 1, startDay = LocalDate.of(2026, 3, 20).toEpochDay(), chicks = 4),
            // Explicit end in April second half.
            Clutch(
                id = 2,
                henId = 1,
                startDay = LocalDate.of(2026, 3, 25).toEpochDay(),
                endDay = LocalDate.of(2026, 4, 20).toEpochDay(),
                chicks = 3,
            ),
            // Missing chicks count as zero.
            Clutch(id = 3, henId = 1, startDay = LocalDate.of(2025, 4, 1).toEpochDay(), chicks = null),
        )
        val trend = clutchChicksTrend(clutches)
        assertEquals(4, trend[6])
        assertEquals(3, trend[7])
        assertEquals(7, trend.sum())
    }

    /** Verifies the value axis gets several evenly spaced ticks with a rounded top. */
    @Test
    fun trendAxisTicksUseNiceSteps() {
        assertEquals(listOf(0, 5, 10, 15, 20, 25), trendAxisTicks(22))
        assertEquals(listOf(0, 3, 6, 9, 12), trendAxisTicks(11))
        assertEquals(listOf(0, 2, 4, 6), trendAxisTicks(6))
        assertEquals(listOf(0, 1), trendAxisTicks(1))
        assertEquals(listOf(0, 1), trendAxisTicks(0))
    }

    /** Verifies that tapping near a chart dot selects the nearest point and taps far away select nothing. */
    @Test
    fun chartTapSelectsNearestDotWithinRadius() {
        val points = listOf(Offset(0f, 0f), Offset(100f, 0f), Offset(200f, 50f))
        assertEquals(0, nearestTrendPoint(points, Offset(10f, 8f), 24f))
        assertEquals(1, nearestTrendPoint(points, Offset(113f, 2f), 24f))
        assertEquals(2, nearestTrendPoint(points, Offset(196f, 60f), 24f))
        assertNull(nearestTrendPoint(points, Offset(50f, 80f), 24f))
    }
}
