package com.monogluco.app.domain.repository

import com.monogluco.app.domain.model.DoseRecord
import com.monogluco.app.domain.model.PendingSplitDose
import kotlinx.coroutines.flow.Flow

interface DoseHistoryRepository {
    fun observeHistory(): Flow<List<DoseRecord>>
    suspend fun addRecord(record: DoseRecord)
    suspend fun updateRecord(record: DoseRecord)
    suspend fun replaceAllRecords(records: List<DoseRecord>)
    suspend fun deleteRecord(id: String)
    fun observeLastBasalTimestamp(): Flow<Long?>
    suspend fun markBasalAppliedToday(epochMillis: Long)
    suspend fun clearBasalToday()
    fun observeHypoTimerEndMillis(): Flow<Long?>
    suspend fun setHypoTimerEndMillis(epochMillis: Long?)
    fun observePendingSplitDose(): Flow<PendingSplitDose?>
    suspend fun setPendingSplitDose(pending: PendingSplitDose?)
}
