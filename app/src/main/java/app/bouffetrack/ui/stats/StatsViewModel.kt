package app.bouffetrack.ui.stats

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.bouffetrack.data.export.CsvExporter
import app.bouffetrack.data.local.UserPreferencesRepository
import app.bouffetrack.data.repository.NutritionRepository
import app.bouffetrack.domain.model.DailyGoals
import app.bouffetrack.domain.model.DailySummary
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

data class StatsUiState(
    val selectedDays: Int = 7,
    val summaries: List<DailySummary> = emptyList(),
    val goals: DailyGoals = DailyGoals()
) {
    val activeDays: List<DailySummary>
        get() = summaries.filter { it.entries.isNotEmpty() }

    val avgCalories: Double
        get() = activeDays.takeIf { it.isNotEmpty() }?.map { it.totalCalories }?.average() ?: 0.0

    val avgProtein: Double
        get() = activeDays.takeIf { it.isNotEmpty() }?.map { it.totalProtein }?.average() ?: 0.0

    val avgCarbs: Double
        get() = activeDays.takeIf { it.isNotEmpty() }?.map { it.totalCarbs }?.average() ?: 0.0

    val avgFat: Double
        get() = activeDays.takeIf { it.isNotEmpty() }?.map { it.totalFat }?.average() ?: 0.0

    val avgFiber: Double
        get() = activeDays.takeIf { it.isNotEmpty() }?.map { it.totalFiber }?.average() ?: 0.0

    val avgQualityScore: Int
        get() = activeDays.takeIf { it.isNotEmpty() }?.map { it.qualityScore }?.average()?.toInt() ?: 0

    val avgUltraProcessedPercent: Int
        get() = activeDays.takeIf { it.isNotEmpty() }?.map { it.ultraProcessedSharePercent }?.average()?.toInt() ?: 0
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class StatsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: NutritionRepository,
    preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val selectedDaysFlow = MutableStateFlow(7)

    private val _exportMessage = MutableStateFlow<String?>(null)
    val exportMessage: StateFlow<String?> = _exportMessage.asStateFlow()

    val uiState: StateFlow<StatsUiState> = combine(
        selectedDaysFlow,
        selectedDaysFlow.flatMapLatest { days -> repository.observeSummariesForLastDays(days) },
        preferencesRepository.settingsFlow
    ) { days, summaries, settings ->
        StatsUiState(
            selectedDays = days,
            summaries = summaries,
            goals = settings.goals
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = StatsUiState()
    )

    fun selectPeriod(days: Int) {
        selectedDaysFlow.value = days
    }

    fun exportCsvToUri(uri: Uri, daysBack: Int?) {
        viewModelScope.launch {
            val result = runCatching {
                val entries = repository.getEntriesForExport(daysBack)
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        CsvExporter.writeToStream(entries, out)
                    } ?: error("Impossible d'ouvrir le fichier cible.")
                }
                entries.size
            }
            _exportMessage.value = result.fold(
                onSuccess = { count -> "Export CSV réussi ($count ligne(s))." },
                onFailure = { err -> "Erreur export CSV : ${err.message}" }
            )
        }
    }

    fun clearExportMessage() {
        _exportMessage.value = null
    }
}
