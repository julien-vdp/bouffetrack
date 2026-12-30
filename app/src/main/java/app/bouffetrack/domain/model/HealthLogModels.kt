package app.bouffetrack.domain.model

enum class BloodPressureCategory(
    val labelFr: String,
    val adviceShortFr: String
) {
    OPTIMAL("Optimale", "Excellente tension au repos."),
    NORMAL("Normale", "Dans les valeurs normales."),
    HIGH_NORMAL("Normale haute", "À surveiller : garde un œil sur le sel (< 5 g/j) et l'activité."),
    ELEVATED("Élevée", "Mesure haute : reprends au repos et parles-en à ton médecin si ça se répète."),
    UNKNOWN("Non renseignée", "");

    companion object {
        fun classify(systolic: Int?, diastolic: Int?): BloodPressureCategory {
            if (systolic == null || diastolic == null || systolic <= 0 || diastolic <= 0) return UNKNOWN
            return when {
                systolic >= 140 || diastolic >= 90 -> ELEVATED
                systolic >= 130 || diastolic >= 85 -> HIGH_NORMAL
                systolic >= 120 || diastolic >= 80 -> NORMAL
                else -> OPTIMAL
            }
        }
    }
}

data class HealthLogEntry(
    val id: Long = 0,
    val date: String, // YYYY-MM-DD
    val timestampMillis: Long = System.currentTimeMillis(),
    val weightKg: Double? = null,
    val systolicMmHg: Int? = null,
    val diastolicMmHg: Int? = null,
    val pulseBpm: Int? = null,
    val notes: String = ""
) {
    val bpCategory: BloodPressureCategory
        get() = BloodPressureCategory.classify(systolicMmHg, diastolicMmHg)

    val hasBloodPressure: Boolean
        get() = systolicMmHg != null && diastolicMmHg != null && systolicMmHg > 0 && diastolicMmHg > 0

    val formattedBp: String?
        get() = if (hasBloodPressure) "$systolicMmHg/$diastolicMmHg mmHg" else null
}

enum class ActivityLevel(
    val storageKey: String,
    val labelFr: String,
    val multiplier: Double
) {
    SEDENTARY("sedentary", "Sédentaire", 1.2),
    LIGHT("light", "Léger (1-2×/sem)", 1.375),
    MODERATE("moderate", "Modéré (3-4×/sem)", 1.55),
    ACTIVE("active", "Actif (5-6×/sem)", 1.725),
    ATHLETE("athlete", "Très actif", 1.9);

    companion object {
        fun fromKey(key: String?): ActivityLevel =
            entries.firstOrNull { it.storageKey == key } ?: MODERATE
    }
}

enum class FitnessGoal(
    val storageKey: String,
    val labelFr: String,
    val calorieDeltaKcal: Int,
    val proteinPerKg: Double
) {
    FAT_LOSS("fat_loss", "Perte de poids", -400, 1.8),
    RECOMP("recomp", "Sèche douce / Recomp", -200, 1.9),
    MAINTAIN("maintain", "Maintien", 0, 1.5),
    MUSCLE_GAIN("muscle_gain", "Prise de masse", +250, 1.8);

    companion object {
        fun fromKey(key: String?): FitnessGoal =
            entries.firstOrNull { it.storageKey == key } ?: MAINTAIN
    }
}

data class UserBodyProfile(
    val ageYears: Int = 35,
    val isMale: Boolean = true,
    val heightCm: Int = 178,
    val currentWeightKg: Double = 78.0,
    val targetWeightKg: Double = 75.0,
    val activityLevel: ActivityLevel = ActivityLevel.MODERATE,
    val fitnessGoal: FitnessGoal = FitnessGoal.RECOMP,
    val monitorsBloodPressure: Boolean = true
)
