package app.bouffetrack.ui.coach

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.bouffetrack.data.health.HealthConnectManager
import app.bouffetrack.data.local.UserPreferencesRepository
import app.bouffetrack.data.remote.GeminiCoachAdvisor
import app.bouffetrack.data.repository.NutritionRepository
import app.bouffetrack.data.repository.SelectedDateHolder
import app.bouffetrack.domain.model.CoachChatMessage
import app.bouffetrack.domain.model.DailyGoals
import app.bouffetrack.domain.model.DailyHealthMetrics
import app.bouffetrack.domain.model.DailySummary
import app.bouffetrack.domain.model.FoodSource
import app.bouffetrack.domain.model.HealthConnectStatus
import app.bouffetrack.domain.model.HealthLogEntry
import app.bouffetrack.domain.util.CoachMood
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

data class CoachChatUiState(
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
    val dailyTip: String = "",
    val flirtyMode: Boolean = true,
    val hasApiKey: Boolean = true,
    val rewards: CoachRewardsState = CoachRewardsState(),
    val messages: List<CoachChatMessage> = emptyList(),
    val isSending: Boolean = false,
    val error: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class CoachChatViewModel @Inject constructor(
    private val repository: NutritionRepository,
    private val selectedDateHolder: SelectedDateHolder,
    private val coachAdvisor: GeminiCoachAdvisor,
    private val healthConnectManager: HealthConnectManager,
    private val preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val healthMetricsFlow = MutableStateFlow<DailyHealthMetrics?>(null)
    private val isSendingFlow = MutableStateFlow(false)
    private val errorFlow = MutableStateFlow<String?>(null)

    private val summaryFlow = selectedDateHolder.selectedDate.flatMapLatest { date ->
        refreshHealthFor(date)
        repository.observeDailySummary(date.toString())
    }

    private val extrasFlow = combine(
        repository.observeSavedMeals(),
        repository.observeDishHistory(),
        healthMetricsFlow,
        repository.observeLatestWeightLog(),
        repository.observeLatestBloodPressureLog()
    ) { saved, history, health, latestWeight, latestBp ->
        ExtrasBundle(saved.size, history.count { it.source == FoodSource.AI_PHOTO }, health, latestWeight, latestBp)
    }

    private val contextFlow = combine(
        selectedDateHolder.selectedDate,
        summaryFlow,
        preferencesRepository.settingsFlow,
        repository.observeStreakStats(),
        extrasFlow
    ) { date, summary, settings, streak, extras ->
        val temporal = CoachTemporalContextBuilder.build(
            summary = summary,
            nowDate = LocalDate.now(),
            nowTime = LocalTime.now()
        )
        val tip = StreakCalculator.buildDailyCoachTip(
            summary = summary,
            goals = settings.goals,
            streak = streak,
            flirtyPersona = settings.coachFlirtyMode,
            temporal = temporal
        )
        val rewards = CoachUnlockSystem.evaluate(
            summary = summary,
            goals = settings.goals,
            streak = streak,
            healthMetrics = extras.health,
            savedMealsCount = extras.savedMealsCount,
            aiPhotoDishesCount = extras.aiPhotoDishesCount,
            persistedUnlockedKeys = settings.unlockedCoachScenes
        )
        ContextSnapshot(
            selectedDate = date,
            summary = summary,
            temporal = temporal,
            goals = settings.goals,
            streak = streak,
            health = extras.health,
            latestWeight = extras.latestWeight,
            latestBp = extras.latestBp,
            mood = tip.mood,
            focusBadge = tip.badge,
            dailyTip = tip.message,
            flirtyMode = settings.coachFlirtyMode,
            hasApiKey = settings.geminiApiKey.isNotBlank(),
            rewards = rewards
        )
    }

    val uiState: StateFlow<CoachChatUiState> = combine(
        contextFlow,
        repository.observeCoachMessages(),
        isSendingFlow,
        errorFlow
    ) { ctx, messages, sending, error ->
        CoachChatUiState(
            selectedDate = ctx.selectedDate,
            summary = ctx.summary,
            temporal = ctx.temporal,
            goals = ctx.goals,
            streak = ctx.streak,
            healthMetrics = ctx.health,
            latestWeightLog = ctx.latestWeight,
            latestBpLog = ctx.latestBp,
            mood = ctx.mood,
            focusBadge = ctx.focusBadge,
            dailyTip = ctx.dailyTip,
            flirtyMode = ctx.flirtyMode,
            hasApiKey = ctx.hasApiKey,
            rewards = ctx.rewards,
            messages = messages,
            isSending = sending,
            error = error
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CoachChatUiState()
    )

    private fun refreshHealthFor(date: LocalDate) {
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

    fun sendMessage(rawText: String) {
        val text = rawText.trim()
        if (text.isBlank() || isSendingFlow.value) return
        val snapshot = uiState.value
        val freshTemporal = CoachTemporalContextBuilder.build(
            summary = snapshot.summary,
            nowDate = LocalDate.now(),
            nowTime = LocalTime.now()
        )

        viewModelScope.launch {
            isSendingFlow.value = true
            errorFlow.value = null

            val historyBefore = repository.getRecentCoachMessages(limit = 12)
            repository.saveCoachMessage(isFromUser = true, content = text)

            coachAdvisor.chatWithKarim(
                userMessage = text,
                history = historyBefore,
                summary = snapshot.summary,
                goals = snapshot.goals,
                streak = snapshot.streak,
                healthMetrics = snapshot.healthMetrics,
                latestWeight = snapshot.latestWeightLog,
                latestBp = snapshot.latestBpLog,
                temporal = freshTemporal
            ).onSuccess { reply ->
                repository.saveCoachMessage(isFromUser = false, content = reply)
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Impossible de joindre Coach Karim."
            }

            isSendingFlow.value = false
        }
    }

    fun requestDailyDebrief() {
        val freshTemporal = CoachTemporalContextBuilder.build(
            summary = uiState.value.summary,
            nowDate = LocalDate.now(),
            nowTime = LocalTime.now()
        )
        sendMessage(freshTemporal.debriefRequestPrompt())
    }

    fun clearConversation() {
        viewModelScope.launch {
            repository.clearCoachMessages()
            errorFlow.value = null
        }
    }

    private data class ExtrasBundle(
        val savedMealsCount: Int,
        val aiPhotoDishesCount: Int,
        val health: DailyHealthMetrics?,
        val latestWeight: HealthLogEntry?,
        val latestBp: HealthLogEntry?
    )

    private data class ContextSnapshot(
        val selectedDate: LocalDate,
        val summary: DailySummary,
        val temporal: CoachTemporalContext,
        val goals: DailyGoals,
        val streak: StreakStats,
        val health: DailyHealthMetrics?,
        val latestWeight: HealthLogEntry?,
        val latestBp: HealthLogEntry?,
        val mood: CoachMood,
        val focusBadge: String,
        val dailyTip: String,
        val flirtyMode: Boolean,
        val hasApiKey: Boolean,
        val rewards: CoachRewardsState
    )
}
