package app.bouffetrack.ui.photo

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.bouffetrack.data.local.UserPreferencesRepository
import app.bouffetrack.data.remote.MealPhotoAnalyzer
import app.bouffetrack.data.repository.NutritionRepository
import app.bouffetrack.domain.model.AiRecognizedItem
import app.bouffetrack.domain.model.FoodSource
import app.bouffetrack.domain.model.MealEntry
import app.bouffetrack.domain.model.MealType
import app.bouffetrack.domain.model.NovaGroup
import app.bouffetrack.domain.model.NutriScore
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import javax.inject.Inject

data class EditableAiItem(
    val id: Int,
    val name: String,
    val grams: Double,
    val caloriesKcal: Double,
    val proteinGrams: Double,
    val carbsGrams: Double,
    val sugarsGrams: Double,
    val fatGrams: Double,
    val saturatedFatGrams: Double,
    val fiberGrams: Double,
    val saltGrams: Double,
    val nutriScore: NutriScore,
    val novaGroup: NovaGroup,
    val confidence: Double
) {
    fun scaledToGrams(newGrams: Double): EditableAiItem {
        val safeOld = grams.coerceAtLeast(1.0)
        val safeNew = newGrams.coerceAtLeast(1.0)
        val factor = safeNew / safeOld
        return copy(
            grams = safeNew,
            caloriesKcal = caloriesKcal * factor,
            proteinGrams = proteinGrams * factor,
            carbsGrams = carbsGrams * factor,
            sugarsGrams = sugarsGrams * factor,
            fatGrams = fatGrams * factor,
            saturatedFatGrams = saturatedFatGrams * factor,
            fiberGrams = fiberGrams * factor,
            saltGrams = saltGrams * factor
        )
    }

    companion object {
        fun fromAi(index: Int, item: AiRecognizedItem): EditableAiItem = EditableAiItem(
            id = index,
            name = item.name,
            grams = item.estimatedGrams.coerceAtLeast(1.0),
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
            confidence = item.confidence
        )
    }
}

data class PhotoAnalysisUiState(
    val selectedPhotoUri: Uri? = null,
    val userHint: String = "",
    val isAnalyzing: Boolean = false,
    val dishTitle: String = "",
    val qualitySummary: String = "",
    val items: List<EditableAiItem> = emptyList(),
    val error: String? = null
)

@HiltViewModel
class PhotoAnalysisViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val analyzer: MealPhotoAnalyzer,
    private val repository: NutritionRepository,
    preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    val hasApiKey: StateFlow<Boolean> = preferencesRepository.settingsFlow
        .map { it.geminiApiKey.isNotBlank() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = true
        )

    private val _uiState = MutableStateFlow(PhotoAnalysisUiState())
    val uiState: StateFlow<PhotoAnalysisUiState> = _uiState.asStateFlow()

    fun onPhotoSelected(uri: Uri) {
        _uiState.update {
            it.copy(
                selectedPhotoUri = uri,
                dishTitle = "",
                qualitySummary = "",
                items = emptyList(),
                error = null
            )
        }
    }

    fun updateHint(hint: String) {
        _uiState.update { it.copy(userHint = hint) }
    }

    fun analyzeCurrentPhoto() {
        val uri = _uiState.value.selectedPhotoUri ?: return
        val hint = _uiState.value.userHint
        viewModelScope.launch {
            _uiState.update { it.copy(isAnalyzing = true, error = null) }
            val jpegResult = runCatching { compressUriToJpegBytes(uri) }
            if (jpegResult.isFailure) {
                _uiState.update {
                    it.copy(
                        isAnalyzing = false,
                        error = "Impossible de lire la photo sélectionnée."
                    )
                }
                return@launch
            }
            analyzer.analyzeMealPhoto(jpegResult.getOrThrow(), hint)
                .onSuccess { analysis ->
                    _uiState.update {
                        it.copy(
                            isAnalyzing = false,
                            dishTitle = analysis.dishTitle,
                            qualitySummary = analysis.qualitySummary,
                            items = analysis.items.mapIndexed { idx, item ->
                                EditableAiItem.fromAi(idx, item)
                            },
                            error = null
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isAnalyzing = false,
                            error = err.message ?: "Échec de l'analyse IA."
                        )
                    }
                }
        }
    }

    fun updateItemGrams(itemId: Int, newGrams: Double) {
        if (newGrams <= 0) return
        _uiState.update { state ->
            state.copy(
                items = state.items.map { item ->
                    if (item.id == itemId) item.scaledToGrams(newGrams) else item
                }
            )
        }
    }

    fun removeItem(itemId: Int) {
        _uiState.update { state ->
            state.copy(items = state.items.filterNot { it.id == itemId })
        }
    }

    fun saveAllItems(
        date: String,
        mealType: MealType,
        onSaved: () -> Unit
    ) {
        val state = _uiState.value
        if (state.items.isEmpty()) return
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val entries = state.items.map { item ->
                MealEntry(
                    date = date,
                    timestampMillis = now,
                    mealType = mealType,
                    foodName = item.name,
                    brand = state.dishTitle,
                    source = FoodSource.AI_PHOTO,
                    quantityGrams = item.grams,
                    caloriesKcal = item.caloriesKcal,
                    proteinGrams = item.proteinGrams,
                    carbsGrams = item.carbsGrams,
                    sugarsGrams = item.sugarsGrams,
                    fatGrams = item.fatGrams,
                    saturatedFatGrams = item.saturatedFatGrams,
                    fiberGrams = item.fiberGrams,
                    saltGrams = item.saltGrams,
                    nutriScore = item.nutriScore,
                    novaGroup = item.novaGroup,
                    notes = "Analysé par IA"
                )
            }
            repository.addMealEntries(entries)
            onSaved()
        }
    }

    private suspend fun compressUriToJpegBytes(uri: Uri): ByteArray = withContext(Dispatchers.IO) {
        val rawBitmap = context.contentResolver.openInputStream(uri)?.use { input ->
            BitmapFactory.decodeStream(input)
        } ?: error("Image illisible")

        val maxSide = 1024
        val scale = minOf(
            1f,
            maxSide.toFloat() / maxOf(rawBitmap.width, rawBitmap.height).coerceAtLeast(1)
        )
        val bitmap = if (scale < 1f) {
            Bitmap.createScaledBitmap(
                rawBitmap,
                (rawBitmap.width * scale).toInt().coerceAtLeast(1),
                (rawBitmap.height * scale).toInt().coerceAtLeast(1),
                true
            )
        } else {
            rawBitmap
        }

        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 82, out)
        if (bitmap !== rawBitmap) bitmap.recycle()
        rawBitmap.recycle()
        out.toByteArray()
    }
}
