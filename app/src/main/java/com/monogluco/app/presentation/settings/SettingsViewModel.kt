package com.monogluco.app.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.monogluco.app.data.local.MonoGlucoBackupManager
import com.monogluco.app.domain.model.AppThemeMode
import com.monogluco.app.domain.model.DoseRoundingMode
import com.monogluco.app.domain.model.InsulinParameterValidator
import com.monogluco.app.domain.model.InsulinParameters
import com.monogluco.app.domain.model.PenStep
import com.monogluco.app.domain.repository.ReminderScheduler
import com.monogluco.app.domain.repository.SettingsRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val reminderScheduler: ReminderScheduler,
    private val backupManager: MonoGlucoBackupManager? = null
) : ViewModel() {

    private val sharedParameters = settingsRepository.observeParameters()
        .shareIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            replay = 1
        )

    val loadedParameters: StateFlow<InsulinParameters?> = sharedParameters
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null
        )

    val parameters: StateFlow<InsulinParameters> = sharedParameters
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = InsulinParameters()
        )

    private val _messages = MutableSharedFlow<String>()
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch {
            val current = loadedParameters.value ?: settingsRepository.observeParameters().first()
            if (current.themeMode == mode) return@launch
            settingsRepository.updateParameters(current.copy(themeMode = mode))
        }
    }

    fun setPatientName(name: String) {
        viewModelScope.launch {
            val current = loadedParameters.value ?: settingsRepository.observeParameters().first()
            val cleaned = name.trim().take(60)
            if (current.patientName == cleaned) return@launch
            settingsRepository.updateParameters(current.copy(patientName = cleaned))
            _messages.emit(
                if (cleaned.isNotEmpty()) "Nombre guardado para los reportes PDF"
                else "Nombre eliminado del reporte PDF"
            )
        }
    }

    fun completeOnboarding(
        normalRangeMin: Int,
        normalRangeMax: Int,
        targetGlucose: Int,
        sensitivityFactor: Int,
        carbRatio: Int,
        penStep: PenStep,
        patientName: String = ""
    ) {
        val current = loadedParameters.value ?: parameters.value
        val safeMin = normalRangeMin.coerceIn(
            InsulinParameterValidator.MIN_NORMAL_LOW,
            InsulinParameterValidator.MIN_NORMAL_HIGH
        )
        val safeMax = normalRangeMax.coerceIn(
            maxOf(safeMin + InsulinParameterValidator.MIN_RANGE_GAP, InsulinParameterValidator.MAX_NORMAL_LOW),
            InsulinParameterValidator.MAX_NORMAL_HIGH
        )
        val safeTarget = InsulinParameterValidator.sanitizeTarget(targetGlucose, safeMin, safeMax)
        val safeIsf = sensitivityFactor.coerceIn(
            InsulinParameterValidator.MIN_ISF,
            InsulinParameterValidator.MAX_ISF
        )
        val safeCarb = carbRatio.coerceIn(
            InsulinParameterValidator.MIN_CARB_RATIO,
            InsulinParameterValidator.MAX_CARB_RATIO
        )
        val cleanedName = patientName.trim().take(60)
        val sanitized = current.copy(
            normalRangeMinMgDl = safeMin,
            normalRangeMaxMgDl = safeMax,
            targetGlucoseMgDl = safeTarget,
            sensitivityFactorMgDlPerUnit = safeIsf,
            carbRatioGramsPerUnit = safeCarb,
            morningIsf = safeIsf,
            morningCarbRatio = safeCarb,
            afternoonIsf = safeIsf,
            afternoonCarbRatio = safeCarb,
            nightIsf = safeIsf,
            nightCarbRatio = safeCarb,
            penStepUnits = penStep,
            patientName = cleanedName.ifEmpty { current.patientName },
            hasCompletedOnboarding = true
        )
        viewModelScope.launch {
            settingsRepository.updateParameters(sanitized)
        }
    }

    fun saveParameters(
        normalRangeMin: Int,
        normalRangeMax: Int,
        targetGlucose: Int,
        sensitivityFactor: Int,
        carbRatio: Int,
        maxSafeDose: Double,
        penStep: PenStep,
        roundingMode: DoseRoundingMode,
        activeInsulinEnabled: Boolean = parameters.value.activeInsulinEnabled,
        activeInsulinHours: Double,
        trendAdjustmentEnabled: Boolean = parameters.value.trendAdjustmentEnabled,
        exerciseReductionPercent: Int,
        useTimeSlotParameters: Boolean = parameters.value.useTimeSlotParameters,
        morningIsf: Int = parameters.value.morningIsf,
        morningCarbRatio: Int = parameters.value.morningCarbRatio,
        afternoonIsf: Int = parameters.value.afternoonIsf,
        afternoonCarbRatio: Int = parameters.value.afternoonCarbRatio,
        nightIsf: Int = parameters.value.nightIsf,
        nightCarbRatio: Int = parameters.value.nightCarbRatio,
        basalReminderEnabled: Boolean = parameters.value.basalReminderEnabled,
        basalReminderHour: Int = parameters.value.basalReminderHour,
        basalReminderMinute: Int = parameters.value.basalReminderMinute,
        postMealReminderEnabled: Boolean = parameters.value.postMealReminderEnabled
    ) {
        val current = parameters.value
        val safeMin = normalRangeMin.coerceIn(
            InsulinParameterValidator.MIN_NORMAL_LOW,
            InsulinParameterValidator.MIN_NORMAL_HIGH
        )
        val safeMax = normalRangeMax.coerceIn(
            maxOf(safeMin + InsulinParameterValidator.MIN_RANGE_GAP, InsulinParameterValidator.MAX_NORMAL_LOW),
            InsulinParameterValidator.MAX_NORMAL_HIGH
        )
        val safeTarget = InsulinParameterValidator.sanitizeTarget(targetGlucose, safeMin, safeMax)
        val safeHour = basalReminderHour.coerceIn(0, 23)
        val safeMinute = basalReminderMinute.coerceIn(0, 59)

        val sanitized = current.copy(
            normalRangeMinMgDl = safeMin,
            normalRangeMaxMgDl = safeMax,
            targetGlucoseMgDl = safeTarget,
            sensitivityFactorMgDlPerUnit = sensitivityFactor.coerceIn(5, 200),
            carbRatioGramsPerUnit = carbRatio.coerceIn(1, 60),
            maxSafeDoseUnits = maxSafeDose.coerceIn(1.0, 40.0),
            penStepUnits = penStep,
            roundingMode = roundingMode,
            activeInsulinEnabled = activeInsulinEnabled,
            activeInsulinDurationHours = activeInsulinHours.coerceIn(2.0, 6.0),
            trendAdjustmentEnabled = trendAdjustmentEnabled,
            exerciseReductionPercent = exerciseReductionPercent.coerceIn(0, 60),
            useTimeSlotParameters = useTimeSlotParameters,
            morningIsf = morningIsf.coerceIn(5, 200),
            morningCarbRatio = morningCarbRatio.coerceIn(1, 60),
            afternoonIsf = afternoonIsf.coerceIn(5, 200),
            afternoonCarbRatio = afternoonCarbRatio.coerceIn(1, 60),
            nightIsf = nightIsf.coerceIn(5, 200),
            nightCarbRatio = nightCarbRatio.coerceIn(1, 60),
            basalReminderEnabled = basalReminderEnabled,
            basalReminderHour = safeHour,
            basalReminderMinute = safeMinute,
            postMealReminderEnabled = postMealReminderEnabled,
            hasCompletedOnboarding = true
        )
        viewModelScope.launch {
            settingsRepository.updateParameters(sanitized)
            reminderScheduler.syncBasalDailyReminder(
                enabled = sanitized.basalReminderEnabled,
                hour = sanitized.basalReminderHour,
                minute = sanitized.basalReminderMinute
            )
            if (!sanitized.postMealReminderEnabled) {
                reminderScheduler.cancelPostDoseReminder()
            }
            _messages.emit("Parámetros y recordatorios guardados")
        }
    }

    suspend fun buildBackupJson(): Result<String> {
        val manager = backupManager ?: return Result.failure(IllegalStateException("Backup no disponible"))
        return try {
            Result.success(manager.exportBackupJson())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun notifyMessage(message: String) {
        viewModelScope.launch {
            _messages.emit(message)
        }
    }

    fun importBackupJson(rawJson: String) {
        val manager = backupManager ?: return
        viewModelScope.launch {
            manager.importBackupJson(rawJson)
                .onSuccess { count ->
                    _messages.emit("Respaldo restaurado ($count controles, comidas y ajustes)")
                }
                .onFailure {
                    _messages.emit("El archivo de respaldo no es válido o está dañado")
                }
        }
    }
}
