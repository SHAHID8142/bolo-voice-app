package com.shahidul.bolo.updater

import org.json.JSONObject
import java.net.URI
import java.security.MessageDigest
import java.util.Locale

data class GitHubReleaseInfo(
    val tagName: String,
    val versionName: String,
    val versionCode: Long,
    val releaseNotes: String,
    val publishedAt: String,
    val apkAssetName: String,
    val apkDownloadUrl: String,
    val apkSizeBytes: Long,
    val checksumsDownloadUrl: String,
)

/**
 * Pure-Kotlin GitHub Releases contract parser implementing Contract §5.3:
 * - Parses strictly vMAJOR.MINOR.PATCH -> deterministic monotonic versionCode
 * - Requires both bolo-v*.apk and SHA256SUMS.txt assets on trusted GitHub HTTPS hosts
 * - Rejects drafts, prereleases, non-HTTPS URLs, foreign hosts, and malformed hashes
 */
object UpdateContractParser {
    private val semverRegex = Regex("^v?(\\d+)\\.(\\d+)\\.(\\d+)$")
    private val sha256HexRegex = Regex("^[0-9a-fA-F]{64}$")
    private val apkNameRegex = Regex("^bolo-v\\d+\\.\\d+\\.\\d+\\.apk$")

    private val allowedHosts = setOf(
        "api.github.com",
        "github.com",
        "objects.githubusercontent.com",
        "release-assets.githubusercontent.com",
        "github-releases.githubusercontent.com",
    )

    fun parseVersionCode(tagName: String): Long? {
        val m = semverRegex.matchEntire(tagName.trim()) ?: return null
        val major = m.groupValues[1].toLongOrNull() ?: return null
        val minor = m.groupValues[2].toLongOrNull() ?: return null
        val patch = m.groupValues[3].toLongOrNull() ?: return null
        if (minor >= 100L || patch >= 100L) return null
        return major * 10_000L + minor * 100L + patch
    }

    fun isTrustedHttpsUrl(url: String): Boolean {
        val uri = runCatching { URI(url.trim()) }.getOrNull() ?: return false
        if (!uri.scheme.equals("https", ignoreCase = true)) return false
        val host = uri.host?.lowercase(Locale.US) ?: return false
        return host in allowedHosts
    }

    fun parseLatestReleaseJson(jsonBody: String): Result<GitHubReleaseInfo> {
        val root = runCatching { JSONObject(jsonBody) }.getOrElse {
            return Result.failure(IllegalArgumentException("Malformed release metadata."))
        }
        if (root.optBoolean("draft", false) || root.optBoolean("prerelease", false)) {
            return Result.failure(IllegalStateException("Latest release is draft or prerelease."))
        }

        val tagName = root.optString("tag_name", "").trim()
        val versionCode = parseVersionCode(tagName)
            ?: return Result.failure(IllegalArgumentException("Invalid release version tag: $tagName"))
        val versionName = tagName.removePrefix("v")

        val assets = root.optJSONArray("assets")
            ?: return Result.failure(IllegalStateException("Release has no downloadable assets."))

        var apkName: String? = null
        var apkUrl: String? = null
        var apkSize = 0L
        var sumsUrl: String? = null

        for (i in 0 until assets.length()) {
            val item = assets.optJSONObject(i) ?: continue
            val name = item.optString("name", "").trim()
            val url = item.optString("browser_download_url", "").trim()
            val size = item.optLong("size", 0L)
            when {
                apkNameRegex.matches(name) && apkName == null -> {
                    if (!isTrustedHttpsUrl(url)) {
                        return Result.failure(SecurityException("Blocked untrusted APK download host."))
                    }
                    apkName = name
                    apkUrl = url
                    apkSize = size
                }
                name == "SHA256SUMS.txt" -> {
                    if (!isTrustedHttpsUrl(url)) {
                        return Result.failure(SecurityException("Blocked untrusted checksum download host."))
                    }
                    sumsUrl = url
                }
            }
        }

        if (apkName == null || apkUrl == null) {
            return Result.failure(IllegalStateException("Release is missing a signed bolo-v*.apk asset."))
        }
        if (sumsUrl == null) {
            return Result.failure(SecurityException("Release is missing mandatory SHA256SUMS.txt."))
        }

        val notes = sanitizeReleaseNotes(root.optString("body", ""), tagName)
        val publishedAt = root.optString("published_at", "").trim()

        return Result.success(
            GitHubReleaseInfo(
                tagName = tagName,
                versionName = versionName,
                versionCode = versionCode,
                releaseNotes = notes,
                publishedAt = publishedAt,
                apkAssetName = apkName,
                apkDownloadUrl = apkUrl,
                apkSizeBytes = apkSize,
                checksumsDownloadUrl = sumsUrl,
            )
        )
    }

    /**
     * Extracts the expected 64-char hex SHA-256 digest for [targetFileName] from SHA256SUMS.txt.
     * Supports standard `sha256sum` format: `<hex>  <filename>` or `<hex> *<filename>`.
     */
    fun parseExpectedSha256(sumsContent: String, targetFileName: String): String? {
        for (rawLine in sumsContent.lineSequence()) {
            val line = rawLine.trim()
            if (line.isEmpty() || line.startsWith("#")) continue
            val parts = line.split(Regex("\\s+"), limit = 2)
            if (parts.size != 2) continue
            val hash = parts[0].trim()
            val fileToken = parts[1].trim().removePrefix("*").substringAfterLast('/')
            if (fileToken == targetFileName && sha256HexRegex.matches(hash)) {
                return hash.lowercase(Locale.US)
            }
        }
        return null
    }

    fun isDigestMatch(computedHex: String, expectedHex: String): Boolean {
        if (!sha256HexRegex.matches(computedHex) || !sha256HexRegex.matches(expectedHex)) {
            return false
        }
        return MessageDigest.isEqual(
            computedHex.lowercase(Locale.US).toByteArray(Charsets.US_ASCII),
            expectedHex.lowercase(Locale.US).toByteArray(Charsets.US_ASCII),
        )
    }

    private fun sanitizeReleaseNotes(rawBody: String, tagName: String): String {
        val cleaned = rawBody
            .replace("**", "")
            .replace("`", "")
            .lineSequence()
            .map { it.trimStart().replace(Regex("^#{1,4}\\s*"), "") }
            .filter { it.isNotEmpty() }
            .joinToString("\n")
            .trim()
        return cleaned.ifBlank { "Signed Bolo update $tagName." }
    }
}
