package com.shahidul.bolo.updater

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import com.shahidul.bolo.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

sealed interface UpdateCheckResult {
    data class UpdateAvailable(val release: GitHubReleaseInfo) : UpdateCheckResult
    data class UpToDate(val currentVersionName: String, val latestTag: String?) : UpdateCheckResult
    data class NoReleasesYet(val currentVersionName: String) : UpdateCheckResult
    data class Error(val message: String) : UpdateCheckResult
}

/**
 * Performs conditional ETag checks against GitHub Releases, streams APK downloads to cacheDir/updates/,
 * runs ApkIntegrityVerifier (all 3 Contract §5.3 gates), and opens Android's system package installer.
 */
class GitHubReleaseUpdater(private val context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val updatesDir: File = File(context.cacheDir, "updates")

    fun lastCheckedAtMs(): Long = prefs.getLong(KEY_LAST_CHECKED_MS, 0L)

    suspend fun checkForUpdate(forceBypassEtag: Boolean = false): UpdateCheckResult = withContext(Dispatchers.IO) {
        val endpoint = "https://api.github.com/repos/${BuildConfig.GITHUB_REPO}/releases/latest"
        val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15_000
            readTimeout = 20_000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "Bolo-Android/${BuildConfig.VERSION_NAME}")
            val cachedEtag = prefs.getString(KEY_ETAG, null)
            if (!forceBypassEtag && !cachedEtag.isNullOrBlank()) {
                setRequestProperty("If-None-Match", cachedEtag)
            }
        }

        try {
            val code = conn.responseCode
            val now = System.currentTimeMillis()
            when (code) {
                HttpURLConnection.HTTP_NOT_MODIFIED -> {
                    prefs.edit().putLong(KEY_LAST_CHECKED_MS, now).apply()
                    val cachedJson = prefs.getString(KEY_CACHED_JSON, null)
                    if (!cachedJson.isNullOrBlank()) {
                        return@withContext evaluateReleaseJson(cachedJson)
                    }
                    return@withContext UpdateCheckResult.UpToDate(BuildConfig.VERSION_NAME, null)
                }

                HttpURLConnection.HTTP_NOT_FOUND -> {
                    prefs.edit().putLong(KEY_LAST_CHECKED_MS, now).apply()
                    return@withContext UpdateCheckResult.NoReleasesYet(BuildConfig.VERSION_NAME)
                }

                403, 429 -> {
                    return@withContext UpdateCheckResult.Error(
                        "GitHub rate limit reached. Try again in a few minutes."
                    )
                }

                in 200..299 -> {
                    val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                    val etag = conn.getHeaderField("ETag")
                    prefs.edit()
                        .putLong(KEY_LAST_CHECKED_MS, now)
                        .putString(KEY_CACHED_JSON, body)
                        .apply { if (!etag.isNullOrBlank()) putString(KEY_ETAG, etag) }
                        .apply()
                    return@withContext evaluateReleaseJson(body)
                }

                else -> {
                    return@withContext UpdateCheckResult.Error(
                        "Update server returned HTTP $code."
                    )
                }
            }
        } catch (io: IOException) {
            return@withContext UpdateCheckResult.Error(
                "Could not reach GitHub Releases. Check your internet connection."
            )
        } finally {
            conn.disconnect()
        }
    }

    private fun evaluateReleaseJson(jsonBody: String): UpdateCheckResult {
        val parsed = UpdateContractParser.parseLatestReleaseJson(jsonBody)
        return parsed.fold(
            onSuccess = { release ->
                if (release.versionCode > BuildConfig.VERSION_CODE.toLong()) {
                    UpdateCheckResult.UpdateAvailable(release)
                } else {
                    UpdateCheckResult.UpToDate(BuildConfig.VERSION_NAME, release.tagName)
                }
            },
            onFailure = { err ->
                UpdateCheckResult.Error(err.message ?: "Invalid release metadata.")
            },
        )
    }

    suspend fun downloadAndVerify(
        release: GitHubReleaseInfo,
        onProgress: (percent: Int) -> Unit,
    ): Result<File> = withContext(Dispatchers.IO) {
        if (!UpdateContractParser.isTrustedHttpsUrl(release.checksumsDownloadUrl) ||
            !UpdateContractParser.isTrustedHttpsUrl(release.apkDownloadUrl)
        ) {
            return@withContext Result.failure(SecurityException("Blocked untrusted download URL."))
        }

        // Step 1: Fetch SHA256SUMS.txt (strict 64 KB cap)
        val sumsText = runCatching { downloadSmallText(release.checksumsDownloadUrl, MAX_SUMS_BYTES) }
            .getOrElse { return@withContext Result.failure(IOException("Could not download SHA256SUMS.txt.")) }

        val expectedHash = UpdateContractParser.parseExpectedSha256(sumsText, release.apkAssetName)
            ?: return@withContext Result.failure(
                SecurityException("SHA256SUMS.txt does not contain a valid SHA-256 for ${release.apkAssetName}.")
            )

        // Step 2: Stream APK to cacheDir/updates/ (clean stale APKs first)
        if (!updatesDir.exists()) updatesDir.mkdirs()
        updatesDir.listFiles()?.forEach { it.delete() }

        val partFile = File(updatesDir, "${release.apkAssetName}.part")
        val finalFile = File(updatesDir, release.apkAssetName)

        try {
            streamToFile(release.apkDownloadUrl, partFile, release.apkSizeBytes, onProgress)
            if (finalFile.exists()) finalFile.delete()
            if (!partFile.renameTo(finalFile)) {
                partFile.delete()
                return@withContext Result.failure(IOException("Could not finalize downloaded APK."))
            }
        } catch (t: Throwable) {
            partFile.delete()
            finalFile.delete()
            return@withContext Result.failure(IOException("APK download failed: ${t.message ?: "network error"}"))
        }

        // Step 3: Mandatory 3-gate verification (SHA-256 + anti-downgrade + signing cert)
        val verdict = ApkIntegrityVerifier.verifyDownloadedApk(
            context = context,
            apkFile = finalFile,
            expectedSha256Hex = expectedHash,
            installedVersionCode = BuildConfig.VERSION_CODE.toLong(),
        )
        when (verdict) {
            is ApkVerificationResult.Passed -> Result.success(finalFile)
            is ApkVerificationResult.Rejected -> Result.failure(SecurityException(verdict.reason))
        }
    }

    fun canRequestPackageInstalls(): Boolean = context.packageManager.canRequestPackageInstalls()

    fun openInstallUnknownAppsSettings(): Boolean {
        val intent = Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}"),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching { context.startActivity(intent); true }.getOrDefault(false)
    }

    fun launchSystemInstaller(apkFile: File): Boolean {
        if (!apkFile.exists()) return false
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile,
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { context.startActivity(intent); true }.getOrDefault(false)
    }

    private fun openTrustedConnection(urlStr: String): HttpURLConnection {
        var currentUrl = urlStr
        repeat(MAX_REDIRECTS) {
            if (!UpdateContractParser.isTrustedHttpsUrl(currentUrl)) {
                throw SecurityException("Blocked redirect to untrusted host.")
            }
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = 15_000
                readTimeout = 30_000
                setRequestProperty("User-Agent", "Bolo-Android/${BuildConfig.VERSION_NAME}")
            }
            val code = conn.responseCode
            if (code in listOf(301, 302, 303, 307, 308)) {
                val loc = conn.getHeaderField("Location") ?: throw IOException("Missing redirect location.")
                val resolved = URL(URL(currentUrl), loc).toString()
                conn.disconnect()
                currentUrl = resolved
            } else {
                return conn
            }
        }
        throw IOException("Too many redirects while downloading update.")
    }

    private fun downloadSmallText(urlStr: String, maxBytes: Int): String {
        val conn = openTrustedConnection(urlStr)
        try {
            if (conn.responseCode !in 200..299) throw IOException("HTTP ${conn.responseCode}")
            val bytes = conn.inputStream.use { input ->
                val out = ByteArray(maxBytes + 1)
                var total = 0
                while (total < out.size) {
                    val n = input.read(out, total, out.size - total)
                    if (n <= 0) break
                    total += n
                }
                if (total > maxBytes) throw IOException("Checksum file exceeded safe size limit.")
                out.copyOf(total)
            }
            return String(bytes, Charsets.UTF_8)
        } finally {
            conn.disconnect()
        }
    }

    private fun streamToFile(
        urlStr: String,
        dest: File,
        expectedBytes: Long,
        onProgress: (Int) -> Unit,
    ) {
        val conn = openTrustedConnection(urlStr)
        try {
            if (conn.responseCode !in 200..299) throw IOException("HTTP ${conn.responseCode}")
            val totalLen = conn.contentLengthLong.takeIf { it > 0L } ?: expectedBytes
            if (totalLen > MAX_APK_BYTES) throw IOException("APK exceeds safe size limit.")
            val buf = ByteArray(16_384)
            var downloaded = 0L
            var lastPct = -1
            conn.inputStream.use { input ->
                FileOutputStream(dest).use { output ->
                    while (true) {
                        val read = input.read(buf)
                        if (read <= 0) break
                        downloaded += read
                        if (downloaded > MAX_APK_BYTES) throw IOException("APK stream exceeded safe size limit.")
                        output.write(buf, 0, read)
                        if (totalLen > 0L) {
                            val pct = ((downloaded * 100L) / totalLen).toInt().coerceIn(0, 100)
                            if (pct != lastPct) {
                                lastPct = pct
                                onProgress(pct)
                            }
                        }
                    }
                    output.fd.sync()
                }
            }
            onProgress(100)
        } finally {
            conn.disconnect()
        }
    }

    companion object {
        private const val PREFS_NAME = "bolo_updater_prefs"
        private const val KEY_ETAG = "last_update_etag"
        private const val KEY_LAST_CHECKED_MS = "last_checked_ms"
        private const val KEY_CACHED_JSON = "cached_release_json"
        private const val MAX_REDIRECTS = 5
        private const val MAX_SUMS_BYTES = 64 * 1024
        private const val MAX_APK_BYTES = 120L * 1024L * 1024L
    }
}
