package app.bouffetrack.ui.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.bouffetrack.data.health.HealthConnectManager
import app.bouffetrack.data.local.UserPreferencesRepository
import app.bouffetrack.data.remote.GeminiCoachAdvisor
import app.bouffetrack.data.remote.GitHubUpdateChecker
import app.bouffetrack.data.remote.MealSuggestionsResult
import app.bouffetrack.data.remote.SuggestedMealOption
import app.bouffetrack.data.repository.NutritionRepository
import app.bouffetrack.data.repository.SelectedDateHolder
import app.bouffetrack.data.update.ApkDownloadState
import app.bouffetrack.data.update.ApkInAppUpdater
import app.bouffetrack.domain.model.AiMealAnalysis
import app.bouffetrack.domain.model.AiRecognizedItem
import app.bouffetrack.domain.model.DailyGoals
import app.bouffetrack.domain.model.DailyHealthMetrics
import app.bouffetrack.domain.model.DailySummary
import app.bouffetrack.domain.model.DishHistoryItem
import app.bouffetrack.domain.model.FoodSource
import app.bouffetrack.domain.model.GitHubReleaseInfo
import app.bouffetrack.domain.model.HealthConnectStatus
import app.bouffetrack.domain.model.HealthLogEntry
import app.bouffetrack.domain.model.MealEntry
import app.bouffetrack.domain.model.MealType
import app.bouffetrack.domain.model.NovaGroup
import app.bouffetrack.domain.model.NutriScore
import app.bouffetrack.domain.model.SavedMeal
import app.bouffetrack.domain.model.SavedMealItem
import app.bouffetrack.domain.util.CoachMood
import app.bouffetrack.domain.util.CoachRewardId
import app.bouffetrack.domain.util.CoachRewardsState
import app.bouffetrack.domain.util.CoachTemporalContextBuilder
import app.bouffetrack.domain.util.CoachUnlockSystem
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
import java.time.LocalTime
import javax.inject.Inject

