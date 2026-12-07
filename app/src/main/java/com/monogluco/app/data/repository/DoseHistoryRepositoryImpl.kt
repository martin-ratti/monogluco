package com.monogluco.app.data.repository

import com.monogluco.app.data.local.MonoGlucoDataStore
import com.monogluco.app.data.local.toDomain
import com.monogluco.app.data.local.toDto
import com.monogluco.app.domain.model.DoseRecord
import com.monogluco.app.domain.repository.DoseHistoryRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map

class DoseHistoryRepositoryImpl(
    private val dataStore: MonoGlucoDataStore,
    private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default
) : DoseHistoryRepository {

    override fun observeHistory(): Flow<List<DoseRecord>> =
        dataStore.observeHistory()
            .map { list ->
                list.map { it.toDomain() }.sortedByDescending { it.timestampEpochMillis }
            }
            .flowOn(defaultDispatcher)

    override suspend fun addRecord(record: DoseRecord) {
        dataStore.updateHistory { current ->
            buildList(capacity = minOf(current.size + 1, MAX_STORED_RECORDS)) {
                add(record.toDto())
                addAll(current.take(MAX_STORED_RECORDS - 1))
            }
        }
    }

    override suspend fun deleteRecord(id: String) {
        dataStore.updateHistory { current ->
            current.filterNot { it.id == id }
        }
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
