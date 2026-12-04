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

enum class FpsOverlayPreset(
    val id: String,
    val label: String,
    val defaultWidthDp: Int,
    val defaultHeightDp: Int,
) {
    MINI("MINI", "Mini Pill", defaultWidthDp = 172, defaultHeightDp = 58),
    MEDIUM("MEDIUM", "Medium", defaultWidthDp = 200, defaultHeightDp = 98),
    LARGE("LARGE", "Large", defaultWidthDp = 228, defaultHeightDp = 132);

    companion object {
        fun fromId(id: String?): FpsOverlayPreset = entries.firstOrNull { it.id == id } ?: MINI
    }
}

data class HyperShieldSettingsState(
    val fpsAlwaysShow: Boolean = false,
    val fpsAutoGamesOnly: Boolean = false,
    val fpsEdgeSidebarEnabled: Boolean = true,
    val fpsOverlayPreset: FpsOverlayPreset = FpsOverlayPreset.MINI,
    val fpsOverlayWidthDp: Int = DEFAULT_OVERLAY_WIDTH_DP,
    val fpsOverlayHeightDp: Int = DEFAULT_OVERLAY_HEIGHT_DP,
    val fpsOverlayScale: Float = 1.0f,
    val fpsOverlayOpacity: Float = 0.88f,
    val edgeHandleWidthDp: Int = DEFAULT_EDGE_HANDLE_WIDTH_DP,
    val edgeHandleHeightDp: Int = DEFAULT_EDGE_HANDLE_HEIGHT_DP,
    val edgeHandleOpacity: Float = DEFAULT_EDGE_HANDLE_OPACITY,
    val selectedGamePackages: Set<String> = emptySet(),
    val autoFpsGamePackages: Set<String> = emptySet(),
    val lastSecurityScore: Int = -1,
    val lastScanTimestamp: Long = 0L,
) {
    companion object {
        const val MIN_OVERLAY_WIDTH_DP = 130
        const val MAX_OVERLAY_WIDTH_DP = 300
        const val DEFAULT_OVERLAY_WIDTH_DP = 184

        const val MIN_OVERLAY_HEIGHT_DP = 56
        const val MAX_OVERLAY_HEIGHT_DP = 180
        const val DEFAULT_OVERLAY_HEIGHT_DP = 76

        const val MIN_OVERLAY_SCALE = 0.70f
        const val MAX_OVERLAY_SCALE = 1.35f

        const val MIN_OVERLAY_OPACITY = 0.40f
        const val MAX_OVERLAY_OPACITY = 1.0f

        const val MIN_EDGE_HANDLE_WIDTH_DP = 4
        const val MAX_EDGE_HANDLE_WIDTH_DP = 16
        const val DEFAULT_EDGE_HANDLE_WIDTH_DP = 6

        const val MIN_EDGE_HANDLE_HEIGHT_DP = 44
        const val MAX_EDGE_HANDLE_HEIGHT_DP = 120
        const val DEFAULT_EDGE_HANDLE_HEIGHT_DP = 64

        const val MIN_EDGE_HANDLE_OPACITY = 0.15f
        const val MAX_EDGE_HANDLE_OPACITY = 1.0f
        const val DEFAULT_EDGE_HANDLE_OPACITY = 0.55f
    }
}

class HyperShieldPreferences(private val context: Context) {

    private object Keys {
        val FPS_ALWAYS_SHOW = booleanPreferencesKey("fps_always_show")
        val FPS_AUTO_GAMES_ONLY = booleanPreferencesKey("fps_auto_games_only")
        val FPS_EDGE_SIDEBAR_ENABLED = booleanPreferencesKey("fps_edge_sidebar_enabled")
        val FPS_OVERLAY_PRESET = stringPreferencesKey("fps_overlay_preset")
        val FPS_OVERLAY_WIDTH_DP = intPreferencesKey("fps_overlay_width_dp")
        val FPS_OVERLAY_HEIGHT_DP = intPreferencesKey("fps_overlay_height_dp")
        val FPS_OVERLAY_SCALE = floatPreferencesKey("fps_overlay_scale")
        val FPS_OVERLAY_OPACITY = floatPreferencesKey("fps_overlay_opacity")
        val EDGE_HANDLE_WIDTH_DP = intPreferencesKey("edge_handle_width_dp")
        val EDGE_HANDLE_HEIGHT_DP = intPreferencesKey("edge_handle_height_dp")
        val EDGE_HANDLE_OPACITY = floatPreferencesKey("edge_handle_opacity")
        val SELECTED_GAME_PACKAGES = stringSetPreferencesKey("selected_game_packages")
        val AUTO_FPS_GAME_PACKAGES = stringSetPreferencesKey("auto_fps_game_packages")
        val LAST_SECURITY_SCORE = intPreferencesKey("last_security_score")
        val LAST_SCAN_TIMESTAMP = longPreferencesKey("last_scan_timestamp")
    }

