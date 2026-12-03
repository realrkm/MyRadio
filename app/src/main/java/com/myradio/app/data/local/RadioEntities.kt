package com.myradio.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.myradio.app.data.model.OfflineAudioItem
import com.myradio.app.data.model.RadioAlarm
import com.myradio.app.data.model.RadioBand
import com.myradio.app.data.model.RadioStation

@Entity(tableName = "stations")
data class StationEntity(
    @PrimaryKey val id: String,
    val name: String,
    val streamUrl: String,
    val band: String,
    val frequency: Double?,
    val country: String,
    val countryCode: String,
    val tags: String,
    val codec: String,
    val bitrateKbps: Int,
    val isFavorite: Boolean,
    val presetSlot: Int?,
    val isCustom: Boolean,
    val lastPlayedAt: Long
) {
    fun toDomain() = RadioStation(
        id = id,
        name = name,
        streamUrl = streamUrl,
        band = runCatching { RadioBand.valueOf(band) }.getOrDefault(RadioBand.ONLINE),
        frequency = frequency,
        country = country,
        countryCode = countryCode,
        tags = tags,
        codec = codec,
        bitrateKbps = bitrateKbps,
        isFavorite = isFavorite,
        presetSlot = presetSlot,
        isCustom = isCustom,
        lastPlayedAt = lastPlayedAt
    )

    companion object {
        fun fromDomain(s: RadioStation) = StationEntity(
            id = s.id,
            name = s.name,
            streamUrl = s.streamUrl,
            band = s.band.name,
            frequency = s.frequency,
            country = s.country,
            countryCode = s.countryCode,
            tags = s.tags,
            codec = s.codec,
            bitrateKbps = s.bitrateKbps,
            isFavorite = s.isFavorite,
            presetSlot = s.presetSlot,
            isCustom = s.isCustom,
            lastPlayedAt = s.lastPlayedAt
        )
    }
}

@Entity(tableName = "offline_audio")
data class OfflineAudioEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val stationId: String,
    val stationName: String,
    val band: String,
    val filePath: String,
    val sizeBytes: Long,
    val durationSec: Long,
    val createdAt: Long,
    val isPermanentRecording: Boolean
) {
    fun toDomain() = OfflineAudioItem(
        id = id,
        stationId = stationId,
        stationName = stationName,
        band = runCatching { RadioBand.valueOf(band) }.getOrDefault(RadioBand.FM),
        filePath = filePath,
        sizeBytes = sizeBytes,
        durationSec = durationSec,
        createdAt = createdAt,
        isPermanentRecording = isPermanentRecording
    )
}

@Entity(tableName = "alarms")
data class AlarmEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val hour: Int,
    val minute: Int,
    val stationId: String,
    val stationName: String,
    val enabled: Boolean
) {
    fun toDomain() = RadioAlarm(
        id = id,
        hour = hour,
        minute = minute,
        stationId = stationId,
        stationName = stationName,
        enabled = enabled
    )
}
