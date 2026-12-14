package com.rahuldebnath.hypershield.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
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
import com.rahuldebnath.hypershield.gameturbo.ShizukuFpsProvider
import com.rahuldebnath.hypershield.hardware.AnimationSpeedOption
import com.rahuldebnath.hypershield.hardware.DeveloperTweaksHelper
import com.rahuldebnath.hypershield.hardware.DeviceHardwareInfo
import com.rahuldebnath.hypershield.hardware.PowerTweakApplyOutcome
import com.rahuldebnath.hypershield.hardware.PrivateDnsPreset
import com.rahuldebnath.hypershield.hardware.RefreshRateLockOption
import com.rahuldebnath.hypershield.hardware.ShortcutHelper
import com.rahuldebnath.hypershield.hardware.SystemSettingsNavigator
import com.rahuldebnath.hypershield.remote.EclipseRemoteManager
import com.rahuldebnath.hypershield.ui.UpdateDownloadState
import com.rahuldebnath.hypershield.ui.components.HyperGradientButton
import com.rahuldebnath.hypershield.ui.components.ObsidianCard
import com.rahuldebnath.hypershield.ui.components.ObsidianInnerSurface
import com.rahuldebnath.hypershield.ui.components.StatusPill
import com.rahuldebnath.hypershield.ui.theme.HyperAmber
import com.rahuldebnath.hypershield.ui.theme.HyperCyan
import com.rahuldebnath.hypershield.ui.theme.HyperEmerald
import com.rahuldebnath.hypershield.ui.theme.HyperRed
import com.rahuldebnath.hypershield.ui.theme.JetBrainsMonoFontFamily
import com.rahuldebnath.hypershield.ui.theme.ObsidianBg
import com.rahuldebnath.hypershield.ui.theme.ObsidianBorder
import com.rahuldebnath.hypershield.ui.theme.ObsidianCard as ObsidianCardColor
import com.rahuldebnath.hypershield.ui.theme.ObsidianInnerRow
import com.rahuldebnath.hypershield.ui.theme.TextPrimary
import com.rahuldebnath.hypershield.ui.theme.TextSecondary
import com.rahuldebnath.hypershield.updater.UpdateInfo
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
    val scope = rememberCoroutineScope()
    val remoteConfig by EclipseRemoteManager.config.collectAsStateWithLifecycle()
    val enabledLabModules = remoteConfig.enabledDynamicModules
    val repoUrl = "https://github.com/debnathrahul18182112-lab/HyperShield"
    val developerGithubUrl = "https://github.com/debnathrahul18182112-lab"

    var hasWriteSecureSettings by remember {
        mutableStateOf(DeveloperTweaksHelper.hasWriteSecureSettings(context))
    }
    var isShizukuConnected by remember {
        mutableStateOf(DeveloperTweaksHelper.isShizukuConnected())
    }
    var isGrantingDirect by remember { mutableStateOf(false) }

    var activeAnimSpeed by remember {
        mutableStateOf(DeveloperTweaksHelper.getCurrentAnimationSpeed(context))
    }
    var activeRefreshLock by remember {
        mutableStateOf(DeveloperTweaksHelper.getCurrentRefreshRateLock(context))
    }
    var activePrivateDns by remember {
        mutableStateOf(DeveloperTweaksHelper.getCurrentPrivateDnsPreset(context))
    }
    var activePrivateDnsHost by remember {
        mutableStateOf(DeveloperTweaksHelper.getActivePrivateDnsHostname(context))
    }
    var customDnsInput by remember(customPrivateDns) {
        mutableStateOf(customPrivateDns)
    }
    val maxSupportedHz = remember(deviceInfo.refreshRateHz) {
        DeveloperTweaksHelper.getMaxSupportedRefreshRateHz(context).roundToInt()
    }

    fun refreshPowerTweaksState() {
        hasWriteSecureSettings = DeveloperTweaksHelper.hasWriteSecureSettings(context)
        isShizukuConnected = DeveloperTweaksHelper.isShizukuConnected()
        activeAnimSpeed = DeveloperTweaksHelper.getCurrentAnimationSpeed(context)
        activeRefreshLock = DeveloperTweaksHelper.getCurrentRefreshRateLock(context)
        activePrivateDns = DeveloperTweaksHelper.getCurrentPrivateDnsPreset(context)
        activePrivateDnsHost = DeveloperTweaksHelper.getActivePrivateDnsHostname(context)
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshPowerTweaksState()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        val unregisterShizuku = ShizukuFpsProvider.registerStatusListeners {
            refreshPowerTweaksState()
        }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            unregisterShizuku()
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Version & Update Checker Card matching reference video
        item {
            val hasUpdate = updateInfo?.isUpdateAvailable == true
            ObsidianCard(
                borderColor = if (hasUpdate) HyperCyan.copy(alpha = 0.55f) else ObsidianBorder,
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

                Text(
                    text = "Repo: debnathrahul18182112-lab/HyperShield",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = TextSecondary,
                    modifier = Modifier.clickable { SystemSettingsNavigator.openUrl(context, repoUrl) },
                )

                if (!updateStatusMessage.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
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
                            color = Color(0xFF001B20),
                            strokeWidth = 2.dp,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Checking remote.json...",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color(0xFF001B20),
                            fontWeight = FontWeight.Bold,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Check for Updates",
                            tint = Color(0xFF001B20),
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
                            color = Color(0xFF001B20),
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }

        // Eclipse Core Dynamic Labs Card (visible when at least one module is enabled)
        if (enabledLabModules.isNotEmpty()) {
            item(key = "eclipse_labs_entry") {
                ObsidianCard(
                    borderColor = HyperEmerald.copy(alpha = 0.45f),
                    contentPadding = 18.dp,
                ) {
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
                                text = "Labs",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "Explore live interactive tools and experimental modules.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        StatusPill(
                            text = "${enabledLabModules.size} Active",
                            accentColor = HyperEmerald,
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = onOpenLabs)
                            .testTag("settings_open_labs_button"),
                        shape = RoundedCornerShape(14.dp),
                        color = HyperEmerald.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, HyperEmerald.copy(alpha = 0.55f)),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Science,
                                contentDescription = "Open Labs",
                                tint = HyperEmerald,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Open Labs",
                                style = MaterialTheme.typography.labelLarge,
                                color = HyperEmerald,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = HyperEmerald,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }

        // 1-Tap Standalone FPS Turbo Home Screen Shortcut Card
        item {
            ObsidianCard(contentPadding = 18.dp) {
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
                        .height(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { ShortcutHelper.pinFpsTurboShortcut(context) }
                        .testTag("settings_pin_fps_turbo_button"),
                    shape = RoundedCornerShape(14.dp),
                    color = HyperCyan.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, HyperCyan.copy(alpha = 0.55f)),
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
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

        // Developer & Power Tweaks Card — Direct WRITE_SECURE_SETTINGS Unlock + Animation, Hz Lock & Private DNS
        item {
            val copyAdbCommand: () -> Unit = {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                cm?.setPrimaryClip(
                    ClipData.newPlainText(
                        "HyperShield ADB Command",
                        DeveloperTweaksHelper.ADB_GRANT_WRITE_SECURE_SETTINGS_CMD,
                    ),
                )
                Toast.makeText(
                    context,
                    "Copied 1-time ADB command to clipboard",
                    Toast.LENGTH_SHORT,
                ).show()
            }

            ObsidianCard(
                borderColor = if (hasWriteSecureSettings) HyperEmerald.copy(alpha = 0.45f) else ObsidianBorder,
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
                            text = "Developer & Power Tweaks",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "1-tap Multi-Window, Animation Speed, Refresh Rate Lock & Private DNS — survives reboots even with Shizuku OFF.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    StatusPill(
                        text = if (hasWriteSecureSettings) "Direct Unlocked" else "1-Time Setup",
                        accentColor = if (hasWriteSecureSettings) HyperEmerald else HyperAmber,
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (hasWriteSecureSettings) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = HyperEmerald.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, HyperEmerald.copy(alpha = 0.35f)),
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
                                contentDescription = "Direct Unlocked",
                                tint = HyperEmerald,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "WRITE_SECURE_SETTINGS active — 1-tap Power & Multi-Window toggles work permanently inside Settings & HUD.",
                                style = MaterialTheme.typography.bodySmall,
                                color = HyperEmerald,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                } else {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(enabled = !isGrantingDirect) {
                                if (isShizukuConnected) {
                                    isGrantingDirect = true
                                    scope.launch {
                                        val granted = withContext(Dispatchers.IO) {
                                            DeveloperTweaksHelper.grantWriteSecureSettingsViaShizuku(context)
                                        }
                                        refreshPowerTweaksState()
                                        isGrantingDirect = false
                                        val msg = if (granted) {
                                            "Direct Unlocked! Power & Multi-Window toggles now work permanently even with Shizuku OFF."
                                        } else {
                                            "Shizuku grant failed — copy the 1-time ADB command below instead."
                                        }
                                        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                                    }
                                } else {
                                    copyAdbCommand()
                                }
                            }
                            .testTag("settings_unlock_direct_toggles_button"),
                        shape = RoundedCornerShape(14.dp),
                        color = if (isShizukuConnected) {
                            HyperEmerald.copy(alpha = 0.16f)
                        } else {
                            HyperAmber.copy(alpha = 0.14f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (isShizukuConnected) {
                                HyperEmerald.copy(alpha = 0.6f)
                            } else {
                                HyperAmber.copy(alpha = 0.55f)
                            },
                        ),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            if (isGrantingDirect) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = HyperEmerald,
                                    strokeWidth = 2.dp,
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Granting via Shizuku...",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = HyperEmerald,
                                    fontWeight = FontWeight.Bold,
                                )
                            } else {
                                Icon(
                                    imageVector = if (isShizukuConnected) {
                                        Icons.Rounded.LockOpen
                                    } else {
                                        Icons.Rounded.ContentCopy
                                    },
                                    contentDescription = "Unlock Permanent Direct Toggles",
                                    tint = if (isShizukuConnected) HyperEmerald else HyperAmber,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isShizukuConnected) {
                                        "Unlock Permanent Direct Toggles (Shizuku)"
                                    } else {
                                        "Unlock Permanent Direct Toggles (Copy ADB)"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isShizukuConnected) HyperEmerald else HyperAmber,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    ObsidianInnerSurface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { copyAdbCommand() }
                            .testTag("settings_copy_adb_grant_cmd"),
                        contentPaddingHorizontal = 12.dp,
                        contentPaddingVertical = 10.dp,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "1-Time ADB Command (Tap to Copy)",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Copy ADB Command",
                                tint = HyperCyan,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = DeveloperTweaksHelper.ADB_GRANT_WRITE_SECURE_SETTINGS_CMD,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                            ),
                            color = HyperCyan,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = ObsidianBorder, thickness = 1.dp)
                Spacer(modifier = Modifier.height(14.dp))

                // 1. Animation Speed (0x | 0.5x | 1x)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Animation Speed",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = activeAnimSpeed?.label ?: "Custom",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = HyperCyan,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AnimationSpeedOption.entries.forEach { option ->
                        val selected = activeAnimSpeed == option
                        PowerTweakSelectorPill(
                            label = option.label,
                            selected = selected,
                            accentColor = HyperCyan,
                            testTag = "settings_anim_speed_${option.name.lowercase()}",
                            onClick = {
                                scope.launch {
                                    val result = withContext(Dispatchers.IO) {
                                        DeveloperTweaksHelper.applyAnimationSpeed(context, option)
                                    }
                                    refreshPowerTweaksState()
                                    if (result.outcome == PowerTweakApplyOutcome.NEEDS_FALLBACK_SETTINGS) {
                                        DeveloperTweaksHelper.openDeveloperOptions(context)
                                    }
                                    Toast.makeText(context, result.message, Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 2. Refresh Rate Lock (Auto | 90Hz | 120Hz)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Refresh Rate Lock",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "Max Panel: ${maxSupportedHz}Hz",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = TextSecondary,
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    RefreshRateLockOption.entries.forEach { option ->
                        val selected = activeRefreshLock == option
                        PowerTweakSelectorPill(
                            label = option.label,
                            selected = selected,
                            accentColor = HyperEmerald,
                            testTag = "settings_refresh_lock_${option.name.lowercase()}",
                            onClick = {
                                scope.launch {
                                    val result = withContext(Dispatchers.IO) {
                                        DeveloperTweaksHelper.applyRefreshRateLock(context, option)
                                    }
                                    refreshPowerTweaksState()
                                    if (result.outcome == PowerTweakApplyOutcome.NEEDS_FALLBACK_SETTINGS) {
                                        DeveloperTweaksHelper.openRefreshRateFallbackSettings(context)
                                    }
                                    Toast.makeText(context, result.message, Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 3. Private DNS (Auto | AdGuard | Cloudflare | Custom) + Custom DNS Input & Save
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Private DNS",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = activePrivateDnsHost ?: "Auto",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = HyperCyan,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    PrivateDnsPreset.entries.forEach { preset ->
                        val selected = activePrivateDns == preset
                        PowerTweakSelectorPill(
                            label = preset.label,
                            selected = selected,
                            accentColor = HyperCyan,
                            testTag = "settings_private_dns_${preset.name.lowercase()}",
                            onClick = {
                                val effectiveCustom = customPrivateDns.ifBlank { customDnsInput.trim() }
                                scope.launch {
                                    val result = withContext(Dispatchers.IO) {
                                        DeveloperTweaksHelper.applyPrivateDns(
                                            context = context,
                                            preset = preset,
                                            savedCustomDns = effectiveCustom,
                                        )
                                    }
                                    refreshPowerTweaksState()
                                    if (result.outcome == PowerTweakApplyOutcome.NEEDS_FALLBACK_SETTINGS) {
                                        DeveloperTweaksHelper.openPrivateDnsSettings(context)
                                    }
                                    Toast.makeText(context, result.message, Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Custom DNS Hostname Input + Save button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = customDnsInput,
                        onValueChange = { customDnsInput = it },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_custom_dns_input"),
                        singleLine = true,
                        placeholder = {
                            Text(
                                text = "dns.quad9.net",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                ),
                                color = TextSecondary.copy(alpha = 0.7f),
                            )
                        },
                        label = {
                            Text(
                                text = "Custom DNS Hostname",
                                style = MaterialTheme.typography.labelSmall,
                            )
                        },
                        textStyle = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            color = TextPrimary,
                        ),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = HyperCyan,
                            unfocusedBorderColor = ObsidianBorder,
                            focusedLabelColor = HyperCyan,
                            unfocusedLabelColor = TextSecondary,
                            cursorColor = HyperCyan,
                            focusedContainerColor = ObsidianInnerRow,
                            unfocusedContainerColor = ObsidianInnerRow,
                        ),
                    )
                    Surface(
                        modifier = Modifier
                            .height(52.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                val trimmed = customDnsInput.trim()
                                if (trimmed.isEmpty()) {
                                    onSaveCustomPrivateDns("")
                                    Toast.makeText(
                                        context,
                                        "Cleared saved Custom DNS",
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                } else {
                                    val sanitized = DeveloperTweaksHelper.sanitizePrivateDnsHostname(trimmed)
                                    if (sanitized == null) {
                                        Toast.makeText(
                                            context,
                                            "Enter a valid hostname without https:// (e.g. dns.quad9.net)",
                                            Toast.LENGTH_LONG,
                                        ).show()
                                    } else {
                                        customDnsInput = sanitized
                                        onSaveCustomPrivateDns(sanitized)
                                        Toast.makeText(
                                            context,
                                            "Saved Custom DNS: $sanitized",
                                            Toast.LENGTH_SHORT,
                                        ).show()
                                    }
                                }
                            }
                            .testTag("settings_save_custom_dns_button"),
                        shape = RoundedCornerShape(12.dp),
                        color = HyperCyan,
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "Save",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color(0xFF001B20),
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }

        // Built by Rahul Debnath Developer & Credits Card matching reference video
        item {
            ObsidianCard(contentPadding = 18.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Built by Rahul Debnath",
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
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { SystemSettingsNavigator.openUrl(context, developerGithubUrl) }
                        .padding(vertical = 4.dp)
                        .testTag("open_developer_github_button"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "GitHub: ",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                    Text(
                        text = "@debnathrahul18182112-lab",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = HyperCyan,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = ObsidianBorder, thickness = 1.dp)
                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Crafted with ❤️ by Rahul Debnath • HyperShield v${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        // Compact Device & Build Diagnostics Card
        item {
            ObsidianCard(contentPadding = 18.dp) {
                Text(
                    text = "Device & Build Info",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(modifier = Modifier.height(12.dp))
                SettingsInfoRow("Application ID", BuildConfig.APPLICATION_ID)
                Spacer(modifier = Modifier.height(8.dp))
                SettingsInfoRow("Detected Device", deviceInfo.deviceName)
                Spacer(modifier = Modifier.height(8.dp))
                SettingsInfoRow("Display Refresh", "${deviceInfo.refreshRateHz} Hz")
                Spacer(modifier = Modifier.height(8.dp))
                SettingsInfoRow("Platform", deviceInfo.androidVersion)
            }
        }
    }
}

@Composable
private fun PowerTweakSelectorPill(
    label: String,
    selected: Boolean,
    accentColor: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(10.dp),
        color = if (selected) accentColor else ObsidianInnerRow,
        border = BorderStroke(1.dp, if (selected) accentColor else ObsidianBorder),
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                ),
                color = if (selected) Color(0xFF001B20) else TextSecondary,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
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
            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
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

    Dialog(
        onDismissRequest = { if (!isDownloading) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            shape = RoundedCornerShape(24.dp),
            color = ObsidianCardColor,
            border = BorderStroke(1.dp, ObsidianBorder),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Header row with Cyan cloud icon badge + title + version code comparison
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(HyperCyan.copy(alpha = 0.14f)),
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

                // Inner "What's New:" Box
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

                // Emerald In-Place Banner
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = HyperEmerald.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, HyperEmerald.copy(alpha = 0.35f)),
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

                // Live download state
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

                // Bottom Action Row ("Later" + Gradient Primary CTA)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        modifier = Modifier
                            .weight(0.75f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(enabled = !isDownloading, onClick = onDismiss),
                        shape = RoundedCornerShape(14.dp),
                        color = ObsidianInnerRow,
                        border = BorderStroke(1.dp, ObsidianBorder),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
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
                                    color = Color(0xFF001B20),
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
                                    color = Color(0xFF001B20),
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
                                    color = Color(0xFF001B20),
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                // Secondary fallback link to open GitHub release page
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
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
        }
    }
}