data class CoachUiState(
    val streak: StreakStats = StreakStats(),
    val mood: CoachMood = CoachMood.DEFAULT,
    val focusBadge: String = "Équilibre",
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
    val savedMeals: List<SavedMeal> = emptyList(),
    val healthStatus: HealthConnectStatus = HealthConnectStatus.UNAVAILABLE,
    val healthConnected: Boolean = false,
    val healthMetrics: DailyHealthMetrics? = null,
    val latestWeightLog: HealthLogEntry? = null,
    val latestBpLog: HealthLogEntry? = null,
    val coach: CoachUiState = CoachUiState(),
    val rewards: CoachRewardsState = CoachRewardsState(),
    val availableUpdate: GitHubReleaseInfo? = null,
    val updateDownloadState: ApkDownloadState = ApkDownloadState.Idle,
    val actionFeedback: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class TodayViewModel @Inject constructor(
    private val repository: NutritionRepository,
    private val selectedDateHolder: SelectedDateHolder,
    private val healthConnectManager: HealthConnectManager,
    private val coachAdvisor: GeminiCoachAdvisor,
    private val updateChecker: GitHubUpdateChecker,
    private val apkUpdater: ApkInAppUpdater,
    private val preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val selectedDateFlow = selectedDateHolder.selectedDate
    private val healthStatusFlow = MutableStateFlow(healthConnectManager.getAvailability())
    private val healthConnectedFlow = MutableStateFlow(false)
    private val healthMetricsFlow = MutableStateFlow<DailyHealthMetrics?>(null)

    private val coachAiFeedbackFlow = MutableStateFlow<String?>(null)
    private val coachAiLoadingFlow = MutableStateFlow(false)
    private val coachAiErrorFlow = MutableStateFlow<String?>(null)
    private val availableUpdateFlow = MutableStateFlow<GitHubReleaseInfo?>(null)
    private val actionFeedbackFlow = MutableStateFlow<String?>(null)
    private val _pendingRevealReward = MutableStateFlow<CoachRewardId?>(null)
    val pendingRevealReward: StateFlow<CoachRewardId?> = _pendingRevealReward

    private val _voiceLoading = MutableStateFlow(false)
    val voiceLoading: StateFlow<Boolean> = _voiceLoading
    private val _voiceAnalysis = MutableStateFlow<AiMealAnalysis?>(null)
    val voiceAnalysis: StateFlow<AiMealAnalysis?> = _voiceAnalysis
    private val _voiceError = MutableStateFlow<String?>(null)
    val voiceError: StateFlow<String?> = _voiceError

    private val _suggestionsLoading = MutableStateFlow(false)
    val suggestionsLoading: StateFlow<Boolean> = _suggestionsLoading
    private val _suggestionsResult = MutableStateFlow<MealSuggestionsResult?>(null)
    val suggestionsResult: StateFlow<MealSuggestionsResult?> = _suggestionsResult
    private val _suggestionsError = MutableStateFlow<String?>(null)
    val suggestionsError: StateFlow<String?> = _suggestionsError

    private val summaryFlow = selectedDateFlow.flatMapLatest { date ->
        repository.observeDailySummary(date.toString())
    }

    init {
        refreshHealthMetrics()
        checkUpdateSilently()
    }

    private val historyAndSavedFlow = combine(
        repository.observeDishHistory(),
        repository.observeSavedMeals(),
        actionFeedbackFlow
    ) { history, saved, feedback ->
        HistoryBundle(
            recentDishes = history.take(80),
            savedMeals = saved.take(40),
            totalSavedMealsCount = saved.size,
            aiPhotoDishesCount = history.count { it.source == FoodSource.AI_PHOTO },
            feedback = feedback
        )
    }

    private val mainDataFlow = combine(
        selectedDateFlow,
        summaryFlow,
        preferencesRepository.settingsFlow,
        historyAndSavedFlow,
        repository.observeStreakStats()
    ) { date, summary, settings, historyBundle, streak ->
        MainData(
            date = date,
            summary = summary,
            goals = settings.goals,
            flirtyMode = settings.coachFlirtyMode,
            unlockedScenes = settings.unlockedCoachScenes,
            recentDishes = historyBundle.recentDishes,
            savedMeals = historyBundle.savedMeals,
            totalSavedMealsCount = historyBundle.totalSavedMealsCount,
            aiPhotoDishesCount = historyBundle.aiPhotoDishesCount,
            actionFeedback = historyBundle.feedback,
            streak = streak
        )
    }

    private val healthDataFlow = combine(
        healthStatusFlow,
        healthConnectedFlow,
        healthMetricsFlow,
        repository.observeLatestWeightLog(),
        repository.observeLatestBloodPressureLog()
    ) { status, connected, metrics, latestWeight, latestBp ->
        HealthBundle(status, connected, metrics, latestWeight, latestBp)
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
        val temporal = CoachTemporalContextBuilder.build(
            summary = main.summary,
            nowDate = LocalDate.now(),
            nowTime = LocalTime.now()
        )
        val tip = StreakCalculator.buildDailyCoachTip(
            summary = main.summary,
            goals = main.goals,
            streak = main.streak,
            flirtyPersona = main.flirtyMode,
            temporal = temporal
        )
        val rewards = CoachUnlockSystem.evaluate(
            summary = main.summary,
            goals = main.goals,
            streak = main.streak,
            healthMetrics = health.metrics,
            savedMealsCount = main.totalSavedMealsCount,
            aiPhotoDishesCount = main.aiPhotoDishesCount,
            persistedUnlockedKeys = main.unlockedScenes,
            hasHealthLog = health.latestWeight != null || health.latestBp != null
        )
        if (rewards.newlyUnlocked.isNotEmpty()) {
            val newKeys = rewards.newlyUnlocked.map { it.storageKey }.toSet()
            viewModelScope.launch {
                preferencesRepository.unlockCoachScenes(newKeys)
            }
            val firstReward = rewards.newlyUnlocked.first()
            if (_pendingRevealReward.value == null) {
                _pendingRevealReward.value = firstReward
            }
            if (actionFeedbackFlow.value == null) {
                actionFeedbackFlow.value = "🏆 Nouvelle carte Karim : ${firstReward.titleFr} !"
            }
        }
        TodayUiState(
            selectedDate = main.date,
            summary = main.summary,
            goals = main.goals,
            recentDishes = main.recentDishes,
            savedMeals = main.savedMeals,
            healthStatus = health.status,
            healthConnected = health.connected,
            healthMetrics = health.metrics,
            latestWeightLog = health.latestWeight,
            latestBpLog = health.latestBp,
            coach = CoachUiState(
                streak = main.streak,
                mood = tip.mood,
                focusBadge = tip.badge,
                flirtyMode = main.flirtyMode,
                instantMessage = tip.message,
                aiFeedback = coachAi.first,
                isLoadingAi = coachAi.second,
                aiError = coachAi.third
            ),
            rewards = rewards,
            availableUpdate = update,
            updateDownloadState = dlState,
            actionFeedback = main.actionFeedback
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
                healthMetrics = snapshot.healthMetrics,
                latestWeight = snapshot.latestWeightLog,
                latestBp = snapshot.latestBpLog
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
        selectedDateHolder.previousDay()
        coachAiFeedbackFlow.value = null
        coachAiErrorFlow.value = null
        refreshHealthMetrics()
    }

    fun nextDay() {
        selectedDateHolder.nextDay()
        coachAiFeedbackFlow.value = null
        coachAiErrorFlow.value = null
        refreshHealthMetrics()
    }

    fun selectToday() {
        selectedDateHolder.selectToday()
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

    fun quickLogSavedMeal(meal: SavedMeal, mealType: MealType) {
        viewModelScope.launch {
            repository.logSavedMeal(
                meal = meal,
                date = selectedDateFlow.value.toString(),
                mealType = mealType
            )
            actionFeedbackFlow.value = "Repas « ${meal.name} » ajouté dans ${mealType.labelFr}."
        }
    }

    fun saveMealSectionAsTemplate(mealType: MealType, customName: String) {
        val entries = uiState.value.summary.entries.filter { it.mealType == mealType }
        if (entries.isEmpty()) return
        val name = customName.trim().ifBlank { "Mon ${mealType.labelFr.lowercase()}" }
        viewModelScope.launch {
            repository.saveMealTemplate(
                name = name,
                defaultMealType = mealType,
                items = entries.map { SavedMealItem.fromMealEntry(it) },
                source = FoodSource.MANUAL
            )
            actionFeedbackFlow.value = "« $name » sauvegardé dans Plats → Mes repas !"
        }
    }

    fun logHealthMeasures(
        weightKg: Double?,
        systolic: Int?,
        diastolic: Int?,
        pulse: Int?,
        notes: String
    ) {
        viewModelScope.launch {
            repository.addHealthLog(
                HealthLogEntry(
                    date = selectedDateFlow.value.toString(),
                    weightKg = weightKg,
                    systolicMmHg = systolic,
                    diastolicMmHg = diastolic,
                    pulseBpm = pulse,
                    notes = notes
                )
            )
            actionFeedbackFlow.value = "Mesure poids / tension enregistrée ✓"
        }
    }

    fun clearActionFeedback() {
        actionFeedbackFlow.value = null
    }

    fun dismissRevealReward() {
        _pendingRevealReward.value = null
    }

    fun resetVoiceState() {
        _voiceAnalysis.value = null
        _voiceError.value = null
    }

    fun parseVoiceMeal(transcript: String) {
        if (_voiceLoading.value) return
        viewModelScope.launch {
            _voiceLoading.value = true
            _voiceError.value = null
            coachAdvisor.parseSpokenMeal(transcript)
                .onSuccess { analysis -> _voiceAnalysis.value = analysis }
                .onFailure { err -> _voiceError.value = err.message ?: "Impossible d'analyser la dictée." }
            _voiceLoading.value = false
        }
    }

    fun logVoiceItems(items: List<AiRecognizedItem>, dishTitle: String, mealType: MealType) {
        if (items.isEmpty()) return
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val date = selectedDateFlow.value.toString()
            val entries = items.mapIndexed { idx, item ->
                MealEntry(
                    date = date,
                    timestampMillis = now + idx,
                    mealType = mealType,
                    foodName = item.name,
                    brand = dishTitle,
                    source = FoodSource.AI_PHOTO,
                    quantityGrams = item.estimatedGrams.coerceAtLeast(1.0),
                    caloriesKcal = item.caloriesKcal.coerceAtLeast(0.0),
                    proteinGrams = item.proteinGrams.coerceAtLeast(0.0),
                    carbsGrams = item.carbsGrams.coerceAtLeast(0.0),
                    sugarsGrams = item.sugarsGrams.coerceAtLeast(0.0),
                    fatGrams = item.fatGrams.coerceAtLeast(0.0),
                    saturatedFatGrams = item.saturatedFatGrams.coerceAtLeast(0.0),
                    fiberGrams = item.fiberGrams.coerceAtLeast(0.0),
                    saltGrams = item.saltGrams.coerceAtLeast(0.0),
                    nutriScore = NutriScore.fromRaw(item.estimatedNutriScore),
                    novaGroup = NovaGroup.fromNumber(item.estimatedNovaGroup),
                    notes = "Saisie vocale IA"
                )
            }
            repository.addMealEntries(entries)
            _voiceAnalysis.value = null
            actionFeedbackFlow.value = "${entries.size} aliment(s) ajoutés par la voix dans ${mealType.labelFr} ✓"
        }
    }

    fun generateMealSuggestions(mealType: MealType) {
        if (_suggestionsLoading.value) return
        val snapshot = uiState.value
        val temporal = CoachTemporalContextBuilder.build(
            summary = snapshot.summary,
            nowDate = LocalDate.now(),
            nowTime = LocalTime.now()
        )
        viewModelScope.launch {
            _suggestionsLoading.value = true
            _suggestionsError.value = null
            coachAdvisor.suggestNextMeals(
                summary = snapshot.summary,
                goals = snapshot.goals,
                mealLabelFr = mealType.labelFr,
                latestBp = snapshot.latestBpLog,
                targetMealType = mealType,
                temporal = temporal
            ).onSuccess { res ->
                _suggestionsResult.value = res
            }.onFailure { err ->
                _suggestionsError.value = err.message ?: "Impossible de générer des idées."
            }
            _suggestionsLoading.value = false
        }
    }

    fun logSuggestedMeal(option: SuggestedMealOption, mealType: MealType) {
        viewModelScope.launch {
            repository.addMealEntry(
                MealEntry(
                    date = selectedDateFlow.value.toString(),
                    timestampMillis = System.currentTimeMillis(),
                    mealType = mealType,
                    foodName = option.title,
                    brand = "Idée Karim",
                    source = FoodSource.MANUAL,
                    quantityGrams = option.gramsTotal.coerceAtLeast(50.0),
                    caloriesKcal = option.caloriesKcal.coerceAtLeast(0.0),
                    proteinGrams = option.proteinGrams.coerceAtLeast(0.0),
                    carbsGrams = option.carbsGrams.coerceAtLeast(0.0),
                    fatGrams = option.fatGrams.coerceAtLeast(0.0),
                    fiberGrams = option.fiberGrams.coerceAtLeast(0.0),
                    saltGrams = option.saltGrams.coerceAtLeast(0.0),
                    nutriScore = NutriScore.fromRaw(option.nutriScore),
                    novaGroup = NovaGroup.GROUP_1,
                    notes = option.description
                )
            )
            actionFeedbackFlow.value = "« ${option.title} » ajouté dans ${mealType.labelFr} ✓"
        }
    }

    private data class HealthBundle(
        val status: HealthConnectStatus,
        val connected: Boolean,
        val metrics: DailyHealthMetrics?,
        val latestWeight: HealthLogEntry?,
        val latestBp: HealthLogEntry?
    )

    private data class HistoryBundle(
        val recentDishes: List<DishHistoryItem>,
        val savedMeals: List<SavedMeal>,
        val totalSavedMealsCount: Int,
        val aiPhotoDishesCount: Int,
        val feedback: String?
    )

    private data class MainData(
        val date: LocalDate,
        val summary: DailySummary,
        val goals: DailyGoals,
        val flirtyMode: Boolean,
        val unlockedScenes: Set<String>,
        val recentDishes: List<DishHistoryItem>,
        val savedMeals: List<SavedMeal>,
        val totalSavedMealsCount: Int,
        val aiPhotoDishesCount: Int,
        val actionFeedback: String?,
        val streak: StreakStats
    )
}
