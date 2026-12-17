package com.rahuldebnath.hypershield.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.rahuldebnath.hypershield.data.HyperShieldSettingsState
import com.rahuldebnath.hypershield.hardware.BatteryTelemetry
import com.rahuldebnath.hypershield.hardware.DeviceHardwareInfo
import com.rahuldebnath.hypershield.hardware.HardwareTelemetry
import com.rahuldebnath.hypershield.hardware.LiveCapsuleSupport
import com.rahuldebnath.hypershield.hardware.RamTelemetry
import com.rahuldebnath.hypershield.hardware.SystemSettingsNavigator
import com.rahuldebnath.hypershield.ui.BatteryCurvePoint
import com.rahuldebnath.hypershield.ui.ChargerSpeedTestState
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
import com.rahuldebnath.hypershield.ui.theme.ObsidianInnerRow
import com.rahuldebnath.hypershield.ui.theme.TextPrimary
import com.rahuldebnath.hypershield.ui.theme.TextSecondary
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt

private val GraphTroughBg = Color(0xFF090E1A)

@Composable
fun BatteryScreen(
    battery: BatteryTelemetry,
    batteryCurvePoints: List<BatteryCurvePoint>,
    chargerTestState: ChargerSpeedTestState,
    deviceInfo: DeviceHardwareInfo,
    ram: RamTelemetry,
    isPowerSaveMode: Boolean,
    settings: HyperShieldSettingsState,
    onStartChargerTest: () -> Unit,
    onStopChargerTest: () -> Unit,
    onToggleSmartChargeAlarm: (Boolean) -> Unit,
    onSelectSmartChargeTarget: (Int) -> Unit,
    onToggleLiveChargingCapsule: (Boolean) -> Unit = {},
    onPreviewLiveCapsule: () -> Boolean = { false },
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val isLiveCapsuleSupported = remember(context) { LiveCapsuleSupport.isSupported(context) }
    val supportsAndroid16Capsule = remember(context) { LiveCapsuleSupport.supportsAndroid16LiveUpdates(context) }

    var hasPostNotifications by remember {
        mutableStateOf(LiveCapsuleSupport.hasPostNotificationPermission(context))
    }
    var hasPromotedPermission by remember {
        mutableStateOf(!supportsAndroid16Capsule || LiveCapsuleSupport.canPostPromotedNotifications(context))
    }

    fun refreshCapsulePermissions() {
        hasPostNotifications = LiveCapsuleSupport.hasPostNotificationPermission(context)
        hasPromotedPermission = !supportsAndroid16Capsule || LiveCapsuleSupport.canPostPromotedNotifications(context)
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshCapsulePermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasPostNotifications = granted || LiveCapsuleSupport.hasPostNotificationPermission(context)
        hasPromotedPermission = !supportsAndroid16Capsule || LiveCapsuleSupport.canPostPromotedNotifications(context)
        if (granted && settings.liveChargingCapsuleEnabled && battery.isCharging) {
            onPreviewLiveCapsule()
        }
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
                    LiveCapsuleSupport.openPromotedNotificationSettings(context)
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
    val intFormatter = remember { NumberFormat.getIntegerInstance(Locale.US) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // 1. Live Battery Hero Card with 3 compact inner dark metric tiles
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
                            text = "(${"%.1f".format(Locale.US, battery.livePowerWatts)}W) • ${battery.healthLabel}",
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
                        value = "${"%.1f".format(Locale.US, battery.temperatureC)}°C",
                        valueColor = when {
                            battery.temperatureC >= 42f -> HyperRed
                            battery.temperatureC >= 38f -> HyperAmber
                            else -> TextPrimary
                        },
                        modifier = Modifier.weight(1f),
                    )
                    CompactBatteryMetricTile(
                        label = "Voltage",
                        value = "${"%.2f".format(Locale.US, voltageVolts)}V",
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

        // 2. Live Power & Thermal Curve Graph + 1-Tap 30s Charger/Cable Speed Test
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

        // 3. Android 14+ Battery Health & Cycles + Real mAh Capacity Card
        item {
            BatteryHealthCyclesCard(
                battery = battery,
                intFormatter = intFormatter,
            )
        }

        // 4. System Power Mode Card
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

        // 5. Live CPU / RAM Card with right System Usage pill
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

        // 6. Smart Charging Alarm Card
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

        // 7. Live Charging Capsule (rendered ONLY on supported Android 16+ or HyperOS 3+ devices)
        if (isLiveCapsuleSupported) {
            item {
                LiveChargingCapsuleCard(
                    battery = battery,
                    enabled = settings.liveChargingCapsuleEnabled,
                    hasPostNotifications = hasPostNotifications,
                    needsPromotedPermission = supportsAndroid16Capsule && !hasPromotedPermission,
                    onToggleEnabled = { nextEnabled ->
                        if (nextEnabled) {
                            requestNotificationPermissionIfNeeded()
                        }
                        onToggleLiveChargingCapsule(nextEnabled)
                    },
                    onRequestNotificationPermission = {
                        requestNotificationPermissionIfNeeded()
                    },
                    onOpenPromotedSettings = {
                        LiveCapsuleSupport.openPromotedNotificationSettings(context)
                    },
                    onPreviewClick = {
                        val posted = onPreviewLiveCapsule()
                        val msg = if (posted) {
                            "Live Charging Capsule updated"
                        } else {
                            "Allow notifications to preview the capsule"
                        }
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    },
                )
            }
        }
    }
}

@Composable
private fun LiveChargingCapsuleCard(
    battery: BatteryTelemetry,
    enabled: Boolean,
    hasPostNotifications: Boolean,
    needsPromotedPermission: Boolean,
    onToggleEnabled: (Boolean) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onOpenPromotedSettings: () -> Unit,
    onPreviewClick: () -> Unit,
) {
    val wattageText = if (battery.livePowerWatts >= 10f) {
        "${battery.livePowerWatts.roundToInt()}W"
    } else {
        "${"%.1f".format(Locale.US, battery.livePowerWatts)}W"
    }
    val tempText = "${"%.1f".format(Locale.US, battery.temperatureC)}°C"

    ObsidianCard(
        modifier = Modifier.testTag("live_charging_capsule_card"),
        borderColor = if (enabled && battery.isCharging) HyperCyan.copy(alpha = 0.55f) else ObsidianBorder,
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
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Show live charging speed, battery percentage, and temperature in your system's native status bar capsule while charging.",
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

        Spacer(modifier = Modifier.height(12.dp))

        when {
            !hasPostNotifications -> {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onRequestNotificationPermission)
                        .testTag("live_capsule_grant_notification_hint"),
                    shape = RoundedCornerShape(12.dp),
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
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onOpenPromotedSettings)
                        .testTag("live_capsule_promoted_permission_hint"),
                    shape = RoundedCornerShape(12.dp),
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
                        contentPaddingVertical = 10.dp,
                    ) {
                        Text(
                            text = "$wattageText • ${battery.levelPercent}% • $tempText",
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
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onPreviewClick)
                            .testTag("preview_live_capsule_button"),
                        shape = RoundedCornerShape(12.dp),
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

@Composable
private fun BatteryHealthCyclesCard(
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

    ObsidianCard(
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
private fun LivePowerThermalCurveCard(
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

    ObsidianCard(
        modifier = Modifier.testTag("live_power_thermal_curve_card"),
        borderColor = if (testState.isRunning) HyperCyan.copy(alpha = 0.55f) else ObsidianBorder,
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

        // Crisp Legend Row: Live W | Live °C
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(10.dp),
                color = ObsidianInnerRow,
                border = BorderStroke(1.dp, ObsidianBorder),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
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
                shape = RoundedCornerShape(10.dp),
                color = ObsidianInnerRow,
                border = BorderStroke(1.dp, ObsidianBorder),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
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

        // Dual-Line Compose Canvas Graph (Power W + Temp °C)
        PowerThermalDualLineGraph(
            points = points,
            powerColor = powerLineColor,
            tempColor = tempLineColor,
            modifier = Modifier
                .fillMaxWidth()
                .height(132.dp),
        )

        Spacer(modifier = Modifier.height(14.dp))

        // 1-Tap Charger / Cable Speed Test (30s)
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
                    shape = RoundedCornerShape(14.dp),
                    color = HyperCyan.copy(alpha = 0.14f),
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
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onStopTest)
                        .testTag("stop_charger_test_button"),
                    shape = RoundedCornerShape(14.dp),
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
                    tint = Color(0xFF001B20),
                    modifier = Modifier.size(19.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Test Charger (30s)",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color(0xFF001B20),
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
                    shape = RoundedCornerShape(12.dp),
                    color = HyperEmerald.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, HyperEmerald.copy(alpha = 0.4f)),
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
            .clip(RoundedCornerShape(12.dp))
            .background(GraphTroughBg),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (w <= 16f || h <= 16f) return@Canvas

            val corner = 12.dp.toPx()
            drawRoundRect(
                color = GraphTroughBg,
                cornerRadius = CornerRadius(corner, corner),
            )
            drawRoundRect(
                color = Color(0xFF1E293B),
                cornerRadius = CornerRadius(corner, corner),
                style = Stroke(width = 1.dp.toPx()),
            )

            val padLeft = 10.dp.toPx()
            val padRight = 10.dp.toPx()
            val padTop = 18.dp.toPx()
            val padBottom = 14.dp.toPx()
            val plotW = (w - padLeft - padRight).coerceAtLeast(1f)
            val plotH = (h - padTop - padBottom).coerceAtLeast(1f)

            // Subtle horizontal grid lines
            listOf(0.25f, 0.5f, 0.75f).forEach { frac ->
                val y = padTop + plotH * frac
                drawLine(
                    color = Color(0x1F94A3B8),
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

            // Smooth fill under Power (W) line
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

            // Power (W) curve stroke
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

            // Temp (°C) curve stroke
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

            // Highlight latest endpoints
            drawCircle(color = powerColor, radius = 3.2.dp.toPx(), center = powerOffsets.last())
            drawCircle(color = tempColor, radius = 3.0.dp.toPx(), center = tempOffsets.last())
        }

        // Top-left Power scale & Top-right Temp scale labels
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
