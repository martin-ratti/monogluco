package com.monogluco.app.presentation.meals

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.monogluco.app.domain.model.MealInputMode
import com.monogluco.app.domain.model.MealPreset
import com.monogluco.app.domain.model.PortionSize
import com.monogluco.app.domain.usecase.UnitsFormatter
import com.monogluco.app.presentation.theme.warningStatusColors

@Composable
fun MealsScreen(
    viewModel: MealsViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var editingMeal by remember { mutableStateOf<MealPreset?>(null) }
    var pendingDeleteMeal by remember { mutableStateOf<MealPreset?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Mis comidas frecuentes",
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { showCreateDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Agregar", maxLines = 1)
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Configurá tus platos de siempre y sus referencias de porción Chica, Mediana y Grande para elegir en 1 toque.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
            }

            if (state.meals.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("🍽️", fontSize = 36.sp)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Todavía no tenés comidas guardadas",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Podés agregar las tuyas o volver a cargar las sugeridas.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = viewModel::restoreDefaults,
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("Restaurar comidas sugeridas")
                            }
                        }
                    }
                }
            }

            items(state.meals, key = { it.id }) { meal ->
                val effective = meal.effectiveUnits(state.parameters.carbRatioGramsPerUnit)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = meal.emoji, fontSize = 24.sp)
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = meal.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (meal.isHighFat) {
                                        val warnColors = warningStatusColors()
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = warnColors.container
                                        ) {
                                            Text(
                                                text = "Grasa",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = warnColors.accent,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                                val detail = when (meal.inputMode) {
                                    MealInputMode.DIRECT_UNITS ->
                                        "Mediana: +${UnitsFormatter.formatCompact(effective)} U (fijo)"
                                    MealInputMode.CARBS_GRAMS ->
                                        "${meal.carbsGrams} g carbos ≈ +${UnitsFormatter.formatCompact(effective)} U (1:${state.parameters.carbRatioGramsPerUnit})"
                                }
                                Text(
                                    text = detail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            IconButton(onClick = { editingMeal = meal }) {
                                Icon(
                                    Icons.Default.Edit,
                                    contentDescription = "Editar comida",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(onClick = { pendingDeleteMeal = meal }) {
                                Icon(
                                    Icons.Default.DeleteOutline,
                                    contentDescription = "Eliminar comida",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                PortionExampleLine("Chica", meal.exampleFor(PortionSize.SMALL))
                                PortionExampleLine("Mediana", meal.exampleFor(PortionSize.MEDIUM))
                                PortionExampleLine("Grande", meal.exampleFor(PortionSize.LARGE))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog || editingMeal != null) {
        MealEditorSheet(
            initialMeal = editingMeal,
            carbRatio = state.parameters.carbRatioGramsPerUnit,
            onDismiss = {
                showCreateDialog = false
                editingMeal = null
            },
            onSave = { name, emoji, mode, units, carbs, smallEx, medEx, largeEx, isHighFat ->
                viewModel.saveMeal(
                    existingId = editingMeal?.id,
                    name = name,
                    emoji = emoji,
                    inputMode = mode,
                    insulinUnits = units,
                    carbsGrams = carbs,
                    smallExample = smallEx,
                    mediumExample = medEx,
                    largeExample = largeEx,
                    isHighFat = isHighFat
                )
                showCreateDialog = false
                editingMeal = null
            }
        )
    }

    pendingDeleteMeal?.let { mealToDelete ->
        AlertDialog(
            onDismissRequest = { pendingDeleteMeal = null },
            title = { Text("¿Eliminar comida?") },
            text = {
                Text("Se quitará \"${mealToDelete.emoji} ${mealToDelete.name}\" de tu lista de comidas frecuentes.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteMeal(mealToDelete.id)
                        pendingDeleteMeal = null
                    }
                ) {
                    Text("Eliminar", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteMeal = null }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun PortionExampleLine(label: String, example: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
            )
        }
        Text(
            text = example,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun MealEditorSheet(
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
