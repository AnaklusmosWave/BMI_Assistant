package com.example

import androidx.compose.material3.Surface
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.database.UserProfile
import com.example.data.database.WeightLog
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.components.ChartPeriod
import com.example.ui.components.ChartRange
import com.example.ui.theme.MyApplicationTheme
import com.github.takahirom.roborazzi.captureRoboImage
import java.util.Calendar
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h720dp-xhdpi", sdk = [36])
class TrackingScreenTest {

  @get:Rule val compose = createComposeRule()

  private val profile = UserProfile(isOnboarded = true, itemsPerPage = 5)
  private val logs = List(30) { index ->
    val date = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -index) }
    WeightLog(index + 1, 65.0 + index * 0.1, 170.0, date.timeInMillis, "Record ${index + 1}")
  }

  @Test
  fun dashboardShowsLatestMeasurement() {
    compose.setContent {
      MyApplicationTheme { Surface { DashboardScreen(profile, logs) {} } }
    }
    compose.onNodeWithText("65.0").assertIsDisplayed()
    compose.onRoot().captureRoboImage()
  }

  @Test
  fun historyShowsWeeklyChartAndRecentMeasurements() {
    compose.setContent {
      MyApplicationTheme { Surface { HistoryScreen(profile, logs, {}, {}) } }
    }
    compose.onNodeWithText("本週").assertIsDisplayed()
    compose.onNodeWithText("65.0 kg").assertIsDisplayed()
    compose.onRoot().captureRoboImage()
  }

  @Test
  fun doubleTapOnChartSelectsRecordOnSecondPageEvenWithEqualTimestamps() {
    val start = ChartRange(System.currentTimeMillis(), ChartPeriod.WEEK, profile.weekStartDay).start
    val records = List(6) { index ->
      WeightLog(6 - index, 70.0 - index, 170.0, start, "Log $index")
    }
    compose.setContent {
      MyApplicationTheme { Surface { HistoryScreen(profile, records, {}, {}) } }
    }
    compose.onNodeWithContentDescription("目標 60.0 kg").performTouchInput {
      doubleClick(percentOffset(0.14f, 0.5f))
    }
    compose.onNodeWithText("65.0 kg").assertIsDisplayed()
    compose.onNodeWithText("第 2 / 2 頁").assertIsDisplayed()
    compose.onNodeWithText("上一頁").performClick()
    compose.onNodeWithText("70.0 kg").assertIsDisplayed()
  }

  @Test
  fun quickLogSurvivesRecreationAndAcceptsCommaDecimals() {
    var saved: WeightLog? = null
    val restoration = StateRestorationTester(compose)
    restoration.setContent {
      MyApplicationTheme { Surface { DashboardScreen(profile, logs) { saved = it } } }
    }
    compose.onNodeWithText("增加紀錄").performClick()
    compose.onAllNodes(hasSetTextAction())[0].performTextReplacement("66,4")
    compose.onAllNodes(hasSetTextAction())[1].performTextInput("after breakfast")
    restoration.emulateSavedInstanceStateRestore()
    compose.onNodeWithText("+0.1").performClick()
    compose.onNodeWithText("儲存紀錄").performScrollTo().performClick()
    assertEquals(66.5, requireNotNull(saved).weightKg, 0.00001)
    assertEquals("after breakfast", saved?.note)
  }

  @Test
  fun historyOverwriteWaitsForConfirmationAndKeepsHistoricalHeightAndTime() {
    var saved: WeightLog? = null
    val old = logs.first().copy(heightCm = 166.0)
    compose.setContent {
      MyApplicationTheme {
        Surface { HistoryScreen(profile, listOf(old), onSaveLog = { saved = it }, onDeleteLog = { fail() }) }
      }
    }
    compose.onNodeWithText("增加紀錄").performClick()
    compose.onNodeWithText("+0.5").performClick()
    compose.onNodeWithText("儲存紀錄").performScrollTo().performClick()
    assertNull(saved)
    compose.onNodeWithText("覆蓋").performClick()
    assertEquals(old.copy(weightKg = 65.5, note = ""), saved)
  }

  @Test
  fun settingsKeepOriginalPrecisionWhenChangingUnitsAndRestoringState() {
    val restoration = StateRestorationTester(compose)
    restoration.setContent {
      MyApplicationTheme { Surface { SettingsScreen(viewModel(), profile) } }
    }
    compose.onNodeWithText("英制 (lb / 吋)").performClick()
    compose.onNodeWithText("個人身高 (吋)").assertExists()
    compose.onNodeWithText("66.9").assertIsDisplayed()
    restoration.emulateSavedInstanceStateRestore()
    compose.onNodeWithText("66.9").assertIsDisplayed()
    compose.onNodeWithText("公制 (kg / cm)").performClick()
    compose.onNodeWithText("170.0").assertIsDisplayed()
    compose.onNodeWithContentDescription("儲存設定").assertDoesNotExist()
  }

  @Test
  fun onboardingStoresImperialTargetAtTheSameScaleAsCurrentWeight() {
    var result: UserProfile? = null
    var weight = 0.0
    compose.setContent {
      MyApplicationTheme {
        OnboardingScreen(UserProfile(isMetricUnit = false, language = "en-US")) { user, kg ->
          result = user
          weight = kg
        }
      }
    }
    compose.onNodeWithText("Next Step").performScrollTo().performClick()
    compose.onNodeWithText("Next").performScrollTo().performClick()
    val fields = compose.onAllNodes(hasSetTextAction())
    fields[0].performTextInput("70")
    fields[1].performTextInput("150")
    fields[2].performTextInput("30")
    compose.onNodeWithText("Analyze BMI", substring = true).performScrollTo().performClick()
    compose.onNodeWithText("Next: Set Target").performScrollTo().performClick()
    compose.onNode(hasSetTextAction()).performTextReplacement("150")
    compose.onNodeWithText("Start My Fitness Journey").performScrollTo().performClick()
    assertEquals(177.8, requireNotNull(result).heightCm, 0.00001)
    assertEquals(150.0 / 2.20462, weight, 0.00001)
    assertEquals(weight, requireNotNull(result).targetWeightKg, 0.00001)
  }

  @Test
  fun monthlyChartInDarkModeUsesPounds() {
    val imperial = profile.copy(language = "en-US", isMetricUnit = false)
    compose.setContent {
      MyApplicationTheme(darkTheme = true) { Surface { HistoryScreen(imperial, logs, {}, {}) } }
    }
    compose.onNodeWithText("Month").performClick()
    compose.onNodeWithContentDescription("Target 132.3 lb").assertIsDisplayed()
    compose.onNodeWithText("143.3 lb").assertIsDisplayed()
    compose.onRoot().captureRoboImage()
  }
}
