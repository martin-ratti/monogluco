package com.monogluco.app.presentation.meals

import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.monogluco.app.domain.model.MealInputMode
import com.monogluco.app.domain.model.MealPreset
import com.monogluco.app.domain.model.PortionSize
import com.monogluco.app.domain.usecase.UnitsFormatter
import com.monogluco.app.presentation.theme.warningStatusColors

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
internal fun MealEditorSheet(
    initialMeal: MealPreset?,
    carbRatio: Int,
    onDismiss: () -> Unit,
    onSave: (String, String, MealInputMode, Double, Int, String, String, String, Boolean) -> Unit
) {
    val emojiOptions = listOf("🍝", "🥔", "🍕", "🍽️", "🥐", "🍎", "🍔", "🥪", "🍣", "🍰", "🥗", "🍨")

    val mealKey = initialMeal?.id ?: "new"
    var name by rememberSaveable(mealKey) { mutableStateOf(initialMeal?.name ?: "") }
    var emoji by rememberSaveable(mealKey) { mutableStateOf(initialMeal?.emoji ?: "🍽️") }
    var inputMode by rememberSaveable(mealKey) {
        mutableStateOf(initialMeal?.inputMode ?: MealInputMode.CARBS_GRAMS)
    }
    var unitsText by rememberSaveable(mealKey) {
        val initialUnits = initialMeal?.let { meal ->
            if (meal.inputMode == MealInputMode.DIRECT_UNITS) meal.insulinUnits
            else meal.effectiveUnits(carbRatio)
        }
        mutableStateOf(initialUnits?.takeIf { it > 0.0 }?.let { UnitsFormatter.formatCompact(it) } ?: "2")
    }
    var carbsText by rememberSaveable(mealKey) {
        mutableStateOf(initialMeal?.carbsGrams?.takeIf { it > 0 }?.toString() ?: "30")
    }
    var smallExample by rememberSaveable(mealKey) {
        mutableStateOf(initialMeal?.smallExample.orEmpty())
    }
    var mediumExample by rememberSaveable(mealKey) {
        mutableStateOf(initialMeal?.mediumExample.orEmpty())
    }
    var largeExample by rememberSaveable(mealKey) {
        mutableStateOf(initialMeal?.largeExample.orEmpty())
    }
    var isHighFat by rememberSaveable(mealKey) {
        mutableStateOf(initialMeal?.isHighFat ?: false)
    }

    val previewUnits = when (inputMode) {
        MealInputMode.DIRECT_UNITS -> unitsText.replace(',', '.').toDoubleOrNull() ?: 0.0
        MealInputMode.CARBS_GRAMS -> {
            val g = carbsText.toIntOrNull() ?: 0
            g.toDouble() / carbRatio.coerceAtLeast(1)
        }
    }

    val isAmountValid = previewUnits > 0.0
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = if (initialMeal == null) "Nueva comida frecuente" else "Editar comida",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Elegí un ícono:", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    emojiOptions.forEach { option ->
                        FilterChip(
                            selected = emoji == option,
                            onClick = { emoji = option },
                            label = { Text(option, fontSize = 18.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer
                            )
                        )
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre del plato") },
                    placeholder = { Text("Ej: Ñoquis con tuco") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Text("¿Cómo preferís cargarlo?", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    MealInputMode.entries.forEach { mode ->
                        FilterChip(
                            selected = inputMode == mode,
                            onClick = { inputMode = mode },
                            label = { Text(mode.label, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        )
                    }
                }

                if (inputMode == MealInputMode.DIRECT_UNITS) {
                    OutlinedTextField(
                        value = unitsText,
                        onValueChange = { unitsText = UnitsFormatter.sanitizeDecimalInput(it) },
                        label = { Text("Unidades de una porción mediana") },
                        suffix = { Text("U") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Next
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    OutlinedTextField(
                        value = carbsText,
                        onValueChange = { carbsText = it.filter { ch -> ch.isDigit() }.take(3) },
                        label = { Text("Gramos de carbos (porción mediana)") },
                        suffix = { Text("g") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Next
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "Con tu ratio actual (1 U cada $carbRatio g) equivale a +${UnitsFormatter.formatCompact(previewUnits)} U",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                if (!isAmountValid) {
                    Text(
                        text = "Ingresá una cantidad mayor a 0 para poder guardar.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Text(
                    text = "Ejemplos de tamaño (opcional):",
                    style = MaterialTheme.typography.labelLarge
                )
                OutlinedTextField(
                    value = smallExample,
                    onValueChange = { smallExample = it },
                    label = { Text("Qué sería Chica") },
                    placeholder = { Text(initialMeal?.exampleFor(PortionSize.SMALL) ?: PortionSize.SMALL.defaultExample) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = mediumExample,
                    onValueChange = { mediumExample = it },
                    label = { Text("Qué sería Mediana") },
                    placeholder = { Text(initialMeal?.exampleFor(PortionSize.MEDIUM) ?: PortionSize.MEDIUM.defaultExample) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = largeExample,
                    onValueChange = { largeExample = it },
                    label = { Text("Qué sería Grande") },
                    placeholder = { Text(initialMeal?.exampleFor(PortionSize.LARGE) ?: PortionSize.LARGE.defaultExample) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                val warnColors = warningStatusColors()
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isHighFat) warnColors.container else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (isHighFat) warnColors.accent.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Comida muy grasa (divide dosis)",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isHighFat) warnColors.accent else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Al elegir este plato se activa automáticamente el bolo dividido (15 min antes y 1 h 30 min después)",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isHighFat) warnColors.content else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = isHighFat,
                            onCheckedChange = { isHighFat = it }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Cancelar")
                }
                Button(
                    onClick = {
                        val parsedUnits = unitsText.replace(',', '.').toDoubleOrNull() ?: 0.0
                        val parsedCarbs = carbsText.toIntOrNull() ?: 0
                        onSave(
                            name,
                            emoji,
                            inputMode,
                            parsedUnits,
                            parsedCarbs,
                            smallExample,
                            mediumExample,
                            largeExample,
                            isHighFat
                        )
                    },
                    enabled = name.isNotBlank() && isAmountValid,
                    modifier = Modifier.weight(1.3f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Guardar")
                }
            }
        }
    }
}
