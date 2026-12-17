package com.rahuldebnath.hypershield.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.rahuldebnath.hypershield.hardware.RiskLevel
import com.rahuldebnath.hypershield.hardware.ShortcutHelper
import com.rahuldebnath.hypershield.hardware.SystemSettingsNavigator
import com.rahuldebnath.hypershield.remote.DynamicLabsScreen
import com.rahuldebnath.hypershield.remote.MaintenanceGate
import com.rahuldebnath.hypershield.ui.components.HyperPrimaryGradient
import com.rahuldebnath.hypershield.ui.screens.BatteryScreen
import com.rahuldebnath.hypershield.ui.screens.CleanerScreen
import com.rahuldebnath.hypershield.ui.screens.FpsTurboStandaloneScreen
import com.rahuldebnath.hypershield.ui.screens.HomeScreen
import com.rahuldebnath.hypershield.ui.screens.QuickToolDestination
import com.rahuldebnath.hypershield.ui.screens.SettingsScreen
import com.rahuldebnath.hypershield.ui.screens.ToolsScreen
import com.rahuldebnath.hypershield.ui.screens.ToolsSubTab
import com.rahuldebnath.hypershield.ui.screens.UpdateAvailableDialog
import com.rahuldebnath.hypershield.ui.theme.HyperCyan
import com.rahuldebnath.hypershield.ui.theme.HyperEmerald
import com.rahuldebnath.hypershield.ui.theme.HyperRed
import com.rahuldebnath.hypershield.ui.theme.JetBrainsMonoFontFamily
import com.rahuldebnath.hypershield.ui.theme.ObsidianBg
import com.rahuldebnath.hypershield.ui.theme.ObsidianBorder
import com.rahuldebnath.hypershield.ui.theme.ObsidianInnerRow
import com.rahuldebnath.hypershield.ui.theme.ObsidianSurface
import com.rahuldebnath.hypershield.ui.theme.TextPrimary
import com.rahuldebnath.hypershield.ui.theme.TextSecondary

const val ROUTE_HOME = "home"
const val ROUTE_CLEANER = "cleaner"
const val ROUTE_BATTERY = "battery"
const val ROUTE_TOOLS = "tools"
const val ROUTE_SETTINGS = "settings"
const val ROUTE_FPS_TURBO = "fps_turbo"
const val ROUTE_DYNAMIC_LABS = "dynamic_labs"

