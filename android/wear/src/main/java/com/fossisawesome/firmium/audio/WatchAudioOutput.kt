package com.fossisawesome.firmium.audio

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.provider.Settings

private const val FILTER_TYPE_AUDIO = 1

/**
 * Returns true if a Bluetooth or wired audio output suitable for music playback is connected.
 * Built-in watch speakers are intentionally excluded.
 */
fun hasSuitableAudioOutput(context: Context): Boolean {
    if (!context.packageManager.hasSystemFeature(PackageManager.FEATURE_AUDIO_OUTPUT)) {
        return false
    }
    val audioManager = context.getSystemService(AudioManager::class.java) ?: return false
    return audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS).any { device ->
        when (device.type) {
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
            AudioDeviceInfo.TYPE_WIRED_HEADSET,
            AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
            AudioDeviceInfo.TYPE_USB_HEADSET -> true
            else -> {
                (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                    (device.type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
                        device.type == AudioDeviceInfo.TYPE_BLE_SPEAKER)) ||
                    (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        device.type == AudioDeviceInfo.TYPE_BLE_BROADCAST)
            }
        }
    }
}

/**
 * Opens Wear OS Bluetooth settings filtered to audio devices so the user can connect headphones.
 */
fun Context.launchBluetoothAudioSettings(closeOnConnect: Boolean = true) {
    val intent = Intent(Settings.ACTION_BLUETOOTH_SETTINGS).apply {
        if (this@launchBluetoothAudioSettings !is Activity) {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        putExtra("EXTRA_CONNECTION_ONLY", true)
        if (closeOnConnect) {
            putExtra("EXTRA_CLOSE_ON_CONNECT", true)
        }
        putExtra("android.bluetooth.devicepicker.extra.FILTER_TYPE", FILTER_TYPE_AUDIO)
    }
    try {
        startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        try {
            startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS).apply {
                if (this@launchBluetoothAudioSettings !is Activity) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            })
        } catch (_: ActivityNotFoundException) {
            // Device exposes no Bluetooth settings activity.
        }
    }
}
