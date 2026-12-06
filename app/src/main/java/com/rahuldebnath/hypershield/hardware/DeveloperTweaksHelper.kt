package com.rahuldebnath.hypershield.hardware

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.display.DisplayManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.view.Display
import androidx.core.content.ContextCompat
import com.rahuldebnath.hypershield.gameturbo.ShizukuFpsProvider
import java.lang.reflect.Method
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.roundToInt
import rikka.shizuku.Shizuku

enum class DevMultiWindowTweak(
    val globalKey: String,
    val label: String,
) {
    FORCE_RESIZABLE("force_resizable_activities", "Force Resizable"),
    MULTI_WINDOW_NON_RESIZABLE("enable_non_resizable_multi_window", "Multi-Window Non-Resizable"),
    FREEFORM_WINDOWS("enable_freeform_support", "Freeform Windows"),
}

enum class AnimationSpeedOption(
    val scale: Float,
    val label: String,
    val shortLabel: String,
) {
    OFF(0f, "0x", "0x"),
    FAST(0.5f, "0.5x", "0.5x"),
    NORMAL(1f, "1x", "1x"),
}

enum class RefreshRateLockOption(
    val targetHz: Int,
    val label: String,
    val shortLabel: String,
) {
    AUTO(0, "Auto", "Auto"),
    HZ_90(90, "90Hz", "90"),
    HZ_120(120, "120Hz", "120"),
}

enum class PrivateDnsPreset(
    val label: String,
    val shortLabel: String,
    val defaultHostname: String?,
) {
    AUTO("Auto", "Auto", null),
    ADGUARD("AdGuard", "AdGuard", "dns.adguard-dns.com"),
    CLOUDFLARE("Cloudflare", "CF", "one.one.one.one"),
    CUSTOM("Custom", "Custom", null),
}

enum class PowerTweakApplyOutcome {
    APPLIED_DIRECT,
    APPLIED_SHIZUKU,
    APPLIED_SHIZUKU_UNLOCKED_DIRECT,
    NEEDS_FALLBACK_SETTINGS,
    INVALID_CUSTOM_DNS,
}

data class PowerTweakApplyResult(
    val outcome: PowerTweakApplyOutcome,
    val message: String,
) {
    val isSuccess: Boolean
        get() = outcome == PowerTweakApplyOutcome.APPLIED_DIRECT ||
            outcome == PowerTweakApplyOutcome.APPLIED_SHIZUKU ||
            outcome == PowerTweakApplyOutcome.APPLIED_SHIZUKU_UNLOCKED_DIRECT
}

data class DevTweakShizukuResult(
    val success: Boolean,
    val newlyUnlockedPermanentDirect: Boolean,
)

/**
 * Offline helper for reading and writing Developer Mode, Multi-Window, Animation Speed,
 * Refresh Rate Lock, and Private DNS system flags using:
 *   Priority 1: Direct `Settings.Global` / `Settings.System` write (instant, survives reboots)
 *   Priority 2: Shizuku shell (`pm grant` + `settings put`)
 *   Priority 3: Open relevant Android Settings fallback
 */
object DeveloperTweaksHelper {

    const val ADB_GRANT_WRITE_SECURE_SETTINGS_CMD =
        "adb shell pm grant com.rahuldebnath.hypershield android.permission.WRITE_SECURE_SETTINGS"

    private const val SHELL_TIMEOUT_MS = 1_500L

    private const val KEY_MIN_REFRESH_RATE = "min_refresh_rate"
    private const val KEY_PEAK_REFRESH_RATE = "peak_refresh_rate"
    private const val KEY_PRIVATE_DNS_MODE = "private_dns_mode"
    private const val KEY_PRIVATE_DNS_SPECIFIER = "private_dns_specifier"
    private const val DNS_MODE_OPPORTUNISTIC = "opportunistic"
    private const val DNS_MODE_HOSTNAME = "hostname"

    private val ANIMATION_GLOBAL_KEYS = listOf(
        Settings.Global.WINDOW_ANIMATION_SCALE,
        Settings.Global.TRANSITION_ANIMATION_SCALE,
        Settings.Global.ANIMATOR_DURATION_SCALE,
    )

    private val DNS_HOSTNAME_REGEX = Regex(
        "^[a-zA-Z0-9](?:[a-zA-Z0-9-]{0,61}[a-zA-Z0-9])?(?:\\.[a-zA-Z0-9](?:[a-zA-Z0-9-]{0,61}[a-zA-Z0-9])?)+$",
    )

