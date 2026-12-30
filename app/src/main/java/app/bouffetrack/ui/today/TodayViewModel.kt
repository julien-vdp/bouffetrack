package app.bouffetrack.ui.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.bouffetrack.data.health.HealthConnectManager
import app.bouffetrack.data.local.UserPreferencesRepository
import app.bouffetrack.data.repository.NutritionRepository
import app.bouffetrack.domain.model.DailyGoals
import app.bouffetrack.domain.model.DailyHealthMetrics
import app.bouffetrack.domain.model.DailySummary
import app.bouffetrack.domain.model.DishHistoryItem
import app.bouffetrack.domain.model.HealthConnectStatus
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
    val recentDishes: List<DishHistoryItem> = emptyList(),
    val healthStatus: HealthConnectStatus = HealthConnectStatus.UNAVAILABLE,
    val healthConnected: Boolean = false,
    val healthMetrics: DailyHealthMetrics? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class TodayViewModel @Inject constructor(
    private val repository: NutritionRepository,
    private val healthConnectManager: HealthConnectManager,
    preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val selectedDateFlow = MutableStateFlow(LocalDate.now())
    private val healthStatusFlow = MutableStateFlow(healthConnectManager.getAvailability())
    private val healthConnectedFlow = MutableStateFlow(false)
    private val healthMetricsFlow = MutableStateFlow<DailyHealthMetrics?>(null)

    private val summaryFlow = selectedDateFlow.flatMapLatest { date ->
        repository.observeDailySummary(date.toString())
    }

    init {
        refreshHealthMetrics()
    }

    val uiState: StateFlow<TodayUiState> = combine(
        combine(
            selectedDateFlow,
            summaryFlow,
            preferencesRepository.settingsFlow,
            repository.observeDishHistory()
        ) { date, summary, settings, history ->
            Quad(date, summary, settings.goals, history.take(6))
        },
        combine(
            healthStatusFlow,
            healthConnectedFlow,
            healthMetricsFlow
        ) { status, connected, metrics ->
            Triple(status, connected, metrics)
        }
    ) { main, health ->
        TodayUiState(
            selectedDate = main.first,
            summary = main.second,
            goals = main.third,
            recentDishes = main.fourth,
            healthStatus = health.first,
            healthConnected = health.second,
            healthMetrics = health.third
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TodayUiState()
    )

    fun refreshHealthMetrics() {
        viewModelScope.launch {
            val availability = healthConnectManager.getAvailability()
            healthStatusFlow.value = availability
            if (availability != HealthConnectStatus.AVAILABLE) {
                healthConnectedFlow.value = false
                healthMetricsFlow.value = null
                return@launch
            }
            val connected = healthConnectManager.hasReadPermissions()
            healthConnectedFlow.value = connected
            healthMetricsFlow.value = if (connected) {
                healthConnectManager.readDailyMetrics(selectedDateFlow.value)
            } else {
                null
            }
        }
    }

    fun previousDay() {
        selectedDateFlow.value = selectedDateFlow.value.minusDays(1)
        refreshHealthMetrics()
    }

    fun nextDay() {
        val next = selectedDateFlow.value.plusDays(1)
        if (!next.isAfter(LocalDate.now())) {
            selectedDateFlow.value = next
            refreshHealthMetrics()
        }
    }

    fun selectToday() {
        selectedDateFlow.value = LocalDate.now()
        refreshHealthMetrics()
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

    private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
}
