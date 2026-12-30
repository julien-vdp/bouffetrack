package app.bouffetrack.ui.coach

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.bouffetrack.data.health.HealthConnectManager
import app.bouffetrack.data.local.UserPreferencesRepository
import app.bouffetrack.data.remote.GeminiCoachAdvisor
import app.bouffetrack.data.repository.NutritionRepository
import app.bouffetrack.domain.model.CoachChatMessage
import app.bouffetrack.domain.model.DailyGoals
import app.bouffetrack.domain.model.DailyHealthMetrics
import app.bouffetrack.domain.model.DailySummary
import app.bouffetrack.domain.model.FoodSource
import app.bouffetrack.domain.model.HealthConnectStatus
import app.bouffetrack.domain.model.HealthLogEntry
import app.bouffetrack.domain.util.CoachMood
import app.bouffetrack.domain.util.CoachRewardsState
import app.bouffetrack.domain.util.CoachUnlockSystem
import app.bouffetrack.domain.util.NutritionQualityCalculator
import app.bouffetrack.domain.util.StreakCalculator
import app.bouffetrack.domain.util.StreakStats
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class CoachChatUiState(
    val summary: DailySummary = NutritionQualityCalculator.summarize(LocalDate.now().toString(), emptyList()),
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

@HiltViewModel
class CoachChatViewModel @Inject constructor(
    private val repository: NutritionRepository,
    private val coachAdvisor: GeminiCoachAdvisor,
    private val healthConnectManager: HealthConnectManager,
    private val preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val healthMetricsFlow = MutableStateFlow<DailyHealthMetrics?>(null)
    private val isSendingFlow = MutableStateFlow(false)
    private val errorFlow = MutableStateFlow<String?>(null)

    private val todayStr = LocalDate.now().toString()

    init {
        refreshHealth()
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
        repository.observeDailySummary(todayStr),
        preferencesRepository.settingsFlow,
        repository.observeStreakStats(),
        extrasFlow
    ) { summary, settings, streak, extras ->
        val tip = StreakCalculator.buildDailyCoachTip(
            summary = summary,
            goals = settings.goals,
            streak = streak,
            flirtyPersona = settings.coachFlirtyMode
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
            summary = summary,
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
            summary = ctx.summary,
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

    private fun refreshHealth() {
        viewModelScope.launch {
            if (healthConnectManager.getAvailability() == HealthConnectStatus.AVAILABLE &&
                healthConnectManager.hasReadPermissions()
            ) {
                healthMetricsFlow.value = healthConnectManager.readDailyMetrics(LocalDate.now())
            }
        }
    }

    fun sendMessage(rawText: String) {
        val text = rawText.trim()
        if (text.isBlank() || isSendingFlow.value) return
        val snapshot = uiState.value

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
                latestBp = snapshot.latestBpLog
            ).onSuccess { reply ->
                repository.saveCoachMessage(isFromUser = false, content = reply)
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Impossible de joindre Coach Karim."
            }

            isSendingFlow.value = false
        }
    }

    fun requestDailyDebrief() {
        sendMessage("Fais-moi un bilan complet de ma journée (calories, protéines, fibres, équilibre) et dis-moi ce que je devrais manger ou ajuster ensuite.")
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
        val summary: DailySummary,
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
