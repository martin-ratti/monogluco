package com.monogluco.app.data.repository

import com.monogluco.app.data.local.MonoGlucoDataStore
import com.monogluco.app.data.local.toDomain
import com.monogluco.app.data.local.toDto
import com.monogluco.app.domain.model.InsulinParameters
import com.monogluco.app.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class SettingsRepositoryImpl(
    private val dataStore: MonoGlucoDataStore,
    private val onDataChanged: () -> Unit = {}
) : SettingsRepository {

    override fun observeParameters(): Flow<InsulinParameters> =
        dataStore.observeParameters().map { it.toDomain() }

    override suspend fun updateParameters(params: InsulinParameters) {
        dataStore.saveParameters(params.toDto())
        onDataChanged()
    }
}
