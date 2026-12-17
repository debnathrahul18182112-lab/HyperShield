package com.rahuldebnath.hypershield.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.rahuldebnath.hypershield.hardware.DeviceHardwareInfo
import com.rahuldebnath.hypershield.hardware.ShortcutHelper
import com.rahuldebnath.hypershield.hardware.SystemSettingsNavigator
import com.rahuldebnath.hypershield.ui.components.BackgroundKeepAliveCard
import com.rahuldebnath.hypershield.ui.components.GlassDetailTopBar
import com.rahuldebnath.hypershield.ui.components.HyperGradientButton
import com.rahuldebnath.hypershield.ui.components.LiquidGlassCard
import com.rahuldebnath.hypershield.ui.components.PowerTweaksContent
import com.rahuldebnath.hypershield.ui.components.StatusPill
import com.rahuldebnath.hypershield.ui.theme.HyperCyan
import com.rahuldebnath.hypershield.ui.theme.HyperEmerald
import com.rahuldebnath.hypershield.ui.theme.JetBrainsMonoFontFamily
import com.rahuldebnath.hypershield.ui.theme.ObsidianBorder
import com.rahuldebnath.hypershield.ui.theme.TextOnAccent
import com.rahuldebnath.hypershield.ui.theme.TextPrimary
import com.rahuldebnath.hypershield.ui.theme.TextSecondary
import com.rahuldebnath.hypershield.updater.UpdateInfo

enum class SettingsDetailScreen {
    UPDATER,
    KEEP_ALIVE,
    POWER_TWEAKS,
    ABOUT,
}

@Composable
fun UpdaterDetailScreen(
    updateInfo: UpdateInfo?,
    isCheckingUpdate: Boolean,
    updateStatusMessage: String?,
    onCheckForUpdates: () -> Unit,
    onOpenUpdateDialog: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val repoUrl = "https://github.com/eclipse-lab-dev/HyperShield"
    val hasUpdate = updateInfo?.isUpdateAvailable == true

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            GlassDetailTopBar(
                title = "App Updater",
                subtitle = "GitHub Releases • remote.json",
                onBack = onBack,
            )
        }

        item {
            LiquidGlassCard(
                accentGlowColor = if (hasUpdate) HyperCyan else null,
                contentPadding = 18.dp,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Text(
                            text = "HyperShield v${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "versionCode = ${BuildConfig.VERSION_CODE} • R8 Minified",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    StatusPill(
                        text = if (hasUpdate) "v${updateInfo.latestVersion} NEW" else "Signed APK",
                        accentColor = HyperCyan,
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Surface(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { SystemSettingsNavigator.openUrl(context, repoUrl) },
                    shape = RoundedCornerShape(10.dp),
                    color = androidx.compose.ui.graphics.Color.Transparent,
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Repo: eclipse-lab-dev/HyperShield",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                            ),
                            color = HyperCyan,
                        )
                    }
                }

                if (!updateStatusMessage.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = updateStatusMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (hasUpdate) HyperCyan else HyperEmerald,
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                HyperGradientButton(
                    onClick = if (hasUpdate) onOpenUpdateDialog else onCheckForUpdates,
                    enabled = !isCheckingUpdate,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("check_updates_button"),
                ) {
                    if (isCheckingUpdate) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = TextOnAccent,
                            strokeWidth = 2.dp,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Checking remote.json...",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextOnAccent,
                            fontWeight = FontWeight.Bold,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Check for Updates",
                            tint = TextOnAccent,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (hasUpdate) {
                                "Update Available (v${updateInfo.latestVersion})"
                            } else {
                                "Check for Updates (remote.json)"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = TextOnAccent,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun KeepAliveDetailScreen(
    isBatteryUnrestricted: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onBack() }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            GlassDetailTopBar(
                title = "Background Keep-Alive",
                subtitle = "OEM battery optimization & autostart controls",
                onBack = onBack,
            )
        }

        item {
            BackgroundKeepAliveCard(isBatteryUnrestricted = isBatteryUnrestricted)
        }
    }
}

@Composable
fun PowerTweaksDetailScreen(
    deviceInfo: DeviceHardwareInfo,
    customPrivateDns: String,
    onSaveCustomPrivateDns: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onBack() }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            GlassDetailTopBar(
                title = "Power Tweaks",
                subtitle = "Animation speed, refresh rate lock & Private DNS",
                onBack = onBack,
            )
        }

        item {
            PowerTweaksContent(
                deviceInfo = deviceInfo,
                customPrivateDns = customPrivateDns,
                onSaveCustomPrivateDns = onSaveCustomPrivateDns,
                tagPrefix = "settings",
            )
        }
    }
}

@Composable
fun AboutDetailScreen(
    deviceInfo: DeviceHardwareInfo,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val developerGithubUrl = "https://github.com/eclipse-lab-dev"

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            GlassDetailTopBar(
                title = "About HyperShield",
                subtitle = "v${BuildConfig.VERSION_NAME} • Developer & Device Info",
                onBack = onBack,
            )
        }

        // FPS Turbo Home Shortcut Pin Card
        item {
            LiquidGlassCard(contentPadding = 18.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Text(
                            text = "FPS Turbo Home Shortcut",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Launch FPS Turbo directly from your launcher like a standalone Game Turbo app.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    StatusPill(
                        text = "1-Tap Pin",
                        accentColor = HyperCyan,
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { ShortcutHelper.pinFpsTurboShortcut(context) }
                        .testTag("settings_pin_fps_turbo_button"),
                    shape = RoundedCornerShape(16.dp),
                    color = HyperCyan.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, HyperCyan.copy(alpha = 0.55f)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AddToHomeScreen,
                            contentDescription = "Add FPS Turbo to Home Screen",
                            tint = HyperCyan,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Add FPS Turbo to Home Screen",
                            style = MaterialTheme.typography.labelLarge,
                            color = HyperCyan,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }

        // Developer & Credits Card
        item {
            LiquidGlassCard(contentPadding = 18.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Built by Rahul Debnath • @eclipse-lab-dev",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    StatusPill(
                        text = "Android Dev",
                        accentColor = HyperEmerald,
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { SystemSettingsNavigator.openUrl(context, developerGithubUrl) }
                        .padding(horizontal = 4.dp, vertical = 12.dp)
                        .testTag("open_developer_github_button"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "GitHub: ",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                    Text(
                        text = "@eclipse-lab-dev",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = HyperCyan,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(color = ObsidianBorder, thickness = 1.dp)
                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Crafted by Rahul Debnath • HyperShield v${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        // Device & Build Diagnostics Card
        item {
            LiquidGlassCard(contentPadding = 18.dp) {
                Text(
                    text = "Device & Build Info",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(modifier = Modifier.height(12.dp))
                AboutInfoRow("Application ID", BuildConfig.APPLICATION_ID)
                Spacer(modifier = Modifier.height(8.dp))
                AboutInfoRow("Detected Device", deviceInfo.deviceName)
                Spacer(modifier = Modifier.height(8.dp))
                AboutInfoRow("Display Refresh", "${deviceInfo.refreshRateHz} Hz")
                Spacer(modifier = Modifier.height(8.dp))
                AboutInfoRow("Platform", deviceInfo.androidVersion)
            }
        }
    }
}

@Composable
private fun AboutInfoRow(label: String, value: String) {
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
            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
