package com.monogluco.app.domain.repository

import com.monogluco.app.domain.model.DoseRecord
import kotlinx.coroutines.flow.Flow

interface DoseHistoryRepository {
    fun observeHistory(): Flow<List<DoseRecord>>
    suspend fun addRecord(record: DoseRecord)
    suspend fun deleteRecord(id: String)
    fun observeLastBasalTimestamp(): Flow<Long?>
    suspend fun markBasalAppliedToday(epochMillis: Long)
    suspend fun clearBasalToday()
}
