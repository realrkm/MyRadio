package com.myradio.app.sdr

import com.myradio.app.data.model.RadioBand
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.log10
import kotlin.math.sqrt

data class DemodulatedBlock(
    val pcmSamples: ShortArray,
    val signalStrength: Int, // 0..100 normalized RSSI
    val snrDb: Float,
    val isSquelched: Boolean
)

/**
 * Real-time Wideband FM (87.5-108 MHz) & AM Medium Wave (530-1700 kHz)
 * software-defined radio I/Q demodulator.
 *
 * Accepts unsigned 8-bit interleaved I/Q bytes (RTL-SDR native format)
 * at [inputSampleRateHz] (default 240 kHz) and decimates to [audioSampleRateHz] (48 kHz).
 */
class FmAmDemodulator(
    val inputSampleRateHz: Int = 240_000,
    val audioSampleRateHz: Int = 48_000
) {
    private val decimationFactor: Int = (inputSampleRateHz / audioSampleRateHz).coerceAtLeast(1)

    // Persistent filter state across consecutive I/Q buffers
    private var prevI: Float = 1f
    private var prevQ: Float = 0f
    private var deEmphasisState: Float = 0f
    private var amPrevIn: Float = 0f
    private var amPrevOut: Float = 0f
    private var amAgcGain: Float = 1.0f

    // 75 microsecond FM de-emphasis coefficient at 48 kHz
    private val deEmphasisAlpha: Float = run {
        val dt = 1.0f / audioSampleRateHz
        val tau = 75e-6f
        dt / (tau + dt)
    }

    fun reset() {
        prevI = 1f
        prevQ = 0f
        deEmphasisState = 0f
        amPrevIn = 0f
        amPrevOut = 0f
        amAgcGain = 1.0f
    }

    fun demodulate(
        iqBytes: ByteArray,
        length: Int = iqBytes.size,
        band: RadioBand,
        squelchThreshold: Int = 20
    ): DemodulatedBlock {
        val iqPairs = length / 2
        val outCount = iqPairs / decimationFactor
        if (outCount <= 0) {
            return DemodulatedBlock(ShortArray(0), 0, -60f, true)
        }

        val pcm = ShortArray(outCount)
        var powerSum = 0.0
        var magSum = 0.0
        var magSqSum = 0.0

        var outIdx = 0
        var accum = 0f
        var decimCount = 0

        for (pair in 0 until iqPairs) {
            val rawI = (iqBytes[pair * 2].toInt() and 0xFF) - 127.5f
            val rawQ = (iqBytes[pair * 2 + 1].toInt() and 0xFF) - 127.5f
            val i = rawI / 127.5f
            val q = rawQ / 127.5f

            val power = (i * i + q * q).toDouble()
            powerSum += power
            val mag = sqrt(power)
            magSum += mag
            magSqSum += power

            val demodSample: Float = if (band == RadioBand.AM) {
                // AM Envelope Detection + DC Blocker
                val env = hypot(i, q)
                val dcBlocked = env - amPrevIn + 0.995f * amPrevOut
                amPrevIn = env
                amPrevOut = dcBlocked
                // Smooth AGC
                val targetGain = (0.35f / (abs(dcBlocked) + 0.05f)).coerceIn(0.5f, 8.0f)
                amAgcGain = 0.999f * amAgcGain + 0.001f * targetGain
                dcBlocked * amAgcGain
            } else {
                // Wideband FM Quadrature Phase Discriminator
                val real = i * prevI + q * prevQ
                val imag = q * prevI - i * prevQ
                prevI = i
                prevQ = q
                (atan2(imag, real) / PI.toFloat())
            }

            accum += demodSample
            decimCount++

            if (decimCount == decimationFactor) {
                var audioSample = accum / decimationFactor
                if (band == RadioBand.FM) {
                    deEmphasisState += deEmphasisAlpha * (audioSample - deEmphasisState)
                    audioSample = deEmphasisState * 1.4f
                }

                val scaled = (audioSample * Short.MAX_VALUE * 0.85f)
                    .toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                if (outIdx < outCount) {
                    pcm[outIdx++] = scaled.toShort()
                }
                accum = 0f
                decimCount = 0
            }
        }

        val avgPower = (powerSum / iqPairs.coerceAtLeast(1)).coerceAtLeast(1e-9)
        val rssiDb = (10.0 * log10(avgPower)).toFloat() // ~ -60 dB to 0 dB
        val normalizedSignal = (((rssiDb + 55f) / 50f) * 100f).toInt().coerceIn(0, 100)

        val meanMag = magSum / iqPairs.coerceAtLeast(1)
        val variance = (magSqSum / iqPairs.coerceAtLeast(1) - meanMag * meanMag).coerceAtLeast(1e-9)
        val snrDb = (10.0 * log10((meanMag * meanMag) / variance)).toFloat().coerceIn(-20f, 45f)

        val squelched = normalizedSignal < squelchThreshold
        if (squelched) {
            pcm.fill(0)
        }

        return DemodulatedBlock(
            pcmSamples = pcm,
            signalStrength = normalizedSignal,
            snrDb = snrDb,
            isSquelched = squelched
        )
    }
}
