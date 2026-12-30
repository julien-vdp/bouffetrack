package app.bouffetrack.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import app.bouffetrack.domain.model.HealthLogEntry

@Entity(
    tableName = "health_logs",
    indices = [Index(value = ["date"])]
)
data class HealthLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: String,
    val timestampMillis: Long,
    val weightKg: Double? = null,
    val systolicMmHg: Int? = null,
    val diastolicMmHg: Int? = null,
    val pulseBpm: Int? = null,
    val notes: String = ""
) {
    fun toDomain(): HealthLogEntry = HealthLogEntry(
        id = id,
        date = date,
        timestampMillis = timestampMillis,
        weightKg = weightKg,
        systolicMmHg = systolicMmHg,
        diastolicMmHg = diastolicMmHg,
        pulseBpm = pulseBpm,
        notes = notes
    )

    companion object {
        fun fromDomain(entry: HealthLogEntry): HealthLogEntity = HealthLogEntity(
            id = entry.id,
            date = entry.date,
            timestampMillis = entry.timestampMillis,
            weightKg = entry.weightKg,
            systolicMmHg = entry.systolicMmHg,
            diastolicMmHg = entry.diastolicMmHg,
            pulseBpm = entry.pulseBpm,
            notes = entry.notes
        )
    }
}
