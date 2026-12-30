package app.bouffetrack.ui.settings

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.bouffetrack.data.export.FullBackupManager
import app.bouffetrack.data.health.HealthConnectManager
import app.bouffetrack.data.local.AppThemeMode
import app.bouffetrack.data.local.UserPreferencesRepository
import app.bouffetrack.data.local.UserSettings
import app.bouffetrack.data.remote.GeminiCoachAdvisor
import app.bouffetrack.data.remote.GitHubUpdateChecker
import app.bouffetrack.data.repository.NutritionRepository
import app.bouffetrack.data.update.ApkDownloadState
import app.bouffetrack.data.update.ApkInAppUpdater
import app.bouffetrack.domain.model.DailyGoals
import app.bouffetrack.domain.model.GitHubReleaseInfo
import app.bouffetrack.domain.model.HealthConnectStatus
import app.bouffetrack.domain.model.UserBodyProfile
import app.bouffetrack.domain.util.CalorieGoalCalculator
import app.bouffetrack.notifications.CoachReminderScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface UpdateCheckState {
    data object Idle : UpdateCheckState
    data object Checking : UpdateCheckState
    data class Success(val release: GitHubReleaseInfo) : UpdateCheckState
    data class Error(val message: String) : UpdateCheckState
}

data class HealthConnectUiStatus(
    val availability: HealthConnectStatus = HealthConnectStatus.UNAVAILABLE,
    val hasReadAccess: Boolean = false,
    val hasWriteNutritionAccess: Boolean = false
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferencesRepository: UserPreferencesRepository,
    private val repository: NutritionRepository,
    private val backupManager: FullBackupManager,
    private val coachAdvisor: GeminiCoachAdvisor,
    private val updateChecker: GitHubUpdateChecker,
    private val healthConnectManager: HealthConnectManager,
    private val apkUpdater: ApkInAppUpdater
) : ViewModel() {

    val settings: StateFlow<UserSettings> = preferencesRepository.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = UserSettings()
    )

    val downloadState: StateFlow<ApkDownloadState> = apkUpdater.state

    private val _healthStatus = MutableStateFlow(HealthConnectUiStatus())
    val healthStatus: StateFlow<HealthConnectUiStatus> = _healthStatus.asStateFlow()

    private val _updateState = MutableStateFlow<UpdateCheckState>(UpdateCheckState.Idle)
    val updateState: StateFlow<UpdateCheckState> = _updateState.asStateFlow()

    private val _savedFeedback = MutableStateFlow<String?>(null)
    val savedFeedback: StateFlow<String?> = _savedFeedback.asStateFlow()

    private val _goalCalcLoading = MutableStateFlow(false)
    val goalCalcLoading: StateFlow<Boolean> = _goalCalcLoading.asStateFlow()

    private val _goalCalcExplanation = MutableStateFlow<String?>(null)
    val goalCalcExplanation: StateFlow<String?> = _goalCalcExplanation.asStateFlow()

    init {
        refreshHealthConnectStatus()
    }

    fun refreshHealthConnectStatus() {
        viewModelScope.launch {
            val availability = healthConnectManager.getAvailability()
            if (availability != HealthConnectStatus.AVAILABLE) {
                _healthStatus.value = HealthConnectUiStatus(availability = availability)
            } else {
                _healthStatus.value = HealthConnectUiStatus(
                    availability = availability,
                    hasReadAccess = healthConnectManager.hasReadPermissions(),
                    hasWriteNutritionAccess = healthConnectManager.hasWriteNutritionPermission()
                )
            }
        }
    }

    fun setSyncNutritionToHealthConnect(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setSyncNutritionToHealthConnect(enabled)
            _savedFeedback.value = if (enabled) {
                "Synchronisation des repas vers Health Connect activée."
            } else {
                "Synchronisation des repas vers Health Connect désactivée."
            }
        }
    }

    fun setCoachFlirtyMode(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setCoachFlirtyMode(enabled)
            _savedFeedback.value = if (enabled) {
                "Personnalité Coach Karim (taquin & charmeur) activée 🔥"
            } else {
                "Mode Coach neutre activé."
            }
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch {
            preferencesRepository.setThemeMode(mode)
            _savedFeedback.value = "Thème ${mode.labelFr.lowercase()} appliqué."
        }
    }

    fun setBpReminderEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setBpReminderEnabled(enabled)
            val current = preferencesRepository.getSettings()
            CoachReminderScheduler.syncReminders(
                context = context,
                bpReminderEnabled = enabled,
                coachEveningEnabled = current.coachEveningReminderEnabled
            )
            _savedFeedback.value = if (enabled) {
                "Rappels tension activés (08h30 & 20h00) ✓"
            } else {
                "Rappels tension désactivés."
            }
        }
    }

    fun setCoachEveningReminderEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setCoachEveningReminderEnabled(enabled)
            val current = preferencesRepository.getSettings()
            CoachReminderScheduler.syncReminders(
                context = context,
                bpReminderEnabled = current.bpReminderEnabled,
                coachEveningEnabled = enabled
            )
            _savedFeedback.value = if (enabled) {
                "Relance Coach Karim du soir activée (20h30) 🔥"
            } else {
                "Relance Coach Karim désactivée."
            }
        }
    }

    fun exportFullBackup(uri: Uri) {
        viewModelScope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        backupManager.exportToStream(out)
                    } ?: error("Impossible d'écrire le fichier.")
                }
            }
            _savedFeedback.value = result.fold(
                onSuccess = { s ->
                    "Sauvegarde réussie : ${s.mealEntriesCount} entrées, ${s.savedMealsCount} repas, ${s.healthLogsCount} mesures, ${s.unlockedScenesCount} trophées."
                },
                onFailure = { err -> "Erreur sauvegarde : ${err.message}" }
            )
        }
    }

    fun importFullBackup(uri: Uri) {
        viewModelScope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        backupManager.importFromStream(input)
                    } ?: error("Impossible de lire le fichier.")
                }
            }
            _savedFeedback.value = result.fold(
                onSuccess = { s ->
                    "Restauration réussie : ${s.mealEntriesCount} entrées, ${s.savedMealsCount} repas, ${s.healthLogsCount} mesures !"
                },
                onFailure = { err -> "Erreur restauration : ${err.message}" }
            )
        }
    }

    fun saveGoals(goals: DailyGoals) {
        viewModelScope.launch {
            preferencesRepository.updateGoals(goals)
            _savedFeedback.value = "Objectifs enregistrés."
        }
    }

    fun calculateGoalsScientifically(profile: UserBodyProfile) {
        viewModelScope.launch {
            preferencesRepository.updateBodyProfile(profile)
            val plan = CalorieGoalCalculator.calculate(profile)
            preferencesRepository.updateGoals(plan.goals)
            _goalCalcExplanation.value = plan.explanationFr
            _savedFeedback.value = "Objectifs calculés : ${plan.goals.caloriesKcal} kcal · P ${plan.goals.proteinGrams}g"
        }
    }

    fun calculateGoalsWithAi(profile: UserBodyProfile) {
        if (_goalCalcLoading.value) return
        viewModelScope.launch {
            _goalCalcLoading.value = true
            preferencesRepository.updateBodyProfile(profile)
            val latestBp = repository.observeLatestBloodPressureLog().firstOrNull()
            coachAdvisor.suggestGoalsWithAi(profile, latestBp)
                .onSuccess { plan ->
                    preferencesRepository.updateGoals(plan.goals)
                    _goalCalcExplanation.value = plan.explanationFr
                    _savedFeedback.value = "Karim a calibré tes objectifs : ${plan.goals.caloriesKcal} kcal !"
                }
                .onFailure { err ->
                    _goalCalcExplanation.value = err.message ?: "Impossible de calculer avec l'IA."
                }
            _goalCalcLoading.value = false
        }
    }

    fun saveGeminiConfig(apiKey: String, model: String) {
        viewModelScope.launch {
            preferencesRepository.updateGeminiConfig(apiKey, model)
            _savedFeedback.value = "Configuration IA enregistrée."
        }
    }

    fun saveGithubRepoAndCheck(repo: String) {
        viewModelScope.launch {
            preferencesRepository.updateGithubRepo(repo)
            _updateState.value = UpdateCheckState.Checking
            updateChecker.checkLatestRelease(repo)
                .onSuccess { info ->
                    _updateState.value = UpdateCheckState.Success(info)
                }
                .onFailure { err ->
                    _updateState.value = UpdateCheckState.Error(
                        err.message ?: "Impossible de vérifier les mises à jour."
                    )
                }
        }
    }

    fun startInAppUpdate(release: GitHubReleaseInfo) {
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

    fun clearFeedback() {
        _savedFeedback.value = null
    }
}
