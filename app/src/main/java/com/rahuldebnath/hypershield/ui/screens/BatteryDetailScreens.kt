package com.rahuldebnath.hypershield.ui.screens

import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rahuldebnath.hypershield.data.ChargingGlowMode
import com.rahuldebnath.hypershield.data.HyperShieldSettingsState
import com.rahuldebnath.hypershield.hardware.BatteryTelemetry
import com.rahuldebnath.hypershield.hardware.LiveCapsuleSupport
import com.rahuldebnath.hypershield.hardware.SystemSettingsNavigator
import com.rahuldebnath.hypershield.ui.BatteryCurvePoint
import com.rahuldebnath.hypershield.ui.ChargerSpeedTestState
import com.rahuldebnath.hypershield.ui.components.GlassDetailTopBar
import com.rahuldebnath.hypershield.ui.components.GlassSegmentedBar
import com.rahuldebnath.hypershield.ui.components.HyperGradientButton
import com.rahuldebnath.hypershield.ui.components.LiquidGlassCard
import com.rahuldebnath.hypershield.ui.components.ObsidianInnerSurface
import com.rahuldebnath.hypershield.ui.components.StatusPill
import com.rahuldebnath.hypershield.ui.theme.HyperAmber
import com.rahuldebnath.hypershield.ui.theme.HyperBlue
import com.rahuldebnath.hypershield.ui.theme.HyperCyan
import com.rahuldebnath.hypershield.ui.theme.HyperEmerald
import com.rahuldebnath.hypershield.ui.theme.HyperRed
import com.rahuldebnath.hypershield.ui.theme.JetBrainsMonoFontFamily
import com.rahuldebnath.hypershield.ui.theme.ObsidianBorder
import com.rahuldebnath.hypershield.ui.theme.ObsidianInnerRow
import com.rahuldebnath.hypershield.ui.theme.TextOnAccent
import com.rahuldebnath.hypershield.ui.theme.TextPrimary
import com.rahuldebnath.hypershield.ui.theme.TextSecondary
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt

enum class BatteryDetailScreen {
    CURVE_AND_SPEED_TEST,
    SMART_CHARGING_ALARM,
    LIVE_CHARGING_CAPSULE,
}

private val GraphTroughBg = Color(0xCC070C1E)

@Composable
fun BatteryCurveDetailScreen(
    battery: BatteryTelemetry,
    batteryCurvePoints: List<BatteryCurvePoint>,
    chargerTestState: ChargerSpeedTestState,
    isPowerSaveMode: Boolean,
    intFormatter: NumberFormat,
    onStartChargerTest: () -> Unit,
    onStopChargerTest: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val powerModeAccent = if (isPowerSaveMode) HyperAmber else HyperEmerald

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            GlassDetailTopBar(
                title = "Power Curve & Speed Test",
                subtitle = "Live wattage, thermals & battery cycles",
                onBack = onBack,
            )
        }

        item {
            LivePowerThermalCurveCard(
                battery = battery,
                points = batteryCurvePoints,
                testState = chargerTestState,
                intFormatter = intFormatter,
                onStartTest = onStartChargerTest,
                onStopTest = onStopChargerTest,
            )
        }

        item {
            BatteryHealthCyclesCard(
                battery = battery,
                intFormatter = intFormatter,
            )
        }

        item {
            LiquidGlassCard(contentPadding = 18.dp) {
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
                    StatusPill(
                        text = if (isPowerSaveMode) "Power Saver" else "Normal Mode",
                        accentColor = powerModeAccent,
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
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { SystemSettingsNavigator.openBatterySaverSettings(context) }
                            .testTag("toggle_battery_saver_button"),
                        shape = RoundedCornerShape(16.dp),
                        color = HyperCyan.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, HyperCyan.copy(alpha = 0.42f)),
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
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { SystemSettingsNavigator.openDisplaySettings(context) }
                            .testTag("display_refresh_rate_shortcut"),
                        shape = RoundedCornerShape(16.dp),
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
    }
}

