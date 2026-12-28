package com.shahidul.bolo.updater

import android.content.Context
import com.shahidul.bolo.BuildConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

enum class UpdatePhase {
    IDLE,
    CHECKING,
    UP_TO_DATE,
    AVAILABLE,
    DOWNLOADING,
    READY_TO_INSTALL,
    NEEDS_UNKNOWN_SOURCES,
    ERROR,
}

data class UpdateUiState(
    val phase: UpdatePhase = UpdatePhase.IDLE,
    val currentVersionName: String = BuildConfig.VERSION_NAME,
    val currentVersionCode: Int = BuildConfig.VERSION_CODE,
    val isDebugBuild: Boolean = BuildConfig.DEBUG,
    val lastCheckedAtMs: Long = 0L,
    val availableRelease: GitHubReleaseInfo? = null,
    val downloadProgressPct: Int = 0,
    val verifiedApkFile: File? = null,
    val statusMessage: String? = null,
)

class BoloUpdateController(context: Context) {
    private val appContext = context.applicationContext
    private val updater = GitHubReleaseUpdater(appContext)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _state = MutableStateFlow(
        UpdateUiState(lastCheckedAtMs = updater.lastCheckedAtMs())
    )
    val state: StateFlow<UpdateUiState> = _state.asStateFlow()

    fun checkNow() {
        val cur = _state.value
        if (cur.phase == UpdatePhase.CHECKING || cur.phase == UpdatePhase.DOWNLOADING) return

        _state.value = cur.copy(
            phase = UpdatePhase.CHECKING,
            statusMessage = "Checking GitHub Releases...",
        )
        scope.launch {
            when (val res = updater.checkForUpdate(forceBypassEtag = false)) {
                is UpdateCheckResult.UpdateAvailable -> {
                    _state.value = _state.value.copy(
                        phase = UpdatePhase.AVAILABLE,
                        lastCheckedAtMs = updater.lastCheckedAtMs(),
                        availableRelease = res.release,
                        verifiedApkFile = null,
                        statusMessage = "Version ${res.release.tagName} is available (SHA-256 + signing verified before install).",
                    )
                }
                is UpdateCheckResult.UpToDate -> {
                    _state.value = _state.value.copy(
                        phase = UpdatePhase.UP_TO_DATE,
                        lastCheckedAtMs = updater.lastCheckedAtMs(),
                        availableRelease = null,
                        statusMessage = "You're up to date (v${BuildConfig.VERSION_NAME}).",
                    )
                }
                is UpdateCheckResult.NoReleasesYet -> {
                    _state.value = _state.value.copy(
                        phase = UpdatePhase.UP_TO_DATE,
                        lastCheckedAtMs = updater.lastCheckedAtMs(),
                        availableRelease = null,
                        statusMessage = "No public GitHub Release published yet. Running local v${BuildConfig.VERSION_NAME}.",
                    )
                }
                is UpdateCheckResult.Error -> {
                    _state.value = _state.value.copy(
                        phase = UpdatePhase.ERROR,
                        lastCheckedAtMs = updater.lastCheckedAtMs(),
                        statusMessage = res.message,
                    )
                }
            }
        }
    }

    fun downloadAndVerify() {
        val release = _state.value.availableRelease ?: return
        if (_state.value.phase == UpdatePhase.DOWNLOADING) return

        _state.value = _state.value.copy(
            phase = UpdatePhase.DOWNLOADING,
            downloadProgressPct = 0,
            statusMessage = "Downloading ${release.apkAssetName} and verifying SHA-256 + certificate...",
        )
        scope.launch {
            val result = updater.downloadAndVerify(release) { pct ->
                _state.value = _state.value.copy(downloadProgressPct = pct)
            }
            result.fold(
                onSuccess = { verifiedFile ->
                    val canInstall = updater.canRequestPackageInstalls()
                    _state.value = _state.value.copy(
                        phase = if (canInstall) UpdatePhase.READY_TO_INSTALL else UpdatePhase.NEEDS_UNKNOWN_SOURCES,
                        verifiedApkFile = verifiedFile,
                        downloadProgressPct = 100,
                        statusMessage = if (canInstall) {
                            "Verified SHA-256 & signing certificate. Ready to install ${release.tagName}."
                        } else {
                            "Verified APK ready. Allow Install unknown apps for Bolo, then tap Install."
                        },
                    )
                },
                onFailure = { err ->
                    _state.value = _state.value.copy(
                        phase = UpdatePhase.ERROR,
                        verifiedApkFile = null,
                        statusMessage = err.message ?: "Update verification failed.",
                    )
                },
            )
        }
    }

    fun installOrRequestPermission() {
        val file = _state.value.verifiedApkFile ?: return
        if (!updater.canRequestPackageInstalls()) {
            updater.openInstallUnknownAppsSettings()
            _state.value = _state.value.copy(
                phase = UpdatePhase.NEEDS_UNKNOWN_SOURCES,
                statusMessage = "Enable 'Allow from this source' for Bolo, then return and tap Install.",
            )
            return
        }
        val launched = updater.launchSystemInstaller(file)
        if (!launched) {
            _state.value = _state.value.copy(
                phase = UpdatePhase.ERROR,
                statusMessage = "Could not open Android Package Installer.",
            )
        }
    }

    fun refreshInstallPermission() {
        val cur = _state.value
        if (cur.phase == UpdatePhase.NEEDS_UNKNOWN_SOURCES &&
            cur.verifiedApkFile?.exists() == true &&
            updater.canRequestPackageInstalls()
        ) {
            _state.value = cur.copy(
                phase = UpdatePhase.READY_TO_INSTALL,
                statusMessage = "Install permission granted. Tap Install to finish updating.",
            )
        }
    }
}
