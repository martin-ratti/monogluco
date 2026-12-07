package com.monogluco.app.presentation.meals

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.monogluco.app.domain.model.MealInputMode
import com.monogluco.app.domain.model.MealPreset
import com.monogluco.app.domain.usecase.UnitsFormatter

@Composable
fun MealsScreen(
    viewModel: MealsViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var editingMeal by remember { mutableStateOf<MealPreset?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showCreateDialog = true },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Agregar comida") }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Text(
                    text = "Mis comidas frecuentes",
                    style = MaterialTheme.typography.headlineSmall
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Configurá tus platos habituales con sus unidades o gramos de carbohidratos para sumarlos en 1 toque.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
            }

            items(state.meals, key = { it.id }) { meal ->
                val effective = meal.effectiveUnits(state.parameters.carbRatioGramsPerUnit)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = meal.emoji, fontSize = 30.sp)
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = meal.name,
                                style = MaterialTheme.typography.titleMedium
                            )
                            val detail = when (meal.inputMode) {
                                MealInputMode.DIRECT_UNITS ->
                                    "Porción normal: +${UnitsFormatter.format(effective)} U (fijo)"
                                MealInputMode.CARBS_GRAMS ->
                                    "${meal.carbsGrams} g de carbos ≈ +${UnitsFormatter.format(effective)} U (ratio 1:${state.parameters.carbRatioGramsPerUnit})"
                            }
                            Text(
                                text = detail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { editingMeal = meal }) {
                            Icon(Icons.Default.Edit, contentDescription = "Editar comida")
                        }
                        IconButton(onClick = { viewModel.deleteMeal(meal.id) }) {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = "Eliminar comida",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog || editingMeal != null) {
        MealEditorDialog(
            initialMeal = editingMeal,
            carbRatio = state.parameters.carbRatioGramsPerUnit,
            onDismiss = {
                showCreateDialog = false
                editingMeal = null
            },
            onSave = { name, emoji, mode, units, carbs ->
                viewModel.saveMeal(
                    existingId = editingMeal?.id,
                    name = name,
                    emoji = emoji,
                    inputMode = mode,
                    insulinUnits = units,
                    carbsGrams = carbs
                )
                showCreateDialog = false
                editingMeal = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MealEditorDialog(
    initialMeal: MealPreset?,
    carbRatio: Int,
    onDismiss: () -> Unit,
    onSave: (String, String, MealInputMode, Double, Int) -> Unit
) {
    val emojiOptions = listOf("🍝", "🥔", "🍕", "🍽️", "🥐", "🍎", "🍔", "🥪", "🍣", "🍰", "🥗", "🍨")

    var name by remember(initialMeal) { mutableStateOf(initialMeal?.name ?: "") }
    var emoji by remember(initialMeal) { mutableStateOf(initialMeal?.emoji ?: "🍽️") }
    var inputMode by remember(initialMeal) {
        mutableStateOf(initialMeal?.inputMode ?: MealInputMode.DIRECT_UNITS)
    }
    var unitsText by remember(initialMeal) {
        mutableStateOf(initialMeal?.let { UnitsFormatter.format(it.insulinUnits) } ?: "2")
    }
    var carbsText by remember(initialMeal) {
        mutableStateOf(initialMeal?.carbsGrams?.takeIf { it > 0 }?.toString() ?: "30")
    }

    val previewUnits = when (inputMode) {
        MealInputMode.DIRECT_UNITS -> unitsText.replace(',', '.').toDoubleOrNull() ?: 0.0
        MealInputMode.CARBS_GRAMS -> {
            val g = carbsText.toIntOrNull() ?: 0
            g.toDouble() / carbRatio.coerceAtLeast(1)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (initialMeal == null) "Nueva comida frecuente" else "Editar comida")
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Elegí un ícono:", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    emojiOptions.forEach { option ->
                        FilterChip(
                            selected = emoji == option,
                            onClick = { emoji = option },
                            label = { Text(option, fontSize = 18.sp) }
                        )
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre del plato") },
                    placeholder = { Text("Ej: Ñoquis con tuco") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("¿Cómo preferís cargarlo?", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MealInputMode.entries.forEach { mode ->
                        FilterChip(
                            selected = inputMode == mode,
                            onClick = { inputMode = mode },
                            label = { Text(mode.label) }
                        )
                    }
                }

                if (inputMode == MealInputMode.DIRECT_UNITS) {
                    OutlinedTextField(
                        value = unitsText,
                        onValueChange = { unitsText = it },
                        label = { Text("Unidades que suma una porción normal") },
                        suffix = { Text("U") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    OutlinedTextField(
                        value = carbsText,
                        onValueChange = { carbsText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Gramos de carbohidratos") },
                        suffix = { Text("g") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "Con tu ratio actual (1 U cada $carbRatio g) equivale a +${UnitsFormatter.format(previewUnits)} U",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val parsedUnits = unitsText.replace(',', '.').toDoubleOrNull() ?: 0.0
                    val parsedCarbs = carbsText.toIntOrNull() ?: 0
                    onSave(name, emoji, inputMode, parsedUnits, parsedCarbs)
                },
                enabled = name.isNotBlank()
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}
