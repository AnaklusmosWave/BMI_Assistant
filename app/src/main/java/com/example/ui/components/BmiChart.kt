package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.saveable.rememberSaveable
import com.example.ui.Measurement
import com.example.ui.oneDecimal
import com.example.data.database.WeightLog
import com.example.ui.theme.CreamAccentGold
import com.example.ui.theme.CreamSecondary
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalTextApi::class)
@Composable
fun BmiChart(
    logs: List<WeightLog>,
    targetWeight: Double,
    isMetric: Boolean,
    language: String,
    weekStartDay: Int, // 1 = Sunday, 2 = Monday
    modifier: Modifier = Modifier,
    onLogDoubleClicked: ((WeightLog) -> Unit)? = null
) {
    var selectedPeriodStr by rememberSaveable { mutableStateOf(ChartPeriod.WEEK.name) }
    val selectedPeriod = remember(selectedPeriodStr) { ChartPeriod.valueOf(selectedPeriodStr) }
    var viewingDate by rememberSaveable { mutableStateOf(System.currentTimeMillis()) }

    val t = { key: String -> com.example.ui.components.Localization.get(key, language) }
    val isEn = language.startsWith("en", ignoreCase = true)
    val range = remember(viewingDate, selectedPeriod, weekStartDay) {
        ChartRange(viewingDate, selectedPeriod, weekStartDay)
    }
    val points = remember(logs, range) { range.points(logs) }
    val ticks = remember(range, language) { range.ticks(language) }

    fun shiftPeriod(direction: Int) {
        viewingDate = Calendar.getInstance().apply {
            timeInMillis = viewingDate
            add(selectedPeriod.field, direction)
        }.timeInMillis
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // A. Segmented Period Selector
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(16.dp)
                    )
                    .padding(4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                ChartPeriod.entries.forEach { period ->
                    val label = when (period) {
                        ChartPeriod.WEEK -> t("chart_week")
                        ChartPeriod.MONTH -> t("chart_month")
                        ChartPeriod.YEAR -> t("chart_year")
                    }
                    val isSelected = selectedPeriod == period
                    Button(
                        onClick = { selectedPeriodStr = period.name },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                            contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp)
                    ) {
                        Text(text = label, fontSize = 13.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // B. Range Switch Navigation Panel (Time Travel Row)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp)
            ) {
                // Arrow Left (Previous Range)
                IconButton(
                    onClick = { shiftPeriod(-1) },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = t("chart_previous"),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }

                // Range Label (Middle Text Label)
                val periodLabel = remember(range, language) {
                    val startCal = Calendar.getInstance().apply { timeInMillis = range.start }
                    val endCal = Calendar.getInstance().apply { timeInMillis = range.endExclusive - 1 }

                    val dfMd = SimpleDateFormat("MM/dd", Locale.getDefault())
                    val dfYm = SimpleDateFormat("yyyy/MM", Locale.getDefault())
                    val dfY = SimpleDateFormat("yyyy", Locale.getDefault())

                    when (selectedPeriod) {
                        ChartPeriod.WEEK -> {
                            val weekOfYear = range.weekNumber
                            val startStr = dfMd.format(startCal.time)
                            val endStr = dfMd.format(endCal.time)
                            if (isEn) "Week $weekOfYear: $startStr - $endStr" else "第${weekOfYear}週 ${startStr}到${endStr}"
                        }
                        ChartPeriod.MONTH -> {
                            dfYm.format(startCal.time)
                        }
                        ChartPeriod.YEAR -> {
                            dfY.format(startCal.time)
                        }
                    }
                }

                Text(
                    text = periodLabel,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )

                // Arrow Right (Next Range)
                IconButton(
                    onClick = { shiftPeriod(1) },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = t("chart_next"),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }

                Spacer(modifier = Modifier.width(4.dp))

                // Return to current Period Button
                Button(
                    onClick = { viewingDate = System.currentTimeMillis() },
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                        contentColor = MaterialTheme.colorScheme.primary
                    ),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier.height(30.dp)
                ) {
                    Text(
                        text = if (isEn) "Today" else "返回當前",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (points.isEmpty() && selectedPeriod == ChartPeriod.YEAR) {
                // Return empty state inside chart for YEAR if empty
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = t("unrecorded"),
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                        modifier = Modifier.size(36.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = t("chart_empty_title"),
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = t("chart_empty_desc"),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                WeightPlot(
                    points = points,
                    ticks = ticks,
                    period = selectedPeriod,
                    targetKg = targetWeight,
                    isMetric = isMetric,
                    targetLabel = t("chart_target"),
                    onLogDoubleClicked = onLogDoubleClicked
                )
            }
        }
    }
}

@Composable
private fun WeightPlot(
    points: List<ChartPoint>,
    ticks: List<ChartTick>,
    period: ChartPeriod,
    targetKg: Double,
    isMetric: Boolean,
    targetLabel: String,
    onLogDoubleClicked: ((WeightLog) -> Unit)?
) {
    val primary = MaterialTheme.colorScheme.primary
    val textColor = MaterialTheme.colorScheme.onSurface
    val measurer = rememberTextMeasurer()
    val unit = if (isMetric) "kg" else "lb"
    fun label(kg: Double) = Measurement.WEIGHT.display(kg, isMetric).oneDecimal()
    val targetText = "$targetLabel ${label(targetKg)} $unit"

    val low = minOf(points.minOfOrNull { it.weightKg } ?: targetKg, targetKg)
    val high = maxOf(points.maxOfOrNull { it.weightKg } ?: targetKg, targetKg)
    val buffer = if (low == high) 10.0 else maxOf(0.2, (high - low) * 0.15)
    val bottomKg = maxOf(0.0, low - buffer)
    val span = high + buffer - bottomKg
    val axisStyle = TextStyle(color = textColor.copy(alpha = 0.65f), fontSize = 10.sp)
    val grid = remember(measurer, bottomKg, span, unit, axisStyle) {
        List(4) { i -> measurer.measure(label(bottomKg + span * i / 3) + unit, axisStyle) }
    }
    val axis = remember(measurer, ticks, axisStyle) { ticks.map { measurer.measure(it.label, axisStyle) } }
    val scale = with(LocalDensity.current) {
        PlotScale(
            left = grid.maxOf { it.size.width } + 7.dp.toPx(),
            rightPadding = maxOf(12.dp.toPx(), axis.last().size.width / 2f),
            top = maxOf(20.dp.toPx(), grid.first().size.height + 7.dp.toPx()),
            bottomPadding = axis.maxOf { it.size.height } + 8.dp.toPx(),
            bottomKg = bottomKg,
            span = span
        )
    }

    // Compute the same geometry for input and drawing, independent of frame timing.
    val onSelect by rememberUpdatedState(onLogDoubleClicked)
    val gestures = if (onLogDoubleClicked == null || period == ChartPeriod.YEAR || points.isEmpty()) {
        Modifier
    } else {
        Modifier.pointerInput(points, scale) {
            detectTapGestures(onDoubleTap = { tap ->
                val bounds = scale.bounds(size.width.toFloat(), size.height.toFloat())
                val nearest = points.minByOrNull { (scale.position(it, bounds) - tap).getDistanceSquared() }
                if (nearest != null && (scale.position(nearest, bounds) - tap).getDistance() <= 28.dp.toPx()) {
                    nearest.log?.let { onSelect?.invoke(it) }
                }
            })
        }
    }

    Spacer(
        Modifier.fillMaxWidth().height(180.dp).padding(horizontal = 8.dp)
            .semantics { contentDescription = targetText }
            .then(gestures)
            .drawWithCache {
                val bounds = scale.bounds(size.width, size.height)
                if (bounds.isEmpty) return@drawWithCache onDrawBehind { }
                val (left, top, right, bottom) = bounds
                val offsets = points.map { scale.position(it, bounds) }

                val line = Path()
                val fill = Path()
                if (offsets.size > 1) {
                    line.moveTo(offsets.first().x, offsets.first().y)
                    for (i in 1 until offsets.size) {
                        val a = offsets[i - 1]
                        val b = offsets[i]
                        val middle = (a.x + b.x) / 2
                        line.cubicTo(middle, a.y, middle, b.y, b.x, b.y)
                    }
                    fill.addPath(line)
                    fill.lineTo(offsets.last().x, bottom)
                    fill.lineTo(offsets.first().x, bottom)
                    fill.close()
                }

                val radius = when (period) {
                    ChartPeriod.WEEK -> 4.5.dp
                    ChartPeriod.MONTH -> 4.dp
                    ChartPeriod.YEAR -> 3.5.dp
                }.toPx()
                val stroke = Stroke(width = 2.5.dp.toPx())
                val dashes = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 5.dp.toPx()))
                val targetY = scale.y(targetKg, bounds)
                val labels = mutableListOf<Pair<TextLayoutResult, Offset>>()
                val occupied = mutableListOf<Rect>()
                val gap = 2.dp.toPx()
                fun addLabel(text: TextLayoutResult, center: Float, topY: Float) {
                    val width = text.size.width.toFloat()
                    val minX = left - 5.dp.toPx()
                    if (width > size.width - minX) return
                    val leftX = (center - width / 2).coerceIn(minX, size.width - width)
                    val rect = Rect(leftX, topY, leftX + width, topY + text.size.height)
                    if (occupied.none { it.overlaps(rect) }) {
                        occupied.add(rect.inflate(gap))
                        labels.add(text to rect.topLeft)
                    }
                }

                // Keep every point and tap target, thinning only labels that would overlap.
                axis.forEachIndexed { i, layout ->
                    addLabel(layout, left + ticks[i].x * bounds.width, bottom + 5.dp.toPx())
                }
                val target = measurer.measure(targetText, TextStyle(color = CreamAccentGold, fontSize = 9.sp))
                addLabel(target, right - target.size.width / 2f, targetY - target.size.height - gap)
                val pointStyle = TextStyle(color = primary, fontSize = 9.sp)
                for (i in offsets.indices.reversed()) {
                    val text = measurer.measure(label(points[i].weightKg), pointStyle)
                    addLabel(text, offsets[i].x, offsets[i].y - text.size.height - radius - gap)
                }

                onDrawBehind {
                    grid.forEachIndexed { i, layout ->
                        val gridY = bottom - (bottom - top) * i / 3
                        drawLine(textColor.copy(alpha = 0.08f), Offset(left, gridY), Offset(right, gridY), 1.dp.toPx())
                        drawText(layout, topLeft = Offset(0f, gridY - layout.size.height / 2f))
                    }
                    drawLine(
                        CreamAccentGold, Offset(left, targetY), Offset(right, targetY),
                        strokeWidth = 1.5.dp.toPx(), pathEffect = dashes
                    )
                    drawPath(fill, primary.copy(alpha = 0.08f))
                    drawPath(line, primary, style = stroke)
                    offsets.forEach { point ->
                        drawCircle(primary, radius, point)
                        drawCircle(CreamSecondary, radius * 0.45f, point)
                    }
                    labels.forEach { (text, position) -> drawText(text, topLeft = position) }
                }
            }
    )
}

private data class PlotScale(
    val left: Float, val rightPadding: Float,
    val top: Float, val bottomPadding: Float,
    val bottomKg: Double, val span: Double
) {
    fun bounds(width: Float, height: Float) = Rect(left, top, width - rightPadding, height - bottomPadding)
    fun y(kg: Double, bounds: Rect) = bounds.bottom - ((kg - bottomKg) / span).toFloat() * bounds.height
    fun position(point: ChartPoint, bounds: Rect) =
        Offset(bounds.left + point.x * bounds.width, y(point.weightKg, bounds))
}
