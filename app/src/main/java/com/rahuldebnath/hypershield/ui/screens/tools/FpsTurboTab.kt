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
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.AlertDialog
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
import com.rahuldebnath.hypershield.ui.theme.ObsidianCardElevated
import com.rahuldebnath.hypershield.ui.theme.ObsidianInnerRow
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
    onToggleLivePing: (Boolean) -> Unit,
    onToggleCrosshair: (Boolean) -> Unit,
    onToggleShizukuProMode: (Boolean) -> Unit,
    onClearGameSessions: () -> Unit,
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
    val armedGamesCount = remember(selectedGames, settings.autoFpsGamePackages) {
        selectedGames.count { settings.autoFpsGamePackages.contains(it.packageName) }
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
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Graceful Permission / Fallback Notice Banner
        val activeBanner = overlayNotice ?: localPermissionHint
        if (!activeBanner.isNullOrBlank()) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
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

        // 1. Floating FPS Display Modes Card (matching reference design)
        item {
            ObsidianCard(
                borderColor = if (isFpsServiceRunning) HyperCyan.copy(alpha = 0.35f) else ObsidianBorder,
                contentPadding = 16.dp,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Floating FPS Display Modes",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Zero-root Display FPS / Hz • ${deviceInfo.refreshRateHz}Hz Panel",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    StatusPill(
                        text = if (isFpsServiceRunning) "ACTIVE" else "STANDBY",
                        accentColor = if (isFpsServiceRunning) HyperEmerald else TextSecondary,
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Mode A: Always Show (Normal Use)
                ObsidianInnerSurface {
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
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "Shows Display FPS overlay everywhere during normal phone use",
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
                                checkedThumbColor = Color.White,
                                checkedTrackColor = HyperCyan,
                                uncheckedThumbColor = TextSecondary,
                                uncheckedTrackColor = ObsidianCardColor,
                                uncheckedBorderColor = ObsidianBorder,
                            ),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Mode B: Only Selected Games (Auto)
                ObsidianInnerSurface {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Only Selected Games (Auto)",
                                style = MaterialTheme.typography.titleSmall,
                                color = HyperEmerald,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "Hidden in normal use; auto-shows when a selected game opens",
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
                                checkedThumbColor = Color.White,
                                checkedTrackColor = HyperEmerald,
                                uncheckedThumbColor = TextSecondary,
                                uncheckedTrackColor = ObsidianCardColor,
                                uncheckedBorderColor = ObsidianBorder,
                            ),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // FPS Meter Size & Style Inner Container
                ObsidianInnerSurface {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "FPS Meter Size & Style",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "${(sliderScale * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = HyperCyan,
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Live Overlay Preview
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(ObsidianBg)
                            .padding(horizontal = 8.dp, vertical = 12.dp),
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
                                val previewEngineTag = if (settings.shizukuProMode) "GPU" else "Display"
                                val previewOnePercentLow = (deviceInfo.refreshRateHz * 0.92f).roundToInt()
                                when (settings.fpsOverlayPreset) {
                                    FpsOverlayPreset.MINI -> {
                                        Text(
                                            text = "${deviceInfo.refreshRateHz} $previewEngineTag • 1% $previewOnePercentLow • 34.2°C",
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontSize = (12.5f * sliderScale).sp,
                                            ),
                                            color = HyperEmerald,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    FpsOverlayPreset.MEDIUM -> {
                                        Text(
                                            text = "${deviceInfo.refreshRateHz} FPS • 8.3 ms • 34.2°C",
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontSize = (13.5f * sliderScale).sp,
                                            ),
                                            color = HyperEmerald,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "$previewEngineTag • ${deviceInfo.refreshRateHz}Hz • 1% $previewOnePercentLow$previewNetSuffix",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontSize = (10.5f * sliderScale).sp,
                                            ),
                                            color = TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    FpsOverlayPreset.LARGE -> {
                                        Text(
                                            text = "${deviceInfo.refreshRateHz} FPS • 8.3 ms • 34.2°C",
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontSize = (14.5f * sliderScale).sp,
                                            ),
                                            color = HyperEmerald,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "$previewEngineTag • ${deviceInfo.refreshRateHz}Hz • 1% Low $previewOnePercentLow",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontSize = (10.5f * sliderScale).sp,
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

                    Spacer(modifier = Modifier.height(10.dp))

                    // Solid Cyan Segmented Size Preset Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FpsOverlayPreset.entries.forEach { preset ->
                            val selected = settings.fpsOverlayPreset == preset
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onSelectPreset(preset) }
                                    .testTag("fps_preset_${preset.id.lowercase()}"),
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) HyperCyan else ObsidianCardColor,
                                border = BorderStroke(1.dp, if (selected) HyperCyan else ObsidianBorder),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = preset.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) Color(0xFF001B20) else TextSecondary,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Scale & Opacity Sliders
                    LabeledCyanSlider(
                        label = "Scale",
                        valueLabel = "${(sliderScale * 100).roundToInt()}%",
                        value = sliderScale,
                        onValueChange = { value ->
                            sliderScale = value
                            pushThrottledPreview(scale = value)
                        },
                        onValueChangeFinished = { onChangeScale(sliderScale) },
                        valueRange = HyperShieldSettingsState.MIN_OVERLAY_SCALE..HyperShieldSettingsState.MAX_OVERLAY_SCALE,
                        testTag = "fps_scale_slider",
                    )

                    LabeledCyanSlider(
                        label = "Opacity",
                        valueLabel = "${(sliderOpacity * 100).roundToInt()}%",
                        value = sliderOpacity,
                        onValueChange = { value ->
                            sliderOpacity = value
                            pushThrottledPreview(opacity = value)
                        },
                        onValueChangeFinished = { onChangeOpacity(sliderOpacity) },
                        valueRange = HyperShieldSettingsState.MIN_OVERLAY_OPACITY..HyperShieldSettingsState.MAX_OVERLAY_OPACITY,
                        testTag = "fps_opacity_slider",
                    )

                    LabeledCyanSlider(
                        label = "Overlay Width",
                        valueLabel = "${sliderWidthDp.roundToInt()} dp",
                        value = sliderWidthDp,
                        onValueChange = { value ->
                            sliderWidthDp = value
                            pushThrottledPreview(widthDp = value)
                        },
                        onValueChangeFinished = { onChangeWidthDp(sliderWidthDp.roundToInt()) },
                        valueRange = HyperShieldSettingsState.MIN_OVERLAY_WIDTH_DP.toFloat()..
                            HyperShieldSettingsState.MAX_OVERLAY_WIDTH_DP.toFloat(),
                        testTag = "fps_width_slider",
                    )

                    LabeledCyanSlider(
                        label = "Overlay Height",
                        valueLabel = "${sliderHeightDp.roundToInt()} dp",
                        value = sliderHeightDp,
                        onValueChange = { value ->
                            sliderHeightDp = value
                            pushThrottledPreview(heightDp = value)
                        },
                        onValueChangeFinished = { onChangeHeightDp(sliderHeightDp.roundToInt()) },
                        valueRange = HyperShieldSettingsState.MIN_OVERLAY_HEIGHT_DP.toFloat()..
                            HyperShieldSettingsState.MAX_OVERLAY_HEIGHT_DP.toFloat(),
                        testTag = "fps_height_slider",
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Compact Lock Position & Net Speed Toggle Pills matching reference video
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CompactPillToggleTile(
                        label = "Lock Position",
                        enabled = settings.lockHudPosition,
                        onClick = { onToggleLockHudPosition(!settings.lockHudPosition) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("fps_lock_position_switch"),
                    )
                    CompactPillToggleTile(
                        label = "Net Speed",
                        enabled = settings.showLiveNetSpeed,
                        onClick = { onToggleLiveNetSpeed(!settings.showLiveNetSpeed) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("fps_net_speed_switch"),
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Real Live Ping (ms) & Touch-Through Gaming Crosshair Toggle Pills
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CompactPillToggleTile(
                        label = "Live Ping (ms)",
                        enabled = settings.showLivePing,
                        onClick = { onToggleLivePing(!settings.showLivePing) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("fps_live_ping_switch"),
                    )
                    CompactPillToggleTile(
                        label = "Crosshair",
                        enabled = settings.crosshairEnabled,
                        onClick = {
                            val next = !settings.crosshairEnabled
                            if (next && !HardwareTelemetry.hasOverlayPermission(context)) {
                                localPermissionHint = "Grant 'Display over other apps' permission to enable the Floating Crosshair."
                                SystemSettingsNavigator.openOverlayPermissionSettings(context)
                            } else {
                                localPermissionHint = null
                                onToggleCrosshair(next)
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("fps_crosshair_switch"),
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Telemetry Refresh Rate Selector (0.5s / 1s / 2s)
                ObsidianInnerSurface {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Telemetry Refresh Rate",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            HyperShieldSettingsState.TELEMETRY_REFRESH_OPTIONS_MS.forEach { intervalMs ->
                                val selected = settings.telemetryRefreshIntervalMs == intervalMs
                                val label = when (intervalMs) {
                                    500L -> "0.5s"
                                    1_000L -> "1s"
                                    else -> "2s"
                                }
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onSelectTelemetryRefreshMs(intervalMs) }
                                        .testTag("fps_refresh_rate_$intervalMs"),
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (selected) HyperCyan else ObsidianCardColor,
                                    border = BorderStroke(1.dp, if (selected) HyperCyan else ObsidianBorder),
                                ) {
                                    Text(
                                        text = label,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = if (selected) Color(0xFF001B20) else TextSecondary,
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Thermal Alert Row + Threshold Chips (42°C / 44°C / 46°C)
                ObsidianInnerSurface(
                    borderColor = if (settings.thermalAlertEnabled) HyperRed.copy(alpha = 0.4f) else ObsidianBorder,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Thermal Alert (>${settings.thermalAlertThresholdC}°C Red + Vibe)",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = settings.thermalAlertEnabled,
                            onCheckedChange = onToggleThermalAlert,
                            modifier = Modifier.testTag("fps_thermal_alert_switch"),
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = HyperRed,
                                uncheckedThumbColor = TextSecondary,
                                uncheckedTrackColor = ObsidianCardColor,
                                uncheckedBorderColor = ObsidianBorder,
                            ),
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        HyperShieldSettingsState.THERMAL_THRESHOLD_OPTIONS_C.forEach { thresholdC ->
                            val selected = settings.thermalAlertThresholdC == thresholdC
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(34.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onSelectThermalThresholdC(thresholdC) }
                                    .testTag("fps_thermal_threshold_$thresholdC"),
                                shape = RoundedCornerShape(8.dp),
                                color = if (selected) HyperRed else ObsidianCardColor,
                                border = BorderStroke(1.dp, if (selected) HyperRed else ObsidianBorder),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "$thresholdC°C",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = if (selected) Color.White else TextSecondary,
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Do Not Disturb while gaming Row
                ObsidianInnerSurface {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Do Not Disturb while gaming",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.SemiBold,
                            )
                            if (!permissions.hasDndAccess) {
                                Text(
                                    text = "Tap switch to grant DND Policy access",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = permissions.isDndActive,
                            onCheckedChange = { enable ->
                                SystemSettingsNavigator.toggleDndMode(context, enable)
                                onRefreshPermissions()
                            },
                            modifier = Modifier.testTag("fps_dnd_switch"),
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = HyperEmerald,
                                uncheckedThumbColor = TextSecondary,
                                uncheckedTrackColor = ObsidianCardColor,
                                uncheckedBorderColor = ObsidianBorder,
                            ),
                        )
                    }
                }
            }
        }

        // 1B. FPS Engine Mode Card (Zero-Root Standard vs Optional Shizuku Pro True GPU FPS)
        item {
            FpsEngineModeCard(
                shizukuProMode = settings.shizukuProMode,
                onToggleShizukuProMode = onToggleShizukuProMode,
            )
        }

        // 2. Sidebar Dual Display Modes + Handle Sliders Card (matching reference design)
        item {
            ObsidianCard(contentPadding = 16.dp) {
                Text(
                    text = "Sidebar Dual Display Modes",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Control Floating Sidebar for Normal Use & Selected Games independently",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Toggle 1 (Cyan): Always Show (Normal Use)
                ObsidianInnerSurface {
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
                                fontWeight = FontWeight.SemiBold,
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
                                checkedThumbColor = Color.White,
                                checkedTrackColor = HyperCyan,
                                uncheckedThumbColor = TextSecondary,
                                uncheckedTrackColor = ObsidianCardColor,
                                uncheckedBorderColor = ObsidianBorder,
                            ),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Toggle 2 (Green): Only Selected Games (Auto)
                ObsidianInnerSurface {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Only Selected Games (Auto)",
                                style = MaterialTheme.typography.titleSmall,
                                color = HyperEmerald,
                                fontWeight = FontWeight.SemiBold,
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
                                checkedThumbColor = Color.White,
                                checkedTrackColor = HyperEmerald,
                                uncheckedThumbColor = TextSecondary,
                                uncheckedTrackColor = ObsidianCardColor,
                                uncheckedBorderColor = ObsidianBorder,
                            ),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Live 24dp Easy-Touch Edge Handle Preview
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(108.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(ObsidianBg)
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Box(
                        modifier = Modifier
                            .width(24.dp)
                            .height((edgeHandleHeightDp + 8f).coerceIn(48f, 92f).dp)
                            .background(HyperCyan.copy(alpha = 0.08f)),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Box(
                            modifier = Modifier
                                .width(edgeHandleWidthDp.dp)
                                .height(edgeHandleHeightDp.coerceAtMost(84f).dp)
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
                            text = "${edgeHandleWidthDp.roundToInt()}dp × ${edgeHandleHeightDp.roundToInt()}dp • ${(edgeHandleOpacity * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = HyperCyan,
                        )
                        Text(
                            text = "24dp easy-touch zone • Tap outside HUD to close",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Handle Width, Height, Opacity Sliders
                LabeledCyanSlider(
                    label = "Handle Width",
                    valueLabel = "${edgeHandleWidthDp.roundToInt()} dp",
                    value = edgeHandleWidthDp,
                    onValueChange = { value ->
                        edgeHandleWidthDp = value
                        pushThrottledEdgeHandlePreview(widthDp = value)
                    },
                    onValueChangeFinished = { onChangeEdgeHandleWidthDp(edgeHandleWidthDp.roundToInt()) },
                    valueRange = HyperShieldSettingsState.MIN_EDGE_HANDLE_WIDTH_DP.toFloat()..
                        HyperShieldSettingsState.MAX_EDGE_HANDLE_WIDTH_DP.toFloat(),
                    testTag = "edge_handle_width_slider",
                )

                LabeledCyanSlider(
                    label = "Handle Height",
                    valueLabel = "${edgeHandleHeightDp.roundToInt()} dp",
                    value = edgeHandleHeightDp,
                    onValueChange = { value ->
                        edgeHandleHeightDp = value
                        pushThrottledEdgeHandlePreview(heightDp = value)
                    },
                    onValueChangeFinished = { onChangeEdgeHandleHeightDp(edgeHandleHeightDp.roundToInt()) },
                    valueRange = HyperShieldSettingsState.MIN_EDGE_HANDLE_HEIGHT_DP.toFloat()..
                        HyperShieldSettingsState.MAX_EDGE_HANDLE_HEIGHT_DP.toFloat(),
                    testTag = "edge_handle_height_slider",
                )

                LabeledCyanSlider(
                    label = "Handle Opacity",
                    valueLabel = "${(edgeHandleOpacity * 100).roundToInt()}%",
                    value = edgeHandleOpacity,
                    onValueChange = { value ->
                        edgeHandleOpacity = value
                        pushThrottledEdgeHandlePreview(opacity = value)
                    },
                    onValueChangeFinished = { onChangeEdgeHandleOpacity(edgeHandleOpacity) },
                    valueRange = HyperShieldSettingsState.MIN_EDGE_HANDLE_OPACITY..
                        HyperShieldSettingsState.MAX_EDGE_HANDLE_OPACITY,
                    testTag = "edge_handle_opacity_slider",
                )
            }
        }

        // 3. Selected Games Header + "+ Add Game" Outline Pill matching reference design
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Selected Games ($armedGamesCount/${selectedGames.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                )
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { showAddGamePicker = true }
                        .testTag("add_game_button"),
                    shape = RoundedCornerShape(12.dp),
                    color = HyperCyan.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, HyperCyan.copy(alpha = 0.45f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Add Game",
                            tint = HyperCyan,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "Add Game",
                            style = MaterialTheme.typography.labelLarge,
                            color = HyperCyan,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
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
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "Tap '+ Add Game' to pick installed games for automatic FPS HUD & Sidebar launch.",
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
                    shape = RoundedCornerShape(16.dp),
                    color = ObsidianCardColor,
                    border = BorderStroke(1.dp, if (autoEnabled) HyperEmerald.copy(alpha = 0.35f) else ObsidianBorder),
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
                            size = 38.dp,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = game.appName,
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = if (autoEnabled) {
                                    "Auto-FPS Armed • ${deviceInfo.refreshRateHz}Hz"
                                } else {
                                    "FPS Off for this game"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (autoEnabled) HyperEmerald else TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        HyperGradientButton(
                            onClick = { SystemSettingsNavigator.launchApp(context, game.packageName) },
                            height = 36.dp,
                            cornerRadius = 10.dp,
                        ) {
                            Text(
                                text = "Open",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFF001B20),
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        IconButton(
                            onClick = { onRemoveGame(game.packageName) },
                            modifier = Modifier.size(32.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Remove ${game.appName}",
                                tint = TextSecondary,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        }

        // 3B. Game Session Profiler Card (Saved FPS & Thermal Graphs)
        item {
            GameSessionProfilerCard(
                sessions = settings.gameSessions,
                onClearSessions = onClearGameSessions,
            )
        }

        // 4. Required Permissions & Play-Protect-Safe Background Survival Card
        item {
            val isXiaomiOem = remember { HardwareTelemetry.isXiaomiOemDevice() }
            ObsidianCard(contentPadding = 16.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Permissions & Background Survival",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Zero-root standard Android permissions & Play-Protect-safe battery persistence",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PermissionHelperRow(
                        icon = Icons.Rounded.Layers,
                        title = "Display over other apps",
                        subtitle = "Renders the floating FPS HUD & Edge Sidebar",
                        isGranted = permissions.hasOverlay,
                        buttonTestTag = "fps_grant_overlay_button",
                        onGrantClick = { SystemSettingsNavigator.openOverlayPermissionSettings(context) },
                    )
                    PermissionHelperRow(
                        icon = Icons.Rounded.QueryStats,
                        title = "Usage Access",
                        subtitle = "Detects selected games in foreground",
                        isGranted = permissions.hasUsageAccess,
                        buttonTestTag = "fps_grant_usage_button",
                        onGrantClick = { SystemSettingsNavigator.openUsageAccessSettings(context) },
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { SystemSettingsNavigator.openBatteryOptimizationSettings(context) }
                            .testTag("fps_battery_unrestricted_button"),
                        shape = RoundedCornerShape(12.dp),
                        color = if (permissions.isBatteryUnrestricted) {
                            HyperEmerald.copy(alpha = 0.14f)
                        } else {
                            HyperCyan.copy(alpha = 0.14f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (permissions.isBatteryUnrestricted) {
                                HyperEmerald.copy(alpha = 0.4f)
                            } else {
                                HyperCyan.copy(alpha = 0.4f)
                            },
                        ),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BatteryChargingFull,
                                contentDescription = "Battery Unrestricted",
                                tint = if (permissions.isBatteryUnrestricted) HyperEmerald else HyperCyan,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (permissions.isBatteryUnrestricted) "Battery Unrestricted" else "Set Unrestricted",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (permissions.isBatteryUnrestricted) HyperEmerald else HyperCyan,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    if (isXiaomiOem) {
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { SystemSettingsNavigator.openXiaomiAutostartSettings(context) }
                                .testTag("fps_oem_autostart_button"),
                            shape = RoundedCornerShape(12.dp),
                            color = ObsidianInnerRow,
                            border = BorderStroke(1.dp, HyperCyan.copy(alpha = 0.45f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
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
        }
    }
}

@Composable
private fun LabeledCyanSlider(
    label: String,
    valueLabel: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    testTag: String,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary,
            )
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = HyperCyan,
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            onValueChangeFinished = onValueChangeFinished,
            valueRange = valueRange,
            modifier = Modifier.testTag(testTag),
            colors = SliderDefaults.colors(
                thumbColor = HyperCyan,
                activeTrackColor = HyperCyan,
                inactiveTrackColor = ObsidianBorder,
            ),
        )
    }
}

@Composable
private fun CompactPillToggleTile(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .height(46.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = ObsidianInnerRow,
        border = BorderStroke(1.dp, if (enabled) HyperCyan.copy(alpha = 0.45f) else ObsidianBorder),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Surface(
                shape = RoundedCornerShape(50),
                color = if (enabled) HyperCyan else ObsidianCardColor,
                border = BorderStroke(1.dp, if (enabled) HyperCyan else ObsidianBorder),
            ) {
                Text(
                    text = if (enabled) "ON" else "OFF",
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (enabled) Color(0xFF001B20) else TextSecondary,
                )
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
    ObsidianInnerSurface(
        borderColor = if (isGranted) HyperEmerald.copy(alpha = 0.35f) else HyperAmber.copy(alpha = 0.4f),
        contentPaddingHorizontal = 12.dp,
        contentPaddingVertical = 10.dp,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (isGranted) HyperEmerald else HyperAmber,
                modifier = Modifier.size(20.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold,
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
                    Text("Grant", color = HyperAmber, style = MaterialTheme.typography.labelMedium)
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
                fontWeight = FontWeight.Bold,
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
                    shape = RoundedCornerShape(12.dp),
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
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        onAddGame(app.packageName)
                                        onDismiss()
                                    },
                                shape = RoundedCornerShape(12.dp),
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
                Text("Close", color = HyperCyan, fontWeight = FontWeight.SemiBold)
            }
        },
    )
}
