package com.rahuldebnath.hypershield.gameturbo

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.rahuldebnath.hypershield.data.HyperShieldPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Receives quick restart broadcasts scheduled from FloatingFpsService.onTaskRemoved()
 * so the Floating FPS HUD recovers cleanly after the user swipes HyperShield from Recents.
 */
class FpsServiceRestartReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val appContext = context.applicationContext
        if (!Settings.canDrawOverlays(appContext)) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val state = HyperShieldPreferences(appContext).readSnapshot()
                if (state.fpsAlwaysShow || state.fpsAutoGamesOnly || state.fpsEdgeSidebarEnabled) {
                    val serviceIntent = Intent(appContext, FloatingFpsService::class.java)
                    try {
                        ContextCompat.startForegroundService(appContext, serviceIntent)
                    } catch (_: Exception) {
                        // Safely ignore if OS blocks restart in strict background state
                    }
                }
            } catch (_: Exception) {
                // Ignore DataStore read errors during shutdown
            } finally {
                try {
                    pendingResult.finish()
                } catch (_: Exception) {
                    // Already finished
                }
            }
        }
    }
}
