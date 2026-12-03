package com.myradio.app.data.remote

import com.myradio.app.data.model.RadioBand

data class BandClassification(
    val band: RadioBand,
    val frequency: Double?
)

object BandFrequencyClassifier {

    // Matches FM frequencies like "98.4 FM", "FM 105.2", "93.9 MHz", "101.1"
    private val fmExplicitRegex = Regex(
        """(?i)(?:fm\s*[:\-]?\s*(8[7-9](?:\.\d)?|9\d(?:\.\d)?|10[0-8](?:\.\d)?))|(?:(8[7-9](?:\.\d)?|9\d(?:\.\d)?|10[0-8](?:\.\d)?)\s*(?:mhz|fm)\b)"""
    )

    // Matches standalone decimal FM frequency like "Classic 105.2" or "Capital 98.4"
    private val fmDecimalRegex = Regex(
        """\b(8[7-9]\.\d|9\d\.\d|10[0-7]\.\d|108\.0)\b"""
    )

    // Matches AM frequencies like "880 AM", "AM 1010", "909 kHz", "540 kHz"
    private val amExplicitRegex = Regex(
        """(?i)(?:am\s*[:\-]?\s*(5[3-9]\d|[6-9]\d\d|1[0-6]\d\d|1700|1710))|(?:(5[3-9]\d|[6-9]\d\d|1[0-6]\d\d|1700|1710)\s*(?:khz|am|mw)\b)"""
    )

    fun classify(name: String, tags: String = ""): BandClassification {
        val combined = "$name $tags"

        // 1. Check explicit FM frequency
        fmExplicitRegex.find(combined)?.let { match ->
            val raw = match.groupValues.drop(1).firstOrNull { it.isNotBlank() }
            val freq = raw?.toDoubleOrNull()
            if (freq != null && freq in 87.5..108.0) {
                return BandClassification(RadioBand.FM, freq)
            }
        }

        // 2. Check explicit AM frequency
        amExplicitRegex.find(combined)?.let { match ->
            val raw = match.groupValues.drop(1).firstOrNull { it.isNotBlank() }
            val freq = raw?.toDoubleOrNull()
            if (freq != null && freq in 530.0..1710.0) {
                return BandClassification(RadioBand.AM, freq)
            }
        }

        // 3. Check standalone decimal FM frequency
        fmDecimalRegex.find(name)?.let { match ->
            val freq = match.groupValues[1].toDoubleOrNull()
            if (freq != null && freq in 87.5..108.0) {
                return BandClassification(RadioBand.FM, freq)
            }
        }

        // 4. Tag-based band hint without exact frequency
        val lower = combined.lowercase()
        val words = lower.split(Regex("[^a-z0-9]+"))
        if ("am" in words || "mediumwave" in words || "mw" in words || "talkradio" in words) {
            return BandClassification(RadioBand.AM, null)
        }
        if ("fm" in words) {
            return BandClassification(RadioBand.FM, null)
        }

        return BandClassification(RadioBand.ONLINE, null)
    }
}
