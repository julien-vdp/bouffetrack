package app.bouffetrack.data.health

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.MealType as HealthMealType
import androidx.health.connect.client.records.NutritionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.TotalCaloriesBurnedRecord
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import androidx.health.connect.client.units.Energy
import androidx.health.connect.client.units.Mass
import app.bouffetrack.domain.model.DailyHealthMetrics
import app.bouffetrack.domain.model.HealthConnectStatus
import app.bouffetrack.domain.model.MealEntry
import app.bouffetrack.domain.model.MealType
import app.bouffetrack.domain.model.PeriodHealthSummary
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HealthConnectManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        const val PROVIDER_PACKAGE_NAME = "com.google.android.apps.healthdata"

        val READ_PERMISSIONS: Set<String> = setOf(
            HealthPermission.getReadPermission(StepsRecord::class),
            HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class),
            HealthPermission.getReadPermission(TotalCaloriesBurnedRecord::class),
            HealthPermission.getReadPermission(WeightRecord::class)
        )

        val WRITE_NUTRITION_PERMISSION: String =
            HealthPermission.getWritePermission(NutritionRecord::class)

        val ALL_PERMISSIONS: Set<String> = READ_PERMISSIONS + WRITE_NUTRITION_PERMISSION
    }

    fun getAvailability(): HealthConnectStatus {
        return when (HealthConnectClient.getSdkStatus(context, PROVIDER_PACKAGE_NAME)) {
            HealthConnectClient.SDK_AVAILABLE -> HealthConnectStatus.AVAILABLE
            HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> HealthConnectStatus.INSTALL_REQUIRED
            else -> HealthConnectStatus.UNAVAILABLE
        }
    }

    private fun getClientOrNull(): HealthConnectClient? {
        if (getAvailability() != HealthConnectStatus.AVAILABLE) return null
        return runCatching { HealthConnectClient.getOrCreate(context) }.getOrNull()
    }

    suspend fun getGrantedPermissions(): Set<String> {
        val client = getClientOrNull() ?: return emptySet()
        return runCatching { client.permissionController.getGrantedPermissions() }
            .getOrDefault(emptySet())
    }

    suspend fun hasReadPermissions(): Boolean {
        val granted = getGrantedPermissions()
        return READ_PERMISSIONS.any { it in granted }
    }

    suspend fun hasAllReadPermissions(): Boolean {
        val granted = getGrantedPermissions()
        return READ_PERMISSIONS.all { it in granted }
    }

    suspend fun hasWriteNutritionPermission(): Boolean {
        return WRITE_NUTRITION_PERMISSION in getGrantedPermissions()
    }

    suspend fun readDailyMetrics(
        date: LocalDate,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): DailyHealthMetrics? {
        val client = getClientOrNull() ?: return null
        val granted = getGrantedPermissions()
        if (READ_PERMISSIONS.none { it in granted }) return null

        val startOfDay = date.atStartOfDay(zoneId).toInstant()
        val endOfDay = date.plusDays(1).atStartOfDay(zoneId).toInstant()

        val metricsToQuery = buildSet {
            if (HealthPermission.getReadPermission(StepsRecord::class) in granted) {
                add(StepsRecord.COUNT_TOTAL)
            }
            if (HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class) in granted) {
                add(ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL)
            }
            if (HealthPermission.getReadPermission(TotalCaloriesBurnedRecord::class) in granted) {
                add(TotalCaloriesBurnedRecord.ENERGY_TOTAL)
            }
        }

        val aggregate = if (metricsToQuery.isNotEmpty()) {
            runCatching {
                client.aggregate(
                    AggregateRequest(
                        metrics = metricsToQuery,
                        timeRangeFilter = TimeRangeFilter.between(startOfDay, endOfDay)
                    )
                )
            }.getOrNull()
        } else {
            null
        }

        val steps = aggregate?.get(StepsRecord.COUNT_TOTAL) ?: 0L
        val activeKcal = aggregate?.get(ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL)?.inKilocalories ?: 0.0
        val totalKcal = aggregate?.get(TotalCaloriesBurnedRecord.ENERGY_TOTAL)?.inKilocalories ?: 0.0

        var latestWeightKg: Double? = null
        var latestWeightDate: String? = null
        if (HealthPermission.getReadPermission(WeightRecord::class) in granted) {
            val weightStart = date.minusDays(90).atStartOfDay(zoneId).toInstant()
            val weightRecords = runCatching {
                client.readRecords(
                    ReadRecordsRequest(
                        recordType = WeightRecord::class,
                        timeRangeFilter = TimeRangeFilter.between(weightStart, endOfDay)
                    )
                ).records
            }.getOrDefault(emptyList())

            val latest = weightRecords.maxByOrNull { it.time }
            if (latest != null) {
                latestWeightKg = latest.weight.inKilograms
                latestWeightDate = latest.time.atZone(zoneId).toLocalDate().toString()
            }
        }

        return DailyHealthMetrics(
            date = date.toString(),
            steps = steps,
            activeCaloriesBurned = activeKcal,
            totalCaloriesBurned = totalKcal,
            latestWeightKg = latestWeightKg,
            latestWeightDate = latestWeightDate
        )
    }

    suspend fun readPeriodSummary(
        days: Int,
        endDate: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): PeriodHealthSummary? {
        val client = getClientOrNull() ?: return null
        val granted = getGrantedPermissions()
        if (READ_PERMISSIONS.none { it in granted }) return null

        val safeDays = days.coerceAtLeast(1)
        val startInstant = endDate.minusDays((safeDays - 1).toLong()).atStartOfDay(zoneId).toInstant()
        val endInstant = endDate.plusDays(1).atStartOfDay(zoneId).toInstant()

        val metricsToQuery = buildSet {
            if (HealthPermission.getReadPermission(StepsRecord::class) in granted) {
                add(StepsRecord.COUNT_TOTAL)
            }
            if (HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class) in granted) {
                add(ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL)
            }
        }

        val aggregate = if (metricsToQuery.isNotEmpty()) {
            runCatching {
                client.aggregate(
                    AggregateRequest(
                        metrics = metricsToQuery,
                        timeRangeFilter = TimeRangeFilter.between(startInstant, endInstant)
                    )
                )
            }.getOrNull()
        } else {
            null
        }

        val totalSteps = aggregate?.get(StepsRecord.COUNT_TOTAL) ?: 0L
        val totalActiveKcal = aggregate?.get(ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL)?.inKilocalories ?: 0.0

        var latestWeightKg: Double? = null
        var weightDeltaKg: Double? = null
        if (HealthPermission.getReadPermission(WeightRecord::class) in granted) {
            val weightRecords = runCatching {
                client.readRecords(
                    ReadRecordsRequest(
                        recordType = WeightRecord::class,
                        timeRangeFilter = TimeRangeFilter.between(startInstant, endInstant)
                    )
                ).records.sortedBy { it.time }
            }.getOrDefault(emptyList())

            if (weightRecords.isNotEmpty()) {
                latestWeightKg = weightRecords.last().weight.inKilograms
                if (weightRecords.size >= 2) {
                    weightDeltaKg = weightRecords.last().weight.inKilograms - weightRecords.first().weight.inKilograms
                }
            } else {
                // Fallback to last 90 days for latest known weight
                val older = runCatching {
                    client.readRecords(
                        ReadRecordsRequest(
                            recordType = WeightRecord::class,
                            timeRangeFilter = TimeRangeFilter.between(
                                endDate.minusDays(90).atStartOfDay(zoneId).toInstant(),
                                endInstant
                            )
                        )
                    ).records.maxByOrNull { it.time }
                }.getOrNull()
                latestWeightKg = older?.weight?.inKilograms
            }
        }

        return PeriodHealthSummary(
            days = safeDays,
            totalSteps = totalSteps,
            avgDailySteps = totalSteps / safeDays,
            avgActiveCaloriesBurned = totalActiveKcal / safeDays,
            latestWeightKg = latestWeightKg,
            weightDeltaKg = weightDeltaKg
        )
    }

    suspend fun writeMealEntry(entry: MealEntry): Boolean {
        val client = getClientOrNull() ?: return false
        if (!hasWriteNutritionPermission()) return false

        val zone = ZoneId.systemDefault()
        val endTime = Instant.ofEpochMilli(entry.timestampMillis)
        val startTime = endTime.minusSeconds(60)
        val offset = zone.rules.getOffset(endTime)

        val record = NutritionRecord(
            metadata = Metadata.manualEntry(),
            startTime = startTime,
            startZoneOffset = offset,
            endTime = endTime,
            endZoneOffset = offset,
            name = entry.foodName,
            mealType = when (entry.mealType) {
                MealType.BREAKFAST -> HealthMealType.MEAL_TYPE_BREAKFAST
                MealType.LUNCH -> HealthMealType.MEAL_TYPE_LUNCH
                MealType.DINNER -> HealthMealType.MEAL_TYPE_DINNER
                MealType.SNACK -> HealthMealType.MEAL_TYPE_SNACK
            },
            energy = Energy.kilocalories(entry.caloriesKcal.coerceAtLeast(0.0)),
            protein = Mass.grams(entry.proteinGrams.coerceAtLeast(0.0)),
            totalCarbohydrate = Mass.grams(entry.carbsGrams.coerceAtLeast(0.0)),
            sugar = Mass.grams(entry.sugarsGrams.coerceAtLeast(0.0)),
            totalFat = Mass.grams(entry.fatGrams.coerceAtLeast(0.0)),
            saturatedFat = Mass.grams(entry.saturatedFatGrams.coerceAtLeast(0.0)),
            dietaryFiber = Mass.grams(entry.fiberGrams.coerceAtLeast(0.0))
        )

        return runCatching {
            client.insertRecords(listOf(record))
            true
        }.getOrDefault(false)
    }
}
