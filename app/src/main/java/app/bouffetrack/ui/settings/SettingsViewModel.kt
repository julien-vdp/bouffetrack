package app.bouffetrack.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.bouffetrack.data.local.UserPreferencesRepository
import app.bouffetrack.data.local.UserSettings
import app.bouffetrack.data.remote.GitHubUpdateChecker
import app.bouffetrack.domain.model.DailyGoals
import app.bouffetrack.domain.model.GitHubReleaseInfo
import dagger.hilt.android.lifecycle.HiltViewModel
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

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val preferencesRepository: UserPreferencesRepository,
    private val updateChecker: GitHubUpdateChecker
) : ViewModel() {

    val settings: StateFlow<UserSettings> = preferencesRepository.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = UserSettings()
    )

    private val _updateState = MutableStateFlow<UpdateCheckState>(UpdateCheckState.Idle)
    val updateState: StateFlow<UpdateCheckState> = _updateState.asStateFlow()

    private val _savedFeedback = MutableStateFlow<String?>(null)
    val savedFeedback: StateFlow<String?> = _savedFeedback.asStateFlow()

    fun saveGoals(goals: DailyGoals) {
        viewModelScope.launch {
            preferencesRepository.updateGoals(goals)
            _savedFeedback.value = "Objectifs enregistrés."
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

    fun clearFeedback() {
        _savedFeedback.value = null
    }
}
