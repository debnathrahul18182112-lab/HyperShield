package com.rahuldebnath.hypershield.gameturbo

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import java.io.BufferedReader
import java.io.InputStreamReader
import java.lang.reflect.Method
import java.util.concurrent.TimeUnit
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt
import rikka.shizuku.Shizuku

enum class ShizukuStatus(val label: String) {
    NOT_INSTALLED("Not Installed"),
    SERVICE_NOT_RUNNING("Service Not Running"),
    PERMISSION_NEEDED("Permission Needed"),
    CONNECTED("Connected"),
}

data class ShizukuFpsSample(
    val fps: Int,
    val frameTimeMs: Float,
    val onePercentLowFps: Int,
    val jankCount: Int,
    val sourceLabel: String = "GPU",
)

/**
 * Optional Shizuku Pro FPS reader that queries SurfaceFlinger (--latency) with a
 * gfxinfo framestats fallback to measure exact per-game GPU presented frame rate.
 *
 * All Shizuku calls are defensively guarded with try/catch(Throwable) so devices
 * without Shizuku installed or running never crash.
 */
class ShizukuFpsProvider {

    private var cachedPackage: String? = null
    private var cachedLayerName: String? = null
    private var lastLayerLookupElapsedMs: Long = 0L
    private var lastObservedPresentNs: Long = 0L
    private var lastPollElapsedMs: Long = 0L

    private val rollingFrameDeltasNs = ArrayDeque<Long>(ROLLING_BUFFER_SIZE)

    fun resetSessionCache() {
        cachedPackage = null
        cachedLayerName = null
        lastLayerLookupElapsedMs = 0L
        lastObservedPresentNs = 0L
        lastPollElapsedMs = 0L
        rollingFrameDeltasNs.clear()
    }

    /**
     * Reads true per-game GPU presented frames over the last 1 second via Shizuku.
     * Must be called on Dispatchers.IO. Returns null if Shizuku is unavailable or no
     * valid frame timestamps could be obtained so the caller can fall back smoothly.
     */
    fun sampleGameGpuFps(packageName: String, maxRefreshHz: Int): ShizukuFpsSample? {
        if (!SAFE_PACKAGE_REGEX.matches(packageName)) return null
        if (!isAuthorized()) return null

        if (cachedPackage != packageName) {
            resetSessionCache()
            cachedPackage = packageName
        }

        val clampedMaxHz = maxRefreshHz.coerceAtLeast(30)
        val sfSample = trySampleSurfaceFlinger(packageName, clampedMaxHz)
        if (sfSample != null) {
            return sfSample
        }

        return trySampleGfxInfo(packageName, clampedMaxHz)
    }

    private fun trySampleSurfaceFlinger(packageName: String, maxRefreshHz: Int): ShizukuFpsSample? {
        val nowElapsed = SystemClock.elapsedRealtime()
        var layer = cachedLayerName
        if (layer == null || (nowElapsed - lastLayerLookupElapsedMs) >= LAYER_REFRESH_INTERVAL_MS) {
            layer = findActiveGameLayer(packageName)
            cachedLayerName = layer
            lastLayerLookupElapsedMs = nowElapsed
        }
        if (layer.isNullOrBlank()) return null

        val escapedLayer = layer.replace("'", "'\\''")
        val output = runShizukuShell("dumpsys SurfaceFlinger --latency '$escapedLayer'")
        if (output.isNullOrBlank()) {
            cachedLayerName = null
            return null
        }

        val parsed = parseSurfaceFlingerTimestamps(output)
        if (parsed.isEmpty()) {
            // Layer may have been recreated (e.g. scene/orientation change) — re-query next tick
            cachedLayerName = null
            return null
        }

        return computeMetricsFromPresentTimestamps(
            presentTimestampsNs = parsed,
            maxRefreshHz = maxRefreshHz,
            nowElapsedMs = nowElapsed,
        )
    }

