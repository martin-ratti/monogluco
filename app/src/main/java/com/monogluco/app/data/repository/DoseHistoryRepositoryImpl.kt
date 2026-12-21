package com.monogluco.app.data.repository

import com.monogluco.app.data.local.DoseHistoryLocalDataSource
import com.monogluco.app.data.local.MonoGlucoDataStore
import com.monogluco.app.data.local.toDomain
import com.monogluco.app.data.local.toDto
import com.monogluco.app.domain.model.DoseRecord
import com.monogluco.app.domain.model.PendingSplitDose
import com.monogluco.app.domain.repository.DoseHistoryRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map

class DoseHistoryRepositoryImpl(
    private val localHistorySource: DoseHistoryLocalDataSource,
    private val dataStore: MonoGlucoDataStore,
    private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val onDataChanged: () -> Unit = {}
) : DoseHistoryRepository {

    override fun observeHistory(): Flow<List<DoseRecord>> =
        localHistorySource.observeAllRecords()
            .map { list ->
                list.map { it.toDomain() }.sortedByDescending { it.timestampEpochMillis }
            }
            .flowOn(defaultDispatcher)

    override suspend fun addRecord(record: DoseRecord) {
        localHistorySource.upsertRecord(record.toDto())
        onDataChanged()
    }

    override suspend fun updateRecord(record: DoseRecord) {
        localHistorySource.upsertRecord(record.toDto())
        onDataChanged()
    }

    override suspend fun replaceAllRecords(records: List<DoseRecord>) {
        localHistorySource.replaceAllRecords(records.map { it.toDto() })
        onDataChanged()
    }

    override suspend fun deleteRecord(id: String) {
        localHistorySource.deleteRecord(id)
        onDataChanged()
    }

    override fun observeLastBasalTimestamp(): Flow<Long?> =
        dataStore.observeLastBasalTimestamp()

    override suspend fun markBasalAppliedToday(epochMillis: Long) {
        dataStore.saveLastBasalTimestamp(epochMillis)
        onDataChanged()
    }

    override suspend fun clearBasalToday() {
        dataStore.saveLastBasalTimestamp(null)
        onDataChanged()
    }

    override fun observeHypoTimerEndMillis(): Flow<Long?> =
        dataStore.observeHypoTimerEndMillis()

    override suspend fun setHypoTimerEndMillis(epochMillis: Long?) {
        dataStore.saveHypoTimerEndMillis(epochMillis)
    }

    override fun observePendingSplitDose(): Flow<PendingSplitDose?> =
        dataStore.observePendingSplitDose()
            .map { dto -> dto?.toDomain() }

    override suspend fun setPendingSplitDose(pending: PendingSplitDose?) {
        dataStore.savePendingSplitDose(pending?.toDto())
    }
}
