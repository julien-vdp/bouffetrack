package app.bouffetrack.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import app.bouffetrack.domain.model.BloodPressureCategory
import app.bouffetrack.ui.theme.CoralFlame
import app.bouffetrack.ui.theme.ElectricCyan
import app.bouffetrack.ui.theme.MintSpark
import app.bouffetrack.ui.theme.SolarAmber
import java.util.Locale

fun bpCategoryColor(category: BloodPressureCategory): Color = when (category) {
    BloodPressureCategory.OPTIMAL -> MintSpark
    BloodPressureCategory.NORMAL -> ElectricCyan
    BloodPressureCategory.HIGH_NORMAL -> SolarAmber
    BloodPressureCategory.ELEVATED -> CoralFlame
    BloodPressureCategory.UNKNOWN -> Color(0xFF8A9690)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HealthLogModalSheet(
    initialWeightKg: Double?,
    initialSystolic: Int? = null,
    initialDiastolic: Int? = null,
    onDismiss: () -> Unit,
    onSave: (weightKg: Double?, systolic: Int?, diastolic: Int?, pulse: Int?, notes: String) -> Unit
) {
    var weightText by remember(initialWeightKg) {
        mutableStateOf(initialWeightKg?.let { "%.1f".format(Locale.US, it) } ?: "")
    }
    var systolicText by remember(initialSystolic) {
        mutableStateOf(initialSystolic?.toString() ?: "")
    }
    var diastolicText by remember(initialDiastolic) {
        mutableStateOf(initialDiastolic?.toString() ?: "")
    }
    var pulseText by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    val parsedWeight = weightText.replace(",", ".").toDoubleOrNull()?.takeIf { it in 30.0..260.0 }
    val parsedSys = systolicText.toIntOrNull()?.takeIf { it in 70..260 }
    val parsedDia = diastolicText.toIntOrNull()?.takeIf { it in 40..160 }
    val parsedPulse = pulseText.toIntOrNull()?.takeIf { it in 35..220 }
    val bpCat = BloodPressureCategory.classify(parsedSys, parsedDia)
    val canSave = parsedWeight != null || (parsedSys != null && parsedDia != null)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Poids & Tension du jour",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Black
            )
            Text(
                text = "Tu peux renseigner le poids seul, la tension seule, ou les deux en même temps.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Weight Section
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.MonitorWeight, contentDescription = null, tint = ElectricCyan)
                        Text(
                            text = "Poids (kg)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    OutlinedTextField(
                        value = weightText,
                        onValueChange = { weightText = it },
                        label = { Text("Ex : 77.4") },
                        suffix = { Text("kg") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Blood Pressure Section
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Favorite, contentDescription = null, tint = CoralFlame)
                            Text(
                                text = "Tension artérielle",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (bpCat != BloodPressureCategory.UNKNOWN) {
                            val badgeColor = bpCategoryColor(bpCat)
                            Surface(
                                shape = RoundedCornerShape(100.dp),
                                color = badgeColor.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = bpCat.labelFr,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = badgeColor,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = systolicText,
                            onValueChange = { systolicText = it },
                            label = { Text("Systolique (SYS)") },
                            placeholder = { Text("125") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = diastolicText,
                            onValueChange = { diastolicText = it },
                            label = { Text("Diastolique (DIA)") },
                            placeholder = { Text("80") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    OutlinedTextField(
                        value = pulseText,
                        onValueChange = { pulseText = it },
                        label = { Text("Pouls (bpm, optionnel)") },
                        placeholder = { Text("65") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (bpCat != BloodPressureCategory.UNKNOWN) {
                        Text(
                            text = bpCat.adviceShortFr,
                            style = MaterialTheme.typography.bodySmall,
                            color = bpCategoryColor(bpCat),
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // Quick Context Chips + Note
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("Matin au repos", "Soir au repos", "Après sport", "Stress / fatigue").forEach { preset ->
                    FilterChip(
                        selected = notes == preset,
                        onClick = { notes = if (notes == preset) "" else preset },
                        shape = RoundedCornerShape(100.dp),
                        label = { Text(preset, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Note (optionnel)") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    onSave(parsedWeight, parsedSys, parsedDia, parsedPulse, notes.trim())
                    onDismiss()
                },
                enabled = canSave,
                shape = RoundedCornerShape(100.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Enregistrer ma mesure", fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}
