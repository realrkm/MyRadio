package com.myradio.app.data.playlist

import com.myradio.app.data.model.BackupPayload
import com.myradio.app.data.model.RadioStation
import com.myradio.app.data.remote.BandFrequencyClassifier
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

object PlaylistBackupManager {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    fun exportToJson(stations: List<RadioStation>): String {
        return json.encodeToString(BackupPayload(stations = stations))
    }

    fun importFromJson(content: String): Result<List<RadioStation>> = runCatching {
        val payload = json.decodeFromString<BackupPayload>(content)
        payload.stations.filter { it.streamUrl.isNotBlank() && it.name.isNotBlank() }
    }

    fun exportToM3u(stations: List<RadioStation>): String = buildString {
        appendLine("#EXTM3U")
        for (station in stations) {
            appendLine("#EXTINF:-1,${station.name}")
            appendLine(station.streamUrl)
        }
    }

    fun parseM3uOrPls(content: String): List<RadioStation> {
        val trimmed = content.trim()
        return if (trimmed.startsWith("[playlist]", ignoreCase = true)) {
            parsePls(trimmed)
        } else {
            parseM3u(trimmed)
        }
    }

    private fun parseM3u(content: String): List<RadioStation> {
        val results = mutableListOf<RadioStation>()
        var pendingName: String? = null

        content.lineSequence().forEach { rawLine ->
            val line = rawLine.trim()
            when {
                line.isBlank() -> Unit
                line.startsWith("#EXTINF:", ignoreCase = true) -> {
                    val commaIdx = line.indexOf(',')
                    pendingName = if (commaIdx >= 0 && commaIdx + 1 < line.length) {
                        line.substring(commaIdx + 1).trim()
                    } else null
                }
                line.startsWith("#") -> Unit
                line.startsWith("http://", ignoreCase = true) ||
                    line.startsWith("https://", ignoreCase = true) -> {
                    val title = pendingName?.ifBlank { null } ?: "Custom Radio Stream"
                    val cls = BandFrequencyClassifier.classify(title)
                    results += RadioStation(
                        id = "custom-${UUID.nameUUIDFromBytes(line.toByteArray())}",
                        name = title,
                        streamUrl = line,
                        band = cls.band,
                        frequency = cls.frequency,
                        isFavorite = true,
                        isCustom = true
                    )
                    pendingName = null
                }
            }
        }
        return results.distinctBy { it.streamUrl }
    }

    private fun parsePls(content: String): List<RadioStation> {
        val files = mutableMapOf<Int, String>()
        val titles = mutableMapOf<Int, String>()
        val fileRegex = Regex("""(?i)^File(\d+)\s*=\s*(.+)$""")
        val titleRegex = Regex("""(?i)^Title(\d+)\s*=\s*(.+)$""")

        content.lineSequence().forEach { raw ->
            val line = raw.trim()
            fileRegex.matchEntire(line)?.let { m ->
                files[m.groupValues[1].toInt()] = m.groupValues[2].trim()
            }
            titleRegex.matchEntire(line)?.let { m ->
                titles[m.groupValues[1].toInt()] = m.groupValues[2].trim()
            }
        }

        return files.toSortedMap().mapNotNull { (idx, url) ->
            if (!url.startsWith("http://", true) && !url.startsWith("https://", true)) return@mapNotNull null
            val title = titles[idx]?.ifBlank { null } ?: "PLS Radio Stream $idx"
            val cls = BandFrequencyClassifier.classify(title)
            RadioStation(
                id = "custom-${UUID.nameUUIDFromBytes(url.toByteArray())}",
                name = title,
                streamUrl = url,
                band = cls.band,
                frequency = cls.frequency,
                isFavorite = true,
                isCustom = true
            )
        }.distinctBy { it.streamUrl }
    }
}
