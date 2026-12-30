package app.bouffetrack.ui.scanner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.bouffetrack.data.repository.NutritionRepository
import app.bouffetrack.domain.model.FoodItem
import app.bouffetrack.domain.model.MealEntry
import app.bouffetrack.domain.model.MealType
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface ScannerUiState {
    data object Scanning : ScannerUiState
    data class Loading(val barcode: String) : ScannerUiState
    data class Found(val barcode: String, val food: FoodItem) : ScannerUiState
    data class NotFound(val barcode: String) : ScannerUiState
    data class Error(val barcode: String, val message: String) : ScannerUiState
}

@HiltViewModel
class BarcodeScannerViewModel @Inject constructor(
    private val repository: NutritionRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<ScannerUiState>(ScannerUiState.Scanning)
    val uiState: StateFlow<ScannerUiState> = _uiState.asStateFlow()

    fun onBarcodeDetected(barcode: String) {
        if (_uiState.value !is ScannerUiState.Scanning) return
        val clean = barcode.trim()
        if (clean.length < 6) return
        viewModelScope.launch {
            _uiState.value = ScannerUiState.Loading(clean)
            repository.lookupBarcode(clean)
                .onSuccess { food ->
                    _uiState.value = if (food != null) {
                        ScannerUiState.Found(clean, food)
                    } else {
                        ScannerUiState.NotFound(clean)
                    }
                }
                .onFailure { err ->
                    _uiState.value = ScannerUiState.Error(
                        clean,
                        err.message ?: "Impossible de contacter Open Food Facts."
                    )
                }
        }
    }

    fun resumeScanning() {
        _uiState.value = ScannerUiState.Scanning
    }

    fun logScannedFood(
        food: FoodItem,
        date: String,
        mealType: MealType,
        quantityGrams: Double,
        onSaved: () -> Unit
    ) {
        viewModelScope.launch {
            repository.addMealEntry(
                MealEntry.fromFoodItem(
                    food = food,
                    date = date,
                    mealType = mealType,
                    quantityGrams = quantityGrams.coerceAtLeast(1.0)
                )
            )
            onSaved()
        }
    }
}
