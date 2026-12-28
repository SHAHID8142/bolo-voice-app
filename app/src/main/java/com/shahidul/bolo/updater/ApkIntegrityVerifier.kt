package com.shahidul.bolo.updater

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import java.io.File
import java.io.FileInputStream
import java.security.MessageDigest

sealed interface ApkVerificationResult {
    data class Passed(val archiveVersionCode: Long, val sha256Hex: String) : ApkVerificationResult
    data class Rejected(val reason: String) : ApkVerificationResult
}

data class ApkGateSnapshot(
    val installedPackageName: String,
    val installedVersionCode: Long,
    val installedSignerDigests: Set<String>,
    val archivePackageName: String?,
    val archiveVersionCode: Long?,
    val archiveSignerDigests: Set<String>,
    val computedSha256Hex: String,
    val expectedSha256Hex: String,
)

/**
 * Enforces all 3 mandatory Contract §5.3 security gates before opening Android's Package Installer.
 * Any failure wipes the downloaded APK immediately so unverified bytes never stay on disk.
 */
object ApkIntegrityVerifier {

    fun verifyDownloadedApk(
        context: Context,
        apkFile: File,
        expectedSha256Hex: String,
        installedVersionCode: Long,
    ): ApkVerificationResult {
        if (!apkFile.exists() || apkFile.length() <= 0L) {
            return ApkVerificationResult.Rejected("Downloaded update file is missing or empty.")
        }

        val computedHash = runCatching { computeFileSha256Hex(apkFile) }.getOrElse {
            apkFile.delete()
            return ApkVerificationResult.Rejected("Could not hash downloaded APK.")
        }

        val pm = context.packageManager
        val installedInfo = getInstalledPackageInfo(pm, context.packageName)
        val archiveInfo = getArchivePackageInfo(pm, apkFile.absolutePath)

        val snapshot = ApkGateSnapshot(
            installedPackageName = context.packageName,
            installedVersionCode = installedVersionCode,
            installedSignerDigests = extractSignerDigests(installedInfo),
            archivePackageName = archiveInfo?.packageName,
            archiveVersionCode = archiveInfo?.longVersionCode,
            archiveSignerDigests = extractSignerDigests(archiveInfo),
            computedSha256Hex = computedHash,
            expectedSha256Hex = expectedSha256Hex,
        )

        val verdict = evaluateGates(snapshot)
        if (verdict is ApkVerificationResult.Rejected) {
            apkFile.delete()
        }
        return verdict
    }

    /**
     * Pure deterministic gate evaluator (unit-tested directly in UpdaterSecurityTest).
     */
    internal fun evaluateGates(s: ApkGateSnapshot): ApkVerificationResult {
        // Gate 1: SHA-256 integrity against release SHA256SUMS.txt
        if (!UpdateContractParser.isDigestMatch(s.computedSha256Hex, s.expectedSha256Hex)) {
            return ApkVerificationResult.Rejected(
                "Security check failed: APK SHA-256 checksum does not match SHA256SUMS.txt. File deleted."
            )
        }

        // Gate 2: Valid Android package, exact package ID match, and strict anti-downgrade versionCode
        if (s.archivePackageName.isNullOrBlank() || s.archiveVersionCode == null) {
            return ApkVerificationResult.Rejected(
                "Security check failed: downloaded file is not a valid Android APK. File deleted."
            )
        }
        if (s.archivePackageName != s.installedPackageName) {
            val debugHint = if (s.installedPackageName.endsWith(".debug")) {
                " Install the signed Release APK once from GitHub Releases to enable 1-tap verified updates."
            } else {
                ""
            }
            return ApkVerificationResult.Rejected(
                "Package ID mismatch (${s.archivePackageName} vs ${s.installedPackageName}).$debugHint"
            )
        }
        if (s.archiveVersionCode <= s.installedVersionCode) {
            return ApkVerificationResult.Rejected(
                "Blocked downgrade: downloaded build ${s.archiveVersionCode} is not newer than installed build ${s.installedVersionCode}."
            )
        }

        // Gate 3: Signing certificate SHA-256 must match installed app signature
        if (s.installedSignerDigests.isEmpty() || s.archiveSignerDigests.isEmpty()) {
            return ApkVerificationResult.Rejected(
                "Security check failed: could not verify APK signing certificate. File deleted."
            )
        }
        if (s.installedSignerDigests != s.archiveSignerDigests) {
            return ApkVerificationResult.Rejected(
                "Security check failed: signing certificate does not match this installed app. File deleted."
            )
        }

        return ApkVerificationResult.Passed(
            archiveVersionCode = s.archiveVersionCode,
            sha256Hex = s.computedSha256Hex,
        )
    }

    fun computeFileSha256Hex(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val buf = ByteArray(16_384)
        FileInputStream(file).use { input ->
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                digest.update(buf, 0, read)
            }
        }
        return digest.digest().toHexString()
    }

    private fun getInstalledPackageInfo(pm: PackageManager, packageName: String): PackageInfo? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageInfo(
                packageName,
                PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES.toLong()),
            )
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageInfo(packageName, PackageManager.GET_SIGNING_CERTIFICATES)
        }
    }.getOrNull()

    private fun getArchivePackageInfo(pm: PackageManager, apkPath: String): PackageInfo? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageArchiveInfo(
                apkPath,
                PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES.toLong()),
            )
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageArchiveInfo(apkPath, PackageManager.GET_SIGNING_CERTIFICATES)
        }
    }.getOrNull()

    private fun extractSignerDigests(info: PackageInfo?): Set<String> {
        val signingInfo = info?.signingInfo ?: return emptySet()
        val sigs = if (signingInfo.hasMultipleSigners()) {
            signingInfo.apkContentsSigners
        } else {
            signingInfo.signingCertificateHistory
        } ?: return emptySet()
        return sigs.map { sig ->
            MessageDigest.getInstance("SHA-256").digest(sig.toByteArray()).toHexString()
        }.toSet()
    }

    private fun ByteArray.toHexString(): String = joinToString("") { "%02x".format(it) }
}
