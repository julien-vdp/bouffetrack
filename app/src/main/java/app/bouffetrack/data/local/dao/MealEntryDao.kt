package app.bouffetrack.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import app.bouffetrack.data.local.entity.MealEntryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MealEntryDao {

    @Query("SELECT * FROM meal_entries WHERE date = :date ORDER BY timestampMillis ASC")
    fun observeEntriesForDate(date: String): Flow<List<MealEntryEntity>>

    @Query("SELECT * FROM meal_entries WHERE date >= :startDate AND date <= :endDate ORDER BY date ASC, timestampMillis ASC")
    fun observeEntriesInRange(startDate: String, endDate: String): Flow<List<MealEntryEntity>>

    @Query("SELECT * FROM meal_entries WHERE date >= :startDate AND date <= :endDate ORDER BY date ASC, timestampMillis ASC")
    suspend fun getEntriesInRange(startDate: String, endDate: String): List<MealEntryEntity>

    @Query("SELECT * FROM meal_entries ORDER BY timestampMillis DESC LIMIT 500")
    fun observeRecentEntries(): Flow<List<MealEntryEntity>>

    @Query("SELECT DISTINCT date FROM meal_entries ORDER BY date DESC")
    fun observeLoggedDates(): Flow<List<String>>

    @Query("SELECT DISTINCT date FROM meal_entries ORDER BY date DESC")
    suspend fun getLoggedDates(): List<String>

    @Query("SELECT * FROM meal_entries ORDER BY date ASC, timestampMillis ASC")
    suspend fun getAllEntries(): List<MealEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: MealEntryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entries: List<MealEntryEntity>)

    @Query("DELETE FROM meal_entries WHERE id = :id")
    suspend fun deleteById(id: Long)
}
