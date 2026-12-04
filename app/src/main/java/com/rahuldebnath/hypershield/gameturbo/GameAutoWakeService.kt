package com.rahuldebnath.hypershield.gameturbo

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.SystemClock
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import androidx.core.content.ContextCompat
import com.rahuldebnath.hypershield.data.HyperShieldPreferences
import com.rahuldebnath.hypershield.data.HyperShieldSettingsState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Ultra-lightweight AccessibilityService listening ONLY to TYPE_WINDOW_STATE_CHANGED
 * (zero window content reading). Automatically wakes FloatingFpsService when a selected
 * game opens, even after aggressive OEM RAM cleaners or Game Turbo kill background services.
 */
class GameAutoWakeService : AccessibilityService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var preferences: HyperShieldPreferences

    @Volatile
    private var cachedSettings: HyperShieldSettingsState? = null

    @Volatile
    private var lastWakePackage: String? = null

    @Volatile
    private var lastWakeElapsedMs: Long = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        _isServiceConnected.value = true
        preferences = HyperShieldPreferences(applicationContext)

        serviceScope.launch {
            try {
                preferences.settingsFlow.collect { state ->
                    cachedSettings = state
                }
            } catch (_: Exception) {
                // Service destroyed or DataStore read cancelled
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString()?.takeIf { it.isNotBlank() } ?: return
        if (pkg == packageName) return

        val snapshot = cachedSettings
        if (snapshot != null) {
            handleForegroundPackage(pkg, snapshot)
        } else if (::preferences.isInitialized) {
            serviceScope.launch {
                val loaded = try {
                    preferences.readSnapshot()
                } catch (_: Exception) {
                    return@launch
                }
                cachedSettings = loaded
                handleForegroundPackage(pkg, loaded)
            }
        }
    }

    private fun handleForegroundPackage(pkg: String, state: HyperShieldSettingsState) {
        if (!state.fpsAutoGamesOnly) return
        val watchedGames = state.autoFpsGamePackages
        if (pkg !in watchedGames) return
        if (!Settings.canDrawOverlays(this)) return

        val now = SystemClock.elapsedRealtime()
        val serviceAlreadyRunning = FloatingFpsService.isServiceRunning.value
        if (serviceAlreadyRunning && pkg == lastWakePackage && (now - lastWakeElapsedMs) < WAKE_DEBOUNCE_MS) {
            return
        }

        lastWakePackage = pkg
        lastWakeElapsedMs = now

        val wakeIntent = Intent(this, FloatingFpsService::class.java).apply {
            putExtra(FloatingFpsService.EXTRA_WAKE_GAME_PACKAGE, pkg)
        }
        try {
            ContextCompat.startForegroundService(this, wakeIntent)
        } catch (_: Exception) {
            // Safely ignore if OS restricts background FGS start
        }
    }

    override fun onInterrupt() {
        // No ongoing speech/feedback to interrupt
    }

    override fun onUnbind(intent: Intent?): Boolean {
        _isServiceConnected.value = false
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        _isServiceConnected.value = false
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val WAKE_DEBOUNCE_MS = 2_500L

        private val _isServiceConnected = MutableStateFlow(false)
        val isServiceConnected: StateFlow<Boolean> = _isServiceConnected.asStateFlow()
    }
}
