package com.shahidul.bolo.overlay

import android.Manifest
import android.app.ForegroundServiceStartNotAllowedException
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.IBinder
import android.os.VibrationEffect
import android.os.VibratorManager
import android.widget.Toast
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.shahidul.bolo.ai.DeliveryMessageFormatter
import com.shahidul.bolo.audio.BluetoothAudioRouter
import com.shahidul.bolo.audio.PcmAudioRecorder
import com.shahidul.bolo.session.BoloSessionHolder
import com.shahidul.bolo.session.DictationStateMachine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Android 15/16 microphone Foreground Service — active strictly while capturing audio (Contract §5.1).
 * Enforces runtime RECORD_AUDIO pre-check (S13), audio focus/call safety (S11),
 * Bluetooth disconnect recovery (S12), and 9:00 warning / 10:00 cap (S10).
 */
class MicRecordingService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var recorder: PcmAudioRecorder
    private lateinit var btRouter: BluetoothAudioRouter
    private var activeMicSource: String = "Phone mic"
    @Volatile private var recordingActive = false

    override fun onCreate() {
        super.onCreate()
        BoloSessionHolder.init(this)
        BoloNotifications.ensureChannels(this)
        recorder = PcmAudioRecorder(this)
        btRouter = BluetoothAudioRouter(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val locked = intent.getBooleanExtra(EXTRA_LOCKED, false)
                val quickMode = intent.getBooleanExtra(EXTRA_QUICK_MODE, false)
                startRecordingFlow(locked = locked, quickMode = quickMode)
            }
            ACTION_STOP_AND_SAVE -> stopRecordingFlow(cancelled = false)
            ACTION_CANCEL -> stopRecordingFlow(cancelled = true)
            ACTION_LOCK -> serviceScope.launch { BoloSessionHolder.stateMachine.lockActiveRecording() }
            else -> stopSelf()
        }
        return START_NOT_STICKY
    }

    private fun startRecordingFlow(locked: Boolean, quickMode: Boolean) {
        if (recordingActive) return

        // Contract S13: strict pre-check before starting microphone FGS
        val hasMic = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasMic) {
            serviceScope.launch {
                BoloSessionHolder.stateMachine.reportError(
                    "Microphone permission was revoked. Open Setup in Bolo to allow it again."
                )
            }
            stopSelf()
            return
        }

        // T10: warm DNS + TLS while the user is speaking (non-blocking, failure-safe).
        BoloSessionHolder.prewarmGeminiConnection()

        val startedForeground = runCatching {
            ServiceCompat.startForeground(
                this,
                BoloNotifications.ID_MIC_ACTIVE,
                BoloNotifications.buildMicRecordingNotification(this, activeMicSource),
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE,
            )
            true
        }.getOrElse { err ->
            val msg = when (err) {
                is ForegroundServiceStartNotAllowedException ->
                    "Keep the floating orb visible or open Bolo before starting recording."
                is SecurityException ->
                    "Microphone permission is required to record."
                else -> "Could not start microphone service: ${err.message ?: "system error"}"
            }
            serviceScope.launch { BoloSessionHolder.stateMachine.reportError(msg) }
            stopSelf()
            false
        }
        if (!startedForeground) return

        serviceScope.launch {
            val outFile = BoloSessionHolder.stateMachine.beginSegment(locked = locked, quickMode = quickMode)
            if (outFile == null) {
                stopForegroundCleanly()
                return@launch
            }

            activeMicSource = btRouter.acquirePreferredMic(
                onBluetoothDisconnected = {
                    // Contract S12: preserve audio cleanly if headset drops mid-segment
                    stopRecordingFlow(
                        cancelled = false,
                        interruptionNotice = "Bluetooth headset disconnected — segment saved safely.",
                    )
                },
            )
            // Update notification with active mic source
            runCatching {
                ServiceCompat.startForeground(
                    this@MicRecordingService,
                    BoloNotifications.ID_MIC_ACTIVE,
                    BoloNotifications.buildMicRecordingNotification(this@MicRecordingService, activeMicSource),
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE,
                )
            }

            val ok = recorder.start(
                outputFile = outFile,
                scope = serviceScope,
                onLevel = { rms, elapsedMs ->
                    serviceScope.launch {
                        when (BoloSessionHolder.stateMachine.updateLiveMetrics(rms, elapsedMs, activeMicSource)) {
                            DictationStateMachine.LimitTickResult.WARN_TRIGGERED -> pulseDoubleHaptic()
                            DictationStateMachine.LimitTickResult.CAP_REACHED -> {
                                pulseDoubleHaptic()
                                stopRecordingFlow(cancelled = false)
                            }
                            DictationStateMachine.LimitTickResult.NONE -> Unit
                        }
                    }
                },
                onFocusLost = {
                    // Contract S11: incoming phone/VoIP call or audio focus loss saves segment cleanly
                    stopRecordingFlow(
                        cancelled = false,
                        interruptionNotice = "Paused for incoming audio/call — segment saved.",
                    )
                },
                onFatalError = { errorMsg ->
                    serviceScope.launch {
                        recordingActive = false
                        btRouter.release()
                        BoloSessionHolder.stateMachine.reportError(errorMsg)
                        stopForegroundCleanly()
                    }
                },
            )

            if (ok) {
                recordingActive = true
                pulseSingleHaptic()
            } else {
                btRouter.release()
                stopForegroundCleanly()
            }
        }
    }

    private fun stopRecordingFlow(cancelled: Boolean, interruptionNotice: String? = null) {
        serviceScope.launch {
            if (!recordingActive) {
                stopForegroundCleanly()
                return@launch
            }
            recordingActive = false
            val capture = recorder.stop()
            btRouter.release()

            val autoSendPref = BoloSessionHolder.prefs.settings.value.finishAction ==
                com.shahidul.bolo.ui.components.RecordingFinishAction.AUTO_SEND
            val shouldAutoSendQuick = BoloSessionHolder.stateMachine.finishSegment(
                filePath = capture.filePath,
                durationMs = capture.durationMs,
                peakRms = capture.peakRms,
                cancelled = cancelled,
                interruptionNotice = interruptionNotice,
                autoSendOnFinish = autoSendPref,
            )
            // T11: a long finished segment starts transcribing in the background while the user
            // pauses to add another part. Short segments stay batched to save daily quota.
            if (!shouldAutoSendQuick) {
                BoloSessionHolder.preTranscribeLongSegment(capture.filePath, capture.durationMs)
            }
            if (shouldAutoSendQuick) {
                // T02: send off the (soon cancelled) service scope so stopping the mic FGS cannot
                // abort the upload; SendKeepAliveService keeps a foreground notification alive.
                val appCtx = applicationContext
                BoloSessionHolder.launchSend(BoloSessionHolder.prefs.settings.value) { res ->
                    val st = BoloSessionHolder.stateMachine.state.value
                    val notice = st.statusNotice
                    val msg = if (res == null && notice != null && notice.contains("History queue")) {
                        notice
                    } else {
                        DeliveryMessageFormatter.formatToast(res, st.errorNotice)
                    }
                    Toast.makeText(appCtx, msg, Toast.LENGTH_SHORT).show()
                }
            }
            stopForegroundCleanly()
        }
    }

    private fun stopForegroundCleanly() {
        runCatching { ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE) }
        stopSelf()
    }

    private fun pulseSingleHaptic() {
        runCatching {
            val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vm.defaultVibrator.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK))
        }
    }

    private fun pulseDoubleHaptic() {
        runCatching {
            val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vm.defaultVibrator.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_DOUBLE_CLICK))
        }
    }

    override fun onDestroy() {
        if (recordingActive) {
            recordingActive = false
            recorder.forceAbortAndRelease()
            BoloSessionHolder.stateMachine.reportErrorImmediate("Recording was interrupted by the system.")
        }
        btRouter.release()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_START = "com.shahidul.bolo.MIC_START"
        const val ACTION_STOP_AND_SAVE = "com.shahidul.bolo.MIC_STOP_AND_SAVE"
        const val ACTION_CANCEL = "com.shahidul.bolo.MIC_CANCEL"
        const val ACTION_LOCK = "com.shahidul.bolo.MIC_LOCK"
        const val EXTRA_LOCKED = "locked"
        const val EXTRA_QUICK_MODE = "quick_mode"

        fun startRecording(context: Context, locked: Boolean, quickMode: Boolean = false): Boolean {
            BoloSessionHolder.init(context)
            val hasMic = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO,
            ) == PackageManager.PERMISSION_GRANTED
            if (!hasMic) {
                BoloSessionHolder.stateMachine.reportErrorImmediate(
                    "Microphone permission is required. Open Setup in Bolo to allow it."
                )
                return false
            }
            val intent = Intent(context, MicRecordingService::class.java)
                .setAction(ACTION_START)
                .putExtra(EXTRA_LOCKED, locked)
                .putExtra(EXTRA_QUICK_MODE, quickMode)
            return runCatching {
                ContextCompat.startForegroundService(context, intent)
                true
            }.getOrElse { err ->
                val msg = when (err) {
                    is ForegroundServiceStartNotAllowedException ->
                        "Keep the floating orb visible or open Bolo before starting recording."
                    is SecurityException ->
                        "Microphone permission is required to record."
                    else -> "Could not start microphone service: ${err.message ?: "system error"}"
                }
                BoloSessionHolder.stateMachine.reportErrorImmediate(msg)
                false
            }
        }

        fun stopAndSave(context: Context) {
            context.startService(
                Intent(context, MicRecordingService::class.java).setAction(ACTION_STOP_AND_SAVE)
            )
        }

        fun cancel(context: Context) {
            context.startService(
                Intent(context, MicRecordingService::class.java).setAction(ACTION_CANCEL)
            )
        }

        fun lockHandsFree(context: Context) {
            context.startService(
                Intent(context, MicRecordingService::class.java).setAction(ACTION_LOCK)
            )
        }
    }
}
