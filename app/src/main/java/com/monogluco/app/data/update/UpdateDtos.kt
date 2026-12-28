package com.monogluco.app.data.update

import kotlinx.serialization.Serializable

@Serializable
data class GitHubReleaseDto(
    val tag_name: String,
    val name: String? = null,
    val body: String? = null,
    val draft: Boolean = false,
    val prerelease: Boolean = false,
    val published_at: String? = null,
    val assets: List<GitHubAssetDto> = emptyList()
)

@Serializable
data class GitHubAssetDto(
    val name: String,
    val size: Long = 0L,
    val browser_download_url: String,
    val digest: String? = null
)

@Serializable
data class UpdateManifestDto(
    val versionCode: Int,
    val versionName: String,
    val apkFileName: String,
    val apkSha256: String,
    val apkSizeBytes: Long = 0L,
    val releaseNotes: String = ""
)
