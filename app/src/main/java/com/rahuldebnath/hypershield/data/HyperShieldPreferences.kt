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
import java.security.MessageDigest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.hyperShieldDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "hypershield_prefs"
)

enum class PowerProfile(val id: String, val label: String, val subtitle: String) {
    POWER_SAVER("POWER_SAVER", "Power Saver", "Extends battery endurance by prioritizing lower drain"),
    BALANCED("BALANCED", "Balanced", "Optimal daily harmony between responsiveness and thermals"),
    PERFORMANCE("PERFORMANCE", "Performance", "Maximum sustained throughput for demanding workloads");

    companion object {
        fun fromId(id: String?): PowerProfile = entries.firstOrNull { it.id == id } ?: BALANCED
    }
}

enum class FpsOverlayPreset(val id: String, val label: String) {
    MINI("MINI", "Mini Pill"),
    MEDIUM("MEDIUM", "Medium"),
    LARGE("LARGE", "Large");

    companion object {
        fun fromId(id: String?): FpsOverlayPreset = entries.firstOrNull { it.id == id } ?: MINI
    }
}

data class HyperShieldSettingsState(
    val powerProfile: PowerProfile = PowerProfile.BALANCED,
    val fpsAlwaysShow: Boolean = false,
    val fpsAutoGamesOnly: Boolean = false,
    val fpsOverlayPreset: FpsOverlayPreset = FpsOverlayPreset.MINI,
    val fpsOverlayScale: Float = 1.0f,
    val fpsOverlayOpacity: Float = 0.88f,
    val selectedGamePackages: Set<String> = emptySet(),
    val autoFpsGamePackages: Set<String> = emptySet(),
    val appLockPinHash: String = "",
    val appLockBiometricEnabled: Boolean = true,
    val lockedAppPackages: Set<String> = emptySet(),
    val lastSecurityScore: Int = -1,
    val lastScanTimestamp: Long = 0L,
) {
    val hasAppLockPin: Boolean get() = appLockPinHash.isNotBlank()
}

class HyperShieldPreferences(private val context: Context) {

    private object Keys {
        val POWER_PROFILE = stringPreferencesKey("power_profile")
        val FPS_ALWAYS_SHOW = booleanPreferencesKey("fps_always_show")
        val FPS_AUTO_GAMES_ONLY = booleanPreferencesKey("fps_auto_games_only")
        val FPS_OVERLAY_PRESET = stringPreferencesKey("fps_overlay_preset")
        val FPS_OVERLAY_SCALE = floatPreferencesKey("fps_overlay_scale")
        val FPS_OVERLAY_OPACITY = floatPreferencesKey("fps_overlay_opacity")
        val SELECTED_GAME_PACKAGES = stringSetPreferencesKey("selected_game_packages")
        val AUTO_FPS_GAME_PACKAGES = stringSetPreferencesKey("auto_fps_game_packages")
        val APP_LOCK_PIN_HASH = stringPreferencesKey("app_lock_pin_hash")
        val APP_LOCK_BIOMETRIC = booleanPreferencesKey("app_lock_biometric")
        val LOCKED_APP_PACKAGES = stringSetPreferencesKey("locked_app_packages")
        val LAST_SECURITY_SCORE = intPreferencesKey("last_security_score")
        val LAST_SCAN_TIMESTAMP = longPreferencesKey("last_scan_timestamp")
    }

    val settingsFlow: Flow<HyperShieldSettingsState> = context.hyperShieldDataStore.data.map { prefs ->
        HyperShieldSettingsState(
            powerProfile = PowerProfile.fromId(prefs[Keys.POWER_PROFILE]),
            fpsAlwaysShow = prefs[Keys.FPS_ALWAYS_SHOW] ?: false,
            fpsAutoGamesOnly = prefs[Keys.FPS_AUTO_GAMES_ONLY] ?: false,
            fpsOverlayPreset = FpsOverlayPreset.fromId(prefs[Keys.FPS_OVERLAY_PRESET]),
            fpsOverlayScale = (prefs[Keys.FPS_OVERLAY_SCALE] ?: 1.0f).coerceIn(0.65f, 1.35f),
            fpsOverlayOpacity = (prefs[Keys.FPS_OVERLAY_OPACITY] ?: 0.88f).coerceIn(0.50f, 1.0f),
            selectedGamePackages = prefs[Keys.SELECTED_GAME_PACKAGES] ?: emptySet(),
            autoFpsGamePackages = prefs[Keys.AUTO_FPS_GAME_PACKAGES] ?: emptySet(),
            appLockPinHash = prefs[Keys.APP_LOCK_PIN_HASH] ?: "",
            appLockBiometricEnabled = prefs[Keys.APP_LOCK_BIOMETRIC] ?: true,
            lockedAppPackages = prefs[Keys.LOCKED_APP_PACKAGES] ?: emptySet(),
            lastSecurityScore = prefs[Keys.LAST_SECURITY_SCORE] ?: -1,
            lastScanTimestamp = prefs[Keys.LAST_SCAN_TIMESTAMP] ?: 0L,
        )
    }

    suspend fun setPowerProfile(profile: PowerProfile) {
        context.hyperShieldDataStore.edit { it[Keys.POWER_PROFILE] = profile.id }
    }

    suspend fun setFpsAlwaysShow(enabled: Boolean) {
        context.hyperShieldDataStore.edit { it[Keys.FPS_ALWAYS_SHOW] = enabled }
    }

    suspend fun setFpsAutoGamesOnly(enabled: Boolean) {
        context.hyperShieldDataStore.edit { it[Keys.FPS_AUTO_GAMES_ONLY] = enabled }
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

    suspend fun saveAppLockPin(pin: String) {
        val hash = hashPin(pin)
        context.hyperShieldDataStore.edit { it[Keys.APP_LOCK_PIN_HASH] = hash }
    }

    fun verifyAppLockPin(pin: String, storedHash: String): Boolean {
        if (storedHash.isBlank()) return false
        return hashPin(pin) == storedHash
    }

    suspend fun setAppLockBiometricEnabled(enabled: Boolean) {
        context.hyperShieldDataStore.edit { it[Keys.APP_LOCK_BIOMETRIC] = enabled }
    }

    suspend fun toggleLockedApp(packageName: String, locked: Boolean) {
        context.hyperShieldDataStore.edit { prefs ->
            val current = prefs[Keys.LOCKED_APP_PACKAGES]?.toMutableSet() ?: mutableSetOf()
            if (locked) current.add(packageName) else current.remove(packageName)
            prefs[Keys.LOCKED_APP_PACKAGES] = current
        }
    }

    suspend fun saveScanResult(score: Int, timestamp: Long) {
        context.hyperShieldDataStore.edit {
            it[Keys.LAST_SECURITY_SCORE] = score
            it[Keys.LAST_SCAN_TIMESTAMP] = timestamp
        }
    }

    private fun hashPin(pin: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest("HyperShield:PIN:v1:$pin".toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
