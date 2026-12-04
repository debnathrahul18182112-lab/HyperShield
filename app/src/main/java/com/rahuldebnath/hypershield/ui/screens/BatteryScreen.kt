package com.rahuldebnath.hypershield.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.rahuldebnath.hypershield.data.HyperShieldSettingsState
import com.rahuldebnath.hypershield.hardware.BatteryTelemetry
import com.rahuldebnath.hypershield.hardware.DeviceHardwareInfo
import com.rahuldebnath.hypershield.hardware.HardwareTelemetry
import com.rahuldebnath.hypershield.hardware.RamTelemetry
import com.rahuldebnath.hypershield.hardware.SystemSettingsNavigator
import com.rahuldebnath.hypershield.ui.components.ObsidianCard
import com.rahuldebnath.hypershield.ui.theme.HyperAmber
import com.rahuldebnath.hypershield.ui.theme.HyperCyan
import com.rahuldebnath.hypershield.ui.theme.HyperEmerald
import com.rahuldebnath.hypershield.ui.theme.HyperRed
import com.rahuldebnath.hypershield.ui.theme.JetBrainsMonoFontFamily
import com.rahuldebnath.hypershield.ui.theme.ObsidianBg
import com.rahuldebnath.hypershield.ui.theme.ObsidianBorder
import com.rahuldebnath.hypershield.ui.theme.ObsidianInnerRow
import com.rahuldebnath.hypershield.ui.theme.TextPrimary
import com.rahuldebnath.hypershield.ui.theme.TextSecondary

