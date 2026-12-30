package app.bouffetrack.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import app.bouffetrack.data.local.entity.SavedMealEntity
import app.bouffetrack.data.local.entity.SavedMealItemEntity
import app.bouffetrack.data.local.entity.SavedMealWithItems
import kotlinx.coroutines.flow.Flow

@Dao
interface SavedMealDao {

    @Transaction
    @Query("SELECT * FROM saved_meals ORDER BY lastUsedMillis DESC, timesUsed DESC")
    fun observeAllSavedMeals(): Flow<List<SavedMealWithItems>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMeal(meal: SavedMealEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItems(items: List<SavedMealItemEntity>)

    @Transaction
    suspend fun insertMealWithItems(
        meal: SavedMealEntity,
        itemsBuilder: (Long) -> List<SavedMealItemEntity>
    ): Long {
        val mealId = insertMeal(meal)
        insertItems(itemsBuilder(mealId))
        return mealId
    }

    @Query("UPDATE saved_meals SET timesUsed = timesUsed + 1, lastUsedMillis = :timestampMillis WHERE id = :id")
    suspend fun recordUsage(id: Long, timestampMillis: Long)

    @Query("DELETE FROM saved_meals WHERE id = :id")
    suspend fun deleteById(id: Long)
}
