package com.example

import com.example.data.database.WeightLog
import com.example.ui.components.ChartPeriod
import com.example.ui.components.ChartRange
import java.util.Calendar
import java.util.TimeZone
import org.junit.Assert.*
import org.junit.Test

class ChartDataTest {
  private val zone = TimeZone.getTimeZone("America/New_York")

  private fun date(year: Int, month: Int, day: Int) = Calendar.getInstance(zone).apply {
    clear()
    set(year, month - 1, day)
  }.timeInMillis

  private fun log(timestamp: Long, kg: Double) = WeightLog(weightKg = kg, heightCm = 170.0, timestamp = timestamp)

  @Test
  fun weekUsesCalendarBoundariesAcrossDaylightSaving() {
    val week = ChartRange(date(2024, 3, 12), ChartPeriod.WEEK, Calendar.SUNDAY, zone)
    assertEquals(date(2024, 3, 10), week.start)
    assertEquals(date(2024, 3, 17), week.endExclusive)
    val logs = listOf(
      log(week.endExclusive, 67.0), log(week.endExclusive - 1, 68.0),
      log(week.start, 70.0), log(week.start - 1, 72.0)
    )
    val points = week.points(logs)
    assertEquals(listOf(0f, 1f), points.map { it.x })
    assertSame(logs[2], points.first().log)
    assertEquals("Sun", week.ticks("en-US").first().label)
  }

  @Test
  fun leapDayAndLastMonthTickAlign() {
    val month = ChartRange(date(2024, 2, 3), ChartPeriod.MONTH, Calendar.MONDAY, zone)
    assertEquals(date(2024, 3, 1), month.endExclusive)
    val last = month.ticks("zh-TW").last()
    assertEquals("29", last.label)
    assertEquals(last.x, month.points(listOf(log(date(2024, 2, 29), 60.0))).single().x)
  }

  @Test
  fun yearKeepsBothPartialWeeksOrderedAndInsidePlot() {
    val year = ChartRange(date(2024, 2, 3), ChartPeriod.YEAR, Calendar.MONDAY, zone)
    val points = year.points(listOf(
      log(date(2025, 1, 1), 80.0), log(date(2024, 12, 31), 62.0),
      log(date(2024, 12, 30), 60.0), log(date(2024, 1, 1), 64.0)
    ))
    assertEquals(listOf(64.0, 61.0), points.map { it.weightKg })
    assertTrue(points.first().x < points.last().x)
    assertTrue(points.last().x in 0.99f..1f)
    assertTrue(points.all { it.log == null })
  }

  @Test
  fun yearAveragesRespectSelectedWeekStart() {
    val sunday = date(2024, 6, 16)
    val logs = listOf(log(date(2024, 6, 17), 60.0), log(sunday, 64.0))
    val sun = ChartRange(sunday, ChartPeriod.YEAR, Calendar.SUNDAY, zone)
    val mon = ChartRange(sunday, ChartPeriod.YEAR, Calendar.MONDAY, zone)
    assertEquals(62.0, sun.points(logs).single().weightKg, 0.0)
    assertEquals(2, mon.points(logs).size)
  }
}
