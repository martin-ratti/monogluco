package com.monogluco.app.domain.repository

import com.monogluco.app.domain.model.ApkDownloadProgress
import com.monogluco.app.domain.model.AppUpdateInfo
import com.monogluco.app.domain.model.UpdateCheckPolicy
import com.monogluco.app.domain.model.UpdateCheckResult
import kotlinx.coroutines.flow.Flow

interface AppUpdateRepository {
    suspend fun checkForUpdate(
        currentVersionCode: Int,
        policy: UpdateCheckPolicy
    ): UpdateCheckResult

    fun downloadAndVerifyApk(update: AppUpdateInfo): Flow<ApkDownloadProgress>

    fun observeSkippedVersionCode(): Flow<Int?>

    suspend fun skipVersionCode(versionCode: Int?)

    fun observeAutoCheckOnWifi(): Flow<Boolean>

    suspend fun setAutoCheckOnWifi(enabled: Boolean)

    suspend fun cleanupCachedApks()
}
