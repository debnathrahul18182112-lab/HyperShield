package com.rahuldebnath.hypershield.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.R
import com.rahuldebnath.hypershield.hardware.DeveloperTweaksHelper
import com.rahuldebnath.hypershield.hardware.DeviceHardwareInfo
import com.rahuldebnath.hypershield.hardware.HardwareTelemetry
import com.rahuldebnath.hypershield.remote.EclipseRemoteManager
import com.rahuldebnath.hypershield.ui.UpdateDownloadState
import com.rahuldebnath.hypershield.ui.components.GlassOptionCard
import com.rahuldebnath.hypershield.ui.components.HyperGradientButton
import com.rahuldebnath.hypershield.ui.components.LiquidGlassCard
import com.rahuldebnath.hypershield.ui.components.ObsidianInnerSurface
import com.rahuldebnath.hypershield.ui.components.SectionHeader
import com.rahuldebnath.hypershield.ui.theme.HyperAmber
import com.rahuldebnath.hypershield.ui.theme.HyperBlue
import com.rahuldebnath.hypershield.ui.theme.HyperCyan
import com.rahuldebnath.hypershield.ui.theme.HyperEmerald
import com.rahuldebnath.hypershield.ui.theme.HyperIndigo
import com.rahuldebnath.hypershield.ui.theme.HyperRed
import com.rahuldebnath.hypershield.ui.theme.JetBrainsMonoFontFamily
import com.rahuldebnath.hypershield.ui.theme.ObsidianBorder
import com.rahuldebnath.hypershield.ui.theme.ObsidianInnerRow
import com.rahuldebnath.hypershield.ui.theme.TextOnAccent
import com.rahuldebnath.hypershield.ui.theme.TextPrimary
import com.rahuldebnath.hypershield.ui.theme.TextSecondary
import com.rahuldebnath.hypershield.updater.UpdateInfo

