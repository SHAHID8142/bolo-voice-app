package com.shahidul.bolo

import com.shahidul.bolo.updater.ApkGateSnapshot
import com.shahidul.bolo.updater.ApkIntegrityVerifier
import com.shahidul.bolo.updater.ApkVerificationResult
import com.shahidul.bolo.updater.UpdateContractParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class UpdaterSecurityTest {

    @Test
    fun parseVersionCodeAndReleaseMetadataSucceedsForValidRelease() {
        assertEquals(100L, UpdateContractParser.parseVersionCode("v0.1.0"))
        assertEquals(101L, UpdateContractParser.parseVersionCode("v0.1.1"))
        assertEquals(200L, UpdateContractParser.parseVersionCode("v0.2.0"))
        assertEquals(10_000L, UpdateContractParser.parseVersionCode("v1.0.0"))
        assertNull(UpdateContractParser.parseVersionCode("v1.100.0"))
        assertNull(UpdateContractParser.parseVersionCode("latest"))

        val json = """
            {
              "tag_name": "v0.2.0",
              "draft": false,
              "prerelease": false,
              "body": "**Full Changelog**: https://github.com/SHAHID8142/bolo-voice-app/commits/v0.2.0",
              "published_at": "2026-12-28T10:00:00Z",
              "assets": [
                {
                  "name": "bolo-v0.2.0.apk",
                  "browser_download_url": "https://github.com/SHAHID8142/bolo-voice-app/releases/download/v0.2.0/bolo-v0.2.0.apk",
                  "size": 14500000
                },
                {
                  "name": "SHA256SUMS.txt",
                  "browser_download_url": "https://github.com/SHAHID8142/bolo-voice-app/releases/download/v0.2.0/SHA256SUMS.txt",
                  "size": 92
                }
              ]
            }
        """.trimIndent()

        val parsed = UpdateContractParser.parseLatestReleaseJson(json).getOrThrow()
        assertEquals("v0.2.0", parsed.tagName)
        assertEquals(200L, parsed.versionCode)
        assertEquals("bolo-v0.2.0.apk", parsed.apkAssetName)
        assertEquals(
            "Full Changelog: https://github.com/SHAHID8142/bolo-voice-app/commits/v0.2.0",
            parsed.releaseNotes,
        )
    }

    @Test
    fun redTeamRejectsUntrustedDownloadHostsAndHttpUrls() {
        assertTrue(UpdateContractParser.isTrustedHttpsUrl("https://github.com/SHAHID8142/bolo-voice-app/releases/download/v0.2.0/bolo-v0.2.0.apk"))
        assertTrue(UpdateContractParser.isTrustedHttpsUrl("https://objects.githubusercontent.com/github-production-release-asset/123"))
        assertFalse(UpdateContractParser.isTrustedHttpsUrl("http://github.com/SHAHID8142/bolo-voice-app/releases/download/v0.2.0/bolo-v0.2.0.apk"))
        assertFalse(UpdateContractParser.isTrustedHttpsUrl("https://evil.example.com/bolo-v0.2.0.apk"))

        val spoofedJson = """
            {
              "tag_name": "v0.2.0",
              "draft": false,
              "prerelease": false,
              "assets": [
                {
                  "name": "bolo-v0.2.0.apk",
                  "browser_download_url": "https://evil.example.com/bolo-v0.2.0.apk",
                  "size": 1024
                },
                {
                  "name": "SHA256SUMS.txt",
                  "browser_download_url": "https://github.com/SHAHID8142/bolo-voice-app/releases/download/v0.2.0/SHA256SUMS.txt",
                  "size": 80
                }
              ]
            }
        """.trimIndent()

        assertTrue(UpdateContractParser.parseLatestReleaseJson(spoofedJson).isFailure)
    }

    @Test
    fun redTeamRejectsMissingChecksumsOrDraftReleases() {
        val missingSums = """
            {
              "tag_name": "v0.2.0",
              "draft": false,
              "prerelease": false,
              "assets": [
                {
                  "name": "bolo-v0.2.0.apk",
                  "browser_download_url": "https://github.com/SHAHID8142/bolo-voice-app/releases/download/v0.2.0/bolo-v0.2.0.apk",
                  "size": 1024
                }
              ]
            }
        """.trimIndent()
        assertTrue(UpdateContractParser.parseLatestReleaseJson(missingSums).isFailure)

        val draftJson = missingSums.replace("\"draft\": false", "\"draft\": true")
        assertTrue(UpdateContractParser.parseLatestReleaseJson(draftJson).isFailure)
    }

    @Test
    fun parseExpectedSha256AndStreamingHashMatchKnownVector() {
        val tmpDir = Files.createTempDirectory("bolo-updater-test").toFile()
        try {
            val file = File(tmpDir, "bolo-v0.2.0.apk")
            file.writeText("abc")
            // Standard NIST SHA-256("abc")
            val expected = "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"
            val computed = ApkIntegrityVerifier.computeFileSha256Hex(file)
            assertEquals(expected, computed)

            val sums = "$expected  bolo-v0.2.0.apk\n"
            val parsedHash = UpdateContractParser.parseExpectedSha256(sums, "bolo-v0.2.0.apk")
            assertNotNull(parsedHash)
            assertTrue(UpdateContractParser.isDigestMatch(computed, parsedHash!!))
            assertFalse(UpdateContractParser.isDigestMatch(computed, "0".repeat(64)))
        } finally {
            tmpDir.deleteRecursively()
        }
    }

    @Test
    fun redTeamThreeGateVerifierBlocksTamperDowngradePackageAndCertMismatch() {
        val goodHash = "a".repeat(64)
        val badHash = "b".repeat(64)
        val goodCert = setOf("c".repeat(64))
        val attackerCert = setOf("d".repeat(64))

        val basePass = ApkGateSnapshot(
            installedPackageName = "com.shahidul.bolo",
            installedVersionCode = 100L,
            installedSignerDigests = goodCert,
            archivePackageName = "com.shahidul.bolo",
            archiveVersionCode = 200L,
            archiveSignerDigests = goodCert,
            computedSha256Hex = goodHash,
            expectedSha256Hex = goodHash,
        )

        // All 3 gates pass
        val pass = ApkIntegrityVerifier.evaluateGates(basePass)
        assertTrue(pass is ApkVerificationResult.Passed)

        // Gate 1: Tampered SHA-256 rejected
        val tamper = ApkIntegrityVerifier.evaluateGates(basePass.copy(computedSha256Hex = badHash))
        assertTrue(tamper is ApkVerificationResult.Rejected)

        // Gate 2a: Downgrade / same versionCode rejected
        val downgrade = ApkIntegrityVerifier.evaluateGates(basePass.copy(archiveVersionCode = 100L))
        assertTrue(downgrade is ApkVerificationResult.Rejected)
        val older = ApkIntegrityVerifier.evaluateGates(basePass.copy(archiveVersionCode = 99L))
        assertTrue(older is ApkVerificationResult.Rejected)

        // Gate 2b: Debug vs Release package mismatch rejected cleanly with actionable guidance
        val pkgMismatch = ApkIntegrityVerifier.evaluateGates(
            basePass.copy(installedPackageName = "com.shahidul.bolo.debug")
        )
        assertTrue(pkgMismatch is ApkVerificationResult.Rejected)
        assertTrue((pkgMismatch as ApkVerificationResult.Rejected).reason.contains("Release APK"))

        // Gate 3: Attacker signing certificate rejected
        val certMismatch = ApkIntegrityVerifier.evaluateGates(
            basePass.copy(archiveSignerDigests = attackerCert)
        )
        assertTrue(certMismatch is ApkVerificationResult.Rejected)

        // Gate 3b: Empty/unreadable cert rejected (fail closed)
        val emptyCert = ApkIntegrityVerifier.evaluateGates(
            basePass.copy(archiveSignerDigests = emptySet())
        )
        assertTrue(emptyCert is ApkVerificationResult.Rejected)
    }
}
