package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.database.AppDatabase
import com.example.data.database.UserProfile
import com.example.data.database.WeightLog
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class WeightRepository(private val database: AppDatabase) {
    private val weightDao = database.weightDao()
    private val userProfileDao = database.userProfileDao()

    val dashboardLogs: Flow<List<WeightLog>> = weightDao.getDashboardLogs()
    val allLogs: Flow<List<WeightLog>> = weightDao.getAllLogs()

    suspend fun getRecentLogs(limit: Int) = weightDao.getRecentLogs(limit)

    // Expose user profile with default fallback if database is empty
    val userProfile: Flow<UserProfile> = userProfileDao.getUserProfile().map { profile ->
        profile ?: UserProfile()
    }

    suspend fun getUserProfileDirect(): UserProfile {
        return userProfileDao.getUserProfileDirect() ?: UserProfile()
    }

    suspend fun completeOnboarding(profile: UserProfile, initialWeightKg: Double, timestamp: Long) {
        database.withTransaction {
            // A second tap while the profile flow is catching up must not add another log.
            if (userProfileDao.getUserProfileDirect()?.isOnboarded == true) return@withTransaction
            userProfileDao.saveUserProfile(profile.copy(isOnboarded = true))
            weightDao.insertLog(
                WeightLog(
                    weightKg = initialWeightKg,
                    heightCm = profile.heightCm,
                    timestamp = timestamp,
                    note = if (profile.language == "en-US") "Initial Setup Weight" else "初始建檔體重紀錄"
                )
            )
        }
    }

    suspend fun saveLog(log: WeightLog) {
        if (log.id == 0) weightDao.insertLog(log) else weightDao.updateLog(log)
    }

    suspend fun replaceLogs(logs: List<WeightLog>) {
        database.withTransaction {
            weightDao.deleteAllLogs()
            weightDao.insertLogs(logs)
        }
    }

    suspend fun deleteLog(log: WeightLog) {
        weightDao.deleteLog(log)
    }

    suspend fun resetProfile() {
        database.withTransaction {
            weightDao.deleteAllLogs()
            userProfileDao.saveUserProfile(UserProfile())
        }
    }

    suspend fun deleteAllLogs() {
        weightDao.deleteAllLogs()
    }

    suspend fun saveUserProfile(profile: UserProfile) {
        userProfileDao.saveUserProfile(profile)
    }
}
