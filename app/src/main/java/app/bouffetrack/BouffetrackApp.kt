package app.bouffetrack

import android.app.Application
import app.bouffetrack.data.repository.NutritionRepository
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class BouffetrackApp : Application() {

    @Inject
    lateinit var nutritionRepository: NutritionRepository

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        appScope.launch {
            nutritionRepository.ensureCiqualSeeded()
        }
    }
}
