package com.example

import com.example.data.database.UserProfile
import com.example.data.database.WeightLog
import com.example.ui.Measurement
import com.example.ui.dateFormatter
import com.example.ui.goalProgress
import com.example.ui.measurementOrNull
import com.example.ui.screens.firstOnDay
import java.util.Calendar
import org.junit.Assert.*
import org.junit.Test

class MeasurementsTest {
  @Test
  fun localizedDecimalInputAcceptsPrefillsButRejectsInvalidMeasurements() {
    for (text in listOf("65.2", " 65,2 ", "٦٥٫٢", "６５.２")) {
      assertEquals(65.2, text.measurementOrNull()!!, 0.00001)
    }
    for (text in listOf("", "0", "-10", "NaN", "Infinity", "1e9", "1.2.3", "1,2.3", "65kg")) {
      assertNull(text, text.measurementOrNull())
    }
  }

  @Test
  fun unitConversionRoundTripsWithoutChangingBmi() {
    val cm = Measurement.HEIGHT.metric(70.0, false)
    val kg = Measurement.WEIGHT.metric(154.3234, false)
    assertEquals(177.8, cm, 0.00001)
    assertEquals(70.0, kg, 0.00001)
    assertEquals(154.3234, Measurement.WEIGHT.display(kg, false), 0.00001)
    assertEquals(70.0, Measurement.HEIGHT.display(cm, false), 0.00001)
    assertEquals(22.14, WeightLog(weightKg = kg, heightCm = cm, timestamp = 0).bmi, 0.01)
  }

  @Test
  fun progressUsesStartingMeasurementInEitherDirection() {
    assertEquals(0f, goalProgress(75.0, 75.0, 65.0))
    assertEquals(0.5f, goalProgress(75.0, 70.0, 65.0))
    assertEquals(0.5f, goalProgress(55.0, 60.0, 65.0))
    assertEquals(1f, goalProgress(55.0, 65.5, 65.0))
    assertEquals(0f, goalProgress(75.0, 76.0, 65.0))
    assertEquals(1f, goalProgress(65.0, 65.0, 65.0))
  }

  @Test
  fun sameDayLookupHonorsLocalMidnightAndDatePreference() {
    val midnight = Calendar.getInstance().apply {
      clear()
      set(2024, Calendar.FEBRUARY, 29)
    }
    val record = WeightLog(1, 65.0, 168.0, midnight.timeInMillis)
    assertNull(listOf(record).firstOnDay(record.timestamp - 1))
    assertEquals(record, listOf(record).firstOnDay(record.timestamp + 1))
    midnight.add(Calendar.DAY_OF_MONTH, 1)
    assertNull(listOf(record).firstOnDay(midnight.timeInMillis))
    val profile = UserProfile(dateFormatPattern = "dd/MM/yyyy")
    assertEquals("01/03/2024 00:00", profile.dateFormatter().format(midnight.time))
    assertEquals("01/03 00:00", profile.dateFormatter(short = true).format(midnight.time))
  }
}
