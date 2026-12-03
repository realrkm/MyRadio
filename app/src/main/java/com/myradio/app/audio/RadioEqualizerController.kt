package com.myradio.app.audio

import android.media.audiofx.Equalizer
import com.myradio.app.data.model.EqualizerPreset

class RadioEqualizerController {

    private var equalizer: Equalizer? = null
    private var attachedSessionId: Int = 0
    private var currentPreset: EqualizerPreset = EqualizerPreset.STUDIO_FLAT
    private var customBandsMb: IntArray = EqualizerPreset.STUDIO_FLAT.bandLevelsMb.copyOf()

    fun attachToSession(audioSessionId: Int) {
        if (audioSessionId == 0 || audioSessionId == attachedSessionId) return
        release()
        attachedSessionId = audioSessionId
        runCatching {
            equalizer = Equalizer(0, audioSessionId).apply {
                enabled = true
            }
            applyBandLevels(customBandsMb)
        }
    }

    fun applyPreset(preset: EqualizerPreset) {
        currentPreset = preset
        customBandsMb = preset.bandLevelsMb.copyOf()
        applyBandLevels(customBandsMb)
    }

    fun setBandLevel(bandIndex: Int, levelMb: Int) {
        if (bandIndex !in customBandsMb.indices) return
        customBandsMb[bandIndex] = levelMb.coerceIn(-1200, 1200)
        applyBandLevels(customBandsMb)
    }

    fun currentBandLevels(): List<Int> = customBandsMb.toList()

    fun currentPreset(): EqualizerPreset = currentPreset

    private fun applyBandLevels(levelsMb: IntArray) {
        val eq = equalizer ?: return
        runCatching {
            val numBands = eq.numberOfBands.toInt()
            val range = eq.bandLevelRange
            val minLv = range[0].toInt()
            val maxLv = range[1].toInt()
            for (i in 0 until numBands) {
                val mappedIdx = (i * levelsMb.size) / numBands.coerceAtLeast(1)
                val target = levelsMb.getOrElse(mappedIdx) { 0 }.coerceIn(minLv, maxLv).toShort()
                eq.setBandLevel(i.toShort(), target)
            }
        }
    }

    fun release() {
        runCatching { equalizer?.release() }
        equalizer = null
        attachedSessionId = 0
    }
}
