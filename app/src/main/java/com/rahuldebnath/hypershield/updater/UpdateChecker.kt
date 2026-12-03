package com.rahuldebnath.hypershield.updater

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.BuildConfig
import java.io.BufferedReader
import java.io.File
import java.io.FileOutputStream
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
    val githubPageUrl: String,
    val isUpdateAvailable: Boolean,
)

sealed interface UpdateCheckResult {
    data class Success(val info: UpdateInfo) : UpdateCheckResult
    data class Error(val message: String) : UpdateCheckResult
}

sealed interface ApkInstallResult {
    data object Launched : ApkInstallResult
    data object NeedsInstallPermission : ApkInstallResult
    data class Error(val message: String) : ApkInstallResult
}

object UpdateChecker {
    private const val REMOTE_JSON_URL =
        "https://raw.githubusercontent.com/debnathrahul18182112-lab/HyperShield/main/remote.json"
    private const val GITHUB_RELEASES_API_URL =
        "https://api.github.com/repos/debnathrahul18182112-lab/HyperShield/releases/latest"
    private const val DEFAULT_RELEASE_PAGE_URL =
        "https://github.com/debnathrahul18182112-lab/HyperShield/releases/latest"
    private const val UPDATE_APK_FILENAME = "HyperShield-update.apk"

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

