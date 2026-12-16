package com.monogluco.app.presentation.settings

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.monogluco.app.domain.model.AppThemeMode
import com.monogluco.app.domain.model.DoseRoundingMode
import com.monogluco.app.domain.model.InsulinParameterValidator
import com.monogluco.app.domain.model.PenStep
import com.monogluco.app.domain.usecase.UnitsFormatter
import com.monogluco.app.presentation.theme.warningStatusColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    modifier: Modifier = Modifier
) {
    val params by viewModel.parameters.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val warning = warningStatusColors()

    var isEditUnlocked by rememberSaveable { mutableStateOf(false) }
    var resetKey by rememberSaveable { mutableIntStateOf(0) }
    var showTimePickerDialog by rememberSaveable { mutableStateOf(false) }
    var pendingImportJson by remember { mutableStateOf<String?>(null) }
    var patientNameText by rememberSaveable(params.patientName) { mutableStateOf(params.patientName) }
    var expandedTimeSlots by rememberSaveable { mutableStateOf(false) }
    var expandedReminders by rememberSaveable { mutableStateOf(false) }
    var expandedPen by rememberSaveable { mutableStateOf(false) }
    var expandedSafety by rememberSaveable { mutableStateOf(false) }
    var expandedBackup by rememberSaveable { mutableStateOf(false) }

    val paramsSignature = remember(params, resetKey) { "${params.hashCode()}_$resetKey" }

    var minNormalText by rememberSaveable(paramsSignature) { mutableStateOf(params.normalRangeMinMgDl.toString()) }
    var maxNormalText by rememberSaveable(paramsSignature) { mutableStateOf(params.normalRangeMaxMgDl.toString()) }
    var targetText by rememberSaveable(paramsSignature) { mutableStateOf(params.targetGlucoseMgDl.toString()) }
    var isfText by rememberSaveable(paramsSignature) { mutableStateOf(params.sensitivityFactorMgDlPerUnit.toString()) }
    var carbRatioText by rememberSaveable(paramsSignature) { mutableStateOf(params.carbRatioGramsPerUnit.toString()) }
    var maxDoseText by rememberSaveable(paramsSignature) { mutableStateOf(UnitsFormatter.format(params.maxSafeDoseUnits)) }
    var activeInsulinEnabled by rememberSaveable(paramsSignature) { mutableStateOf(params.activeInsulinEnabled) }
    var activeHoursText by rememberSaveable(paramsSignature) { mutableStateOf(UnitsFormatter.format(params.activeInsulinDurationHours)) }
    var trendAdjustmentEnabled by rememberSaveable(paramsSignature) { mutableStateOf(params.trendAdjustmentEnabled) }
    var exercisePctText by rememberSaveable(paramsSignature) { mutableStateOf(params.exerciseReductionPercent.toString()) }
    var selectedPenStep by rememberSaveable(paramsSignature) { mutableStateOf(params.penStepUnits) }
    var selectedRounding by rememberSaveable(paramsSignature) { mutableStateOf(params.roundingMode) }

    // Franjas horarias opcionales
    var useTimeSlots by rememberSaveable(paramsSignature) { mutableStateOf(params.useTimeSlotParameters) }
    var morningIsfText by rememberSaveable(paramsSignature) { mutableStateOf(params.morningIsf.toString()) }
    var morningCarbText by rememberSaveable(paramsSignature) { mutableStateOf(params.morningCarbRatio.toString()) }
    var afternoonIsfText by rememberSaveable(paramsSignature) { mutableStateOf(params.afternoonIsf.toString()) }
    var afternoonCarbText by rememberSaveable(paramsSignature) { mutableStateOf(params.afternoonCarbRatio.toString()) }
    var nightIsfText by rememberSaveable(paramsSignature) { mutableStateOf(params.nightIsf.toString()) }
    var nightCarbText by rememberSaveable(paramsSignature) { mutableStateOf(params.nightCarbRatio.toString()) }

    // Recordatorios locales
    var basalReminderEnabled by rememberSaveable(paramsSignature) { mutableStateOf(params.basalReminderEnabled) }
    var basalHour by rememberSaveable(paramsSignature) { mutableIntStateOf(params.basalReminderHour) }
    var basalMinute by rememberSaveable(paramsSignature) { mutableIntStateOf(params.basalReminderMinute) }
    var postMealReminderEnabled by rememberSaveable(paramsSignature) { mutableStateOf(params.postMealReminderEnabled) }

    fun checkNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    var hasNotificationPermission by remember { mutableStateOf(checkNotificationPermission()) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        hasNotificationPermission = checkNotificationPermission()
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            hasNotificationPermission = granted
        }
    )

    fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !checkNotificationPermission()) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
        onResult = { uri ->
            if (uri == null) return@rememberLauncherForActivityResult
            scope.launch {
                val jsonResult = viewModel.buildBackupJson()
                jsonResult.onSuccess { jsonContent ->
                    val written = runCatching {
                        withContext(Dispatchers.IO) {
                            context.contentResolver.openOutputStream(uri)?.use { out ->
                                out.write(jsonContent.toByteArray(Charsets.UTF_8))
                            } ?: error("No se pudo abrir destino")
                        }
                    }
                    if (written.isSuccess) {
                        viewModel.notifyMessage("Copia de seguridad guardada con éxito")
                    } else {
                        viewModel.notifyMessage("No se pudo guardar el archivo de respaldo")
                    }
                }.onFailure {
                    viewModel.notifyMessage("No se pudo preparar la copia de seguridad")
                }
            }
        }
    )

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri ->
            if (uri == null) return@rememberLauncherForActivityResult
            scope.launch {
                val readResult = runCatching {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                            it.readText()
                        } ?: error("Archivo vacío")
                    }
                }
                readResult.onSuccess { raw ->
                    pendingImportJson = raw
                }.onFailure {
                    viewModel.notifyMessage("No se pudo leer el archivo seleccionado")
                }
            }
        }
    )

    val parsedMin = minNormalText.toIntOrNull()
    val parsedMax = maxNormalText.toIntOrNull()
    val rangeError = if (parsedMin != null && parsedMax != null && parsedMax < parsedMin + InsulinParameterValidator.MIN_RANGE_GAP) {
        "El máximo del rango normal debe superar al mínimo por al menos 10 mg/dL."
    } else {
        null
    }

    val targetVal = targetText.toIntOrNull()
    val isfVal = isfText.toIntOrNull()
    val carbVal = carbRatioText.toIntOrNull()
    val maxDoseVal = maxDoseText.replace(',', '.').toDoubleOrNull()
    val exerciseVal = exercisePctText.toIntOrNull()
    val activeHoursVal = activeHoursText.replace(',', '.').toDoubleOrNull()
    val slotValuesInvalid = useTimeSlots && listOf(
        morningIsfText to 5..200, nightIsfText to 5..200, afternoonIsfText to 5..200,
        morningCarbText to 1..60, afternoonCarbText to 1..60, nightCarbText to 1..60
    ).any { (text, range) -> text.toIntOrNull()?.let { it in range } != true }

    val coreError = InsulinParameterValidator.validateCore(
        minNormal = parsedMin,
        maxNormal = parsedMax,
        target = targetVal,
        isf = isfVal,
        carbRatio = carbVal
    )

    val validationError: String? = when {
        coreError != null -> coreError
        maxDoseVal == null || maxDoseVal !in 1.0..40.0 -> "El tope máximo por dosis debe estar entre 1 y 40 U."
        exerciseVal == null || exerciseVal !in 0..60 -> "La reducción por actividad debe estar entre 0 y 60 %."
        activeInsulinEnabled && (activeHoursVal == null || activeHoursVal !in 2.0..6.0) ->
            "La duración de insulina activa debe estar entre 2 y 6 horas."
        slotValuesInvalid -> "Revisá los valores por horario (1 U baja: 5–200, 1 U cubre: 1–60)."
        else -> null
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = MaterialTheme.colorScheme.outline
    )

    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            viewModel.messages.collect { message ->
                snackbarHostState.showSnackbar(message)
            }
        }
    }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            AnimatedVisibility(
                visible = isEditUnlocked,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut()
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 6.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (validationError != null) {
                            Text(
                                text = validationError,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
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
                                    trendAdjustmentEnabled = trendAdjustmentEnabled,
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
                                    basalReminderMinute = basalMinute,
                                    postMealReminderEnabled = postMealReminderEnabled
                                )
                                isEditUnlocked = false
                            },
                            enabled = validationError == null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Text(
                                text = "Guardar parámetros",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }
                }
            }
        }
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

            // Apariencia (Claro / Oscuro / Automático) — siempre accesible sin candado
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
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.DarkMode,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Apariencia", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        text = "Elegí modo claro, oscuro o automático según el celular.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = params.themeMode == mode,
                                onClick = { viewModel.setThemeMode(mode) },
                                label = { Text(mode.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                        }
                    }
                }
            }

            // Nombre opcional para encabezado de reportes PDF — accesible sin candado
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
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Nombre en el reporte PDF", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        text = "Opcional: aparece en el encabezado cuando exportás el PDF para el diabetólogo.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = patientNameText,
                            onValueChange = { patientNameText = it.take(60) },
                            placeholder = { Text("Ej: Sofía Gómez") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = fieldColors,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(
                                onDone = { viewModel.setPatientName(patientNameText) }
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        FilledTonalButton(
                            onClick = { viewModel.setPatientName(patientNameText) },
                            enabled = patientNameText.trim() != params.patientName,
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("Guardar")
                        }
                    }
                }
            }

            // Switch candado anti-cambios accidentales
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = if (isEditUnlocked) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isEditUnlocked) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant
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
                                .background(if (isEditUnlocked) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isEditUnlocked) Icons.Default.LockOpen else Icons.Default.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = if (isEditUnlocked) "Edición habilitada" else "Parámetros protegidos",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (isEditUnlocked) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Activá este switch cuando el médico ajuste valores",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isEditUnlocked) {
                                    MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                    Switch(
                        checked = isEditUnlocked,
                        onCheckedChange = { checked ->
                            if (!checked) resetKey++
                            isEditUnlocked = checked
                        }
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
            val timeSlotsSummary = if (useTimeSlots) {
                "Activo · Mañana/Tarde/Noche diferenciados"
            } else {
                "Desactivado · Mismo esquema todo el día"
            }
            CollapsibleSettingsCard(
                title = "Valores según la hora del día",
                summary = timeSlotsSummary,
                expanded = expandedTimeSlots,
                onToggle = { expandedTimeSlots = !expandedTimeSlots }
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Usar esquema por franja horaria",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Activá esto si tu esquema cambia entre mañana, tarde y noche",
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
            val remindersSummary = buildList {
                if (basalReminderEnabled) {
                    add("Basal ${basalHour.toString().padStart(2, '0')}:${basalMinute.toString().padStart(2, '0')} hs")
                }
                if (postMealReminderEnabled) add("Control 2 hs")
            }.joinToString(" · ").ifEmpty { "Sin avisos activos" }
            CollapsibleSettingsCard(
                title = "Recordatorios en el celular",
                summary = remindersSummary,
                expanded = expandedReminders,
                onToggle = { expandedReminders = !expandedReminders },
                leadingIcon = Icons.Default.NotificationsActive
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if ((basalReminderEnabled || postMealReminderEnabled) && !hasNotificationPermission) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = warning.container,
                            border = BorderStroke(1.dp, warning.accent.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Warning,
                                        contentDescription = null,
                                        tint = warning.accent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Notificaciones bloqueadas en Android",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = warning.accent
                                    )
                                }
                                Text(
                                    text = "Activá el permiso de notificaciones para que los avisos puedan sonar.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = warning.content
                                )
                                TextButton(
                                    onClick = {
                                        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                        }
                                        runCatching { context.startActivity(intent) }
                                    }
                                ) {
                                    Text("Abrir ajustes de notificaciones", color = warning.accent)
                                }
                            }
                        }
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
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Hora del aviso diario:",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                    Text(
                                        text = "${basalHour.toString().padStart(2, '0')}:${basalMinute.toString().padStart(2, '0')} hs",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                OutlinedButton(
                                    onClick = { if (isEditUnlocked) showTimePickerDialog = true },
                                    enabled = isEditUnlocked,
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Schedule,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Cambiar hora")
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
            CollapsibleSettingsCard(
                title = "Lapicera y redondeo",
                summary = "${selectedPenStep.label} · ${selectedRounding.label}",
                expanded = expandedPen,
                onToggle = { expandedPen = !expandedPen }
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Paso de tu lapicera:", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        PenStep.entries.forEach { step ->
                            FilterChip(
                                selected = selectedPenStep == step,
                                onClick = { if (isEditUnlocked) selectedPenStep = step },
                                enabled = isEditUnlocked,
                                label = { Text(step.label, maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                        }
                    }

                    Text("Modo de redondeo:", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        DoseRoundingMode.entries.forEach { mode ->
                            FilterChip(
                                selected = selectedRounding == mode,
                                onClick = { if (isEditUnlocked) selectedRounding = mode },
                                enabled = isEditUnlocked,
                                label = { Text(mode.label, maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                        }
                    }
                }
            }

            // Límites de seguridad, IOB, flechas y actividad
            val safetySummary = buildString {
                append("Tope ${maxDoseText.ifBlank { "15" }} U")
                append(if (activeInsulinEnabled) " · IOB activa" else " · Sin IOB")
                append(if (trendAdjustmentEnabled) " · Flecha ajusta" else " · Flecha consejo")
            }
            CollapsibleSettingsCard(
                title = "Seguridad, flechas y actividad",
                summary = safetySummary,
                expanded = expandedSafety,
                onToggle = { expandedSafety = !expandedSafety }
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = maxDoseText,
                        onValueChange = { maxDoseText = UnitsFormatter.sanitizeDecimalInput(it) },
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
                            onValueChange = { activeHoursText = UnitsFormatter.sanitizeDecimalInput(it) },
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

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Ajustar dosis por flecha del sensor",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Desactivado por defecto (solo consejos). Si tu diabetólogo lo aprueba, suma o resta unidades de forma conservadora según la flecha y tu sensibilidad (sin apilar si hay insulina activa).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = trendAdjustmentEnabled,
                            onCheckedChange = { if (isEditUnlocked) trendAdjustmentEnabled = it },
                            enabled = isEditUnlocked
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

            // Copia de seguridad local (.json)
            CollapsibleSettingsCard(
                title = "Copia de seguridad local",
                summary = "Exportar o restaurar archivo .json",
                expanded = expandedBackup,
                onToggle = { expandedBackup = !expandedBackup }
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Guardá o restaurá un archivo .json con tus ajustes, comidas frecuentes e historial completo por si cambiás de celular.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val stamp = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE)
                                exportBackupLauncher.launch("MonoGluco_Respaldo_$stamp.json")
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Exportar")
                        }
                        OutlinedButton(
                            onClick = {
                                importBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Importar")
                        }
                    }
                }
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

    if (showTimePickerDialog) {
        val pickerState = rememberTimePickerState(
            initialHour = basalHour,
            initialMinute = basalMinute,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showTimePickerDialog = false },
            title = { Text("Elegir hora del aviso") },
            text = { TimePicker(state = pickerState) },
            confirmButton = {
                TextButton(
                    onClick = {
                        basalHour = pickerState.hour
                        basalMinute = pickerState.minute
                        showTimePickerDialog = false
                    }
                ) {
                    Text("Aceptar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePickerDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    pendingImportJson?.let { rawJson ->
        AlertDialog(
            onDismissRequest = { pendingImportJson = null },
            title = { Text("¿Restaurar copia de seguridad?") },
            text = {
                Text("Se reemplazarán tus parámetros, comidas frecuentes e historial actual por los datos del archivo elegido.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.importBackupJson(rawJson)
                        pendingImportJson = null
                        isEditUnlocked = false
                        resetKey++
                    }
                ) {
                    Text("Restaurar")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingImportJson = null }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun CollapsibleSettingsCard(
    title: String,
    summary: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Surface(
                onClick = onToggle,
                color = MaterialTheme.colorScheme.surface
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (leadingIcon != null) {
                            Icon(
                                imageVector = leadingIcon,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = title, style = MaterialTheme.typography.titleMedium)
                            if (!expanded) {
                                Text(
                                    text = summary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (expanded) "Contraer" else "Expandir",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
                ) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                    content()
                }
            }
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
        Text(text = title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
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
