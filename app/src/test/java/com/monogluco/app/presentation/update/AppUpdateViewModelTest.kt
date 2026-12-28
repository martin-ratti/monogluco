package com.monogluco.app.presentation.update

import com.monogluco.app.domain.model.ApkDownloadProgress
import com.monogluco.app.domain.model.AppUpdateInfo
import com.monogluco.app.domain.model.UpdateCheckPolicy
import com.monogluco.app.domain.model.UpdateCheckResult
import com.monogluco.app.domain.repository.AppUpdateRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AppUpdateViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private val sampleUpdate = AppUpdateInfo(
        versionCode = 7,
        versionName = "1.1.1",
        releaseNotes = "Correcciones",
        apkDownloadUrl = "https://github.com/martin-ratti/monogluco/releases/download/v1.1.1/MonoGluco-v1.1.1.apk",
        apkSha256 = "a".repeat(64),
        apkSizeBytes = 5_000_000L
    )

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `startup auto check runs only once with WIFI_ONLY and shows banner when update available`() = runTest {
        val repo = FakeAppUpdateRepository(nextCheckResult = UpdateCheckResult.UpdateAvailable(sampleUpdate))
        val viewModel = AppUpdateViewModel(repo, currentVersionCode = 6)

        viewModel.triggerStartupAutoCheckIfNeeded()
        viewModel.triggerStartupAutoCheckIfNeeded()
        advanceUntilIdle()

        assertEquals(1, repo.checkCount)
        assertEquals(UpdateCheckPolicy.WIFI_ONLY, repo.lastPolicy)
        assertEquals(sampleUpdate, viewModel.uiState.value.availableUpdate)
        assertTrue(viewModel.uiState.value.showBanner)
    }

    @Test
    fun `startup auto check stays silent when offline, no wifi, or error`() = runTest {
        listOf(
            UpdateCheckResult.Offline,
            UpdateCheckResult.SkippedNoWifi,
            UpdateCheckResult.Error("boom")
        ).forEach { result ->
            val repo = FakeAppUpdateRepository(nextCheckResult = result)
            val viewModel = AppUpdateViewModel(repo, currentVersionCode = 6)

            viewModel.triggerStartupAutoCheckIfNeeded()
            advanceUntilIdle()

            assertNull(viewModel.uiState.value.availableUpdate)
            assertFalse(viewModel.uiState.value.showBanner)
            assertEquals(ManualUpdateCheckStatus.Idle, viewModel.uiState.value.manualCheckStatus)
        }
    }

    @Test
    fun `startup auto check hides skipped version but manual check still shows it`() = runTest {
        val repo = FakeAppUpdateRepository(
            nextCheckResult = UpdateCheckResult.UpdateAvailable(sampleUpdate),
            initialSkipped = 7
        )
        val viewModel = AppUpdateViewModel(repo, currentVersionCode = 6)

        viewModel.triggerStartupAutoCheckIfNeeded()
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.showBanner)

        viewModel.checkManually()
        advanceUntilIdle()
        assertEquals(UpdateCheckPolicy.ANY_NETWORK, repo.lastPolicy)
        assertTrue(viewModel.uiState.value.showBanner)
        assertTrue(viewModel.uiState.value.manualCheckStatus is ManualUpdateCheckStatus.Available)
    }

    @Test
    fun `dismissBannerForSession hides banner without persisting skip, skipCurrentUpdate persists skip`() = runTest {
        val repo = FakeAppUpdateRepository(nextCheckResult = UpdateCheckResult.UpdateAvailable(sampleUpdate))
        val viewModel = AppUpdateViewModel(repo, currentVersionCode = 6)

        viewModel.triggerStartupAutoCheckIfNeeded()
        advanceUntilIdle()
        viewModel.dismissBannerForSession()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.showBanner)
        assertNull(repo.skippedFlow.value)

        viewModel.skipCurrentUpdate()
        advanceUntilIdle()
        assertEquals(7, repo.skippedFlow.value)
        assertFalse(viewModel.uiState.value.showDialog)
    }

    @Test
    fun `startDownload transitions through downloading, verifying and ready or failed`() = runTest {
        val repo = FakeAppUpdateRepository(
            downloadSteps = listOf(
                ApkDownloadProgress.Downloading(1_000_000L, 5_000_000L),
                ApkDownloadProgress.Verifying,
                ApkDownloadProgress.Verified("/cache/updates/MonoGluco_v1.1.1.apk")
            )
        )
        val viewModel = AppUpdateViewModel(repo, currentVersionCode = 6)

        viewModel.startDownload(sampleUpdate)
        advanceUntilIdle()

        assertEquals(
            ApkDownloadUiState.ReadyToInstall("/cache/updates/MonoGluco_v1.1.1.apk"),
            viewModel.uiState.value.downloadState
        )

        repo.downloadSteps = listOf(
            ApkDownloadProgress.Downloading(500L, 1_000L),
            ApkDownloadProgress.Verifying,
            ApkDownloadProgress.Failed("Hash inválido")
        )
        viewModel.startDownload(sampleUpdate)
        advanceUntilIdle()
        assertEquals(
            ApkDownloadUiState.Failed("Hash inválido"),
            viewModel.uiState.value.downloadState
        )
    }

    private class FakeAppUpdateRepository(
        var nextCheckResult: UpdateCheckResult = UpdateCheckResult.UpToDate,
        var downloadSteps: List<ApkDownloadProgress> = emptyList(),
        initialSkipped: Int? = null,
        initialAutoWifi: Boolean = true
    ) : AppUpdateRepository {
        val skippedFlow = MutableStateFlow(initialSkipped)
        val autoWifiFlow = MutableStateFlow(initialAutoWifi)
        var checkCount = 0
        var lastPolicy: UpdateCheckPolicy? = null
        var cleanupCount = 0

        override suspend fun checkForUpdate(
            currentVersionCode: Int,
            policy: UpdateCheckPolicy
        ): UpdateCheckResult {
            checkCount++
            lastPolicy = policy
            return nextCheckResult
        }

        override fun downloadAndVerifyApk(update: AppUpdateInfo): Flow<ApkDownloadProgress> = flow {
            downloadSteps.forEach { emit(it) }
        }

        override fun observeSkippedVersionCode(): Flow<Int?> = skippedFlow

        override suspend fun skipVersionCode(versionCode: Int?) {
            skippedFlow.value = versionCode
        }

        override fun observeAutoCheckOnWifi(): Flow<Boolean> = autoWifiFlow

        override suspend fun setAutoCheckOnWifi(enabled: Boolean) {
            autoWifiFlow.value = enabled
        }

        override suspend fun cleanupCachedApks() {
            cleanupCount++
        }
    }
}
