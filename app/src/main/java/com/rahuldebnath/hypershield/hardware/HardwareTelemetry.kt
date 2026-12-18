package com.rahuldebnath.hypershield.hardware

import android.app.ActivityManager
import android.app.AppOpsManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.display.DisplayManager
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.PowerManager
import android.os.Process
import android.os.StatFs
import android.provider.Settings
import android.view.Display
import kotlin.math.abs
import kotlin.math.roundToInt

data class DeviceHardwareInfo(
    val deviceName: String,
    val manufacturer: String,
    val androidVersion: String,
    val cpuCores: Int,
    val cpuAbi: String,
    val refreshRateHz: Int,
)

data class StorageTelemetry(
    val totalBytes: Long,
    val freeBytes: Long,
    val usedBytes: Long,
    val usedFraction: Float,
)

data class RamTelemetry(
    val totalBytes: Long,
    val availableBytes: Long,
    val usedBytes: Long,
    val usedFraction: Float,
    val lowMemory: Boolean,
)

data class BatteryTelemetry(
    val levelPercent: Int,
    val isCharging: Boolean,
    val statusLabel: String,
    val pluggedSource: String,
    val voltageMv: Int,
    val currentMa: Float,
    val livePowerWatts: Float,
    val temperatureC: Float,
    val healthLabel: String,
    val isHealthy: Boolean,
    val technology: String,
    val estimatedTimeLabel: String = "--",
    val cycleCount: Int = -1,
    val currentChargeMah: Int = -1,
    val estimatedFullMah: Int = -1,
    val chargingSpeedTier: String = "Trickle Charge",
    val peakChargingWatts: Float = 0f,
    val negotiatedMaxWatts: Float = 0f,
)

data class SecurityDiagnosticReport(
    val score: Int,
    val storage: StorageTelemetry,
    val ram: RamTelemetry,
    val battery: BatteryTelemetry,
    val findings: List<DiagnosticFinding>,
)

data class DiagnosticFinding(
    val title: String,
    val detail: String,
    val severity: FindingSeverity,
)

enum class FindingSeverity { GOOD, WARNING, CRITICAL }

object HardwareTelemetry {

    @Volatile
    private var sessionPeakWatts: Float = 0f

    fun resetChargingSessionPeak() {
        sessionPeakWatts = 0f
    }

    fun recordAndGetSessionPeakWatts(isCharging: Boolean, liveWatts: Float): Float {
        if (!isCharging) {
            sessionPeakWatts = 0f
            return 0f
        }
        val clamped = liveWatts.coerceAtLeast(0f)
        if (clamped > sessionPeakWatts) {
            sessionPeakWatts = clamped
        }
        return sessionPeakWatts
    }

    fun resolveChargingSpeedTier(watts: Float): String = when {
        watts >= 25.0f -> "Super Fast Charge"
        watts >= 15.0f -> "Fast Charge"
        watts >= 7.5f -> "Standard Charge"
        else -> "Trickle Charge"
    }

    fun formatCompactWattsValue(watts: Float): String {
        val safe = watts.coerceAtLeast(0f)
        return if (safe >= 10f) {
            safe.roundToInt().toString()
        } else {
            "%.1f".format(java.util.Locale.US, safe)
        }
    }

    fun getDeviceInfo(context: Context): DeviceHardwareInfo {
        val rawManufacturer = Build.MANUFACTURER.orEmpty().trim()
        val rawModel = Build.MODEL.orEmpty().trim()
        val formattedManufacturer = rawManufacturer.replaceFirstChar {
            if (it.isLowerCase()) it.titlecase() else it.toString()
        }
        val deviceName = if (
            rawManufacturer.isNotEmpty() &&
            rawModel.startsWith(rawManufacturer, ignoreCase = true)
        ) {
            rawModel.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
        } else {
            "$formattedManufacturer $rawModel".trim()
        }

        val displayManager = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
        val display = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)
        val refreshRate = display?.refreshRate?.roundToInt()?.takeIf { it > 0 } ?: 60

