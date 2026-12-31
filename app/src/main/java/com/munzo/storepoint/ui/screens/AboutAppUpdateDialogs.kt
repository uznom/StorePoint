package com.munzo.storepoint.ui.screens

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.munzo.storepoint.ui.StorePointViewModel
import com.munzo.storepoint.ui.components.*
import com.munzo.storepoint.ui.theme.ExpressiveSquiggleLinearProgress
import com.munzo.storepoint.ui.theme.ExpressiveType
import com.munzo.storepoint.ui.theme.HyperOsSquircleShape
import com.munzo.storepoint.ui.theme.HyperOsTheme
import com.munzo.storepoint.ui.theme.tabular
import com.munzo.storepoint.util.AppUpdateInfo
import com.munzo.storepoint.util.UpdateDownloadState
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text

/**
 * Dialogs for in-app OTA software updates via GitHub Releases.
 * Modularized from AboutScreen to adhere to the maintainability ceiling.
 */
@Composable
fun AboutAppUpdateDialogs(
    context: Context,
    viewModel: StorePointViewModel,
    currentVersion: String,
    updateInfo: AppUpdateInfo?,
    updateError: String?,
    downloadState: UpdateDownloadState,
    onDismiss: () -> Unit
) {
    if (updateError != null) {
        ExpressiveAlertDialog(
            onDismissRequest = onDismiss,
            icon = {
                Icon(
                    imageVector = Icons.Default.ErrorOutline,
                    contentDescription = null,
                    tint = HyperOsTheme.colorScheme.error,
                    modifier = Modifier.size(30.dp)
                )
            },
            title = { Text("Update Check Error", style = ExpressiveType.headlineSmall) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(updateError, style = HyperOsTheme.typography.bodyMedium)
                    val helpText = when {
                        updateError.contains("404") ->
                            "The release or repository was not found on GitHub. If the repository is private, ensure your access token is configured, or publish an initial release via GitHub Actions."
                        updateError.contains("401") || updateError.contains("403") ->
                            "GitHub authentication failed or rate limit exceeded. Verify your GitHub access token permissions."
                        updateError.contains("network", ignoreCase = true) || updateError.contains("connection", ignoreCase = true) ->
                            "Unable to communicate with GitHub. Verify your device's Wi-Fi or mobile data connection."
                        else ->
                            "Verify your internet connection and that GitHub is reachable."
                    }
                    Text(
                        helpText,
                        style = HyperOsTheme.typography.bodySmall,
                        color = HyperOsTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                HeroButton(
                    onClick = onDismiss,
                    text = "Dismiss"
                )
            }
        )
    } else if (updateInfo != null) {
        if (!updateInfo.isNewer) {
            ExpressiveAlertDialog(
                onDismissRequest = onDismiss,
                icon = {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = HyperOsTheme.colorScheme.primary,
                        modifier = Modifier.size(30.dp)
                    )
                },
                title = { Text("StorePoint is Up to Date", style = ExpressiveType.headlineSmall) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            "You are currently running the latest version (v$currentVersion).",
                            style = HyperOsTheme.typography.bodyMedium
                        )
                        if (updateInfo.latestVersionTag.isNotEmpty()) {
                            Text(
                                "Latest GitHub tag: ${updateInfo.latestVersionTag}",
                                style = HyperOsTheme.typography.bodySmall,
                                color = HyperOsTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                confirmButton = {
                    HeroButton(
                        onClick = onDismiss,
                        text = "Great!"
                    )
                }
            )
        } else {
            when (downloadState) {
                is UpdateDownloadState.Idle -> {
                    ExpressiveAlertDialog(
                        onDismissRequest = onDismiss,
                        adaptiveSheetOnCompact = true,
                        icon = {
                            Icon(
                                imageVector = Icons.Default.SystemUpdate,
                                contentDescription = null,
                                tint = HyperOsTheme.colorScheme.primary,
                                modifier = Modifier.size(30.dp)
                            )
                        },
                        title = {
                            Text("New Update Available", style = ExpressiveType.headlineSmall)
                        },
                        text = {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    color = HyperOsTheme.colorScheme.primaryContainer,
                                    shape = HyperOsSquircleShape(16.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(
                                                "Current: v$currentVersion",
                                                style = HyperOsTheme.typography.labelMedium,
                                                color = HyperOsTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                                            )
                                            Text(
                                                "Available: ${updateInfo.latestVersionTag}",
                                                style = ExpressiveType.titleSmall,
                                                color = HyperOsTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                        if (updateInfo.assetSize > 0) {
                                            val mb = updateInfo.assetSize / (1024.0 * 1024.0)
                                            Text(
                                                String.format(java.util.Locale.US, "%.1f MB", mb),
                                                style = ExpressiveType.labelMedium.tabular,
                                                color = HyperOsTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                    }
                                }

                                if (updateInfo.releaseNotes.isNotEmpty()) {
                                    Text(
                                        "Release Notes",
                                        style = ExpressiveType.labelLarge,
                                        color = HyperOsTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        updateInfo.releaseNotes,
                                        style = HyperOsTheme.typography.bodySmall,
                                        color = HyperOsTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        },
                        confirmButton = {
                            HeroButton(
                                onClick = {
                                    viewModel.startUpdateDownload(
                                        context = context,
                                        downloadUrl = updateInfo.downloadUrl,
                                        fileName = "StorePoint-${updateInfo.latestVersionTag}.apk"
                                    )
                                },
                                shape = CircleShape,
                                modifier = Modifier.testTag("download_update_button"),
                                icon = Icons.Default.Download,
                                text = "Download & Install"
                            )
                        },
                        dismissButton = {
                            HeroTextButton(
                                onClick = onDismiss,
                                text = "Later"
                            )
                        }
                    )
                }

                is UpdateDownloadState.Downloading -> {
                    val progress = downloadState.progress
                    val downloadedMb = downloadState.downloadedBytes / (1024.0 * 1024.0)
                    val totalMb = if (downloadState.totalBytes > 0) downloadState.totalBytes / (1024.0 * 1024.0) else 0.0

                    ExpressiveAlertDialog(
                        onDismissRequest = { /* Non dismissable while downloading */ },
                        properties = DialogProperties(
                            dismissOnBackPress = false,
                            dismissOnClickOutside = false,
                            usePlatformDefaultWidth = false
                        ),
                        icon = {
                            HeroSpinner(size = 32.dp, strokeWidth = 3.dp)
                        },
                        title = { Text("Downloading Update...", style = ExpressiveType.headlineSmall) },
                        text = {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                if (progress >= 0f) {
                                    ExpressiveSquiggleLinearProgress(
                                        progress = progress,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            String.format(java.util.Locale.US, "%.1f MB / %.1f MB", downloadedMb, totalMb),
                                            style = HyperOsTheme.typography.bodySmall.tabular
                                        )
                                        Text(
                                            String.format(java.util.Locale.US, "%.0f%%", progress * 100),
                                            style = ExpressiveType.labelMedium.tabular,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                } else {
                                    ExpressiveSquiggleLinearProgress(modifier = Modifier.fillMaxWidth())
                                    Text(
                                        String.format(java.util.Locale.US, "%.1f MB downloaded...", downloadedMb),
                                        style = HyperOsTheme.typography.bodySmall.tabular
                                    )
                                }
                            }
                        },
                        confirmButton = {}
                    )
                }

                is UpdateDownloadState.ReadyToInstall -> {
                    ExpressiveAlertDialog(
                        onDismissRequest = onDismiss,
                        icon = {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = HyperOsTheme.colorScheme.primary,
                                modifier = Modifier.size(30.dp)
                            )
                        },
                        title = { Text("Download Complete!", style = ExpressiveType.headlineSmall) },
                        text = {
                            Text(
                                "The updated APK is ready to install. Tap below to launch the Android package installer.",
                                style = HyperOsTheme.typography.bodyMedium
                            )
                        },
                        confirmButton = {
                            HeroButton(
                                onClick = {
                                    viewModel.installDownloadedApk(context, downloadState.apkFile)
                                },
                                modifier = Modifier.testTag("install_apk_button"),
                                icon = Icons.Default.SystemUpdate,
                                text = "Install Now"
                            )
                        },
                        dismissButton = {
                            HeroTextButton(
                                onClick = onDismiss,
                                text = "Close"
                            )
                        }
                    )
                }

                is UpdateDownloadState.Error -> {
                    ExpressiveAlertDialog(
                        onDismissRequest = onDismiss,
                        icon = {
                            Icon(
                                imageVector = Icons.Default.ErrorOutline,
                                contentDescription = null,
                                tint = HyperOsTheme.colorScheme.error,
                                modifier = Modifier.size(30.dp)
                            )
                        },
                        title = { Text("Download Failed", style = ExpressiveType.headlineSmall) },
                        text = {
                            Text(
                                "Error downloading APK: ${downloadState.message}",
                                style = HyperOsTheme.typography.bodyMedium
                            )
                        },
                        confirmButton = {
                            HeroButton(
                                onClick = onDismiss,
                                text = "OK"
                            )
                        }
                    )
                }
            }
        }
    }
}
