package app.bouffetrack.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.bouffetrack.data.repository.NutritionRepository
import app.bouffetrack.domain.model.DishHistoryItem
import app.bouffetrack.domain.model.FoodSource
import app.bouffetrack.domain.model.MealType
import app.bouffetrack.domain.model.SavedMeal
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

enum class HistorySectionTab(val labelFr: String) {
    ALL("Tout"),
    SAVED_MEALS("Mes repas"),
    DISHES("Plats seuls")
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val repository: NutritionRepository
) : ViewModel() {

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _sectionTab = MutableStateFlow(HistorySectionTab.ALL)
    val sectionTab: StateFlow<HistorySectionTab> = _sectionTab.asStateFlow()

    private val _sourceFilter = MutableStateFlow<FoodSource?>(null)
    val sourceFilter: StateFlow<FoodSource?> = _sourceFilter.asStateFlow()

    private val _feedback = MutableStateFlow<String?>(null)
    val feedback: StateFlow<String?> = _feedback.asStateFlow()

    val savedMeals: StateFlow<List<SavedMeal>> = combine(
        _query.flatMapLatest { q -> repository.observeSavedMeals(q) },
        _sourceFilter
    ) { meals, filter ->
        if (filter == null) meals else meals.filter { it.source == filter }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val historyItems: StateFlow<List<DishHistoryItem>> = combine(
        _query.flatMapLatest { q -> repository.observeDishHistory(q) },
        _sourceFilter
    ) { items, filter ->
        if (filter == null) items else items.filter { it.source == filter }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    fun updateQuery(newQuery: String) {
        _query.value = newQuery
    }

    fun selectSectionTab(tab: HistorySectionTab) {
        _sectionTab.value = tab
    }

    fun selectSourceFilter(source: FoodSource?) {
        _sourceFilter.value = source
    }

    fun quickLogDish(
        item: DishHistoryItem,
        mealType: MealType,
        quantityGrams: Double = item.lastQuantityGrams,
        date: String = LocalDate.now().toString()
    ) {
        viewModelScope.launch {
            repository.addMealEntry(item.toMealEntry(date = date, mealType = mealType, quantityGrams = quantityGrams))
            _feedback.value = "« ${item.foodName} » ajouté dans ${mealType.labelFr}."
        }
    }

    fun quickLogSavedMeal(
        meal: SavedMeal,
        mealType: MealType = meal.defaultMealType,
        scale: Double = 1.0,
        date: String = LocalDate.now().toString()
    ) {
        viewModelScope.launch {
            repository.logSavedMeal(meal = meal, date = date, mealType = mealType, scale = scale)
            _feedback.value = "Repas « ${meal.name} » (${meal.items.size} aliment(s)) ajouté dans ${mealType.labelFr}."
        }
    }

    fun deleteSavedMeal(meal: SavedMeal) {
        viewModelScope.launch {
            repository.deleteSavedMeal(meal)
            _feedback.value = "Repas « ${meal.name} » supprimé."
        }
    }

    fun clearFeedback() {
        _feedback.value = null
    }
}