    private fun findActiveGameLayer(packageName: String): String? {
        val listOutput = runShizukuShell("dumpsys SurfaceFlinger --list") ?: return null
        val candidates = listOutput
            .lineSequence()
            .map { it.trim() }
            .filter { line ->
                line.isNotEmpty() &&
                    line.contains(packageName) &&
                    !line.contains("Splash", ignoreCase = true) &&
                    !line.contains("Snapshot", ignoreCase = true) &&
                    !line.contains("Background", ignoreCase = true) &&
                    !line.contains("Dim", ignoreCase = true)
            }
            .toList()

        if (candidates.isEmpty()) return null

        // Prefer active SurfaceView / BLAST game render buffers first
        return candidates.lastOrNull { it.contains("SurfaceView", ignoreCase = true) && it.contains("BLAST", ignoreCase = true) }
            ?: candidates.lastOrNull { it.contains("SurfaceView", ignoreCase = true) }
            ?: candidates.lastOrNull { it.contains("BLAST", ignoreCase = true) }
            ?: candidates.lastOrNull()
    }

    private fun parseSurfaceFlingerTimestamps(output: String): List<Long> {
        val lines = output.lines()
        if (lines.size <= 1) return emptyList()

        val timestamps = ArrayList<Long>(lines.size)
        // Line 0 is the refresh period in ns; subsequent lines are desired \t actual \t ready
        for (i in 1 until lines.size) {
            val line = lines[i].trim()
            if (line.isEmpty()) continue
            val parts = line.split('\t')
            if (parts.size < 2) continue
            val actualPresentNs = parts[1].trim().toLongOrNull() ?: continue
            if (actualPresentNs <= 0L || actualPresentNs == Long.MAX_VALUE) continue
            timestamps.add(actualPresentNs)
        }
        if (timestamps.size > 1) {
            timestamps.sort()
        }
        return timestamps
    }

    private fun trySampleGfxInfo(packageName: String, maxRefreshHz: Int): ShizukuFpsSample? {
        val output = runShizukuShell("dumpsys gfxinfo $packageName framestats") ?: return null
        val lines = output.lines()
        var inProfileBlock = false
        val completedTimestampsNs = ArrayList<Long>(128)

        for (rawLine in lines) {
            val line = rawLine.trim()
            if (line == "---PROFILEDATA---") {
                inProfileBlock = !inProfileBlock
                continue
            }
            if (!inProfileBlock || line.isEmpty() || line.startsWith("Flags")) continue

            val cols = line.split(',')
            if (cols.size < 14) continue
            val flags = cols[0].trim().toLongOrNull() ?: continue
            // Skip frames flagged as outlier / non-rendering if bit 0 indicates incomplete
            val frameCompletedNs = cols[13].trim().toLongOrNull() ?: continue
            if (flags < 0L || frameCompletedNs <= 0L || frameCompletedNs == Long.MAX_VALUE) continue
            completedTimestampsNs.add(frameCompletedNs)
        }

        if (completedTimestampsNs.isEmpty()) return null
        completedTimestampsNs.sort()

        return computeMetricsFromPresentTimestamps(
            presentTimestampsNs = completedTimestampsNs,
            maxRefreshHz = maxRefreshHz,
            nowElapsedMs = SystemClock.elapsedRealtime(),
        )
    }

