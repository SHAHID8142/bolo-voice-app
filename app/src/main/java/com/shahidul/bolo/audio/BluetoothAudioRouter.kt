package com.shahidul.bolo.audio

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat

/**
 * Modern Android 12–16 Bluetooth headset routing using AudioManager.setCommunicationDevice()
 * (replaces deprecated startBluetoothSco()). Handles mid-recording disconnect cleanly (Contract S12).
 */
class BluetoothAudioRouter(private val context: Context) {
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var activeBtDevice: AudioDeviceInfo? = null
    private var deviceCallback: AudioDeviceCallback? = null

    fun acquirePreferredMic(onBluetoothDisconnected: () -> Unit): String {
        val hasBtPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.BLUETOOTH_CONNECT,
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasBtPerm) return "Phone mic"

        val btDevice = runCatching {
            audioManager.availableCommunicationDevices.firstOrNull { device ->
                device.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                    device.type == AudioDeviceInfo.TYPE_BLE_HEADSET
            }
        }.getOrNull() ?: return "Phone mic"

        val routed = runCatching {
            audioManager.mode = AudioManager.MODE_IN_COMMUNICATION
            audioManager.setCommunicationDevice(btDevice)
        }.getOrDefault(false)

        if (!routed) {
            runCatching { audioManager.mode = AudioManager.MODE_NORMAL }
            return "Phone mic"
        }

        activeBtDevice = btDevice
        val cb = object : AudioDeviceCallback() {
            override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>) {
                val activeId = activeBtDevice?.id ?: return
                if (removedDevices.any { it.id == activeId }) {
                    activeBtDevice = null
                    release()
                    onBluetoothDisconnected()
                }
            }
        }
        deviceCallback = cb
        audioManager.registerAudioDeviceCallback(cb, Handler(Looper.getMainLooper()))
        return btDevice.productName?.toString()?.takeIf { it.isNotBlank() } ?: "Bluetooth mic"
    }

    fun release() {
        deviceCallback?.let { runCatching { audioManager.unregisterAudioDeviceCallback(it) } }
        deviceCallback = null
        if (activeBtDevice != null) {
            runCatching { audioManager.clearCommunicationDevice() }
            activeBtDevice = null
        }
        runCatching { audioManager.mode = AudioManager.MODE_NORMAL }
    }
}
