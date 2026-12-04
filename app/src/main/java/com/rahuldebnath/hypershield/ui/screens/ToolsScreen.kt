package com.rahuldebnath.hypershield.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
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
import com.rahuldebnath.hypershield.ui.theme.ObsidianSurface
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
    onAddGame: (String) -> Unit,
    onRemoveGame: (String) -> Unit,
    onToggleAutoFpsGame: (String, Boolean) -> Unit,
    onRefreshPermissions: () -> Unit,
    onRefreshAudit: () -> Unit,
    onToggleShowSystemApps: (Boolean) -> Unit,
    onRefreshApps: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val selectedIndex = ToolsSubTab.entries.indexOf(selectedTab).coerceAtLeast(0)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg),
    ) {
        TabRow(
            selectedTabIndex = selectedIndex,
            modifier = Modifier.fillMaxWidth(),
            containerColor = ObsidianSurface,
            contentColor = HyperCyan,
            indicator = { tabPositions ->
                if (selectedIndex < tabPositions.size) {
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[selectedIndex]),
                        height = 2.5.dp,
                        color = HyperCyan,
                    )
                }
            },
            divider = { HorizontalDivider(color = ObsidianBorder, thickness = 1.dp) },
        ) {
            ToolsSubTab.entries.forEach { tab ->
                val isSelected = tab == selectedTab
                Tab(
                    selected = isSelected,
                    onClick = { onSelectTab(tab) },
                    modifier = Modifier.testTag("tools_tab_${tab.name.lowercase()}"),
                    text = {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) HyperCyan else TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                )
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
