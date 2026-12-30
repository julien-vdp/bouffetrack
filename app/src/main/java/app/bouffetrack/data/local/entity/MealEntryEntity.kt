package app.bouffetrack.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import app.bouffetrack.domain.model.FoodSource
import app.bouffetrack.domain.model.MealEntry
import app.bouffetrack.domain.model.MealType
import app.bouffetrack.domain.model.NovaGroup
import app.bouffetrack.domain.model.NutriScore

@Entity(
    tableName = "meal_entries",
    indices = [Index(value = ["date"])]
)
data class MealEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: String,
    val timestampMillis: Long,
    val mealType: String,
    val foodName: String,
    val brand: String = "",
    val source: String,
    val quantityGrams: Double,
    val caloriesKcal: Double,
    val proteinGrams: Double,
    val carbsGrams: Double,
    val sugarsGrams: Double = 0.0,
    val fatGrams: Double,
    val saturatedFatGrams: Double = 0.0,
    val fiberGrams: Double = 0.0,
    val saltGrams: Double = 0.0,
    val nutriScore: String = NutriScore.UNKNOWN.name,
    val novaGroup: String = NovaGroup.UNKNOWN.name,
    val notes: String = ""
) {
    fun toDomain(): MealEntry = MealEntry(
        id = id,
        date = date,
        timestampMillis = timestampMillis,
        mealType = MealType.fromString(mealType),
        foodName = foodName,
        brand = brand,
        source = FoodSource.fromString(source),
        quantityGrams = quantityGrams,
        caloriesKcal = caloriesKcal,
        proteinGrams = proteinGrams,
        carbsGrams = carbsGrams,
        sugarsGrams = sugarsGrams,
        fatGrams = fatGrams,
        saturatedFatGrams = saturatedFatGrams,
        fiberGrams = fiberGrams,
        saltGrams = saltGrams,
        nutriScore = NutriScore.fromRaw(nutriScore),
        novaGroup = NovaGroup.fromRaw(novaGroup),
        notes = notes
    )

    companion object {
        fun fromDomain(entry: MealEntry): MealEntryEntity = MealEntryEntity(
            id = entry.id,
            date = entry.date,
            timestampMillis = entry.timestampMillis,
            mealType = entry.mealType.name,
            foodName = entry.foodName,
            brand = entry.brand,
            source = entry.source.name,
            quantityGrams = entry.quantityGrams,
            caloriesKcal = entry.caloriesKcal,
            proteinGrams = entry.proteinGrams,
            carbsGrams = entry.carbsGrams,
            sugarsGrams = entry.sugarsGrams,
            fatGrams = entry.fatGrams,
            saturatedFatGrams = entry.saturatedFatGrams,
            fiberGrams = entry.fiberGrams,
            saltGrams = entry.saltGrams,
            nutriScore = entry.nutriScore.name,
            novaGroup = entry.novaGroup.name,
            notes = entry.notes
        )
    }
}
