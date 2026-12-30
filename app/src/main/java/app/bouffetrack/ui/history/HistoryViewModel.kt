package app.bouffetrack.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.bouffetrack.data.repository.NutritionRepository
import app.bouffetrack.domain.model.DishHistoryItem
import app.bouffetrack.domain.model.FoodSource
import app.bouffetrack.domain.model.MealType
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

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val repository: NutritionRepository
) : ViewModel() {

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _sourceFilter = MutableStateFlow<FoodSource?>(null)
    val sourceFilter: StateFlow<FoodSource?> = _sourceFilter.asStateFlow()

    private val _feedback = MutableStateFlow<String?>(null)
    val feedback: StateFlow<String?> = _feedback.asStateFlow()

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

    fun clearFeedback() {
        _feedback.value = null
    }
}
