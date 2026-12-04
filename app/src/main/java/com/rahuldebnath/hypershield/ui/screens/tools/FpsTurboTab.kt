package com.rahuldebnath.hypershield.ui.screens.tools

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.rahuldebnath.hypershield.data.FpsOverlayPreset
import com.rahuldebnath.hypershield.data.HyperShieldSettingsState
import com.rahuldebnath.hypershield.hardware.DeviceHardwareInfo
import com.rahuldebnath.hypershield.hardware.HardwareTelemetry
import com.rahuldebnath.hypershield.hardware.InstalledAppEntry
import com.rahuldebnath.hypershield.hardware.SystemSettingsNavigator
import com.rahuldebnath.hypershield.ui.PermissionSnapshot
import com.rahuldebnath.hypershield.ui.components.AppIconThumbnail
import com.rahuldebnath.hypershield.ui.components.ObsidianCard
import com.rahuldebnath.hypershield.ui.components.SectionHeader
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
import kotlin.math.roundToInt

@Composable
fun FpsTurboTab(
    settings: HyperShieldSettingsState,
    permissions: PermissionSnapshot,
    deviceInfo: DeviceHardwareInfo,
    isFpsServiceRunning: Boolean,
    overlayNotice: String?,
    onDismissOverlayNotice: () -> Unit,
    launcherApps: List<InstalledAppEntry>,
    onToggleAlwaysShow: (Boolean) -> Unit,
    onToggleAutoGamesOnly: (Boolean) -> Unit,
    onToggleSidebarAlwaysShow: (Boolean) -> Unit,
    onToggleSidebarAutoGamesOnly: (Boolean) -> Unit,
    onSelectPreset: (FpsOverlayPreset) -> Unit,
    onPreviewOverlayAppearance: (widthDp: Int, heightDp: Int, scale: Float, opacity: Float) -> Unit,
    onChangeWidthDp: (Int) -> Unit,
    onChangeHeightDp: (Int) -> Unit,
    onChangeScale: (Float) -> Unit,
    onChangeOpacity: (Float) -> Unit,
    onPreviewEdgeHandleAppearance: (widthDp: Int, heightDp: Int, opacity: Float) -> Unit,
    onChangeEdgeHandleWidthDp: (Int) -> Unit,
    onChangeEdgeHandleHeightDp: (Int) -> Unit,
    onChangeEdgeHandleOpacity: (Float) -> Unit,
    onToggleLockHudPosition: (Boolean) -> Unit,
    onSelectTelemetryRefreshMs: (Long) -> Unit,
    onToggleThermalAlert: (Boolean) -> Unit,
    onSelectThermalThresholdC: (Int) -> Unit,
    onToggleLiveNetSpeed: (Boolean) -> Unit,
    onAddGame: (String) -> Unit,
    onRemoveGame: (String) -> Unit,
    onToggleAutoFpsGame: (String, Boolean) -> Unit,
    onRefreshPermissions: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var showAddGamePicker by remember { mutableStateOf(false) }
    var localPermissionHint by remember { mutableStateOf<String?>(null) }

    // Smooth local slider states synced with DataStore; service live-preview is throttled to 120ms
    var sliderWidthDp by remember(settings.fpsOverlayWidthDp) {
        mutableFloatStateOf(settings.fpsOverlayWidthDp.toFloat())
    }
    var sliderHeightDp by remember(settings.fpsOverlayHeightDp) {
        mutableFloatStateOf(settings.fpsOverlayHeightDp.toFloat())
    }
    var sliderScale by remember(settings.fpsOverlayScale) {
        mutableFloatStateOf(settings.fpsOverlayScale)
    }
    var sliderOpacity by remember(settings.fpsOverlayOpacity) {
        mutableFloatStateOf(settings.fpsOverlayOpacity)
    }
    var edgeHandleWidthDp by remember(settings.edgeHandleWidthDp) {
        mutableFloatStateOf(settings.edgeHandleWidthDp.toFloat())
    }
    var edgeHandleHeightDp by remember(settings.edgeHandleHeightDp) {
        mutableFloatStateOf(settings.edgeHandleHeightDp.toFloat())
    }
    var edgeHandleOpacity by remember(settings.edgeHandleOpacity) {
        mutableFloatStateOf(settings.edgeHandleOpacity)
    }
    var lastLiveSyncElapsedMs by remember { mutableLongStateOf(0L) }
    var lastEdgeSyncElapsedMs by remember { mutableLongStateOf(0L) }

    fun pushThrottledPreview(
        widthDp: Float = sliderWidthDp,
        heightDp: Float = sliderHeightDp,
        scale: Float = sliderScale,
        opacity: Float = sliderOpacity,
    ) {
        val now = SystemClock.elapsedRealtime()
        if (now - lastLiveSyncElapsedMs >= 120L) {
            lastLiveSyncElapsedMs = now
            onPreviewOverlayAppearance(
                widthDp.roundToInt(),
                heightDp.roundToInt(),
                scale,
                opacity,
            )
        }
    }

    fun pushThrottledEdgeHandlePreview(
        widthDp: Float = edgeHandleWidthDp,
        heightDp: Float = edgeHandleHeightDp,
        opacity: Float = edgeHandleOpacity,
    ) {
        val now = SystemClock.elapsedRealtime()
        if (now - lastEdgeSyncElapsedMs >= 120L) {
            lastEdgeSyncElapsedMs = now
            onPreviewEdgeHandleAppearance(
                widthDp.roundToInt(),
                heightDp.roundToInt(),
                opacity,
            )
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (!granted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            localPermissionHint = "Notifications are optional, but enabling them keeps the Floating FPS HUD status visible on Android 13+."
        }
        onRefreshPermissions()
    }

    fun requestNotificationIfNeeded() {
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
                } catch (_: SecurityException) {
                    localPermissionHint = "Enable Notifications for HyperShield in App Info if the FPS HUD notification is hidden."
                } catch (_: IllegalStateException) {
                    // Safely ignore if activity cannot launch runtime prompt
                } catch (_: Exception) {
                    // Safely ignore if activity cannot launch runtime prompt
                }
            }
        }
    }

    val appLookup = remember(launcherApps) { launcherApps.associateBy { it.packageName } }
    val selectedGames = remember(settings.selectedGamePackages, appLookup) {
        settings.selectedGamePackages.mapNotNull { pkg ->
            appLookup[pkg] ?: InstalledAppEntry(
                packageName = pkg,
                appName = pkg.substringAfterLast('.'),
                versionName = "",
                isSystemApp = false,
                isLaunchable = true,
                icon = null,
            )
        }.sortedBy { it.appName.lowercase() }
    }

    if (showAddGamePicker) {
        AddGamePickerDialog(
            allApps = launcherApps,
            alreadyAdded = settings.selectedGamePackages,
            onAddGame = { pkg -> onAddGame(pkg) },
            onDismiss = { showAddGamePicker = false },
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Status Banner Card
        item {
            ObsidianCard(
                borderColor = if (isFpsServiceRunning) HyperEmerald.copy(alpha = 0.5f) else ObsidianBorder,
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
                            imageVector = Icons.Rounded.Speed,
                            contentDescription = "FPS Turbo",
                            tint = if (isFpsServiceRunning) HyperEmerald else HyperCyan,
                            modifier = Modifier.size(24.dp),
                        )
                        Column {
                            Text(
                                text = "Display FPS / Hz HUD (Zero-Root)",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "Live display/compositor frame rate • ${deviceInfo.refreshRateHz}Hz Panel",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }
                    }
                    StatusPill(
                        text = if (isFpsServiceRunning) "ACTIVE" else "STANDBY",
                        accentColor = if (isFpsServiceRunning) HyperEmerald else TextSecondary,
                    )
                }
            }
        }

        // Graceful Permission / Fallback Notice Banner
        val activeBanner = overlayNotice ?: localPermissionHint
        if (!activeBanner.isNullOrBlank()) {
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = HyperAmber.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, HyperAmber.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("fps_permission_notice_banner"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = activeBanner,
                            style = MaterialTheme.typography.bodySmall,
                            color = HyperAmber,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = {
                                localPermissionHint = null
                                onDismissOverlayNotice()
                            },
                            modifier = Modifier.size(32.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Dismiss notice",
                                tint = HyperAmber,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        }

        // Permission Helper Cards
        item {
            SectionHeader(
                title = "Required Permissions",
                subtitle = "Zero root or ADB needed — uses standard Android permissions",
            )
            Spacer(modifier = Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PermissionHelperRow(
                    icon = Icons.Rounded.Layers,
                    title = "Display over other apps",
                    subtitle = "Draws the draggable FPS HUD on top of games and apps",
                    isGranted = permissions.hasOverlay,
                    buttonTestTag = "fps_grant_overlay_button",
                    onGrantClick = { SystemSettingsNavigator.openOverlayPermissionSettings(context) },
                )
                PermissionHelperRow(
                    icon = Icons.Rounded.QueryStats,
                    title = "Usage Access",
                    subtitle = "Detects selected games in real time for Auto-Game mode",
                    isGranted = permissions.hasUsageAccess,
                    buttonTestTag = "fps_grant_usage_button",
                    onGrantClick = { SystemSettingsNavigator.openUsageAccessSettings(context) },
                )
            }
        }

        // Play-Protect-Safe Background Survival Controls (Battery Unrestricted + Conditional Xiaomi/Redmi/Poco Autostart)
        item {
            val isXiaomiOem = remember { HardwareTelemetry.isXiaomiOemDevice() }
            ObsidianCard(
                borderColor = if (permissions.isBatteryUnrestricted) {
                    HyperEmerald.copy(alpha = 0.5f)
                } else {
                    HyperCyan.copy(alpha = 0.45f)
                },
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BatteryChargingFull,
                            contentDescription = "Background Survival",
                            tint = if (permissions.isBatteryUnrestricted) HyperEmerald else HyperCyan,
                            modifier = Modifier.size(22.dp),
                        )
                        Column {
                            Text(
                                text = "Background Survival",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "Prevent Android from sleeping the Floating FPS HUD and Edge Sidebar during gameplay.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    StatusPill(
                        text = if (permissions.isBatteryUnrestricted) "UNRESTRICTED" else "OPTIMIZED",
                        accentColor = if (permissions.isBatteryUnrestricted) HyperEmerald else HyperAmber,
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = { SystemSettingsNavigator.openBatteryOptimizationSettings(context) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("fps_battery_unrestricted_button"),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (permissions.isBatteryUnrestricted) HyperEmerald else HyperCyan,
                            contentColor = Color(0xFF001F24),
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BatteryChargingFull,
                            contentDescription = "Battery Unrestricted",
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (permissions.isBatteryUnrestricted) "Battery Unrestricted" else "Set Unrestricted",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    if (isXiaomiOem) {
                        OutlinedButton(
                            onClick = { SystemSettingsNavigator.openXiaomiAutostartSettings(context) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("fps_oem_autostart_button"),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, HyperCyan.copy(alpha = 0.65f)),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = "OEM Autostart",
                                tint = HyperCyan,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "OEM Autostart",
                                color = HyperCyan,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        // Dual Independent Mode Switches
        item {
            ObsidianCard {
                Text(
                    text = "Dual Display Modes",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "Control Normal Use and Selected Games independently",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
                Spacer(modifier = Modifier.height(14.dp))

                // Mode A: Always Show (Normal Use)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Always Show (Normal Use)",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                        )
                        Text(
                            text = "Keep floating FPS visible everywhere during normal phone use",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Switch(
                        checked = settings.fpsAlwaysShow,
                        onCheckedChange = { checked ->
                            if (checked && !permissions.hasOverlay) {
                                localPermissionHint = "Grant 'Display over other apps' first, then return to enable Always Show."
                                SystemSettingsNavigator.openOverlayPermissionSettings(context)
                            } else {
                                localPermissionHint = null
                                if (checked) requestNotificationIfNeeded()
                                onToggleAlwaysShow(checked)
                            }
                        },
                        modifier = Modifier.testTag("fps_always_show_switch"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color(0xFF001F24),
                            checkedTrackColor = HyperCyan,
                        ),
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Mode B: Only Selected Games (Auto)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Only Selected Games (Auto)",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                        )
                        Text(
                            text = "Auto-shows ONLY when a checked game is in foreground, hides on exit",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Switch(
                        checked = settings.fpsAutoGamesOnly,
                        onCheckedChange = { checked ->
                            when {
                                checked && !permissions.hasOverlay -> {
                                    localPermissionHint = "Grant 'Display over other apps' first so the FPS HUD can render over games."
                                    SystemSettingsNavigator.openOverlayPermissionSettings(context)
                                }
                                checked && !permissions.hasUsageAccess -> {
                                    localPermissionHint = "Grant 'Usage Access' so HyperShield can detect when your selected games open."
                                    SystemSettingsNavigator.openUsageAccessSettings(context)
                                }
                                else -> {
                                    localPermissionHint = null
                                    if (checked) requestNotificationIfNeeded()
                                    onToggleAutoGamesOnly(checked)
                                }
                            }
                        },
                        modifier = Modifier.testTag("fps_auto_games_switch"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color(0xFF002116),
                            checkedTrackColor = HyperEmerald,
                        ),
                    )
                }
            }
        }

        // Adjustable Size, Presets, Opacity & DND Controls
        item {
            ObsidianCard {
                Text(
                    text = "HUD Appearance & Size",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "Applied live without restarting the floating HUD",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Live Preview Box matching the real floating overlay dimensions & style
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(ObsidianBg)
                        .padding(horizontal = 8.dp, vertical = 14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    val previewW = sliderWidthDp.dp.coerceAtMost(maxWidth)
                    val previewH = sliderHeightDp.dp
                    val padV = if (sliderHeightDp <= 68f) 6.dp else 8.dp
                    val showPreviewSparkline = settings.fpsOverlayPreset != FpsOverlayPreset.MINI &&
                        sliderHeightDp >= if (settings.fpsOverlayPreset == FpsOverlayPreset.LARGE) 86f else 74f

                    Surface(
                        modifier = Modifier
                            .width(previewW)
                            .height(previewH)
                            .alpha(sliderOpacity),
                        shape = RoundedCornerShape(18.dp),
                        color = Color(0xE60B0F17),
                        border = BorderStroke(1.5.dp, Color(0x8000E5FF)),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 12.dp, vertical = padV),
                            verticalArrangement = if (showPreviewSparkline) {
                                Arrangement.spacedBy(2.dp)
                            } else {
                                Arrangement.Center
                            },
                        ) {
                            val previewNetSuffix = if (settings.showLiveNetSpeed) " • ↓ 124 KB/s" else ""
                            when (settings.fpsOverlayPreset) {
                                FpsOverlayPreset.MINI -> {
                                    Text(
                                        text = "${deviceInfo.refreshRateHz} FPS/Hz • 34.2°C$previewNetSuffix",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = (13f * sliderScale).sp,
                                        ),
                                        color = HyperEmerald,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                FpsOverlayPreset.MEDIUM -> {
                                    Text(
                                        text = "Display: ${deviceInfo.refreshRateHz} FPS / ${deviceInfo.refreshRateHz}Hz",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = (14f * sliderScale).sp,
                                        ),
                                        color = HyperEmerald,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "8.3 ms • 34.2°C$previewNetSuffix",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = (11f * sliderScale).sp,
                                        ),
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                FpsOverlayPreset.LARGE -> {
                                    Text(
                                        text = "Display FPS: ${deviceInfo.refreshRateHz} / ${deviceInfo.refreshRateHz}Hz",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = (14.5f * sliderScale).sp,
                                        ),
                                        color = HyperEmerald,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "Frame: 8.3 ms • Temp: 34.2°C",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = (11f * sliderScale).sp,
                                        ),
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = if (settings.showLiveNetSpeed) {
                                            "RAM: 4.12 GB • ↓ 124 KB/s"
                                        } else {
                                            "Free RAM: 4.12 GB"
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = (10.5f * sliderScale).sp,
                                        ),
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }

                            if (showPreviewSparkline) {
                                Spacer(modifier = Modifier.height(3.dp))
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f),
                                ) {
                                    val w = size.width
                                    val h = size.height
                                    if (w > 12f && h > 8f) {
                                        drawRoundRect(
                                            color = Color(0xFF0F172A),
                                            cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                                        )
                                        drawLine(
                                            color = Color(0x2694A3B8),
                                            start = Offset(4.dp.toPx(), h * 0.5f),
                                            end = Offset(w - 4.dp.toPx(), h * 0.5f),
                                            strokeWidth = 1.dp.toPx(),
                                        )
                                        val pts = listOf(0.74f, 0.80f, 0.78f, 0.88f, 0.85f, 0.92f, 0.90f, 0.95f)
                                        val pad = 5.dp.toPx()
                                        val stepX = (w - pad * 2f) / (pts.size - 1)
                                        val path = Path()
                                        pts.forEachIndexed { idx, norm ->
                                            val x = pad + idx * stepX
                                            val y = (h - pad) - norm * (h - pad * 2f)
                                            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                                        }
                                        drawPath(
                                            path = path,
                                            color = HyperEmerald,
                                            style = Stroke(
                                                width = 2.dp.toPx(),
                                                cap = StrokeCap.Round,
                                                join = StrokeJoin.Round,
                                            ),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Size Preset Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FpsOverlayPreset.entries.forEach { preset ->
                        val selected = settings.fpsOverlayPreset == preset
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSelectPreset(preset) }
                                .testTag("fps_preset_${preset.id.lowercase()}"),
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) HyperCyan.copy(alpha = 0.18f) else ObsidianCardElevated,
                            border = BorderStroke(1.dp, if (selected) HyperCyan else ObsidianBorder),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = preset.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) HyperCyan else TextSecondary,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 1. Overlay Width Slider (130dp to 300dp)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Overlay Width",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary,
                    )
                    Text(
                        text = "${sliderWidthDp.roundToInt()} dp",
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = HyperCyan,
                    )
                }
                Slider(
                    value = sliderWidthDp,
                    onValueChange = { value ->
                        sliderWidthDp = value
                        pushThrottledPreview(widthDp = value)
                    },
                    onValueChangeFinished = {
                        onChangeWidthDp(sliderWidthDp.roundToInt())
                    },
                    valueRange = HyperShieldSettingsState.MIN_OVERLAY_WIDTH_DP.toFloat()..
                        HyperShieldSettingsState.MAX_OVERLAY_WIDTH_DP.toFloat(),
                    modifier = Modifier.testTag("fps_width_slider"),
                    colors = SliderDefaults.colors(
                        thumbColor = HyperCyan,
                        activeTrackColor = HyperCyan,
                        inactiveTrackColor = ObsidianBorder,
                    ),
                )

                // 2. Overlay Height Slider (56dp to 180dp)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Overlay Height",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary,
                    )
                    Text(
                        text = "${sliderHeightDp.roundToInt()} dp",
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = HyperCyan,
                    )
                }
                Slider(
                    value = sliderHeightDp,
                    onValueChange = { value ->
                        sliderHeightDp = value
                        pushThrottledPreview(heightDp = value)
                    },
                    onValueChangeFinished = {
                        onChangeHeightDp(sliderHeightDp.roundToInt())
                    },
                    valueRange = HyperShieldSettingsState.MIN_OVERLAY_HEIGHT_DP.toFloat()..
                        HyperShieldSettingsState.MAX_OVERLAY_HEIGHT_DP.toFloat(),
                    modifier = Modifier.testTag("fps_height_slider"),
                    colors = SliderDefaults.colors(
                        thumbColor = HyperCyan,
                        activeTrackColor = HyperCyan,
                        inactiveTrackColor = ObsidianBorder,
                    ),
                )

                // 3. Text & Content Scale Slider (0.70f to 1.35f)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Text & Content Scale",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary,
                    )
                    Text(
                        text = "${(sliderScale * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = HyperCyan,
                    )
                }
                Slider(
                    value = sliderScale,
                    onValueChange = { value ->
                        sliderScale = value
                        pushThrottledPreview(scale = value)
                    },
                    onValueChangeFinished = {
                        onChangeScale(sliderScale)
                    },
                    valueRange = HyperShieldSettingsState.MIN_OVERLAY_SCALE..
                        HyperShieldSettingsState.MAX_OVERLAY_SCALE,
                    modifier = Modifier.testTag("fps_scale_slider"),
                    colors = SliderDefaults.colors(
                        thumbColor = HyperCyan,
                        activeTrackColor = HyperCyan,
                        inactiveTrackColor = ObsidianBorder,
                    ),
                )

                // 4. Overlay Opacity Slider (0.40f to 1.0f)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Overlay Opacity",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary,
                    )
                    Text(
                        text = "${(sliderOpacity * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = HyperCyan,
                    )
                }
                Slider(
                    value = sliderOpacity,
                    onValueChange = { value ->
                        sliderOpacity = value
                        pushThrottledPreview(opacity = value)
                    },
                    onValueChangeFinished = {
                        onChangeOpacity(sliderOpacity)
                    },
                    valueRange = HyperShieldSettingsState.MIN_OVERLAY_OPACITY..
                        HyperShieldSettingsState.MAX_OVERLAY_OPACITY,
                    modifier = Modifier.testTag("fps_opacity_slider"),
                    colors = SliderDefaults.colors(
                        thumbColor = HyperCyan,
                        activeTrackColor = HyperCyan,
                        inactiveTrackColor = ObsidianBorder,
                    ),
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Do Not Disturb Toggle
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ObsidianCardElevated,
                    border = BorderStroke(1.dp, ObsidianBorder),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DoNotDisturbOn,
                                contentDescription = "Do Not Disturb",
                                tint = HyperAmber,
                                modifier = Modifier.size(20.dp),
                            )
                            Column {
                                Text(
                                    text = "Do Not Disturb",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                )
                                Text(
                                    text = if (permissions.hasDndAccess) {
                                        "Silence alerts while gaming"
                                    } else {
                                        "Tap toggle to grant DND Policy access"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                )
                            }
                        }
                        Switch(
                            checked = permissions.isDndActive,
                            onCheckedChange = { enable ->
                                SystemSettingsNavigator.toggleDndMode(context, enable)
                                onRefreshPermissions()
                            },
                            modifier = Modifier.testTag("fps_dnd_switch"),
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color(0xFF281800),
                                checkedTrackColor = HyperAmber,
                            ),
                        )
                    }
                }
            }
        }

        // HUD Position Lock, Telemetry Refresh Rate, Thermal Alert & Live Net Speed Card
        item {
            ObsidianCard(
                borderColor = if (settings.thermalAlertEnabled) HyperRed.copy(alpha = 0.4f) else ObsidianBorder,
            ) {
                Text(
                    text = "HUD Controls & Alerts",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "Gameplay lock, battery-friendly polling, live net speed & thermal guard",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )

                Spacer(modifier = Modifier.height(14.dp))

                // 1. Lock HUD Position Switch
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "Lock HUD Position",
                            tint = if (settings.lockHudPosition) HyperCyan else TextSecondary,
                            modifier = Modifier.size(20.dp),
                        )
                        Column {
                            Text(
                                text = "Lock HUD Position",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                            )
                            Text(
                                text = "Disable drag-to-move so accidental taps during gameplay pass through",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Switch(
                        checked = settings.lockHudPosition,
                        onCheckedChange = onToggleLockHudPosition,
                        modifier = Modifier.testTag("fps_lock_position_switch"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color(0xFF001F24),
                            checkedTrackColor = HyperCyan,
                        ),
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 2. Show Live Net Speed Switch
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NetworkCheck,
                            contentDescription = "Show Live Net Speed",
                            tint = if (settings.showLiveNetSpeed) HyperEmerald else TextSecondary,
                            modifier = Modifier.size(20.dp),
                        )
                        Column {
                            Text(
                                text = "Show Live Net Speed",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                            )
                            Text(
                                text = "Display compact download/upload speed (e.g. ↓ 124 KB/s) on HUD",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Switch(
                        checked = settings.showLiveNetSpeed,
                        onCheckedChange = onToggleLiveNetSpeed,
                        modifier = Modifier.testTag("fps_net_speed_switch"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color(0xFF002116),
                            checkedTrackColor = HyperEmerald,
                        ),
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 3. Telemetry Refresh Rate Selector (0.5s, 1s, 2s)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Timer,
                        contentDescription = "Telemetry Refresh Rate",
                        tint = HyperCyan,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "Telemetry Refresh Rate",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = when (settings.telemetryRefreshIntervalMs) {
                            500L -> "0.5s"
                            1_000L -> "1s"
                            else -> "2s"
                        },
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = HyperCyan,
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    HyperShieldSettingsState.TELEMETRY_REFRESH_OPTIONS_MS.forEach { intervalMs ->
                        val selected = settings.telemetryRefreshIntervalMs == intervalMs
                        val label = when (intervalMs) {
                            500L -> "0.5s"
                            1_000L -> "1s"
                            else -> "2s"
                        }
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSelectTelemetryRefreshMs(intervalMs) }
                                .testTag("fps_refresh_rate_$intervalMs"),
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) HyperCyan.copy(alpha = 0.18f) else ObsidianCardElevated,
                            border = BorderStroke(1.dp, if (selected) HyperCyan else ObsidianBorder),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = if (selected) HyperCyan else TextSecondary,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 4. Thermal Throttling Alert Toggle + Threshold Chips (42°C, 44°C, 46°C)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Thermostat,
                            contentDescription = "Thermal Alert",
                            tint = if (settings.thermalAlertEnabled) HyperRed else TextSecondary,
                            modifier = Modifier.size(20.dp),
                        )
                        Column {
                            Text(
                                text = "Thermal Alert",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                            )
                            Text(
                                text = "Turn HUD border & temp Coral Red with subtle vibration above ${settings.thermalAlertThresholdC}°C",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Switch(
                        checked = settings.thermalAlertEnabled,
                        onCheckedChange = onToggleThermalAlert,
                        modifier = Modifier.testTag("fps_thermal_alert_switch"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color(0xFF2B0707),
                            checkedTrackColor = HyperRed,
                        ),
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    HyperShieldSettingsState.THERMAL_THRESHOLD_OPTIONS_C.forEach { thresholdC ->
                        val selected = settings.thermalAlertThresholdC == thresholdC
                        val activeTint = if (settings.thermalAlertEnabled) HyperRed else HyperAmber
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSelectThermalThresholdC(thresholdC) }
                                .testTag("fps_thermal_threshold_$thresholdC"),
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) activeTint.copy(alpha = 0.18f) else ObsidianCardElevated,
                            border = BorderStroke(1.dp, if (selected) activeTint else ObsidianBorder),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "$thresholdC°C",
                                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = if (selected) activeTint else TextSecondary,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Floating Sidebar Dual Display Modes Card (matching FPS Dual Display Modes layout & colors)
        item {
            ObsidianCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Dual Display Modes",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "Control Normal Use and Selected Games independently",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    StatusPill(
                        text = "SIDEBAR",
                        accentColor = HyperCyan,
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Toggle 1 (Cyan): Always Show (Normal Use)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Always Show (Normal Use)",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                        )
                        Text(
                            text = "Keep floating Sidebar visible everywhere during normal phone use",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Switch(
                        checked = settings.sidebarAlwaysShow,
                        onCheckedChange = { checked ->
                            if (checked && !permissions.hasOverlay) {
                                localPermissionHint = "Grant 'Display over other apps' first, then return to enable Always Show."
                                SystemSettingsNavigator.openOverlayPermissionSettings(context)
                            } else {
                                localPermissionHint = null
                                if (checked) requestNotificationIfNeeded()
                                onToggleSidebarAlwaysShow(checked)
                            }
                        },
                        modifier = Modifier.testTag("sidebar_always_show_switch"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color(0xFF001F24),
                            checkedTrackColor = HyperCyan,
                        ),
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Toggle 2 (Green): Only Selected Games (Auto)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Only Selected Games (Auto)",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                        )
                        Text(
                            text = "Auto-shows ONLY when a checked game is in foreground, hides on exit",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Switch(
                        checked = settings.sidebarAutoGamesOnly,
                        onCheckedChange = { checked ->
                            when {
                                checked && !permissions.hasOverlay -> {
                                    localPermissionHint = "Grant 'Display over other apps' first so the Floating Sidebar can render over games."
                                    SystemSettingsNavigator.openOverlayPermissionSettings(context)
                                }
                                checked && !permissions.hasUsageAccess -> {
                                    localPermissionHint = "Grant 'Usage Access' so HyperShield can detect when your selected games open."
                                    SystemSettingsNavigator.openUsageAccessSettings(context)
                                }
                                else -> {
                                    localPermissionHint = null
                                    if (checked) requestNotificationIfNeeded()
                                    onToggleSidebarAutoGamesOnly(checked)
                                }
                            }
                        },
                        modifier = Modifier.testTag("sidebar_auto_games_switch"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color(0xFF002116),
                            checkedTrackColor = HyperEmerald,
                        ),
                    )
                }
            }
        }

        // Edge Handle Appearance Card (Width, Height, Opacity + 24dp easy-touch preview)
        item {
            ObsidianCard {
                Text(
                    text = "Edge Handle Appearance",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "24dp easy-touch zone around the left-edge bar • Applied live",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Live Edge Handle Preview
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(144.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(ObsidianBg)
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    // Subtle 24dp easy-touch hitbox indicator flush on the left edge
                    Box(
                        modifier = Modifier
                            .width(24.dp)
                            .height((edgeHandleHeightDp + 8f).coerceAtLeast(48f).dp)
                            .background(HyperCyan.copy(alpha = 0.08f)),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Box(
                            modifier = Modifier
                                .width(edgeHandleWidthDp.dp)
                                .height(edgeHandleHeightDp.dp)
                                .alpha(edgeHandleOpacity)
                                .clip(
                                    RoundedCornerShape(
                                        topEnd = (edgeHandleWidthDp * 0.75f).coerceIn(4f, 10f).dp,
                                        bottomEnd = (edgeHandleWidthDp * 0.75f).coerceIn(4f, 10f).dp,
                                    ),
                                )
                                .background(Color(0xCC00E5FF)),
                        )
                    }
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(start = 28.dp, end = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "${edgeHandleWidthDp.roundToInt()} dp × ${edgeHandleHeightDp.roundToInt()} dp • ${(edgeHandleOpacity * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = HyperCyan,
                        )
                        Text(
                            text = "Tap handle to open HUD • Tap outside to close",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 1. Handle Width Slider (4dp to 16dp)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Handle Width",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary,
                    )
                    Text(
                        text = "${edgeHandleWidthDp.roundToInt()} dp",
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = HyperCyan,
                    )
                }
                Slider(
                    value = edgeHandleWidthDp,
                    onValueChange = { value ->
                        edgeHandleWidthDp = value
                        pushThrottledEdgeHandlePreview(widthDp = value)
                    },
                    onValueChangeFinished = {
                        onChangeEdgeHandleWidthDp(edgeHandleWidthDp.roundToInt())
                    },
                    valueRange = HyperShieldSettingsState.MIN_EDGE_HANDLE_WIDTH_DP.toFloat()..
                        HyperShieldSettingsState.MAX_EDGE_HANDLE_WIDTH_DP.toFloat(),
                    modifier = Modifier.testTag("edge_handle_width_slider"),
                    colors = SliderDefaults.colors(
                        thumbColor = HyperCyan,
                        activeTrackColor = HyperCyan,
                        inactiveTrackColor = ObsidianBorder,
                    ),
                )

                // 2. Handle Height Slider (44dp to 120dp)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Handle Height",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary,
                    )
                    Text(
                        text = "${edgeHandleHeightDp.roundToInt()} dp",
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = HyperCyan,
                    )
                }
                Slider(
                    value = edgeHandleHeightDp,
                    onValueChange = { value ->
                        edgeHandleHeightDp = value
                        pushThrottledEdgeHandlePreview(heightDp = value)
                    },
                    onValueChangeFinished = {
                        onChangeEdgeHandleHeightDp(edgeHandleHeightDp.roundToInt())
                    },
                    valueRange = HyperShieldSettingsState.MIN_EDGE_HANDLE_HEIGHT_DP.toFloat()..
                        HyperShieldSettingsState.MAX_EDGE_HANDLE_HEIGHT_DP.toFloat(),
                    modifier = Modifier.testTag("edge_handle_height_slider"),
                    colors = SliderDefaults.colors(
                        thumbColor = HyperCyan,
                        activeTrackColor = HyperCyan,
                        inactiveTrackColor = ObsidianBorder,
                    ),
                )

                // 3. Handle Opacity Slider (0.15f to 1.0f)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Handle Opacity",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary,
                    )
                    Text(
                        text = "${(edgeHandleOpacity * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = HyperCyan,
                    )
                }
                Slider(
                    value = edgeHandleOpacity,
                    onValueChange = { value ->
                        edgeHandleOpacity = value
                        pushThrottledEdgeHandlePreview(opacity = value)
                    },
                    onValueChangeFinished = {
                        onChangeEdgeHandleOpacity(edgeHandleOpacity)
                    },
                    valueRange = HyperShieldSettingsState.MIN_EDGE_HANDLE_OPACITY..
                        HyperShieldSettingsState.MAX_EDGE_HANDLE_OPACITY,
                    modifier = Modifier.testTag("edge_handle_opacity_slider"),
                    colors = SliderDefaults.colors(
                        thumbColor = HyperCyan,
                        activeTrackColor = HyperCyan,
                        inactiveTrackColor = ObsidianBorder,
                    ),
                )
            }
        }

        // Selected Games List + "+ Add Game" Picker
        item {
            SectionHeader(
                title = "Selected Games (${selectedGames.size})",
                subtitle = "Check Auto-FPS per game to trigger automatic HUD display",
                trailing = {
                    Button(
                        onClick = { showAddGamePicker = true },
                        modifier = Modifier.testTag("add_game_button"),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = HyperCyan,
                            contentColor = Color(0xFF001F24),
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Add Game",
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add Game", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    }
                },
            )
        }

        if (selectedGames.isEmpty()) {
            item {
                ObsidianCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SportsEsports,
                            contentDescription = "No games selected",
                            tint = HyperCyan,
                            modifier = Modifier.size(32.dp),
                        )
                        Text(
                            text = "No Games Added Yet",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                        )
                        Text(
                            text = "Tap '+ Add Game' to pick installed games for automatic FPS HUD launch.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                }
            }
        } else {
            items(selectedGames, key = { it.packageName }) { game ->
                val autoEnabled = settings.autoFpsGamePackages.contains(game.packageName)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ObsidianCardElevated,
                    border = BorderStroke(1.dp, if (autoEnabled) HyperEmerald.copy(alpha = 0.4f) else ObsidianBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Checkbox(
                            checked = autoEnabled,
                            onCheckedChange = { checked -> onToggleAutoFpsGame(game.packageName, checked) },
                            colors = CheckboxDefaults.colors(
                                checkedColor = HyperEmerald,
                                uncheckedColor = TextSecondary,
                                checkmarkColor = Color(0xFF002116),
                            ),
                        )
                        AppIconThumbnail(
                            drawable = game.icon,
                            contentDescription = game.appName,
                            size = 40.dp,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = game.appName,
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = if (autoEnabled) "Auto-FPS enabled" else "Auto-FPS paused",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (autoEnabled) HyperEmerald else TextSecondary,
                            )
                        }
                        OutlinedButton(
                            onClick = { SystemSettingsNavigator.launchApp(context, game.packageName) },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, HyperCyan.copy(alpha = 0.5f)),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = "Open ${game.appName}",
                                tint = HyperCyan,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text("Open", color = HyperCyan, style = MaterialTheme.typography.labelMedium)
                        }
                        IconButton(onClick = { onRemoveGame(game.packageName) }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Remove ${game.appName}",
                                tint = TextSecondary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionHelperRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    isGranted: Boolean,
    buttonTestTag: String,
    onGrantClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ObsidianCardElevated,
        border = BorderStroke(
            1.dp,
            if (isGranted) HyperEmerald.copy(alpha = 0.4f) else HyperAmber.copy(alpha = 0.45f),
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (isGranted) HyperEmerald else HyperAmber,
                modifier = Modifier.size(22.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
            if (isGranted) {
                StatusPill(text = "GRANTED", accentColor = HyperEmerald)
            } else {
                OutlinedButton(
                    onClick = onGrantClick,
                    modifier = Modifier.testTag(buttonTestTag),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, HyperAmber),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Text("Grant", color = HyperAmber, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun AddGamePickerDialog(
    allApps: List<InstalledAppEntry>,
    alreadyAdded: Set<String>,
    onAddGame: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val candidates = remember(allApps, alreadyAdded, query) {
        allApps.filter { app ->
            !alreadyAdded.contains(app.packageName) &&
                (query.isBlank() ||
                    app.appName.contains(query, ignoreCase = true) ||
                    app.packageName.contains(query, ignoreCase = true))
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianCardElevated,
        title = {
            Text(
                text = "Add Game or App",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search installed apps...", color = TextSecondary) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Search",
                            tint = TextSecondary,
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = HyperCyan,
                        unfocusedBorderColor = ObsidianBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                    ),
                )
                if (candidates.isEmpty()) {
                    Text(
                        text = "No additional launcher apps found.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        modifier = Modifier.padding(vertical = 12.dp),
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(candidates, key = { it.packageName }) { app ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        onAddGame(app.packageName)
                                        onDismiss()
                                    },
                                shape = RoundedCornerShape(10.dp),
                                color = ObsidianBg,
                                border = BorderStroke(1.dp, ObsidianBorder),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    AppIconThumbnail(
                                        drawable = app.icon,
                                        contentDescription = app.appName,
                                        size = 36.dp,
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = app.appName,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = app.packageName,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = "Add",
                                        tint = HyperCyan,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = HyperCyan)
            }
        },
    )
}
