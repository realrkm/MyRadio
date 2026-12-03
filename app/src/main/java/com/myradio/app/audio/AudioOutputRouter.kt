package com.myradio.app.audio

import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import com.myradio.app.data.model.AudioOutputMode

data class OutputDeviceSummary(
    val speakerAvailable: Boolean,
    val bluetoothName: String?,
    val usbOrWiredConnected: Boolean
)

class AudioOutputRouter(context: Context) {

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    fun inspectOutputs(): OutputDeviceSummary {
        val devices = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        val speaker = devices.any { it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER }
        val bt = devices.firstOrNull { isBluetoothDevice(it) }
        val usbOrWired = devices.any {
            it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                it.type == AudioDeviceInfo.TYPE_USB_DEVICE ||
                it.type == AudioDeviceInfo.TYPE_USB_HEADSET
        }
        return OutputDeviceSummary(
            speakerAvailable = speaker,
            bluetoothName = bt?.productName?.toString(),
            usbOrWiredConnected = usbOrWired
        )
    }

    fun resolveDeviceInfo(mode: AudioOutputMode): AudioDeviceInfo? {
        val devices = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        return when (mode) {
            AudioOutputMode.SPEAKER -> devices.firstOrNull {
                it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER
            }
            AudioOutputMode.BLUETOOTH -> devices.firstOrNull { isBluetoothDevice(it) }
            AudioOutputMode.SYSTEM_DEFAULT -> null
        }
    }

    @androidx.annotation.OptIn(UnstableApi::class)
    fun applyToExoPlayer(player: ExoPlayer, mode: AudioOutputMode) {
        val targetDevice = resolveDeviceInfo(mode)
        player.setPreferredAudioDevice(targetDevice)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            when (mode) {
                AudioOutputMode.SPEAKER -> {
                    val speaker = audioManager.availableCommunicationDevices.firstOrNull {
                        it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER
                    }
                    if (speaker != null) {
                        runCatching { audioManager.setCommunicationDevice(speaker) }
                    }
                }
                AudioOutputMode.SYSTEM_DEFAULT, AudioOutputMode.BLUETOOTH -> {
                    runCatching { audioManager.clearCommunicationDevice() }
                }
            }
        }
    }

    private fun isBluetoothDevice(info: AudioDeviceInfo): Boolean {
        return info.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
            info.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
            (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                (info.type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
                    info.type == AudioDeviceInfo.TYPE_BLE_SPEAKER))
    }
}
