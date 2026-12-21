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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.core.content.ContextCompat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.SouthEast
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.monogluco.app.domain.model.BolusCalculationResult
import com.monogluco.app.domain.model.CommonFoodItem
import com.monogluco.app.domain.model.CommonFoodsCatalog
import com.monogluco.app.domain.model.DayTimeSlot
import com.monogluco.app.domain.model.FoodCategory
import com.monogluco.app.domain.model.GlucoseTrend
import com.monogluco.app.domain.model.MealPreset
import com.monogluco.app.domain.model.MonkeyMood
import com.monogluco.app.domain.model.PendingSplitDose
import com.monogluco.app.domain.model.PortionSize
import com.monogluco.app.domain.model.SelectedMeal
import com.monogluco.app.domain.model.SplitDosePlan
import com.monogluco.app.domain.usecase.UnitsFormatter
import com.monogluco.app.presentation.components.MonkeyAvatarCard
import com.monogluco.app.presentation.theme.CalmPlum
import com.monogluco.app.presentation.theme.DangerRed
import com.monogluco.app.presentation.theme.DoseRose
import com.monogluco.app.presentation.theme.LocalIsDarkTheme
import com.monogluco.app.presentation.theme.RoseBright
import com.monogluco.app.presentation.theme.RosePrimary
import com.monogluco.app.presentation.theme.SafeGreen
import com.monogluco.app.presentation.theme.WarningAmber
import com.monogluco.app.presentation.theme.dangerStatusColors
import com.monogluco.app.presentation.theme.highDoseStatusColors
import com.monogluco.app.presentation.theme.safeStatusColors
import com.monogluco.app.presentation.theme.warningStatusColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

private val CALCULATOR_QUICK_NOTES = listOf(
    "Desayuno",
    "Almuerzo",
    "Merienda",
    "Cena",
    "Afuera",
    "Corrección"
)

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

