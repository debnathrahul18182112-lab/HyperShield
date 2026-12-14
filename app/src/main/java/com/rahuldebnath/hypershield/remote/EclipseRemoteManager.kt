package com.rahuldebnath.hypershield.remote

import android.content.Context
import android.os.SystemClock
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Offline-first Eclipse Core Remote Control manager for HyperShield.
 * Fetches live JSON from GitHub Contents API with raw.githubusercontent.com fallback,
 * caches raw JSON in SharedPreferences, and exposes StateFlow for Compose UI.
 */
object EclipseRemoteManager {

    private const val APP_ID = "hypershield"
    private const val PREFS_NAME = "eclipse_core_remote_prefs"
    private const val KEY_CACHED_JSON = "cached_apps_config_json"
    private const val KEY_CACHED_UPDATED_MS = "cached_apps_config_updated_ms"
    private const val KEY_DISMISSED_BANNER_KEY = "dismissed_banner_key"

    private const val PRIMARY_API_URL =
        "https://api.github.com/repos/debnathrahul18182112-lab/Hikari-Deck/contents/remote-control/apps-config.json"
    private const val FALLBACK_RAW_BASE_URL =
        "https://raw.githubusercontent.com/debnathrahul18182112-lab/Hikari-Deck/main/remote-control/apps-config.json"

    private const val CONNECT_TIMEOUT_MS = 6_000
    private const val READ_TIMEOUT_MS = 6_000
    private const val REFRESH_THROTTLE_MS = 15_000L
    private const val MAX_RESPONSE_BYTES = 1_048_576 // 1 MB safety cap

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val initialized = AtomicBoolean(false)
    private val isFetchInFlight = AtomicBoolean(false)

    @Volatile
    private var lastFetchAttemptElapsedMs: Long = 0L

    private val _config = MutableStateFlow(EclipseRemoteConfig())
    val config: StateFlow<EclipseRemoteConfig> = _config.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _dismissedBannerKey = MutableStateFlow<String?>(null)
    val dismissedBannerKey: StateFlow<String?> = _dismissedBannerKey.asStateFlow()

    fun init(context: Context) {
        if (!initialized.compareAndSet(false, true)) return
        val appContext = context.applicationContext
        try {
            val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            _dismissedBannerKey.value = prefs.getString(KEY_DISMISSED_BANNER_KEY, null)
            val cachedJson = prefs.getString(KEY_CACHED_JSON, null)
            val cachedUpdatedMs = prefs.getLong(KEY_CACHED_UPDATED_MS, 0L)
            if (!cachedJson.isNullOrBlank()) {
                val parsed = EclipseRemoteParser.parseAppConfig(
                    rawJson = cachedJson,
                    appId = APP_ID,
                    updatedAtMs = cachedUpdatedMs,
                )
                if (parsed != null) {
                    _config.value = parsed
                }
            }
        } catch (_: Exception) {
            // Keep default offline config safely if SharedPreferences cannot be read
        }
    }

    fun refresh(context: Context, force: Boolean = false) {
        val appContext = context.applicationContext
        if (!initialized.get()) {
            init(appContext)
        }

        val nowElapsed = SystemClock.elapsedRealtime()
        if (!force && lastFetchAttemptElapsedMs > 0L &&
            (nowElapsed - lastFetchAttemptElapsedMs) < REFRESH_THROTTLE_MS
        ) {
            return
        }
        if (!isFetchInFlight.compareAndSet(false, true)) return

        lastFetchAttemptElapsedMs = nowElapsed
        _isRefreshing.value = true

        scope.launch {
            try {
                val rawJson = fetchRemoteJsonWithFallback()
                if (!rawJson.isNullOrBlank()) {
                    val nowWallMs = System.currentTimeMillis()
                    val parsed = EclipseRemoteParser.parseAppConfig(
                        rawJson = rawJson,
                        appId = APP_ID,
                        updatedAtMs = nowWallMs,
                    )
                    if (parsed != null) {
                        _config.value = parsed
                        saveCachedJson(appContext, rawJson, nowWallMs)
                    }
                }
            } catch (_: Exception) {
                // Offline or transient network error — keep cached config
            } finally {
                _isRefreshing.value = false
                isFetchInFlight.set(false)
            }
        }
    }

    fun dismissBanner(context: Context, dismissalKey: String) {
        _dismissedBannerKey.value = dismissalKey
        try {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_DISMISSED_BANNER_KEY, dismissalKey)
                .apply()
        } catch (_: Exception) {
            // Ignore preference write errors
        }
    }

    fun isFeatureEnabled(key: String, default: Boolean = false): Boolean =
        _config.value.isFeatureEnabled(key, default)

    fun getRemoteVar(key: String, default: String = ""): String =
        _config.value.getRemoteVar(key, default)

    private fun saveCachedJson(context: Context, rawJson: String, updatedAtMs: Long) {
        try {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_CACHED_JSON, rawJson)
                .putLong(KEY_CACHED_UPDATED_MS, updatedAtMs)
                .apply()
        } catch (_: Exception) {
            // Ignore cache write errors
        }
    }

    private fun fetchRemoteJsonWithFallback(): String? {
        val primaryBody = executeHttpGet(
            urlString = PRIMARY_API_URL,
            extraHeaders = mapOf(
                "Accept" to "application/vnd.github.raw+json",
                "Cache-Control" to "no-cache",
                "User-Agent" to "EclipseCore-Android",
            ),
        )
        if (!primaryBody.isNullOrBlank()) return primaryBody

        val fallbackUrl = "$FALLBACK_RAW_BASE_URL?t=${System.currentTimeMillis()}"
        return executeHttpGet(
            urlString = fallbackUrl,
            extraHeaders = mapOf(
                "Cache-Control" to "no-cache",
                "User-Agent" to "EclipseCore-Android",
            ),
        )
    }

    private fun executeHttpGet(
        urlString: String,
        extraHeaders: Map<String, String>,
    ): String? {
        var connection: HttpURLConnection? = null
        return try {
            val url = URL(urlString)
            connection = (url.openConnection() as? HttpURLConnection) ?: return null
            connection.requestMethod = "GET"
            connection.connectTimeout = CONNECT_TIMEOUT_MS
            connection.readTimeout = READ_TIMEOUT_MS
            connection.useCaches = false
            connection.instanceFollowRedirects = true
            extraHeaders.forEach { (key, value) ->
                connection.setRequestProperty(key, value)
            }

            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                return null
            }

            BufferedInputStream(connection.inputStream).use { input ->
                val buffer = ByteArray(8_192)
                val output = ByteArrayOutputStream()
                var totalBytes = 0
                while (true) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    totalBytes += read
                    if (totalBytes > MAX_RESPONSE_BYTES) return null
                    output.write(buffer, 0, read)
                }
                output.toString(StandardCharsets.UTF_8.name())
            }
        } catch (_: Exception) {
            null
        } finally {
            connection?.disconnect()
        }
    }
}