        return DeviceHardwareInfo(
            deviceName = deviceName.ifBlank { "Android Device" },
            manufacturer = rawManufacturer,
            androidVersion = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
            cpuCores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1),
            cpuAbi = Build.SUPPORTED_ABIS.firstOrNull() ?: "Unknown",
            refreshRateHz = refreshRate,
        )
    }

    fun getStorageTelemetry(): StorageTelemetry {
        val stat = StatFs(Environment.getDataDirectory().path)
        val total = stat.totalBytes.coerceAtLeast(1L)
        val free = stat.availableBytes.coerceIn(0L, total)
        val used = (total - free).coerceAtLeast(0L)
        return StorageTelemetry(
            totalBytes = total,
            freeBytes = free,
            usedBytes = used,
            usedFraction = (used.toDouble() / total.toDouble()).toFloat().coerceIn(0f, 1f),
        )
    }

    fun getRamTelemetry(context: Context): RamTelemetry {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val info = ActivityManager.MemoryInfo()
        am.getMemoryInfo(info)
        val total = info.totalMem.coerceAtLeast(1L)
        val avail = info.availMem.coerceIn(0L, total)
        val used = (total - avail).coerceAtLeast(0L)
        return RamTelemetry(
            totalBytes = total,
            availableBytes = avail,
            usedBytes = used,
            usedFraction = (used.toDouble() / total.toDouble()).toFloat().coerceIn(0f, 1f),
            lowMemory = info.lowMemory,
        )
    }

    fun getBatteryTelemetry(context: Context): BatteryTelemetry {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val percent = if (level >= 0 && scale > 0) {
            ((level * 100f) / scale).roundToInt().coerceIn(0, 100)
        } else {
            0
        }

        val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_UNKNOWN)
            ?: BatteryManager.BATTERY_STATUS_UNKNOWN
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        val statusLabel = when (status) {
            BatteryManager.BATTERY_STATUS_CHARGING -> "Charging"
            BatteryManager.BATTERY_STATUS_FULL -> "Fully Charged"
            BatteryManager.BATTERY_STATUS_DISCHARGING -> "Discharging"
            BatteryManager.BATTERY_STATUS_NOT_CHARGING -> "Not Charging"
            else -> "Unknown"
        }

        val plugged = intent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
        val pluggedSource = when {
            plugged and BatteryManager.BATTERY_PLUGGED_AC != 0 -> "Wired Power"
            plugged and BatteryManager.BATTERY_PLUGGED_USB != 0 -> "USB Power"
            plugged and BatteryManager.BATTERY_PLUGGED_WIRELESS != 0 -> "Wireless"
            else -> "On Battery"
        }

        val rawVoltage = intent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0
        val voltageMv = if (rawVoltage in 1..20) rawVoltage * 1000 else rawVoltage

        val batteryManager = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        val rawCurrent = try {
            batteryManager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW) ?: 0
        } catch (_: Exception) {
            0
        }
        val currentMa = when {
            rawCurrent == Int.MIN_VALUE || rawCurrent == 0 -> 0f
            abs(rawCurrent) > 20_000 -> rawCurrent / 1000f
            else -> rawCurrent.toFloat()
        }
        val livePowerWatts = (voltageMv * abs(currentMa)) / 1_000_000f

        val rawTemp = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
        val tempC = rawTemp / 10f

        val health = intent?.getIntExtra(BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_UNKNOWN)
            ?: BatteryManager.BATTERY_HEALTH_UNKNOWN
        val healthLabel = when (health) {
            BatteryManager.BATTERY_HEALTH_GOOD -> "Good"
            BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Overheat"
            BatteryManager.BATTERY_HEALTH_DEAD -> "Degraded"
            BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Over Voltage"
            BatteryManager.BATTERY_HEALTH_COLD -> "Cold"
            BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE -> "Failure"
            else -> "Good"
        }
        val isHealthy = health == BatteryManager.BATTERY_HEALTH_GOOD ||
            health == BatteryManager.BATTERY_HEALTH_UNKNOWN

        val tech = intent?.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY)
            ?.takeIf { it.isNotBlank() } ?: "Li-ion"

        val cycleCount = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            try {
                intent?.getIntExtra(BatteryManager.EXTRA_CYCLE_COUNT, -1) ?: -1
            } catch (_: Exception) {
                -1
            }
        } else {
            -1
        }

        val chargeCounterUah = try {
            batteryManager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER) ?: 0
        } catch (_: Exception) {
            0
        }
        val currentChargeMah = if (chargeCounterUah > 0) chargeCounterUah / 1000 else -1
        val estimatedFullMah = if (currentChargeMah > 0 && percent >= 15) {
            (currentChargeMah * 100) / percent
        } else {
            -1
        }

        val estimatedTimeLabel = computeRealBatteryTimeEstimate(
            batteryManager = batteryManager,
            isCharging = isCharging,
            levelPercent = percent,
            currentMa = currentMa,
            chargeCounterUah = chargeCounterUah,
            healthLabel = healthLabel,
        )

        val peakChargingWatts = recordAndGetSessionPeakWatts(isCharging, livePowerWatts)
        val chargingSpeedTier = resolveChargingSpeedTier(livePowerWatts)

        val maxCurrentUa = try {
            intent?.getIntExtra("max_charging_current", 0) ?: 0
        } catch (_: Exception) {
            0
        }
        val maxVoltageUv = try {
            intent?.getIntExtra("max_charging_voltage", 0) ?: 0
        } catch (_: Exception) {
            0
        }
        val negotiatedMaxWatts = if (isCharging && maxCurrentUa > 0 && maxVoltageUv > 0) {
            ((maxCurrentUa.toDouble() / 1_000_000.0) * (maxVoltageUv.toDouble() / 1_000_000.0))
                .toFloat()
                .coerceAtLeast(0f)
        } else {
            0f
        }

        return BatteryTelemetry(
            levelPercent = percent,
            isCharging = isCharging,
            statusLabel = statusLabel,
            pluggedSource = pluggedSource,
            voltageMv = voltageMv,
            currentMa = currentMa,
            livePowerWatts = livePowerWatts,
            temperatureC = tempC,
            healthLabel = healthLabel,
            isHealthy = isHealthy,
            technology = tech,
            estimatedTimeLabel = estimatedTimeLabel,
            cycleCount = cycleCount,
            currentChargeMah = currentChargeMah,
            estimatedFullMah = estimatedFullMah,
            chargingSpeedTier = chargingSpeedTier,
            peakChargingWatts = peakChargingWatts,
            negotiatedMaxWatts = negotiatedMaxWatts,
        )
    }

    private fun computeRealBatteryTimeEstimate(
        batteryManager: BatteryManager?,
        isCharging: Boolean,
        levelPercent: Int,
        currentMa: Float,
        chargeCounterUah: Int,
        healthLabel: String,
    ): String {
        if (isCharging) {
            if (levelPercent >= 100) return "Full"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val remainingMs = try {
                    batteryManager?.computeChargeTimeRemaining() ?: -1L
                } catch (_: Exception) {
                    -1L
                }
                if (remainingMs > 0L) {
                    val totalMins = (remainingMs / 60_000L).coerceAtLeast(1L)
                    val hrs = totalMins / 60L
                    val mins = totalMins % 60L
                    return if (hrs > 0L) "${hrs}h ${mins}m" else "${mins}m"
                }
            }
            return "Charging"
        }

        val absCurrentMa = abs(currentMa)
        if (chargeCounterUah > 0 && absCurrentMa >= 40f) {
            val remainingMah = chargeCounterUah / 1000f
            val hoursFloat = (remainingMah / absCurrentMa).coerceIn(0.1f, 99f)
            val totalMins = (hoursFloat * 60f).roundToInt().coerceAtLeast(1)
            val hrs = totalMins / 60
            val mins = totalMins % 60
            return if (hrs > 0) "${hrs}h ${mins}m" else "${mins}m"
        }
        return healthLabel
    }

    fun runDiagnosticScan(context: Context): SecurityDiagnosticReport {
        val storage = getStorageTelemetry()
        val ram = getRamTelemetry(context)
        val battery = getBatteryTelemetry(context)

        var score = 100
        val findings = mutableListOf<DiagnosticFinding>()

        // Storage evaluation
        when {
            storage.usedFraction >= 0.90f -> {
                score -= 26
                findings += DiagnosticFinding(
                    title = "Storage Critically Full",
                    detail = "${formatBytes(storage.freeBytes)} remaining (${(storage.usedFraction * 100).roundToInt()}% used)",
                    severity = FindingSeverity.CRITICAL,
                )
            }
            storage.usedFraction >= 0.78f -> {
                score -= 12
                findings += DiagnosticFinding(
                    title = "Storage Getting High",
                    detail = "${formatBytes(storage.freeBytes)} free of ${formatBytes(storage.totalBytes)}",
                    severity = FindingSeverity.WARNING,
                )
            }
            else -> {
                findings += DiagnosticFinding(
                    title = "Storage Space Healthy",
                    detail = "${formatBytes(storage.freeBytes)} available (${(storage.usedFraction * 100).roundToInt()}% used)",
                    severity = FindingSeverity.GOOD,
                )
            }
        }

        // RAM evaluation
        when {
            ram.lowMemory || ram.usedFraction >= 0.88f -> {
                score -= 22
                findings += DiagnosticFinding(
                    title = "Memory Pressure Detected",
                    detail = "${formatBytes(ram.availableBytes)} free of ${formatBytes(ram.totalBytes)} RAM",
                    severity = FindingSeverity.CRITICAL,
                )
            }
            ram.usedFraction >= 0.75f -> {
                score -= 10
                findings += DiagnosticFinding(
                    title = "Moderate Memory Usage",
                    detail = "${formatBytes(ram.availableBytes)} free RAM available",
                    severity = FindingSeverity.WARNING,
                )
            }
            else -> {
                findings += DiagnosticFinding(
                    title = "System Memory Optimal",
                    detail = "${formatBytes(ram.availableBytes)} free of ${formatBytes(ram.totalBytes)}",
                    severity = FindingSeverity.GOOD,
                )
            }
        }

        // Battery thermal & health evaluation
        when {
            !battery.isHealthy -> {
                score -= 22
                findings += DiagnosticFinding(
                    title = "Battery Health Alert",
                    detail = "Reported health: ${battery.healthLabel} (${"%.1f".format(battery.temperatureC)}°C)",
                    severity = FindingSeverity.CRITICAL,
                )
            }
            battery.temperatureC >= 43f -> {
                score -= 18
                findings += DiagnosticFinding(
                    title = "Elevated Battery Temperature",
                    detail = "${"%.1f".format(battery.temperatureC)}°C — allow device to cool",
                    severity = FindingSeverity.CRITICAL,
                )
            }
            battery.temperatureC >= 39f -> {
                score -= 8
                findings += DiagnosticFinding(
                    title = "Warm Battery Thermals",
                    detail = "${"%.1f".format(battery.temperatureC)}°C • Health: ${battery.healthLabel}",
                    severity = FindingSeverity.WARNING,
                )
            }
            else -> {
                findings += DiagnosticFinding(
                    title = "Battery & Thermals Optimal",
                    detail = "${battery.levelPercent}% • ${"%.1f".format(battery.temperatureC)}°C • ${battery.healthLabel}",
                    severity = FindingSeverity.GOOD,
                )
            }
        }

        return SecurityDiagnosticReport(
            score = score.coerceIn(0, 100),
            storage = storage,
            ram = ram,
            battery = battery,
            findings = findings,
        )
    }

    fun hasOverlayPermission(context: Context): Boolean = try {
        Settings.canDrawOverlays(context)
    } catch (_: SecurityException) {
        false
    } catch (_: Exception) {
        false
    }

    fun hasUsageStatsPermission(context: Context): Boolean {
        return try {
            val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
            val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                appOps.unsafeCheckOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    Process.myUid(),
                    context.packageName,
                )
            } else {
                @Suppress("DEPRECATION")
                appOps.checkOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    Process.myUid(),
                    context.packageName,
                )
            }
            mode == AppOpsManager.MODE_ALLOWED
        } catch (_: SecurityException) {
            false
        } catch (_: IllegalStateException) {
            false
        } catch (_: Exception) {
            false
        }
    }

    fun isPowerSaveMode(context: Context): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return false
        return pm.isPowerSaveMode
    }

    fun isDndAccessGranted(context: Context): Boolean {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return false
        return nm.isNotificationPolicyAccessGranted
    }

    fun isDndEnabled(context: Context): Boolean {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return false
        return nm.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL
    }

    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        return try {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return false
            pm.isIgnoringBatteryOptimizations(context.packageName)
        } catch (_: Exception) {
            false
        }
    }

    fun isXiaomiOemDevice(): Boolean {
        val mfg = Build.MANUFACTURER.orEmpty().lowercase()
        val brand = Build.BRAND.orEmpty().lowercase()
        return mfg.contains("xiaomi") ||
            mfg.contains("redmi") ||
            mfg.contains("poco") ||
            brand.contains("xiaomi") ||
            brand.contains("redmi") ||
            brand.contains("poco")
    }

    fun formatBytes(bytes: Long): String {
        val value = bytes.coerceAtLeast(0L).toDouble()
        return when {
            value >= 1_073_741_824.0 -> "%.2f GB".format(value / 1_073_741_824.0)
            value >= 1_048_576.0 -> "%.1f MB".format(value / 1_048_576.0)
            value >= 1_024.0 -> "%.0f KB".format(value / 1_024.0)
            else -> "$bytes B"
        }
    }
}
