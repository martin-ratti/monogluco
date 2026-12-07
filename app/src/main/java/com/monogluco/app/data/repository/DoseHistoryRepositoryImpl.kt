package com.monogluco.app.data.repository

import com.monogluco.app.data.local.MonoGlucoDataStore
import com.monogluco.app.data.local.toDomain
import com.monogluco.app.data.local.toDto
import com.monogluco.app.domain.model.DoseRecord
import com.monogluco.app.domain.repository.DoseHistoryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class DoseHistoryRepositoryImpl(
    private val dataStore: MonoGlucoDataStore
) : DoseHistoryRepository {

    override fun observeHistory(): Flow<List<DoseRecord>> =
        dataStore.observeHistory().map { list ->
            list.map { it.toDomain() }.sortedByDescending { it.timestampEpochMillis }
        }

    override suspend fun addRecord(record: DoseRecord) {
        val current = dataStore.observeHistory().first().toMutableList()
        current.add(0, record.toDto())
        dataStore.saveHistory(current.take(MAX_STORED_RECORDS))
    }

    override suspend fun deleteRecord(id: String) {
        val updated = dataStore.observeHistory().first().filterNot { it.id == id }
        dataStore.saveHistory(updated)
    }

    override fun observeLastBasalTimestamp(): Flow<Long?> =
        dataStore.observeLastBasalTimestamp()

    override suspend fun markBasalAppliedToday(epochMillis: Long) {
        dataStore.saveLastBasalTimestamp(epochMillis)
    }

    override suspend fun clearBasalToday() {
        dataStore.saveLastBasalTimestamp(null)
    }

    private companion object {
        const val MAX_STORED_RECORDS = 500
    }
}
