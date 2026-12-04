package com.rahuldebnath.hypershield.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.rahuldebnath.hypershield.hardware.DeviceHardwareInfo
import com.rahuldebnath.hypershield.hardware.SystemSettingsNavigator
import com.rahuldebnath.hypershield.ui.UpdateDownloadState
import com.rahuldebnath.hypershield.ui.components.ObsidianCard
import com.rahuldebnath.hypershield.ui.components.StatusPill
import com.rahuldebnath.hypershield.ui.theme.HyperAmber
import com.rahuldebnath.hypershield.ui.theme.HyperCyan
import com.rahuldebnath.hypershield.ui.theme.HyperEmerald
import com.rahuldebnath.hypershield.ui.theme.HyperRed
import com.rahuldebnath.hypershield.ui.theme.JetBrainsMonoFontFamily
import com.rahuldebnath.hypershield.ui.theme.ObsidianBg
import com.rahuldebnath.hypershield.ui.theme.ObsidianBorder
import com.rahuldebnath.hypershield.ui.theme.ObsidianCardElevated
import com.rahuldebnath.hypershield.ui.theme.TextPrimary
import com.rahuldebnath.hypershield.ui.theme.TextSecondary
import com.rahuldebnath.hypershield.updater.UpdateInfo

@Composable
fun SettingsScreen(
    deviceInfo: DeviceHardwareInfo,
    updateInfo: UpdateInfo?,
    isCheckingUpdate: Boolean,
    updateStatusMessage: String?,
    onCheckForUpdates: () -> Unit,
    onOpenUpdateDialog: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val repoUrl = "https://github.com/debnathrahul18182112-lab/HyperShield"

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Software Update Card
        item {
            val hasUpdate = updateInfo?.isUpdateAvailable == true
            ObsidianCard(
                borderColor = if (hasUpdate) HyperCyan.copy(alpha = 0.55f) else ObsidianBorder,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdate,
                            contentDescription = "App Updates",
                            tint = HyperCyan,
                            modifier = Modifier.size(24.dp),
                        )
                        Column {
                            Text(
                                text = "GitHub Release Updater",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "Installed: v${BuildConfig.VERSION_NAME} (Code ${BuildConfig.VERSION_CODE})",
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = TextSecondary,
                            )
                        }
                    }
                    StatusPill(
                        text = if (hasUpdate) "v${updateInfo.latestVersion} NEW" else "UP TO DATE",
                        accentColor = if (hasUpdate) HyperCyan else HyperEmerald,
                    )
                }

                if (!updateStatusMessage.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = updateStatusMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (hasUpdate) HyperCyan else TextSecondary,
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = onCheckForUpdates,
                        enabled = !isCheckingUpdate,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("check_updates_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = HyperCyan,
                            contentColor = Color(0xFF001F24),
                        ),
                    ) {
                        if (isCheckingUpdate) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = Color(0xFF001F24),
                                strokeWidth = 2.dp,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Checking...", fontWeight = FontWeight.Bold)
                        } else {
                            Text("Check for Updates", fontWeight = FontWeight.Bold)
                        }
                    }

                    if (hasUpdate) {
                        OutlinedButton(
                            onClick = onOpenUpdateDialog,
                            modifier = Modifier.height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, HyperCyan),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = "View Update",
                                tint = HyperCyan,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("View", color = HyperCyan)
                        }
                    }
                }
            }
        }

        // About HyperShield Card
        item {
            ObsidianCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = "About HyperShield",
                        tint = HyperEmerald,
                        modifier = Modifier.size(22.dp),
                    )
                    Text(
                        text = "About HyperShield",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                SettingsInfoRow("Application ID", BuildConfig.APPLICATION_ID)
                Spacer(modifier = Modifier.height(8.dp))
                SettingsInfoRow("Version", "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
                Spacer(modifier = Modifier.height(8.dp))
                SettingsInfoRow("Detected Device", deviceInfo.deviceName)
                Spacer(modifier = Modifier.height(8.dp))
                SettingsInfoRow("Display Refresh", "${deviceInfo.refreshRateHz} Hz")
                Spacer(modifier = Modifier.height(8.dp))
                SettingsInfoRow("Platform", deviceInfo.androidVersion)

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedButton(
                    onClick = { SystemSettingsNavigator.openUrl(context, repoUrl) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("open_github_repo_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, ObsidianBorder),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Code,
                        contentDescription = "GitHub Repository",
                        tint = HyperCyan,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Open GitHub Repository", color = TextPrimary)
                }
            }
        }

        // Developer & Credits Card
        item {
            val developerGithubUrl = "https://github.com/debnathrahul18182112-lab"
            ObsidianCard(borderColor = HyperCyan.copy(alpha = 0.3f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(HyperCyan.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = "Developer & Credits",
                            tint = HyperCyan,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Developer & Credits",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary,
                        )
                        Text(
                            text = "Built by Rahul Debnath",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        StatusPill(
                            text = "Independent Android Developer",
                            accentColor = HyperCyan,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedButton(
                    onClick = { SystemSettingsNavigator.openUrl(context, developerGithubUrl) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("open_developer_github_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, HyperCyan.copy(alpha = 0.55f)),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Code,
                        contentDescription = "Rahul Debnath GitHub",
                        tint = HyperCyan,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "GitHub • @debnathrahul18182112-lab",
                        color = HyperCyan,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Crafted with ❤️ by Rahul Debnath • HyperShield",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun SettingsInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
            color = TextPrimary,
        )
    }
}

@Composable
fun UpdateAvailableDialog(
    updateInfo: UpdateInfo,
    downloadState: UpdateDownloadState,
    onDismiss: () -> Unit,
    onDownloadAndInstallClick: () -> Unit,
    onRetryInstallClick: () -> Unit,
    onOpenOnGithubClick: () -> Unit,
) {
    val isDownloading = downloadState is UpdateDownloadState.Downloading

    AlertDialog(
        onDismissRequest = { if (!isDownloading) onDismiss() },
        containerColor = ObsidianCardElevated,
        icon = {
            Icon(
                imageVector = Icons.Rounded.SystemUpdate,
                contentDescription = "Update Available",
                tint = HyperCyan,
                modifier = Modifier.size(30.dp),
            )
        },
        title = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = stringResource(R.string.update_available_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                )
                Spacer(modifier = Modifier.height(4.dp))
                StatusPill(
                    text = if (updateInfo.latestVersionCode > 0) {
                        "v${updateInfo.latestVersion} (Build ${updateInfo.latestVersionCode})"
                    } else {
                        "v${updateInfo.latestVersion}"
                    },
                    accentColor = HyperCyan,
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = updateInfo.releaseNotes,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = HyperEmerald.copy(alpha = 0.13f),
                    border = BorderStroke(1.dp, HyperEmerald.copy(alpha = 0.35f)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "In-place update",
                            tint = HyperEmerald,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = stringResource(R.string.update_in_place_note),
                            style = MaterialTheme.typography.labelMedium,
                            color = HyperEmerald,
                        )
                    }
                }

                when (downloadState) {
                    is UpdateDownloadState.Idle -> Unit
                    is UpdateDownloadState.Downloading -> {
                        val percent = downloadState.progressPercent
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Downloading update APK...",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = HyperCyan,
                                )
                                Text(
                                    text = if (percent >= 0) "$percent%" else "...",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = HyperCyan,
                                )
                            }
                            if (percent >= 0) {
                                LinearProgressIndicator(
                                    progress = { (percent / 100f).coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(50)),
                                    color = HyperCyan,
                                    trackColor = ObsidianBorder,
                                    strokeCap = StrokeCap.Round,
                                )
                            } else {
                                LinearProgressIndicator(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(50)),
                                    color = HyperCyan,
                                    trackColor = ObsidianBorder,
                                    strokeCap = StrokeCap.Round,
                                )
                            }
                        }
                    }
                    is UpdateDownloadState.ReadyToInstall -> {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = HyperAmber.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, HyperAmber.copy(alpha = 0.4f)),
                        ) {
                            Text(
                                text = if (downloadState.needsInstallPermission) {
                                    "Allow 'Install unknown apps' for HyperShield, then tap 'Tap Install Again'."
                                } else {
                                    "Download complete (100%). Tap below if the Android installer did not open."
                                },
                                modifier = Modifier.padding(10.dp),
                                style = MaterialTheme.typography.bodySmall,
                                color = HyperAmber,
                            )
                        }
                    }
                    is UpdateDownloadState.Error -> {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = HyperRed.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, HyperRed.copy(alpha = 0.4f)),
                        ) {
                            Text(
                                text = downloadState.message,
                                modifier = Modifier.padding(10.dp),
                                style = MaterialTheme.typography.bodySmall,
                                color = HyperRed,
                            )
                        }
                    }
                }

                // Secondary fallback button to open GitHub release page
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(
                        onClick = onOpenOnGithubClick,
                        enabled = !isDownloading,
                        modifier = Modifier.testTag("open_on_github_fallback_button"),
                    ) {
                        Text(
                            text = stringResource(R.string.open_on_github),
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary,
                        )
                    }
                }
            }
        },
        confirmButton = {
            when (downloadState) {
                is UpdateDownloadState.Downloading -> {
                    Button(
                        onClick = {},
                        enabled = false,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = HyperCyan,
                            contentColor = Color(0xFF001F24),
                        ),
                    ) {
                        val label = if (downloadState.progressPercent >= 0) {
                            "Downloading ${downloadState.progressPercent}%"
                        } else {
                            "Downloading..."
                        }
                        Text(text = label, fontWeight = FontWeight.Bold)
                    }
                }
                is UpdateDownloadState.ReadyToInstall -> {
                    Button(
                        onClick = onRetryInstallClick,
                        modifier = Modifier.testTag("tap_install_again_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = HyperEmerald,
                            contentColor = Color(0xFF002116),
                        ),
                    ) {
                        Text(
                            text = stringResource(R.string.tap_install_again),
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                is UpdateDownloadState.Idle,
                is UpdateDownloadState.Error -> {
                    Button(
                        onClick = onDownloadAndInstallClick,
                        modifier = Modifier.testTag("download_install_update_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = HyperCyan,
                            contentColor = Color(0xFF001F24),
                        ),
                    ) {
                        Text(
                            text = stringResource(R.string.download_install_update),
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isDownloading,
            ) {
                Text("Later", color = TextSecondary)
            }
        },
    )
}
