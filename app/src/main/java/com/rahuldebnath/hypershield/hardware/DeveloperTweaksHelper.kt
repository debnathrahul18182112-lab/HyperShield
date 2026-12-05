package com.rahuldebnath.hypershield.hardware

import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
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

/**
 * Offline helper for reading Developer Mode & Multi-Window global flags,
 * toggling them directly via Shizuku (`settings put global`) when authorized,
 * or deep-linking directly into Android Developer Options / About Phone settings.
 */
object DeveloperTweaksHelper {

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

    fun isTweakEnabled(context: Context, tweak: DevMultiWindowTweak): Boolean {
        return try {
            Settings.Global.getInt(context.contentResolver, tweak.globalKey, 0) == 1
        } catch (_: Throwable) {
            false
        }
    }

    fun isShizukuConnected(): Boolean = ShizukuFpsProvider.isAuthorized()

    /**
     * Applies `settings put global <key> <0|1>` via Shizuku.
     * Must be invoked off the main thread. Returns true if the setting updated cleanly.
     */
    fun setTweakViaShizuku(
        context: Context,
        tweak: DevMultiWindowTweak,
        enable: Boolean,
    ): Boolean {
        if (!isShizukuConnected()) return false
        val valueArg = if (enable) "1" else "0"
        var process: Process? = null
        val executed = try {
            val method = resolveNewProcessMethod() ?: return false
            val raw = method.invoke(
                null,
                arrayOf("settings", "put", "global", tweak.globalKey, valueArg),
                null,
                null,
            )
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
        return executed && isTweakEnabled(context, tweak) == enable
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
