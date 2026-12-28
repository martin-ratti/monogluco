package com.monogluco.app.data.local

import com.monogluco.app.domain.model.DoseRecord
import com.monogluco.app.domain.model.InsulinParameters
import com.monogluco.app.domain.model.MealPreset
import com.monogluco.app.domain.repository.DoseHistoryRepository
import com.monogluco.app.domain.repository.MealPresetRepository
import com.monogluco.app.presentation.calculator.FakeReminderScheduler
import com.monogluco.app.presentation.calculator.FakeSettingsRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MonoGlucoBackupManagerSecurityTest {

    private val json = Json { encodeDefaults = true }

    private fun createManager(
        settingsRepo: FakeSettingsRepository = FakeSettingsRepository(),
        mealsRepo: FakeMealPresetRepo = FakeMealPresetRepo(),
        historyRepo: FakeDoseHistoryRepo = FakeDoseHistoryRepo()
    ) = MonoGlucoBackupManager(
        settingsRepository = settingsRepo,
        mealPresetRepository = mealsRepo,
        doseHistoryRepository = historyRepo,
        reminderScheduler = FakeReminderScheduler(),
        ioDispatcher = UnconfinedTestDispatcher()
    )

    @Test
    fun `importBackupJson rejects oversized payload`() = runTest {
        val manager = createManager()
        val huge = " ".repeat(5 * 1024 * 1024 + 10)
        val result = manager.importBackupJson(huge)
        assertTrue(result.isFailure)
    }

    @Test
    fun `importBackupJson rejects unsupported backup version`() = runTest {
        val manager = createManager()
        val payload = MonoGlucoBackupPayload(
            version = 99,
            exportedAtEpochMillis = 1000L,
            parameters = InsulinParametersDto(),
            meals = emptyList(),
            history = emptyList()
        )
        val result = manager.importBackupJson(json.encodeToString(payload))
        assertTrue(result.isFailure)
    }

    @Test
    fun `importBackupJson sanitizes patientName, meals and history bounds`() = runTest {
        val settingsRepo = FakeSettingsRepository()
        val mealsRepo = FakeMealPresetRepo()
        val historyRepo = FakeDoseHistoryRepo()
        val manager = createManager(settingsRepo, mealsRepo, historyRepo)

        val payload = MonoGlucoBackupPayload(
            version = 1,
            exportedAtEpochMillis = 1000L,
            parameters = InsulinParametersDto(
                patientName = "  " + "X".repeat(90) + "  ",
                maxSafeDoseUnits = 999.0,
                activeInsulinDurationHours = 0.5
            ),
            meals = listOf(
                MealPresetDto(id = " ", name = "   ", emoji = "🍕"),
                MealPresetDto(
                    id = " ",
                    name = "  " + "M".repeat(120),
                    emoji = "1234567890",
                    insulinUnits = -5.0,
                    carbsGrams = 99999,
                    smallExample = "S".repeat(200)
                )
            ),
            history = listOf(
                DoseRecordDto(
                    id = " ",
                    timestampEpochMillis = 1000L,
                    glucoseMgDl = 5000,
                    mealSummary = "C".repeat(300),
                    correctionUnits = -2.0,
                    mealUnits = 999.0,
                    appliedUnits = 500.0,
                    note = "N".repeat(700)
                )
            )
        )

        val result = manager.importBackupJson(json.encodeToString(payload))
        assertTrue(result.isSuccess)
        assertEquals(1, result.getOrNull())

        assertEquals(60, settingsRepo.state.value.patientName.length)
        assertEquals(40.0, settingsRepo.state.value.maxSafeDoseUnits, 0.001)
        assertEquals(2.0, settingsRepo.state.value.activeInsulinDurationHours, 0.001)

        val meals = mealsRepo.meals.value
        assertEquals(1, meals.size)
        assertTrue(meals[0].id.isNotBlank())
        assertEquals(80, meals[0].name.length)
        assertEquals(8, meals[0].emoji.length)
        assertEquals(0.0, meals[0].insulinUnits, 0.001)
        assertEquals(1000, meals[0].carbsGrams)
        assertEquals(120, meals[0].smallExample.length)

        val rec = historyRepo.records.value.single()
        assertTrue(rec.id.isNotBlank())
        assertEquals(1500, rec.glucoseMgDl)
        assertEquals(200, rec.mealSummary.length)
        assertEquals(0.0, rec.correctionUnits, 0.001)
        assertEquals(100.0, rec.mealUnits, 0.001)
        assertEquals(100.0, rec.appliedUnits, 0.001)
        assertEquals(500, rec.note.length)
    }

    @Test
    fun `export and import round-trip preserves valid data`() = runTest {
        val originalSettings = FakeSettingsRepository(
            InsulinParameters(patientName = "Mora", targetGlucoseMgDl = 120, hasCompletedOnboarding = true)
        )
        val originalMeals = FakeMealPresetRepo(
            listOf(MealPreset(id = "m1", name = "Pasta", emoji = "🍝", carbsGrams = 50))
        )
        val originalHistory = FakeDoseHistoryRepo(
            listOf(
                DoseRecord(
                    id = "r1",
                    timestampEpochMillis = 1_700_000_000_000L,
                    glucoseMgDl = 145,
                    mealSummary = "Pasta mediana",
                    correctionUnits = 0.5,
                    mealUnits = 3.0,
                    appliedUnits = 3.5,
                    note = "Todo bien"
                )
            )
        )
        val exported = createManager(originalSettings, originalMeals, originalHistory).exportBackupJson()

        val targetSettings = FakeSettingsRepository()
        val targetMeals = FakeMealPresetRepo()
        val targetHistory = FakeDoseHistoryRepo()
        val importResult = createManager(targetSettings, targetMeals, targetHistory).importBackupJson(exported)

        assertTrue(importResult.isSuccess)
        assertEquals("Mora", targetSettings.state.value.patientName)
        assertEquals(120, targetSettings.state.value.targetGlucoseMgDl)
        assertEquals("Pasta", targetMeals.meals.value.single().name)
        assertEquals(145, targetHistory.records.value.single().glucoseMgDl)
    }

    private class FakeMealPresetRepo(initial: List<MealPreset> = emptyList()) : MealPresetRepository {
        val meals = MutableStateFlow(initial)
        override fun observeMeals(): Flow<List<MealPreset>> = meals
        override suspend fun upsertMeal(meal: MealPreset) {
            meals.value = meals.value.filterNot { it.id == meal.id } + meal
        }
        override suspend fun deleteMeal(id: String) {
            meals.value = meals.value.filterNot { it.id == id }
        }
        override suspend fun replaceAllMeals(meals: List<MealPreset>) {
            this.meals.value = meals
        }
        override suspend fun restoreDefaultMeals() {}
    }

    private class FakeDoseHistoryRepo(initial: List<DoseRecord> = emptyList()) : DoseHistoryRepository {
        val records = MutableStateFlow(initial)
        val lastBasal = MutableStateFlow<Long?>(null)
        val hypoEnd = MutableStateFlow<Long?>(null)
        val splitDose = MutableStateFlow<com.monogluco.app.domain.model.PendingSplitDose?>(null)
        override fun observeHistory(): Flow<List<DoseRecord>> = records
        override suspend fun addRecord(record: DoseRecord) {
            records.value = listOf(record) + records.value
        }
        override suspend fun updateRecord(record: DoseRecord) {
            records.value = records.value.map { if (it.id == record.id) record else it }
        }
        override suspend fun deleteRecord(id: String) {
            records.value = records.value.filterNot { it.id == id }
        }
        override suspend fun replaceAllRecords(records: List<DoseRecord>) {
            this.records.value = records
        }
        override fun observeLastBasalTimestamp(): Flow<Long?> = lastBasal
        override suspend fun markBasalAppliedToday(epochMillis: Long) {
            lastBasal.value = epochMillis
        }
        override suspend fun clearBasalToday() {
            lastBasal.value = null
        }
        override fun observeHypoTimerEndMillis(): Flow<Long?> = hypoEnd
        override suspend fun setHypoTimerEndMillis(epochMillis: Long?) {
            hypoEnd.value = epochMillis
        }
        override fun observePendingSplitDose(): Flow<com.monogluco.app.domain.model.PendingSplitDose?> = splitDose
        override suspend fun setPendingSplitDose(pending: com.monogluco.app.domain.model.PendingSplitDose?) {
            splitDose.value = pending
        }
    }
}
