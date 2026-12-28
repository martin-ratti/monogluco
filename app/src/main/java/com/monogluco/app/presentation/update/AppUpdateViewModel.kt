package com.monogluco.app.presentation.update

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.monogluco.app.domain.model.ApkDownloadProgress
import com.monogluco.app.domain.model.AppUpdateInfo
import com.monogluco.app.domain.model.UpdateCheckPolicy
import com.monogluco.app.domain.model.UpdateCheckResult
import com.monogluco.app.domain.repository.AppUpdateRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

sealed interface ManualUpdateCheckStatus {
    data object Idle : ManualUpdateCheckStatus
    data object Checking : ManualUpdateCheckStatus
    data object UpToDate : ManualUpdateCheckStatus
    data class Available(val update: AppUpdateInfo) : ManualUpdateCheckStatus
    data object Offline : ManualUpdateCheckStatus
    data class Error(val message: String) : ManualUpdateCheckStatus
}

sealed interface ApkDownloadUiState {
    data object Idle : ApkDownloadUiState
    data class Downloading(val bytesDownloaded: Long, val totalBytes: Long) : ApkDownloadUiState
    data object Verifying : ApkDownloadUiState
    data class ReadyToInstall(val apkPath: String) : ApkDownloadUiState
    data class NeedsInstallPermission(val apkPath: String) : ApkDownloadUiState
    data object InstallLaunched : ApkDownloadUiState
    data class Failed(val message: String) : ApkDownloadUiState
}

data class AppUpdateUiState(
    val autoCheckOnWifi: Boolean = true,
    val availableUpdate: AppUpdateInfo? = null,
    val showBanner: Boolean = false,
    val showDialog: Boolean = false,
    val manualCheckStatus: ManualUpdateCheckStatus = ManualUpdateCheckStatus.Idle,
    val downloadState: ApkDownloadUiState = ApkDownloadUiState.Idle
)

