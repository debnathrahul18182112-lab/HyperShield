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
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.DeveloperBoard
import androidx.compose.material.icons.rounded.ElectricBolt
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rahuldebnath.hypershield.hardware.BatteryTelemetry
import com.rahuldebnath.hypershield.hardware.DeviceHardwareInfo
import com.rahuldebnath.hypershield.hardware.HardwareTelemetry
import com.rahuldebnath.hypershield.hardware.RamTelemetry
import com.rahuldebnath.hypershield.hardware.SystemSettingsNavigator
import com.rahuldebnath.hypershield.ui.components.ObsidianCard
import com.rahuldebnath.hypershield.ui.components.StatusPill
import com.rahuldebnath.hypershield.ui.components.TelemetryStatTile
import com.rahuldebnath.hypershield.ui.theme.HyperAmber
import com.rahuldebnath.hypershield.ui.theme.HyperCyan
import com.rahuldebnath.hypershield.ui.theme.HyperEmerald
import com.rahuldebnath.hypershield.ui.theme.HyperRed
import com.rahuldebnath.hypershield.ui.theme.JetBrainsMonoFontFamily
import com.rahuldebnath.hypershield.ui.theme.ObsidianBg
import com.rahuldebnath.hypershield.ui.theme.ObsidianBorder
import com.rahuldebnath.hypershield.ui.theme.TextPrimary
import com.rahuldebnath.hypershield.ui.theme.TextSecondary

