package com.example

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.database.AppDatabase
import com.example.data.database.UserProfile
import com.example.data.database.WeightLog
import com.example.data.repository.WeightRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WeightRepositoryTest {
  private val db = Room.inMemoryDatabaseBuilder(
    ApplicationProvider.getApplicationContext(), AppDatabase::class.java
  ).build()
  private val repository = WeightRepository(db)

  @After
  fun close() = db.close()

  @Test
  fun onboardingUsesSubmittedHeightAndOnlyCreatesOneRecord() = runBlocking {
    val profile = UserProfile(heightCm = 160.0, itemsPerPage = 5, weekStartDay = 1)
    repository.completeOnboarding(profile, 64.0, 1000)
    repository.completeOnboarding(profile, 65.0, 1001)
    val log = repository.allLogs.first().single()
    assertEquals(25.0, log.bmi, 0.001)
    assertEquals(1000L, log.timestamp)
    assertEquals(profile.copy(isOnboarded = true), repository.getUserProfileDirect())
  }

  @Test
  fun dashboardOnlyLoadsTheLatestAndStartingMeasurements() = runBlocking {
    val logs = List(30) { WeightLog(it + 1, 65.0, 165.0, (it / 2).toLong()) }
    repository.replaceLogs(logs)
    assertEquals(listOf(logs.last(), logs.first()), repository.dashboardLogs.first())
    assertEquals(logs.takeLast(15).reversed(), repository.getRecentLogs(15))
    repository.replaceLogs(listOf(logs.first()))
    assertEquals(listOf(logs.first()), repository.dashboardLogs.first())
  }

  @Test
  fun updatingRecordDoesNotReplaceItsIdOrDeleteOtherMeasurements() = runBlocking {
    val original = WeightLog(1, 64.0, 160.0, 1000, "first")
    val other = original.copy(id = 2, timestamp = 2000)
    repository.replaceLogs(listOf(original, other))
    val edit = original.copy(weightKg = 65.0, note = "new")
    repository.saveLog(edit)
    assertEquals(listOf(other, edit), repository.allLogs.first())
    repository.resetProfile()
    assertTrue(repository.allLogs.first().isEmpty())
    assertFalse(repository.getUserProfileDirect().isOnboarded)
  }
}