    private fun computeMetricsFromPresentTimestamps(
        presentTimestampsNs: List<Long>,
        maxRefreshHz: Int,
        nowElapsedMs: Long,
    ): ShizukuFpsSample? {
        if (presentTimestampsNs.isEmpty()) return null

        val latestNs = presentTimestampsNs.last()
        val prevObservedNs = lastObservedPresentNs
        val prevPollMs = lastPollElapsedMs
        lastPollElapsedMs = nowElapsedMs

        // Detect stalled/frozen game where no new GPU frame was presented since previous 1s poll
        if (prevObservedNs > 0L && latestNs <= prevObservedNs) {
            val stallMs = (nowElapsedMs - prevPollMs).coerceAtLeast(500L)
            val stallNs = stallMs * 1_000_000L
            pushRollingDelta(stallNs)
            val onePercentLow = computeOnePercentLowFps(maxRefreshHz)
            val jank = computeJankCount(maxRefreshHz)
            return ShizukuFpsSample(
                fps = 0,
                frameTimeMs = stallMs.toFloat(),
                onePercentLowFps = onePercentLow,
                jankCount = jank,
            )
        }

        // Feed newly observed consecutive frame deltas into the 100-frame rolling buffer
        var prevTs = if (prevObservedNs > 0L) prevObservedNs else 0L
        var newFramesCount = 0
        for (ts in presentTimestampsNs) {
            if (prevObservedNs > 0L && ts <= prevObservedNs) continue
            if (prevTs > 0L) {
                val deltaNs = ts - prevTs
                if (deltaNs in MIN_VALID_DELTA_NS..MAX_VALID_DELTA_NS) {
                    pushRollingDelta(deltaNs)
                }
            }
            prevTs = ts
            newFramesCount++
        }
        lastObservedPresentNs = latestNs

        // Count actual frames presented in the trailing 1-second window from latestNs
        val oneSecCutoffNs = latestNs - ONE_SECOND_NS
        var framesInLastSecond = 0
        var windowFirstNs = 0L
        for (ts in presentTimestampsNs) {
            if (ts >= oneSecCutoffNs) {
                if (windowFirstNs == 0L) windowFirstNs = ts
                framesInLastSecond++
            }
        }

        // Compute true FPS (can drop all the way down to 1, 2, 15, 24, 30 during heavy lag)
        val rawFps = if (prevObservedNs > 0L && prevPollMs > 0L) {
            val pollSpanSec = ((nowElapsedMs - prevPollMs).coerceIn(250L, 2_500L)) / 1_000.0
            val polledRate = (newFramesCount.toDouble() / pollSpanSec).roundToInt()
            // Use the more responsive of trailing-1s count vs polled delta rate
            if (framesInLastSecond <= 1) newFramesCount else minOf(framesInLastSecond, polledRate.coerceAtLeast(1))
        } else {
            framesInLastSecond
        }

        val clampedFps = rawFps.coerceIn(0, maxRefreshHz)
        val avgFrameTimeMs = when {
            framesInLastSecond >= 2 && latestNs > windowFirstNs -> {
                val avgDeltaNs = (latestNs - windowFirstNs).toDouble() / (framesInLastSecond - 1).toDouble()
                (avgDeltaNs / 1_000_000.0).toFloat()
            }
            clampedFps > 0 -> 1_000f / clampedFps.toFloat()
            else -> 0f
        }

        val onePercentLow = computeOnePercentLowFps(maxRefreshHz).let { computed ->
            if (computed > 0) minOf(computed, clampedFps.coerceAtLeast(1)) else clampedFps
        }
        val jankCount = computeJankCount(maxRefreshHz)

        return ShizukuFpsSample(
            fps = clampedFps,
            frameTimeMs = avgFrameTimeMs.coerceIn(0f, 999.9f),
            onePercentLowFps = onePercentLow.coerceIn(0, maxRefreshHz),
            jankCount = jankCount,
        )
    }

    private fun pushRollingDelta(deltaNs: Long) {
        if (rollingFrameDeltasNs.size >= ROLLING_BUFFER_SIZE) {
            rollingFrameDeltasNs.removeFirst()
        }
        rollingFrameDeltasNs.addLast(deltaNs)
    }

    private fun computeOnePercentLowFps(maxRefreshHz: Int): Int {
        if (rollingFrameDeltasNs.isEmpty()) return 0
        val sortedDesc = rollingFrameDeltasNs.sortedDescending()
        val sampleSliceCount = max(1, ceil(sortedDesc.size * 0.01).toInt())
        var sumSlowestNs = 0L
        for (i in 0 until sampleSliceCount) {
            sumSlowestNs += sortedDesc[i]
        }
        val avgSlowestNs = (sumSlowestNs.toDouble() / sampleSliceCount.toDouble()).coerceAtLeast(1.0)
        return (ONE_SECOND_NS.toDouble() / avgSlowestNs).roundToInt().coerceIn(0, maxRefreshHz)
    }

    private fun computeJankCount(maxRefreshHz: Int): Int {
        if (rollingFrameDeltasNs.isEmpty()) return 0
        val budgetThresholdNs = (ONE_SECOND_NS.toDouble() / maxRefreshHz.coerceAtLeast(30).toDouble()) * 1.5
        var jank = 0
        for (delta in rollingFrameDeltasNs) {
            if (delta.toDouble() > budgetThresholdNs) jank++
        }
        return jank
    }

