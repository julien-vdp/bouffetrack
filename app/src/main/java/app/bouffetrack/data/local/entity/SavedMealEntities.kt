package app.bouffetrack.data.local.entity

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import app.bouffetrack.domain.model.CoachChatMessage
import app.bouffetrack.domain.model.FoodSource
import app.bouffetrack.domain.model.MealType
import app.bouffetrack.domain.model.NovaGroup
import app.bouffetrack.domain.model.NutriScore
import app.bouffetrack.domain.model.SavedMeal
import app.bouffetrack.domain.model.SavedMealItem

@Entity(tableName = "saved_meals")
data class SavedMealEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val defaultMealType: String,
    val photoPath: String? = null,
    val source: String,
    val timesUsed: Int = 1,
    val createdAtMillis: Long,
    val lastUsedMillis: Long
)

@Entity(
    tableName = "saved_meal_items",
    foreignKeys = [
        ForeignKey(
            entity = SavedMealEntity::class,
            parentColumns = ["id"],
            childColumns = ["savedMealId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["savedMealId"])]
)
data class SavedMealItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val savedMealId: Long,
    val foodName: String,
    val brand: String,
    val source: String,
    val quantityGrams: Double,
    val caloriesKcal: Double,
    val proteinGrams: Double,
    val carbsGrams: Double,
    val sugarsGrams: Double,
    val fatGrams: Double,
    val saturatedFatGrams: Double,
    val fiberGrams: Double,
    val saltGrams: Double,
    val nutriScore: String,
    val novaGroup: String
) {
    fun toDomain(): SavedMealItem = SavedMealItem(
        id = id,
        savedMealId = savedMealId,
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
        novaGroup = NovaGroup.fromRaw(novaGroup)
    )

    companion object {
        fun fromDomain(savedMealId: Long, item: SavedMealItem): SavedMealItemEntity =
            SavedMealItemEntity(
                id = 0,
                savedMealId = savedMealId,
                foodName = item.foodName,
                brand = item.brand,
                source = item.source.name,
                quantityGrams = item.quantityGrams,
                caloriesKcal = item.caloriesKcal,
                proteinGrams = item.proteinGrams,
                carbsGrams = item.carbsGrams,
                sugarsGrams = item.sugarsGrams,
                fatGrams = item.fatGrams,
                saturatedFatGrams = item.saturatedFatGrams,
                fiberGrams = item.fiberGrams,
                saltGrams = item.saltGrams,
                nutriScore = item.nutriScore.name,
                novaGroup = item.novaGroup.name
            )
    }
}

data class SavedMealWithItems(
    @Embedded val meal: SavedMealEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "savedMealId"
    )
    val items: List<SavedMealItemEntity>
) {
    fun toDomain(): SavedMeal = SavedMeal(
        id = meal.id,
        name = meal.name,
        defaultMealType = MealType.fromString(meal.defaultMealType),
        photoPath = meal.photoPath,
        source = FoodSource.fromString(meal.source),
        timesUsed = meal.timesUsed,
        createdAtMillis = meal.createdAtMillis,
        lastUsedMillis = meal.lastUsedMillis,
        items = items.map { it.toDomain() }
    )
}

@Entity(tableName = "coach_messages")
data class CoachMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val isFromUser: Boolean,
    val content: String,
    val timestampMillis: Long
) {
    fun toDomain(): CoachChatMessage = CoachChatMessage(
        id = id,
        isFromUser = isFromUser,
        content = content,
        timestampMillis = timestampMillis
    )
}
