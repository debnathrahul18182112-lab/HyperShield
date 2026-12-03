package com.rahuldebnath.hypershield.updater

import com.example.BuildConfig
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

data class UpdateInfo(
    val latestVersion: String,
    val latestVersionCode: Int,
    val releaseNotes: String,
    val downloadUrl: String,
    val isUpdateAvailable: Boolean,
)

sealed interface UpdateCheckResult {
    data class Success(val info: UpdateInfo) : UpdateCheckResult
    data class Error(val message: String) : UpdateCheckResult
}

object UpdateChecker {
    private const val REMOTE_JSON_URL =
        "https://raw.githubusercontent.com/debnathrahul18182112-lab/HyperShield/main/remote.json"
    private const val GITHUB_RELEASES_API_URL =
        "https://api.github.com/repos/debnathrahul18182112-lab/HyperShield/releases/latest"
    private const val DEFAULT_RELEASE_URL =
        "https://github.com/debnathrahul18182112-lab/HyperShield/releases/latest"

    suspend fun checkForUpdates(): UpdateCheckResult = withContext(Dispatchers.IO) {
        val remoteResult = fetchRemoteJson()
        if (remoteResult != null) {
            return@withContext UpdateCheckResult.Success(remoteResult)
        }

        val fallbackResult = fetchGithubReleaseFallback()
        if (fallbackResult != null) {
            return@withContext UpdateCheckResult.Success(fallbackResult)
        }

        UpdateCheckResult.Error("Unable to reach GitHub update server. Please check your internet connection.")
    }

    private fun fetchRemoteJson(): UpdateInfo? {
        val raw = httpGet(REMOTE_JSON_URL) ?: return null
        return try {
            val json = JSONObject(raw)
            val latestVersion = json.optString("latestVersion", BuildConfig.VERSION_NAME)
            val latestVersionCode = json.optInt("latestVersionCode", BuildConfig.VERSION_CODE)
            val releaseNotes = json.optString(
                "releaseNotes",
                "Performance and stability improvements for HyperShield.",
            )
            val downloadUrl = json.optString("downloadUrl", DEFAULT_RELEASE_URL)
                .takeIf { it.startsWith("https://") } ?: DEFAULT_RELEASE_URL

            UpdateInfo(
                latestVersion = latestVersion,
                latestVersionCode = latestVersionCode,
                releaseNotes = releaseNotes,
                downloadUrl = downloadUrl,
                isUpdateAvailable = latestVersionCode > BuildConfig.VERSION_CODE,
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun fetchGithubReleaseFallback(): UpdateInfo? {
        val raw = httpGet(GITHUB_RELEASES_API_URL) ?: return null
        return try {
            val json = JSONObject(raw)
            val tagName = json.optString("tag_name", "").removePrefix("v").removePrefix("V")
                .ifBlank { BuildConfig.VERSION_NAME }
            val notes = json.optString("body", "Latest HyperShield release on GitHub.")
                .ifBlank { "Latest HyperShield release on GitHub." }
            val htmlUrl = json.optString("html_url", DEFAULT_RELEASE_URL)
                .takeIf { it.startsWith("https://") } ?: DEFAULT_RELEASE_URL

            val isNewer = isVersionNewer(tagName, BuildConfig.VERSION_NAME)
            val derivedCode = if (isNewer) BuildConfig.VERSION_CODE + 1 else BuildConfig.VERSION_CODE

            UpdateInfo(
                latestVersion = tagName,
                latestVersionCode = derivedCode,
                releaseNotes = notes,
                downloadUrl = htmlUrl,
                isUpdateAvailable = derivedCode > BuildConfig.VERSION_CODE,
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun httpGet(urlString: String): String? {
        var connection: HttpURLConnection? = null
        return try {
            val url = URL(urlString)
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8_000
                readTimeout = 8_000
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "HyperShield-Android/${BuildConfig.VERSION_NAME}")
            }
            if (connection.responseCode in 200..299) {
                BufferedReader(InputStreamReader(connection.inputStream)).use { reader ->
                    reader.readText()
                }
            } else {
                null
            }
        } catch (_: Exception) {
            null
        } finally {
            connection?.disconnect()
        }
    }

    private fun isVersionNewer(remote: String, current: String): Boolean {
        val rParts = remote.split(".").map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        val cParts = current.split(".").map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        val maxLen = maxOf(rParts.size, cParts.size)
        for (i in 0 until maxLen) {
            val r = rParts.getOrElse(i) { 0 }
            val c = cParts.getOrElse(i) { 0 }
            if (r > c) return true
            if (r < c) return false
        }
        return false
    }
}