    private fun runShizukuShell(command: String): String? {
        var process: Process? = null
        return try {
            val method = resolveNewProcessMethod() ?: return null
            val raw = method.invoke(null, arrayOf("sh", "-c", command), null, null)
            process = raw as? Process ?: return null

            val sb = StringBuilder(2048)
            BufferedReader(InputStreamReader(process.inputStream)).use { reader ->
                var line = reader.readLine()
                var lineCount = 0
                while (line != null && lineCount < MAX_SHELL_LINES) {
                    sb.append(line).append('\n')
                    line = reader.readLine()
                    lineCount++
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                process.waitFor(SHELL_TIMEOUT_MS, TimeUnit.MILLISECONDS)
            } else {
                process.waitFor()
            }
            sb.toString()
        } catch (_: Throwable) {
            null
        } finally {
            try {
                process?.destroy()
            } catch (_: Throwable) {
                // Ignore cleanup failure
            }
        }
    }

    companion object {
        const val SHIZUKU_PERMISSION_REQUEST_CODE = 105
        private const val SHIZUKU_MANAGER_PKG = "moe.shizuku.privileged.api"
        private const val ONE_SECOND_NS = 1_000_000_000L
        private const val MIN_VALID_DELTA_NS = 1_000_000L // 1 ms
        private const val MAX_VALID_DELTA_NS = 5_000_000_000L // 5 s
        private const val LAYER_REFRESH_INTERVAL_MS = 5_000L
        private const val ROLLING_BUFFER_SIZE = 100
        private const val SHELL_TIMEOUT_MS = 850L
        private const val MAX_SHELL_LINES = 400
        private val SAFE_PACKAGE_REGEX = Regex("^[a-zA-Z0-9._]+$")

        @Volatile
        private var cachedNewProcessMethod: Method? = null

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

        fun isAuthorized(): Boolean {
            return try {
                Shizuku.pingBinder() &&
                    !Shizuku.isPreV11() &&
                    Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
            } catch (_: Throwable) {
                false
            }
        }

        fun getStatus(context: Context): ShizukuStatus {
            return try {
                val binderAlive = try {
                    Shizuku.pingBinder()
                } catch (_: Throwable) {
                    false
                }
                if (!binderAlive) {
                    return if (isShizukuAppInstalled(context)) {
                        ShizukuStatus.SERVICE_NOT_RUNNING
                    } else {
                        ShizukuStatus.NOT_INSTALLED
                    }
                }
                if (Shizuku.isPreV11()) {
                    return ShizukuStatus.SERVICE_NOT_RUNNING
                }
                val granted = Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
                if (granted) ShizukuStatus.CONNECTED else ShizukuStatus.PERMISSION_NEEDED
            } catch (_: Throwable) {
                ShizukuStatus.NOT_INSTALLED
            }
        }

        fun requestPermission(): Boolean {
            return try {
                if (!Shizuku.pingBinder() || Shizuku.isPreV11()) return false
                if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) return true
                Shizuku.requestPermission(SHIZUKU_PERMISSION_REQUEST_CODE)
                true
            } catch (_: Throwable) {
                false
            }
        }

        fun registerStatusListeners(onStatusChanged: () -> Unit): () -> Unit {
            val receivedListener = Shizuku.OnBinderReceivedListener { onStatusChanged() }
            val deadListener = Shizuku.OnBinderDeadListener { onStatusChanged() }
            val permissionListener = Shizuku.OnRequestPermissionResultListener { requestCode, _ ->
                if (requestCode == SHIZUKU_PERMISSION_REQUEST_CODE) {
                    onStatusChanged()
                }
            }
            try {
                Shizuku.addBinderReceivedListenerSticky(receivedListener)
                Shizuku.addBinderDeadListener(deadListener)
                Shizuku.addRequestPermissionResultListener(permissionListener)
            } catch (_: Throwable) {
                // Shizuku unavailable on device
            }
            return {
                try {
                    Shizuku.removeBinderReceivedListener(receivedListener)
                    Shizuku.removeBinderDeadListener(deadListener)
                    Shizuku.removeRequestPermissionResultListener(permissionListener)
                } catch (_: Throwable) {
                    // Ignore cleanup failure
                }
            }
        }

        private fun isShizukuAppInstalled(context: Context): Boolean {
            return try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    context.packageManager.getPackageInfo(
                        SHIZUKU_MANAGER_PKG,
                        PackageManager.PackageInfoFlags.of(0),
                    )
                } else {
                    @Suppress("DEPRECATION")
                    context.packageManager.getPackageInfo(SHIZUKU_MANAGER_PKG, 0)
                }
                true
            } catch (_: Throwable) {
                false
            }
        }
    }
}
