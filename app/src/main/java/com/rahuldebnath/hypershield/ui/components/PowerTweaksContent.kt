package com.rahuldebnath.hypershield.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.rahuldebnath.hypershield.gameturbo.ShizukuFpsProvider
import com.rahuldebnath.hypershield.hardware.AnimationSpeedOption
import com.rahuldebnath.hypershield.hardware.DeveloperTweaksHelper
import com.rahuldebnath.hypershield.hardware.DeviceHardwareInfo
import com.rahuldebnath.hypershield.hardware.PowerTweakApplyOutcome
import com.rahuldebnath.hypershield.hardware.PrivateDnsPreset
import com.rahuldebnath.hypershield.hardware.RefreshRateLockOption
import com.rahuldebnath.hypershield.ui.theme.HyperAmber
import com.rahuldebnath.hypershield.ui.theme.HyperCyan
import com.rahuldebnath.hypershield.ui.theme.HyperEmerald
import com.rahuldebnath.hypershield.ui.theme.JetBrainsMonoFontFamily
import com.rahuldebnath.hypershield.ui.theme.ObsidianBorder
import com.rahuldebnath.hypershield.ui.theme.ObsidianInnerRow
import com.rahuldebnath.hypershield.ui.theme.TextOnAccent
import com.rahuldebnath.hypershield.ui.theme.TextPrimary
import com.rahuldebnath.hypershield.ui.theme.TextSecondary
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun PowerTweaksContent(
    deviceInfo: DeviceHardwareInfo,
    customPrivateDns: String,
    onSaveCustomPrivateDns: (String) -> Unit,
    tagPrefix: String = "settings",
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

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

    LiquidGlassCard(
        modifier = modifier,
        accentGlowColor = if (hasWriteSecureSettings) HyperEmerald else HyperCyan,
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
                    text = "1-tap Animation Speed, Refresh Rate Lock & Private DNS — survives reboots even with Shizuku OFF.",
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
                shape = RoundedCornerShape(14.dp),
                color = HyperEmerald.copy(alpha = 0.14f),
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
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(16.dp))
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
                    .testTag("${tagPrefix}_unlock_direct_toggles_button"),
                shape = RoundedCornerShape(16.dp),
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
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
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
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { copyAdbCommand() }
                    .testTag("${tagPrefix}_copy_adb_grant_cmd"),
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
                PowerTweakGlassPill(
                    label = option.label,
                    selected = selected,
                    accentColor = HyperCyan,
                    testTag = "${tagPrefix}_anim_speed_${option.name.lowercase()}",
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
                PowerTweakGlassPill(
                    label = option.label,
                    selected = selected,
                    accentColor = HyperEmerald,
                    testTag = "${tagPrefix}_refresh_lock_${option.name.lowercase()}",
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
                PowerTweakGlassPill(
                    label = preset.label,
                    selected = selected,
                    accentColor = HyperCyan,
                    testTag = "${tagPrefix}_private_dns_${preset.name.lowercase()}",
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
                    .testTag("${tagPrefix}_custom_dns_input"),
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
                shape = RoundedCornerShape(14.dp),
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
                    .height(54.dp)
                    .clip(RoundedCornerShape(14.dp))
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
                    .testTag("${tagPrefix}_save_custom_dns_button"),
                shape = RoundedCornerShape(14.dp),
                color = HyperCyan,
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Save",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextOnAccent,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun PowerTweakGlassPill(
    label: String,
    selected: Boolean,
    accentColor: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) accentColor else ObsidianInnerRow,
        border = BorderStroke(1.dp, if (selected) accentColor else ObsidianBorder),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                ),
                color = if (selected) TextOnAccent else TextSecondary,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
