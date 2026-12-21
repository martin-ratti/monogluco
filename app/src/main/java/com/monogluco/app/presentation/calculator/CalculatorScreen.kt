package com.monogluco.app.presentation.calculator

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
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.core.content.ContextCompat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.monogluco.app.domain.model.BolusCalculationResult
import com.monogluco.app.domain.model.PendingSplitDose
import com.monogluco.app.presentation.components.MonkeyAvatarCard
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun CalculatorScreen(
    viewModel: CalculatorViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val focusManager = LocalFocusManager.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptic = LocalHapticFeedback.current
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    var showFoodCatalogDialog by rememberSaveable { mutableStateOf(false) }
    var viewportHeightPx by remember { mutableIntStateOf(0) }
    var resultCardTopPx by remember { mutableFloatStateOf(0f) }
    val hasDraftData = state.glucoseInput.isNotEmpty() ||
        state.selectedTrend != null ||
        state.selectedMeals.isNotEmpty() ||
        state.totalExtraUnits > 0.0 ||
        state.isExercisePlanned ||
        state.isHighFatMeal

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { /* Se registra igualmente el temporizador local en pantalla */ }
    )

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.onTimeTick()
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            viewModel.onTimeTick()
        }
    }

    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            viewModel.effects.collect { effect ->
                when (effect) {
                    is CalculatorEffect.ShowMessage -> snackbarHostState.showSnackbar(effect.message)
                    is CalculatorEffect.ShowUndoableSave -> {
                        val result = snackbarHostState.showSnackbar(
                            message = effect.message,
                            actionLabel = "Deshacer",
                            duration = SnackbarDuration.Short
                        )
                        if (result == SnackbarResult.ActionPerformed) {
                            viewModel.onUndoLastDose(effect.recordId)
                        }
                    }
                }
            }
        }
    }

    val isHypoActive = state.calculation is BolusCalculationResult.HypoglycemiaAlert
    val suggestedResult = state.calculation as? BolusCalculationResult.SuggestedDose
    val showFloatingDoseBar = suggestedResult != null &&
        viewportHeightPx > 0 &&
        resultCardTopPx > (scrollState.value + viewportHeightPx * 0.72f)

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .onSizeChanged { viewportHeightPx = it.height }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Check diario compacto de insulina lenta (basal)
                BasalDailyCard(
                    isAppliedToday = state.isBasalAppliedToday,
                    appliedTimeLabel = state.lastBasalTimeLabel,
                    onToggle = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        viewModel.onToggleBasalToday()
                    }
                )

                // Cuenta regresiva en vivo de 15 minutos tras registrar una hipoglucemia
                state.hypoTimerEndEpochMillis?.let { endMillis ->
                    HypoCountdownBanner(
                        endEpochMillis = endMillis,
                        onCancel = viewModel::onCancelHypoTimer,
                        onExpired = viewModel::onHypoTimerExpired
                    )
                }

                // Cuenta regresiva en vivo de 1 h 30 min para 2.ª mitad de comida muy grasa
                state.pendingSplitDose?.let { pending ->
                    SplitDoseCountdownBanner(
                        pending = pending,
                        normalRangeMinMgDl = state.parameters.normalRangeMinMgDl,
                        onCompleteWithGlucose = { glucoseText ->
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            viewModel.onCompleteSplitSecondDose(glucoseText)
                        },
                        onCompleteWithoutGlucose = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            viewModel.onCompleteSplitSecondDose(null)
                        },
                        onDismiss = viewModel::onDismissPendingSplitDose
                    )
                }

                // Banner de insulina activa (solo si está activada en Ajustes)
                AnimatedVisibility(visible = state.parameters.activeInsulinEnabled && state.activeInsulinUnits > 0.05) {
                    ActiveInsulinBanner(
                        activeInsulinUnits = state.activeInsulinUnits,
                        windowHours = state.parameters.activeInsulinDurationHours
                    )
                }

                // Hero del monito interactivo (ilustración 3D expresiva)
                MonkeyAvatarCard(
                    mood = state.calculation.mood,
                    message = state.calculation.monkeyMessage,
                    isVoiceMuted = state.parameters.isVoiceMuted,
                    onToggleMute = viewModel::onToggleVoiceMute
                )

                // Selector de franja horaria (solo visible si lo activó en Ajustes)
                AnimatedVisibility(visible = state.parameters.useTimeSlotParameters) {
                    TimeSlotSelectorCard(
                        activeSlot = state.activeTimeSlot,
                        isOverridden = state.isTimeSlotOverridden,
                        isf = state.parameters.sensitivityFactorMgDlPerUnit,
                        carbRatio = state.parameters.carbRatioGramsPerUnit,
                        onSelectSlot = viewModel::onSelectTimeSlot,
                        onResetAuto = viewModel::onClearTimeSlotOverride
                    )
                }

                // PASO 1: Glucemia actual + flecha de tendencia del sensor
                GlucoseInputStepCard(
                    glucoseInput = state.glucoseInput,
                    selectedTrend = state.selectedTrend,
                    trendAdjustmentEnabled = state.parameters.trendAdjustmentEnabled,
                    normalMin = state.parameters.normalRangeMinMgDl,
                    normalMax = state.parameters.normalRangeMaxMgDl,
                    target = state.parameters.targetGlucoseMgDl,
                    isf = state.parameters.sensitivityFactorMgDlPerUnit,
                    carbRatio = state.parameters.carbRatioGramsPerUnit,
                    onGlucoseChanged = viewModel::onGlucoseChanged,
                    onClear = viewModel::onClearGlucose,
                    onSelectTrend = viewModel::onSelectTrend,
                    hasDraftData = hasDraftData,
                    onResetAll = {
                        viewModel.onResetDraft()
                        focusManager.clearFocus()
                    },
                    onDone = { focusManager.clearFocus() }
                )

                // Ante hipoglucemia, mostramos el rescate de 15 min inmediatamente debajo del Paso 1
                if (isHypoActive) {
                    ResultSummaryCard(
                        result = state.calculation,
                        normalRangeMinMgDl = state.parameters.normalRangeMinMgDl,
                        penStepUnits = state.parameters.penStepUnits.stepUnits,
                        penStepLabel = state.parameters.penStepUnits.label,
                        maxSafeDoseUnits = state.parameters.maxSafeDoseUnits,
                        onRegisterDose = { customUnits, note ->
                            focusManager.clearFocus()
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            viewModel.onRegisterDose(customUnits, note)
                        },
                        onRegisterSplitFirstDose = {
                            focusManager.clearFocus()
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.POST_NOTIFICATIONS
                                ) == PackageManager.PERMISSION_GRANTED
                                if (!granted) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            }
                            viewModel.onRegisterSplitFirstDose()
                        },
                        onRegisterHypoglycemia = { startTimer ->
                            focusManager.clearFocus()
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            if (startTimer && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.POST_NOTIFICATIONS
                                ) == PackageManager.PERMISSION_GRANTED
                                if (!granted) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            }
                            viewModel.onRegisterHypoglycemia(startFifteenMinTimer = startTimer)
                        }
                    )
                }

                // PASO 2: Comidas frecuentes en grilla + Porciones con ejemplos + Extras y buscador offline
                MealsStepCard(
                    availableMeals = state.availableMeals,
                    selectedMeals = state.selectedMeals,
                    carbRatio = state.parameters.carbRatioGramsPerUnit,
                    penStepUnits = state.parameters.penStepUnits.stepUnits,
                    selectedQuickExtra = state.selectedQuickExtra,
                    selectedCatalogFoods = state.selectedCatalogFoods,
                    manualExtraUnits = state.manualExtraUnits,
                    totalExtraUnits = state.totalExtraUnits,
                    isExtraExpanded = state.isExtraSectionExpanded,
                    onToggleMeal = { meal ->
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        viewModel.onToggleMeal(meal)
                    },
                    onPortionChanged = { mealId, portion ->
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        viewModel.onMealPortionChanged(mealId, portion)
                    },
                    onToggleExtraSection = viewModel::onToggleExtraSection,
                    onSelectQuickExtra = viewModel::onSelectQuickExtra,
                    onOpenFoodCatalog = { showFoodCatalogDialog = true },
                    onRemoveCatalogFood = viewModel::onRemoveCatalogFood,
                    onAdjustManualExtra = viewModel::onAdjustManualExtraUnits
                )

                // Opción de comida muy grasa (bolo dividido 15 min antes / 1 h 30 min después)
                HighFatMealToggleCard(
                    isChecked = state.isHighFatMeal,
                    hasSuggestedHighFatFood = state.hasHighFatFoodSelected,
                    onCheckedChange = viewModel::onToggleHighFatMeal
                )

                // PASO 3: Actividad física opcional
                ExerciseToggleCard(
                    isChecked = state.isExercisePlanned,
                    reductionPercent = state.parameters.exerciseReductionPercent,
                    onCheckedChange = viewModel::onToggleExercise
                )

                // Tarjeta Hero de Resultado + Desglose (cuando no es hipoglucemia ya mostrada arriba)
                if (!isHypoActive) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .onGloballyPositioned { coords ->
                                resultCardTopPx = coords.positionInParent().y
                            }
                    ) {
                        ResultSummaryCard(
                            result = state.calculation,
                            normalRangeMinMgDl = state.parameters.normalRangeMinMgDl,
                            penStepUnits = state.parameters.penStepUnits.stepUnits,
                            penStepLabel = state.parameters.penStepUnits.label,
                            maxSafeDoseUnits = state.parameters.maxSafeDoseUnits,
                            onRegisterDose = { customUnits, note ->
                                focusManager.clearFocus()
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                viewModel.onRegisterDose(customUnits, note)
                            },
                            onRegisterSplitFirstDose = {
                                focusManager.clearFocus()
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    val granted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.POST_NOTIFICATIONS
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (!granted) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                }
                                viewModel.onRegisterSplitFirstDose()
                            },
                            onRegisterHypoglycemia = { startTimer ->
                                focusManager.clearFocus()
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                if (startTimer && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    val granted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.POST_NOTIFICATIONS
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (!granted) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                }
                                viewModel.onRegisterHypoglycemia(startFifteenMinTimer = startTimer)
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(if (suggestedResult != null) 78.dp else 14.dp))
            }

            // Barra flotante fija cuando ya hay dosis sugerida y el resultado queda más abajo
            AnimatedVisibility(
                visible = showFloatingDoseBar,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                suggestedResult?.let { res ->
                    FloatingSuggestedDoseBar(
                        result = res,
                        onScrollToBreakdown = {
                            scope.launch {
                                scrollState.animateScrollTo(
                                    resultCardTopPx.roundToInt().coerceIn(0, scrollState.maxValue)
                                )
                            }
                        },
                        onQuickRegister = {
                            if (res.exceedsMaxSafeDose || res.splitDosePlan?.isSplittable == true) {
                                scope.launch {
                                    scrollState.animateScrollTo(
                                        resultCardTopPx.roundToInt().coerceIn(0, scrollState.maxValue)
                                    )
                                }
                            } else {
                                focusManager.clearFocus()
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                viewModel.onRegisterDose(null, "")
                            }
                        }
                    )
                }
            }
        }
    }

    if (showFoodCatalogDialog) {
        CommonFoodSearchSheet(
            carbRatio = state.parameters.carbRatioGramsPerUnit,
            onDismiss = { showFoodCatalogDialog = false },
            onSelectFood = { item, qty ->
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                viewModel.onAddCatalogFood(item, qty)
                showFoodCatalogDialog = false
            }
        )
    }
}
