package com.rahuldebnath.hypershield.hardware

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.rahuldebnath.hypershield.gameturbo.ShizukuFpsProvider
import java.lang.reflect.Method
import java.util.concurrent.TimeUnit
import rikka.shizuku.Shizuku

enum class DevMultiWindowTweak(
    val globalKey: String,
    val label: String,
) {
    FORCE_RESIZABLE("force_resizable_activities", "Force Resizable"),
    MULTI_WINDOW_NON_RESIZABLE("enable_non_resizable_multi_window", "Multi-Window Non-Resizable"),
    FREEFORM_WINDOWS("enable_freeform_support", "Freeform Windows"),
}

data class DevTweakShizukuResult(
    val success: Boolean,
    val newlyUnlockedPermanentDirect: Boolean,
)

/**
 * Offline helper for reading Developer Mode & Multi-Window global flags,
 * toggling directly via `Settings.Global.putInt` when `WRITE_SECURE_SETTINGS` is granted
 * (surviving reboots even with Shizuku OFF), auto-granting `WRITE_SECURE_SETTINGS` +
 * toggling via Shizuku when running, or falling back to Developer Options / Device Info settings.
 */
object DeveloperTweaksHelper {

    const val ADB_GRANT_WRITE_SECURE_SETTINGS_CMD =
        "adb shell pm grant com.rahuldebnath.hypershield android.permission.WRITE_SECURE_SETTINGS"

    private const val SHELL_TIMEOUT_MS = 1_500L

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

    fun isTweakEnabled(context: Context, tweak: DevMultiWindowTweak): Boolean {
        return try {
            Settings.Global.getInt(context.contentResolver, tweak.globalKey, 0) == 1
        } catch (_: Throwable) {
            false
        }
    }

    fun isShizukuConnected(): Boolean = ShizukuFpsProvider.isAuthorized()

    /**
     * Priority 1 (Instant & Permanent): writes directly to `Settings.Global` when
     * `WRITE_SECURE_SETTINGS` is granted — works with zero shell overhead even with Shizuku OFF.
     */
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

    /**
     * Grants `android.permission.WRITE_SECURE_SETTINGS` permanently via Shizuku so future
     * toggles work directly via `Settings.Global.putInt` even after reboot with Shizuku OFF.
     * Must be invoked off the main thread.
     */
    fun grantWriteSecureSettingsViaShizuku(context: Context): Boolean {
        if (hasWriteSecureSettings(context)) return true
        if (!isShizukuConnected()) return false
        val pkg = context.packageName
        runShizukuCommand(
            arrayOf("pm", "grant", pkg, Manifest.permission.WRITE_SECURE_SETTINGS),
        )
        return hasWriteSecureSettings(context)
    }

    /**
     * Priority 2 (Shizuku running): permanently grants `WRITE_SECURE_SETTINGS` once via
     * `pm grant`, AND applies `settings put global <key> <1/0>` so the toggle takes effect immediately.
     * Must be invoked off the main thread.
     */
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