private data class BottomNavTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HyperShieldApp(
    requestedRoute: String? = null,
    onRouteHandled: () -> Unit = {},
    viewModel: HyperShieldViewModel = viewModel(),
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_HOME

    var selectedToolsSubTab by rememberSaveable { mutableStateOf(ToolsSubTab.PERMS) }

    LaunchedEffect(requestedRoute) {
        if (requestedRoute == ShortcutHelper.ROUTE_VALUE_FPS_TURBO) {
            navController.navigate(ROUTE_FPS_TURBO) {
                launchSingleTop = true
            }
            onRouteHandled()
        }
    }

    // Refresh permissions & telemetry whenever user returns from system settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshLiveHardware()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val deviceInfo by viewModel.deviceInfo.collectAsStateWithLifecycle()
    val storage by viewModel.storageTelemetry.collectAsStateWithLifecycle()
    val ram by viewModel.ramTelemetry.collectAsStateWithLifecycle()
    val battery by viewModel.batteryTelemetry.collectAsStateWithLifecycle()
    val batteryCurvePoints by viewModel.batteryCurvePoints.collectAsStateWithLifecycle()
    val chargerSpeedTestState by viewModel.chargerSpeedTestState.collectAsStateWithLifecycle()
    val isPowerSaveMode by viewModel.isPowerSaveMode.collectAsStateWithLifecycle()
    val report by viewModel.diagnosticReport.collectAsStateWithLifecycle()
    val isScanningHome by viewModel.isScanningHome.collectAsStateWithLifecycle()
    val scanStatusText by viewModel.scanStatusText.collectAsStateWithLifecycle()

    val cleanableFiles by viewModel.cleanableFiles.collectAsStateWithLifecycle()
    val isScanningFiles by viewModel.isScanningFiles.collectAsStateWithLifecycle()
    val cleanerMessage by viewModel.cleanerMessage.collectAsStateWithLifecycle()

    val permissions by viewModel.permissionsSnapshot.collectAsStateWithLifecycle()
    val isFpsRunning by viewModel.isFpsServiceRunning.collectAsStateWithLifecycle()
    val fpsOverlayNotice by viewModel.fpsOverlayNotice.collectAsStateWithLifecycle()
    val launcherApps by viewModel.launcherApps.collectAsStateWithLifecycle()
    val allInstalledApps by viewModel.allInstalledApps.collectAsStateWithLifecycle()
    val isLoadingApps by viewModel.isLoadingApps.collectAsStateWithLifecycle()
    val showSystemApps by viewModel.showSystemApps.collectAsStateWithLifecycle()
    val auditedApps by viewModel.auditedApps.collectAsStateWithLifecycle()
    val isAuditingPermissions by viewModel.isAuditingPermissions.collectAsStateWithLifecycle()

    val updateInfo by viewModel.updateInfo.collectAsStateWithLifecycle()
    val showUpdateDialog by viewModel.showUpdateDialog.collectAsStateWithLifecycle()
    val isCheckingUpdate by viewModel.isCheckingUpdate.collectAsStateWithLifecycle()
    val updateStatusMessage by viewModel.updateStatusMessage.collectAsStateWithLifecycle()
    val updateDownloadState by viewModel.updateDownloadState.collectAsStateWithLifecycle()

    val hasUpdateAvailable = updateInfo?.isUpdateAvailable == true
    val cleanableTotalBytes = remember(cleanableFiles) { cleanableFiles.sumOf { it.sizeBytes } }
    val highRiskAppCount = remember(auditedApps) { auditedApps.count { it.riskLevel == RiskLevel.HIGH } }
    val installedAppCount = allInstalledApps.size
    val armedGamesCount = settings.autoFpsGamePackages.size

    val bottomTabs = listOf(
        BottomNavTab(ROUTE_HOME, R.string.nav_home, Icons.Rounded.Shield, Icons.Outlined.Shield, "nav_home"),
        BottomNavTab(ROUTE_CLEANER, R.string.nav_cleaner, Icons.Rounded.CleaningServices, Icons.Outlined.CleaningServices, "nav_cleaner"),
        BottomNavTab(ROUTE_BATTERY, R.string.nav_battery, Icons.Rounded.BatteryChargingFull, Icons.Outlined.BatteryChargingFull, "nav_battery"),
        BottomNavTab(ROUTE_TOOLS, R.string.nav_tools, Icons.Rounded.Build, Icons.Outlined.Build, "nav_tools"),
    )

    fun navigateToTopTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    MaintenanceGate {
        if (showUpdateDialog && updateInfo != null) {
            UpdateAvailableDialog(
                updateInfo = updateInfo!!,
                downloadState = updateDownloadState,
                onDismiss = { viewModel.dismissUpdateDialog() },
                onDownloadAndInstallClick = { viewModel.startUpdateDownloadAndInstall() },
                onRetryInstallClick = { viewModel.retryInstallDownloadedApk() },
                onOpenOnGithubClick = {
                    viewModel.dismissUpdateDialog()
                    SystemSettingsNavigator.openUrl(context, updateInfo!!.githubPageUrl)
                },
            )
        }

        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBg),
            containerColor = ObsidianBg,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                if (currentRoute != ROUTE_FPS_TURBO && currentRoute != ROUTE_DYNAMIC_LABS) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = ObsidianBg,
                        titleContentColor = TextPrimary,
                        navigationIconContentColor = TextPrimary,
                        actionIconContentColor = TextPrimary,
                    ),
                    navigationIcon = {
                        if (currentRoute == ROUTE_SETTINGS) {
                            IconButton(
                                onClick = { navController.popBackStack() },
                                modifier = Modifier.testTag("settings_back_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Back",
                                )
                            }
                        }
                    },
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (currentRoute != ROUTE_SETTINGS) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(HyperPrimaryGradient),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Shield,
                                        contentDescription = "HyperShield",
                                        tint = Color(0xFF001B20),
                                        modifier = Modifier.size(19.dp),
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = stringResource(R.string.app_name),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary,
                                    )
                                    Text(
                                        text = "${deviceInfo.deviceName} • ${deviceInfo.refreshRateHz}Hz",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary,
                                        maxLines = 1,
                                    )
                                }
                            } else {
                                Text(
                                    text = "Settings & Updater",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary,
                                )
                            }
                        }
                    },
                    actions = {
                        if (currentRoute != ROUTE_SETTINGS) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = ObsidianInnerRow,
                                    border = BorderStroke(1.dp, ObsidianBorder),
                                ) {
                                    Text(
                                        text = "${battery.levelPercent}%",
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = HyperEmerald,
                                    )
                                }
                                IconButton(
                                    onClick = { navController.navigate(ROUTE_SETTINGS) },
                                    modifier = Modifier.testTag("top_bar_settings_button"),
                                ) {
                                    BadgedBox(
                                        badge = {
                                            if (hasUpdateAvailable) {
                                                Badge(containerColor = HyperRed)
                                            }
                                        },
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Settings,
                                            contentDescription = "Settings",
                                            tint = if (hasUpdateAvailable) HyperCyan else TextSecondary,
                                        )
                                    }
                                }
                            }
                        }
                    },
                )
                HorizontalDivider(color = ObsidianBorder, thickness = 1.dp)
                }
            }
        },
        bottomBar = {
            if (currentRoute != ROUTE_SETTINGS &&
                currentRoute != ROUTE_FPS_TURBO &&
                currentRoute != ROUTE_DYNAMIC_LABS
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(color = ObsidianBorder, thickness = 1.dp)
                    NavigationBar(
                        containerColor = ObsidianSurface,
                        tonalElevation = 0.dp,
                    ) {
                        bottomTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTopTab(tab.route) },
                                modifier = Modifier.testTag(tab.testTag),
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes),
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(tab.labelRes),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = HyperCyan,
                                    selectedTextColor = HyperCyan,
                                    indicatorColor = HyperCyan.copy(alpha = 0.14f),
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary,
                                ),
                            )
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = ROUTE_HOME,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            composable(ROUTE_HOME) {
                HomeScreen(
                    deviceInfo = deviceInfo,
                    report = report,
                    isScanning = isScanningHome,
                    scanStatusText = scanStatusText,
                    cleanableTotalBytes = cleanableTotalBytes,
                    highRiskAppCount = highRiskAppCount,
                    installedAppCount = installedAppCount,
                    armedGamesCount = armedGamesCount,
                    onOptimizeClick = { viewModel.runOptimizeScan() },
                    onQuickToolClick = { dest ->
                        when (dest) {
                            QuickToolDestination.CLEANER -> navigateToTopTab(ROUTE_CLEANER)
                            QuickToolDestination.BATTERY -> navigateToTopTab(ROUTE_BATTERY)
                            QuickToolDestination.PERMISSION_AUDIT -> {
                                selectedToolsSubTab = ToolsSubTab.PERMS
                                navigateToTopTab(ROUTE_TOOLS)
                            }
                            QuickToolDestination.APP_MANAGER -> {
                                selectedToolsSubTab = ToolsSubTab.APPS
                                navigateToTopTab(ROUTE_TOOLS)
                            }
                            QuickToolDestination.FLOATING_FPS -> {
                                navController.navigate(ROUTE_FPS_TURBO) {
                                    launchSingleTop = true
                                }
                            }
                            QuickToolDestination.CHECK_UPDATES -> {
                                navController.navigate(ROUTE_SETTINGS)
                                viewModel.checkForUpdates(userInitiated = true)
                            }
                        }
                    },
                    onPinFpsTurboShortcut = { ShortcutHelper.pinFpsTurboShortcut(context) },
                )
            }

            composable(ROUTE_CLEANER) {
                CleanerScreen(
                    storage = storage,
                    files = cleanableFiles,
                    isScanning = isScanningFiles,
                    statusMessage = cleanerMessage,
                    onRefreshScan = { viewModel.scanCleanableFiles() },
                    onDeleteLegacy = { uris -> viewModel.deleteLegacyFiles(uris) },
                    onModernDeleteCompleted = { count -> viewModel.onModernDeleteCompleted(count) },
                    onClearMessage = { viewModel.clearCleanerMessage() },
                )
            }

            composable(ROUTE_BATTERY) {
                BatteryScreen(
                    battery = battery,
                    batteryCurvePoints = batteryCurvePoints,
                    chargerTestState = chargerSpeedTestState,
                    deviceInfo = deviceInfo,
                    ram = ram,
                    isPowerSaveMode = isPowerSaveMode,
                    settings = settings,
                    onStartChargerTest = { viewModel.startChargerSpeedTest() },
                    onStopChargerTest = { viewModel.stopChargerSpeedTest() },
                    onToggleSmartChargeAlarm = { viewModel.setSmartChargeAlarmEnabled(it) },
                    onSelectSmartChargeTarget = { viewModel.setSmartChargeTargetPercent(it) },
                    onToggleLiveChargingCapsule = { viewModel.setLiveChargingCapsuleEnabled(it) },
                    onPreviewLiveCapsule = { viewModel.previewLiveChargingCapsule() },
                )
            }

            composable(ROUTE_TOOLS) {
                ToolsScreen(
                    selectedTab = selectedToolsSubTab,
                    onSelectTab = { selectedToolsSubTab = it },
                    allInstalledApps = allInstalledApps,
                    isLoadingApps = isLoadingApps,
                    showSystemApps = showSystemApps,
                    auditedApps = auditedApps,
                    isAuditingPermissions = isAuditingPermissions,
                    onRefreshAudit = { viewModel.runPermissionAudit() },
                    onToggleShowSystemApps = { viewModel.setShowSystemApps(it) },
                    onRefreshApps = { viewModel.loadInstalledApps() },
                )
            }

            composable(ROUTE_FPS_TURBO) {
                FpsTurboStandaloneScreen(
                    settings = settings,
                    permissions = permissions,
                    deviceInfo = deviceInfo,
                    isFpsServiceRunning = isFpsRunning,
                    fpsOverlayNotice = fpsOverlayNotice,
                    onDismissOverlayNotice = { viewModel.clearFpsOverlayNotice() },
                    launcherApps = launcherApps,
                    onToggleAlwaysShow = { viewModel.setFpsAlwaysShow(it) },
                    onToggleAutoGamesOnly = { viewModel.setFpsAutoGamesOnly(it) },
                    onToggleSidebarAlwaysShow = { viewModel.setSidebarAlwaysShow(it) },
                    onToggleSidebarAutoGamesOnly = { viewModel.setSidebarAutoGamesOnly(it) },
                    onSelectPreset = { viewModel.setFpsOverlayPreset(it) },
                    onPreviewOverlayAppearance = { w, h, s, o ->
                        viewModel.previewFpsOverlayAppearance(w, h, s, o)
                    },
                    onChangeWidthDp = { viewModel.setFpsOverlayWidthDp(it) },
                    onChangeHeightDp = { viewModel.setFpsOverlayHeightDp(it) },
                    onChangeScale = { viewModel.setFpsOverlayScale(it) },
                    onChangeOpacity = { viewModel.setFpsOverlayOpacity(it) },
                    onPreviewEdgeHandleAppearance = { w, h, o ->
                        viewModel.previewEdgeHandleAppearance(w, h, o)
                    },
                    onChangeEdgeHandleWidthDp = { viewModel.setEdgeHandleWidthDp(it) },
                    onChangeEdgeHandleHeightDp = { viewModel.setEdgeHandleHeightDp(it) },
                    onChangeEdgeHandleOpacity = { viewModel.setEdgeHandleOpacity(it) },
                    onToggleLockHudPosition = { viewModel.setLockHudPosition(it) },
                    onSelectTelemetryRefreshMs = { viewModel.setTelemetryRefreshIntervalMs(it) },
                    onToggleThermalAlert = { viewModel.setThermalAlertEnabled(it) },
                    onSelectThermalThresholdC = { viewModel.setThermalAlertThresholdC(it) },
                    onToggleLiveNetSpeed = { viewModel.setShowLiveNetSpeed(it) },
                    onToggleLivePing = { viewModel.setShowLivePing(it) },
                    onToggleCrosshair = { viewModel.setCrosshairEnabled(it) },
                    onToggleShizukuProMode = { viewModel.setShizukuProMode(it) },
                    onClearGameSessions = { viewModel.clearGameSessions() },
                    onAddGame = { viewModel.addSelectedGame(it) },
                    onRemoveGame = { viewModel.removeSelectedGame(it) },
                    onToggleAutoFpsGame = { pkg, enabled -> viewModel.toggleAutoFpsForGame(pkg, enabled) },
                    onRefreshPermissions = { viewModel.refreshLiveHardware() },
                    onBack = {
                        if (!navController.popBackStack()) {
                            navigateToTopTab(ROUTE_HOME)
                        }
                    },
                )
            }

            composable(ROUTE_SETTINGS) {
                SettingsScreen(
                    deviceInfo = deviceInfo,
                    updateInfo = updateInfo,
                    isCheckingUpdate = isCheckingUpdate,
                    updateStatusMessage = updateStatusMessage,
                    customPrivateDns = settings.customPrivateDns,
                    onSaveCustomPrivateDns = { viewModel.setCustomPrivateDns(it) },
                    onCheckForUpdates = { viewModel.checkForUpdates(userInitiated = true) },
                    onOpenUpdateDialog = { viewModel.openUpdateDialogIfAvailable() },
                    onOpenLabs = {
                        navController.navigate(ROUTE_DYNAMIC_LABS) {
                            launchSingleTop = true
                        }
                    },
                )
            }

            composable(ROUTE_DYNAMIC_LABS) {
                DynamicLabsScreen(
                    onBack = {
                        if (!navController.popBackStack()) {
                            navigateToTopTab(ROUTE_HOME)
                        }
                    },
                )
            }
        }
    }
    }
}
