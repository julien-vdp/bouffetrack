package app.bouffetrack.data.local

import android.content.Context
import app.bouffetrack.data.local.dao.FoodItemDao
import app.bouffetrack.data.local.entity.FoodItemEntity
import app.bouffetrack.domain.model.FoodSource
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
private data class CiqualFoodDto(
    val name: String,
    val caloriesPer100g: Double,
    val proteinPer100g: Double,
    val carbsPer100g: Double,
    val sugarsPer100g: Double = 0.0,
    val fatPer100g: Double,
    val saturatedFatPer100g: Double = 0.0,
    val fiberPer100g: Double = 0.0,
    val saltPer100g: Double = 0.0,
    val nutriScore: String = "UNKNOWN",
    val novaGroup: String = "GROUP_1"
)

@Singleton
class CiqualAssetLoader @Inject constructor(
    @ApplicationContext private val context: Context,
    private val foodItemDao: FoodItemDao,
    private val json: Json
) {
    suspend fun seedIfEmpty() = withContext(Dispatchers.IO) {
        runCatching {
            val existingNames = foodItemDao.getCiqualNames().toSet()
            val raw = context.assets.open("ciqual_foods.json").bufferedReader().use { it.readText() }
            val dtos = json.decodeFromString<List<CiqualFoodDto>>(raw)
            val missing = dtos.filterNot { it.name in existingNames }
            if (missing.isEmpty()) return@withContext
            val entities = missing.map { dto ->
                FoodItemEntity(
                    name = dto.name,
                    brand = "ANSES Ciqual",
                    caloriesPer100g = dto.caloriesPer100g,
                    proteinPer100g = dto.proteinPer100g,
                    carbsPer100g = dto.carbsPer100g,
                    sugarsPer100g = dto.sugarsPer100g,
                    fatPer100g = dto.fatPer100g,
                    saturatedFatPer100g = dto.saturatedFatPer100g,
                    fiberPer100g = dto.fiberPer100g,
                    saltPer100g = dto.saltPer100g,
                    nutriScore = dto.nutriScore,
                    novaGroup = dto.novaGroup,
                    source = FoodSource.CIQUAL.name
                )
            }
            foodItemDao.insertAll(entities)
        }
    }
}
