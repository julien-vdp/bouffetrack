package app.bouffetrack.ui.coach

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.bouffetrack.data.health.HealthConnectManager
import app.bouffetrack.data.local.UserPreferencesRepository
import app.bouffetrack.data.remote.GeminiCoachAdvisor
import app.bouffetrack.data.remote.MealSuggestionsResult
import app.bouffetrack.data.remote.SuggestedMealOption
import app.bouffetrack.data.repository.NutritionRepository
import app.bouffetrack.data.repository.SelectedDateHolder
import app.bouffetrack.domain.model.DailyGoals
import app.bouffetrack.domain.model.DailyHealthMetrics
import app.bouffetrack.domain.model.DailySummary
import app.bouffetrack.domain.model.FoodSource
import app.bouffetrack.domain.model.HealthConnectStatus
import app.bouffetrack.domain.model.HealthLogEntry
import app.bouffetrack.domain.model.MealEntry
import app.bouffetrack.domain.model.MealType
import app.bouffetrack.domain.model.NovaGroup
import app.bouffetrack.domain.model.NutriScore
import app.bouffetrack.domain.util.CoachMood
import app.bouffetrack.domain.util.CoachRewardId
import app.bouffetrack.domain.util.CoachRewardsState
import app.bouffetrack.domain.util.CoachTemporalContext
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

data class CachedAiAdvice(
    val text: String,
    val generatedTimeLabel: String,
    val entryCountAtGeneration: Int
)

