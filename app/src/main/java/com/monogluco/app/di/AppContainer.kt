package com.monogluco.app.di

import android.content.Context
import com.monogluco.app.data.local.MonoGlucoDataStore
import com.monogluco.app.data.notifications.AlarmReminderScheduler
import com.monogluco.app.data.repository.DoseHistoryRepositoryImpl
import com.monogluco.app.data.repository.MealPresetRepositoryImpl
import com.monogluco.app.data.repository.NoOpVoicePlayer
import com.monogluco.app.data.repository.SettingsRepositoryImpl
import com.monogluco.app.domain.repository.DoseHistoryRepository
import com.monogluco.app.domain.repository.MealPresetRepository
import com.monogluco.app.domain.repository.ReminderScheduler
import com.monogluco.app.domain.repository.SettingsRepository
import com.monogluco.app.domain.repository.VoiceAnnouncementPlayer
import com.monogluco.app.domain.usecase.CalculateActiveInsulinUseCase
import com.monogluco.app.domain.usecase.CalculateBolusUseCase
import com.monogluco.app.domain.usecase.CalculateHistoryStatsUseCase
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

data class AppDispatchers(
    val io: CoroutineDispatcher = Dispatchers.IO,
    val default: CoroutineDispatcher = Dispatchers.Default,
    val main: CoroutineDispatcher = Dispatchers.Main
)

class AppContainer(
    context: Context,
    val dispatchers: AppDispatchers = AppDispatchers()
) {
    private val appContext = context.applicationContext
    private val dataStore = MonoGlucoDataStore(appContext, dispatchers.default)

    val settingsRepository: SettingsRepository = SettingsRepositoryImpl(dataStore)
    val mealPresetRepository: MealPresetRepository = MealPresetRepositoryImpl(dataStore)
    val doseHistoryRepository: DoseHistoryRepository = DoseHistoryRepositoryImpl(dataStore, dispatchers.default)
    val voiceAnnouncementPlayer: VoiceAnnouncementPlayer = NoOpVoicePlayer()
    val reminderScheduler: ReminderScheduler = AlarmReminderScheduler(appContext)

    val calculateBolusUseCase = CalculateBolusUseCase()
    val calculateActiveInsulinUseCase = CalculateActiveInsulinUseCase()
    val calculateHistoryStatsUseCase = CalculateHistoryStatsUseCase()
}