@Composable
fun SettingsScreen(
    deviceInfo: DeviceHardwareInfo,
    updateInfo: UpdateInfo?,
    isCheckingUpdate: Boolean,
    updateStatusMessage: String?,
    customPrivateDns: String = "",
    onSaveCustomPrivateDns: (String) -> Unit = {},
    onCheckForUpdates: () -> Unit,
    onOpenUpdateDialog: () -> Unit,
    onOpenLabs: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val remoteConfig by EclipseRemoteManager.config.collectAsStateWithLifecycle()
    val enabledLabModules = remoteConfig.enabledDynamicModules

    var activeDetail by rememberSaveable { mutableStateOf<SettingsDetailScreen?>(null) }

    var hasWriteSecureSettings by remember {
        mutableStateOf(DeveloperTweaksHelper.hasWriteSecureSettings(context))
    }
    var isBatteryUnrestricted by remember {
        mutableStateOf(HardwareTelemetry.isIgnoringBatteryOptimizations(context))
    }

    fun refreshHubStatuses() {
        hasWriteSecureSettings = DeveloperTweaksHelper.hasWriteSecureSettings(context)
        isBatteryUnrestricted = HardwareTelemetry.isIgnoringBatteryOptimizations(context)
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshHubStatuses()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    when (activeDetail) {
        SettingsDetailScreen.UPDATER -> {
            UpdaterDetailScreen(
                updateInfo = updateInfo,
                isCheckingUpdate = isCheckingUpdate,
                updateStatusMessage = updateStatusMessage,
                onCheckForUpdates = onCheckForUpdates,
                onOpenUpdateDialog = onOpenUpdateDialog,
                onBack = { activeDetail = null },
                modifier = modifier,
            )
            return
        }
        SettingsDetailScreen.KEEP_ALIVE -> {
            KeepAliveDetailScreen(
                isBatteryUnrestricted = isBatteryUnrestricted,
                onBack = { activeDetail = null },
                modifier = modifier,
            )
            return
        }
        SettingsDetailScreen.POWER_TWEAKS -> {
            PowerTweaksDetailScreen(
                deviceInfo = deviceInfo,
                customPrivateDns = customPrivateDns,
                onSaveCustomPrivateDns = onSaveCustomPrivateDns,
                onBack = { activeDetail = null },
                modifier = modifier,
            )
            return
        }
        SettingsDetailScreen.ABOUT -> {
            AboutDetailScreen(
                deviceInfo = deviceInfo,
                onBack = { activeDetail = null },
                modifier = modifier,
            )
            return
        }
        null -> Unit
    }

    val hasUpdate = updateInfo?.isUpdateAvailable == true

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            SectionHeader(
                title = "System & Preferences",
                subtitle = "HyperShield v${BuildConfig.VERSION_NAME} • Tap a category to configure",
            )
        }

        // 1. App Updater
        item {
            GlassOptionCard(
                title = "App Updater",
                subtitle = if (hasUpdate) {
                    "v${updateInfo.latestVersion} ready to download & install"
                } else {
                    "v${BuildConfig.VERSION_NAME} (code ${BuildConfig.VERSION_CODE}) • eclipse-lab-dev"
                },
                icon = Icons.Rounded.SystemUpdate,
                iconAccent = HyperCyan,
                statusBadgeText = if (hasUpdate) "v${updateInfo.latestVersion} NEW" else "v${BuildConfig.VERSION_NAME}",
                statusBadgeColor = if (hasUpdate) HyperCyan else HyperEmerald,
                onClick = { activeDetail = SettingsDetailScreen.UPDATER },
                modifier = Modifier.testTag("settings_option_updater"),
            )
        }

        // 2. Background Keep-Alive
        item {
            GlassOptionCard(
                title = "Background Keep-Alive",
                subtitle = if (isBatteryUnrestricted) {
                    "Unrestricted battery active for overlays & capsules"
                } else {
                    "Recommended: disable OEM battery restrictions"
                },
                icon = Icons.Rounded.BatterySaver,
                iconAccent = if (isBatteryUnrestricted) HyperEmerald else HyperAmber,
                statusBadgeText = if (isBatteryUnrestricted) "Protected" else "Action",
                statusBadgeColor = if (isBatteryUnrestricted) HyperEmerald else HyperAmber,
                onClick = { activeDetail = SettingsDetailScreen.KEEP_ALIVE },
                modifier = Modifier.testTag("settings_option_keep_alive"),
            )
        }

        // 3. Power Tweaks
        item {
            GlassOptionCard(
                title = "Power Tweaks",
                subtitle = "Animation speed, refresh rate lock & Private DNS",
                icon = Icons.Rounded.Tune,
                iconAccent = HyperBlue,
                statusBadgeText = if (hasWriteSecureSettings) "Unlocked" else "Setup",
                statusBadgeColor = if (hasWriteSecureSettings) HyperEmerald else HyperAmber,
                onClick = { activeDetail = SettingsDetailScreen.POWER_TWEAKS },
                modifier = Modifier.testTag("settings_option_power_tweaks"),
            )
        }

        // 4. Labs (rendered ONLY when at least one remote module is active)
        if (enabledLabModules.isNotEmpty()) {
            item(key = "eclipse_labs_entry") {
                GlassOptionCard(
                    title = "Labs",
                    subtitle = "Explore live interactive tools and experimental modules",
                    icon = Icons.Rounded.Science,
                    iconAccent = HyperEmerald,
                    statusBadgeText = "${enabledLabModules.size} Active",
                    statusBadgeColor = HyperEmerald,
                    onClick = onOpenLabs,
                    modifier = Modifier.testTag("settings_open_labs_button"),
                )
            }
        }

        // 5. About
        item {
            GlassOptionCard(
                title = "About",
                subtitle = "Built by Rahul Debnath • @eclipse-lab-dev & device info",
                icon = Icons.Rounded.Info,
                iconAccent = HyperIndigo,
                statusBadgeText = "${deviceInfo.refreshRateHz}Hz",
                statusBadgeColor = HyperCyan,
                onClick = { activeDetail = SettingsDetailScreen.ABOUT },
                modifier = Modifier.testTag("settings_option_about"),
            )
        }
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

    Dialog(
        onDismissRequest = { if (!isDownloading) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        LiquidGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            cornerRadius = 26.dp,
            accentGlowColor = HyperCyan,
            contentPadding = 20.dp,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(HyperCyan.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CloudDownload,
                            contentDescription = "Update Available",
                            tint = HyperCyan,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Update Available: v${updateInfo.latestVersion}",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                        )
                        val newCodeText = if (updateInfo.latestVersionCode > 0) {
                            " → New: code ${updateInfo.latestVersionCode}"
                        } else {
                            ""
                        }
                        Text(
                            text = "Current: v${BuildConfig.VERSION_NAME} (code ${BuildConfig.VERSION_CODE})$newCodeText",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                        )
                    }
                }

                ObsidianInnerSurface(
                    contentPaddingHorizontal = 14.dp,
                    contentPaddingVertical = 12.dp,
                ) {
                    Text(
                        text = "What's New:",
                        style = MaterialTheme.typography.labelLarge,
                        color = HyperCyan,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = updateInfo.releaseNotes,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary,
                    )
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = HyperEmerald.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, HyperEmerald.copy(alpha = 0.38f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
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
                            fontWeight = FontWeight.Medium,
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
                            shape = RoundedCornerShape(12.dp),
                            color = HyperAmber.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, HyperAmber.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth(),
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
                            shape = RoundedCornerShape(12.dp),
                            color = HyperRed.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, HyperRed.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth(),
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

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        modifier = Modifier
                            .weight(0.75f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(enabled = !isDownloading, onClick = onDismiss),
                        shape = RoundedCornerShape(16.dp),
                        color = ObsidianInnerRow,
                        border = BorderStroke(1.dp, ObsidianBorder),
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 13.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "Later",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }

                    when (downloadState) {
                        is UpdateDownloadState.Downloading -> {
                            HyperGradientButton(
                                onClick = {},
                                enabled = false,
                                height = 48.dp,
                                modifier = Modifier.weight(1.25f),
                            ) {
                                val label = if (downloadState.progressPercent >= 0) {
                                    "Downloading ${downloadState.progressPercent}%"
                                } else {
                                    "Downloading..."
                                }
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextOnAccent,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        is UpdateDownloadState.ReadyToInstall -> {
                            HyperGradientButton(
                                onClick = onRetryInstallClick,
                                height = 48.dp,
                                modifier = Modifier
                                    .weight(1.25f)
                                    .testTag("tap_install_again_button"),
                            ) {
                                Text(
                                    text = stringResource(R.string.tap_install_again),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextOnAccent,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        is UpdateDownloadState.Idle,
                        is UpdateDownloadState.Error -> {
                            HyperGradientButton(
                                onClick = onDownloadAndInstallClick,
                                height = 48.dp,
                                modifier = Modifier
                                    .weight(1.25f)
                                    .testTag("download_install_update_button"),
                            ) {
                                Text(
                                    text = stringResource(R.string.download_install_update),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextOnAccent,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    TextButton(
                        onClick = onOpenOnGithubClick,
                        enabled = !isDownloading,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("open_on_github_fallback_button"),
                    ) {
                        Text(
                            text = stringResource(R.string.open_on_github),
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary,
                        )
                    }
                }
            }
        }
    }
}
