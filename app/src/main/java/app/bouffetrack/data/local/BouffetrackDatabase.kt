package app.bouffetrack.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import app.bouffetrack.data.local.dao.FoodItemDao
import app.bouffetrack.data.local.dao.MealEntryDao
import app.bouffetrack.data.local.entity.FoodItemEntity
import app.bouffetrack.data.local.entity.MealEntryEntity

@Database(
    entities = [
        FoodItemEntity::class,
        MealEntryEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class BouffetrackDatabase : RoomDatabase() {
    abstract fun foodItemDao(): FoodItemDao
    abstract fun mealEntryDao(): MealEntryDao
}
