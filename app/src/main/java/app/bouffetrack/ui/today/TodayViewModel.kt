package app.bouffetrack.ui.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.bouffetrack.data.health.HealthConnectManager
import app.bouffetrack.data.local.UserPreferencesRepository
import app.bouffetrack.data.remote.GeminiCoachAdvisor
import app.bouffetrack.data.remote.GitHubUpdateChecker
import app.bouffetrack.data.repository.NutritionRepository
import app.bouffetrack.data.update.ApkDownloadState
import app.bouffetrack.data.update.ApkInAppUpdater
import app.bouffetrack.domain.model.DailyGoals
import app.bouffetrack.domain.model.DailyHealthMetrics
import app.bouffetrack.domain.model.DailySummary
import app.bouffetrack.domain.model.DishHistoryItem
import app.bouffetrack.domain.model.GitHubReleaseInfo
import app.bouffetrack.domain.model.HealthConnectStatus
import app.bouffetrack.domain.model.MealEntry
import app.bouffetrack.domain.model.MealType
import app.bouffetrack.domain.util.CoachMood
import app.bouffetrack.domain.util.NutritionQualityCalculator
import app.bouffetrack.domain.util.StreakCalculator
import app.bouffetrack.domain.util.StreakStats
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

data class CoachUiState(
    val streak: StreakStats = StreakStats(),
    val mood: CoachMood = CoachMood.DEFAULT,
    val flirtyMode: Boolean = true,
    val instantMessage: String = "",
    val aiFeedback: String? = null,
    val isLoadingAi: Boolean = false,
    val aiError: String? = null
)

