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

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val dataStore = MonoGlucoDataStore(appContext)

    val settingsRepository: SettingsRepository = SettingsRepositoryImpl(dataStore)
    val mealPresetRepository: MealPresetRepository = MealPresetRepositoryImpl(dataStore)
    val doseHistoryRepository: DoseHistoryRepository = DoseHistoryRepositoryImpl(dataStore)
    val voiceAnnouncementPlayer: VoiceAnnouncementPlayer = NoOpVoicePlayer()
    val reminderScheduler: ReminderScheduler = AlarmReminderScheduler(appContext)

    val calculateBolusUseCase = CalculateBolusUseCase()
    val calculateActiveInsulinUseCase = CalculateActiveInsulinUseCase()
    val calculateHistoryStatsUseCase = CalculateHistoryStatsUseCase()
}