    suspend fun downloadApk(
        context: Context,
        apkUrl: String,
        onProgress: (Int) -> Unit,
    ): Result<File> = withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null
        try {
            val downloadsDir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
                ?: File(context.filesDir, "downloads")
            if (!downloadsDir.exists()) {
                downloadsDir.mkdirs()
            }
            val destinationFile = File(downloadsDir, UPDATE_APK_FILENAME)
            if (destinationFile.exists()) {
                destinationFile.delete()
            }

            connection = openConnectionFollowingRedirects(apkUrl)
                ?: return@withContext Result.failure(IllegalStateException("Unable to connect to download server."))

            val responseCode = connection.responseCode
            if (responseCode !in 200..299) {
                return@withContext Result.failure(
                    IllegalStateException("Download failed with HTTP $responseCode.")
                )
            }

            val totalBytes = connection.contentLengthLong
            var downloadedBytes = 0L
            var lastReportedProgress = -2

            if (totalBytes <= 0L) {
                onProgress(-1)
            } else {
                onProgress(0)
            }

            connection.inputStream.use { input ->
                FileOutputStream(destinationFile).use { output ->
                    val buffer = ByteArray(8 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloadedBytes += read
                        if (totalBytes > 0L) {
                            val percent = ((downloadedBytes * 100L) / totalBytes).toInt().coerceIn(0, 100)
                            if (percent != lastReportedProgress) {
                                lastReportedProgress = percent
                                onProgress(percent)
                            }
                        }
                    }
                    output.flush()
                }
            }

            if (!destinationFile.exists() || destinationFile.length() == 0L) {
                return@withContext Result.failure(
                    IllegalStateException("Downloaded APK file is empty.")
                )
            }

            onProgress(100)
            Result.success(destinationFile)
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            connection?.disconnect()
        }
    }

    fun installDownloadedApk(context: Context, apkFile: File): ApkInstallResult {
        if (!apkFile.exists() || apkFile.length() <= 0L) {
            return ApkInstallResult.Error("Update APK not found. Please download again.")
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !context.packageManager.canRequestPackageInstalls()
        ) {
            return try {
                val settingsIntent = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}"),
                ).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(settingsIntent)
                ApkInstallResult.NeedsInstallPermission
            } catch (_: Exception) {
                ApkInstallResult.Error("Enable 'Install unknown apps' for HyperShield in Android Settings.")
            }
        }

        return try {
            val apkUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile,
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(apkUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(installIntent)
            ApkInstallResult.Launched
        } catch (e: Exception) {
            ApkInstallResult.Error(e.message ?: "Unable to launch package installer.")
        }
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
            val rawDownloadUrl = json.optString("downloadUrl", DEFAULT_RELEASE_PAGE_URL)
                .takeIf { it.startsWith("https://") } ?: DEFAULT_RELEASE_PAGE_URL

            val directApkUrl = if (rawDownloadUrl.endsWith(".apk", ignoreCase = true)) {
                rawDownloadUrl
            } else {
                resolveDirectApkUrlFromGithubApi(latestVersion)
            }

            UpdateInfo(
                latestVersion = latestVersion,
                latestVersionCode = latestVersionCode,
                releaseNotes = releaseNotes,
                downloadUrl = directApkUrl,
                githubPageUrl = DEFAULT_RELEASE_PAGE_URL,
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
            val htmlUrl = json.optString("html_url", DEFAULT_RELEASE_PAGE_URL)
                .takeIf { it.startsWith("https://") } ?: DEFAULT_RELEASE_PAGE_URL

            val directApkUrl = extractApkAssetUrl(json) ?: buildDefaultDirectApkUrl(tagName)
            val isNewer = isVersionNewer(tagName, BuildConfig.VERSION_NAME)
            val derivedCode = if (isNewer) BuildConfig.VERSION_CODE + 1 else BuildConfig.VERSION_CODE

            UpdateInfo(
                latestVersion = tagName,
                latestVersionCode = derivedCode,
                releaseNotes = notes,
                downloadUrl = directApkUrl,
                githubPageUrl = htmlUrl,
                isUpdateAvailable = derivedCode > BuildConfig.VERSION_CODE,
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun resolveDirectApkUrlFromGithubApi(latestVersion: String): String {
        val raw = httpGet(GITHUB_RELEASES_API_URL)
        if (raw != null) {
            try {
                val json = JSONObject(raw)
                val assetUrl = extractApkAssetUrl(json)
                if (!assetUrl.isNullOrBlank()) {
                    return assetUrl
                }
            } catch (_: Exception) {
                // Fall back to canonical release download URL
            }
        }
        return buildDefaultDirectApkUrl(latestVersion)
    }

    private fun extractApkAssetUrl(releaseJson: JSONObject): String? {
        val assets = releaseJson.optJSONArray("assets") ?: return null
        for (i in 0 until assets.length()) {
            val asset = assets.optJSONObject(i) ?: continue
            val browserUrl = asset.optString("browser_download_url", "")
            if (browserUrl.startsWith("https://") && browserUrl.endsWith(".apk", ignoreCase = true)) {
                return browserUrl
            }
        }
        return null
    }

    private fun buildDefaultDirectApkUrl(version: String): String =
        "https://github.com/debnathrahul18182112-lab/HyperShield/releases/latest/download/HyperShield-v$version.apk"

    private fun openConnectionFollowingRedirects(initialUrl: String): HttpURLConnection? {
        var currentUrl = initialUrl
        var redirects = 0
        while (redirects < 6) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = true
                connectTimeout = 15_000
                readTimeout = 30_000
                setRequestProperty("User-Agent", "HyperShield-Android/${BuildConfig.VERSION_NAME}")
                setRequestProperty("Accept", "application/vnd.android.package-archive, application/octet-stream, */*")
            }
            val code = conn.responseCode
            if (code == HttpURLConnection.HTTP_MOVED_PERM ||
                code == HttpURLConnection.HTTP_MOVED_TEMP ||
                code == HttpURLConnection.HTTP_SEE_OTHER ||
                code == 307 ||
                code == 308
            ) {
                val nextLocation = conn.getHeaderField("Location")
                conn.disconnect()
                if (nextLocation.isNullOrBlank()) return null
                currentUrl = URL(URL(currentUrl), nextLocation).toString()
                redirects++
            } else {
                return conn
            }
        }
        return null
    }

    private fun httpGet(urlString: String): String? {
        var connection: HttpURLConnection? = null
        return try {
            val url = URL(urlString)
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = true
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
