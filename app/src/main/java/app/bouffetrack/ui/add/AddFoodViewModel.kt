package app.bouffetrack.ui.add

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.bouffetrack.data.repository.NutritionRepository
import app.bouffetrack.domain.model.DishHistoryItem
import app.bouffetrack.domain.model.FoodItem
import app.bouffetrack.domain.model.FoodSource
import app.bouffetrack.domain.model.MealEntry
import app.bouffetrack.domain.model.MealType
import app.bouffetrack.domain.model.NovaGroup
import app.bouffetrack.domain.model.NutriScore
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class OnlineSearchState(
    val isLoading: Boolean = false,
    val results: List<FoodItem> = emptyList(),
    val error: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class AddFoodViewModel @Inject constructor(
    private val repository: NutritionRepository
) : ViewModel() {

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    val localResults: StateFlow<List<FoodItem>> = _query
        .flatMapLatest { q -> repository.searchLocalFoods(q) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val dishHistory: StateFlow<List<DishHistoryItem>> = repository.observeDishHistory()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    fun quickLogHistoryDish(
        dish: DishHistoryItem,
        date: String,
        mealType: MealType,
        onSaved: () -> Unit
    ) {
        viewModelScope.launch {
            repository.addMealEntry(dish.toMealEntry(date = date, mealType = mealType))
            onSaved()
        }
    }

    private val _onlineState = MutableStateFlow(OnlineSearchState())
    val onlineState: StateFlow<OnlineSearchState> = _onlineState.asStateFlow()

    fun updateQuery(newQuery: String) {
        _query.value = newQuery
    }

    fun searchOpenFoodFacts() {
        val currentQuery = _query.value.trim()
        if (currentQuery.length < 2) {
            _onlineState.value = OnlineSearchState(error = "Tape au moins 2 caractères.")
            return
        }
        viewModelScope.launch {
            _onlineState.value = OnlineSearchState(isLoading = true)
            repository.searchOnlineOpenFoodFacts(currentQuery)
                .onSuccess { items ->
                    _onlineState.value = OnlineSearchState(results = items)
                }
                .onFailure { err ->
                    _onlineState.value = OnlineSearchState(
                        error = err.message ?: "Erreur réseau Open Food Facts."
                    )
                }
        }
    }

    fun toggleFavorite(item: FoodItem) {
        if (item.id <= 0L) return
        viewModelScope.launch {
            repository.toggleFavorite(item.id, !item.isFavorite)
        }
    }

    fun logFood(
        food: FoodItem,
        date: String,
        mealType: MealType,
        quantityGrams: Double,
        onSaved: () -> Unit
    ) {
        viewModelScope.launch {
            if (food.source == FoodSource.OPEN_FOOD_FACTS && food.id == 0L) {
                repository.saveCustomFood(food)
            }
            val entry = MealEntry.fromFoodItem(
                food = food,
                date = date,
                mealType = mealType,
                quantityGrams = quantityGrams.coerceAtLeast(1.0)
            )
            repository.addMealEntry(entry)
            onSaved()
        }
    }

    fun saveAndLogManualFood(
        name: String,
        brand: String,
        quantityGrams: Double,
        caloriesPer100g: Double,
        proteinPer100g: Double,
        carbsPer100g: Double,
        fatPer100g: Double,
        fiberPer100g: Double,
        nutriScore: NutriScore,
        novaGroup: NovaGroup,
        date: String,
        mealType: MealType,
        saveToLibrary: Boolean,
        onSaved: () -> Unit
    ) {
        viewModelScope.launch {
            val food = FoodItem(
                name = name.trim(),
                brand = brand.trim(),
                caloriesPer100g = caloriesPer100g,
                proteinPer100g = proteinPer100g,
                carbsPer100g = carbsPer100g,
                fatPer100g = fatPer100g,
                fiberPer100g = fiberPer100g,
                nutriScore = nutriScore,
                novaGroup = novaGroup,
                source = FoodSource.MANUAL
            )
            if (saveToLibrary) {
                repository.saveCustomFood(food)
            }
            repository.addMealEntry(
                MealEntry.fromFoodItem(
                    food = food,
                    date = date,
                    mealType = mealType,
                    quantityGrams = quantityGrams.coerceAtLeast(1.0)
                )
            )
            onSaved()
        }
    }
}
