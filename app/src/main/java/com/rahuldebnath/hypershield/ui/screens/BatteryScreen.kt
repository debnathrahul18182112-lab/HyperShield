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
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeveloperBoard
import androidx.compose.material.icons.rounded.ElectricBolt
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Thermostat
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
import com.rahuldebnath.hypershield.data.PowerProfile
import com.rahuldebnath.hypershield.hardware.BatteryTelemetry
import com.rahuldebnath.hypershield.hardware.DeviceHardwareInfo
import com.rahuldebnath.hypershield.hardware.HardwareTelemetry
import com.rahuldebnath.hypershield.hardware.RamTelemetry
import com.rahuldebnath.hypershield.hardware.SystemSettingsNavigator
import com.rahuldebnath.hypershield.ui.components.ObsidianCard
import com.rahuldebnath.hypershield.ui.components.SectionHeader
import com.rahuldebnath.hypershield.ui.components.StatusPill
import com.rahuldebnath.hypershield.ui.components.TelemetryStatTile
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

@Composable
fun BatteryScreen(
    battery: BatteryTelemetry,
    deviceInfo: DeviceHardwareInfo,
    ram: RamTelemetry,
    selectedProfile: PowerProfile,
    onSelectProfile: (PowerProfile) -> Unit,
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

        // Power Profile Selector
        item {
            SectionHeader(
                title = "Power Profile",
                subtitle = "Select your preferred thermal and power mode",
            )
            Spacer(modifier = Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PowerProfile.entries.forEach { profile ->
                    val isSelected = selectedProfile == profile
                    val accent = when (profile) {
                        PowerProfile.POWER_SAVER -> HyperEmerald
                        PowerProfile.BALANCED -> HyperCyan
                        PowerProfile.PERFORMANCE -> HyperAmber
                    }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelectProfile(profile) }
                            .testTag("power_profile_${profile.id.lowercase()}"),
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) accent.copy(alpha = 0.13f) else ObsidianCardElevated,
                        border = BorderStroke(1.dp, if (isSelected) accent else ObsidianBorder),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = profile.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (isSelected) accent else TextPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = profile.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "${profile.label} selected",
                                    tint = accent,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // System Shortcuts
        item {
            SectionHeader(title = "System Power Shortcuts")
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = { SystemSettingsNavigator.openBatteryUsageSettings(context) },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("battery_usage_shortcut"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, ObsidianBorder),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BatteryChargingFull,
                        contentDescription = "Battery Usage",
                        tint = HyperEmerald,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Battery Usage",
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                OutlinedButton(
                    onClick = { SystemSettingsNavigator.openDisplaySettings(context) },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("display_settings_shortcut"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, ObsidianBorder),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Brightness6,
                        contentDescription = "Display Settings",
                        tint = HyperCyan,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Display",
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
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
