package com.monogluco.app.domain.repository

import com.monogluco.app.domain.model.InsulinParameters
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    fun observeParameters(): Flow<InsulinParameters>
    suspend fun updateParameters(params: InsulinParameters)
}
