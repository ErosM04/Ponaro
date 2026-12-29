package ErosM04.ponaro.ui.trend

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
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
    val tooltipColor = MaterialTheme.colorScheme.inverseSurface
    val tooltipTextColor = MaterialTheme.colorScheme.inverseOnSurface
    var selectedIndex by remember { mutableStateOf<Int?>(null) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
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
                    .padding(top = 8.dp)
                    .onSizeChanged { canvasSize = it }
                    .pointerInput(values, timeOnXAxis, canvasSize) {
                        val hitRadius = 24.dp.toPx()
                        detectTapGestures { tap ->
                            val plot = trendPlotRect(
                                canvasSize.width.toFloat(),
                                canvasSize.height.toFloat(),
                                timeOnXAxis,
                                this@pointerInput,
                            )
                            val points = trendPoints(
                                values = values,
                                axisMax = trendAxisTicks(values.maxOrNull() ?: 0).last(),
                                plot = plot,
                                timeOnXAxis = timeOnXAxis,
                            )
                            selectedIndex = nearestTrendPoint(points, tap, hitRadius)
                        }
                    },
            ) {
                drawTrendChart(
                    values = values,
                    timeOnXAxis = timeOnXAxis,
                    color = color,
                    fillColor = color.copy(alpha = 0.22f),
                    gridColor = gridColor,
                    labelColor = labelColor,
                    tooltipColor = tooltipColor,
                    tooltipTextColor = tooltipTextColor,
                    halfMonthLabels = halfMonthLabels,
                    textMeasurer = textMeasurer,
                    selectedIndex = selectedIndex,
                )
            }
        }
    }
}

/** Draws axes, grid, smooth curve, translucent area and the selected point value. */
private fun DrawScope.drawTrendChart(
    values: List<Int>,
    timeOnXAxis: Boolean,
    color: Color,
    fillColor: Color,
    gridColor: Color,
    labelColor: Color,
    tooltipColor: Color,
    tooltipTextColor: Color,
    halfMonthLabels: List<String>,
    textMeasurer: TextMeasurer,
    selectedIndex: Int?,
) {
    val labelStyle = TextStyle(color = labelColor, fontSize = 11.sp)
    val valueStyle = TextStyle(color = labelColor, fontSize = 10.sp)
    val plot = trendPlotRect(size.width, size.height, timeOnXAxis, this)
    val ticks = trendAxisTicks(values.maxOrNull() ?: 0)
    val axisMax = ticks.last()
    val points = trendPoints(values, axisMax, plot, timeOnXAxis)

    ticks.forEach { tick ->
        val fraction = tick.toFloat() / axisMax
        if (timeOnXAxis) {
            val y = plot.bottom - fraction * plot.height
            drawLine(gridColor, Offset(plot.left, y), Offset(plot.right, y), strokeWidth = 1.dp.toPx())
            drawCenteredText(
                textMeasurer = textMeasurer,
                text = tick.toString(),
                center = Offset(plot.left - 8.dp.toPx(), y),
                style = valueStyle,
                alignEnd = true,
                keepInside = size.height,
            )
        } else {
            val x = plot.left + fraction * plot.width
            drawLine(gridColor, Offset(x, plot.top), Offset(x, plot.bottom), strokeWidth = 1.dp.toPx())
            drawCenteredText(
                textMeasurer = textMeasurer,
                text = tick.toString(),
                center = Offset(x, plot.bottom + 14.dp.toPx()),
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
            val anchor = Offset(point.x, plot.bottom + 6.dp.toPx())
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

    if (points.size >= 2) {
        val curve = smoothPath(points, plot.left, plot.right, plot.top, plot.bottom)
        val area = Path().apply {
            addPath(curve)
            if (timeOnXAxis) {
                lineTo(points.last().x, plot.bottom)
                lineTo(points.first().x, plot.bottom)
            } else {
                lineTo(plot.left, points.last().y)
                lineTo(plot.left, points.first().y)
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
    val selected = selectedIndex?.let { index ->
        points.getOrNull(index)?.let { point -> point to values.getOrNull(index) }
    }
    if (selected != null) {
        drawTrendValueTooltip(
            point = selected.first,
            value = selected.second ?: 0,
            color = color,
            tooltipColor = tooltipColor,
            tooltipTextColor = tooltipTextColor,
            textMeasurer = textMeasurer,
        )
    }
}

/** Returns the plot rectangle after reserving room for the value and time axes. */
internal fun trendPlotRect(width: Float, height: Float, timeOnXAxis: Boolean, density: Density): Rect {
    val left = with(density) { (if (timeOnXAxis) 42.dp else 76.dp).toPx() }
    val right = with(density) { 14.dp.toPx() }
    val top = with(density) { 14.dp.toPx() }
    val bottom = with(density) { (if (timeOnXAxis) 56.dp else 30.dp).toPx() }
    return Rect(
        left = left,
        top = top,
        right = (width - right).coerceAtLeast(left + 1f),
        bottom = (height - bottom).coerceAtLeast(top + 1f),
    )
}

/** Maps each value to its point inside [plot]. */
internal fun trendPoints(values: List<Int>, axisMax: Int, plot: Rect, timeOnXAxis: Boolean): List<Offset> {
    val lastIndex = (values.size - 1).coerceAtLeast(1)
    val max = axisMax.coerceAtLeast(1)
    return values.mapIndexed { index, value ->
        val fraction = index.toFloat() / lastIndex
        val amount = value.toFloat() / max
        if (timeOnXAxis) {
            Offset(plot.left + fraction * plot.width, plot.bottom - amount * plot.height)
        } else {
            Offset(plot.left + amount * plot.width, plot.top + fraction * plot.height)
        }
    }
}

/** Returns the index of the point nearest to [tap] within [maxDistance], or null when none is close enough. */
internal fun nearestTrendPoint(points: List<Offset>, tap: Offset, maxDistance: Float): Int? {
    val nearest = points.indices.minByOrNull { index -> (points[index] - tap).getDistance() } ?: return null
    return nearest.takeIf { (points[nearest] - tap).getDistance() <= maxDistance }
}

/** Highlights the selected point and draws a bubble with its numeric value next to it. */
private fun DrawScope.drawTrendValueTooltip(
    point: Offset,
    value: Int,
    color: Color,
    tooltipColor: Color,
    tooltipTextColor: Color,
    textMeasurer: TextMeasurer,
) {
    drawCircle(color, radius = 5.dp.toPx(), center = point)
    val layout = textMeasurer.measure(
        value.toString(),
        TextStyle(color = tooltipTextColor, fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
    )
    val padH = 8.dp.toPx()
    val padV = 4.dp.toPx()
    val gap = 10.dp.toPx()
    val edge = 4.dp.toPx()
    val bubbleWidth = layout.size.width + padH * 2
    val bubbleHeight = layout.size.height + padV * 2
    val left = if (point.x + gap + bubbleWidth <= size.width - edge) {
        point.x + gap
    } else {
        (point.x - gap - bubbleWidth).coerceAtLeast(edge)
    }
    val top = if (point.y - gap - bubbleHeight >= edge) {
        point.y - gap - bubbleHeight
    } else {
        (point.y + gap).coerceAtMost((size.height - bubbleHeight - edge).coerceAtLeast(edge))
    }
    drawRoundRect(
        color = tooltipColor,
        topLeft = Offset(left, top),
        size = Size(bubbleWidth, bubbleHeight),
        cornerRadius = CornerRadius(8.dp.toPx()),
    )
    drawText(
        textLayoutResult = layout,
        color = tooltipTextColor,
        topLeft = Offset(left + padH, top + padV),
    )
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
