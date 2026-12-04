package com.rahuldebnath.hypershield.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.hyperShieldDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "hypershield_prefs"
)

enum class FpsOverlayPreset(val id: String, val label: String) {
    MINI("MINI", "Mini Pill"),
    MEDIUM("MEDIUM", "Medium"),
    LARGE("LARGE", "Large");

    companion object {
        fun fromId(id: String?): FpsOverlayPreset = entries.firstOrNull { it.id == id } ?: MINI
    }
}

data class HyperShieldSettingsState(
    val fpsAlwaysShow: Boolean = false,
    val fpsAutoGamesOnly: Boolean = false,
    val fpsEdgeSidebarEnabled: Boolean = true,
    val fpsOverlayPreset: FpsOverlayPreset = FpsOverlayPreset.MINI,
    val fpsOverlayScale: Float = 1.0f,
    val fpsOverlayOpacity: Float = 0.88f,
    val selectedGamePackages: Set<String> = emptySet(),
    val autoFpsGamePackages: Set<String> = emptySet(),
    val lastSecurityScore: Int = -1,
    val lastScanTimestamp: Long = 0L,
)

class HyperShieldPreferences(private val context: Context) {

    private object Keys {
        val FPS_ALWAYS_SHOW = booleanPreferencesKey("fps_always_show")
        val FPS_AUTO_GAMES_ONLY = booleanPreferencesKey("fps_auto_games_only")
        val FPS_EDGE_SIDEBAR_ENABLED = booleanPreferencesKey("fps_edge_sidebar_enabled")
        val FPS_OVERLAY_PRESET = stringPreferencesKey("fps_overlay_preset")
        val FPS_OVERLAY_SCALE = floatPreferencesKey("fps_overlay_scale")
        val FPS_OVERLAY_OPACITY = floatPreferencesKey("fps_overlay_opacity")
        val SELECTED_GAME_PACKAGES = stringSetPreferencesKey("selected_game_packages")
        val AUTO_FPS_GAME_PACKAGES = stringSetPreferencesKey("auto_fps_game_packages")
        val LAST_SECURITY_SCORE = intPreferencesKey("last_security_score")
        val LAST_SCAN_TIMESTAMP = longPreferencesKey("last_scan_timestamp")
    }

    val settingsFlow: Flow<HyperShieldSettingsState> = context.hyperShieldDataStore.data.map { prefs ->
        HyperShieldSettingsState(
            fpsAlwaysShow = prefs[Keys.FPS_ALWAYS_SHOW] ?: false,
            fpsAutoGamesOnly = prefs[Keys.FPS_AUTO_GAMES_ONLY] ?: false,
            fpsEdgeSidebarEnabled = prefs[Keys.FPS_EDGE_SIDEBAR_ENABLED] ?: true,
            fpsOverlayPreset = FpsOverlayPreset.fromId(prefs[Keys.FPS_OVERLAY_PRESET]),
            fpsOverlayScale = (prefs[Keys.FPS_OVERLAY_SCALE] ?: 1.0f).coerceIn(0.65f, 1.35f),
            fpsOverlayOpacity = (prefs[Keys.FPS_OVERLAY_OPACITY] ?: 0.88f).coerceIn(0.50f, 1.0f),
            selectedGamePackages = prefs[Keys.SELECTED_GAME_PACKAGES] ?: emptySet(),
            autoFpsGamePackages = prefs[Keys.AUTO_FPS_GAME_PACKAGES] ?: emptySet(),
            lastSecurityScore = prefs[Keys.LAST_SECURITY_SCORE] ?: -1,
            lastScanTimestamp = prefs[Keys.LAST_SCAN_TIMESTAMP] ?: 0L,
        )
    }

    suspend fun readSnapshot(): HyperShieldSettingsState = settingsFlow.first()

    suspend fun setFpsAlwaysShow(enabled: Boolean) {
        context.hyperShieldDataStore.edit { it[Keys.FPS_ALWAYS_SHOW] = enabled }
    }

    suspend fun setFpsAutoGamesOnly(enabled: Boolean) {
        context.hyperShieldDataStore.edit { it[Keys.FPS_AUTO_GAMES_ONLY] = enabled }
    }

    suspend fun setFpsEdgeSidebarEnabled(enabled: Boolean) {
        context.hyperShieldDataStore.edit { it[Keys.FPS_EDGE_SIDEBAR_ENABLED] = enabled }
    }

    suspend fun setFpsOverlayPreset(preset: FpsOverlayPreset) {
        context.hyperShieldDataStore.edit { it[Keys.FPS_OVERLAY_PRESET] = preset.id }
    }

    suspend fun setFpsOverlayScale(scale: Float) {
        context.hyperShieldDataStore.edit {
            it[Keys.FPS_OVERLAY_SCALE] = scale.coerceIn(0.65f, 1.35f)
        }
    }

    suspend fun setFpsOverlayOpacity(opacity: Float) {
        context.hyperShieldDataStore.edit {
            it[Keys.FPS_OVERLAY_OPACITY] = opacity.coerceIn(0.50f, 1.0f)
        }
    }

    suspend fun addSelectedGame(packageName: String) {
        context.hyperShieldDataStore.edit { prefs ->
            val currentGames = prefs[Keys.SELECTED_GAME_PACKAGES]?.toMutableSet() ?: mutableSetOf()
            currentGames.add(packageName)
            prefs[Keys.SELECTED_GAME_PACKAGES] = currentGames

            val currentAuto = prefs[Keys.AUTO_FPS_GAME_PACKAGES]?.toMutableSet() ?: mutableSetOf()
            currentAuto.add(packageName)
            prefs[Keys.AUTO_FPS_GAME_PACKAGES] = currentAuto
        }
    }

    suspend fun removeSelectedGame(packageName: String) {
        context.hyperShieldDataStore.edit { prefs ->
            val currentGames = prefs[Keys.SELECTED_GAME_PACKAGES]?.toMutableSet() ?: mutableSetOf()
            currentGames.remove(packageName)
            prefs[Keys.SELECTED_GAME_PACKAGES] = currentGames

            val currentAuto = prefs[Keys.AUTO_FPS_GAME_PACKAGES]?.toMutableSet() ?: mutableSetOf()
            currentAuto.remove(packageName)
            prefs[Keys.AUTO_FPS_GAME_PACKAGES] = currentAuto
        }
    }

    suspend fun toggleAutoFpsForGame(packageName: String, enabled: Boolean) {
        context.hyperShieldDataStore.edit { prefs ->
            val currentAuto = prefs[Keys.AUTO_FPS_GAME_PACKAGES]?.toMutableSet() ?: mutableSetOf()
            if (enabled) currentAuto.add(packageName) else currentAuto.remove(packageName)
            prefs[Keys.AUTO_FPS_GAME_PACKAGES] = currentAuto
        }
    }

    suspend fun saveScanResult(score: Int, timestamp: Long) {
        context.hyperShieldDataStore.edit {
            it[Keys.LAST_SECURITY_SCORE] = score
            it[Keys.LAST_SCAN_TIMESTAMP] = timestamp
        }
    }
}
