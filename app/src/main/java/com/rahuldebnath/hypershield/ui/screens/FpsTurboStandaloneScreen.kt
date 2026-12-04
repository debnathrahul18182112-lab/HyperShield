package com.rahuldebnath.hypershield.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import com.rahuldebnath.hypershield.data.FpsOverlayPreset
import com.rahuldebnath.hypershield.data.HyperShieldSettingsState
import com.rahuldebnath.hypershield.hardware.DeviceHardwareInfo
import com.rahuldebnath.hypershield.hardware.InstalledAppEntry
import com.rahuldebnath.hypershield.hardware.ShortcutHelper
import com.rahuldebnath.hypershield.ui.PermissionSnapshot
import com.rahuldebnath.hypershield.ui.components.HyperPrimaryGradient
import com.rahuldebnath.hypershield.ui.screens.tools.FpsTurboTab
import com.rahuldebnath.hypershield.ui.theme.HyperCyan
import com.rahuldebnath.hypershield.ui.theme.ObsidianBg
import com.rahuldebnath.hypershield.ui.theme.ObsidianBorder
import com.rahuldebnath.hypershield.ui.theme.ObsidianInnerRow
import com.rahuldebnath.hypershield.ui.theme.TextPrimary
import com.rahuldebnath.hypershield.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FpsTurboStandaloneScreen(
    settings: HyperShieldSettingsState,
    permissions: PermissionSnapshot,
    deviceInfo: DeviceHardwareInfo,
    isFpsServiceRunning: Boolean,
    fpsOverlayNotice: String?,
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
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg),
        containerColor = ObsidianBg,
        contentWindowInsets = WindowInsets.navigationBars,
        topBar = {
            Column(modifier = Modifier.fillMaxWidth()) {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = ObsidianBg,
                        titleContentColor = TextPrimary,
                        navigationIconContentColor = TextPrimary,
                        actionIconContentColor = TextPrimary,
                    ),
                    navigationIcon = {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("fps_turbo_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back",
                            )
                        }
                    },
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(HyperPrimaryGradient),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Speed,
                                    contentDescription = "FPS Turbo",
                                    tint = Color(0xFF001B20),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "FPS Turbo",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${deviceInfo.refreshRateHz}Hz • Game HUD & Crosshair",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    },
                    actions = {
                        Surface(
                            modifier = Modifier
                                .padding(end = 12.dp)
                                .clip(RoundedCornerShape(50))
                                .clickable { ShortcutHelper.pinFpsTurboShortcut(context) }
                                .testTag("fps_turbo_pin_shortcut_button"),
                            shape = RoundedCornerShape(50),
                            color = ObsidianInnerRow,
                            border = BorderStroke(1.dp, HyperCyan.copy(alpha = 0.55f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AddToHomeScreen,
                                    contentDescription = "Add FPS Turbo to Home Screen",
                                    tint = HyperCyan,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = "Add to Home",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = HyperCyan,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                )
                            }
                        }
                    },
                )
                HorizontalDivider(color = ObsidianBorder, thickness = 1.dp)
            }
        },
    ) { innerPadding ->
        FpsTurboTab(
            settings = settings,
            permissions = permissions,
            deviceInfo = deviceInfo,
            isFpsServiceRunning = isFpsServiceRunning,
            overlayNotice = fpsOverlayNotice,
            onDismissOverlayNotice = onDismissOverlayNotice,
            launcherApps = launcherApps,
            onToggleAlwaysShow = onToggleAlwaysShow,
            onToggleAutoGamesOnly = onToggleAutoGamesOnly,
            onToggleSidebarAlwaysShow = onToggleSidebarAlwaysShow,
            onToggleSidebarAutoGamesOnly = onToggleSidebarAutoGamesOnly,
            onSelectPreset = onSelectPreset,
            onPreviewOverlayAppearance = onPreviewOverlayAppearance,
            onChangeWidthDp = onChangeWidthDp,
            onChangeHeightDp = onChangeHeightDp,
            onChangeScale = onChangeScale,
            onChangeOpacity = onChangeOpacity,
            onPreviewEdgeHandleAppearance = onPreviewEdgeHandleAppearance,
            onChangeEdgeHandleWidthDp = onChangeEdgeHandleWidthDp,
            onChangeEdgeHandleHeightDp = onChangeEdgeHandleHeightDp,
            onChangeEdgeHandleOpacity = onChangeEdgeHandleOpacity,
            onToggleLockHudPosition = onToggleLockHudPosition,
            onSelectTelemetryRefreshMs = onSelectTelemetryRefreshMs,
            onToggleThermalAlert = onToggleThermalAlert,
            onSelectThermalThresholdC = onSelectThermalThresholdC,
            onToggleLiveNetSpeed = onToggleLiveNetSpeed,
            onToggleLivePing = onToggleLivePing,
            onToggleCrosshair = onToggleCrosshair,
            onToggleShizukuProMode = onToggleShizukuProMode,
            onClearGameSessions = onClearGameSessions,
            onAddGame = onAddGame,
            onRemoveGame = onRemoveGame,
            onToggleAutoFpsGame = onToggleAutoFpsGame,
            onRefreshPermissions = onRefreshPermissions,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        )
    }
}
