package com.monogluco.app.presentation.calculator

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.monogluco.app.domain.model.BolusCalculationResult
import com.monogluco.app.domain.model.MonkeyMood
import com.monogluco.app.domain.usecase.UnitsFormatter
import com.monogluco.app.presentation.theme.CalmPlum
import com.monogluco.app.presentation.theme.DangerRed
import com.monogluco.app.presentation.theme.LocalIsDarkTheme
import com.monogluco.app.presentation.theme.RoseBright
import com.monogluco.app.presentation.theme.RosePrimary
import com.monogluco.app.presentation.theme.SafeGreen
import com.monogluco.app.presentation.theme.WarningAmber
import com.monogluco.app.presentation.theme.dangerStatusColors

internal val CALCULATOR_QUICK_NOTES = listOf(
    "Desayuno",
    "Almuerzo",
    "Merienda",
    "Cena",
    "Afuera",
    "Corrección"
)

@Composable
internal fun FloatingSuggestedDoseBar(
    result: BolusCalculationResult.SuggestedDose,
    onScrollToBreakdown: () -> Unit,
    onQuickRegister: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val accentColor = if (isDark) {
        when {
            result.exceedsMaxSafeDose || result.mood == MonkeyMood.VERY_HIGH_WORRIED -> Color(0xFFFF8A80)
            result.mood == MonkeyMood.HIGH_WORRIED || result.mood == MonkeyMood.STACKING_WARNING -> Color(0xFFFFB74D)
            result.mood == MonkeyMood.HAPPY_IN_RANGE -> Color(0xFF6EE7B7)
            result.mood == MonkeyMood.CALM_SLIGHTLY_HIGH -> Color(0xFFCE93D8)
            else -> RoseBright
        }
    } else {
        when {
            result.exceedsMaxSafeDose || result.mood == MonkeyMood.VERY_HIGH_WORRIED -> DangerRed
            result.mood == MonkeyMood.HIGH_WORRIED || result.mood == MonkeyMood.STACKING_WARNING -> WarningAmber
            result.mood == MonkeyMood.HAPPY_IN_RANGE -> SafeGreen
            result.mood == MonkeyMood.CALM_SLIGHTLY_HIGH -> CalmPlum
            else -> RosePrimary
        }
    }
    val split = result.splitDosePlan?.takeIf { it.isSplittable }
    val unitsText = if (split != null) {
        "${UnitsFormatter.format(split.firstDoseUnits)} + ${UnitsFormatter.format(split.secondDoseUnits)} U"
    } else {
        "${UnitsFormatter.format(result.suggestedUnits)} U"
    }

    Surface(
        onClick = onScrollToBreakdown,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.4.dp, accentColor.copy(alpha = 0.55f)),
        shadowElevation = 6.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = accentColor.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = unitsText,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = accentColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
                Column {
                    Text(
                        text = when {
                            result.exceedsMaxSafeDose -> "Dosis alta sugerida"
                            split != null -> "Dosis dividida"
                            result.mood == MonkeyMood.VERY_HIGH_WORRIED -> "Glucemia muy alta"
                            else -> "Dosis sugerida"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                    Text(
                        text = "Tocá para ver desglose",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
            Button(
                onClick = onQuickRegister,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = accentColor,
                    contentColor = if (isDark) Color(0xFF1A1115) else Color.White
                )
            ) {
                Text(
                    text = when {
                        result.exceedsMaxSafeDose || result.isImpendingHypoglycemia -> "Revisar"
                        split != null -> "Ver"
                        result.suggestedUnits > 0.0 -> "Registrar"
                        else -> "Guardar"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1
                )
            }
        }
    }
}


@Composable
internal fun HighDoseConfirmDialog(
    unitsToConfirm: Double,
    maxSafeDoseUnits: Double,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val danger = dangerStatusColors()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Dosis alta (${UnitsFormatter.format(unitsToConfirm)} U)") },
        text = {
            Text("Esta dosis supera tu tope máximo configurado (${UnitsFormatter.format(maxSafeDoseUnits)} U). Revisá la glucemia y las comidas antes de aplicar. ¿Querés registrarla igual?")
        },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text("Sí, registrar", color = danger.accent) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Revisar") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AdjustDoseDialog(
    initialSuggestedUnits: Double,
    penStepUnits: Double,
    maxSafeDoseUnits: Double,
    onSave: (Double, String) -> Unit,
    onDismiss: () -> Unit
) {
    val danger = dangerStatusColors()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var customUnits by rememberSaveable(initialSuggestedUnits) { mutableDoubleStateOf(initialSuggestedUnits) }
    var noteText by rememberSaveable { mutableStateOf("") }
    val stepLabel = UnitsFormatter.format(penStepUnits)

    fun dismissWithHide() {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        onDismiss()
    }

    AlertDialog(
        onDismissRequest = ::dismissWithHide,
        title = { Text("Registrar con ajustes") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Unidades que realmente aplicaste ($stepLabel):",
                    style = MaterialTheme.typography.labelLarge
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalIconButton(
                        onClick = { customUnits = (customUnits - penStepUnits).coerceAtLeast(0.0) },
                        enabled = customUnits > 0.0,
                        shape = CircleShape,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    ) { Icon(Icons.Default.Remove, contentDescription = "Restar $stepLabel unidades") }
                    Text(
                        text = "${UnitsFormatter.format(customUnits)} U",
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.width(96.dp),
                        textAlign = TextAlign.Center
                    )
                    FilledTonalIconButton(
                        onClick = { customUnits = (customUnits + penStepUnits).coerceAtMost(60.0) },
                        shape = CircleShape,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    ) { Icon(Icons.Default.Add, contentDescription = "Sumar $stepLabel unidades") }
                }
                if (customUnits > maxSafeDoseUnits) {
                    Text(
                        text = "Supera tu tope habitual (${UnitsFormatter.format(maxSafeDoseUnits)} U). Te pediremos confirmación al guardar.",
                        style = MaterialTheme.typography.bodySmall,
                        color = danger.accent
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    CALCULATOR_QUICK_NOTES.forEach { quickNote ->
                        FilterChip(
                            selected = noteText.trim().equals(quickNote, ignoreCase = true),
                            onClick = {
                                noteText = if (noteText.trim().equals(quickNote, ignoreCase = true)) "" else quickNote
                            },
                            label = { Text(quickNote, maxLines = 1) }
                        )
                    }
                }
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it.take(80) },
                    label = { Text("Nota (opcional)") },
                    placeholder = { Text("Ej: cena afuera, antes de dormir") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                focusManager.clearFocus(force = true)
                keyboardController?.hide()
                onSave(customUnits, noteText)
            }) { Text("Guardar") }
        },
        dismissButton = {
            TextButton(onClick = ::dismissWithHide) { Text("Cancelar") }
        }
    )
}
