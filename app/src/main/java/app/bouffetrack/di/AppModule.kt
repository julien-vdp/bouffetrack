package app.bouffetrack.di

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import app.bouffetrack.data.local.BouffetrackDatabase
import app.bouffetrack.data.local.dao.FoodItemDao
import app.bouffetrack.data.local.dao.MealEntryDao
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

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): BouffetrackDatabase =
        Room.databaseBuilder(
            context,
            BouffetrackDatabase::class.java,
            "bouffetrack.db"
        ).addMigrations(MIGRATION_1_2).build()

    @Provides
    fun provideFoodItemDao(db: BouffetrackDatabase): FoodItemDao = db.foodItemDao()

    @Provides
    fun provideMealEntryDao(db: BouffetrackDatabase): MealEntryDao = db.mealEntryDao()
}

@Module
@InstallIn(SingletonComponent::class)
abstract class AnalyzerBindingsModule {

    @Binds
    @Singleton
    abstract fun bindMealPhotoAnalyzer(impl: GeminiMealPhotoAnalyzer): MealPhotoAnalyzer
}
