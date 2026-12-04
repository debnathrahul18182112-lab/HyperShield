package com.rahuldebnath.hypershield.hardware

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class RiskLevel(val label: String) {
    HIGH("Broad Access"),
    MEDIUM("Moderate"),
    LOW("Minimal"),
}

data class InstalledAppEntry(
    val packageName: String,
    val appName: String,
    val versionName: String,
    val isSystemApp: Boolean,
    val isLaunchable: Boolean,
    val icon: Drawable?,
)

data class AuditedAppEntry(
    val packageName: String,
    val appName: String,
    val icon: Drawable?,
    val sensitivePermissions: List<String>,
    val riskLevel: RiskLevel,
)

object PackageInspector {

    private val sensitivePermissionLabels = linkedMapOf(
        Manifest.permission.CAMERA to "Camera",
        Manifest.permission.RECORD_AUDIO to "Microphone",
        Manifest.permission.ACCESS_FINE_LOCATION to "Precise Location",
        Manifest.permission.READ_CONTACTS to "Contacts",
        Manifest.permission.SYSTEM_ALERT_WINDOW to "Display Over Apps",
        Manifest.permission.REQUEST_INSTALL_PACKAGES to "Install Apps",
    )

    suspend fun getLauncherUserApps(context: Context): List<InstalledAppEntry> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(mainIntent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(mainIntent, 0)
        }

        val seen = HashSet<String>()
        val list = mutableListOf<InstalledAppEntry>()
        for (ri in resolveInfos) {
            val pkg = ri.activityInfo?.packageName ?: continue
            if (pkg == context.packageName || !seen.add(pkg)) continue
            val appInfo = ri.activityInfo.applicationInfo
            val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            val pkgInfo = getPackageInfoSafe(pm, pkg, 0)
            val label = ri.loadLabel(pm).toString().takeIf { it.isNotBlank() } ?: pkg
            val icon = try {
                ri.loadIcon(pm)
            } catch (_: Exception) {
                null
            }
            list += InstalledAppEntry(
                packageName = pkg,
                appName = label,
                versionName = pkgInfo?.versionName ?: "1.0",
                isSystemApp = isSystem,
                isLaunchable = true,
                icon = icon,
            )
        }
        list.sortedBy { it.appName.lowercase() }
    }

    suspend fun getInstalledApps(
        context: Context,
        includeSystemApps: Boolean,
    ): List<InstalledAppEntry> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val packages = getInstalledPackagesSafe(pm, 0)
        val result = mutableListOf<InstalledAppEntry>()

        for (pkgInfo in packages) {
            val appInfo = pkgInfo.applicationInfo ?: continue
            val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0 &&
                (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) == 0
            if (!includeSystemApps && isSystem) continue

            val label = try {
                appInfo.loadLabel(pm).toString()
            } catch (_: Exception) {
                pkgInfo.packageName
            }
            val icon = try {
                appInfo.loadIcon(pm)
            } catch (_: Exception) {
                null
            }
            val launchable = pm.getLaunchIntentForPackage(pkgInfo.packageName) != null

            result += InstalledAppEntry(
                packageName = pkgInfo.packageName,
                appName = label,
                versionName = pkgInfo.versionName?.takeIf { it.isNotBlank() } ?: "1.0",
                isSystemApp = isSystem,
                isLaunchable = launchable,
                icon = icon,
            )
        }
        result.sortedBy { it.appName.lowercase() }
    }

    suspend fun auditUserAppPermissions(context: Context): List<AuditedAppEntry> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val packages = getInstalledPackagesSafe(pm, PackageManager.GET_PERMISSIONS)
        val audited = mutableListOf<AuditedAppEntry>()

        for (pkgInfo in packages) {
            val appInfo = pkgInfo.applicationInfo ?: continue
            val isPureSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0 &&
                (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) == 0
            if (isPureSystem) continue

            val requested = pkgInfo.requestedPermissions ?: emptyArray()
            val flags = pkgInfo.requestedPermissionsFlags ?: IntArray(0)
            val grantedSensitive = mutableListOf<String>()

            for (index in requested.indices) {
                val permName = requested[index]
                val friendlyLabel = sensitivePermissionLabels[permName] ?: continue
                val isGranted = index < flags.size &&
                    (flags[index] and PackageInfo.REQUESTED_PERMISSION_GRANTED) != 0
                if (isGranted) {
                    grantedSensitive += friendlyLabel
                }
            }

            val risk = when {
                grantedSensitive.size >= 3 -> RiskLevel.HIGH
                grantedSensitive.size in 1..2 -> RiskLevel.MEDIUM
                else -> RiskLevel.LOW
            }

            val label = try {
                appInfo.loadLabel(pm).toString()
            } catch (_: Exception) {
                pkgInfo.packageName
            }
            val icon = try {
                appInfo.loadIcon(pm)
            } catch (_: Exception) {
                null
            }

            audited += AuditedAppEntry(
                packageName = pkgInfo.packageName,
                appName = label,
                icon = icon,
                sensitivePermissions = grantedSensitive,
                riskLevel = risk,
            )
        }

        audited.sortedWith(
            compareBy<AuditedAppEntry> {
                when (it.riskLevel) {
                    RiskLevel.HIGH -> 0
                    RiskLevel.MEDIUM -> 1
                    RiskLevel.LOW -> 2
                }
            }.thenByDescending { it.sensitivePermissions.size }
                .thenBy { it.appName.lowercase() }
        )
    }

    private fun getInstalledPackagesSafe(pm: PackageManager, flags: Int): List<PackageInfo> {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(flags.toLong()))
            } else {
                @Suppress("DEPRECATION")
                pm.getInstalledPackages(flags)
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun getPackageInfoSafe(pm: PackageManager, pkg: String, flags: Int): PackageInfo? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(flags.toLong()))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(pkg, flags)
            }
        } catch (_: Exception) {
            null
        }
    }
}
