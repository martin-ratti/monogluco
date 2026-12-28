package com.monogluco.app.data.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateNetworkSecurityTest {

    private val validHash = "a".repeat(64)
    private val otherHash = "b".repeat(64)

    @Test
    fun `isAllowedHttpsUrl accepts official github https hosts`() {
        assertTrue(UpdateNetworkSecurity.isAllowedHttpsUrl("https://api.github.com/repos/martin-ratti/monogluco/releases/latest"))
        assertTrue(UpdateNetworkSecurity.isAllowedHttpsUrl("https://github.com/martin-ratti/monogluco/releases/download/v1.1.1/MonoGluco-v1.1.1.apk"))
        assertTrue(UpdateNetworkSecurity.isAllowedHttpsUrl("https://objects.githubusercontent.com/some/path"))
        assertTrue(UpdateNetworkSecurity.isAllowedHttpsUrl("https://release-assets.githubusercontent.com/some/path:443".replace(":443", "")))
        assertTrue(UpdateNetworkSecurity.isAllowedHttpsUrl("https://github-releases.githubusercontent.com:443/some/path"))
    }

    @Test
    fun `isAllowedHttpsUrl rejects http, foreign hosts, userInfo tricks and non-443 ports`() {
        assertFalse(UpdateNetworkSecurity.isAllowedHttpsUrl("http://github.com/martin-ratti/monogluco"))
        assertFalse(UpdateNetworkSecurity.isAllowedHttpsUrl("https://evil.example.com/MonoGluco.apk"))
        assertFalse(UpdateNetworkSecurity.isAllowedHttpsUrl("https://github.com.evil.example/MonoGluco.apk"))
        assertFalse(UpdateNetworkSecurity.isAllowedHttpsUrl("https://github.com@evil.example/MonoGluco.apk"))
        assertFalse(UpdateNetworkSecurity.isAllowedHttpsUrl("https://github.com:8443/file.apk"))
        assertFalse(UpdateNetworkSecurity.isAllowedHttpsUrl("file:///sdcard/app.apk"))
        assertFalse(UpdateNetworkSecurity.isAllowedHttpsUrl(""))
    }

    @Test
    fun `hashesMatchConstantTime validates hex format and matches case-insensitively`() {
        assertTrue(UpdateNetworkSecurity.hashesMatchConstantTime(validHash.uppercase(), validHash))
        assertFalse(UpdateNetworkSecurity.hashesMatchConstantTime(validHash, otherHash))
        assertFalse(UpdateNetworkSecurity.hashesMatchConstantTime("not-a-hash", "not-a-hash"))
        assertFalse(UpdateNetworkSecurity.hashesMatchConstantTime(validHash.dropLast(1), validHash.dropLast(1)))
    }

    @Test
    fun `sanitizeVersionForFileName strips unsafe path characters`() {
        assertEquals("1.1.1-rc1", UpdateNetworkSecurity.sanitizeVersionForFileName("1.1.1-rc1"))
        assertEquals("..1.2".trim('.'), UpdateNetworkSecurity.sanitizeVersionForFileName("../../1.2"))
        assertEquals("latest", UpdateNetworkSecurity.sanitizeVersionForFileName("///"))
    }

    @Test
    fun `parseReleaseToUpdateInfo returns update info for valid newer release`() {
        val release = GitHubReleaseDto(
            tag_name = "v1.1.1",
            body = "Mejoras de estabilidad",
            published_at = "2026-12-28T12:00:00Z",
            assets = listOf(
                GitHubAssetDto(
                    name = "MonoGluco-v1.1.1.apk",
                    size = 4_500_000L,
                    browser_download_url = "https://github.com/martin-ratti/monogluco/releases/download/v1.1.1/MonoGluco-v1.1.1.apk",
                    digest = "sha256:$validHash"
                )
            )
        )
        val manifest = UpdateManifestDto(
            versionCode = 7,
            versionName = "1.1.1",
            apkFileName = "MonoGluco-v1.1.1.apk",
            apkSha256 = validHash,
            apkSizeBytes = 4_500_000L
        )

        val result = UpdateNetworkSecurity.parseReleaseToUpdateInfo(release, manifest, currentVersionCode = 6)
        assertNotNull(result)
        assertEquals(7, result!!.versionCode)
        assertEquals("1.1.1", result.versionName)
        assertEquals("Mejoras de estabilidad", result.releaseNotes)
        assertEquals(validHash, result.apkSha256)
    }

    @Test
    fun `parseReleaseToUpdateInfo rejects older, draft, prerelease, invalid hash, oversized and mismatched digest`() {
        val baseAsset = GitHubAssetDto(
            name = "MonoGluco-v1.1.1.apk",
            size = 4_500_000L,
            browser_download_url = "https://github.com/martin-ratti/monogluco/releases/download/v1.1.1/MonoGluco-v1.1.1.apk",
            digest = "sha256:$validHash"
        )
        val baseRelease = GitHubReleaseDto(tag_name = "v1.1.1", assets = listOf(baseAsset))
        val baseManifest = UpdateManifestDto(
            versionCode = 7,
            versionName = "1.1.1",
            apkFileName = "MonoGluco-v1.1.1.apk",
            apkSha256 = validHash,
            apkSizeBytes = 4_500_000L
        )

        assertNull(UpdateNetworkSecurity.parseReleaseToUpdateInfo(baseRelease, baseManifest, currentVersionCode = 7))
        assertNull(UpdateNetworkSecurity.parseReleaseToUpdateInfo(baseRelease, baseManifest, currentVersionCode = 8))
        assertNull(UpdateNetworkSecurity.parseReleaseToUpdateInfo(baseRelease.copy(draft = true), baseManifest, 6))
        assertNull(UpdateNetworkSecurity.parseReleaseToUpdateInfo(baseRelease.copy(prerelease = true), baseManifest, 6))
        assertNull(UpdateNetworkSecurity.parseReleaseToUpdateInfo(baseRelease, baseManifest.copy(apkSha256 = "bad"), 6))
        assertNull(
            UpdateNetworkSecurity.parseReleaseToUpdateInfo(
                baseRelease.copy(assets = listOf(baseAsset.copy(size = UpdateNetworkSecurity.MAX_APK_SIZE_BYTES + 1))),
                baseManifest,
                6
            )
        )
        assertNull(
            UpdateNetworkSecurity.parseReleaseToUpdateInfo(
                baseRelease.copy(assets = listOf(baseAsset.copy(digest = "sha256:$otherHash"))),
                baseManifest,
                6
            )
        )
        assertNull(
            UpdateNetworkSecurity.parseReleaseToUpdateInfo(
                baseRelease.copy(assets = listOf(baseAsset.copy(browser_download_url = "http://github.com/a.apk"))),
                baseManifest,
                6
            )
        )
    }
}
