package app.bouffetrack.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import app.bouffetrack.data.local.entity.HealthLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface HealthLogDao {

    @Query("SELECT * FROM health_logs ORDER BY timestampMillis DESC LIMIT 60")
    fun observeRecentLogs(): Flow<List<HealthLogEntity>>

    @Query("SELECT * FROM health_logs ORDER BY timestampMillis DESC")
    suspend fun getAllLogs(): List<HealthLogEntity>

    @Query("SELECT * FROM health_logs WHERE date = :date ORDER BY timestampMillis DESC")
    fun observeLogsForDate(date: String): Flow<List<HealthLogEntity>>

    @Query("SELECT * FROM health_logs WHERE date >= :startDate AND date <= :endDate ORDER BY date ASC, timestampMillis ASC")
    fun observeLogsInRange(startDate: String, endDate: String): Flow<List<HealthLogEntity>>

    @Query("SELECT * FROM health_logs WHERE weightKg IS NOT NULL ORDER BY timestampMillis DESC LIMIT 1")
    fun observeLatestWeightLog(): Flow<HealthLogEntity?>

    @Query("SELECT * FROM health_logs WHERE systolicMmHg IS NOT NULL AND diastolicMmHg IS NOT NULL ORDER BY timestampMillis DESC LIMIT 1")
    fun observeLatestBloodPressureLog(): Flow<HealthLogEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: HealthLogEntity): Long

    @Query("DELETE FROM health_logs WHERE id = :id")
    suspend fun deleteById(id: Long)
}
