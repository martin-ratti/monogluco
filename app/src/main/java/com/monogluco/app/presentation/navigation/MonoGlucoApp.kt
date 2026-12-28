package com.monogluco.app.presentation.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.monogluco.app.BuildConfig
import com.monogluco.app.di.AppContainer
import com.monogluco.app.domain.model.AppThemeMode
import com.monogluco.app.presentation.calculator.CalculatorScreen
import com.monogluco.app.presentation.calculator.CalculatorViewModel
import com.monogluco.app.presentation.components.MonkeyMiniAvatar
import com.monogluco.app.presentation.history.HistoryScreen
import com.monogluco.app.presentation.history.HistoryViewModel
import com.monogluco.app.presentation.meals.MealsScreen
import com.monogluco.app.presentation.meals.MealsViewModel
import com.monogluco.app.presentation.onboarding.OnboardingScreen
import com.monogluco.app.presentation.settings.SettingsScreen
import com.monogluco.app.presentation.settings.SettingsViewModel
import com.monogluco.app.presentation.theme.MonoGlucoTheme
import com.monogluco.app.presentation.update.AppUpdateDialog
import com.monogluco.app.presentation.update.AppUpdateViewModel
import com.monogluco.app.presentation.update.UpdateAvailableBanner

private enum class MonoGlucoDestination(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    CALCULATOR("calculator", "Calcular", Icons.Default.Calculate),
    MEALS("meals", "Comidas", Icons.Default.Restaurant),
    HISTORY("history", "Historial", Icons.Default.History),
    SETTINGS("settings", "Ajustes", Icons.Default.Tune)
}

@Composable
fun MonoGlucoApp(container: AppContainer) {
    val settingsViewModel: SettingsViewModel = viewModel(
        factory = simpleFactory {
            SettingsViewModel(
                settingsRepository = container.settingsRepository,
                reminderScheduler = container.reminderScheduler,
                backupManager = container.backupManager
            )
        }
    )

    val loadedParams by settingsViewModel.loadedParameters.collectAsStateWithLifecycle()
    val systemDark = isSystemInDarkTheme()
    val isDark = when (loadedParams?.themeMode ?: AppThemeMode.SYSTEM) {
        AppThemeMode.SYSTEM -> systemDark
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }

    MonoGlucoTheme(darkTheme = isDark) {
        when (val currentParams = loadedParams) {
            null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                )
            }

            else -> if (!currentParams.hasCompletedOnboarding) {
                OnboardingScreen(
                    initialParameters = currentParams,
                    onComplete = settingsViewModel::completeOnboarding
                )
            } else {
                MonoGlucoMainScaffold(
                    container = container,
                    settingsViewModel = settingsViewModel,
                    isDark = isDark
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MonoGlucoMainScaffold(
    container: AppContainer,
    settingsViewModel: SettingsViewModel,
    isDark: Boolean
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val calculatorViewModel: CalculatorViewModel = viewModel(
        factory = simpleFactory {
            CalculatorViewModel(
                settingsRepository = container.settingsRepository,
                mealPresetRepository = container.mealPresetRepository,
                doseHistoryRepository = container.doseHistoryRepository,
                voicePlayer = container.voiceAnnouncementPlayer,
                reminderScheduler = container.reminderScheduler,
                calculateBolusUseCase = container.calculateBolusUseCase,
                calculateActiveInsulinUseCase = container.calculateActiveInsulinUseCase,
                calculateHistoryStatsUseCase = container.calculateHistoryStatsUseCase,
                computationDispatcher = container.dispatchers.default
            )
        }
    )

    val mealsViewModel: MealsViewModel = viewModel(
        factory = simpleFactory {
            MealsViewModel(
                mealPresetRepository = container.mealPresetRepository,
                settingsRepository = container.settingsRepository
            )
        }
    )

    val historyViewModel: HistoryViewModel = viewModel(
        factory = simpleFactory {
            HistoryViewModel(
                doseHistoryRepository = container.doseHistoryRepository,
                settingsRepository = container.settingsRepository,
                calculateHistoryStatsUseCase = container.calculateHistoryStatsUseCase
            )
        }
    )

    val appUpdateViewModel: AppUpdateViewModel = viewModel(
        factory = simpleFactory {
            AppUpdateViewModel(
                appUpdateRepository = container.appUpdateRepository,
                currentVersionCode = BuildConfig.VERSION_CODE
            )
        }
    )
    val updateState by appUpdateViewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        appUpdateViewModel.triggerStartupAutoCheckIfNeeded()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MonkeyMiniAvatar(size = 24.dp)
                            Text(
                                text = "MonoGluco",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            val next = if (isDark) AppThemeMode.LIGHT else AppThemeMode.DARK
                            settingsViewModel.setThemeMode(next)
                        }
                    ) {
                        Icon(
                            imageVector = if (isDark) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = if (isDark) "Cambiar a modo claro" else "Cambiar a modo oscuro",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp
            ) {
                MonoGlucoDestination.entries.forEach { destination ->
                    NavigationBarItem(
                        selected = currentRoute == destination.route,
                        onClick = {
                            navController.navigate(destination.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(destination.icon, contentDescription = destination.label) },
                        label = { Text(destination.label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
        ) {
            AnimatedVisibility(
                visible = updateState.showBanner && updateState.availableUpdate != null,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                updateState.availableUpdate?.let { update ->
                    UpdateAvailableBanner(
                        update = update,
                        onOpenDialog = appUpdateViewModel::openUpdateDialog,
                        onDismissForSession = appUpdateViewModel::dismissBannerForSession
                    )
                }
            }
            NavHost(
                navController = navController,
                startDestination = MonoGlucoDestination.CALCULATOR.route,
                modifier = Modifier.weight(1f)
            ) {
                composable(MonoGlucoDestination.CALCULATOR.route) {
                    CalculatorScreen(viewModel = calculatorViewModel)
                }
                composable(MonoGlucoDestination.MEALS.route) {
                    MealsScreen(viewModel = mealsViewModel)
                }
                composable(MonoGlucoDestination.HISTORY.route) {
                    HistoryScreen(viewModel = historyViewModel)
                }
                composable(MonoGlucoDestination.SETTINGS.route) {
                    SettingsScreen(
                        viewModel = settingsViewModel,
                        appUpdateViewModel = appUpdateViewModel
                    )
                }
            }
        }
    }

    val pendingUpdate = updateState.availableUpdate
    if (updateState.showDialog && pendingUpdate != null) {
        AppUpdateDialog(
            currentVersionName = BuildConfig.VERSION_NAME,
            update = pendingUpdate,
            downloadState = updateState.downloadState,
            onStartDownload = { appUpdateViewModel.startDownload(pendingUpdate) },
            onCancelDownload = appUpdateViewModel::cancelDownload,
            onDismiss = appUpdateViewModel::dismissDialog,
            onSkipVersion = appUpdateViewModel::skipCurrentUpdate,
            onNeedsInstallPermission = appUpdateViewModel::markNeedsInstallPermission,
            onInstallLaunched = appUpdateViewModel::markInstallLaunched,
            onInstallFailed = appUpdateViewModel::markInstallFailed
        )
    }
}

private inline fun <reified T : ViewModel> simpleFactory(
    crossinline creator: () -> T
): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <VM : ViewModel> create(modelClass: Class<VM>): VM = creator() as VM
}
