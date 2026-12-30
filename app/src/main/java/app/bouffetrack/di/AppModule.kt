package app.bouffetrack.di

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import app.bouffetrack.data.local.BouffetrackDatabase
import app.bouffetrack.data.local.dao.CoachMessageDao
import app.bouffetrack.data.local.dao.FoodItemDao
import app.bouffetrack.data.local.dao.HealthLogDao
import app.bouffetrack.data.local.dao.MealEntryDao
import app.bouffetrack.data.local.dao.SavedMealDao
import app.bouffetrack.data.remote.GeminiMealPhotoAnalyzer
import app.bouffetrack.data.remote.MealPhotoAnalyzer
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    @Provides
    @Singleton
    fun provideHttpClient(json: Json): HttpClient = HttpClient(OkHttp) {
        engine {
            config {
                connectTimeout(20, TimeUnit.SECONDS)
                readTimeout(45, TimeUnit.SECONDS)
                writeTimeout(45, TimeUnit.SECONDS)
            }
        }
        install(ContentNegotiation) {
            json(json)
        }
    }

    private val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE food_items ADD COLUMN packageQuantityGrams REAL")
            db.execSQL("ALTER TABLE food_items ADD COLUMN servingQuantityGrams REAL")
            db.execSQL("ALTER TABLE food_items ADD COLUMN packageLabel TEXT NOT NULL DEFAULT ''")
        }
    }

    private val MIGRATION_2_3 = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `saved_meals` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `name` TEXT NOT NULL,
                    `defaultMealType` TEXT NOT NULL,
                    `photoPath` TEXT,
                    `source` TEXT NOT NULL,
                    `timesUsed` INTEGER NOT NULL,
                    `createdAtMillis` INTEGER NOT NULL,
                    `lastUsedMillis` INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `saved_meal_items` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `savedMealId` INTEGER NOT NULL,
                    `foodName` TEXT NOT NULL,
                    `brand` TEXT NOT NULL,
                    `source` TEXT NOT NULL,
                    `quantityGrams` REAL NOT NULL,
                    `caloriesKcal` REAL NOT NULL,
                    `proteinGrams` REAL NOT NULL,
                    `carbsGrams` REAL NOT NULL,
                    `sugarsGrams` REAL NOT NULL,
                    `fatGrams` REAL NOT NULL,
                    `saturatedFatGrams` REAL NOT NULL,
                    `fiberGrams` REAL NOT NULL,
                    `saltGrams` REAL NOT NULL,
                    `nutriScore` TEXT NOT NULL,
                    `novaGroup` TEXT NOT NULL,
                    FOREIGN KEY(`savedMealId`) REFERENCES `saved_meals`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_saved_meal_items_savedMealId` ON `saved_meal_items` (`savedMealId`)"
            )
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `coach_messages` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `isFromUser` INTEGER NOT NULL,
                    `content` TEXT NOT NULL,
                    `timestampMillis` INTEGER NOT NULL
                )
                """.trimIndent()
            )
        }
    }

    private val MIGRATION_3_4 = object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `health_logs` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `date` TEXT NOT NULL,
                    `timestampMillis` INTEGER NOT NULL,
                    `weightKg` REAL,
                    `systolicMmHg` INTEGER,
                    `diastolicMmHg` INTEGER,
                    `pulseBpm` INTEGER,
                    `notes` TEXT NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_health_logs_date` ON `health_logs` (`date`)"
            )
        }
    }

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): BouffetrackDatabase =
        Room.databaseBuilder(
            context,
            BouffetrackDatabase::class.java,
            "bouffetrack.db"
        ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4).build()

    @Provides
    fun provideFoodItemDao(db: BouffetrackDatabase): FoodItemDao = db.foodItemDao()

    @Provides
    fun provideMealEntryDao(db: BouffetrackDatabase): MealEntryDao = db.mealEntryDao()

    @Provides
    fun provideSavedMealDao(db: BouffetrackDatabase): SavedMealDao = db.savedMealDao()

    @Provides
    fun provideCoachMessageDao(db: BouffetrackDatabase): CoachMessageDao = db.coachMessageDao()

    @Provides
    fun provideHealthLogDao(db: BouffetrackDatabase): HealthLogDao = db.healthLogDao()
}

@Module
@InstallIn(SingletonComponent::class)
abstract class AnalyzerBindingsModule {

    @Binds
    @Singleton
    abstract fun bindMealPhotoAnalyzer(impl: GeminiMealPhotoAnalyzer): MealPhotoAnalyzer
}
