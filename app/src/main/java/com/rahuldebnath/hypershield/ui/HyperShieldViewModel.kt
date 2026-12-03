package com.rahuldebnath.hypershield.ui

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rahuldebnath.hypershield.data.FpsOverlayPreset
import com.rahuldebnath.hypershield.data.HyperShieldPreferences
import com.rahuldebnath.hypershield.data.HyperShieldSettingsState
import com.rahuldebnath.hypershield.data.PowerProfile
import com.rahuldebnath.hypershield.gameturbo.FloatingFpsService
import com.rahuldebnath.hypershield.hardware.AuditedAppEntry
import com.rahuldebnath.hypershield.hardware.BatteryTelemetry
import com.rahuldebnath.hypershield.hardware.CleanableFileItem
import com.rahuldebnath.hypershield.hardware.DeviceHardwareInfo
import com.rahuldebnath.hypershield.hardware.HardwareTelemetry
import com.rahuldebnath.hypershield.hardware.InstalledAppEntry
import com.rahuldebnath.hypershield.hardware.MediaCleanerRepository
import com.rahuldebnath.hypershield.hardware.PackageInspector
import com.rahuldebnath.hypershield.hardware.RamTelemetry
import com.rahuldebnath.hypershield.hardware.SecurityDiagnosticReport
import com.rahuldebnath.hypershield.hardware.StorageTelemetry
import com.rahuldebnath.hypershield.updater.UpdateCheckResult
import com.rahuldebnath.hypershield.updater.UpdateChecker
import com.rahuldebnath.hypershield.updater.UpdateInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class PermissionSnapshot(
    val hasOverlay: Boolean = false,
    val hasUsageAccess: Boolean = false,
    val isIgnoringBatteryOpt: Boolean = false,
    val hasDndAccess: Boolean = false,
    val isDndActive: Boolean = false,
)

class HyperShieldViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext: Context = application.applicationContext
    private val preferences = HyperShieldPreferences(appContext)

    val settings: StateFlow<HyperShieldSettingsState> = preferences.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = HyperShieldSettingsState(),
    )

    val isFpsServiceRunning: StateFlow<Boolean> = FloatingFpsService.isServiceRunning

    private val _deviceInfo = MutableStateFlow(HardwareTelemetry.getDeviceInfo(appContext))
    val deviceInfo: StateFlow<DeviceHardwareInfo> = _deviceInfo.asStateFlow()

    private val _storageTelemetry = MutableStateFlow(HardwareTelemetry.getStorageTelemetry())
    val storageTelemetry: StateFlow<StorageTelemetry> = _storageTelemetry.asStateFlow()

    private val _ramTelemetry = MutableStateFlow(HardwareTelemetry.getRamTelemetry(appContext))
    val ramTelemetry: StateFlow<RamTelemetry> = _ramTelemetry.asStateFlow()

    private val _batteryTelemetry = MutableStateFlow(HardwareTelemetry.getBatteryTelemetry(appContext))
    val batteryTelemetry: StateFlow<BatteryTelemetry> = _batteryTelemetry.asStateFlow()

    private val _diagnosticReport = MutableStateFlow(HardwareTelemetry.runDiagnosticScan(appContext))
    val diagnosticReport: StateFlow<SecurityDiagnosticReport> = _diagnosticReport.asStateFlow()

    private val _isScanningHome = MutableStateFlow(false)
    val isScanningHome: StateFlow<Boolean> = _isScanningHome.asStateFlow()

    private val _scanStatusText = MutableStateFlow("Ready for deep hardware check")
    val scanStatusText: StateFlow<String> = _scanStatusText.asStateFlow()

    // Cleaner State
    private val _cleanableFiles = MutableStateFlow<List<CleanableFileItem>>(emptyList())
    val cleanableFiles: StateFlow<List<CleanableFileItem>> = _cleanableFiles.asStateFlow()

    private val _isScanningFiles = MutableStateFlow(false)
    val isScanningFiles: StateFlow<Boolean> = _isScanningFiles.asStateFlow()

    private val _cleanerMessage = MutableStateFlow<String?>(null)
    val cleanerMessage: StateFlow<String?> = _cleanerMessage.asStateFlow()

    // Tools: Permissions & Apps State
    private val _permissionsSnapshot = MutableStateFlow(readPermissionSnapshot())
    val permissionsSnapshot: StateFlow<PermissionSnapshot> = _permissionsSnapshot.asStateFlow()

    private val _launcherApps = MutableStateFlow<List<InstalledAppEntry>>(emptyList())
    val launcherApps: StateFlow<List<InstalledAppEntry>> = _launcherApps.asStateFlow()

    private val _allInstalledApps = MutableStateFlow<List<InstalledAppEntry>>(emptyList())
    val allInstalledApps: StateFlow<List<InstalledAppEntry>> = _allInstalledApps.asStateFlow()

    private val _isLoadingApps = MutableStateFlow(false)
    val isLoadingApps: StateFlow<Boolean> = _isLoadingApps.asStateFlow()

    private val _showSystemApps = MutableStateFlow(false)
    val showSystemApps: StateFlow<Boolean> = _showSystemApps.asStateFlow()

    private val _auditedApps = MutableStateFlow<List<AuditedAppEntry>>(emptyList())
    val auditedApps: StateFlow<List<AuditedAppEntry>> = _auditedApps.asStateFlow()

    private val _isAuditingPermissions = MutableStateFlow(false)
    val isAuditingPermissions: StateFlow<Boolean> = _isAuditingPermissions.asStateFlow()

    // Updater State
    private val _updateInfo = MutableStateFlow<UpdateInfo?>(null)
    val updateInfo: StateFlow<UpdateInfo?> = _updateInfo.asStateFlow()

    private val _showUpdateDialog = MutableStateFlow(false)
    val showUpdateDialog: StateFlow<Boolean> = _showUpdateDialog.asStateFlow()

    private val _isCheckingUpdate = MutableStateFlow(false)
    val isCheckingUpdate: StateFlow<Boolean> = _isCheckingUpdate.asStateFlow()

    private val _updateStatusMessage = MutableStateFlow<String?>(null)
    val updateStatusMessage: StateFlow<String?> = _updateStatusMessage.asStateFlow()

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            _batteryTelemetry.value = HardwareTelemetry.getBatteryTelemetry(appContext)
        }
    }

    init {
        try {
            appContext.registerReceiver(batteryReceiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        } catch (_: Exception) {
            // Safe fallback to ticker polling
        }
        startLiveTelemetryTicker()
        checkForUpdates(userInitiated = false)
        scanCleanableFiles()
        loadLauncherApps()
        loadInstalledApps(includeSystem = false)
        runPermissionAudit()
    }

    override fun onCleared() {
        try {
            appContext.unregisterReceiver(batteryReceiver)
        } catch (_: Exception) {
            // Already unregistered
        }
        super.onCleared()
    }

    private fun startLiveTelemetryTicker() {
        viewModelScope.launch {
            while (isActive) {
                refreshLiveHardware()
                delay(2_000L)
            }
        }
    }

    fun refreshLiveHardware() {
        _batteryTelemetry.value = HardwareTelemetry.getBatteryTelemetry(appContext)
        _ramTelemetry.value = HardwareTelemetry.getRamTelemetry(appContext)
        _storageTelemetry.value = HardwareTelemetry.getStorageTelemetry()
        _deviceInfo.value = HardwareTelemetry.getDeviceInfo(appContext)
        _permissionsSnapshot.value = readPermissionSnapshot()
    }

    fun runOptimizeScan() {
        if (_isScanningHome.value) return
        viewModelScope.launch {
            _isScanningHome.value = true
            _scanStatusText.value = "Inspecting internal storage partitions..."
            delay(320L)
            _scanStatusText.value = "Checking BatteryManager health & thermals..."
            delay(320L)
            _scanStatusText.value = "Evaluating ActivityManager memory pressure..."
            delay(320L)

            val report = withContext(Dispatchers.Default) {
                HardwareTelemetry.runDiagnosticScan(appContext)
            }
            _diagnosticReport.value = report
            _storageTelemetry.value = report.storage
            _ramTelemetry.value = report.ram
            _batteryTelemetry.value = report.battery
            preferences.saveScanResult(report.score, System.currentTimeMillis())

            _scanStatusText.value = when {
                report.score >= 85 -> "Device hardware & thermals verified optimal"
                report.score >= 60 -> "Scan complete — minor recommendations below"
                else -> "Attention needed — review findings below"
            }
            _isScanningHome.value = false
        }
    }

    // Cleaner actions
    fun scanCleanableFiles() {
        if (_isScanningFiles.value) return
        viewModelScope.launch {
            _isScanningFiles.value = true
            _storageTelemetry.value = HardwareTelemetry.getStorageTelemetry()
            val files = MediaCleanerRepository.scanCleanableFiles(appContext)
            _cleanableFiles.value = files
            _isScanningFiles.value = false
        }
    }

    fun deleteLegacyFiles(uris: List<Uri>) {
        viewModelScope.launch {
            val count = MediaCleanerRepository.deleteLegacyFiles(appContext, uris)
            _cleanerMessage.value = if (count > 0) {
                "Removed $count file(s) successfully."
            } else {
                "No files were removed."
            }
            scanCleanableFiles()
        }
    }

    fun onModernDeleteCompleted(deletedCount: Int) {
        _cleanerMessage.value = if (deletedCount > 0) {
            "Removed $deletedCount selected file(s)."
        } else {
            "Deletion cancelled."
        }
        scanCleanableFiles()
    }

    fun clearCleanerMessage() {
        _cleanerMessage.value = null
    }

    // Battery & Profile actions
    fun selectPowerProfile(profile: PowerProfile) {
        viewModelScope.launch {
            preferences.setPowerProfile(profile)
        }
    }

    // FPS Turbo Dual-Mode & Customization actions
    fun setFpsAlwaysShow(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setFpsAlwaysShow(enabled)
            val updated = settings.value.copy(fpsAlwaysShow = enabled)
            FloatingFpsService.syncWithSettings(appContext, updated)
        }
    }

    fun setFpsAutoGamesOnly(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setFpsAutoGamesOnly(enabled)
            val updated = settings.value.copy(fpsAutoGamesOnly = enabled)
            FloatingFpsService.syncWithSettings(appContext, updated)
        }
    }

    fun setFpsOverlayPreset(preset: FpsOverlayPreset) {
        viewModelScope.launch {
            preferences.setFpsOverlayPreset(preset)
            val updated = settings.value.copy(fpsOverlayPreset = preset)
            if (updated.fpsAlwaysShow || updated.fpsAutoGamesOnly) {
                FloatingFpsService.syncWithSettings(appContext, updated)
            }
        }
    }

    fun setFpsOverlayScale(scale: Float) {
        viewModelScope.launch {
            preferences.setFpsOverlayScale(scale)
            val updated = settings.value.copy(fpsOverlayScale = scale)
            if (updated.fpsAlwaysShow || updated.fpsAutoGamesOnly) {
                FloatingFpsService.syncWithSettings(appContext, updated)
            }
        }
    }

    fun setFpsOverlayOpacity(opacity: Float) {
        viewModelScope.launch {
            preferences.setFpsOverlayOpacity(opacity)
            val updated = settings.value.copy(fpsOverlayOpacity = opacity)
            if (updated.fpsAlwaysShow || updated.fpsAutoGamesOnly) {
                FloatingFpsService.syncWithSettings(appContext, updated)
            }
        }
    }

    fun addSelectedGame(packageName: String) {
        viewModelScope.launch {
            preferences.addSelectedGame(packageName)
            val updated = settings.value.copy(
                selectedGamePackages = settings.value.selectedGamePackages + packageName,
                autoFpsGamePackages = settings.value.autoFpsGamePackages + packageName,
            )
            if (updated.fpsAlwaysShow || updated.fpsAutoGamesOnly) {
                FloatingFpsService.syncWithSettings(appContext, updated)
            }
        }
    }

    fun removeSelectedGame(packageName: String) {
        viewModelScope.launch {
            preferences.removeSelectedGame(packageName)
            val updated = settings.value.copy(
                selectedGamePackages = settings.value.selectedGamePackages - packageName,
                autoFpsGamePackages = settings.value.autoFpsGamePackages - packageName,
            )
            if (updated.fpsAlwaysShow || updated.fpsAutoGamesOnly) {
                FloatingFpsService.syncWithSettings(appContext, updated)
            }
        }
    }

    fun toggleAutoFpsForGame(packageName: String, enabled: Boolean) {
        viewModelScope.launch {
            preferences.toggleAutoFpsForGame(packageName, enabled)
            val nextSet = if (enabled) {
                settings.value.autoFpsGamePackages + packageName
            } else {
                settings.value.autoFpsGamePackages - packageName
            }
            val updated = settings.value.copy(autoFpsGamePackages = nextSet)
            if (updated.fpsAlwaysShow || updated.fpsAutoGamesOnly) {
                FloatingFpsService.syncWithSettings(appContext, updated)
            }
        }
    }

    // App Lock actions
    fun saveAppLockPin(pin: String) {
        viewModelScope.launch {
            preferences.saveAppLockPin(pin)
        }
    }

    fun verifyAppLockPin(pin: String): Boolean {
        return preferences.verifyAppLockPin(pin, settings.value.appLockPinHash)
    }

    fun setAppLockBiometricEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setAppLockBiometricEnabled(enabled)
        }
    }

    fun toggleLockedApp(packageName: String, locked: Boolean) {
        viewModelScope.launch {
            preferences.toggleLockedApp(packageName, locked)
        }
    }

    // App inspection actions
    fun loadLauncherApps() {
        viewModelScope.launch {
            _launcherApps.value = PackageInspector.getLauncherUserApps(appContext)
        }
    }

    fun setShowSystemApps(show: Boolean) {
        _showSystemApps.value = show
        loadInstalledApps(includeSystem = show)
    }

    fun loadInstalledApps(includeSystem: Boolean = _showSystemApps.value) {
        viewModelScope.launch {
            _isLoadingApps.value = true
            _allInstalledApps.value = PackageInspector.getInstalledApps(appContext, includeSystem)
            _isLoadingApps.value = false
        }
    }

    fun runPermissionAudit() {
        viewModelScope.launch {
            _isAuditingPermissions.value = true
            _auditedApps.value = PackageInspector.auditUserAppPermissions(appContext)
            _isAuditingPermissions.value = false
        }
    }

    // Updater actions
    fun checkForUpdates(userInitiated: Boolean) {
        if (_isCheckingUpdate.value) return
        viewModelScope.launch {
            _isCheckingUpdate.value = true
            if (userInitiated) {
                _updateStatusMessage.value = "Checking GitHub releases..."
            }
            when (val result = UpdateChecker.checkForUpdates()) {
                is UpdateCheckResult.Success -> {
                    _updateInfo.value = result.info
                    if (result.info.isUpdateAvailable) {
                        _showUpdateDialog.value = true
                        _updateStatusMessage.value = "New version v${result.info.latestVersion} available."
                    } else if (userInitiated) {
                        _updateStatusMessage.value = "You are on the latest version (v${result.info.latestVersion})."
                    }
                }
                is UpdateCheckResult.Error -> {
                    if (userInitiated) {
                        _updateStatusMessage.value = result.message
                    }
                }
            }
            _isCheckingUpdate.value = false
        }
    }

    fun openUpdateDialogIfAvailable() {
        if (_updateInfo.value?.isUpdateAvailable == true) {
            _showUpdateDialog.value = true
        }
    }

    fun dismissUpdateDialog() {
        _showUpdateDialog.value = false
    }

    private fun readPermissionSnapshot(): PermissionSnapshot = PermissionSnapshot(
        hasOverlay = HardwareTelemetry.hasOverlayPermission(appContext),
        hasUsageAccess = HardwareTelemetry.hasUsageStatsPermission(appContext),
        isIgnoringBatteryOpt = HardwareTelemetry.isIgnoringBatteryOptimizations(appContext),
        hasDndAccess = HardwareTelemetry.isDndAccessGranted(appContext),
        isDndActive = HardwareTelemetry.isDndEnabled(appContext),
    )
}
