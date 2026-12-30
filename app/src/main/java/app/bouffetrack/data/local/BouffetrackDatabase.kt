package app.bouffetrack.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import app.bouffetrack.data.local.dao.CoachMessageDao
import app.bouffetrack.data.local.dao.FoodItemDao
import app.bouffetrack.data.local.dao.HealthLogDao
import app.bouffetrack.data.local.dao.MealEntryDao
import app.bouffetrack.data.local.dao.SavedMealDao
import app.bouffetrack.data.local.entity.CoachMessageEntity
import app.bouffetrack.data.local.entity.FoodItemEntity
import app.bouffetrack.data.local.entity.HealthLogEntity
import app.bouffetrack.data.local.entity.MealEntryEntity
import app.bouffetrack.data.local.entity.SavedMealEntity
import app.bouffetrack.data.local.entity.SavedMealItemEntity

@Database(
    entities = [
        FoodItemEntity::class,
        MealEntryEntity::class,
        SavedMealEntity::class,
        SavedMealItemEntity::class,
        CoachMessageEntity::class,
        HealthLogEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class BouffetrackDatabase : RoomDatabase() {
    abstract fun foodItemDao(): FoodItemDao
    abstract fun mealEntryDao(): MealEntryDao
    abstract fun savedMealDao(): SavedMealDao
    abstract fun coachMessageDao(): CoachMessageDao
    abstract fun healthLogDao(): HealthLogDao
}
