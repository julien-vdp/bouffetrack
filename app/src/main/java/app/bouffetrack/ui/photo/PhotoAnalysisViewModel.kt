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
import app.bouffetrack.domain.model.FoodItem
import app.bouffetrack.domain.model.FoodSource
import app.bouffetrack.domain.model.MealEntry
import app.bouffetrack.domain.model.MealType
import app.bouffetrack.domain.model.NovaGroup
import app.bouffetrack.domain.model.NutriScore
import app.bouffetrack.domain.model.SavedMealItem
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
import java.io.File
import javax.inject.Inject
import kotlin.math.roundToInt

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
    val saveAsReusableMeal: Boolean = true,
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

    private var lastCompressedJpeg: ByteArray? = null

    fun onPhotoSelected(uri: Uri) {
        lastCompressedJpeg = null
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

    fun updateDishTitle(title: String) {
        _uiState.update { it.copy(dishTitle = title) }
    }

    fun toggleSaveAsReusableMeal(enabled: Boolean) {
        _uiState.update { it.copy(saveAsReusableMeal = enabled) }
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
            val jpegBytes = jpegResult.getOrThrow()
            lastCompressedJpeg = jpegBytes
            analyzer.analyzeMealPhoto(jpegBytes, hint)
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
            val cleanDishTitle = state.dishTitle.trim().ifBlank {
                state.items.joinToString(" + ") { it.name }.take(48)
            }

            // Persist the dish photo permanently in app storage so it stays reusable in History
            val savedPhotoPath = if (state.saveAsReusableMeal) {
                persistMealPhoto(state.selectedPhotoUri, lastCompressedJpeg, now)
            } else {
                null
            }

            val entries = state.items.mapIndexed { idx, item ->
                MealEntry(
                    date = date,
                    timestampMillis = now + idx,
                    mealType = mealType,
                    foodName = item.name,
                    brand = cleanDishTitle,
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
                    notes = "Photo IA : $cleanDishTitle"
                )
            }
            repository.addMealEntries(entries)

            // Also save each detected dish item into local food catalog (per 100g) for future search
            state.items.forEach { item ->
                val scale100 = 100.0 / item.grams.coerceAtLeast(1.0)
                repository.saveCustomFood(
                    FoodItem(
                        name = item.name,
                        brand = cleanDishTitle,
                        source = FoodSource.AI_PHOTO,
                        caloriesPer100g = item.caloriesKcal * scale100,
                        proteinPer100g = item.proteinGrams * scale100,
                        carbsPer100g = item.carbsGrams * scale100,
                        sugarsPer100g = item.sugarsGrams * scale100,
                        fatPer100g = item.fatGrams * scale100,
                        saturatedFatPer100g = item.saturatedFatGrams * scale100,
                        fiberPer100g = item.fiberGrams * scale100,
                        saltPer100g = item.saltGrams * scale100,
                        nutriScore = item.nutriScore,
                        novaGroup = item.novaGroup,
                        servingQuantityGrams = item.grams,
                        packageLabel = "${item.grams.roundToInt()} g (Photo IA)"
                    )
                )
            }

            // Save the complete Photo IA plate as a 1-tap reusable SavedMeal with its photo!
            if (state.saveAsReusableMeal) {
                repository.saveMealTemplate(
                    name = cleanDishTitle,
                    defaultMealType = mealType,
                    items = entries.map { SavedMealItem.fromMealEntry(it) },
                    source = FoodSource.AI_PHOTO,
                    photoPath = savedPhotoPath
                )
            }

            onSaved()
        }
    }

    private suspend fun persistMealPhoto(uri: Uri?, cachedBytes: ByteArray?, timestamp: Long): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                val bytes = cachedBytes ?: uri?.let { compressUriToJpegBytes(it) } ?: return@runCatching null
                val dir = File(context.filesDir, "saved_meal_photos").apply { mkdirs() }
                val outFile = File(dir, "meal_$timestamp.jpg")
                outFile.writeBytes(bytes)
                outFile.absolutePath
            }.getOrNull()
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