@Composable
fun BatteryScreen(
    battery: BatteryTelemetry,
    deviceInfo: DeviceHardwareInfo,
    ram: RamTelemetry,
    isPowerSaveMode: Boolean,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    val levelAccent = when {
        battery.isCharging -> HyperCyan
        battery.levelPercent >= 50 -> HyperEmerald
        battery.levelPercent >= 20 -> HyperAmber
        else -> HyperRed
    }
    val tempAccent = when {
        battery.temperatureC >= 42f -> HyperRed
        battery.temperatureC >= 38f -> HyperAmber
        else -> HyperEmerald
    }
    val powerModeAccent = if (isPowerSaveMode) HyperAmber else HyperEmerald

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Live Battery Hero Card
        item {
            ObsidianCard(borderColor = levelAccent.copy(alpha = 0.4f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(levelAccent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = when {
                                    battery.isCharging -> Icons.Rounded.BatteryChargingFull
                                    battery.levelPercent <= 15 -> Icons.Rounded.BatteryAlert
                                    else -> Icons.Rounded.BatteryFull
                                },
                                contentDescription = "Battery Status",
                                tint = levelAccent,
                                modifier = Modifier.size(26.dp),
                            )
                        }
                        Column {
                            Text(
                                text = "${battery.levelPercent}%",
                                style = MaterialTheme.typography.displayMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 36.sp,
                                ),
                                color = TextPrimary,
                            )
                            Text(
                                text = "${battery.statusLabel} • ${battery.pluggedSource}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }
                    }

                    // Live Watts readout badge
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = HyperCyan.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, HyperCyan.copy(alpha = 0.4f)),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.End,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Bolt,
                                    contentDescription = "Live Power",
                                    tint = HyperCyan,
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = "LIVE POWER",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = HyperCyan,
                                )
                            }
                            Text(
                                text = "${"%.2f".format(battery.livePowerWatts)} W",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = TextPrimary,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                LinearProgressIndicator(
                    progress = { (battery.levelPercent / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(50)),
                    color = levelAccent,
                    trackColor = ObsidianBorder,
                    strokeCap = StrokeCap.Round,
                )
            }
        }

        // 2x2 Real BatteryManager Telemetry Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    TelemetryStatTile(
                        label = "Voltage",
                        value = "${battery.voltageMv} mV",
                        sublabel = "Cell potential",
                        icon = Icons.Rounded.ElectricBolt,
                        accentColor = HyperCyan,
                        modifier = Modifier.weight(1f),
                    )
                    TelemetryStatTile(
                        label = "Temperature",
                        value = "${"%.1f".format(battery.temperatureC)} °C",
                        sublabel = when {
                            battery.temperatureC >= 42f -> "High thermal load"
                            battery.temperatureC >= 38f -> "Warm"
                            else -> "Cool & optimal"
                        },
                        icon = Icons.Rounded.Thermostat,
                        accentColor = tempAccent,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    TelemetryStatTile(
                        label = "Health",
                        value = battery.healthLabel,
                        sublabel = if (battery.isHealthy) "Normal capacity" else "Check battery",
                        icon = Icons.Rounded.FavoriteBorder,
                        accentColor = if (battery.isHealthy) HyperEmerald else HyperRed,
                        modifier = Modifier.weight(1f),
                    )
                    TelemetryStatTile(
                        label = "Technology",
                        value = battery.technology,
                        sublabel = "Chemistry",
                        icon = Icons.Rounded.Science,
                        accentColor = HyperAmber,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Real Live System Power Mode Card (PowerManager.isPowerSaveMode)
        item {
            ObsidianCard(borderColor = powerModeAccent.copy(alpha = 0.45f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(powerModeAccent.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (isPowerSaveMode) Icons.Rounded.BatterySaver else Icons.Rounded.PowerSettingsNew,
                                contentDescription = "System Power Mode",
                                tint = powerModeAccent,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Column {
                            Text(
                                text = "System Power Mode",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = if (isPowerSaveMode) {
                                    "Android Battery Saver is actively limiting background drain"
                                } else {
                                    "Full system performance and standard refresh rate active"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    StatusPill(
                        text = if (isPowerSaveMode) "Power Saver ON" else "Normal Mode",
                        accentColor = powerModeAccent,
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = { SystemSettingsNavigator.openBatterySaverSettings(context) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("toggle_battery_saver_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isPowerSaveMode) HyperAmber else HyperCyan,
                        contentColor = Color(0xFF001F24),
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BatterySaver,
                        contentDescription = "Toggle Battery Saver",
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Toggle Battery Saver",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = { SystemSettingsNavigator.openDisplaySettings(context) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("display_refresh_rate_shortcut"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, ObsidianBorder),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Brightness6,
                            contentDescription = "Display & Refresh Rate",
                            tint = HyperCyan,
                            modifier = Modifier.size(17.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Display & Refresh Rate",
                            color = TextPrimary,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    OutlinedButton(
                        onClick = { SystemSettingsNavigator.openBatteryUsageSettings(context) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("battery_usage_shortcut"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, ObsidianBorder),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BatteryChargingFull,
                            contentDescription = "Battery Usage",
                            tint = HyperEmerald,
                            modifier = Modifier.size(17.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Battery Usage",
                            color = TextPrimary,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        // Live Device Model / CPU Cores / RAM Hardware Card
        item {
            ObsidianCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Live Hardware Telemetry",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.SemiBold,
                    )
                    StatusPill(text = "${deviceInfo.refreshRateHz} Hz", accentColor = HyperCyan)
                }
                Spacer(modifier = Modifier.height(14.dp))
                HardwareSpecRow(
                    icon = Icons.Rounded.PhoneAndroid,
                    label = "Device Model",
                    value = deviceInfo.deviceName,
                )
                Spacer(modifier = Modifier.height(10.dp))
                HardwareSpecRow(
                    icon = Icons.Rounded.DeveloperBoard,
                    label = "CPU Architecture",
                    value = "${deviceInfo.cpuCores} Cores • ${deviceInfo.cpuAbi}",
                )
                Spacer(modifier = Modifier.height(10.dp))
                HardwareSpecRow(
                    icon = Icons.Rounded.Memory,
                    label = "Live System RAM",
                    value = "${HardwareTelemetry.formatBytes(ram.availableBytes)} free / ${HardwareTelemetry.formatBytes(ram.totalBytes)}",
                )
                Spacer(modifier = Modifier.height(10.dp))
                HardwareSpecRow(
                    icon = Icons.Rounded.Speed,
                    label = "Operating System",
                    value = deviceInfo.androidVersion,
                )
            }
        }
    }
}

@Composable
private fun HardwareSpecRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = HyperCyan,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            modifier = Modifier.weight(0.9f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
