package com.example.ui.components

import com.example.data.database.WeightLog
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

internal enum class ChartPeriod(val field: Int) {
    WEEK(Calendar.WEEK_OF_YEAR), MONTH(Calendar.MONTH), YEAR(Calendar.YEAR)
}

internal data class ChartPoint(val x: Float, val weightKg: Double, val log: WeightLog? = null)
internal data class ChartTick(val x: Float, val label: String)

/** A calendar interval [start, endExclusive), in local time even across a DST boundary. */
internal class ChartRange(
    viewingDate: Long,
    val period: ChartPeriod,
    private val weekStartDay: Int,
    private val zone: TimeZone = TimeZone.getDefault()
) {
    private fun calendar() = Calendar.getInstance(zone, Locale.US).apply {
        firstDayOfWeek = weekStartDay
    }

    private val first = calendar().apply {
        timeInMillis = viewingDate
        when (period) {
            ChartPeriod.WEEK -> add(Calendar.DAY_OF_MONTH, -(get(Calendar.DAY_OF_WEEK) - weekStartDay + 7).mod(7))
            ChartPeriod.MONTH -> set(Calendar.DAY_OF_MONTH, 1)
            ChartPeriod.YEAR -> set(Calendar.DAY_OF_YEAR, 1)
        }
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val start = first.timeInMillis
    val endExclusive = calendar().apply {
        timeInMillis = start
        add(period.field, 1)
    }.timeInMillis
    val weekNumber = first.get(Calendar.WEEK_OF_YEAR)
    private val monthLength = first.getActualMaximum(Calendar.DAY_OF_MONTH)

    fun ticks(language: String): List<ChartTick> = when (period) {
        ChartPeriod.WEEK -> {
            val days = listOf("sun", "mon", "tue", "wed", "thu", "fri", "sat")
            List(7) { i ->
                val day = days[(weekStartDay - 1 + i) % 7]
                ChartTick(i / 6f, Localization.get("day_$day", language))
            }
        }
        ChartPeriod.MONTH -> List(5) { i ->
            val index = ((monthLength - 1) * i / 4f).roundToInt()
            ChartTick(index.toFloat() / (monthLength - 1), (index + 1).toString())
        }
        ChartPeriod.YEAR -> {
            val months = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
            List(12) { i ->
                ChartTick((i + 0.5f) / 12, if (language == "en-US") months[i] else "${i + 1}月")
            }
        }
    }

    /** The DAO supplies newest first. Only materialize the visible interval, in drawing order. */
    fun points(logs: List<WeightLog>): List<ChartPoint> {
        val visible = logs.asSequence()
            .dropWhile { it.timestamp >= endExclusive }
            .takeWhile { it.timestamp >= start }
            .toList().asReversed()
        val date = calendar()
        if (period == ChartPeriod.YEAR) {
            // WEEK_OF_YEAR wraps in late December. Index weeks relative to Jan 1 instead
            // so that the two partial weeks at either end of a year never get merged.
            val offset = (first.get(Calendar.DAY_OF_WEEK) - weekStartDay + 7) % 7
            return visible.groupBy { log ->
                date.timeInMillis = log.timestamp
                (date.get(Calendar.DAY_OF_YEAR) - 1 + offset) / 7
            }.values.map { week ->
                date.timeInMillis = week.last().timestamp
                val day = date.get(Calendar.DAY_OF_MONTH) - 1
                val month = date.get(Calendar.MONTH) + day.toFloat() / date.getActualMaximum(Calendar.DAY_OF_MONTH)
                ChartPoint(month / 12, week.sumOf { it.weightKg } / week.size)
            }
        }
        return visible.map { log ->
            date.timeInMillis = log.timestamp
            val x = if (period == ChartPeriod.WEEK) {
                ((date.get(Calendar.DAY_OF_WEEK) - weekStartDay + 7) % 7) / 6f
            } else {
                (date.get(Calendar.DAY_OF_MONTH) - 1).toFloat() / (monthLength - 1)
            }
            ChartPoint(x, log.weightKg, log)
        }
    }
}
