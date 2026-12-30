package app.bouffetrack.ui.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.bouffetrack.data.local.UserPreferencesRepository
import app.bouffetrack.data.repository.NutritionRepository
import app.bouffetrack.domain.model.DailyGoals
import app.bouffetrack.domain.model.DailySummary
import app.bouffetrack.domain.model.DishHistoryItem
import app.bouffetrack.domain.model.MealEntry
import app.bouffetrack.domain.model.MealType
import app.bouffetrack.domain.util.NutritionQualityCalculator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class TodayUiState(
    val selectedDate: LocalDate = LocalDate.now(),
    val summary: DailySummary = NutritionQualityCalculator.summarize(LocalDate.now().toString(), emptyList()),
    val goals: DailyGoals = DailyGoals(),
    val recentDishes: List<DishHistoryItem> = emptyList()
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class TodayViewModel @Inject constructor(
    private val repository: NutritionRepository,
    preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val selectedDateFlow = MutableStateFlow(LocalDate.now())

    private val summaryFlow = selectedDateFlow.flatMapLatest { date ->
        repository.observeDailySummary(date.toString())
    }

    val uiState: StateFlow<TodayUiState> = combine(
        selectedDateFlow,
        summaryFlow,
        preferencesRepository.settingsFlow,
        repository.observeDishHistory()
    ) { date, summary, settings, history ->
        TodayUiState(
            selectedDate = date,
            summary = summary,
            goals = settings.goals,
            recentDishes = history.take(6)
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TodayUiState()
    )

    fun previousDay() {
        selectedDateFlow.value = selectedDateFlow.value.minusDays(1)
    }

    fun nextDay() {
        val next = selectedDateFlow.value.plusDays(1)
        if (!next.isAfter(LocalDate.now())) {
            selectedDateFlow.value = next
        }
    }

    fun selectToday() {
        selectedDateFlow.value = LocalDate.now()
    }

    fun deleteEntry(id: Long) {
        viewModelScope.launch {
            repository.deleteMealEntry(id)
        }
    }

    fun duplicateEntryToToday(entry: MealEntry) {
        viewModelScope.launch {
            repository.addMealEntry(
                entry.copy(
                    id = 0,
                    date = selectedDateFlow.value.toString(),
                    timestampMillis = System.currentTimeMillis()
                )
            )
        }
    }

    fun quickLogHistoryDish(dish: DishHistoryItem, mealType: MealType) {
        viewModelScope.launch {
            repository.addMealEntry(
                dish.toMealEntry(
                    date = selectedDateFlow.value.toString(),
                    mealType = mealType
                )
            )
        }
    }
}
