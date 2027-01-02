package app.bouffetrack.ui.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.bouffetrack.data.local.UserPreferencesRepository
import app.bouffetrack.data.repository.NutritionRepository
import app.bouffetrack.domain.model.DishHistoryItem
import app.bouffetrack.domain.model.MealType
import app.bouffetrack.domain.model.SavedMeal
import app.bouffetrack.domain.util.CoachRewardId
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

@HiltViewModel
class QuickAddViewModel @Inject constructor(
    private val repository: NutritionRepository,
    preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    val recentDishes: StateFlow<List<DishHistoryItem>> = repository.observeDishHistory()
        .map { it.take(80) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val savedMeals: StateFlow<List<SavedMeal>> = repository.observeSavedMeals()
        .map { it.take(40) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val showerUnlocked: StateFlow<Boolean> = preferencesRepository.settingsFlow
        .map { CoachRewardId.SHOWER.storageKey in it.unlockedCoachScenes }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = false
        )

    fun quickLogDish(dish: DishHistoryItem, mealType: MealType, date: String = LocalDate.now().toString()) {
        viewModelScope.launch {
            repository.addMealEntry(
                dish.toMealEntry(date = date, mealType = mealType)
            )
        }
    }

    fun quickLogSavedMeal(meal: SavedMeal, mealType: MealType, date: String = LocalDate.now().toString()) {
        viewModelScope.launch {
            repository.logSavedMeal(meal = meal, date = date, mealType = mealType)
        }
    }
}