data class CoachHubUiState(
    val selectedDate: LocalDate = LocalDate.now(),
    val summary: DailySummary = NutritionQualityCalculator.summarize(LocalDate.now().toString(), emptyList()),
    val temporal: CoachTemporalContext = CoachTemporalContextBuilder.build(
        NutritionQualityCalculator.summarize(LocalDate.now().toString(), emptyList())
    ),
    val goals: DailyGoals = DailyGoals(),
    val streak: StreakStats = StreakStats(),
    val healthMetrics: DailyHealthMetrics? = null,
    val latestWeightLog: HealthLogEntry? = null,
    val latestBpLog: HealthLogEntry? = null,
    val mood: CoachMood = CoachMood.DEFAULT,
    val focusBadge: String = "Équilibre",
    val flirtyMode: Boolean = true,
    val hasApiKey: Boolean = true,
    val instantMessage: String = "",
    val aiAdvice: CachedAiAdvice? = null,
    val isAiAdviceStale: Boolean = false,
    val isLoadingAi: Boolean = false,
    val aiError: String? = null,
    val rewards: CoachRewardsState = CoachRewardsState(),
    val chatMessagesCount: Int = 0,
    val lastChatPreview: String? = null,
    val actionFeedback: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class CoachHubViewModel @Inject constructor(
    private val repository: NutritionRepository,
    private val selectedDateHolder: SelectedDateHolder,
    private val healthConnectManager: HealthConnectManager,
    private val coachAdvisor: GeminiCoachAdvisor,
    private val preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val healthMetricsFlow = MutableStateFlow<DailyHealthMetrics?>(null)
    private val aiAdviceByDateFlow = MutableStateFlow<Map<String, CachedAiAdvice>>(emptyMap())
    private val aiLoadingFlow = MutableStateFlow(false)
    private val aiErrorFlow = MutableStateFlow<String?>(null)
    private val actionFeedbackFlow = MutableStateFlow<String?>(null)
    private val _pendingRevealReward = MutableStateFlow<CoachRewardId?>(null)
    val pendingRevealReward: StateFlow<CoachRewardId?> = _pendingRevealReward

    private val _suggestionsLoading = MutableStateFlow(false)
    val suggestionsLoading: StateFlow<Boolean> = _suggestionsLoading
    private val _suggestionsResult = MutableStateFlow<MealSuggestionsResult?>(null)
    val suggestionsResult: StateFlow<MealSuggestionsResult?> = _suggestionsResult
    private val _suggestionsError = MutableStateFlow<String?>(null)
    val suggestionsError: StateFlow<String?> = _suggestionsError

    private val summaryFlow = selectedDateHolder.selectedDate.flatMapLatest { date ->
        refreshHealthMetricsFor(date)
        repository.observeDailySummary(date.toString())
    }

    private val extrasFlow = combine(
        repository.observeSavedMeals(),
        repository.observeDishHistory(),
        repository.observeCoachMessages(),
        repository.observeLatestWeightLog(),
        repository.observeLatestBloodPressureLog()
    ) { saved, history, messages, latestWeight, latestBp ->
        ExtrasBundle(
            savedMealsCount = saved.size,
            aiPhotoDishesCount = history.count { it.source == FoodSource.AI_PHOTO },
            chatMessagesCount = messages.size,
            lastChatPreview = messages.lastOrNull()?.content,
            latestWeight = latestWeight,
            latestBp = latestBp
        )
    }

    private val coreFlow = combine(
        selectedDateHolder.selectedDate,
        summaryFlow,
        preferencesRepository.settingsFlow,
        repository.observeStreakStats(),
        healthMetricsFlow
    ) { date, summary, settings, streak, health ->
        CoreBundle(
            date = date,
            summary = summary,
            goals = settings.goals,
            flirtyMode = settings.coachFlirtyMode,
            hasApiKey = settings.geminiApiKey.isNotBlank(),
            unlockedScenes = settings.unlockedCoachScenes,
            streak = streak,
            healthMetrics = health
        )
    }

    private val aiStateFlow = combine(
        aiAdviceByDateFlow,
        aiLoadingFlow,
        aiErrorFlow,
        actionFeedbackFlow
    ) { cache, loading, err, feedback ->
        AiStateBundle(cache, loading, err, feedback)
    }

    val uiState: StateFlow<CoachHubUiState> = combine(
        coreFlow,
        extrasFlow,
        aiStateFlow
    ) { core, extras, ai ->
        val temporal = CoachTemporalContextBuilder.build(
            summary = core.summary,
            nowDate = LocalDate.now(),
            nowTime = LocalTime.now()
        )
        val tip = StreakCalculator.buildDailyCoachTip(
            summary = core.summary,
            goals = core.goals,
            streak = core.streak,
            flirtyPersona = core.flirtyMode,
            temporal = temporal
        )
        val rewards = CoachUnlockSystem.evaluate(
            summary = core.summary,
            goals = core.goals,
            streak = core.streak,
            healthMetrics = core.healthMetrics,
            savedMealsCount = extras.savedMealsCount,
            aiPhotoDishesCount = extras.aiPhotoDishesCount,
            persistedUnlockedKeys = core.unlockedScenes,
            hasHealthLog = extras.latestWeight != null || extras.latestBp != null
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

        val cachedAdvice = ai.adviceByDate[core.date.toString()]
        val isStale = cachedAdvice != null && cachedAdvice.entryCountAtGeneration != core.summary.entries.size

        CoachHubUiState(
            selectedDate = core.date,
            summary = core.summary,
            temporal = temporal,
            goals = core.goals,
            streak = core.streak,
            healthMetrics = core.healthMetrics,
            latestWeightLog = extras.latestWeight,
            latestBpLog = extras.latestBp,
            mood = tip.mood,
            focusBadge = tip.badge,
            flirtyMode = core.flirtyMode,
            hasApiKey = core.hasApiKey,
            instantMessage = tip.message,
            aiAdvice = cachedAdvice,
            isAiAdviceStale = isStale,
            isLoadingAi = ai.loading,
            aiError = ai.error,
            rewards = rewards,
            chatMessagesCount = extras.chatMessagesCount,
            lastChatPreview = extras.lastChatPreview,
            actionFeedback = ai.feedback
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CoachHubUiState()
    )

    fun refreshHealthMetrics() {
        refreshHealthMetricsFor(selectedDateHolder.selectedDate.value)
    }

    private fun refreshHealthMetricsFor(date: LocalDate) {
        viewModelScope.launch {
            if (healthConnectManager.getAvailability() == HealthConnectStatus.AVAILABLE &&
                healthConnectManager.hasReadPermissions()
            ) {
                healthMetricsFlow.value = healthConnectManager.readDailyMetrics(date)
            } else {
                healthMetricsFlow.value = null
            }
        }
    }

    fun previousDay() {
        selectedDateHolder.previousDay()
        aiErrorFlow.value = null
    }

    fun nextDay() {
        selectedDateHolder.nextDay()
        aiErrorFlow.value = null
    }

    fun selectToday() {
        selectedDateHolder.selectToday()
        aiErrorFlow.value = null
    }

    fun askCoachAiFeedback() {
        if (aiLoadingFlow.value) return
        val snapshot = uiState.value
        val freshTemporal = CoachTemporalContextBuilder.build(
            summary = snapshot.summary,
            nowDate = LocalDate.now(),
            nowTime = LocalTime.now()
        )
        viewModelScope.launch {
            aiLoadingFlow.value = true
            aiErrorFlow.value = null
            coachAdvisor.generateDailyFeedback(
                summary = snapshot.summary,
                goals = snapshot.goals,
                streak = snapshot.streak,
                healthMetrics = snapshot.healthMetrics,
                latestWeight = snapshot.latestWeightLog,
                latestBp = snapshot.latestBpLog,
                temporal = freshTemporal
            ).onSuccess { msg ->
                val dateKey = snapshot.selectedDate.toString()
                aiAdviceByDateFlow.value = aiAdviceByDateFlow.value + (
                    dateKey to CachedAiAdvice(
                        text = msg,
                        generatedTimeLabel = freshTemporal.formattedTimeFr,
                        entryCountAtGeneration = snapshot.summary.entries.size
                    )
                )
            }.onFailure { err ->
                aiErrorFlow.value = err.message ?: "Impossible de joindre Coach Karim."
            }
            aiLoadingFlow.value = false
        }
    }

    fun generateMealSuggestions(mealType: MealType) {
        if (_suggestionsLoading.value) return
        val snapshot = uiState.value
        val freshTemporal = CoachTemporalContextBuilder.build(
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
                temporal = freshTemporal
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
            val targetDate = selectedDateHolder.selectedDate.value.toString()
            repository.addMealEntry(
                MealEntry(
                    date = targetDate,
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

    fun clearActionFeedback() {
        actionFeedbackFlow.value = null
    }

    fun dismissRevealReward() {
        _pendingRevealReward.value = null
    }

    private data class CoreBundle(
        val date: LocalDate,
        val summary: DailySummary,
        val goals: DailyGoals,
        val flirtyMode: Boolean,
        val hasApiKey: Boolean,
        val unlockedScenes: Set<String>,
        val streak: StreakStats,
        val healthMetrics: DailyHealthMetrics?
    )

    private data class ExtrasBundle(
        val savedMealsCount: Int,
        val aiPhotoDishesCount: Int,
        val chatMessagesCount: Int,
        val lastChatPreview: String?,
        val latestWeight: HealthLogEntry?,
        val latestBp: HealthLogEntry?
    )

    private data class AiStateBundle(
        val adviceByDate: Map<String, CachedAiAdvice>,
        val loading: Boolean,
        val error: String?,
        val feedback: String?
    )
}
