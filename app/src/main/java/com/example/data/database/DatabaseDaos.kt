package com.example.data.database

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface WeightDao {
    @Query("SELECT * FROM weight_logs ORDER BY timestamp DESC, id DESC")
    fun getAllLogs(): Flow<List<WeightLog>>

    // Only the latest and starting measurements are needed before the history tab opens.
    @Query("""
        SELECT * FROM weight_logs WHERE id IN (
            (SELECT id FROM weight_logs ORDER BY timestamp DESC, id DESC LIMIT 1),
            (SELECT id FROM weight_logs ORDER BY timestamp ASC, id ASC LIMIT 1)
        ) ORDER BY timestamp DESC, id DESC
    """)
    fun getDashboardLogs(): Flow<List<WeightLog>>

    @Query("SELECT * FROM weight_logs ORDER BY timestamp DESC, id DESC LIMIT :limit")
    suspend fun getRecentLogs(limit: Int): List<WeightLog>

    @Insert
    suspend fun insertLog(log: WeightLog)

    @Insert
    suspend fun insertLogs(logs: List<WeightLog>)

    @Update
    suspend fun updateLog(log: WeightLog)

    @Delete
    suspend fun deleteLog(log: WeightLog)

    @Query("DELETE FROM weight_logs")
    suspend fun deleteAllLogs()
}

@Dao
interface UserProfileDao {
    @Query("SELECT * FROM user_profile WHERE id = 1 LIMIT 1")
    fun getUserProfile(): Flow<UserProfile?>

    @Query("SELECT * FROM user_profile WHERE id = 1 LIMIT 1")
    suspend fun getUserProfileDirect(): UserProfile?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveUserProfile(profile: UserProfile)
}
