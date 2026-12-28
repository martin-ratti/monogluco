package com.monogluco.app.presentation.update

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.monogluco.app.data.update.ApkInstaller
import com.monogluco.app.domain.model.AppUpdateInfo
import java.io.File
import java.util.Locale

@Composable
fun UpdateAvailableBanner(
    update: AppUpdateInfo,
    onOpenDialog: () -> Unit,
    onDismissForSession: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Default.SystemUpdate,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Nueva versión v${update.versionName} disponible",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = "No perdés tu historial ni tus ajustes",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                )
            }
            FilledTonalButton(
                onClick = onOpenDialog,
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Ver")
            }
            IconButton(
                onClick = onDismissForSession,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Cerrar aviso",
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun AppUpdateDialog(
    currentVersionName: String,
    update: AppUpdateInfo,
    downloadState: ApkDownloadUiState,
    onStartDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onDismiss: () -> Unit,
    onSkipVersion: () -> Unit,
    onNeedsInstallPermission: (String) -> Unit,
    onInstallLaunched: () -> Unit,
    onInstallFailed: (String) -> Unit
) {
    val context = LocalContext.current

    fun launchInstallerForPath(apkPath: String) {
        if (!ApkInstaller.canRequestPackageInstalls(context)) {
            onNeedsInstallPermission(apkPath)
            return
        }
        ApkInstaller.installApk(context, File(apkPath))
            .onSuccess { onInstallLaunched() }
            .onFailure { onInstallFailed("No se pudo abrir el instalador de Android.") }
    }

    LaunchedEffect(downloadState) {
        if (downloadState is ApkDownloadUiState.ReadyToInstall) {
            launchInstallerForPath(downloadState.apkPath)
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        if (downloadState is ApkDownloadUiState.NeedsInstallPermission &&
            ApkInstaller.canRequestPackageInstalls(context)
        ) {
            launchInstallerForPath(downloadState.apkPath)
        }
    }

    val isDownloadingOrVerifying = downloadState is ApkDownloadUiState.Downloading ||
        downloadState is ApkDownloadUiState.Verifying

    AlertDialog(
        onDismissRequest = { if (!isDownloadingOrVerifying) onDismiss() },
        icon = {
            Icon(
                imageVector = Icons.Default.SystemUpdate,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = "Actualización disponible",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "v$currentVersionName  →  v${update.versionName}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Tamaño: ${formatMegabytes(update.apkSizeBytes)} · Tus datos se conservan",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (update.releaseNotes.isNotBlank()) {
                    Text(
                        text = "Novedades:",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = update.releaseNotes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                when (downloadState) {
                    ApkDownloadUiState.Idle -> Unit

                    is ApkDownloadUiState.Downloading -> {
                        val ratio = if (downloadState.totalBytes > 0L) {
                            (downloadState.bytesDownloaded.toFloat() / downloadState.totalBytes.toFloat())
                                .coerceIn(0f, 1f)
                        } else {
                            0f
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            LinearProgressIndicator(
                                progress = { ratio },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = "Descargando ${formatMegabytes(downloadState.bytesDownloaded)} de ${formatMegabytes(downloadState.totalBytes)}...",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    ApkDownloadUiState.Verifying -> {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.VerifiedUser,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Verificando integridad del archivo (SHA-256)...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    is ApkDownloadUiState.ReadyToInstall -> {
                        Text(
                            text = "Verificación correcta. Abriendo el instalador de Android...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    is ApkDownloadUiState.NeedsInstallPermission -> {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Permiso necesario (solo una vez)",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "Activá «Permitir desde esta fuente» para MonoGluco. Al volver, la instalación continúa sola.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                OutlinedButton(
                                    onClick = {
                                        ApkInstaller.openUnknownSourcesSettings(context)
                                            .onFailure {
                                                onInstallFailed("No se pudo abrir la configuración de instalación.")
                                            }
                                    },
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("Abrir permiso de instalación")
                                }
                            }
                        }
                    }

                    ApkDownloadUiState.InstallLaunched -> {
                        Text(
                            text = "Tocá «Actualizar» en el cartel de Android para terminar.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    is ApkDownloadUiState.Failed -> {
                        Text(
                            text = downloadState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        },
        confirmButton = {
            when (downloadState) {
                is ApkDownloadUiState.Downloading,
                ApkDownloadUiState.Verifying -> {
                    OutlinedButton(onClick = onCancelDownload) {
                        Text("Cancelar")
                    }
                }

                is ApkDownloadUiState.ReadyToInstall -> {
                    Button(onClick = { launchInstallerForPath(downloadState.apkPath) }) {
                        Text("Instalar")
                    }
                }

                is ApkDownloadUiState.NeedsInstallPermission -> {
                    Button(
                        onClick = {
                            ApkInstaller.openUnknownSourcesSettings(context)
                                .onFailure {
                                    onInstallFailed("No se pudo abrir la configuración de instalación.")
                                }
                        }
                    ) {
                        Text("Permitir")
                    }
                }

                ApkDownloadUiState.InstallLaunched -> {
                    Button(onClick = onDismiss) {
                        Text("Listo")
                    }
                }

                ApkDownloadUiState.Idle,
                is ApkDownloadUiState.Failed -> {
                    Button(onClick = onStartDownload) {
                        Icon(
                            imageVector = Icons.Default.Download,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (downloadState is ApkDownloadUiState.Failed) "Reintentar" else "Actualizar ahora")
                    }
                }
            }
        },
        dismissButton = {
            if (!isDownloadingOrVerifying) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = onSkipVersion) {
                        Text("Saltar versión")
                    }
                    TextButton(onClick = onDismiss) {
                        Text("Más tarde")
                    }
                }
            }
        }
    )
}

private fun formatMegabytes(bytes: Long): String {
    val mb = bytes.coerceAtLeast(0L) / (1024.0 * 1024.0)
    return String.format(Locale.US, "%.1f MB", mb)
}
