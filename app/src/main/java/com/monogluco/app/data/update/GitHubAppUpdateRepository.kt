package com.monogluco.app.data.update

import android.content.Context
import com.monogluco.app.data.local.MonoGlucoDataStore
import com.monogluco.app.domain.model.ApkDownloadProgress
import com.monogluco.app.domain.model.AppUpdateInfo
import com.monogluco.app.domain.model.UpdateCheckPolicy
import com.monogluco.app.domain.model.UpdateCheckResult
import com.monogluco.app.domain.repository.AppUpdateRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.security.MessageDigest
import javax.net.ssl.HttpsURLConnection

class GitHubAppUpdateRepository(
    context: Context,
    private val dataStore: MonoGlucoDataStore,
    private val networkChecker: NetworkStateChecker,
    private val repoOwner: String,
    private val repoName: String,
    private val currentVersionName: String,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : AppUpdateRepository {

    private val appContext = context.applicationContext
    private val updatesDir: File
        get() = File(appContext.cacheDir, UPDATES_DIR_NAME)

    private val json = Json {
        ignoreUnknownKeys = true
    }

    override suspend fun checkForUpdate(
        currentVersionCode: Int,
        policy: UpdateCheckPolicy
    ): UpdateCheckResult = withContext(ioDispatcher) {
        if (policy == UpdateCheckPolicy.WIFI_ONLY && !networkChecker.isWifiConnected()) {
            return@withContext UpdateCheckResult.SkippedNoWifi
        }
        if (!networkChecker.isInternetAvailable()) {
            return@withContext UpdateCheckResult.Offline
        }

        val releaseUrl = "https://api.github.com/repos/$repoOwner/$repoName/releases/latest"
        try {
            val releaseResponse = openSecureHttpsConnection(
                initialUrl = releaseUrl,
                connectTimeoutMs = CHECK_CONNECT_TIMEOUT_MS,
                readTimeoutMs = CHECK_READ_TIMEOUT_MS,
                acceptHeader = "application/vnd.github+json"
            ) ?: return@withContext UpdateCheckResult.Error("No se pudo conectar de forma segura a GitHub.")

            val releaseJson = try {
                val status = releaseResponse.responseCode
                if (status == HttpURLConnection.HTTP_NOT_FOUND) {
                    return@withContext UpdateCheckResult.UpToDate
                }
                if (status !in 200..299) {
                    return@withContext UpdateCheckResult.Error("No se pudo consultar actualizaciones (HTTP $status).")
                }
                readBoundedUtf8(releaseResponse, UpdateNetworkSecurity.MAX_JSON_SIZE_BYTES)
            } finally {
                releaseResponse.disconnect()
            }

            val release = json.decodeFromString<GitHubReleaseDto>(releaseJson)
            val manifestAsset = release.assets.firstOrNull { it.name == UpdateNetworkSecurity.MANIFEST_ASSET_NAME }
                ?: return@withContext UpdateCheckResult.UpToDate

            if (!UpdateNetworkSecurity.isAllowedHttpsUrl(manifestAsset.browser_download_url)) {
                return@withContext UpdateCheckResult.Error("La dirección del manifiesto no es válida.")
            }

            val manifestConnection = openSecureHttpsConnection(
                initialUrl = manifestAsset.browser_download_url,
                connectTimeoutMs = CHECK_CONNECT_TIMEOUT_MS,
                readTimeoutMs = CHECK_READ_TIMEOUT_MS,
                acceptHeader = "application/json, application/octet-stream"
            ) ?: return@withContext UpdateCheckResult.Error("No se pudo descargar el manifiesto de actualización.")

            val manifestJson = try {
                if (manifestConnection.responseCode !in 200..299) {
                    return@withContext UpdateCheckResult.Error("No se pudo leer el manifiesto de la versión.")
                }
                readBoundedUtf8(manifestConnection, UpdateNetworkSecurity.MAX_MANIFEST_SIZE_BYTES)
            } finally {
                manifestConnection.disconnect()
            }

            val manifest = json.decodeFromString<UpdateManifestDto>(manifestJson)
            val updateInfo = UpdateNetworkSecurity.parseReleaseToUpdateInfo(
                release = release,
                manifest = manifest,
                currentVersionCode = currentVersionCode
            )
            if (updateInfo != null) {
                UpdateCheckResult.UpdateAvailable(updateInfo)
            } else {
                UpdateCheckResult.UpToDate
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            UpdateCheckResult.Error("No se pudo verificar si hay actualizaciones ahora.")
        }
    }

    override fun downloadAndVerifyApk(update: AppUpdateInfo): Flow<ApkDownloadProgress> = flow {
        if (!UpdateNetworkSecurity.isAllowedHttpsUrl(update.apkDownloadUrl)) {
            emit(ApkDownloadProgress.Failed("La dirección de descarga no es segura."))
            return@flow
        }
        if (!UpdateNetworkSecurity.isValidSha256Hex(update.apkSha256)) {
            emit(ApkDownloadProgress.Failed("La firma de verificación de la versión no es válida."))
            return@flow
        }
        if (update.apkSizeBytes !in 1L..UpdateNetworkSecurity.MAX_APK_SIZE_BYTES) {
            emit(ApkDownloadProgress.Failed("El tamaño del archivo de actualización no es válido."))
            return@flow
        }

        val dir = updatesDir.apply { mkdirs() }
        dir.listFiles()?.forEach { file ->
            if (file.isFile) file.delete()
        }

        val partFile = File(dir, "monogluco_update.apk.part")
        val safeVersion = UpdateNetworkSecurity.sanitizeVersionForFileName(update.versionName)
        val finalFile = File(dir, "MonoGluco_v$safeVersion.apk")

        var connection: HttpsURLConnection? = null
        try {
            connection = openSecureHttpsConnection(
                initialUrl = update.apkDownloadUrl,
                connectTimeoutMs = DOWNLOAD_CONNECT_TIMEOUT_MS,
                readTimeoutMs = DOWNLOAD_READ_TIMEOUT_MS,
                acceptHeader = "application/vnd.android.package-archive, application/octet-stream"
            )
            if (connection == null) {
                emit(ApkDownloadProgress.Failed("No se pudo establecer una conexión segura para descargar."))
                return@flow
            }
            if (connection.responseCode !in 200..299) {
                emit(ApkDownloadProgress.Failed("Error al descargar el APK (HTTP ${connection.responseCode})."))
                return@flow
            }

            val contentLength = connection.contentLengthLong
            val expectedTotal = if (contentLength > 0L) contentLength else update.apkSizeBytes
            if (contentLength > UpdateNetworkSecurity.MAX_APK_SIZE_BYTES) {
                emit(ApkDownloadProgress.Failed("El archivo supera el tamaño máximo permitido."))
                return@flow
            }

            val digest = MessageDigest.getInstance("SHA-256")
            var downloaded = 0L
            var lastEmitTime = 0L
            var lastEmitBytes = 0L

            emit(ApkDownloadProgress.Downloading(0L, expectedTotal))

            connection.inputStream.use { input ->
                FileOutputStream(partFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val read = input.read(buffer)
                        if (read == -1) break
                        downloaded += read
                        if (downloaded > UpdateNetworkSecurity.MAX_APK_SIZE_BYTES) {
                            throw SecurityException("APK exceeded max allowed size")
                        }
                        digest.update(buffer, 0, read)
                        output.write(buffer, 0, read)

                        val now = System.currentTimeMillis()
                        if (now - lastEmitTime >= PROGRESS_EMIT_INTERVAL_MS ||
                            downloaded - lastEmitBytes >= PROGRESS_EMIT_BYTES_STEP
                        ) {
                            lastEmitTime = now
                            lastEmitBytes = downloaded
                            emit(ApkDownloadProgress.Downloading(downloaded, expectedTotal))
                        }
                    }
                    output.flush()
                }
            }

            emit(ApkDownloadProgress.Downloading(downloaded, maxOf(expectedTotal, downloaded)))
            emit(ApkDownloadProgress.Verifying)

            val actualSha256 = digest.digest().joinToString("") { byte -> "%02x".format(byte) }
            if (!UpdateNetworkSecurity.hashesMatchConstantTime(update.apkSha256, actualSha256)) {
                partFile.delete()
                emit(ApkDownloadProgress.Failed("No se pudo verificar la integridad del archivo. Intentá de nuevo."))
                return@flow
            }

            if (finalFile.exists()) finalFile.delete()
            if (!partFile.renameTo(finalFile)) {
                partFile.copyTo(finalFile, overwrite = true)
                partFile.delete()
            }

            emit(ApkDownloadProgress.Verified(finalFile.absolutePath))
        } catch (e: CancellationException) {
            partFile.delete()
            throw e
        } catch (_: Exception) {
            partFile.delete()
            emit(ApkDownloadProgress.Failed("Se interrumpió la descarga. Revisá tu conexión e intentá de nuevo."))
        } finally {
            connection?.disconnect()
        }
    }.flowOn(ioDispatcher)

    override fun observeSkippedVersionCode(): Flow<Int?> =
        dataStore.observeSkippedUpdateVersionCode()

    override suspend fun skipVersionCode(versionCode: Int?) {
        dataStore.saveSkippedUpdateVersionCode(versionCode)
    }

    override fun observeAutoCheckOnWifi(): Flow<Boolean> =
        dataStore.observeAutoCheckUpdatesOnWifi()

    override suspend fun setAutoCheckOnWifi(enabled: Boolean) {
        dataStore.saveAutoCheckUpdatesOnWifi(enabled)
    }

    override suspend fun cleanupCachedApks() = withContext(ioDispatcher) {
        val dir = updatesDir
        if (!dir.exists()) return@withContext
        dir.listFiles()?.forEach { file ->
            if (file.isFile) {
                file.delete()
            }
        }
    }

    private fun openSecureHttpsConnection(
        initialUrl: String,
        connectTimeoutMs: Int,
        readTimeoutMs: Int,
        acceptHeader: String
    ): HttpsURLConnection? {
        var currentUrl = initialUrl
        repeat(UpdateNetworkSecurity.MAX_REDIRECTS + 1) {
            if (!UpdateNetworkSecurity.isAllowedHttpsUrl(currentUrl)) return null
            val rawConn = URL(currentUrl).openConnection() as? HttpsURLConnection ?: return null
            rawConn.instanceFollowRedirects = false
            rawConn.connectTimeout = connectTimeoutMs
            rawConn.readTimeout = readTimeoutMs
            rawConn.requestMethod = "GET"
            rawConn.setRequestProperty("Accept", acceptHeader)
            rawConn.setRequestProperty("User-Agent", "MonoGluco-Android/$currentVersionName")
            if (URI(currentUrl).host.equals("api.github.com", ignoreCase = true)) {
                rawConn.setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
            }

            val code = rawConn.responseCode
            if (code in REDIRECT_CODES) {
                val location = rawConn.getHeaderField("Location")
                rawConn.disconnect()
                if (location.isNullOrBlank()) return null
                currentUrl = URI(currentUrl).resolve(location).toString()
            } else {
                return rawConn
            }
        }
        return null
    }

    private fun readBoundedUtf8(connection: HttpsURLConnection, maxBytes: Int): String {
        val contentLength = connection.contentLengthLong
        if (contentLength > maxBytes) {
            throw SecurityException("Response exceeds maximum allowed size")
        }
        connection.inputStream.use { input ->
            val out = ByteArrayOutputStream()
            val buffer = ByteArray(8 * 1024)
            var total = 0
            while (true) {
                val read = input.read(buffer)
                if (read == -1) break
                total += read
                if (total > maxBytes) {
                    throw SecurityException("Response exceeds maximum allowed size")
                }
                out.write(buffer, 0, read)
            }
            return out.toString(Charsets.UTF_8.name())
        }
    }

    private companion object {
        const val UPDATES_DIR_NAME = "updates"
        const val CHECK_CONNECT_TIMEOUT_MS = 6_000
        const val CHECK_READ_TIMEOUT_MS = 8_000
        const val DOWNLOAD_CONNECT_TIMEOUT_MS = 15_000
        const val DOWNLOAD_READ_TIMEOUT_MS = 30_000
        const val PROGRESS_EMIT_INTERVAL_MS = 150L
        const val PROGRESS_EMIT_BYTES_STEP = 64L * 1024L
        val REDIRECT_CODES = setOf(
            HttpURLConnection.HTTP_MOVED_PERM,
            HttpURLConnection.HTTP_MOVED_TEMP,
            HttpURLConnection.HTTP_SEE_OTHER,
            307,
            308
        )
    }
}
