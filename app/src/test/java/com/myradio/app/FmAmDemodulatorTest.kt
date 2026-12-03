package com.myradio.app

import com.myradio.app.data.model.RadioBand
import com.myradio.app.sdr.FmAmDemodulator
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

class FmAmDemodulatorTest {

    @Test
    fun demodulatesWidebandFmToneFromIq() {
        val demod = FmAmDemodulator(inputSampleRateHz = 240_000, audioSampleRateHz = 48_000)
        val numPairs = 4800 // 20 ms at 240 kHz
        val iq = ByteArray(numPairs * 2)
        val audioFreq = 1000.0
        val deviationHz = 45_000.0
        var phase = 0.0

        for (n in 0 until numPairs) {
            val t = n.toDouble() / 240_000.0
            val mod = sin(2.0 * PI * audioFreq * t)
            phase += 2.0 * PI * (deviationHz * mod) / 240_000.0
            val i = (127.5 + 100.0 * cos(phase)).toInt().coerceIn(0, 255)
            val q = (127.5 + 100.0 * sin(phase)).toInt().coerceIn(0, 255)
            iq[n * 2] = i.toByte()
            iq[n * 2 + 1] = q.toByte()
        }

        val block = demod.demodulate(iq, band = RadioBand.FM, squelchThreshold = 20)
        assertFalse("Strong FM carrier should not be squelched", block.isSquelched)
        assertTrue("Signal strength should be high", block.signalStrength > 60)
        val peak = block.pcmSamples.maxOf { abs(it.toInt()) }
        assertTrue("Demodulated FM PCM audio should have strong amplitude (got $peak)", peak > 1500)
    }

    @Test
    fun demodulatesAmEnvelopeToneFromIq() {
        val demod = FmAmDemodulator(inputSampleRateHz = 240_000, audioSampleRateHz = 48_000)
        val numPairs = 4800
        val iq = ByteArray(numPairs * 2)

        for (n in 0 until numPairs) {
            val t = n.toDouble() / 240_000.0
            val envelope = 0.65 + 0.30 * sin(2.0 * PI * 1000.0 * t)
            val carrierPhase = 2.0 * PI * 5000.0 * t
            val i = (127.5 + 100.0 * envelope * cos(carrierPhase)).toInt().coerceIn(0, 255)
            val q = (127.5 + 100.0 * envelope * sin(carrierPhase)).toInt().coerceIn(0, 255)
            iq[n * 2] = i.toByte()
            iq[n * 2 + 1] = q.toByte()
        }

        val block = demod.demodulate(iq, band = RadioBand.AM, squelchThreshold = 20)
        assertFalse("Strong AM carrier should not be squelched", block.isSquelched)
        val peak = block.pcmSamples.maxOf { abs(it.toInt()) }
        assertTrue("Demodulated AM PCM audio should recover tone (got $peak)", peak > 800)
    }

    @Test
    fun squelchesZeroSignalNoise() {
        val demod = FmAmDemodulator()
        val silentIq = ByteArray(4800 * 2) { 128.toByte() }
        val block = demod.demodulate(silentIq, band = RadioBand.FM, squelchThreshold = 30)
        assertTrue("Weak/empty carrier should be squelched", block.isSquelched)
        assertTrue("Squelched PCM output must be muted", block.pcmSamples.all { it == 0.toShort() })
    }
}
