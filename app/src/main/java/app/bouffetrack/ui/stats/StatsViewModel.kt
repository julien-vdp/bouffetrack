package app.bouffetrack.ui.stats

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.bouffetrack.data.export.CsvExporter
import app.bouffetrack.data.export.HealthReportExporter
import app.bouffetrack.data.health.HealthConnectManager
import app.bouffetrack.data.local.UserPreferencesRepository
import app.bouffetrack.data.repository.NutritionRepository
import app.bouffetrack.domain.model.DailyGoals
import app.bouffetrack.domain.model.DailySummary
import app.bouffetrack.domain.model.HealthLogEntry
import app.bouffetrack.domain.model.PeriodHealthSummary
import java.time.LocalDate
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
    val goals: DailyGoals = DailyGoals(),
    val healthSummary: PeriodHealthSummary? = null,
    val healthLogs: List<HealthLogEntry> = emptyList(),
    val coachFlirtyMode: Boolean = true,
    val unlockedCoachScenes: Set<String> = emptySet()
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
    private val healthConnectManager: HealthConnectManager,
    preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val selectedDaysFlow = MutableStateFlow(7)
    private val healthSummaryFlow = MutableStateFlow<PeriodHealthSummary?>(null)

    private val _exportMessage = MutableStateFlow<String?>(null)
    val exportMessage: StateFlow<String?> = _exportMessage.asStateFlow()

    init {
        refreshHealthSummary()
    }

    val uiState: StateFlow<StatsUiState> = combine(
        selectedDaysFlow,
        selectedDaysFlow.flatMapLatest { days -> repository.observeSummariesForLastDays(days) },
        selectedDaysFlow.flatMapLatest { days -> repository.observeHealthLogsForLastDays(days) },
        preferencesRepository.settingsFlow,
        healthSummaryFlow
    ) { days, summaries, logs, settings, health ->
        StatsUiState(
            selectedDays = days,
            summaries = summaries,
            goals = settings.goals,
            healthSummary = health,
            healthLogs = logs.sortedByDescending { it.timestampMillis },
            coachFlirtyMode = settings.coachFlirtyMode,
            unlockedCoachScenes = settings.unlockedCoachScenes
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = StatsUiState()
    )

    fun logHealthMeasure(weightKg: Double?, systolic: Int?, diastolic: Int?, pulse: Int?, notes: String) {
        viewModelScope.launch {
            repository.addHealthLog(
                HealthLogEntry(
                    date = LocalDate.now().toString(),
                    weightKg = weightKg,
                    systolicMmHg = systolic,
                    diastolicMmHg = diastolic,
                    pulseBpm = pulse,
                    notes = notes
                )
            )
        }
    }

    fun deleteHealthLog(id: Long) {
        viewModelScope.launch {
            repository.deleteHealthLog(id)
        }
    }

    fun selectPeriod(days: Int) {
        selectedDaysFlow.value = days
        refreshHealthSummary()
    }

    fun refreshHealthSummary() {
        viewModelScope.launch {
            healthSummaryFlow.value = healthConnectManager.readPeriodSummary(selectedDaysFlow.value)
        }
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

    fun exportHealthReportCsvToUri(uri: Uri) {
        viewModelScope.launch {
            val result = runCatching {
                val logs = uiState.value.healthLogs
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        HealthReportExporter.writeToStream(logs, out)
                    } ?: error("Impossible d'ouvrir le fichier cible.")
                }
                logs.size
            }
            _exportMessage.value = result.fold(
                onSuccess = { count -> "Rapport tension & poids exporté ($count mesure(s))." },
                onFailure = { err -> "Erreur export rapport : ${err.message}" }
            )
        }
    }

    fun clearExportMessage() {
        _exportMessage.value = null
    }
}
