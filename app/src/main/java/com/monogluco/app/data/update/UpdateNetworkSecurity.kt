package com.monogluco.app.data.update

import com.monogluco.app.domain.model.AppUpdateInfo
import java.net.URI
import java.security.MessageDigest
import java.util.Locale

internal object UpdateNetworkSecurity {
    const val MAX_APK_SIZE_BYTES = 50L * 1024L * 1024L
    const val MAX_JSON_SIZE_BYTES = 512 * 1024
    const val MAX_MANIFEST_SIZE_BYTES = 64 * 1024
    const val MAX_REDIRECTS = 5
    const val MANIFEST_ASSET_NAME = "update-manifest.json"

    val ALLOWED_HOSTS = setOf(
        "api.github.com",
        "github.com",
        "objects.githubusercontent.com",
        "release-assets.githubusercontent.com",
        "github-releases.githubusercontent.com"
    )

    private val SHA256_HEX_REGEX = Regex("^[0-9a-fA-F]{64}$")
    private val UNSAFE_FILE_CHARS_REGEX = Regex("[^a-zA-Z0-9._-]")

    fun isAllowedHttpsUrl(rawUrl: String): Boolean {
        if (rawUrl.isBlank()) return false
        val uri = runCatching { URI(rawUrl.trim()) }.getOrNull() ?: return false
        val scheme = uri.scheme?.lowercase(Locale.US) ?: return false
        val host = uri.host?.lowercase(Locale.US) ?: return false
        if (scheme != "https") return false
        if (host !in ALLOWED_HOSTS) return false
        if (uri.userInfo != null) return false
        if (uri.port != -1 && uri.port != 443) return false
        return true
    }

    fun isValidSha256Hex(hash: String): Boolean = SHA256_HEX_REGEX.matches(hash.trim())

    fun hashesMatchConstantTime(expectedHex: String, actualHex: String): Boolean {
        val normalizedExpected = expectedHex.trim().lowercase(Locale.US)
        val normalizedActual = actualHex.trim().lowercase(Locale.US)
        if (!isValidSha256Hex(normalizedExpected) || !isValidSha256Hex(normalizedActual)) {
            return false
        }
        return MessageDigest.isEqual(
            normalizedExpected.toByteArray(Charsets.US_ASCII),
            normalizedActual.toByteArray(Charsets.US_ASCII)
        )
    }

    fun sanitizeVersionForFileName(versionName: String): String {
        val cleaned = versionName.trim().replace(UNSAFE_FILE_CHARS_REGEX, "")
        return cleaned.trim('.').take(32).ifEmpty { "latest" }
    }

    fun parseReleaseToUpdateInfo(
        release: GitHubReleaseDto,
        manifest: UpdateManifestDto?,
        currentVersionCode: Int
    ): AppUpdateInfo? {
        if (release.draft || release.prerelease) return null
        if (manifest == null) return null
        if (manifest.versionCode <= currentVersionCode) return null
        val normalizedManifestHash = manifest.apkSha256.trim().lowercase(Locale.US)
        if (!isValidSha256Hex(normalizedManifestHash)) return null

        val apkAsset = release.assets.firstOrNull { asset ->
            asset.name == manifest.apkFileName && asset.name.endsWith(".apk", ignoreCase = true)
        } ?: release.assets.firstOrNull { asset ->
            asset.name.endsWith(".apk", ignoreCase = true)
        } ?: return null

        if (!isAllowedHttpsUrl(apkAsset.browser_download_url)) return null

        val resolvedSize = if (apkAsset.size > 0L) apkAsset.size else manifest.apkSizeBytes
        if (resolvedSize !in 1L..MAX_APK_SIZE_BYTES) return null

        val digestHeader = apkAsset.digest?.trim()
        if (!digestHeader.isNullOrEmpty() && digestHeader.startsWith("sha256:", ignoreCase = true)) {
            val assetHash = digestHeader.substringAfter(':').trim()
            if (!hashesMatchConstantTime(normalizedManifestHash, assetHash)) {
                return null
            }
        }

        val cleanNotes = manifest.releaseNotes
            .ifBlank { release.body.orEmpty() }
            .trim()
            .take(2000)

        return AppUpdateInfo(
            versionCode = manifest.versionCode,
            versionName = manifest.versionName.trim().ifEmpty { release.tag_name.removePrefix("v") },
            releaseNotes = cleanNotes,
            apkDownloadUrl = apkAsset.browser_download_url.trim(),
            apkSha256 = normalizedManifestHash,
            apkSizeBytes = resolvedSize,
            publishedAt = release.published_at.orEmpty()
        )
    }
}