    @Volatile
    private var cachedNewProcessMethod: Method? = null

    fun isDeveloperModeEnabled(context: Context): Boolean {
        return try {
            Settings.Global.getInt(
                context.contentResolver,
                Settings.Global.DEVELOPMENT_SETTINGS_ENABLED,
                0,
            ) == 1
        } catch (_: Throwable) {
            false
        }
    }

    fun hasWriteSecureSettings(context: Context): Boolean {
        return try {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.WRITE_SECURE_SETTINGS,
            ) == PackageManager.PERMISSION_GRANTED
        } catch (_: Throwable) {
            false
        }
    }

    fun hasWriteSystemSettings(context: Context): Boolean {
        return try {
            Settings.System.canWrite(context)
        } catch (_: Throwable) {
            false
        }
    }

    fun isTweakEnabled(context: Context, tweak: DevMultiWindowTweak): Boolean {
        return try {
            Settings.Global.getInt(context.contentResolver, tweak.globalKey, 0) == 1
        } catch (_: Throwable) {
            false
        }
    }

    fun isShizukuConnected(): Boolean = ShizukuFpsProvider.isAuthorized()

    /**
     * Validates a Private DNS hostname (TLS hostname only — rejects schemes like `https://`,
     * paths, spaces, and invalid characters). Returns normalized lowercase hostname or `null`.
     */
    fun sanitizePrivateDnsHostname(raw: String?): String? {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty() || trimmed.length > 253) return null
        if (trimmed.contains("://") || trimmed.contains('/') || trimmed.any { it.isWhitespace() }) {
            return null
        }
        return if (DNS_HOSTNAME_REGEX.matches(trimmed)) {
            trimmed.lowercase(Locale.US)
        } else {
            null
        }
    }

    // -------------------------------------------------------------------------
    // Multi-Window Toggles
    // -------------------------------------------------------------------------

    fun setTweakDirectly(
        context: Context,
        tweak: DevMultiWindowTweak,
        enable: Boolean,
    ): Boolean {
        if (!hasWriteSecureSettings(context)) return false
        return try {
            val written = Settings.Global.putInt(
                context.contentResolver,
                tweak.globalKey,
                if (enable) 1 else 0,
            )
            written && isTweakEnabled(context, tweak) == enable
        } catch (_: Throwable) {
            false
        }
    }

    fun grantWriteSecureSettingsViaShizuku(context: Context): Boolean {
        if (hasWriteSecureSettings(context)) return true
        if (!isShizukuConnected()) return false
        val pkg = context.packageName
        runShizukuCommand(
            arrayOf("pm", "grant", pkg, Manifest.permission.WRITE_SECURE_SETTINGS),
        )
        return hasWriteSecureSettings(context)
    }

    fun setTweakViaShizukuAndUnlockDirect(
        context: Context,
        tweak: DevMultiWindowTweak,
        enable: Boolean,
    ): DevTweakShizukuResult {
        if (!isShizukuConnected()) {
            return DevTweakShizukuResult(success = false, newlyUnlockedPermanentDirect = false)
        }

        val hadDirectBefore = hasWriteSecureSettings(context)
        val hasDirectNow = if (hadDirectBefore) {
            true
        } else {
            grantWriteSecureSettingsViaShizuku(context)
        }
        val newlyUnlocked = !hadDirectBefore && hasDirectNow

        val valueArg = if (enable) "1" else "0"
        val shellOk = runShizukuCommand(
            arrayOf("settings", "put", "global", tweak.globalKey, valueArg),
        )
        var verified = shellOk && isTweakEnabled(context, tweak) == enable
        if (!verified && hasDirectNow) {
            verified = setTweakDirectly(context, tweak, enable)
        }
        return DevTweakShizukuResult(
            success = verified,
            newlyUnlockedPermanentDirect = newlyUnlocked,
        )
    }

    // -------------------------------------------------------------------------
    // Power Tweak 1: Animation Speed (0x / 0.5x / 1x)
    // -------------------------------------------------------------------------

    fun getCurrentAnimationSpeed(context: Context): AnimationSpeedOption? {
        return try {
            val cr = context.contentResolver
            val windowScale = Settings.Global.getFloat(cr, Settings.Global.WINDOW_ANIMATION_SCALE, 1f)
            val transitionScale = Settings.Global.getFloat(cr, Settings.Global.TRANSITION_ANIMATION_SCALE, 1f)
            val animatorScale = Settings.Global.getFloat(cr, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
            val avg = (windowScale + transitionScale + animatorScale) / 3f
            when {
                avg <= 0.05f -> AnimationSpeedOption.OFF
                abs(avg - 0.5f) <= 0.25f -> AnimationSpeedOption.FAST
                abs(avg - 1.0f) <= 0.25f -> AnimationSpeedOption.NORMAL
                else -> null
            }
        } catch (_: Throwable) {
            AnimationSpeedOption.NORMAL
        }
    }

    /**
     * Applies Animation Speed across all 3 `Settings.Global` animation scale keys.
     * Safe to invoke off the main thread when Shizuku may be used.
     */
    fun applyAnimationSpeed(
        context: Context,
        option: AnimationSpeedOption,
    ): PowerTweakApplyResult {
        // Priority 1: Direct WRITE_SECURE_SETTINGS write
        if (hasWriteSecureSettings(context)) {
            val ok = writeAnimationScaleDirectly(context, option.scale)
            return if (ok) {
                PowerTweakApplyResult(
                    outcome = PowerTweakApplyOutcome.APPLIED_DIRECT,
                    message = "Animation Speed: ${option.label}",
                )
            } else {
                PowerTweakApplyResult(
                    outcome = PowerTweakApplyOutcome.NEEDS_FALLBACK_SETTINGS,
                    message = "Unable to set Animation Speed directly — opening Developer Options",
                )
            }
        }

        // Priority 2: Shizuku shell (+ permanent WRITE_SECURE_SETTINGS unlock)
        if (isShizukuConnected()) {
            val hadDirectBefore = hasWriteSecureSettings(context)
            val hasDirectNow = hadDirectBefore || grantWriteSecureSettingsViaShizuku(context)
            val newlyUnlocked = !hadDirectBefore && hasDirectNow
            val scaleArg = formatScaleArg(option.scale)
            var allOk = true
            for (key in ANIMATION_GLOBAL_KEYS) {
                if (!runShizukuCommand(arrayOf("settings", "put", "global", key, scaleArg))) {
                    allOk = false
                }
            }
            if (!allOk && hasDirectNow) {
                allOk = writeAnimationScaleDirectly(context, option.scale)
            }
            if (allOk) {
                return PowerTweakApplyResult(
                    outcome = if (newlyUnlocked) {
                        PowerTweakApplyOutcome.APPLIED_SHIZUKU_UNLOCKED_DIRECT
                    } else {
                        PowerTweakApplyOutcome.APPLIED_SHIZUKU
                    },
                    message = if (newlyUnlocked) {
                        "Animation Speed: ${option.label} (Direct Unlocked!)"
                    } else {
                        "Animation Speed: ${option.label}"
                    },
                )
            }
        }

        // Priority 3: Fallback to Developer Options
        return PowerTweakApplyResult(
            outcome = PowerTweakApplyOutcome.NEEDS_FALLBACK_SETTINGS,
            message = "1-time Shizuku or ADB grant unlocks direct Animation Speed switching",
        )
    }

    private fun writeAnimationScaleDirectly(context: Context, scale: Float): Boolean {
        return try {
            val cr = context.contentResolver
            var allOk = true
            for (key in ANIMATION_GLOBAL_KEYS) {
                if (!Settings.Global.putFloat(cr, key, scale)) {
                    allOk = false
                }
            }
            allOk
        } catch (_: Throwable) {
            false
        }
    }

    private fun formatScaleArg(scale: Float): String = when {
        scale <= 0f -> "0"
        abs(scale - 0.5f) < 0.01f -> "0.5"
        abs(scale - 1f) < 0.01f -> "1"
        else -> String.format(Locale.US, "%.2f", scale)
    }

    // -------------------------------------------------------------------------
    // Power Tweak 2: Refresh Rate Lock (Auto / 90Hz / 120Hz)
    // -------------------------------------------------------------------------

    fun getMaxSupportedRefreshRateHz(context: Context): Float {
        return try {
            val dm = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
            val display = dm?.getDisplay(Display.DEFAULT_DISPLAY)
            val modeMax = display?.supportedModes?.maxOfOrNull { it.refreshRate } ?: 0f
            val activeHz = display?.refreshRate ?: 60f
            maxOf(modeMax, activeHz, 60f)
        } catch (_: Throwable) {
            60f
        }
    }

    fun getCurrentRefreshRateLock(context: Context): RefreshRateLockOption {
        return try {
            val cr = context.contentResolver
            val minHz = Settings.System.getFloat(cr, KEY_MIN_REFRESH_RATE, 0f)
            when {
                minHz >= 105f -> RefreshRateLockOption.HZ_120
                minHz >= 75f -> RefreshRateLockOption.HZ_90
                else -> RefreshRateLockOption.AUTO
            }
        } catch (_: Throwable) {
            RefreshRateLockOption.AUTO
        }
    }

    /**
     * Applies Refresh Rate Lock (`min_refresh_rate` and `peak_refresh_rate` in `Settings.System`).
     * Clamps 90Hz/120Hz to the device's real maximum supported display refresh rate.
     */
    fun applyRefreshRateLock(
        context: Context,
        option: RefreshRateLockOption,
    ): PowerTweakApplyResult {
        val maxSupportedHz = getMaxSupportedRefreshRateHz(context)
        val (targetMinHz, targetPeakHz, appliedLabel) = when (option) {
            RefreshRateLockOption.AUTO -> Triple(0f, maxSupportedHz, "Auto (up to ${maxSupportedHz.roundToInt()}Hz)")
            RefreshRateLockOption.HZ_90,
            RefreshRateLockOption.HZ_120,
            -> {
                val clamped = option.targetHz.toFloat().coerceAtMost(maxSupportedHz)
                Triple(clamped, clamped, "${clamped.roundToInt()}Hz Lock")
            }
        }

        // Priority 1: Direct Settings.System write (requires WRITE_SETTINGS)
        if (hasWriteSystemSettings(context)) {
            val ok = writeRefreshRateSystemDirectly(context, targetMinHz, targetPeakHz)
            if (ok) {
                return PowerTweakApplyResult(
                    outcome = PowerTweakApplyOutcome.APPLIED_DIRECT,
                    message = "Refresh Rate: $appliedLabel",
                )
            }
        }

        // Priority 2: Shizuku `settings put system`
        if (isShizukuConnected()) {
            val hadDirectBefore = hasWriteSecureSettings(context)
            val hasDirectNow = hadDirectBefore || grantWriteSecureSettingsViaShizuku(context)
            val newlyUnlocked = !hadDirectBefore && hasDirectNow
            val minArg = formatHzArg(targetMinHz)
            val peakArg = formatHzArg(targetPeakHz)
            val minOk = runShizukuCommand(arrayOf("settings", "put", "system", KEY_MIN_REFRESH_RATE, minArg))
            val peakOk = runShizukuCommand(arrayOf("settings", "put", "system", KEY_PEAK_REFRESH_RATE, peakArg))
            if (minOk && peakOk) {
                return PowerTweakApplyResult(
                    outcome = if (newlyUnlocked) {
                        PowerTweakApplyOutcome.APPLIED_SHIZUKU_UNLOCKED_DIRECT
                    } else {
                        PowerTweakApplyOutcome.APPLIED_SHIZUKU
                    },
                    message = "Refresh Rate: $appliedLabel",
                )
            }
        }

        // Priority 3: Fallback to Modify System Settings / Display Settings
        return PowerTweakApplyResult(
            outcome = PowerTweakApplyOutcome.NEEDS_FALLBACK_SETTINGS,
            message = "Allow 'Modify system settings' or connect Shizuku for 1-tap Refresh Rate Lock",
        )
    }

    private fun writeRefreshRateSystemDirectly(
        context: Context,
        minHz: Float,
        peakHz: Float,
    ): Boolean {
        return try {
            val cr = context.contentResolver
            val minOk = Settings.System.putFloat(cr, KEY_MIN_REFRESH_RATE, minHz)
            val peakOk = Settings.System.putFloat(cr, KEY_PEAK_REFRESH_RATE, peakHz)
            minOk && peakOk
        } catch (_: Throwable) {
            false
        }
    }

    private fun formatHzArg(hz: Float): String = if (hz <= 0f) {
        "0"
    } else {
        String.format(Locale.US, "%.1f", hz)
    }

    // -------------------------------------------------------------------------
    // Power Tweak 3: Private DNS (Auto / AdGuard / Cloudflare / Custom)
    // -------------------------------------------------------------------------

    fun getCurrentPrivateDnsPreset(context: Context): PrivateDnsPreset {
        return try {
            val cr = context.contentResolver
            val mode = Settings.Global.getString(cr, KEY_PRIVATE_DNS_MODE)?.trim().orEmpty()
            val specifier = Settings.Global.getString(cr, KEY_PRIVATE_DNS_SPECIFIER)?.trim().orEmpty()
            if (mode.equals(DNS_MODE_HOSTNAME, ignoreCase = true)) {
                when {
                    specifier.equals(PrivateDnsPreset.ADGUARD.defaultHostname, ignoreCase = true) ->
                        PrivateDnsPreset.ADGUARD
                    specifier.equals(PrivateDnsPreset.CLOUDFLARE.defaultHostname, ignoreCase = true) ->
                        PrivateDnsPreset.CLOUDFLARE
                    specifier.isNotEmpty() -> PrivateDnsPreset.CUSTOM
                    else -> PrivateDnsPreset.AUTO
                }
            } else {
                PrivateDnsPreset.AUTO
            }
        } catch (_: Throwable) {
            PrivateDnsPreset.AUTO
        }
    }

    fun getActivePrivateDnsHostname(context: Context): String? {
        return try {
            val cr = context.contentResolver
            val mode = Settings.Global.getString(cr, KEY_PRIVATE_DNS_MODE)?.trim().orEmpty()
            if (mode.equals(DNS_MODE_HOSTNAME, ignoreCase = true)) {
                Settings.Global.getString(cr, KEY_PRIVATE_DNS_SPECIFIER)?.trim()?.takeIf { it.isNotEmpty() }
            } else {
                null
            }
        } catch (_: Throwable) {
            null
        }
    }

    /**
     * Applies Private DNS mode (`opportunistic` or `hostname` + `private_dns_specifier`).
     * Validates `savedCustomDns` when `preset == PrivateDnsPreset.CUSTOM`.
     */
    fun applyPrivateDns(
        context: Context,
        preset: PrivateDnsPreset,
        savedCustomDns: String,
    ): PowerTweakApplyResult {
        val targetMode: String
        val targetHost: String?
        val successLabel: String

        when (preset) {
            PrivateDnsPreset.AUTO -> {
                targetMode = DNS_MODE_OPPORTUNISTIC
                targetHost = null
                successLabel = "Private DNS: Auto"
            }
            PrivateDnsPreset.ADGUARD -> {
                targetMode = DNS_MODE_HOSTNAME
                targetHost = PrivateDnsPreset.ADGUARD.defaultHostname
                successLabel = "Private DNS: AdGuard"
            }
            PrivateDnsPreset.CLOUDFLARE -> {
                targetMode = DNS_MODE_HOSTNAME
                targetHost = PrivateDnsPreset.CLOUDFLARE.defaultHostname
                successLabel = "Private DNS: Cloudflare"
            }
            PrivateDnsPreset.CUSTOM -> {
                val sanitized = sanitizePrivateDnsHostname(savedCustomDns)
                if (sanitized == null) {
                    return PowerTweakApplyResult(
                        outcome = PowerTweakApplyOutcome.INVALID_CUSTOM_DNS,
                        message = "Set Custom DNS in HyperShield Settings first",
                    )
                }
                targetMode = DNS_MODE_HOSTNAME
                targetHost = sanitized
                successLabel = "Private DNS: $sanitized"
            }
        }

        // Priority 1: Direct WRITE_SECURE_SETTINGS write
        if (hasWriteSecureSettings(context)) {
            val ok = writePrivateDnsDirectly(context, targetMode, targetHost)
            return if (ok) {
                PowerTweakApplyResult(
                    outcome = PowerTweakApplyOutcome.APPLIED_DIRECT,
                    message = successLabel,
                )
            } else {
                PowerTweakApplyResult(
                    outcome = PowerTweakApplyOutcome.NEEDS_FALLBACK_SETTINGS,
                    message = "Unable to set Private DNS directly — opening Network Settings",
                )
            }
        }

        // Priority 2: Shizuku shell (+ permanent WRITE_SECURE_SETTINGS unlock)
        if (isShizukuConnected()) {
            val hadDirectBefore = hasWriteSecureSettings(context)
            val hasDirectNow = hadDirectBefore || grantWriteSecureSettingsViaShizuku(context)
            val newlyUnlocked = !hadDirectBefore && hasDirectNow
            var hostOk = true
            if (targetHost != null) {
                hostOk = runShizukuCommand(
                    arrayOf("settings", "put", "global", KEY_PRIVATE_DNS_SPECIFIER, targetHost),
                )
            }
            var modeOk = runShizukuCommand(
                arrayOf("settings", "put", "global", KEY_PRIVATE_DNS_MODE, targetMode),
            )
            if ((!hostOk || !modeOk) && hasDirectNow) {
                val directOk = writePrivateDnsDirectly(context, targetMode, targetHost)
                hostOk = directOk
                modeOk = directOk
            }
            if (hostOk && modeOk) {
                return PowerTweakApplyResult(
                    outcome = if (newlyUnlocked) {
                        PowerTweakApplyOutcome.APPLIED_SHIZUKU_UNLOCKED_DIRECT
                    } else {
                        PowerTweakApplyOutcome.APPLIED_SHIZUKU
                    },
                    message = if (newlyUnlocked) {
                        "$successLabel (Direct Unlocked!)"
                    } else {
                        successLabel
                    },
                )
            }
        }

        // Priority 3: Fallback to Network / Private DNS Settings
        return PowerTweakApplyResult(
            outcome = PowerTweakApplyOutcome.NEEDS_FALLBACK_SETTINGS,
            message = "1-time Shizuku or ADB grant unlocks direct 1-tap Private DNS switching",
        )
    }

    private fun writePrivateDnsDirectly(
        context: Context,
        mode: String,
        hostname: String?,
    ): Boolean {
        return try {
            val cr = context.contentResolver
            if (hostname != null) {
                val hostOk = Settings.Global.putString(cr, KEY_PRIVATE_DNS_SPECIFIER, hostname)
                if (!hostOk) return false
            }
            Settings.Global.putString(cr, KEY_PRIVATE_DNS_MODE, mode)
        } catch (_: Throwable) {
            false
        }
    }

    // -------------------------------------------------------------------------
    // System Settings Navigation Fallbacks
    // -------------------------------------------------------------------------

    fun openDeveloperOptions(context: Context) {
        val candidates = listOf(
            Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS),
            Intent(Settings.ACTION_SETTINGS),
        )
        launchFirstAvailable(context, candidates)
    }

    fun openEnableDeveloperModeSettings(context: Context) {
        val candidates = listOf(
            Intent(Settings.ACTION_DEVICE_INFO_SETTINGS),
            Intent(Settings.ACTION_SETTINGS),
        )
        launchFirstAvailable(context, candidates)
    }

    fun openRefreshRateFallbackSettings(context: Context) {
        val candidates = buildList {
            if (!hasWriteSystemSettings(context)) {
                add(
                    Intent(
                        Settings.ACTION_MANAGE_WRITE_SETTINGS,
                        Uri.parse("package:${context.packageName}"),
                    ),
                )
            }
            add(Intent(Settings.ACTION_DISPLAY_SETTINGS))
            add(Intent(Settings.ACTION_SETTINGS))
        }
        launchFirstAvailable(context, candidates)
    }

    fun openPrivateDnsSettings(context: Context) {
        val candidates = listOf(
            Intent(Settings.ACTION_WIRELESS_SETTINGS),
            Intent(Settings.ACTION_SETTINGS),
        )
        launchFirstAvailable(context, candidates)
    }

    private fun runShizukuCommand(args: Array<String>): Boolean {
        var process: Process? = null
        return try {
            val method = resolveNewProcessMethod() ?: return false
            val raw = method.invoke(null, args, null, null)
            process = raw as? Process ?: return false
            val finished = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                process.waitFor(SHELL_TIMEOUT_MS, TimeUnit.MILLISECONDS)
            } else {
                process.waitFor()
                true
            }
            finished && process.exitValue() == 0
        } catch (_: Throwable) {
            false
        } finally {
            try {
                process?.destroy()
            } catch (_: Throwable) {
                // Ignore cleanup error
            }
        }
    }

    private fun launchFirstAvailable(context: Context, intents: List<Intent>) {
        for (intent in intents) {
            try {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                return
            } catch (_: Exception) {
                // Try next fallback intent
            }
        }
    }

    private fun resolveNewProcessMethod(): Method? {
        cachedNewProcessMethod?.let { return it }
        return try {
            Shizuku::class.java.getDeclaredMethod(
                "newProcess",
                Array<String>::class.java,
                Array<String>::class.java,
                String::class.java,
            ).apply {
                isAccessible = true
                cachedNewProcessMethod = this
            }
        } catch (_: Throwable) {
            null
        }
    }
}
