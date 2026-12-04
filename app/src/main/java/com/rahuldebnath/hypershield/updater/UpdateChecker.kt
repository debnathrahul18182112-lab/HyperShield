package com.rahuldebnath.hypershield.updater

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.Signature
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.BuildConfig
import java.io.BufferedReader
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.security.MessageDigest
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
    val sha256: String? = null,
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

private sealed interface HttpFetchResult {
    data class Success(val body: String) : HttpFetchResult
    data object RateLimited : HttpFetchResult
    data object TimedOut : HttpFetchResult
    data class Failed(val message: String) : HttpFetchResult
}

object UpdateChecker {
    private const val REMOTE_JSON_URL =
        "https://raw.githubusercontent.com/debnathrahul18182112-lab/HyperShield/main/remote.json"
    private const val GITHUB_RELEASES_API_URL =
        "https://api.github.com/repos/debnathrahul18182112-lab/HyperShield/releases/latest"
    private const val DEFAULT_RELEASE_PAGE_URL =
        "https://github.com/debnathrahul18182112-lab/HyperShield/releases/latest"
    private const val UPDATE_APK_FILENAME = "HyperShield-update.apk"

    private const val CONNECT_TIMEOUT_MS = 15_000
    private const val READ_TIMEOUT_MS = 20_000
    private const val MIN_VALID_APK_BYTES = 500_000L

    suspend fun checkForUpdates(): UpdateCheckResult = withContext(Dispatchers.IO) {
        val remoteFetch = httpGet(REMOTE_JSON_URL)
        if (remoteFetch is HttpFetchResult.Success) {
            parseRemoteJson(remoteFetch.body)?.let { info ->
                return@withContext UpdateCheckResult.Success(info)
            }
        }

        val apiFetch = httpGet(GITHUB_RELEASES_API_URL)
        when (apiFetch) {
            is HttpFetchResult.Success -> {
                parseGithubReleaseJson(apiFetch.body)?.let { info ->
                    return@withContext UpdateCheckResult.Success(info)
                }
            }
            is HttpFetchResult.RateLimited -> {
                return@withContext UpdateCheckResult.Error(
                    "GitHub API rate limit reached — please try again later"
                )
            }
            is HttpFetchResult.TimedOut -> {
                return@withContext UpdateCheckResult.Error("Connection timed out")
            }
            is HttpFetchResult.Failed -> Unit
        }

        when (remoteFetch) {
            is HttpFetchResult.RateLimited ->
                UpdateCheckResult.Error("GitHub API rate limit reached — please try again later")
            is HttpFetchResult.TimedOut ->
                UpdateCheckResult.Error("Connection timed out")
            else ->
                UpdateCheckResult.Error("Unable to reach GitHub update server. Please check your internet connection.")
        }
    }

    suspend fun downloadApk(
        context: Context,
        apkUrl: String,
        expectedSha256: String? = null,
        onProgress: (Int) -> Unit,
    ): Result<File> = withContext(Dispatchers.IO) {
        if (!apkUrl.startsWith("https://", ignoreCase = true)) {
            return@withContext Result.failure(
                SecurityException("Refused insecure download URL. HTTPS is required.")
            )
        }

        val downloadsDir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
            ?: File(context.filesDir, "downloads")
        if (!downloadsDir.exists()) {
            downloadsDir.mkdirs()
        }
        val destinationFile = File(downloadsDir, UPDATE_APK_FILENAME)
        if (destinationFile.exists()) {
            destinationFile.delete()
        }

        var connection: HttpURLConnection? = null
        try {
            connection = openConnectionFollowingRedirects(apkUrl)
                ?: return@withContext Result.failure(
                    IllegalStateException("Unable to connect to download server.")
                )

            val responseCode = connection.responseCode
            when {
                responseCode == 403 || responseCode == 429 -> {
                    return@withContext Result.failure(
                        IllegalStateException("GitHub API rate limit reached — please try again later")
                    )
                }
                responseCode !in 200..299 -> {
                    return@withContext Result.failure(
                        IllegalStateException("Download failed with HTTP $responseCode.")
                    )
                }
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

            if (!destinationFile.exists() || destinationFile.length() < MIN_VALID_APK_BYTES) {
                destinationFile.delete()
                return@withContext Result.failure(
                    IllegalStateException("Corrupted download — APK file is incomplete or invalid.")
                )
            }

            val verificationError = verifyDownloadedApk(context, destinationFile, expectedSha256)
            if (verificationError != null) {
                destinationFile.delete()
                return@withContext Result.failure(SecurityException(verificationError))
            }

            onProgress(100)
            Result.success(destinationFile)
        } catch (_: SocketTimeoutException) {
            destinationFile.delete()
            Result.failure(IllegalStateException("Connection timed out"))
        } catch (e: Exception) {
            destinationFile.delete()
            Result.failure(e)
        } finally {
            connection?.disconnect()
        }
    }

    fun installDownloadedApk(
        context: Context,
        apkFile: File,
        expectedSha256: String? = null,
    ): ApkInstallResult {
        if (!apkFile.exists() || apkFile.length() < MIN_VALID_APK_BYTES) {
            apkFile.delete()
            return ApkInstallResult.Error("Corrupted download — please download the update again.")
        }

        val verificationError = verifyDownloadedApk(context, apkFile, expectedSha256)
        if (verificationError != null) {
            apkFile.delete()
            return ApkInstallResult.Error(verificationError)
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

    /**
     * Verifies optional SHA-256 digest and strictly validates that the downloaded APK's
     * signing certificate matches the currently installed app's signing certificate.
     * Returns null when valid, or an error message if verification fails.
     */
    private fun verifyDownloadedApk(
        context: Context,
        apkFile: File,
        expectedSha256: String?,
    ): String? {
        val normalizedExpected = expectedSha256?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
        if (normalizedExpected != null) {
            val actualSha256 = computeFileSha256(apkFile)
            if (actualSha256 == null || !actualSha256.equals(normalizedExpected, ignoreCase = true)) {
                return "SHA-256 checksum mismatch — download rejected for your security."
            }
        }

        val installedDigests = getInstalledAppSigningDigests(context)
        val archiveInfo = getArchivePackageInfoWithSignatures(context.packageManager, apkFile.absolutePath)
            ?: return "Corrupted download — unable to inspect APK signing certificate."

        if (archiveInfo.packageName != context.packageName) {
            return "Security check failed: downloaded APK package name does not match HyperShield."
        }

        val archiveDigests = extractSigningDigests(archiveInfo)
        if (installedDigests.isEmpty() || archiveDigests.isEmpty() || installedDigests != archiveDigests) {
            return "Security check failed: downloaded APK signing certificate does not match installed app."
        }

        return null
    }

    private fun computeFileSha256(file: File): String? {
        return try {
            val digest = MessageDigest.getInstance("SHA-256")
            FileInputStream(file).use { input ->
                val buffer = ByteArray(8 * 1024)
                while (true) {
                    val read = input.read(buffer)
                    if (read == -1) break
                    digest.update(buffer, 0, read)
                }
            }
            digest.digest().toHexString()
        } catch (_: Exception) {
            null
        }
    }

    private fun getInstalledAppSigningDigests(context: Context): Set<String> {
        return try {
            val pm = context.packageManager
            val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(
                    context.packageName,
                    PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES.toLong()),
                )
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES)
            }
            extractSigningDigests(pkgInfo)
        } catch (_: Exception) {
            emptySet()
        }
    }