@Composable
fun SmartChargingAlarmDetailScreen(
    battery: BatteryTelemetry,
    settings: HyperShieldSettingsState,
    onRequestNotificationPermission: () -> Unit,
    onToggleSmartChargeAlarm: (Boolean) -> Unit,
    onSelectSmartChargeTarget: (Int) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    val alarmEnabled = settings.smartChargeAlarmEnabled
    val targetPct = settings.smartChargeTargetPercent
    val targetReached = alarmEnabled && battery.isCharging && battery.levelPercent >= targetPct

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            GlassDetailTopBar(
                title = "Smart Charging Alarm",
                subtitle = "Protect long-term battery health",
                onBack = onBack,
            )
        }

        item {
            LiquidGlassCard(
                accentGlowColor = if (targetReached || alarmEnabled) HyperEmerald else null,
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
                            text = "Charge Target Alert ($targetPct%)",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = if (targetReached) {
                                "Target reached — unplug to protect battery health"
                            } else {
                                "Notify when battery reaches your target level while charging"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (targetReached) HyperEmerald else TextSecondary,
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Switch(
                        checked = alarmEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled) onRequestNotificationPermission()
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

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Target Charge Threshold",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    HyperShieldSettingsState.SMART_CHARGE_TARGET_OPTIONS.forEach { pct ->
                        val selected = targetPct == pct
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelectSmartChargeTarget(pct) }
                                .testTag("smart_charge_target_$pct"),
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) HyperEmerald else ObsidianInnerRow,
                            border = BorderStroke(1.dp, if (selected) HyperEmerald else ObsidianBorder),
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center,
                            ) {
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
                    Spacer(modifier = Modifier.height(14.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = HyperEmerald.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, HyperEmerald.copy(alpha = 0.42f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Target reached",
                                tint = HyperEmerald,
                                modifier = Modifier.size(18.dp),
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
fun LiveChargingCapsuleDetailScreen(
    battery: BatteryTelemetry,
    enabled: Boolean,
    chargingGlowMode: ChargingGlowMode,
    hasPostNotifications: Boolean,
    needsPromotedPermission: Boolean,
    onToggleEnabled: (Boolean) -> Unit,
    onSelectChargingGlowMode: (ChargingGlowMode) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onOpenPromotedSettings: () -> Unit,
    onPreviewClick: () -> Unit,
    onTestGlowClick: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val wattageText = if (battery.livePowerWatts >= 10f) {
        "${battery.livePowerWatts.roundToInt()}W"
    } else {
        "${"%.1f".format(Locale.US, battery.livePowerWatts)}W"
    }
    val tempText = "${"%.1f".format(Locale.US, battery.temperatureC)}°C"

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            GlassDetailTopBar(
                title = "Live Charging Capsule",
                subtitle = "Native status bar telemetry & top glow aura",
                onBack = onBack,
            )
        }

        item {
            LiquidGlassCard(
                modifier = Modifier.testTag("live_charging_capsule_card"),
                accentGlowColor = if (enabled && battery.isCharging) HyperCyan else null,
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
                            text = "Live Charging Capsule",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Show live charging wattage, battery percentage, and temperature in your system's native status bar capsule while charging.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Switch(
                        checked = enabled,
                        onCheckedChange = onToggleEnabled,
                        modifier = Modifier.testTag("live_charging_capsule_switch"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = HyperCyan,
                            uncheckedThumbColor = TextSecondary,
                            uncheckedTrackColor = ObsidianInnerRow,
                            uncheckedBorderColor = ObsidianBorder,
                        ),
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                when {
                    !hasPostNotifications -> {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(onClick = onRequestNotificationPermission)
                                .testTag("live_capsule_grant_notification_hint"),
                            shape = RoundedCornerShape(14.dp),
                            color = HyperAmber.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, HyperAmber.copy(alpha = 0.45f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.NotificationsActive,
                                    contentDescription = "Allow Notifications",
                                    tint = HyperAmber,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "Notification permission required — tap to allow Live Charging Capsule",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = HyperAmber,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                    needsPromotedPermission -> {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(onClick = onOpenPromotedSettings)
                                .testTag("live_capsule_promoted_permission_hint"),
                            shape = RoundedCornerShape(14.dp),
                            color = HyperCyan.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, HyperCyan.copy(alpha = 0.45f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.NotificationsActive,
                                    contentDescription = "Promoted Live Updates Settings",
                                    tint = HyperCyan,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "Allow Live Updates in Android Settings to show the status bar capsule",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = HyperCyan,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                    battery.isCharging -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ObsidianInnerSurface(
                                modifier = Modifier.weight(1f),
                                borderColor = HyperEmerald.copy(alpha = 0.35f),
                                contentPaddingHorizontal = 12.dp,
                                contentPaddingVertical = 12.dp,
                            ) {
                                Text(
                                    text = "⚡ $wattageText • ${battery.levelPercent}% • $tempText",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    color = HyperEmerald,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Surface(
                                modifier = Modifier
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable(onClick = onPreviewClick)
                                    .testTag("preview_live_capsule_button"),
                                shape = RoundedCornerShape(16.dp),
                                color = HyperCyan.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, HyperCyan.copy(alpha = 0.48f)),
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "Preview Capsule",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = HyperCyan,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }
                    else -> {
                        ObsidianInnerSurface(
                            contentPaddingHorizontal = 12.dp,
                            contentPaddingVertical = 10.dp,
                        ) {
                            Text(
                                text = if (enabled) {
                                    "Connect a charger to display the Live Charging Capsule automatically."
                                } else {
                                    "Live Charging Capsule is paused. Switch ON to show while charging."
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary,
                            )
                        }
                    }
                }
            }
        }

        // Charging Glow Effect Card
        item {
            LiquidGlassCard(
                modifier = Modifier.testTag("charging_glow_effect_card"),
                accentGlowColor = if (chargingGlowMode != ChargingGlowMode.OFF) HyperCyan else null,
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
                            text = "Charging Glow Effect",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Touch-through glowing aura radiating beneath the top status capsule when plugged in.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    StatusPill(
                        text = chargingGlowMode.label,
                        accentColor = if (chargingGlowMode == ChargingGlowMode.OFF) TextSecondary else HyperCyan,
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                GlassSegmentedBar(
                    options = ChargingGlowMode.entries,
                    selectedOption = chargingGlowMode,
                    labelProvider = { it.label },
                    onSelect = { selectedMode ->
                        if (selectedMode != ChargingGlowMode.OFF && !Settings.canDrawOverlays(context)) {
                            Toast.makeText(
                                context,
                                "Allow 'Display over other apps' to enable the Charging Glow Effect",
                                Toast.LENGTH_LONG,
                            ).show()
                            SystemSettingsNavigator.openOverlayPermissionSettings(context)
                        }
                        onSelectChargingGlowMode(selectedMode)
                    },
                    modifier = Modifier.testTag("charging_glow_mode_selector"),
                )

                Spacer(modifier = Modifier.height(14.dp))

                HyperGradientButton(
                    onClick = {
                        if (!Settings.canDrawOverlays(context)) {
                            Toast.makeText(
                                context,
                                "Allow 'Display over other apps' to preview the Charging Glow",
                                Toast.LENGTH_LONG,
                            ).show()
                            SystemSettingsNavigator.openOverlayPermissionSettings(context)
                        } else {
                            onTestGlowClick()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("test_charging_glow_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = "Test Glow",
                        tint = TextOnAccent,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Test Glow",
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
internal fun BatteryHealthCyclesCard(
    battery: BatteryTelemetry,
    intFormatter: NumberFormat,
) {
    val cycleText = if (battery.cycleCount >= 0) {
        "${intFormatter.format(battery.cycleCount)} cycles"
    } else {
        "Unsupported on OEM"
    }
    val cycleColor = when {
        battery.cycleCount < 0 -> TextSecondary
        battery.cycleCount >= 800 -> HyperRed
        battery.cycleCount >= 500 -> HyperAmber
        else -> HyperEmerald
    }

    val capacitySummary = when {
        battery.currentChargeMah > 0 && battery.estimatedFullMah > 0 ->
            "Current: ${intFormatter.format(battery.currentChargeMah)} mAh • Est. Full: ~${intFormatter.format(battery.estimatedFullMah)} mAh"
        battery.currentChargeMah > 0 ->
            "Current: ${intFormatter.format(battery.currentChargeMah)} mAh • Charge ≥15% to est. full"
        else ->
            "Charge counter unsupported on OEM"
    }

    LiquidGlassCard(
        modifier = Modifier.testTag("battery_health_cycles_card"),
        contentPadding = 18.dp,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Battery Health & Cycles",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Android 14+ Cycle Count & Real mAh Counter",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            StatusPill(
                text = battery.healthLabel,
                accentColor = if (battery.isHealthy) HyperEmerald else HyperRed,
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            CompactBatteryMetricTile(
                label = "Cycle Count",
                value = cycleText,
                valueColor = cycleColor,
                modifier = Modifier.weight(1f),
            )
            CompactBatteryMetricTile(
                label = "Est. Full mAh",
                value = if (battery.estimatedFullMah > 0) {
                    "~${intFormatter.format(battery.estimatedFullMah)} mAh"
                } else {
                    "--"
                },
                valueColor = if (battery.estimatedFullMah > 0) HyperCyan else TextSecondary,
                modifier = Modifier.weight(1f),
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        ObsidianInnerSurface(
            contentPaddingHorizontal = 12.dp,
            contentPaddingVertical = 10.dp,
        ) {
            Text(
                text = capacitySummary,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                ),
                color = if (battery.currentChargeMah > 0) TextPrimary else TextSecondary,
            )
        }
    }
}

@Composable
internal fun LivePowerThermalCurveCard(
    battery: BatteryTelemetry,
    points: List<BatteryCurvePoint>,
    testState: ChargerSpeedTestState,
    intFormatter: NumberFormat,
    onStartTest: () -> Unit,
    onStopTest: () -> Unit,
) {
    val powerLineColor = if (battery.isCharging) HyperEmerald else HyperCyan
    val tempLineColor = if (battery.temperatureC >= 42f) HyperRed else HyperAmber
    val stateLabel = if (battery.isCharging) "Charging" else "Discharging"
    val stateAccent = if (battery.isCharging) HyperEmerald else HyperCyan

    LiquidGlassCard(
        modifier = Modifier.testTag("live_power_thermal_curve_card"),
        accentGlowColor = if (testState.isRunning) HyperCyan else null,
        contentPadding = 18.dp,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Live Power & Thermal Curve",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Rolling ${points.size}/40 samples • 2s interval",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            StatusPill(
                text = stateLabel,
                accentColor = stateAccent,
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
                color = ObsidianInnerRow,
                border = BorderStroke(1.dp, ObsidianBorder),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(powerLineColor),
                    )
                    Text(
                        text = "Power: ${"%.1f".format(Locale.US, battery.livePowerWatts)}W",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = powerLineColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
                color = ObsidianInnerRow,
                border = BorderStroke(1.dp, ObsidianBorder),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(tempLineColor),
                    )
                    Text(
                        text = "Temp: ${"%.1f".format(Locale.US, battery.temperatureC)}°C",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = tempLineColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        PowerThermalDualLineGraph(
            points = points,
            powerColor = powerLineColor,
            tempColor = tempLineColor,
            modifier = Modifier
                .fillMaxWidth()
                .height(136.dp),
        )

        Spacer(modifier = Modifier.height(14.dp))

        if (testState.isRunning) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = HyperCyan.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, HyperCyan.copy(alpha = 0.55f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = "Testing Charger",
                            tint = HyperCyan,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Testing... ${testState.remainingSec}s",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = HyperCyan,
                        )
                    }
                }
                Surface(
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onStopTest)
                        .testTag("stop_charger_test_button"),
                    shape = RoundedCornerShape(16.dp),
                    color = HyperRed.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, HyperRed.copy(alpha = 0.55f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Stop,
                            contentDescription = "Stop Test",
                            tint = HyperRed,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Stop",
                            style = MaterialTheme.typography.labelLarge,
                            color = HyperRed,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            ObsidianInnerSurface(
                borderColor = HyperCyan.copy(alpha = 0.35f),
                contentPaddingHorizontal = 12.dp,
                contentPaddingVertical = 9.dp,
            ) {
                Text(
                    text = "Live • Peak: ${"%.1f".format(Locale.US, testState.livePeakWatts)}W • Avg: ${"%.1f".format(Locale.US, testState.liveAvgWatts)}W • ${intFormatter.format(testState.livePeakCurrentMa.roundToInt())} mA • ${"%.1f".format(Locale.US, testState.livePeakTempC)}°C",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                    ),
                    color = TextPrimary,
                )
            }
        } else {
            HyperGradientButton(
                onClick = onStartTest,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("start_charger_test_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Bolt,
                    contentDescription = "Test Charger (30s)",
                    tint = TextOnAccent,
                    modifier = Modifier.size(19.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Test Charger (30s)",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextOnAccent,
                    fontWeight = FontWeight.Bold,
                )
            }

            val summary = testState.lastSummary
            if (summary != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("charger_test_summary_card"),
                    shape = RoundedCornerShape(14.dp),
                    color = HyperEmerald.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, HyperEmerald.copy(alpha = 0.42f)),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Text(
                            text = if (summary.wasCharging) {
                                "Charger Speed Test Result (${summary.durationSec}s)"
                            } else {
                                "Power Draw Test Result (${summary.durationSec}s)"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = HyperEmerald,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Peak: ${"%.1f".format(Locale.US, summary.peakWatts)}W • Avg: ${"%.1f".format(Locale.US, summary.avgWatts)}W • Max Temp: ${"%.1f".format(Locale.US, summary.peakTempC)}°C",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = TextPrimary,
                        )
                        Text(
                            text = "Peak Current: ${intFormatter.format(summary.peakCurrentMa.roundToInt())} mA",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                            ),
                            color = TextSecondary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PowerThermalDualLineGraph(
    points: List<BatteryCurvePoint>,
    powerColor: Color,
    tempColor: Color,
    modifier: Modifier = Modifier,
) {
    val maxWatts = remember(points) {
        val peak = points.maxOfOrNull { it.powerWatts } ?: 0f
        max(10f, ceil((peak * 1.18f) / 5f) * 5f)
    }
    val minTempC = 20f
    val maxTempC = remember(points) {
        val peakT = points.maxOfOrNull { it.tempC } ?: 45f
        max(50f, ceil((peakT + 4f) / 5f) * 5f)
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(GraphTroughBg),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (w <= 16f || h <= 16f) return@Canvas

            val corner = 14.dp.toPx()
            drawRoundRect(
                color = GraphTroughBg,
                cornerRadius = CornerRadius(corner, corner),
            )
            drawRoundRect(
                color = Color(0x2EFFFFFF),
                cornerRadius = CornerRadius(corner, corner),
                style = Stroke(width = 1.dp.toPx()),
            )

            val padLeft = 10.dp.toPx()
            val padRight = 10.dp.toPx()
            val padTop = 18.dp.toPx()
            val padBottom = 14.dp.toPx()
            val plotW = (w - padLeft - padRight).coerceAtLeast(1f)
            val plotH = (h - padTop - padBottom).coerceAtLeast(1f)

            listOf(0.25f, 0.5f, 0.75f).forEach { frac ->
                val y = padTop + plotH * frac
                drawLine(
                    color = Color(0x22FFFFFF),
                    start = Offset(padLeft, y),
                    end = Offset(w - padRight, y),
                    strokeWidth = 0.8.dp.toPx(),
                )
            }

            if (points.isEmpty()) return@Canvas

            val count = points.size
            val powerOffsets = points.mapIndexed { idx, pt ->
                val x = if (count == 1) {
                    padLeft + plotW * 0.5f
                } else {
                    padLeft + (idx.toFloat() / (count - 1).toFloat()) * plotW
                }
                val normW = (pt.powerWatts / maxWatts).coerceIn(0f, 1f)
                val y = padTop + plotH * (1f - normW)
                Offset(x, y)
            }

            val tempSpan = (maxTempC - minTempC).coerceAtLeast(10f)
            val tempOffsets = points.mapIndexed { idx, pt ->
                val x = if (count == 1) {
                    padLeft + plotW * 0.5f
                } else {
                    padLeft + (idx.toFloat() / (count - 1).toFloat()) * plotW
                }
                val normT = ((pt.tempC - minTempC) / tempSpan).coerceIn(0f, 1f)
                val y = padTop + plotH * (1f - normT)
                Offset(x, y)
            }

            if (count == 1) {
                drawCircle(color = powerColor, radius = 4.dp.toPx(), center = powerOffsets.first())
                drawCircle(color = tempColor, radius = 4.dp.toPx(), center = tempOffsets.first())
                return@Canvas
            }

            val powerFill = Path().apply {
                moveTo(powerOffsets.first().x, padTop + plotH)
                lineTo(powerOffsets.first().x, powerOffsets.first().y)
                for (i in 1 until powerOffsets.size) {
                    val prev = powerOffsets[i - 1]
                    val curr = powerOffsets[i]
                    val midX = (prev.x + curr.x) * 0.5f
                    cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                }
                lineTo(powerOffsets.last().x, padTop + plotH)
                close()
            }
            drawPath(
                path = powerFill,
                brush = Brush.verticalGradient(
                    colors = listOf(powerColor.copy(alpha = 0.24f), Color.Transparent),
                    startY = padTop,
                    endY = padTop + plotH,
                ),
            )

            val powerLine = Path().apply {
                moveTo(powerOffsets.first().x, powerOffsets.first().y)
                for (i in 1 until powerOffsets.size) {
                    val prev = powerOffsets[i - 1]
                    val curr = powerOffsets[i]
                    val midX = (prev.x + curr.x) * 0.5f
                    cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                }
            }
            drawPath(
                path = powerLine,
                color = powerColor,
                style = Stroke(
                    width = 2.4.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                ),
            )

            val tempLine = Path().apply {
                moveTo(tempOffsets.first().x, tempOffsets.first().y)
                for (i in 1 until tempOffsets.size) {
                    val prev = tempOffsets[i - 1]
                    val curr = tempOffsets[i]
                    val midX = (prev.x + curr.x) * 0.5f
                    cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                }
            }
            drawPath(
                path = tempLine,
                color = tempColor,
                style = Stroke(
                    width = 2.0.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                ),
            )

            drawCircle(color = powerColor, radius = 3.2.dp.toPx(), center = powerOffsets.last())
            drawCircle(color = tempColor, radius = 3.0.dp.toPx(), center = tempOffsets.last())
        }

        Text(
            text = "${maxWatts.roundToInt()}W",
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 9.sp,
            ),
            color = powerColor.copy(alpha = 0.85f),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 8.dp, top = 4.dp),
        )
        Text(
            text = "${maxTempC.roundToInt()}°C",
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 9.sp,
            ),
            color = tempColor.copy(alpha = 0.85f),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(end = 8.dp, top = 4.dp),
        )
        Text(
            text = "0W",
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 9.sp,
            ),
            color = TextSecondary.copy(alpha = 0.65f),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 8.dp, bottom = 3.dp),
        )
        Text(
            text = "${minTempC.roundToInt()}°C",
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 9.sp,
            ),
            color = TextSecondary.copy(alpha = 0.65f),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 8.dp, bottom = 3.dp),
        )
    }
}

@Composable
internal fun CompactBatteryMetricTile(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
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
                style = MaterialTheme.typography.titleSmall.copy(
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
