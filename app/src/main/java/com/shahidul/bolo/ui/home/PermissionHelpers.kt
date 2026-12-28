package com.shahidul.bolo.ui.home

import android.Manifest
import android.annotation.SuppressLint
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.shahidul.bolo.R
import com.shahidul.bolo.accessibility.BoloPasteAccessibilityService
import com.shahidul.bolo.ui.components.PermissionItemSpec
import com.shahidul.bolo.ui.components.PermissionStatus

data class Chunk1PermissionSnapshot(
    val hasMic: Boolean,
    val hasOverlay: Boolean,
    val hasNotifications: Boolean,
    val hasBluetooth: Boolean,
    val hasBatteryExempt: Boolean,
    val hasAccessibility: Boolean = false,
    val accessibilityWasEnabled: Boolean = false,
) {
    fun toDisplayItems(): List<PermissionItemSpec> = listOf(
        PermissionItemSpec(
            iconRes = R.drawable.ic_ms_mic,
            title = "Microphone",
            reason = "Capture speech segments at 16\u00A0kHz.",
            status = if (hasMic) PermissionStatus.GRANTED else PermissionStatus.PENDING,
        ),
        PermissionItemSpec(
            iconRes = R.drawable.ic_ms_layers,
            title = "Display over other apps",
            reason = "Keep the floating voice orb available everywhere.",
            status = if (hasOverlay) PermissionStatus.GRANTED else PermissionStatus.PENDING,
        ),
        PermissionItemSpec(
            iconRes = R.drawable.ic_ms_notifications,
            title = "Notifications",
            reason = "Required indicator while recording is active.",
            status = if (hasNotifications) PermissionStatus.GRANTED else PermissionStatus.PENDING,
        ),
        PermissionItemSpec(
            iconRes = R.drawable.ic_ms_bluetooth,
            title = "Bluetooth headset mic",
            reason = "Optional auto-routing; falls back to phone mic.",
            status = if (hasBluetooth) PermissionStatus.GRANTED else PermissionStatus.DENIED_FALLBACK,
        ),
        PermissionItemSpec(
            iconRes = R.drawable.ic_ms_battery,
            title = "OxygenOS Battery & Auto-launch",
            reason = "Prevent OnePlus from stopping the idle floating orb.",
            status = if (hasBatteryExempt) PermissionStatus.GRANTED else PermissionStatus.PENDING,
        ),
        PermissionItemSpec(
            iconRes = R.drawable.ic_ms_touch_app,
            title = "Auto-paste accessibility",
            reason = when {
                hasAccessibility -> "Ready to paste at cursor (passwords strictly blocked)."
                accessibilityWasEnabled -> "Turned off after OS update or reboot. Tap to re-enable."
                else -> "Optional: insert dictation directly at cursor."
            },
            status = when {
                hasAccessibility -> PermissionStatus.GRANTED
                accessibilityWasEnabled -> PermissionStatus.DENIED_FALLBACK
                else -> PermissionStatus.PENDING
            },
        ),
    )
}

object PermissionHelpers {
    fun readSnapshot(context: Context, accessibilityWasEnabled: Boolean = false): Chunk1PermissionSnapshot {
        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val hasMic = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED
        val hasNotif = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        val hasBt = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.BLUETOOTH_CONNECT,
        ) == PackageManager.PERMISSION_GRANTED

        val hasA11y = BoloPasteAccessibilityService.isServiceEnabled(context)
        return Chunk1PermissionSnapshot(
            hasMic = hasMic,
            hasOverlay = Settings.canDrawOverlays(context),
            hasNotifications = hasNotif,
            hasBluetooth = hasBt,
            hasBatteryExempt = pm.isIgnoringBatteryOptimizations(context.packageName),
            hasAccessibility = hasA11y,
            accessibilityWasEnabled = accessibilityWasEnabled || hasA11y,
        )
    }

    fun openOverlaySettings(context: Context) {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}"),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
            .onFailure { openAppInfo(context) }
    }

    @SuppressLint("BatteryLife")
    fun openBatteryAndAutoLaunchSettings(context: Context) {
        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        if (!pm.isIgnoringBatteryOptimizations(context.packageName)) {
            val batteryIntent = Intent(
                Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                Uri.parse("package:${context.packageName}"),
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (runCatching { context.startActivity(batteryIntent) }.isSuccess) return
        }

        // OnePlus / OxygenOS Auto-launch deep links with safe fallback to App Info
        val oplusCandidates = listOf(
            ComponentName(
                "com.oplus.battery",
                "com.oplus.powermanager.fuelgaue.PowerUsageModelActivity",
            ),
            ComponentName(
                "com.oneplus.security",
                "com.oneplus.security.chainlaunch.view.ChainLaunchAppListActivity",
            ),
        )
        for (cn in oplusCandidates) {
            val intent = Intent().setComponent(cn).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (runCatching { context.startActivity(intent) }.isSuccess) return
        }
        openAppInfo(context)
    }

    fun openAppInfo(context: Context) {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:${context.packageName}"),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    fun openAccessibilitySettings(context: Context) {
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
            .onFailure { openAppInfo(context) }
    }
}
