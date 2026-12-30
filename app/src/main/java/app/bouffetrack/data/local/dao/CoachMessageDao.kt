package app.bouffetrack.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import app.bouffetrack.data.local.entity.CoachMessageEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CoachMessageDao {

    @Query("SELECT * FROM coach_messages ORDER BY timestampMillis ASC, id ASC")
    fun observeMessages(): Flow<List<CoachMessageEntity>>

    @Query("SELECT * FROM coach_messages ORDER BY timestampMillis DESC, id DESC LIMIT :limit")
    suspend fun getRecentMessages(limit: Int = 16): List<CoachMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(message: CoachMessageEntity): Long

    @Query("DELETE FROM coach_messages")
    suspend fun clearAll()
}
