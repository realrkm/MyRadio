package com.myradio.app.data.model

import kotlinx.serialization.Serializable

@Serializable
enum class RadioBand(val label: String, val minFreq: Double, val maxFreq: Double, val step: Double, val unit: String) {
    FM("FM", 87.5, 108.0, 0.1, "MHz"),
    AM("AM", 530.0, 1700.0, 10.0, "kHz"),
    ONLINE("ONLINE", 0.0, 0.0, 0.0, "NET")
}

enum class PlaybackSourceMode(val label: String, val shortLabel: String) {
    ONLINE_LIVE("Live Online Stream", "ONLINE LIVE"),
    SMART_OFFLINE("Smart Offline Cache", "SMART OFFLINE"),
    OVER_THE_AIR_RF("Over-the-Air SDR RF", "OVER-THE-AIR RF")
}

enum class AudioOutputMode(val label: String) {
    SPEAKER("Built-in Speaker"),
    BLUETOOTH("Bluetooth Audio"),
    SYSTEM_DEFAULT("System Default")
}

enum class EqualizerPreset(val label: String, val bandLevelsMb: IntArray) {
    STUDIO_FLAT("Studio Flat", intArrayOf(0, 0, 0, 0, 0)),
    AM_VOICE_CLARITY("AM Voice Clarity", intArrayOf(-600, 150, 700, 600, -450)),
    FM_WARM_MUSIC("FM Warm Music", intArrayOf(400, 200, 0, 150, 350)),
    BASS_SPEAKER("Speaker Bass Boost", intArrayOf(650, 350, 0, 100, 200)),
    LATE_NIGHT("Late Night Soft", intArrayOf(-300, 0, 200, -100, -400))
}

enum class StationCategory(val label: String, val remoteTag: String?) {
    ALL("All", null),
    KENYA("Kenya", null),
    WORLD("World", null),
    AI_TECH("AI & Tech", "technology"),
    CODING("Coding", "programming"),
    BUSINESS("Business", "business"),
    GROWTH("Growth", "motivation"),
    HUMOR("Humor", "comedy");

    fun matches(station: RadioStation): Boolean {
        val text = "${station.name} ${station.tags} ${station.country}".lowercase()
        return when (this) {
            ALL -> true
            KENYA -> station.countryCode.equals("KE", ignoreCase = true) ||
                station.country.contains("kenya", ignoreCase = true) ||
                "kenya" in text
            WORLD -> !station.countryCode.equals("KE", ignoreCase = true) &&
                !station.countryCode.equals("US", ignoreCase = true) &&
                station.country.isNotBlank()
            AI_TECH -> listOf("ai", "artificial intelligence", "tech", "technology", "science", "hacker", "cyber")
                .any { kw -> Regex("""\b${Regex.escape(kw)}""").containsMatchIn(text) }
            CODING -> listOf("coding", "programming", "software", "developer", "python", "linux", "hacker", "dev")
                .any { kw -> text.contains(kw) }
            BUSINESS -> listOf("business", "finance", "invest", "market", "economy", "startup", "venture", "money", "bloomberg", "crypto", "bitcoin")
                .any { kw -> text.contains(kw) }
            GROWTH -> listOf("personal growth", "personal development", "self-improvement", "motivation", "inspirational", "education", "psychology", "philosophy", "study", "learn")
                .any { kw -> text.contains(kw) }
            HUMOR -> listOf("comedy", "humor", "humour", "stand-up", "kabare", "funny")
                .any { kw -> text.contains(kw) }
        }
    }
}

@Serializable
data class RadioStation(
    val id: String,
    val name: String,
    val streamUrl: String,
    val band: RadioBand,
    val frequency: Double? = null,
    val country: String = "",
    val countryCode: String = "",
    val tags: String = "",
    val codec: String = "MP3",
    val bitrateKbps: Int = 128,
    val isFavorite: Boolean = false,
    val presetSlot: Int? = null,
    val isCustom: Boolean = false,
    val lastPlayedAt: Long = 0L
) {
    fun formattedFrequency(): String = when {
        band == RadioBand.FM && frequency != null -> String.format("%.1f MHz", frequency)
        band == RadioBand.AM && frequency != null -> String.format("%.0f kHz", frequency)
        else -> "ONLINE"
    }
}

data class OfflineAudioItem(
    val id: Long,
    val stationId: String,
    val stationName: String,
    val band: RadioBand,
    val filePath: String,
    val sizeBytes: Long,
    val durationSec: Long,
    val createdAt: Long,
    val isPermanentRecording: Boolean
)

data class RadioAlarm(
    val id: Long = 0L,
    val hour: Int,
    val minute: Int,
    val stationId: String,
    val stationName: String,
    val enabled: Boolean = true
)

@Serializable
data class BackupPayload(
    val version: Int = 1,
    val exportedAt: Long = System.currentTimeMillis(),
    val stations: List<RadioStation>
)