    private fun getArchivePackageInfoWithSignatures(pm: PackageManager, archivePath: String): PackageInfo? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageArchiveInfo(
                    archivePath,
                    PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES.toLong()),
                )
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                @Suppress("DEPRECATION")
                pm.getPackageArchiveInfo(archivePath, PackageManager.GET_SIGNING_CERTIFICATES)
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageArchiveInfo(archivePath, PackageManager.GET_SIGNATURES)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun extractSigningDigests(packageInfo: PackageInfo): Set<String> {
        val signatures: Array<Signature> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val signingInfo = packageInfo.signingInfo
            if (signingInfo != null) {
                val apkSigners = signingInfo.apkContentsSigners
                if (!apkSigners.isNullOrEmpty()) {
                    apkSigners
                } else {
                    signingInfo.signingCertificateHistory ?: emptyArray()
                }
            } else {
                @Suppress("DEPRECATION")
                packageInfo.signatures ?: emptyArray()
            }
        } else {
            @Suppress("DEPRECATION")
            packageInfo.signatures ?: emptyArray()
        }

        return signatures.mapNotNull { sig ->
            try {
                MessageDigest.getInstance("SHA-256").digest(sig.toByteArray()).toHexString()
            } catch (_: Exception) {
                null
            }
        }.toSet()
    }

    private fun ByteArray.toHexString(): String = joinToString(separator = "") { byte ->
        "%02x".format(byte)
    }

    private fun parseRemoteJson(raw: String): UpdateInfo? {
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
            val sha256 = json.optString("sha256", "").trim().takeIf { it.isNotEmpty() }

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
                sha256 = sha256,
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun parseGithubReleaseJson(raw: String): UpdateInfo? {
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

            UpdateInfo(
                latestVersion = tagName,
                latestVersionCode = 0,
                releaseNotes = notes,
                downloadUrl = directApkUrl,
                githubPageUrl = htmlUrl,
                isUpdateAvailable = isNewer,
                sha256 = null,
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun resolveDirectApkUrlFromGithubApi(latestVersion: String): String {
        val apiResult = httpGet(GITHUB_RELEASES_API_URL)
        if (apiResult is HttpFetchResult.Success) {
            try {
                val json = JSONObject(apiResult.body)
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
            if (!currentUrl.startsWith("https://", ignoreCase = true)) return null
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = false
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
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

    private fun httpGet(urlString: String): HttpFetchResult {
        var connection: HttpURLConnection? = null
        return try {
            val url = URL(urlString)
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = true
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "HyperShield-Android/${BuildConfig.VERSION_NAME}")
            }
            val code = connection.responseCode
            when {
                code in 200..299 -> {
                    val body = BufferedReader(InputStreamReader(connection.inputStream)).use { reader ->
                        reader.readText()
                    }
                    HttpFetchResult.Success(body)
                }
                code == 403 || code == 429 -> HttpFetchResult.RateLimited
                else -> HttpFetchResult.Failed("HTTP $code")
            }
        } catch (_: SocketTimeoutException) {
            HttpFetchResult.TimedOut
        } catch (e: Exception) {
            HttpFetchResult.Failed(e.message ?: "Network error")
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
