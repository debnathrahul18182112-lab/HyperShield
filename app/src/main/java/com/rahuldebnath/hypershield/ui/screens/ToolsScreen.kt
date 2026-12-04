package com.rahuldebnath.hypershield.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.rahuldebnath.hypershield.data.FpsOverlayPreset
import com.rahuldebnath.hypershield.data.HyperShieldSettingsState
import com.rahuldebnath.hypershield.hardware.AuditedAppEntry
import com.rahuldebnath.hypershield.hardware.DeviceHardwareInfo
import com.rahuldebnath.hypershield.hardware.InstalledAppEntry
import com.rahuldebnath.hypershield.ui.PermissionSnapshot
import com.rahuldebnath.hypershield.ui.screens.tools.AppManagerTab
import com.rahuldebnath.hypershield.ui.screens.tools.FpsTurboTab
import com.rahuldebnath.hypershield.ui.screens.tools.PermissionAuditTab
import com.rahuldebnath.hypershield.ui.theme.HyperCyan
import com.rahuldebnath.hypershield.ui.theme.ObsidianBg
import com.rahuldebnath.hypershield.ui.theme.ObsidianBorder
import com.rahuldebnath.hypershield.ui.theme.ObsidianCard
import com.rahuldebnath.hypershield.ui.theme.TextSecondary

enum class ToolsSubTab(val label: String) {
    FPS_TURBO("FPS Turbo"),
    PERMS("Perms"),
    APPS("Apps"),
}

@Composable
fun ToolsScreen(
    selectedTab: ToolsSubTab,
    onSelectTab: (ToolsSubTab) -> Unit,
    settings: HyperShieldSettingsState,
    permissions: PermissionSnapshot,
    deviceInfo: DeviceHardwareInfo,
    isFpsServiceRunning: Boolean,
    fpsOverlayNotice: String?,
    onDismissOverlayNotice: () -> Unit,
    launcherApps: List<InstalledAppEntry>,
    allInstalledApps: List<InstalledAppEntry>,
    isLoadingApps: Boolean,
    showSystemApps: Boolean,
    auditedApps: List<AuditedAppEntry>,
    isAuditingPermissions: Boolean,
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
    onToggleShizukuProMode: (Boolean) -> Unit,
    onClearGameSessions: () -> Unit,
    onAddGame: (String) -> Unit,
    onRemoveGame: (String) -> Unit,
    onToggleAutoFpsGame: (String, Boolean) -> Unit,
    onRefreshPermissions: () -> Unit,
    onRefreshAudit: () -> Unit,
    onToggleShowSystemApps: (Boolean) -> Unit,
    onRefreshApps: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg),
    ) {
        // Sleek Segmented Pill Sub-Tab Bar matching reference design
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            shape = RoundedCornerShape(14.dp),
            color = ObsidianCard,
            border = BorderStroke(1.dp, ObsidianBorder),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                ToolsSubTab.entries.forEach { tab ->
                    val isSelected = tab == selectedTab
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSelected) HyperCyan else Color.Transparent)
                            .clickable { onSelectTab(tab) }
                            .testTag("tools_tab_${tab.name.lowercase()}"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) Color(0xFF001B20) else TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        when (selectedTab) {
            ToolsSubTab.FPS_TURBO -> FpsTurboTab(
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
                onToggleShizukuProMode = onToggleShizukuProMode,
                onClearGameSessions = onClearGameSessions,
                onAddGame = onAddGame,
                onRemoveGame = onRemoveGame,
                onToggleAutoFpsGame = onToggleAutoFpsGame,
                onRefreshPermissions = onRefreshPermissions,
            )
            ToolsSubTab.PERMS -> PermissionAuditTab(
                auditedApps = auditedApps,
                isAuditing = isAuditingPermissions,
                onRefreshAudit = onRefreshAudit,
            )
            ToolsSubTab.APPS -> AppManagerTab(
                apps = allInstalledApps,
                isLoading = isLoadingApps,
                showSystemApps = showSystemApps,
                onToggleShowSystemApps = onToggleShowSystemApps,
                onRefreshApps = onRefreshApps,
            )
        }
    }
}