    val settingsFlow: Flow<HyperShieldSettingsState> = context.hyperShieldDataStore.data.map { prefs ->
        val preset = FpsOverlayPreset.fromId(prefs[Keys.FPS_OVERLAY_PRESET])
        HyperShieldSettingsState(
            fpsAlwaysShow = prefs[Keys.FPS_ALWAYS_SHOW] ?: false,
            fpsAutoGamesOnly = prefs[Keys.FPS_AUTO_GAMES_ONLY] ?: false,
            fpsEdgeSidebarEnabled = prefs[Keys.FPS_EDGE_SIDEBAR_ENABLED] ?: true,
            fpsOverlayPreset = preset,
            fpsOverlayWidthDp = (prefs[Keys.FPS_OVERLAY_WIDTH_DP] ?: preset.defaultWidthDp)
                .coerceIn(
                    HyperShieldSettingsState.MIN_OVERLAY_WIDTH_DP,
                    HyperShieldSettingsState.MAX_OVERLAY_WIDTH_DP,
                ),
            fpsOverlayHeightDp = (prefs[Keys.FPS_OVERLAY_HEIGHT_DP] ?: preset.defaultHeightDp)
                .coerceIn(
                    HyperShieldSettingsState.MIN_OVERLAY_HEIGHT_DP,
                    HyperShieldSettingsState.MAX_OVERLAY_HEIGHT_DP,
                ),
            fpsOverlayScale = (prefs[Keys.FPS_OVERLAY_SCALE] ?: 1.0f)
                .coerceIn(
                    HyperShieldSettingsState.MIN_OVERLAY_SCALE,
                    HyperShieldSettingsState.MAX_OVERLAY_SCALE,
                ),
            fpsOverlayOpacity = (prefs[Keys.FPS_OVERLAY_OPACITY] ?: 0.88f)
                .coerceIn(
                    HyperShieldSettingsState.MIN_OVERLAY_OPACITY,
                    HyperShieldSettingsState.MAX_OVERLAY_OPACITY,
                ),
            edgeHandleWidthDp = (prefs[Keys.EDGE_HANDLE_WIDTH_DP]
                ?: HyperShieldSettingsState.DEFAULT_EDGE_HANDLE_WIDTH_DP)
                .coerceIn(
                    HyperShieldSettingsState.MIN_EDGE_HANDLE_WIDTH_DP,
                    HyperShieldSettingsState.MAX_EDGE_HANDLE_WIDTH_DP,
                ),
            edgeHandleHeightDp = (prefs[Keys.EDGE_HANDLE_HEIGHT_DP]
                ?: HyperShieldSettingsState.DEFAULT_EDGE_HANDLE_HEIGHT_DP)
                .coerceIn(
                    HyperShieldSettingsState.MIN_EDGE_HANDLE_HEIGHT_DP,
                    HyperShieldSettingsState.MAX_EDGE_HANDLE_HEIGHT_DP,
                ),
            edgeHandleOpacity = (prefs[Keys.EDGE_HANDLE_OPACITY]
                ?: HyperShieldSettingsState.DEFAULT_EDGE_HANDLE_OPACITY)
                .coerceIn(
                    HyperShieldSettingsState.MIN_EDGE_HANDLE_OPACITY,
                    HyperShieldSettingsState.MAX_EDGE_HANDLE_OPACITY,
                ),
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
        context.hyperShieldDataStore.edit {
            it[Keys.FPS_OVERLAY_PRESET] = preset.id
            it[Keys.FPS_OVERLAY_WIDTH_DP] = preset.defaultWidthDp
            it[Keys.FPS_OVERLAY_HEIGHT_DP] = preset.defaultHeightDp
        }
    }

    suspend fun setFpsOverlayWidthDp(widthDp: Int) {
        context.hyperShieldDataStore.edit {
            it[Keys.FPS_OVERLAY_WIDTH_DP] = widthDp.coerceIn(
                HyperShieldSettingsState.MIN_OVERLAY_WIDTH_DP,
                HyperShieldSettingsState.MAX_OVERLAY_WIDTH_DP,
            )
        }
    }

    suspend fun setFpsOverlayHeightDp(heightDp: Int) {
        context.hyperShieldDataStore.edit {
            it[Keys.FPS_OVERLAY_HEIGHT_DP] = heightDp.coerceIn(
                HyperShieldSettingsState.MIN_OVERLAY_HEIGHT_DP,
                HyperShieldSettingsState.MAX_OVERLAY_HEIGHT_DP,
            )
        }
    }

    suspend fun setFpsOverlayScale(scale: Float) {
        context.hyperShieldDataStore.edit {
            it[Keys.FPS_OVERLAY_SCALE] = scale.coerceIn(
                HyperShieldSettingsState.MIN_OVERLAY_SCALE,
                HyperShieldSettingsState.MAX_OVERLAY_SCALE,
            )
        }
    }

    suspend fun setFpsOverlayOpacity(opacity: Float) {
        context.hyperShieldDataStore.edit {
            it[Keys.FPS_OVERLAY_OPACITY] = opacity.coerceIn(
                HyperShieldSettingsState.MIN_OVERLAY_OPACITY,
                HyperShieldSettingsState.MAX_OVERLAY_OPACITY,
            )
        }
    }

    suspend fun setEdgeHandleWidthDp(widthDp: Int) {
        context.hyperShieldDataStore.edit {
            it[Keys.EDGE_HANDLE_WIDTH_DP] = widthDp.coerceIn(
                HyperShieldSettingsState.MIN_EDGE_HANDLE_WIDTH_DP,
                HyperShieldSettingsState.MAX_EDGE_HANDLE_WIDTH_DP,
            )
        }
    }

    suspend fun setEdgeHandleHeightDp(heightDp: Int) {
        context.hyperShieldDataStore.edit {
            it[Keys.EDGE_HANDLE_HEIGHT_DP] = heightDp.coerceIn(
                HyperShieldSettingsState.MIN_EDGE_HANDLE_HEIGHT_DP,
                HyperShieldSettingsState.MAX_EDGE_HANDLE_HEIGHT_DP,
            )
        }
    }

    suspend fun setEdgeHandleOpacity(opacity: Float) {
        context.hyperShieldDataStore.edit {
            it[Keys.EDGE_HANDLE_OPACITY] = opacity.coerceIn(
                HyperShieldSettingsState.MIN_EDGE_HANDLE_OPACITY,
                HyperShieldSettingsState.MAX_EDGE_HANDLE_OPACITY,
            )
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
