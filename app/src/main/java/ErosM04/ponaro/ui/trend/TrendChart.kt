package ErosM04.ponaro.ui.trend

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import ErosM04.ponaro.data.halfMonthDayRange
import ErosM04.ponaro.ui.theme.PonaroShape
import java.time.Month
import java.time.format.TextStyle as MonthTextStyle
import java.util.Locale

/** Card with a smooth curve and filled area for a 24-bucket half-month trend. */
@Composable
fun TrendChart(
    title: String,
    values: List<Int>,
    timeOnXAxis: Boolean,
    color: Color,
    iconPath: String,
    modifier: Modifier = Modifier,
) {
    val textMeasurer = rememberTextMeasurer()
    val halfMonthLabels = remember {
        (1..12).flatMap { month ->
            val monthName = Month.of(month).getDisplayName(MonthTextStyle.SHORT, Locale.ITALIAN)
                .replaceFirstChar { it.uppercase(Locale.ITALIAN) }
            listOf(
                "${halfMonthDayRange(month, false)} $monthName",
                "${halfMonthDayRange(month, true)} $monthName",
            )
        }
    }
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    Surface(
        shape = PonaroShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AsyncImage(
                    model = "file:///android_asset/$iconPath",
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(color),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(26.dp),
                )
                Text(title, style = MaterialTheme.typography.titleMedium)
            }
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (timeOnXAxis) 420.dp else 560.dp)
                    .padding(top = 8.dp),
            ) {
                drawTrendChart(
                    values = values,
                    timeOnXAxis = timeOnXAxis,
                    color = color,
                    fillColor = color.copy(alpha = 0.22f),
                    gridColor = gridColor,
                    labelColor = labelColor,
                    halfMonthLabels = halfMonthLabels,
                    textMeasurer = textMeasurer,
                )
            }
        }
    }
}

/** Draws axes, grid, smooth curve and translucent area inside the current canvas. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawTrendChart(
    values: List<Int>,
    timeOnXAxis: Boolean,
    color: Color,
    fillColor: Color,
    gridColor: Color,
    labelColor: Color,
    halfMonthLabels: List<String>,
    textMeasurer: TextMeasurer,
) {
    val labelStyle = TextStyle(color = labelColor, fontSize = 11.sp)
    val valueStyle = TextStyle(color = labelColor, fontSize = 10.sp)
    val left = (if (timeOnXAxis) 42.dp else 76.dp).toPx()
    val right = 14.dp.toPx()
    val top = 14.dp.toPx()
    val bottom = (if (timeOnXAxis) 56.dp else 30.dp).toPx()
    val plotWidth = (size.width - left - right).coerceAtLeast(1f)
    val plotHeight = (size.height - top - bottom).coerceAtLeast(1f)
    val plotLeft = left
    val plotTop = top
    val plotRight = left + plotWidth
    val plotBottom = top + plotHeight
    val ticks = trendAxisTicks(values.maxOrNull() ?: 0)
    val axisMax = ticks.last()
    val lastIndex = (values.size - 1).coerceAtLeast(1)

    val points = values.mapIndexed { index, value ->
        val fraction = index.toFloat() / lastIndex
        val amount = value.toFloat() / axisMax
        if (timeOnXAxis) {
            Offset(plotLeft + fraction * plotWidth, plotBottom - amount * plotHeight)
        } else {
            Offset(plotLeft + amount * plotWidth, plotTop + fraction * plotHeight)
        }
    }

    ticks.forEach { tick ->
        val fraction = tick.toFloat() / axisMax
        if (timeOnXAxis) {
            val y = plotBottom - fraction * plotHeight
            drawLine(gridColor, Offset(plotLeft, y), Offset(plotRight, y), strokeWidth = 1.dp.toPx())
            drawCenteredText(
                textMeasurer = textMeasurer,
                text = tick.toString(),
                center = Offset(plotLeft - 8.dp.toPx(), y),
                style = valueStyle,
                alignEnd = true,
                keepInside = size.height,
            )
        } else {
            val x = plotLeft + fraction * plotWidth
            drawLine(gridColor, Offset(x, plotTop), Offset(x, plotBottom), strokeWidth = 1.dp.toPx())
            drawCenteredText(
                textMeasurer = textMeasurer,
                text = tick.toString(),
                center = Offset(x, plotBottom + 14.dp.toPx()),
                style = valueStyle,
                alignEnd = false,
                keepInside = size.width,
            )
        }
    }

    halfMonthLabels.forEachIndexed { index, label ->
        val point = points.getOrNull(index) ?: return@forEachIndexed
        if (timeOnXAxis) {
            val layout = textMeasurer.measure(label, labelStyle)
            val anchor = Offset(point.x, plotBottom + 6.dp.toPx())
            rotate(degrees = -45f, pivot = anchor) {
                drawText(
                    textLayoutResult = layout,
                    color = labelStyle.color,
                    topLeft = Offset(anchor.x - layout.size.width, anchor.y),
                )
            }
        } else {
            val center = Offset(6.dp.toPx(), point.y)
            drawCenteredText(textMeasurer, label, center, labelStyle, alignEnd = true, keepInside = size.height)
        }
    }

    if (points.size < 2) return
    val curve = smoothPath(points, plotLeft, plotRight, plotTop, plotBottom)
    val area = Path().apply {
        addPath(curve)
        if (timeOnXAxis) {
            lineTo(points.last().x, plotBottom)
            lineTo(points.first().x, plotBottom)
        } else {
            lineTo(plotLeft, points.last().y)
            lineTo(plotLeft, points.first().y)
        }
        close()
    }
    drawPath(area, fillColor)
    drawPath(
        path = curve,
        color = color,
        style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
    points.forEach { point ->
        drawCircle(color, radius = 2.2.dp.toPx(), center = point)
    }
}

/** Builds evenly spaced integer value-axis ticks (about 5 intervals) with a rounded top. */
internal fun trendAxisTicks(maxValue: Int): List<Int> {
    val max = maxValue.coerceAtLeast(0)
    if (max == 0) return listOf(0, 1)
    val rough = max / 5.0
    var magnitude = 1.0
    while (magnitude * 10 <= rough) magnitude *= 10
    val normalized = rough / magnitude
    val nice = when {
        normalized <= 1 -> 1
        normalized <= 2 -> 2
        normalized <= 3 -> 3
        normalized <= 5 -> 5
        else -> 10
    }
    val step = (nice * magnitude).toInt().coerceAtLeast(1)
    val axisMax = ((max + step - 1) / step) * step
    return (0..axisMax step step).toList()
}

