package com.rahuldebnath.hypershield.hardware

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat

/**
 * Detects native system live capsule capabilities safely across Android API 26–36:
 *  - Android 16+ (API 36+) Promoted Live Updates
 *  - Xiaomi / Redmi / POCO HyperOS 3+ native Focus capsules
 *
 * Returns false on all other devices so the Live Charging Capsule remains completely
 * inactive and hidden in the UI.
 */
object LiveCapsuleSupport {

    private const val ACTION_MANAGE_APP_PROMOTED_NOTIFICATIONS =
        "android.settings.MANAGE_APP_PROMOTED_NOTIFICATIONS"

    private val HYPER_OS_MAJOR_REGEX = Regex("""(?:^|[^0-9])(\d+)""")

    fun isSupported(context: Context): Boolean =
        supportsAndroid16LiveUpdates(context) || supportsMiuiFocusCapsule()

    fun supportsAndroid16LiveUpdates(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < 36) return false
        return try {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return false
            val method = NotificationManager::class.java.getMethod("canPostPromotedNotifications")
            method.invoke(nm) is Boolean
        } catch (_: Throwable) {
            false
        }
    }

    fun canPostPromotedNotifications(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < 36) return false
        return try {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return false
            val method = NotificationManager::class.java.getMethod("canPostPromotedNotifications")
            (method.invoke(nm) as? Boolean) == true
        } catch (_: Throwable) {
            false
        }
    }

    fun supportsMiuiFocusCapsule(): Boolean {
        if (!HardwareTelemetry.isXiaomiOemDevice()) return false
        val osCode = getSystemProperty("ro.mi.os.version.code").trim().toIntOrNull()
        if (osCode != null) {
            return osCode >= 3
        }
        val osName = getSystemProperty("ro.mi.os.version.name").trim()
        val major = parseHyperOsMajorVersion(osName)
        return major != null && major >= 3
    }

    fun hasPostNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return try {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } catch (_: Throwable) {
            false
        }
    }

    fun openPromotedNotificationSettings(context: Context) {
        val pkg = context.packageName
        val candidates = buildList {
            if (Build.VERSION.SDK_INT >= 36) {
                add(
                    Intent(ACTION_MANAGE_APP_PROMOTED_NOTIFICATIONS).apply {
                        data = Uri.parse("package:$pkg")
                        putExtra(Settings.EXTRA_APP_PACKAGE, pkg)
                    },
                )
            }
            add(
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                    putExtra(Settings.EXTRA_APP_PACKAGE, pkg)
                },
            )
            add(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.parse("package:$pkg")
                },
            )
        }
        for (intent in candidates) {
            try {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                return
            } catch (_: Exception) {
                // Try next settings intent
            }
        }
    }

    internal fun parseHyperOsMajorVersion(versionName: String): Int? {
        if (versionName.isBlank()) return null
        val match = HYPER_OS_MAJOR_REGEX.find(versionName.trim()) ?: return null
        return match.groupValues.getOrNull(1)?.toIntOrNull()
    }

    @SuppressLint("PrivateApi")
    private fun getSystemProperty(key: String): String {
        return try {
            val clazz = Class.forName("android.os.SystemProperties")
            val getMethod = clazz.getMethod("get", String::class.java, String::class.java)
            (getMethod.invoke(null, key, "") as? String).orEmpty()
        } catch (_: Throwable) {
            ""
        }
    }
}
