package com.myradio.app.sdr

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.hardware.usb.UsbConstants
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbDeviceConnection
import android.hardware.usb.UsbEndpoint
import android.hardware.usb.UsbManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import com.myradio.app.audio.AudioOutputRouter
import com.myradio.app.data.model.AudioOutputMode
import com.myradio.app.data.model.RadioBand
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.DataInputStream
import java.io.DataOutputStream
import java.net.InetSocketAddress
import java.net.Socket
import java.nio.ByteBuffer
import java.nio.ByteOrder

enum class SdrConnectionMode(val label: String) {
    DISCONNECTED("No SDR Connected"),
    USB_OTG("USB-C RTL-SDR OTG"),
    RTL_TCP("rtl_tcp Driver / LAN")
}

data class SdrStatus(
    val connectionMode: SdrConnectionMode = SdrConnectionMode.DISCONNECTED,
    val usbDeviceName: String? = null,
    val isUsbHardwareDetected: Boolean = false,
    val isReceiving: Boolean = false,
    val isScanning: Boolean = false,
    val tunedBand: RadioBand = RadioBand.FM,
    val tunedFrequency: Double = 98.4,
    val signalStrength: Int = 0,
    val snrDb: Float = -40f,
    val isSquelched: Boolean = true,
    val discoveredFrequencies: List<Double> = emptyList(),
    val statusMessage: String = "Plug in a USB-C RTL-SDR tuner or connect rtl_tcp for live off-grid FM & AM"
)