/** Builds a Catmull-Rom style smooth path through [points], clamped inside the plot bounds. */
internal fun smoothPath(
    points: List<Offset>,
    minX: Float = -Float.MAX_VALUE,
    maxX: Float = Float.MAX_VALUE,
    minY: Float = -Float.MAX_VALUE,
    maxY: Float = Float.MAX_VALUE,
): Path {
    val path = Path()
    if (points.isEmpty()) return path
    path.moveTo(points.first().x, points.first().y)
    for (index in 0 until points.lastIndex) {
        val p0 = points[(index - 1).coerceAtLeast(0)]
        val p1 = points[index]
        val p2 = points[index + 1]
        val p3 = points[(index + 2).coerceAtMost(points.lastIndex)]
        path.cubicTo(
            (p1.x + (p2.x - p0.x) / 6f).coerceIn(minX, maxX),
            (p1.y + (p2.y - p0.y) / 6f).coerceIn(minY, maxY),
            (p2.x - (p3.x - p1.x) / 6f).coerceIn(minX, maxX),
            (p2.y - (p3.y - p1.y) / 6f).coerceIn(minY, maxY),
            p2.x,
            p2.y,
        )
    }
    return path
}

/** Draws [text] centered at [center]; when [alignEnd] is true the center is the right edge. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawCenteredText(
    textMeasurer: TextMeasurer,
    text: String,
    center: Offset,
    style: TextStyle,
    alignEnd: Boolean,
    keepInside: Float,
) {
    val layout = textMeasurer.measure(text, style)
    val x = if (alignEnd) center.x - layout.size.width else center.x - layout.size.width / 2f
    val rawY = if (alignEnd) center.y - layout.size.height / 2f else center.y - layout.size.height / 2f
    drawText(
        textLayoutResult = layout,
        color = style.color,
        topLeft = Offset(
            x.coerceIn(0f, (keepInside - layout.size.width).coerceAtLeast(0f)),
            rawY.coerceIn(0f, (size.height - layout.size.height).coerceAtLeast(0f)),
        ),
    )
}
