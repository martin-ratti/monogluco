package com.monogluco.app.domain.model

data class AppUpdateInfo(
    val versionCode: Int,
    val versionName: String,
    val releaseNotes: String,
    val apkDownloadUrl: String,
    val apkSha256: String,
    val apkSizeBytes: Long,
    val publishedAt: String = ""
)

enum class UpdateCheckPolicy {
    WIFI_ONLY,
    ANY_NETWORK
}

sealed interface UpdateCheckResult {
    data class UpdateAvailable(val update: AppUpdateInfo) : UpdateCheckResult
    data object UpToDate : UpdateCheckResult
    data object SkippedNoWifi : UpdateCheckResult
    data object Offline : UpdateCheckResult
    data class Error(val message: String) : UpdateCheckResult
}

sealed interface ApkDownloadProgress {
    data class Downloading(val bytesDownloaded: Long, val totalBytes: Long) : ApkDownloadProgress
    data object Verifying : ApkDownloadProgress
    data class Verified(val filePath: String) : ApkDownloadProgress
    data class Failed(val message: String) : ApkDownloadProgress
}