data class TodayUiState(
    val selectedDate: LocalDate = LocalDate.now(),
    val summary: DailySummary = NutritionQualityCalculator.summarize(LocalDate.now().toString(), emptyList()),
    val goals: DailyGoals = DailyGoals(),
    val recentDishes: List<DishHistoryItem> = emptyList(),
    val healthStatus: HealthConnectStatus = HealthConnectStatus.UNAVAILABLE,
    val healthConnected: Boolean = false,
    val healthMetrics: DailyHealthMetrics? = null,
    val coach: CoachUiState = CoachUiState(),
    val availableUpdate: GitHubReleaseInfo? = null,
    val updateDownloadState: ApkDownloadState = ApkDownloadState.Idle
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class TodayViewModel @Inject constructor(
    private val repository: NutritionRepository,
    private val healthConnectManager: HealthConnectManager,
    private val coachAdvisor: GeminiCoachAdvisor,
    private val updateChecker: GitHubUpdateChecker,
    private val apkUpdater: ApkInAppUpdater,
    private val preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val selectedDateFlow = MutableStateFlow(LocalDate.now())
    private val healthStatusFlow = MutableStateFlow(healthConnectManager.getAvailability())
    private val healthConnectedFlow = MutableStateFlow(false)
    private val healthMetricsFlow = MutableStateFlow<DailyHealthMetrics?>(null)

    private val coachAiFeedbackFlow = MutableStateFlow<String?>(null)
    private val coachAiLoadingFlow = MutableStateFlow(false)
    private val coachAiErrorFlow = MutableStateFlow<String?>(null)
    private val availableUpdateFlow = MutableStateFlow<GitHubReleaseInfo?>(null)

    private val summaryFlow = selectedDateFlow.flatMapLatest { date ->
        repository.observeDailySummary(date.toString())
    }

    init {
        refreshHealthMetrics()
        checkUpdateSilently()
    }

    private val mainDataFlow = combine(
        selectedDateFlow,
        summaryFlow,
        preferencesRepository.settingsFlow,
        repository.observeDishHistory(),
        repository.observeStreakStats()
    ) { date, summary, settings, history, streak ->
        MainData(date, summary, settings.goals, settings.coachFlirtyMode, history.take(6), streak)
    }

    private val healthDataFlow = combine(
        healthStatusFlow,
        healthConnectedFlow,
        healthMetricsFlow
    ) { status, connected, metrics ->
        Triple(status, connected, metrics)
    }

    private val coachAiFlow = combine(
        coachAiFeedbackFlow,
        coachAiLoadingFlow,
        coachAiErrorFlow
    ) { feedback, loading, error ->
        Triple(feedback, loading, error)
    }

    val uiState: StateFlow<TodayUiState> = combine(
        mainDataFlow,
        healthDataFlow,
        coachAiFlow,
        availableUpdateFlow,
        apkUpdater.state
    ) { main, health, coachAi, update, dlState ->
        val mood = StreakCalculator.determineDailyMood(
            summary = main.summary,
            goals = main.goals,
            streak = main.streak
        )
        val instant = StreakCalculator.instantCoachMessage(
            summary = main.summary,
            goals = main.goals,
            streak = main.streak,
            flirtyPersona = main.flirtyMode
        )
        TodayUiState(
            selectedDate = main.date,
            summary = main.summary,
            goals = main.goals,
            recentDishes = main.recentDishes,
            healthStatus = health.first,
            healthConnected = health.second,
            healthMetrics = health.third,
            coach = CoachUiState(
                streak = main.streak,
                mood = mood,
                flirtyMode = main.flirtyMode,
                instantMessage = instant,
                aiFeedback = coachAi.first,
                isLoadingAi = coachAi.second,
                aiError = coachAi.third
            ),
            availableUpdate = update,
            updateDownloadState = dlState
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TodayUiState()
    )

    private fun checkUpdateSilently() {
        viewModelScope.launch {
            val repo = preferencesRepository.getSettings().githubRepo
            if (!repo.contains("/")) return@launch
            updateChecker.checkLatestRelease(repo)
                .onSuccess { info ->
                    if (info.isNewerThanCurrent) {
                        availableUpdateFlow.value = info
                    }
                }
        }
    }

    fun startAvailableUpdate() {
        val release = availableUpdateFlow.value ?: return
        viewModelScope.launch {
            apkUpdater.downloadAndTriggerInstall(release)
        }
    }

    fun installDownloadedUpdate() {
        apkUpdater.installDownloadedApk()
    }

    fun openInstallPermissionSettings() {
        apkUpdater.openInstallPermissionSettings()
    }

    fun dismissUpdateBanner() {
        availableUpdateFlow.value = null
    }

    fun askCoachAiFeedback() {
        val snapshot = uiState.value
        if (coachAiLoadingFlow.value) return
        viewModelScope.launch {
            coachAiLoadingFlow.value = true
            coachAiErrorFlow.value = null
            coachAdvisor.generateDailyFeedback(
                summary = snapshot.summary,
                goals = snapshot.goals,
                streak = snapshot.coach.streak,
                healthMetrics = snapshot.healthMetrics
            ).onSuccess { msg ->
                coachAiFeedbackFlow.value = msg
            }.onFailure { err ->
                coachAiErrorFlow.value = err.message ?: "Impossible de joindre Coach Karim."
            }
            coachAiLoadingFlow.value = false
        }
    }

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
        coachAiFeedbackFlow.value = null
        coachAiErrorFlow.value = null
        refreshHealthMetrics()
    }

    fun nextDay() {
        val next = selectedDateFlow.value.plusDays(1)
        if (!next.isAfter(LocalDate.now())) {
            selectedDateFlow.value = next
            coachAiFeedbackFlow.value = null
            coachAiErrorFlow.value = null
            refreshHealthMetrics()
        }
    }

    fun selectToday() {
        selectedDateFlow.value = LocalDate.now()
        coachAiFeedbackFlow.value = null
        coachAiErrorFlow.value = null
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

    private data class MainData(
        val date: LocalDate,
        val summary: DailySummary,
        val goals: DailyGoals,
        val flirtyMode: Boolean,
        val recentDishes: List<DishHistoryItem>,
        val streak: StreakStats
    )
}
