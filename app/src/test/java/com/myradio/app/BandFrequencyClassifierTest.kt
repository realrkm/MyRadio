package com.myradio.app

import com.myradio.app.data.model.RadioBand
import com.myradio.app.data.remote.BandFrequencyClassifier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BandFrequencyClassifierTest {

    @Test
    fun classifiesExplicitFmFrequencies() {
        val c1 = BandFrequencyClassifier.classify("Capital FM 98.4", "hits,news")
        assertEquals(RadioBand.FM, c1.band)
        assertEquals(98.4, c1.frequency!!, 0.01)

        val c2 = BandFrequencyClassifier.classify("WNYC 93.9 FM", "public")
        assertEquals(RadioBand.FM, c2.band)
        assertEquals(93.9, c2.frequency!!, 0.01)

        val c3 = BandFrequencyClassifier.classify("Classic 105.2", "music")
        assertEquals(RadioBand.FM, c3.band)
        assertEquals(105.2, c3.frequency!!, 0.01)
    }

    @Test
    fun classifiesExplicitAmFrequencies() {
        val c1 = BandFrequencyClassifier.classify("WNYC 820 AM", "news,talk")
        assertEquals(RadioBand.AM, c1.band)
        assertEquals(820.0, c1.frequency!!, 0.01)

        val c2 = BandFrequencyClassifier.classify("BBC Radio 5 Live 909 kHz", "sports")
        assertEquals(RadioBand.AM, c2.band)
        assertEquals(909.0, c2.frequency!!, 0.01)
    }

    @Test
    fun classifiesPureOnlineStations() {
        val c = BandFrequencyClassifier.classify("SomaFM Groove Salad", "ambient,chillout")
        assertEquals(RadioBand.ONLINE, c.band)
        assertNull(c.frequency)
    }
}
