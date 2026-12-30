package app.bouffetrack.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import app.bouffetrack.domain.model.FoodItem
import app.bouffetrack.domain.model.FoodSource
import app.bouffetrack.domain.model.NovaGroup
import app.bouffetrack.domain.model.NutriScore

@Entity(
    tableName = "food_items",
    indices = [
        Index(value = ["barcode"]),
        Index(value = ["name"])
    ]
)
data class FoodItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val brand: String = "",
    val barcode: String? = null,
    val caloriesPer100g: Double,
    val proteinPer100g: Double,
    val carbsPer100g: Double,
    val sugarsPer100g: Double = 0.0,
    val fatPer100g: Double,
    val saturatedFatPer100g: Double = 0.0,
    val fiberPer100g: Double = 0.0,
    val saltPer100g: Double = 0.0,
    val nutriScore: String = NutriScore.UNKNOWN.name,
    val novaGroup: String = NovaGroup.UNKNOWN.name,
    val source: String = FoodSource.MANUAL.name,
    val imageUrl: String? = null,
    val isFavorite: Boolean = false,
    val packageQuantityGrams: Double? = null,
    val servingQuantityGrams: Double? = null,
    val packageLabel: String = ""
) {
    fun toDomain(): FoodItem = FoodItem(
        id = id,
        name = name,
        brand = brand,
        barcode = barcode,
        caloriesPer100g = caloriesPer100g,
        proteinPer100g = proteinPer100g,
        carbsPer100g = carbsPer100g,
        sugarsPer100g = sugarsPer100g,
        fatPer100g = fatPer100g,
        saturatedFatPer100g = saturatedFatPer100g,
        fiberPer100g = fiberPer100g,
        saltPer100g = saltPer100g,
        nutriScore = NutriScore.fromRaw(nutriScore),
        novaGroup = NovaGroup.fromRaw(novaGroup),
        source = FoodSource.fromString(source),
        imageUrl = imageUrl,
        isFavorite = isFavorite,
        packageQuantityGrams = packageQuantityGrams,
        servingQuantityGrams = servingQuantityGrams,
        packageLabel = packageLabel
    )

    companion object {
        fun fromDomain(item: FoodItem): FoodItemEntity = FoodItemEntity(
            id = item.id,
            name = item.name,
            brand = item.brand,
            barcode = item.barcode,
            caloriesPer100g = item.caloriesPer100g,
            proteinPer100g = item.proteinPer100g,
            carbsPer100g = item.carbsPer100g,
            sugarsPer100g = item.sugarsPer100g,
            fatPer100g = item.fatPer100g,
            saturatedFatPer100g = item.saturatedFatPer100g,
            fiberPer100g = item.fiberPer100g,
            saltPer100g = item.saltPer100g,
            nutriScore = item.nutriScore.name,
            novaGroup = item.novaGroup.name,
            source = item.source.name,
            imageUrl = item.imageUrl,
            isFavorite = item.isFavorite,
            packageQuantityGrams = item.packageQuantityGrams,
            servingQuantityGrams = item.servingQuantityGrams,
            packageLabel = item.packageLabel
        )
    }
}
