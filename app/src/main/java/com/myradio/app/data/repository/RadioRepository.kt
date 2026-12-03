package com.myradio.app.data.repository

import android.content.Context
import com.myradio.app.data.local.AlarmEntity
import com.myradio.app.data.local.CacheQuotaPolicy
import com.myradio.app.data.local.DeviceRegionDetector
import com.myradio.app.data.local.MyRadioDatabase
import com.myradio.app.data.local.OfflineAudioEntity
import com.myradio.app.data.local.StarterCatalogSeeder
import com.myradio.app.data.local.StationEntity
import com.myradio.app.data.model.OfflineAudioItem
import com.myradio.app.data.model.RadioAlarm
import com.myradio.app.data.model.RadioBand
import com.myradio.app.data.model.RadioStation
import com.myradio.app.data.model.StationCategory
import com.myradio.app.data.playlist.PlaylistBackupManager
import com.myradio.app.data.remote.BandFrequencyClassifier
import com.myradio.app.data.remote.RadioBrowserClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

class RadioRepository(
    private val context: Context,
    private val database: MyRadioDatabase,
    private val remoteClient: RadioBrowserClient = RadioBrowserClient()
) {
    private val stationDao = database.stationDao()
    private val offlineAudioDao = database.offlineAudioDao()
    private val alarmDao = database.alarmDao()

    val stationsFlow: Flow<List<RadioStation>> = stationDao.observeAllStations()
        .map { list -> list.map { it.toDomain() } }

    val favoritesFlow: Flow<List<RadioStation>> = stationDao.observeFavorites()
        .map { list -> list.map { it.toDomain() } }

    val offlineAudioFlow: Flow<List<OfflineAudioItem>> = offlineAudioDao.observeAll()
        .map { list -> list.map { it.toDomain() } }

    val alarmsFlow: Flow<List<RadioAlarm>> = alarmDao.observeAll()
        .map { list -> list.map { it.toDomain() } }

    suspend fun initialize() {
        StarterCatalogSeeder.seedIfNeeded(context, database)
    }

    suspend fun refreshLocalDirectory(): Result<Int> = withContext(Dispatchers.IO) {
        val localCountry = DeviceRegionDetector.detectCountryCode(context)
        val worldCountries = listOf("KE", "NG", "ZA", "UG", "TZ", "GH", "GB", "DE", "FR", "IN", "AE", "JP", "BR", "CA", "AU")
            .filterNot { it.equals(localCountry, ignoreCase = true) }
        val topicTags = listOf("technology", "programming", "ai", "business", "finance", "motivation", "comedy", "humor")

        val fetchedLists = coroutineScope {
            val localJob = async { remoteClient.fetchLocalStations(countryCode = localCountry, limit = 45) }
            val worldJobs = worldCountries.map { cc ->
                async { remoteClient.fetchTopForCountry(cc, limit = 4) }
            }
            val topicJobs = topicTags.map { tag ->
                async { remoteClient.fetchByTag(tag, limit = 10) }
            }
            (listOf(localJob) + worldJobs + topicJobs).awaitAll()
        }

        val merged = fetchedLists
            .flatMap { it.getOrDefault(emptyList()) }
            .distinctBy { it.streamUrl }

        if (merged.isEmpty()) {
            val err = fetchedLists.firstNotNullOfOrNull { it.exceptionOrNull() }
            return@withContext Result.failure(err ?: IllegalStateException("Offline: using local catalog"))
        }

        val existingFavs = stationDao.getFavoritesOnce().associateBy { it.id }
        val toInsert = merged.map { station ->
            val prev = existingFavs[station.id]
            StationEntity.fromDomain(
                if (prev != null) station.copy(
                    isFavorite = prev.isFavorite,
                    presetSlot = prev.presetSlot,
                    lastPlayedAt = prev.lastPlayedAt
                ) else station
            )
        }
        stationDao.upsertAll(toInsert)
        Result.success(toInsert.size)
    }

    suspend fun searchRemoteStations(
        query: String,
        bandFilter: RadioBand? = null,
        category: StationCategory = StationCategory.ALL
    ): Result<List<RadioStation>> {
        val countryCode = if (category == StationCategory.KENYA) "KE" else null
        val result = if (query.isBlank() && category.remoteTag != null) {
            remoteClient.fetchByTag(category.remoteTag, countryCode = countryCode, limit = 30)
        } else if (query.isBlank() && category == StationCategory.KENYA) {
            remoteClient.fetchLocalStations(countryCode = "KE", limit = 60)
        } else {
            remoteClient.searchStations(
                query = query,
                bandFilter = bandFilter,
                countryCode = countryCode,
                tag = category.remoteTag
            )
        }
        result.getOrNull()?.let { found ->
            if (found.isNotEmpty()) {
                val existingFavs = stationDao.getFavoritesOnce().associateBy { it.id }
                stationDao.upsertAll(found.map { s ->
                    val prev = existingFavs[s.id]
                    StationEntity.fromDomain(
                        if (prev != null) s.copy(isFavorite = prev.isFavorite, presetSlot = prev.presetSlot)
                        else s
                    )
                })
            }
        }
        return result
    }

    suspend fun addCustomStation(
        name: String,
        streamUrl: String,
        explicitBand: RadioBand? = null,
        explicitFrequency: Double? = null
    ): RadioStation {
        val classification = BandFrequencyClassifier.classify(name)
        val station = RadioStation(
            id = "custom-${UUID.randomUUID()}",
            name = name.trim(),
            streamUrl = streamUrl.trim(),
            band = explicitBand ?: classification.band,
            frequency = explicitFrequency ?: classification.frequency,
            isFavorite = true,
            isCustom = true
        )
        stationDao.upsert(StationEntity.fromDomain(station))
        return station
    }

    suspend fun toggleFavorite(station: RadioStation) {
        stationDao.setFavorite(station.id, !station.isFavorite)
    }

    suspend fun assignPreset(station: RadioStation, slot: Int) {
        stationDao.clearPresetSlot(slot)
        stationDao.assignPresetSlot(station.id, slot)
    }

    suspend fun markPlayed(stationId: String) {
        stationDao.markPlayed(stationId, System.currentTimeMillis())
    }

    suspend fun getStationById(id: String): RadioStation? = stationDao.getById(id)?.toDomain()

    suspend fun getFavoritesOnce(): List<RadioStation> =
        stationDao.getFavoritesOnce().map { it.toDomain() }

    suspend fun getBestOfflineAudioForStation(stationId: String): OfflineAudioItem? {
        val specific = offlineAudioDao.getLatestForStation(stationId)?.toDomain()
        if (specific != null && File(specific.filePath).exists()) return specific
        val fallback = offlineAudioDao.getAnyLatest()?.toDomain()
        return if (fallback != null && File(fallback.filePath).exists()) fallback else null
    }

    suspend fun registerOfflineAudio(
        station: RadioStation,
        file: File,
        durationSec: Long,
        isPermanentRecording: Boolean,
        maxCacheBytes: Long
    ): OfflineAudioItem {
        val entity = OfflineAudioEntity(
            stationId = station.id,
            stationName = station.name,
            band = station.band.name,
            filePath = file.absolutePath,
            sizeBytes = file.length(),
            durationSec = durationSec,
            createdAt = System.currentTimeMillis(),
            isPermanentRecording = isPermanentRecording
        )
        val id = offlineAudioDao.insert(entity)
        if (!isPermanentRecording) {
            enforceCacheQuota(maxCacheBytes)
        }
        return entity.copy(id = id).toDomain()
    }

    suspend fun enforceCacheQuota(maxCacheBytes: Long) = withContext(Dispatchers.IO) {
        val currentAuto = offlineAudioDao.getAutoCachedOldestFirst().map { it.toDomain() }
        val toEvict = CacheQuotaPolicy.selectItemsToEvict(currentAuto, maxCacheBytes)
        for (item in toEvict) {
            File(item.filePath).delete()
            offlineAudioDao.deleteById(item.id)
        }
    }

    suspend fun deleteOfflineItem(item: OfflineAudioItem) = withContext(Dispatchers.IO) {
        File(item.filePath).delete()
        offlineAudioDao.deleteById(item.id)
    }

    suspend fun clearAutoCache() = withContext(Dispatchers.IO) {
        val items = offlineAudioDao.getAutoCachedOldestFirst()
        items.forEach { File(it.filePath).delete() }
        offlineAudioDao.clearAutoCache()
    }

    suspend fun exportFavoritesJson(): String {
        val favs = getFavoritesOnce()
        return PlaylistBackupManager.exportToJson(favs)
    }

    suspend fun exportFavoritesM3u(): String {
        val favs = getFavoritesOnce()
        return PlaylistBackupManager.exportToM3u(favs)
    }

    suspend fun importBackupOrPlaylist(content: String): Result<Int> {
        val trimmed = content.trim()
        val parsed = if (trimmed.startsWith("{")) {
            PlaylistBackupManager.importFromJson(trimmed)
        } else {
            runCatching { PlaylistBackupManager.parseM3uOrPls(trimmed) }
        }
        return parsed.map { stations ->
            stationDao.upsertAll(stations.map { StationEntity.fromDomain(it) })
            stations.size
        }
    }

    suspend fun saveAlarm(alarm: RadioAlarm): Long {
        return alarmDao.upsert(
            AlarmEntity(
                id = alarm.id,
                hour = alarm.hour,
                minute = alarm.minute,
                stationId = alarm.stationId,
                stationName = alarm.stationName,
                enabled = alarm.enabled
            )
        )
    }

    suspend fun setAlarmEnabled(id: Long, enabled: Boolean) = alarmDao.setEnabled(id, enabled)

    suspend fun deleteAlarm(id: Long) = alarmDao.delete(id)
}
