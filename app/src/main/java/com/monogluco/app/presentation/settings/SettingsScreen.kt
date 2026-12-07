package com.monogluco.app.presentation.settings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.monogluco.app.domain.model.DoseRoundingMode
import com.monogluco.app.domain.model.PenStep
import com.monogluco.app.domain.usecase.UnitsFormatter
import com.monogluco.app.presentation.theme.RoseOutline
import com.monogluco.app.presentation.theme.RosePrimary
import com.monogluco.app.presentation.theme.RosePrimaryDark
import com.monogluco.app.presentation.theme.SakuraContainer

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    modifier: Modifier = Modifier
) {
    val params by viewModel.parameters.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    var isEditUnlocked by remember { mutableStateOf(false) }

    var minNormalText by remember(params) { mutableStateOf(params.normalRangeMinMgDl.toString()) }
    var maxNormalText by remember(params) { mutableStateOf(params.normalRangeMaxMgDl.toString()) }
    var targetText by remember(params) { mutableStateOf(params.targetGlucoseMgDl.toString()) }
    var isfText by remember(params) { mutableStateOf(params.sensitivityFactorMgDlPerUnit.toString()) }
    var carbRatioText by remember(params) { mutableStateOf(params.carbRatioGramsPerUnit.toString()) }
    var maxDoseText by remember(params) { mutableStateOf(UnitsFormatter.format(params.maxSafeDoseUnits)) }
    var activeInsulinEnabled by remember(params) { mutableStateOf(params.activeInsulinEnabled) }
    var activeHoursText by remember(params) { mutableStateOf(UnitsFormatter.format(params.activeInsulinDurationHours)) }
    var exercisePctText by remember(params) { mutableStateOf(params.exerciseReductionPercent.toString()) }
    var selectedPenStep by remember(params) { mutableStateOf(params.penStepUnits) }
    var selectedRounding by remember(params) { mutableStateOf(params.roundingMode) }

    // Franjas horarias opcionales
    var useTimeSlots by remember(params) { mutableStateOf(params.useTimeSlotParameters) }
    var morningIsfText by remember(params) { mutableStateOf(params.morningIsf.toString()) }
    var morningCarbText by remember(params) { mutableStateOf(params.morningCarbRatio.toString()) }
    var afternoonIsfText by remember(params) { mutableStateOf(params.afternoonIsf.toString()) }
    var afternoonCarbText by remember(params) { mutableStateOf(params.afternoonCarbRatio.toString()) }
    var nightIsfText by remember(params) { mutableStateOf(params.nightIsf.toString()) }
    var nightCarbText by remember(params) { mutableStateOf(params.nightCarbRatio.toString()) }

    // Recordatorios locales
    var basalReminderEnabled by remember(params) { mutableStateOf(params.basalReminderEnabled) }
    var basalHour by remember(params) { mutableIntStateOf(params.basalReminderHour) }
    var postMealReminderEnabled by remember(params) { mutableStateOf(params.postMealReminderEnabled) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { /* Si lo rechaza, simplemente no se mostrarán notificaciones del sistema */ }
    )

    fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val parsedMin = minNormalText.toIntOrNull()
    val parsedMax = maxNormalText.toIntOrNull()
    val rangeError = if (parsedMin != null && parsedMax != null && parsedMax <= parsedMin) {
        "El máximo del rango normal debe ser mayor que el mínimo."
    } else {
        null
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = RosePrimary,
        unfocusedBorderColor = RoseOutline
    )

    LaunchedEffect(Unit) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Ajustes de insulina",
                style = MaterialTheme.typography.headlineSmall
            )

            // Switch candado anti-cambios accidentales
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = if (isEditUnlocked) SakuraContainer else MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isEditUnlocked) RosePrimary.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(if (isEditUnlocked) Color.White else SakuraContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isEditUnlocked) Icons.Default.LockOpen else Icons.Default.Lock,
                                contentDescription = null,
                                tint = RosePrimary
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = if (isEditUnlocked) "Edición habilitada" else "Parámetros protegidos",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (isEditUnlocked) RosePrimaryDark else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Activá este switch cuando el médico ajuste valores",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = isEditUnlocked,
                        onCheckedChange = { isEditUnlocked = it }
                    )
                }
            }

            // Rango de glucosa normal en sangre
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Rango de glucosa normal", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Debajo del mínimo dispara alerta de hipoglucemia (0 U); arriba del máximo calcula corrección.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = minNormalText,
                            onValueChange = { minNormalText = it.filter(Char::isDigit).take(3) },
                            label = { Text("Mínimo") },
                            suffix = { Text("mg/dL") },
                            enabled = isEditUnlocked,
                            singleLine = true,
                            isError = rangeError != null,
                            shape = RoundedCornerShape(14.dp),
                            colors = fieldColors,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = maxNormalText,
                            onValueChange = { maxNormalText = it.filter(Char::isDigit).take(3) },
                            label = { Text("Máximo") },
                            suffix = { Text("mg/dL") },
                            enabled = isEditUnlocked,
                            singleLine = true,
                            isError = rangeError != null,
                            shape = RoundedCornerShape(14.dp),
                            colors = fieldColors,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (rangeError != null) {
                        Text(
                            text = rangeError,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            // Parámetros principales de insulina
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Fórmula principal", style = MaterialTheme.typography.titleMedium)

                    OutlinedTextField(
                        value = targetText,
                        onValueChange = { targetText = it.filter(Char::isDigit).take(3) },
                        label = { Text("Glucemia objetivo deseada") },
                        suffix = { Text("mg/dL") },
                        enabled = isEditUnlocked,
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = isfText,
                        onValueChange = { isfText = it.filter(Char::isDigit).take(3) },
                        label = { Text("Factor de sensibilidad (cuánto baja 1 U)") },
                        suffix = { Text("mg/dL") },
                        enabled = isEditUnlocked,
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = carbRatioText,
                        onValueChange = { carbRatioText = it.filter(Char::isDigit).take(3) },
                        label = { Text("Ratio de carbohidratos (gramos por 1 U)") },
                        suffix = { Text("g/U") },
                        enabled = isEditUnlocked,
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Parámetros por franja horaria opcionales (Mañana / Tarde / Noche)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Valores según la hora del día", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Opcional: activalo si tu esquema cambia entre mañana, tarde y noche",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = useTimeSlots,
                            onCheckedChange = { if (isEditUnlocked) useTimeSlots = it },
                            enabled = isEditUnlocked
                        )
                    }

                    AnimatedVisibility(visible = useTimeSlots) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            TimeSlotRow(
                                title = "Mañana (06:00–11:59)",
                                isfValue = morningIsfText,
                                onIsfChange = { morningIsfText = it.filter(Char::isDigit).take(3) },
                                carbValue = morningCarbText,
                                onCarbChange = { morningCarbText = it.filter(Char::isDigit).take(3) },
                                enabled = isEditUnlocked,
                                fieldColors = fieldColors
                            )
                            TimeSlotRow(
                                title = "Tarde (12:00–18:59)",
                                isfValue = afternoonIsfText,
                                onIsfChange = { afternoonIsfText = it.filter(Char::isDigit).take(3) },
                                carbValue = afternoonCarbText,
                                onCarbChange = { afternoonCarbText = it.filter(Char::isDigit).take(3) },
                                enabled = isEditUnlocked,
                                fieldColors = fieldColors
                            )
                            TimeSlotRow(
                                title = "Noche (19:00–05:59)",
                                isfValue = nightIsfText,
                                onIsfChange = { nightIsfText = it.filter(Char::isDigit).take(3) },
                                carbValue = nightCarbText,
                                onCarbChange = { nightCarbText = it.filter(Char::isDigit).take(3) },
                                enabled = isEditUnlocked,
                                fieldColors = fieldColors
                            )
                        }
                    }
                }
            }

            // Recordatorios locales en el celular
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.NotificationsActive,
                            contentDescription = null,
                            tint = RosePrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Recordatorios en el celular", style = MaterialTheme.typography.titleMedium)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Insulina lenta (basal) diaria",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Te avisa a la hora elegida solo si todavía no la marcaste hoy",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = basalReminderEnabled,
                            onCheckedChange = { checked ->
                                if (isEditUnlocked) {
                                    if (checked) requestNotificationPermissionIfNeeded()
                                    basalReminderEnabled = checked
                                }
                            },
                            enabled = isEditUnlocked
                        )
                    }

                    AnimatedVisibility(visible = basalReminderEnabled) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Hora del aviso diario:",
                                    style = MaterialTheme.typography.labelLarge
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { if (isEditUnlocked) basalHour = (basalHour + 23) % 24 },
                                        enabled = isEditUnlocked
                                    ) {
                                        Icon(Icons.Default.Remove, contentDescription = "Restar 1 hora")
                                    }
                                    Text(
                                        text = "${basalHour.toString().padStart(2, '0')}:00 hs",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = RosePrimaryDark
                                    )
                                    IconButton(
                                        onClick = { if (isEditUnlocked) basalHour = (basalHour + 1) % 24 },
                                        enabled = isEditUnlocked
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = "Sumar 1 hora")
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Control a las 2 horas post-aplicación",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Cuando registrás una dosis, te recuerda medirte 2 horas después",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = postMealReminderEnabled,
                            onCheckedChange = { checked ->
                                if (isEditUnlocked) {
                                    if (checked) requestNotificationPermissionIfNeeded()
                                    postMealReminderEnabled = checked
                                }
                            },
                            enabled = isEditUnlocked
                        )
                    }
                }
            }

            // Lapicera y redondeo
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Lapicera y redondeo", style = MaterialTheme.typography.titleMedium)

                    Text("Paso de tu lapicera:", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PenStep.entries.forEach { step ->
                            FilterChip(
                                selected = selectedPenStep == step,
                                onClick = { if (isEditUnlocked) selectedPenStep = step },
                                enabled = isEditUnlocked,
                                label = { Text(step.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = SakuraContainer,
                                    selectedLabelColor = RosePrimaryDark
                                )
                            )
                        }
                    }

                    Text("Modo de redondeo:", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DoseRoundingMode.entries.forEach { mode ->
                            FilterChip(
                                selected = selectedRounding == mode,
                                onClick = { if (isEditUnlocked) selectedRounding = mode },
                                enabled = isEditUnlocked,
                                label = { Text(mode.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = SakuraContainer,
                                    selectedLabelColor = RosePrimaryDark
                                )
                            )
                        }
                    }
                }
            }

            // Límites de seguridad y actividad
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Seguridad y actividad", style = MaterialTheme.typography.titleMedium)

                    OutlinedTextField(
                        value = maxDoseText,
                        onValueChange = { maxDoseText = it },
                        label = { Text("Tope máximo de aviso por dosis") },
                        suffix = { Text("U") },
                        enabled = isEditUnlocked,
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Descontar insulina activa",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Desactivado por defecto. Si lo activás, resta el efecto remanente de dosis recientes",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = activeInsulinEnabled,
                            onCheckedChange = { if (isEditUnlocked) activeInsulinEnabled = it },
                            enabled = isEditUnlocked
                        )
                    }

                    AnimatedVisibility(visible = activeInsulinEnabled) {
                        OutlinedTextField(
                            value = activeHoursText,
                            onValueChange = { activeHoursText = it },
                            label = { Text("Duración de insulina activa") },
                            suffix = { Text("hs") },
                            enabled = isEditUnlocked,
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = fieldColors,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    OutlinedTextField(
                        value = exercisePctText,
                        onValueChange = { exercisePctText = it.filter(Char::isDigit).take(2) },
                        label = { Text("Reducción al hacer actividad física") },
                        suffix = { Text("%") },
                        enabled = isEditUnlocked,
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Button(
                onClick = {
                    viewModel.saveParameters(
                        normalRangeMin = parsedMin ?: params.normalRangeMinMgDl,
                        normalRangeMax = parsedMax ?: params.normalRangeMaxMgDl,
                        targetGlucose = targetText.toIntOrNull() ?: params.targetGlucoseMgDl,
                        sensitivityFactor = isfText.toIntOrNull() ?: params.sensitivityFactorMgDlPerUnit,
                        carbRatio = carbRatioText.toIntOrNull() ?: params.carbRatioGramsPerUnit,
                        maxSafeDose = maxDoseText.replace(',', '.').toDoubleOrNull() ?: params.maxSafeDoseUnits,
                        penStep = selectedPenStep,
                        roundingMode = selectedRounding,
                        activeInsulinEnabled = activeInsulinEnabled,
                        activeInsulinHours = activeHoursText.replace(',', '.').toDoubleOrNull()
                            ?: params.activeInsulinDurationHours,
                        exerciseReductionPercent = exercisePctText.toIntOrNull()
                            ?: params.exerciseReductionPercent,
                        useTimeSlotParameters = useTimeSlots,
                        morningIsf = morningIsfText.toIntOrNull() ?: params.morningIsf,
                        morningCarbRatio = morningCarbText.toIntOrNull() ?: params.morningCarbRatio,
                        afternoonIsf = afternoonIsfText.toIntOrNull() ?: params.afternoonIsf,
                        afternoonCarbRatio = afternoonCarbText.toIntOrNull() ?: params.afternoonCarbRatio,
                        nightIsf = nightIsfText.toIntOrNull() ?: params.nightIsf,
                        nightCarbRatio = nightCarbText.toIntOrNull() ?: params.nightCarbRatio,
                        basalReminderEnabled = basalReminderEnabled,
                        basalReminderHour = basalHour,
                        basalReminderMinute = 0,
                        postMealReminderEnabled = postMealReminderEnabled
                    )
                    isEditUnlocked = false
                },
                enabled = isEditUnlocked && rangeError == null,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(
                    text = "Guardar parámetros",
                    style = MaterialTheme.typography.titleMedium
                )
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Text(
                    text = "Aviso importante: MonoGluco es una herramienta personal de apoyo para evitar cuentas a mano. Todos los parámetros deben coincidir siempre con las indicaciones de tu médico diabetólogo.",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Normal,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(14.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun TimeSlotRow(
    title: String,
    isfValue: String,
    onIsfChange: (String) -> Unit,
    carbValue: String,
    onCarbChange: (String) -> Unit,
    enabled: Boolean,
    fieldColors: androidx.compose.material3.TextFieldColors
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(text = title, style = MaterialTheme.typography.labelLarge, color = RosePrimaryDark)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = isfValue,
                onValueChange = onIsfChange,
                label = { Text("1 U baja") },
                suffix = { Text("mg/dL") },
                enabled = enabled,
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = carbValue,
                onValueChange = onCarbChange,
                label = { Text("1 U cubre") },
                suffix = { Text("g") },
                enabled = enabled,
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
        }
    }
}