@Composable
fun BatteryScreen(
    battery: BatteryTelemetry,
    deviceInfo: DeviceHardwareInfo,
    ram: RamTelemetry,
    isPowerSaveMode: Boolean,
    settings: HyperShieldSettingsState,
    onToggleSmartChargeAlarm: (Boolean) -> Unit,
    onSelectSmartChargeTarget: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { _ ->
        // Even if denied, SmartChargingMonitor falls back safely to vibration
    }

    fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = try {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS,
                ) == PackageManager.PERMISSION_GRANTED
            } catch (_: Exception) {
                true
            }
            if (!granted) {
                try {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } catch (_: Exception) {
                    // Safely ignore if runtime prompt unavailable
                }
            }
        }
    }

    val statusAccent = when {
        battery.isCharging -> HyperEmerald
        battery.levelPercent <= 18 -> HyperRed
        battery.levelPercent <= 35 -> HyperAmber
        else -> HyperEmerald
    }
    val powerModeAccent = if (isPowerSaveMode) HyperAmber else HyperEmerald
    val voltageVolts = battery.voltageMv / 1000f

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Live Battery Hero Card with 3 compact inner dark metric tiles
        item {
            ObsidianCard(contentPadding = 18.dp) {
                Text(
                    text = "Dynamic Hardware • BatteryManager",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary,
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text(
                        text = "${battery.levelPercent}%",
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 42.sp,
                        ),
                        color = TextPrimary,
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = if (battery.isCharging) {
                                "${battery.statusLabel} (${battery.pluggedSource})"
                            } else {
                                battery.statusLabel
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = statusAccent,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "(${"%.1f".format(battery.livePowerWatts)}W) • ${battery.healthLabel}",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                            ),
                            color = statusAccent.copy(alpha = 0.9f),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CompactBatteryMetricTile(
                        label = "Temp",
                        value = "${"%.1f".format(battery.temperatureC)}°C",
                        valueColor = when {
                            battery.temperatureC >= 42f -> HyperRed
                            battery.temperatureC >= 38f -> HyperAmber
                            else -> TextPrimary
                        },
                        modifier = Modifier.weight(1f),
                    )
                    CompactBatteryMetricTile(
                        label = "Voltage",
                        value = "${"%.2f".format(voltageVolts)}V",
                        valueColor = TextPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    CompactBatteryMetricTile(
                        label = "Est. Left",
                        value = battery.estimatedTimeLabel,
                        valueColor = HyperEmerald,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // System Power Mode Card
        item {
            ObsidianCard(contentPadding = 18.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "System Power Mode",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Live PowerManager.isPowerSaveMode",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isPowerSaveMode) "Power\nSaver" else "Normal\nMode",
                        style = MaterialTheme.typography.labelMedium,
                        color = powerModeAccent,
                        fontWeight = FontWeight.Bold,
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { SystemSettingsNavigator.openBatterySaverSettings(context) }
                            .testTag("toggle_battery_saver_button"),
                        shape = RoundedCornerShape(12.dp),
                        color = HyperCyan.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, HyperCyan.copy(alpha = 0.38f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BatterySaver,
                                contentDescription = "Battery Saver",
                                tint = HyperCyan,
                                modifier = Modifier.size(17.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Battery Saver",
                                style = MaterialTheme.typography.labelLarge,
                                color = HyperCyan,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { SystemSettingsNavigator.openDisplaySettings(context) }
                            .testTag("display_refresh_rate_shortcut"),
                        shape = RoundedCornerShape(12.dp),
                        color = ObsidianInnerRow,
                        border = BorderStroke(1.dp, ObsidianBorder),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Brightness6,
                                contentDescription = "Display & Hz",
                                tint = TextPrimary,
                                modifier = Modifier.size(17.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Display & Hz",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        // Live CPU / RAM Card with right System Usage pill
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
                            text = "${deviceInfo.deviceName} • ${deviceInfo.cpuCores} Cores",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "RAM Available: ${HardwareTelemetry.formatBytes(ram.availableBytes)} / ${HardwareTelemetry.formatBytes(ram.totalBytes)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${deviceInfo.androidVersion} • ${deviceInfo.refreshRateHz}Hz • ${battery.technology}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { SystemSettingsNavigator.openBatteryUsageSettings(context) }
                            .testTag("battery_usage_shortcut"),
                        shape = RoundedCornerShape(12.dp),
                        color = HyperCyan.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, HyperCyan.copy(alpha = 0.35f)),
                    ) {
                        Text(
                            text = "System\nUsage",
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            style = MaterialTheme.typography.labelMedium,
                            color = HyperCyan,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }

        // Smart Charging Alarm Card
        item {
            val alarmEnabled = settings.smartChargeAlarmEnabled
            val targetPct = settings.smartChargeTargetPercent
            val targetReached = alarmEnabled && battery.isCharging && battery.levelPercent >= targetPct

            ObsidianCard(
                borderColor = if (targetReached) HyperEmerald.copy(alpha = 0.55f) else ObsidianBorder,
                contentPadding = 18.dp,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = "Smart Charging Alarm ($targetPct%)",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = if (targetReached) {
                                "Target reached — unplug to protect battery health"
                            } else {
                                "Alert to unplug & protect battery health"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (targetReached) HyperEmerald else TextSecondary,
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = alarmEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled) requestNotificationPermissionIfNeeded()
                            onToggleSmartChargeAlarm(enabled)
                        },
                        modifier = Modifier.testTag("smart_charge_alarm_switch"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = HyperEmerald,
                            uncheckedThumbColor = TextSecondary,
                            uncheckedTrackColor = ObsidianInnerRow,
                            uncheckedBorderColor = ObsidianBorder,
                        ),
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    HyperShieldSettingsState.SMART_CHARGE_TARGET_OPTIONS.forEach { pct ->
                        val selected = targetPct == pct
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSelectSmartChargeTarget(pct) }
                                .testTag("smart_charge_target_$pct"),
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) HyperEmerald else ObsidianInnerRow,
                            border = BorderStroke(1.dp, if (selected) HyperEmerald else ObsidianBorder),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "$pct%",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                    ),
                                    color = if (selected) Color(0xFF002116) else TextSecondary,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                )
                            }
                        }
                    }
                }

                if (targetReached) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = HyperEmerald.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, HyperEmerald.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Target reached",
                                tint = HyperEmerald,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "Charging target ($targetPct%) reached — safe to unplug",
                                style = MaterialTheme.typography.labelMedium,
                                color = HyperEmerald,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactBatteryMetricTile(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = ObsidianInnerRow,
        border = BorderStroke(1.dp, ObsidianBorder),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                maxLines = 1,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                ),
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