class SdrEngine(
    private val context: Context,
    private val audioOutputRouter: AudioOutputRouter,
    private val scope: CoroutineScope
) {
    private val usbManager = context.getSystemService(Context.USB_SERVICE) as UsbManager
    private val demodulator = FmAmDemodulator()

    private val _status = MutableStateFlow(SdrStatus())
    val status: StateFlow<SdrStatus> = _status.asStateFlow()

    private var receiveJob: Job? = null
    private var scanJob: Job? = null
    private var rtlSocket: Socket? = null
    private var rtlOut: DataOutputStream? = null
    private var usbConnection: UsbDeviceConnection? = null
    private var audioTrack: AudioTrack? = null

    @Volatile private var currentBand: RadioBand = RadioBand.FM
    @Volatile private var currentFreq: Double = 98.4
    @Volatile private var squelchThreshold: Int = 25
    @Volatile private var outputMode: AudioOutputMode = AudioOutputMode.SPEAKER

    companion object {
        const val ACTION_USB_PERMISSION = "com.myradio.app.USB_SDR_PERMISSION"
        private const val RTL_VENDOR_ID = 0x0BDA
        private val RTL_PRODUCT_IDS = setOf(0x2832, 0x2838)
    }

    fun refreshUsbHardware(): UsbDevice? {
        val device = usbManager.deviceList.values.firstOrNull {
            it.vendorId == RTL_VENDOR_ID && it.productId in RTL_PRODUCT_IDS
        }
        _status.update {
            it.copy(
                isUsbHardwareDetected = device != null,
                usbDeviceName = device?.productName ?: device?.deviceName,
                statusMessage = if (device != null) {
                    "USB-C RTL-SDR detected (${device.productName ?: "RTL2832U"}). Tap Connect to tune off-grid FM/AM."
                } else {
                    "No USB-C RTL-SDR plugged in. You can also connect via rtl_tcp (127.0.0.1:1234)."
                }
            )
        }
        return device
    }

    fun requestUsbPermissionAndConnect(band: RadioBand, frequency: Double) {
        val device = refreshUsbHardware() ?: run {
            _status.update {
                it.copy(statusMessage = "No USB-C RTL-SDR dongle detected. Plug in an RTL-SDR via USB-C OTG.")
            }
            return
        }

        if (!usbManager.hasPermission(device)) {
            val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                PendingIntent.FLAG_MUTABLE
            } else 0
            val permissionIntent = PendingIntent.getBroadcast(
                context, 0, Intent(ACTION_USB_PERMISSION), flags
            )
            usbManager.requestPermission(device, permissionIntent)
            _status.update { it.copy(statusMessage = "Requesting USB permission for ${device.productName ?: "RTL-SDR"}...") }
            return
        }

        startUsbOtgSession(device, band, frequency)
    }

    private fun startUsbOtgSession(device: UsbDevice, band: RadioBand, frequency: Double) {
        stop()
        currentBand = band
        currentFreq = frequency
        demodulator.reset()

        receiveJob = scope.launch(Dispatchers.IO) {
            try {
                val iface = device.getInterface(0)
                var bulkIn: UsbEndpoint? = null
                for (i in 0 until iface.endpointCount) {
                    val ep = iface.getEndpoint(i)
                    if (ep.type == UsbConstants.USB_ENDPOINT_XFER_BULK &&
                        ep.direction == UsbConstants.USB_DIR_IN
                    ) {
                        bulkIn = ep
                        break
                    }
                }
                val conn = usbManager.openDevice(device)
                if (conn == null || bulkIn == null || !conn.claimInterface(iface, true)) {
                    _status.update {
                        it.copy(
                            connectionMode = SdrConnectionMode.DISCONNECTED,
                            isReceiving = false,
                            statusMessage = "Could not claim USB-C RTL-SDR interface. Try rtl_tcp driver mode."
                        )
                    }
                    return@launch
                }
                usbConnection = conn
                val track = createSpeakerAudioTrack()
                audioTrack = track
                track.play()

                _status.update {
                    it.copy(
                        connectionMode = SdrConnectionMode.USB_OTG,
                        isReceiving = true,
                        tunedBand = band,
                        tunedFrequency = frequency,
                        statusMessage = "Live Over-the-Air ${band.label} via USB-C RTL-SDR (${formatFreq(band, frequency)})"
                    )
                }

                val iqBuffer = ByteArray(16384)
                while (isActive) {
                    val read = conn.bulkTransfer(bulkIn, iqBuffer, iqBuffer.size, 500)
                    if (read > 0) {
                        processAndPlayIq(iqBuffer, read, track)
                    }
                }
            } catch (t: Throwable) {
                _status.update {
                    it.copy(
                        connectionMode = SdrConnectionMode.DISCONNECTED,
                        isReceiving = false,
                        statusMessage = "USB-C SDR stopped: ${t.message ?: "disconnected"}"
                    )
                }
            } finally {
                cleanupResources()
            }
        }
    }

    fun connectRtlTcp(host: String, port: Int, band: RadioBand, frequency: Double) {
        stop()
        currentBand = band
        currentFreq = frequency
        demodulator.reset()

        receiveJob = scope.launch(Dispatchers.IO) {
            try {
                _status.update { it.copy(statusMessage = "Connecting to rtl_tcp at $host:$port...") }
                val socket = Socket()
                socket.connect(InetSocketAddress(host, port), 5000)
                socket.soTimeout = 4000
                rtlSocket = socket

                val input = DataInputStream(socket.getInputStream())
                val output = DataOutputStream(socket.getOutputStream())
                rtlOut = output

                // Read 12-byte RTL0 dongle header
                val header = ByteArray(12)
                input.readFully(header)

                // Configure 240 kHz sample rate & tune initial band/frequency
                sendRtlTcpCommand(output, 0x02, demodulator.inputSampleRateHz)
                sendRtlTcpCommand(output, 0x03, 0) // Auto gain
                applyRtlTcpTune(output, band, frequency)

                val track = createSpeakerAudioTrack()
                audioTrack = track
                track.play()

                _status.update {
                    it.copy(
                        connectionMode = SdrConnectionMode.RTL_TCP,
                        isReceiving = true,
                        tunedBand = band,
                        tunedFrequency = frequency,
                        statusMessage = "Live Over-the-Air ${band.label} via rtl_tcp (${formatFreq(band, frequency)})"
                    )
                }

                val iqBuffer = ByteArray(16384)
                while (isActive) {
                    val read = input.read(iqBuffer)
                    if (read <= 0) break
                    processAndPlayIq(iqBuffer, read, track)
                }
            } catch (t: Throwable) {
                _status.update {
                    it.copy(
                        connectionMode = SdrConnectionMode.DISCONNECTED,
                        isReceiving = false,
                        statusMessage = "rtl_tcp unavailable at $host:$port (${t.message ?: "connection refused"})"
                    )
                }
            } finally {
                cleanupResources()
            }
        }
    }

    fun tune(band: RadioBand, frequency: Double) {
        if (band == RadioBand.ONLINE) return
        currentBand = band
        currentFreq = frequency
        demodulator.reset()
        _status.update {
            it.copy(
                tunedBand = band,
                tunedFrequency = frequency,
                statusMessage = if (it.isReceiving) {
                    "Live Over-the-Air ${band.label} (${formatFreq(band, frequency)})"
                } else it.statusMessage
            )
        }
        val out = rtlOut ?: return
        scope.launch(Dispatchers.IO) {
            runCatching { applyRtlTcpTune(out, band, frequency) }
        }
    }

    fun setSquelch(threshold: Int) {
        squelchThreshold = threshold.coerceIn(0, 100)
    }

    fun setAudioOutputMode(mode: AudioOutputMode) {
        outputMode = mode
        audioTrack?.let { track ->
            track.preferredDevice = audioOutputRouter.resolveDeviceInfo(mode)
        }
    }

    fun startAutoScan(band: RadioBand) {
        if (!_status.value.isReceiving) {
            _status.update {
                it.copy(statusMessage = "Connect USB-C RTL-SDR or rtl_tcp first to auto-scan over-the-air frequencies.")
            }
            return
        }
        scanJob?.cancel()
        scanJob = scope.launch {
            _status.update { it.copy(isScanning = true, discoveredFrequencies = emptyList()) }
            val step = if (band == RadioBand.FM) 0.2 else 20.0
            val found = mutableListOf<Double>()
            var f = band.minFreq
            while (isActive && f <= band.maxFreq) {
                tune(band, f)
                delay(180L)
                if (_status.value.signalStrength >= squelchThreshold + 12) {
                    found += f
                    _status.update { it.copy(discoveredFrequencies = found.toList()) }
                }
                f += step
            }
            _status.update {
                it.copy(
                    isScanning = false,
                    statusMessage = "Auto-scan complete: ${found.size} active ${band.label} frequencies found."
                )
            }
        }
    }

    fun stop() {
        scanJob?.cancel()
        scanJob = null
        receiveJob?.cancel()
        receiveJob = null
        cleanupResources()
        _status.update {
            it.copy(
                connectionMode = SdrConnectionMode.DISCONNECTED,
                isReceiving = false,
                isScanning = false,
                signalStrength = 0
            )
        }
    }

    private fun processAndPlayIq(iqBuffer: ByteArray, length: Int, track: AudioTrack) {
        val block = demodulator.demodulate(
            iqBytes = iqBuffer,
            length = length,
            band = currentBand,
            squelchThreshold = squelchThreshold
        )
        if (block.pcmSamples.isNotEmpty()) {
            track.write(block.pcmSamples, 0, block.pcmSamples.size)
        }
        _status.update {
            it.copy(
                signalStrength = block.signalStrength,
                snrDb = block.snrDb,
                isSquelched = block.isSquelched
            )
        }
    }

    private fun createSpeakerAudioTrack(): AudioTrack {
        val minBuf = AudioTrack.getMinBufferSize(
            demodulator.audioSampleRateHz,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(8192)

        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(demodulator.audioSampleRateHz)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(minBuf * 2)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        // Enforce speaker / Bluetooth preference even when USB-C SDR dongle is plugged in
        track.preferredDevice = audioOutputRouter.resolveDeviceInfo(outputMode)
        return track
    }

    private fun applyRtlTcpTune(output: DataOutputStream, band: RadioBand, frequency: Double) {
        if (band == RadioBand.AM) {
            // Enable Direct Sampling Q-branch (mode 2) for Medium Wave 530-1700 kHz on RTL-SDR Blog V3/V4
            sendRtlTcpCommand(output, 0x09, 2)
            sendRtlTcpCommand(output, 0x01, (frequency * 1_000.0).toInt())
        } else {
            // Disable Direct Sampling for VHF FM 87.5-108.0 MHz
            sendRtlTcpCommand(output, 0x09, 0)
            sendRtlTcpCommand(output, 0x01, (frequency * 1_000_000.0).toInt())
        }
    }

    private fun sendRtlTcpCommand(output: DataOutputStream, cmd: Int, param: Int) {
        val buf = ByteBuffer.allocate(5).order(ByteOrder.BIG_ENDIAN)
        buf.put(cmd.toByte())
        buf.putInt(param)
        output.write(buf.array())
        output.flush()
    }

    private fun cleanupResources() {
        runCatching { rtlSocket?.close() }
        rtlSocket = null
        rtlOut = null
        runCatching { usbConnection?.close() }
        usbConnection = null
        runCatching {
            audioTrack?.stop()
            audioTrack?.release()
        }
        audioTrack = null
    }

    private fun formatFreq(band: RadioBand, freq: Double): String =
        if (band == RadioBand.FM) String.format("%.1f MHz", freq) else String.format("%.0f kHz", freq)
}
