package com.monogluco.app.presentation.settings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.monogluco.app.BuildConfig
import com.monogluco.app.domain.model.InsulinParameterValidator
import com.monogluco.app.domain.usecase.UnitsFormatter
import com.monogluco.app.presentation.update.AppUpdateViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private const val MAX_BACKUP_FILE_BYTES = 5 * 1024 * 1024

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    appUpdateViewModel: AppUpdateViewModel? = null,
    modifier: Modifier = Modifier
) {
    val params by viewModel.parameters.collectAsStateWithLifecycle()
    val updateState = appUpdateViewModel?.uiState?.collectAsStateWithLifecycle()?.value
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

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
    var expandedUpdates by rememberSaveable { mutableStateOf(false) }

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

    var useTimeSlots by rememberSaveable(paramsSignature) { mutableStateOf(params.useTimeSlotParameters) }
    var morningIsfText by rememberSaveable(paramsSignature) { mutableStateOf(params.morningIsf.toString()) }
    var morningCarbText by rememberSaveable(paramsSignature) { mutableStateOf(params.morningCarbRatio.toString()) }
    var afternoonIsfText by rememberSaveable(paramsSignature) { mutableStateOf(params.afternoonIsf.toString()) }
    var afternoonCarbText by rememberSaveable(paramsSignature) { mutableStateOf(params.afternoonCarbRatio.toString()) }
    var nightIsfText by rememberSaveable(paramsSignature) { mutableStateOf(params.nightIsf.toString()) }
    var nightCarbText by rememberSaveable(paramsSignature) { mutableStateOf(params.nightCarbRatio.toString()) }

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
        onResult = { granted -> hasNotificationPermission = granted }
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
                    viewModel.notifyMessage(
                        if (written.isSuccess) "Copia de seguridad guardada con éxito"
                        else "No se pudo guardar el archivo de respaldo"
                    )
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
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            val out = ByteArrayOutputStream()
                            val buffer = ByteArray(8 * 1024)
                            var totalRead = 0
                            while (true) {
                                val read = input.read(buffer)
                                if (read == -1) break
                                totalRead += read
                                if (totalRead > MAX_BACKUP_FILE_BYTES) {
                                    throw IllegalArgumentException("El archivo supera el tamaño máximo permitido (5 MB)")
                                }
                                out.write(buffer, 0, read)
                            }
                            out.toString(Charsets.UTF_8.name())
                        } ?: error("Archivo vacío")
                    }
                }
                readResult.onSuccess { raw -> pendingImportJson = raw }
                    .onFailure { err ->
                        val msg = if (err is IllegalArgumentException && err.message != null) {
                            err.message!!
                        } else {
                            "No se pudo leer el archivo seleccionado"
                        }
                        viewModel.notifyMessage(msg)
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

            AppearanceSettingsCard(
                selectedMode = params.themeMode,
                onSelectMode = viewModel::setThemeMode
            )

            PatientNameSettingsCard(
                patientNameText = patientNameText,
                savedPatientName = params.patientName,
                fieldColors = fieldColors,
                onNameChange = { patientNameText = it },
                onSave = { viewModel.setPatientName(patientNameText) }
            )

            EditLockCard(
                isEditUnlocked = isEditUnlocked,
                onToggle = { checked ->
                    if (!checked) resetKey++
                    isEditUnlocked = checked
                }
            )

            NormalRangeSettingsCard(
                minNormalText = minNormalText,
                maxNormalText = maxNormalText,
                rangeError = rangeError,
                enabled = isEditUnlocked,
                fieldColors = fieldColors,
                onMinChange = { minNormalText = it },
                onMaxChange = { maxNormalText = it }
            )

            CoreFormulaSettingsCard(
                targetText = targetText,
                isfText = isfText,
                carbRatioText = carbRatioText,
                enabled = isEditUnlocked,
                fieldColors = fieldColors,
                onTargetChange = { targetText = it },
                onIsfChange = { isfText = it },
                onCarbRatioChange = { carbRatioText = it }
            )

            TimeSlotsSettingsCard(
                useTimeSlots = useTimeSlots,
                morningIsfText = morningIsfText,
                morningCarbText = morningCarbText,
                afternoonIsfText = afternoonIsfText,
                afternoonCarbText = afternoonCarbText,
                nightIsfText = nightIsfText,
                nightCarbText = nightCarbText,
                expanded = expandedTimeSlots,
                enabled = isEditUnlocked,
                fieldColors = fieldColors,
                onToggleExpanded = { expandedTimeSlots = !expandedTimeSlots },
                onUseTimeSlotsChange = { useTimeSlots = it },
                onMorningIsfChange = { morningIsfText = it },
                onMorningCarbChange = { morningCarbText = it },
                onAfternoonIsfChange = { afternoonIsfText = it },
                onAfternoonCarbChange = { afternoonCarbText = it },
                onNightIsfChange = { nightIsfText = it },
                onNightCarbChange = { nightCarbText = it }
            )

            RemindersSettingsCard(
                basalReminderEnabled = basalReminderEnabled,
                basalHour = basalHour,
                basalMinute = basalMinute,
                postMealReminderEnabled = postMealReminderEnabled,
                hasNotificationPermission = hasNotificationPermission,
                expanded = expandedReminders,
                enabled = isEditUnlocked,
                onToggleExpanded = { expandedReminders = !expandedReminders },
                onBasalReminderChange = { checked ->
                    if (checked) requestNotificationPermissionIfNeeded()
                    basalReminderEnabled = checked
                },
                onOpenTimePicker = { showTimePickerDialog = true },
                onPostMealReminderChange = { checked ->
                    if (checked) requestNotificationPermissionIfNeeded()
                    postMealReminderEnabled = checked
                }
            )

            PenRoundingSettingsCard(
                selectedPenStep = selectedPenStep,
                selectedRounding = selectedRounding,
                expanded = expandedPen,
                enabled = isEditUnlocked,
                onToggleExpanded = { expandedPen = !expandedPen },
                onSelectPenStep = { selectedPenStep = it },
                onSelectRounding = { selectedRounding = it }
            )

            SafetySettingsCard(
                maxDoseText = maxDoseText,
                activeInsulinEnabled = activeInsulinEnabled,
                activeHoursText = activeHoursText,
                trendAdjustmentEnabled = trendAdjustmentEnabled,
                exercisePctText = exercisePctText,
                expanded = expandedSafety,
                enabled = isEditUnlocked,
                fieldColors = fieldColors,
                onToggleExpanded = { expandedSafety = !expandedSafety },
                onMaxDoseChange = { maxDoseText = it },
                onActiveInsulinChange = { activeInsulinEnabled = it },
                onActiveHoursChange = { activeHoursText = it },
                onTrendAdjustmentChange = { trendAdjustmentEnabled = it },
                onExercisePctChange = { exercisePctText = it }
            )

            BackupSettingsCard(
                expanded = expandedBackup,
                onToggleExpanded = { expandedBackup = !expandedBackup },
                onExport = {
                    val stamp = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE)
                    exportBackupLauncher.launch("MonoGluco_Respaldo_$stamp.json")
                },
                onImport = {
                    importBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                }
            )

            if (appUpdateViewModel != null && updateState != null) {
                UpdatesSettingsCard(
                    currentVersionName = BuildConfig.VERSION_NAME,
                    updateState = updateState,
                    expanded = expandedUpdates,
                    onToggleExpanded = { expandedUpdates = !expandedUpdates },
                    onAutoCheckWifiChange = appUpdateViewModel::setAutoCheckOnWifi,
                    onCheckNow = appUpdateViewModel::checkManually,
                    onOpenAvailableUpdate = appUpdateViewModel::openUpdateDialog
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

            Text(
                text = "MonoGluco v${BuildConfig.VERSION_NAME} (compilación ${BuildConfig.VERSION_CODE})",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    if (showTimePickerDialog) {
        BasalTimePickerDialog(
            initialHour = basalHour,
            initialMinute = basalMinute,
            onConfirm = { hour, minute ->
                basalHour = hour
                basalMinute = minute
                showTimePickerDialog = false
            },
            onDismiss = { showTimePickerDialog = false }
        )
    }

    if (pendingImportJson != null) {
        ImportBackupConfirmDialog(
            onConfirm = {
                pendingImportJson?.let { viewModel.importBackupJson(it) }
                pendingImportJson = null
                isEditUnlocked = false
                resetKey++
            },
            onDismiss = { pendingImportJson = null }
        )
    }
}