class AppUpdateViewModel(
    private val appUpdateRepository: AppUpdateRepository,
    private val currentVersionCode: Int
) : ViewModel() {

    private val _uiState = MutableStateFlow(AppUpdateUiState())
    val uiState: StateFlow<AppUpdateUiState> = _uiState.asStateFlow()

    private val startupCheckTriggered = AtomicBoolean(false)
    private var downloadJob: Job? = null

    init {
        viewModelScope.launch {
            appUpdateRepository.observeAutoCheckOnWifi().collect { enabled ->
                _uiState.update { it.copy(autoCheckOnWifi = enabled) }
            }
        }
    }

    fun triggerStartupAutoCheckIfNeeded() {
        if (!startupCheckTriggered.compareAndSet(false, true)) return
        viewModelScope.launch {
            val autoEnabled = runCatching {
                appUpdateRepository.observeAutoCheckOnWifi().first()
            }.getOrDefault(true)
            if (!autoEnabled) return@launch

            val skippedVersion = runCatching {
                appUpdateRepository.observeSkippedVersionCode().first()
            }.getOrNull()

            when (val result = appUpdateRepository.checkForUpdate(currentVersionCode, UpdateCheckPolicy.WIFI_ONLY)) {
                is UpdateCheckResult.UpdateAvailable -> {
                    val isSkipped = skippedVersion != null && skippedVersion == result.update.versionCode
                    _uiState.update { state ->
                        state.copy(
                            availableUpdate = result.update,
                            showBanner = !isSkipped
                        )
                    }
                }
                UpdateCheckResult.UpToDate,
                UpdateCheckResult.SkippedNoWifi,
                UpdateCheckResult.Offline,
                is UpdateCheckResult.Error -> {
                    // Completamente silencioso: la app sigue 100% offline sin interrupciones
                }
            }
        }
    }

    fun checkManually() {
        if (_uiState.value.manualCheckStatus is ManualUpdateCheckStatus.Checking) return
        _uiState.update { it.copy(manualCheckStatus = ManualUpdateCheckStatus.Checking) }
        viewModelScope.launch {
            val result = appUpdateRepository.checkForUpdate(currentVersionCode, UpdateCheckPolicy.ANY_NETWORK)
            when (result) {
                is UpdateCheckResult.UpdateAvailable -> {
                    _uiState.update {
                        it.copy(
                            availableUpdate = result.update,
                            showBanner = true,
                            manualCheckStatus = ManualUpdateCheckStatus.Available(result.update)
                        )
                    }
                }
                UpdateCheckResult.UpToDate -> {
                    _uiState.update {
                        it.copy(
                            availableUpdate = null,
                            showBanner = false,
                            manualCheckStatus = ManualUpdateCheckStatus.UpToDate
                        )
                    }
                }
                UpdateCheckResult.Offline,
                UpdateCheckResult.SkippedNoWifi -> {
                    _uiState.update {
                        it.copy(manualCheckStatus = ManualUpdateCheckStatus.Offline)
                    }
                }
                is UpdateCheckResult.Error -> {
                    _uiState.update {
                        it.copy(manualCheckStatus = ManualUpdateCheckStatus.Error(result.message))
                    }
                }
            }
        }
    }

    fun openUpdateDialog() {
        if (_uiState.value.availableUpdate == null) return
        _uiState.update { it.copy(showDialog = true) }
    }

    fun dismissDialog() {
        val isBusy = _uiState.value.downloadState is ApkDownloadUiState.Downloading ||
            _uiState.value.downloadState is ApkDownloadUiState.Verifying
        if (isBusy) return
        _uiState.update { it.copy(showDialog = false) }
    }

    fun dismissBannerForSession() {
        _uiState.update { it.copy(showBanner = false) }
    }

    fun skipCurrentUpdate() {
        val target = _uiState.value.availableUpdate ?: return
        cancelDownloadInternal()
        _uiState.update {
            it.copy(
                showBanner = false,
                showDialog = false,
                downloadState = ApkDownloadUiState.Idle
            )
        }
        viewModelScope.launch {
            appUpdateRepository.skipVersionCode(target.versionCode)
        }
    }

    fun startDownload(update: AppUpdateInfo) {
        downloadJob?.cancel()
        _uiState.update {
            it.copy(
                showDialog = true,
                downloadState = ApkDownloadUiState.Downloading(0L, update.apkSizeBytes)
            )
        }
        downloadJob = viewModelScope.launch {
            try {
                appUpdateRepository.downloadAndVerifyApk(update).collect { progress ->
                    val next = when (progress) {
                        is ApkDownloadProgress.Downloading ->
                            ApkDownloadUiState.Downloading(progress.bytesDownloaded, progress.totalBytes)
                        ApkDownloadProgress.Verifying ->
                            ApkDownloadUiState.Verifying
                        is ApkDownloadProgress.Verified ->
                            ApkDownloadUiState.ReadyToInstall(progress.filePath)
                        is ApkDownloadProgress.Failed ->
                            ApkDownloadUiState.Failed(progress.message)
                    }
                    _uiState.update { it.copy(downloadState = next) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(downloadState = ApkDownloadUiState.Failed("No se pudo completar la descarga."))
                }
            }
        }
    }

    fun cancelDownload() {
        cancelDownloadInternal()
        _uiState.update { it.copy(downloadState = ApkDownloadUiState.Idle) }
    }

    fun markNeedsInstallPermission(apkPath: String) {
        _uiState.update { it.copy(downloadState = ApkDownloadUiState.NeedsInstallPermission(apkPath)) }
    }

    fun markInstallLaunched() {
        _uiState.update { it.copy(downloadState = ApkDownloadUiState.InstallLaunched) }
    }

    fun markInstallFailed(message: String) {
        _uiState.update { it.copy(downloadState = ApkDownloadUiState.Failed(message)) }
    }

    fun setAutoCheckOnWifi(enabled: Boolean) {
        viewModelScope.launch {
            appUpdateRepository.setAutoCheckOnWifi(enabled)
            if (enabled) {
                appUpdateRepository.skipVersionCode(null)
            }
        }
    }

    private fun cancelDownloadInternal() {
        downloadJob?.cancel()
        downloadJob = null
        viewModelScope.launch {
            appUpdateRepository.cleanupCachedApks()
        }
    }
}