@Composable
private fun FloatingSuggestedDoseBar(
    result: BolusCalculationResult.SuggestedDose,
    onScrollToBreakdown: () -> Unit,
    onQuickRegister: () -> Unit
) {
    val accentColor = when {
        result.exceedsMaxSafeDose -> DangerRed
        result.mood == MonkeyMood.STACKING_WARNING -> WarningAmber
        result.mood == MonkeyMood.HAPPY_IN_RANGE -> SafeGreen
        result.mood == MonkeyMood.CALM_SLIGHTLY_HIGH -> CalmPlum
        else -> RosePrimary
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
                    contentColor = Color.White
                )
            ) {
                Text(
                    text = when {
                        result.exceedsMaxSafeDose -> "Revisar"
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
private fun HypoCountdownBanner(
    endEpochMillis: Long,
    onCancel: () -> Unit,
    onExpired: () -> Unit
) {
    val danger = dangerStatusColors()
    var remainingSeconds by remember(endEpochMillis) {
        mutableIntStateOf(((endEpochMillis - System.currentTimeMillis()) / 1000L).toInt().coerceAtLeast(0))
    }

    LaunchedEffect(endEpochMillis) {
        while (true) {
            val left = ((endEpochMillis - System.currentTimeMillis()) / 1000L).toInt()
            if (left <= 0) {
                remainingSeconds = 0
                onExpired()
                break
            }
            remainingSeconds = left
            delay(1_000L)
        }
    }

    val minutes = remainingSeconds / 60
    val seconds = remainingSeconds % 60
    val formatted = "${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}"

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = danger.container,
        border = BorderStroke(1.2.dp, danger.accent.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.HourglassTop,
                    contentDescription = null,
                    tint = danger.accent
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Re-control por baja en $formatted",
                        style = MaterialTheme.typography.titleMedium,
                        color = danger.accent
                    )
                    Text(
                        text = "Regla de los 15 min · Medite al terminar para confirmar que subió",
                        style = MaterialTheme.typography.bodySmall,
                        color = danger.content
                    )
                }
            }
            TextButton(onClick = onCancel) {
                Text("Ya me medí", color = danger.accent, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun SplitDoseCountdownBanner(
    pending: PendingSplitDose,
    normalRangeMinMgDl: Int,
    onCompleteWithGlucose: (String) -> Unit,
    onCompleteWithoutGlucose: () -> Unit,
    onDismiss: () -> Unit
) {
    val warning = warningStatusColors()
    val danger = dangerStatusColors()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var remainingSeconds by remember(pending.triggerAtEpochMillis) {
        mutableIntStateOf(((pending.triggerAtEpochMillis - System.currentTimeMillis()) / 1000L).toInt().coerceAtLeast(0))
    }
    var isExpanded by rememberSaveable(pending.triggerAtEpochMillis) { mutableStateOf(false) }
    var glucoseText by rememberSaveable(pending.triggerAtEpochMillis) { mutableStateOf("") }

    LaunchedEffect(pending.triggerAtEpochMillis) {
        while (true) {
            val left = ((pending.triggerAtEpochMillis - System.currentTimeMillis()) / 1000L).toInt()
            if (left <= 0) {
                remainingSeconds = 0
                break
            }
            remainingSeconds = left
            delay(1_000L)
        }
    }

    val isDue = remainingSeconds <= 0
    val hours = remainingSeconds / 3600
    val minutes = (remainingSeconds % 3600) / 60
    val seconds = remainingSeconds % 60
    val countdownText = if (hours > 0) {
        "${hours}:${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}"
    } else {
        "${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}"
    }
    val remainingUnitsText = UnitsFormatter.format(pending.remainingUnits)
    val parsedGlucose = glucoseText.toIntOrNull()
    val isHypo = parsedGlucose != null && parsedGlucose in 20 until normalRangeMinMgDl
    val isOutOfRange = parsedGlucose != null && (parsedGlucose < 20 || parsedGlucose > 600)
    val canSaveWithGlucose = parsedGlucose != null && parsedGlucose in normalRangeMinMgDl..600

    fun hideKeyboardAndCollapse() {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        isExpanded = false
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = warning.container,
        border = BorderStroke(1.2.dp, warning.accent.copy(alpha = if (isDue) 0.85f else 0.5f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Schedule,
                    contentDescription = null,
                    tint = warning.accent
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isDue) {
                            "¡Ya pasó 1 h 30 min! Te toca la 2.ª mitad ($remainingUnitsText U)"
                        } else {
                            "2.ª mitad ($remainingUnitsText U) en $countdownText"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = warning.accent
                    )
                    if (pending.mealSummary.isNotBlank()) {
                        Text(
                            text = "Comida grasa · ${pending.mealSummary}",
                            style = MaterialTheme.typography.bodySmall,
                            color = warning.content,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (!isExpanded) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = { isExpanded = true },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = warning.accent,
                            contentColor = Color.White
                        )
                    ) {
                        Text(
                            text = "Registrar 2.ª mitad",
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1
                        )
                    }
                    TextButton(onClick = onDismiss) {
                        Text("Descartar", color = warning.accent, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            AnimatedVisibility(visible = isExpanded) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Si podés, medite antes de aplicar la 2.ª mitad ($remainingUnitsText U).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = glucoseText,
                            onValueChange = { glucoseText = it.filter(Char::isDigit).take(3) },
                            label = { Text("¿En cuánto estás ahora? (mg/dL)") },
                            placeholder = { Text("Ej: 155") },
                            singleLine = true,
                            isError = isHypo || isOutOfRange,
                            shape = RoundedCornerShape(14.dp),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    focusManager.clearFocus(force = true)
                                    keyboardController?.hide()
                                }
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (isHypo) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = danger.container,
                                border = BorderStroke(1.dp, danger.accent.copy(alpha = 0.45f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Warning,
                                        contentDescription = null,
                                        tint = danger.accent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "¡Ojo! Estás baja ($parsedGlucose mg/dL, debajo de tu mínimo de $normalRangeMinMgDl). No te apliques la 2.ª mitad todavía.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = danger.content
                                    )
                                }
                            }
                        } else if (isOutOfRange) {
                            Text(
                                text = "Ingresá un valor válido entre 20 y 600 mg/dL.",
                                style = MaterialTheme.typography.bodySmall,
                                color = danger.accent
                            )
                        }
                        Button(
                            onClick = {
                                val submitted = glucoseText
                                hideKeyboardAndCollapse()
                                onCompleteWithGlucose(submitted)
                            },
                            enabled = canSaveWithGlucose,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Guardar 2.ª mitad ($remainingUnitsText U)")
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = {
                                    hideKeyboardAndCollapse()
                                    onCompleteWithoutGlucose()
                                }
                            ) {
                                Text("Ya me la puse (sin medir)")
                            }
                            TextButton(
                                onClick = {
                                    hideKeyboardAndCollapse()
                                }
                            ) {
                                Text("Cerrar")
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TimeSlotSelectorCard(
    activeSlot: DayTimeSlot,
    isOverridden: Boolean,
    isf: Int,
    carbRatio: Int,
    onSelectSlot: (DayTimeSlot) -> Unit,
    onResetAuto: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Schedule,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Esquema por horario: ${activeSlot.label} (1 U = -$isf / ${carbRatio}g)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                DayTimeSlot.entries.forEach { slot ->
                    FilterChip(
                        selected = activeSlot == slot,
                        onClick = { onSelectSlot(slot) },
                        label = { Text(slot.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )
                }
                if (isOverridden) {
                    TextButton(onClick = onResetAuto) {
                        Text("Automático", color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

@Composable
private fun StepNumberBadge(number: String) {
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = number,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GlucoseInputStepCard(
    glucoseInput: String,
    selectedTrend: GlucoseTrend?,
    trendAdjustmentEnabled: Boolean,
    normalMin: Int,
    normalMax: Int,
    target: Int,
    isf: Int,
    carbRatio: Int,
    onGlucoseChanged: (String) -> Unit,
    onClear: () -> Unit,
    onSelectTrend: (GlucoseTrend) -> Unit,
    hasDraftData: Boolean,
    onResetAll: () -> Unit,
    onDone: () -> Unit
) {
    val warning = warningStatusColors()
    val danger = dangerStatusColors()
    val safe = safeStatusColors()
    val high = highDoseStatusColors()

    val numeric = glucoseInput.toIntOrNull()
    val statusPill: Pair<String, Pair<Color, Color>>? = when {
        numeric == null -> null
        numeric < 20 || numeric > 600 -> "Revisar" to (warning.container to warning.accent)
        numeric < normalMin -> "Baja" to (danger.container to danger.accent)
        numeric <= normalMax -> "En tu rango" to (safe.container to safe.accent)
        else -> "Arriba del rango" to (high.container to high.content)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StepNumberBadge("1")
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "¿En cuánto estás ahora?",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                if (statusPill != null) {
                    val (label, colors) = statusPill
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = colors.first
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.second,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                } else if (hasDraftData) {
                    TextButton(onClick = onResetAll) {
                        Text("Limpiar todo", color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            if (statusPill != null && hasDraftData) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onResetAll) {
                        Text("Limpiar todo", color = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = glucoseInput,
                onValueChange = onGlucoseChanged,
                modifier = Modifier.fillMaxWidth(),
                placeholder = {
                    Text(
                        text = "Ej: 220",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                    )
                },
                suffix = {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "mg/dL",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                },
                singleLine = true,
                textStyle = MaterialTheme.typography.headlineSmall.copy(fontSize = 28.sp),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { onDone() }),
                trailingIcon = {
                    if (glucoseInput.isNotEmpty()) {
                        IconButton(onClick = onClear) {
                            Icon(Icons.Default.Clear, contentDescription = "Limpiar valor")
                        }
                    }
                },
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                )
            )

            Spacer(modifier = Modifier.height(12.dp))

            TrendArrowSelector(
                selectedTrend = selectedTrend,
                trendAdjustmentEnabled = trendAdjustmentEnabled,
                onSelectTrend = onSelectTrend
            )

            Spacer(modifier = Modifier.height(10.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MiniInfoChip("Rango $normalMin–$normalMax")
                MiniInfoChip("Meta $target")
                MiniInfoChip("1 U = -$isf / ${carbRatio}g")
            }
        }
    }
}

@Composable
private fun TrendArrowSelector(
    selectedTrend: GlucoseTrend?,
    trendAdjustmentEnabled: Boolean,
    onSelectTrend: (GlucoseTrend) -> Unit
) {
    val safe = safeStatusColors()
    val warning = warningStatusColors()
    val danger = dangerStatusColors()
    val haptic = LocalHapticFeedback.current

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Tendencia del sensor (opcional)",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = if (trendAdjustmentEnabled) "Ajusta dosis" else "Solo consejos",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            GlucoseTrend.entries.forEach { trend ->
                val isSelected = selectedTrend == trend
                val (selectedBg, selectedAccent) = when (trend) {
                    GlucoseTrend.FALLING_FAST -> danger.container to danger.accent
                    GlucoseTrend.FALLING, GlucoseTrend.RISING_FAST -> warning.container to warning.accent
                    GlucoseTrend.STABLE -> safe.container to safe.accent
                    GlucoseTrend.RISING -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.primary
                }
                val icon = when (trend) {
                    GlucoseTrend.RISING_FAST -> Icons.Rounded.ArrowUpward
                    GlucoseTrend.RISING -> Icons.Rounded.NorthEast
                    GlucoseTrend.STABLE -> Icons.AutoMirrored.Rounded.ArrowForward
                    GlucoseTrend.FALLING -> Icons.Rounded.SouthEast
                    GlucoseTrend.FALLING_FAST -> Icons.Rounded.ArrowDownward
                }

                Surface(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectTrend(trend)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .semantics {
                            contentDescription = "${trend.label} (${trend.symbol})"
                        },
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) selectedBg else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    border = BorderStroke(
                        width = if (isSelected) 1.6.dp else 1.dp,
                        color = if (isSelected) selectedAccent else MaterialTheme.colorScheme.outlineVariant
                    )
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = "${trend.label} (${trend.symbol})",
                            tint = if (isSelected) selectedAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }

        if (selectedTrend != null) {
            val (pillBg, pillFg) = when (selectedTrend) {
                GlucoseTrend.FALLING_FAST -> danger.container to danger.accent
                GlucoseTrend.FALLING, GlucoseTrend.RISING_FAST -> warning.container to warning.accent
                GlucoseTrend.STABLE -> safe.container to safe.accent
                GlucoseTrend.RISING -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = pillBg
            ) {
                Text(
                    text = "${selectedTrend.symbol} ${selectedTrend.label} · ${selectedTrend.rateDescription}",
                    style = MaterialTheme.typography.labelMedium,
                    color = pillFg,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}

@Composable
private fun MiniInfoChip(text: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun MealsStepCard(
    availableMeals: List<MealPreset>,
    selectedMeals: List<SelectedMeal>,
    carbRatio: Int,
    penStepUnits: Double,
    selectedQuickExtra: QuickExtraOption,
    selectedCatalogFoods: List<SelectedCatalogFood>,
    manualExtraUnits: Double,
    totalExtraUnits: Double,
    isExtraExpanded: Boolean,
    onToggleMeal: (MealPreset) -> Unit,
    onPortionChanged: (String, PortionSize) -> Unit,
    onToggleExtraSection: () -> Unit,
    onSelectQuickExtra: (QuickExtraOption) -> Unit,
    onOpenFoodCatalog: () -> Unit,
    onRemoveCatalogFood: (String) -> Unit,
    onAdjustManualExtra: (Double) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                StepNumberBadge("2")
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "¿Vas a comer algo?",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Tocá lo que vas a comer (podés elegir más de uno)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Grilla de 2 columnas con tarjetas táctiles de comidas
            if (availableMeals.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No tenés comidas frecuentes cargadas. Podés restaurarlas en la pestaña Comidas o buscar un alimento abajo.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    availableMeals.chunked(2).forEach { rowMeals ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowMeals.forEach { meal ->
                                val isSelected = selectedMeals.any { it.preset.id == meal.id }
                                val baseUnits = meal.effectiveUnits(carbRatio)
                                MealTileCard(
                                    meal = meal,
                                    baseUnits = baseUnits,
                                    isSelected = isSelected,
                                    onClick = { onToggleMeal(meal) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                )
                            }
                            if (rowMeals.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            // Selector visual de porciones (Chica / Mediana / Grande) con mini-ejemplos reales
            AnimatedVisibility(visible = selectedMeals.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    selectedMeals.forEach { selected ->
                        PortionPickerBox(
                            selected = selected,
                            carbRatio = carbRatio,
                            onPortionChanged = { size -> onPortionChanged(selected.preset.id, size) }
                        )
                    }
                }
            }

            // Alimentos buscados fuera de casa ya seleccionados
            AnimatedVisibility(visible = selectedCatalogFoods.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    selectedCatalogFoods.forEach { food ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(food.item.emoji, fontSize = 20.sp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = food.displayLabel,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = "${UnitsFormatter.format(food.totalCarbsGrams)} g carbos · +${UnitsFormatter.formatCompact(food.unitsFor(carbRatio))} U",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                IconButton(
                                    onClick = { onRemoveCatalogFood(food.item.id) }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Quitar alimento",
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Desplegable claro para sumar pan, postre o buscar comida fuera de casa
            val hasAnyExtra = totalExtraUnits > 0.01
            Surface(
                onClick = onToggleExtraSection,
                shape = RoundedCornerShape(16.dp),
                color = if (hasAnyExtra) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (hasAnyExtra) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (hasAnyExtra) {
                                "Extra sumado (+${UnitsFormatter.format(totalExtraUnits)} U)"
                            } else {
                                "¿Sumás pan, postre o algo fuera de la lista?"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (hasAnyExtra) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (hasAnyExtra) {
                                "Tocá para editar o buscar otro alimento"
                            } else {
                                "Opcional · Buscá empanadas, helado, arroz o elegí un extra"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (hasAnyExtra) {
                                MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                    Icon(
                        imageVector = if (isExtraExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = "Mostrar opciones extra",
                        tint = if (hasAnyExtra) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.primary
                    )
                }
            }

            AnimatedVisibility(visible = isExtraExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Botón buscador offline de comidas fuera de casa
                    OutlinedButton(
                        onClick = onOpenFoodCatalog,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Buscar alimento (empanadas, arroz, helado...)")
                    }

                    QuickExtraOption.entries.forEach { option ->
                        val isSelected = selectedQuickExtra == option
                        val optionUnits = option.unitsFor(carbRatio)
                        Surface(
                            onClick = { onSelectQuickExtra(option) },
                            shape = RoundedCornerShape(16.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(text = option.emoji, fontSize = 22.sp)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = option.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = option.example,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                                if (option != QuickExtraOption.NONE) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (isSelected) RosePrimary else MaterialTheme.colorScheme.surfaceVariant
                                    ) {
                                        Text(
                                            text = "+${UnitsFormatter.formatCompact(optionUnits)} U",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (isSelected) Color.White else MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Ajuste fino opcional
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Ajuste fino (opcional)",
                                    style = MaterialTheme.typography.labelLarge
                                )
                                Text(
                                    text = "Solo si ya sabés cuántas unidades exactas sumar",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            val stepLabel = UnitsFormatter.format(penStepUnits)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { onAdjustManualExtra(-penStepUnits) },
                                    enabled = manualExtraUnits > 0.0
                                ) {
                                    Icon(Icons.Default.Remove, contentDescription = "Restar $stepLabel unidades")
                                }
                                Text(
                                    text = "+${UnitsFormatter.format(manualExtraUnits)} U",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.width(54.dp),
                                    textAlign = TextAlign.Center
                                )
                                IconButton(onClick = { onAdjustManualExtra(penStepUnits) }) {
                                    Icon(Icons.Default.Add, contentDescription = "Sumar $stepLabel unidades")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CommonFoodSearchSheet(
    carbRatio: Int,
    onDismiss: () -> Unit,
    onSelectFood: (CommonFoodItem, Int) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(FoodCategory.ALL) }
    var chosenItem by remember { mutableStateOf<CommonFoodItem?>(null) }
    var quantity by remember { mutableIntStateOf(1) }

    val results = remember(query, selectedCategory) { CommonFoodsCatalog.search(query, selectedCategory) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Buscar alimento fuera de casa",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = "${results.size}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Column(
                modifier = Modifier.padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = {
                        Text(
                            text = "Buscar bizcochito, chipa, empanada, arroz...",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = "Limpiar búsqueda")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FoodCategory.entries.forEach { category ->
                        FilterChip(
                            selected = selectedCategory == category,
                            onClick = { selectedCategory = category },
                            label = { Text(category.label, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 180.dp, max = 300.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (results.isEmpty()) {
                        item {
                            Text(
                                text = "No encontramos alimentos con ese nombre en esta categoría.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 20.dp)
                            )
                        }
                    } else {
                        items(results, key = { it.id }) { item ->
                            val isPicked = chosenItem?.id == item.id
                            val unitsPerServing = item.carbsGramsPerServing / carbRatio.coerceAtLeast(1)
                            Surface(
                                onClick = {
                                    chosenItem = item
                                    quantity = 1
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = if (isPicked) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                border = BorderStroke(
                                    width = if (isPicked) 1.5.dp else 1.dp,
                                    color = if (isPicked) MaterialTheme.colorScheme.primary else Color.Transparent
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(item.emoji, fontSize = 22.sp)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = item.name,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (isPicked) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.weight(1f, fill = false),
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (item.isHighFat) {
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
                                        Text(
                                            text = "${item.servingDescription} · ${UnitsFormatter.format(item.carbsGramsPerServing)}g (≈ +${UnitsFormatter.formatCompact(unitsPerServing)} U)",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (isPicked) {
                                                MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                chosenItem?.let { item ->
                    val totalGrams = item.carbsGramsPerServing * quantity
                    val totalUnits = totalGrams / carbRatio.coerceAtLeast(1)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${item.emoji} ${quantity}x ${item.name}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "${UnitsFormatter.format(totalGrams)} g carbos → +${UnitsFormatter.formatCompact(totalUnits)} U",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FilledTonalIconButton(
                                    onClick = { if (quantity > 1) quantity-- },
                                    enabled = quantity > 1,
                                    shape = CircleShape,
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Remove,
                                        contentDescription = "Menos",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Text(
                                    text = "$quantity",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                FilledTonalIconButton(
                                    onClick = { if (quantity < 20) quantity++ },
                                    enabled = quantity < 20,
                                    shape = CircleShape,
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Add,
                                        contentDescription = "Más",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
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
                    onClick = { chosenItem?.let { onSelectFood(it, quantity) } },
                    enabled = chosenItem != null,
                    modifier = Modifier.weight(1.4f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Sumar al cálculo", maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun MealTileCard(
    meal: MealPreset,
    baseUnits: Double,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        border = BorderStroke(
            width = if (isSelected) 1.6.dp else 1.dp,
            color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent
        )
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 66.dp)
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = meal.emoji, fontSize = 18.sp)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = meal.name,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 13.5.sp,
                            lineHeight = 16.5.sp
                        ),
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "+${UnitsFormatter.formatCompact(baseUnits)} U · Mediana",
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (meal.isHighFat) {
                        val warnColors = warningStatusColors()
                        Spacer(modifier = Modifier.height(3.dp))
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
            }
            if (isSelected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(RosePrimary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Seleccionada",
                        tint = Color.White,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PortionPickerBox(
    selected: SelectedMeal,
    carbRatio: Int,
    onPortionChanged: (PortionSize) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${selected.preset.emoji} ¿Qué tamaño de ${selected.preset.name.lowercase()}?",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = RosePrimary
                ) {
                    Text(
                        text = "+${UnitsFormatter.formatCompact(selected.unitsFor(carbRatio))} U",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PortionSize.entries.forEach { size ->
                    val isChosen = selected.portionSize == size
                    val sizeUnits = selected.preset.effectiveUnits(carbRatio) * size.multiplier
                    val exampleText = selected.preset.exampleFor(size)

                    Surface(
                        onClick = { onPortionChanged(size) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        color = if (isChosen) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surface.copy(alpha = 0.6f),
                        border = BorderStroke(
                            width = if (isChosen) 1.8.dp else 1.dp,
                            color = if (isChosen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        shadowElevation = if (isChosen) 2.dp else 0.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = size.label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (isChosen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "+${UnitsFormatter.formatCompact(sizeUnits)} U",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isChosen) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = exampleText,
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, lineHeight = 14.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HighFatMealToggleCard(
    isChecked: Boolean,
    hasSuggestedHighFatFood: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val warning = warningStatusColors()
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = if (isChecked) warning.container else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (isChecked) warning.accent.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(
                                if (isChecked) MaterialTheme.colorScheme.surface
                                else warning.container
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = "🥩", fontSize = 19.sp)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Comida muy grasa (asado, pizza, fritos...)",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isChecked) warning.accent else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Divide la dosis: 1.ª mitad 15 min antes y 2.ª mitad a la 1 h 30 min",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isChecked) warning.content else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Switch(
                    checked = isChecked,
                    onCheckedChange = onCheckedChange
                )
            }
            if (hasSuggestedHighFatFood) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isChecked) MaterialTheme.colorScheme.surface.copy(alpha = 0.78f) else warning.container
                ) {
                    Text(
                        text = if (isChecked) {
                            "Activado automáticamente por tu comida grasa (podés apagarlo si preferís)"
                        } else {
                            "Elegiste una comida grasa — activalo acá si querés dividir la dosis"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = warning.accent,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ExerciseToggleCard(
    isChecked: Boolean,
    reductionPercent: Int,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = if (isChecked) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (isChecked) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant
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
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(if (isChecked) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.DirectionsWalk,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Después voy a caminar / entrenar",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isChecked) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Reduce la dosis un $reductionPercent% para cuidar que no baje de más",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isChecked) {
                            MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Switch(
                checked = isChecked,
                onCheckedChange = onCheckedChange
            )
        }
    }
}

@Composable
private fun BasalDailyCard(
    isAppliedToday: Boolean,
    appliedTimeLabel: String?,
    onToggle: () -> Unit
) {
    if (isAppliedToday) {
        Surface(
            onClick = onToggle,
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.secondaryContainer,
            border = BorderStroke(1.dp, SafeGreen.copy(alpha = 0.4f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (appliedTimeLabel != null) {
                            "Basal aplicada · $appliedTimeLabel hs"
                        } else {
                            "Basal de hoy aplicada"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "Desmarcar",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                )
            }
        }
    } else {
        Surface(
            onClick = onToggle,
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.RadioButtonUnchecked,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "¿Ya te pusiste la lenta (basal) hoy?",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Tocá acá para marcarla y no dudar después",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun ActiveInsulinBanner(
    activeInsulinUnits: Double,
    windowHours: Double
) {
    val warning = warningStatusColors()
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = warning.container,
        border = BorderStroke(1.dp, warning.accent.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.HourglassTop,
                contentDescription = null,
                tint = warning.accent
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = "Insulina activa estimada: ${UnitsFormatter.format(activeInsulinUnits)} U",
                    style = MaterialTheme.typography.labelLarge,
                    color = warning.accent
                )
                Text(
                    text = "Todavía tenés dosis haciendo efecto (ventana de ${UnitsFormatter.format(windowHours)} hs). Si estás alta, se descuenta de la corrección.",
                    style = MaterialTheme.typography.bodySmall,
                    color = warning.content
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ResultSummaryCard(
    result: BolusCalculationResult,
    normalRangeMinMgDl: Int,
    penStepUnits: Double,
    penStepLabel: String,
    maxSafeDoseUnits: Double,
    onRegisterDose: (Double?, String) -> Unit,
    onRegisterSplitFirstDose: () -> Unit,
    onRegisterHypoglycemia: (Boolean) -> Unit
) {
    var pendingHighDoseUnits by rememberSaveable { mutableStateOf<Double?>(null) }
    var pendingHighDoseNote by rememberSaveable { mutableStateOf("") }
    var pendingHighDoseIsSplit by rememberSaveable { mutableStateOf(false) }
    var showHighDoseConfirm by rememberSaveable { mutableStateOf(false) }
    var showAdjustDialog by rememberSaveable { mutableStateOf(false) }
    val isDark = LocalIsDarkTheme.current
    val warning = warningStatusColors()
    val danger = dangerStatusColors()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    when (result) {
        is BolusCalculationResult.WaitingInput -> {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Favorite,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Escribí tu glucemia arriba para ver la dosis sugerida y el desglose paso a paso.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        is BolusCalculationResult.InvalidInput -> {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = warning.container),
                border = BorderStroke(1.dp, warning.accent.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = warning.accent,
                        modifier = Modifier.size(32.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Freno de seguridad activado",
                            style = MaterialTheme.typography.titleMedium,
                            color = warning.accent
                        )
                        Text(
                            text = "Por precaución solo calculamos valores entre 20 y 600 mg/dL.",
                            style = MaterialTheme.typography.bodySmall,
                            color = warning.content
                        )
                    }
                }
            }
        }

        is BolusCalculationResult.HypoglycemiaAlert -> {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { liveRegion = LiveRegionMode.Assertive },
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = danger.container),
                border = BorderStroke(1.2.dp, danger.accent.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = danger.accent,
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "0 U — Alerta de Hipoglucemia",
                            style = MaterialTheme.typography.titleMedium,
                            color = danger.accent
                        )
                    }
                    Text(
                        text = "No te apliques insulina con ${result.glucoseMgDl} mg/dL (está debajo de tu mínimo normal de $normalRangeMinMgDl mg/dL). Regla de los 15 minutos: consumí 15 g de azúcar rápida y volvé a medirte en 15 min.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = danger.content
                    )

                    Text(
                        text = "Ejemplos rápidos de 15 g de rescate:",
                        style = MaterialTheme.typography.labelLarge,
                        color = danger.accent
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RescueOptionMiniCard(
                            emoji = "🧃",
                            title = "Medio vaso",
                            detail = "150 ml jugo o gaseosa común",
                            contentColor = danger.content,
                            modifier = Modifier.weight(1f)
                        )
                        RescueOptionMiniCard(
                            emoji = "🍬",
                            title = "3 sobrecitos",
                            detail = "Azúcar común en agua",
                            contentColor = danger.content,
                            modifier = Modifier.weight(1f)
                        )
                        RescueOptionMiniCard(
                            emoji = "🍭",
                            title = "3–4 caramelos",
                            detail = "Masticables (no diet)",
                            contentColor = danger.content,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Button(
                        onClick = { onRegisterHypoglycemia(true) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = danger.accent,
                            contentColor = if (isDark) Color(0xFF1A1115) else Color.White
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.HourglassTop,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Guardar baja y avisarme en 15 min",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    TextButton(
                        onClick = { onRegisterHypoglycemia(false) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Solo guardar baja (0 U) en el historial",
                            color = danger.accent,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }

        is BolusCalculationResult.SuggestedDose -> {
            // Alineado 100% con result.mood para que coincida siempre con el monito
            val (gradient, accentColor) = if (isDark) {
                when {
                    result.exceedsMaxSafeDose -> listOf(Color(0xFF47181D), Color(0xFF2B1518)) to Color(0xFFFF8A80)
                    result.mood == MonkeyMood.STACKING_WARNING -> listOf(Color(0xFF422C12), Color(0xFF2B2015)) to Color(0xFFFFB74D)
                    result.mood == MonkeyMood.HAPPY_IN_RANGE -> listOf(Color(0xFF133B2B), Color(0xFF1A2923)) to Color(0xFF6EE7B7)
                    result.mood == MonkeyMood.CALM_SLIGHTLY_HIGH -> listOf(Color(0xFF341F3D), Color(0xFF251A2B)) to Color(0xFFCE93D8)
                    else -> listOf(Color(0xFF3A1D2B), Color(0xFF281620)) to RoseBright
                }
            } else {
                when {
                    result.exceedsMaxSafeDose -> listOf(Color(0xFFFFD8D8), Color(0xFFFFF1F1)) to DangerRed
                    result.mood == MonkeyMood.STACKING_WARNING -> listOf(Color(0xFFFFE9C2), Color(0xFFFFF8E8)) to WarningAmber
                    result.mood == MonkeyMood.HAPPY_IN_RANGE -> listOf(Color(0xFFD6F9E8), Color(0xFFF0FDF6)) to SafeGreen
                    result.mood == MonkeyMood.CALM_SLIGHTLY_HIGH -> listOf(Color(0xFFF3E5F5), Color(0xFFFFF7FC)) to CalmPlum
                    else -> listOf(Color(0xFFFFD6E7), Color(0xFFFFF1F7)) to DoseRose
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                border = BorderStroke(1.2.dp, accentColor.copy(alpha = 0.3f)),
                shadowElevation = 3.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.verticalGradient(colors = gradient))
                        .padding(18.dp)
                ) {
                    Text(
                        text = "Tu dosis sugerida",
                        style = MaterialTheme.typography.labelLarge,
                        color = accentColor
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = UnitsFormatter.format(result.suggestedUnits),
                            style = MaterialTheme.typography.displaySmall,
                            color = accentColor
                        )
                        Text(
                            text = "${UnitsFormatter.unitWord(result.suggestedUnits)} de insulina",
                            style = MaterialTheme.typography.titleMedium,
                            color = accentColor,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = "Detalle de la cuenta",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            BreakdownRow(
                                label = "Por glucemia (${result.glucoseMgDl} mg/dL)",
                                value = signedUnits(result.rawCorrectionUnits)
                            )
                            if (result.rawMealUnits > 0.0) {
                                BreakdownRow(
                                    label = "Por comidas y extras",
                                    value = "+${UnitsFormatter.format(result.rawMealUnits)} U"
                                )
                            }
                            if (result.activeInsulinSubtractedUnits > 0.0) {
                                BreakdownRow(
                                    label = "Insulina activa descontada",
                                    value = "-${UnitsFormatter.format(result.activeInsulinSubtractedUnits)} U"
                                )
                            }
                            val trend = result.glucoseTrend
                            if (trend != null && trend != GlucoseTrend.STABLE) {
                                when {
                                    abs(result.trendAdjustmentUnits) >= 0.01 -> {
                                        BreakdownRow(
                                            label = "Por tendencia (${trend.symbol} ${trend.label})",
                                            value = signedUnits(result.trendAdjustmentUnits)
                                        )
                                    }
                                    result.isTrendUpwardBlockedByIob -> {
                                        BreakdownRow(
                                            label = "Tendencia (${trend.symbol})",
                                            value = "Sin extra por IOB"
                                        )
                                    }
                                    else -> {
                                        BreakdownRow(
                                            label = "Tendencia (${trend.symbol} ${trend.label})",
                                            value = "Solo aviso"
                                        )
                                    }
                                }
                            }
                            if (result.exerciseDiscountUnits > 0.0) {
                                BreakdownRow(
                                    label = "Descuento por actividad física",
                                    value = "-${UnitsFormatter.format(result.exerciseDiscountUnits)} U"
                                )
                            }
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 6.dp),
                                color = MaterialTheme.colorScheme.outlineVariant
                            )
                            BreakdownRow(
                                label = "Cuenta exacta",
                                value = "${UnitsFormatter.format(result.unroundedTotalUnits)} U"
                            )
                            if (abs(result.unroundedTotalUnits - result.suggestedUnits) >= 0.01) {
                                BreakdownRow(
                                    label = "Redondeo ($penStepLabel)",
                                    value = "${UnitsFormatter.format(result.unroundedTotalUnits)} → ${UnitsFormatter.format(result.suggestedUnits)} U"
                                )
                            }
                        }
                    }

                    if (result.isImpendingHypoglycemia) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = warning.container,
                            border = BorderStroke(1.dp, warning.accent.copy(alpha = 0.4f))
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Warning, contentDescription = null, tint = warning.accent)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Tendencia en baja cerca de tu mínimo: confirmá con pinchazo si sentís síntomas y evitá quedar baja.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = warning.content
                                )
                            }
                        }
                    }

                    val splitPlan = result.splitDosePlan
                    if (splitPlan != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        SplitDosePlanCard(
                            plan = splitPlan,
                            penStepLabel = penStepLabel,
                            accentColor = accentColor
                        )
                    }

                    if (result.exceedsMaxSafeDose) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = DangerRed.copy(alpha = 0.14f)
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Warning, contentDescription = null, tint = DangerRed)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Esta dosis supera tu tope máximo configurado. Chequeá glucemia y comidas antes de aplicar.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isDark) Color(0xFFFFDAD6) else Color(0xFF7F1D1D)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    val splittable = splitPlan?.takeIf { it.isSplittable }
                    Button(
                        onClick = {
                            if (result.exceedsMaxSafeDose) {
                                pendingHighDoseUnits = null
                                pendingHighDoseNote = ""
                                pendingHighDoseIsSplit = splittable != null
                                showHighDoseConfirm = true
                            } else if (splittable != null) {
                                onRegisterSplitFirstDose()
                            } else {
                                onRegisterDose(null, "")
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 54.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accentColor,
                            contentColor = if (isDark) Color(0xFF1A1115) else Color.White
                        )
                    ) {
                        Text(
                            text = when {
                                splittable != null ->
                                    "Registrar 1.ª mitad (${UnitsFormatter.format(splittable.firstDoseUnits)} U) y avisarme en 1 h 30 min"
                                result.suggestedUnits > 0.0 ->
                                    "Registrar aplicación (${UnitsFormatter.format(result.suggestedUnits)} U)"
                                else ->
                                    "Guardar control en el historial"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center
                        )
                    }
                    TextButton(
                        onClick = { showAdjustDialog = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "¿Aplicaste otra cantidad o querés dejar una nota?",
                            color = accentColor,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            if (showHighDoseConfirm) {
                val unitsToConfirm = pendingHighDoseUnits ?: result.suggestedUnits
                AlertDialog(
                    onDismissRequest = { showHighDoseConfirm = false },
                    title = { Text("Dosis alta (${UnitsFormatter.format(unitsToConfirm)} U)") },
                    text = {
                        Text("Esta dosis supera tu tope máximo configurado (${UnitsFormatter.format(maxSafeDoseUnits)} U). Revisá la glucemia y las comidas antes de aplicar. ¿Querés registrarla igual?")
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            showHighDoseConfirm = false
                            if (pendingHighDoseIsSplit) {
                                pendingHighDoseIsSplit = false
                                onRegisterSplitFirstDose()
                            } else {
                                onRegisterDose(pendingHighDoseUnits, pendingHighDoseNote)
                            }
                        }) { Text("Sí, registrar", color = danger.accent) }
                    },
                    dismissButton = {
                        TextButton(onClick = { showHighDoseConfirm = false }) { Text("Revisar") }
                    }
                )
            }

            if (showAdjustDialog) {
                var customUnits by rememberSaveable(result.suggestedUnits) { mutableDoubleStateOf(result.suggestedUnits) }
                var noteText by rememberSaveable { mutableStateOf("") }
                val stepLabel = UnitsFormatter.format(penStepUnits)
                AlertDialog(
                    onDismissRequest = {
                        focusManager.clearFocus(force = true)
                        keyboardController?.hide()
                        showAdjustDialog = false
                    },
                    title = { Text("Registrar con ajustes") },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Unidades que realmente aplicaste ($penStepLabel):",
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
                            showAdjustDialog = false
                            if (customUnits > maxSafeDoseUnits) {
                                pendingHighDoseUnits = customUnits
                                pendingHighDoseNote = noteText
                                pendingHighDoseIsSplit = false
                                showHighDoseConfirm = true
                            } else {
                                onRegisterDose(customUnits, noteText)
                            }
                        }) { Text("Guardar") }
                    },
                    dismissButton = {
                        TextButton(onClick = {
                            focusManager.clearFocus(force = true)
                            keyboardController?.hide()
                            showAdjustDialog = false
                        }) { Text("Cancelar") }
                    }
                )
            }
        }
    }
}

@Composable
private fun SplitDosePlanCard(
    plan: SplitDosePlan,
    penStepLabel: String,
    accentColor: Color
) {
    val warning = warningStatusColors()
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = warning.container,
        border = BorderStroke(1.dp, warning.accent.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Schedule,
                    contentDescription = null,
                    tint = warning.accent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Plan dividido (comida muy grasa)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = warning.accent
                )
            }
            if (plan.isSplittable) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "1.ª mitad · ${plan.preMealMinutes} min antes",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "${UnitsFormatter.format(plan.firstDoseUnits)} U",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = accentColor
                            )
                        }
                    }
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "2.ª mitad · en 1 h 30 min",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "${UnitsFormatter.format(plan.secondDoseUnits)} U",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = warning.accent
                            )
                        }
                    }
                }
            } else {
                Text(
                    text = "Con tu lapicera ($penStepLabel) no se puede partir esta dosis. Aplicá ${UnitsFormatter.format(plan.firstDoseUnits)} U y volvé a medirte a la 1 h 30 min.",
                    style = MaterialTheme.typography.bodySmall,
                    color = warning.content
                )
            }
        }
    }
}

@Composable
private fun RescueOptionMiniCard(
    emoji: String,
    title: String,
    detail: String,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(text = emoji, fontSize = 20.sp)
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, lineHeight = 14.sp),
                color = contentColor.copy(alpha = 0.9f),
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun BreakdownRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

private fun signedUnits(value: Double): String {
    return when {
        value > 0.005 -> "+${UnitsFormatter.format(value)} U"
        value < -0.005 -> "-${UnitsFormatter.format(-value)} U"
        else -> "0 U"
    }
}
