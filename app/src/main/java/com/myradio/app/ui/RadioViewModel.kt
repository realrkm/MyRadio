package com.myradio.app.ui

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import com.myradio.app.MyRadioApplication
import com.myradio.app.audio.AudioOutputRouter
import com.myradio.app.audio.OutputDeviceSummary
import com.myradio.app.audio.RadioEqualizerController
import com.myradio.app.audio.StreamRecorderAndCacheManager
import com.myradio.app.data.model.AudioOutputMode
import com.myradio.app.data.model.EqualizerPreset
import com.myradio.app.data.model.OfflineAudioItem
import com.myradio.app.data.model.PlaybackSourceMode
import com.myradio.app.data.model.RadioAlarm
import com.myradio.app.data.model.RadioBand
import com.myradio.app.data.model.RadioStation
import com.myradio.app.data.model.StationCategory
import com.myradio.app.data.repository.UserPreferences
import com.myradio.app.sdr.SdrEngine
import com.myradio.app.sdr.SdrStatus
import com.myradio.app.worker.AlarmScheduler
import com.myradio.app.worker.AutoCacheWorker
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.abs

data class RadioUiState(
    val selectedBand: RadioBand = RadioBand.FM,
    val dialFrequency: Double = 98.4,
    val sourceMode: PlaybackSourceMode = PlaybackSourceMode.ONLINE_LIVE,
    val activeStation: RadioStation? = null,
    val activeOfflineItem: OfflineAudioItem? = null,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val isOnlineAvailable: Boolean = true,
    val nowPlayingMetadata: String = "",
    val statusBanner: String = "Earphone-free speaker playback ready",
    val isRecording: Boolean = false,
    val recordingElapsedSec: Long = 0L,
    val isRefreshingDirectory: Boolean = false,
    val searchQuery: String = "",
    val directoryBandFilter: RadioBand? = null,
    val directoryCategory: StationCategory = StationCategory.ALL,
    val sleepTimerRemainingSec: Long = 0L,
    val outputSummary: OutputDeviceSummary = OutputDeviceSummary(true, null, false),
    val eqBandLevelsMb: List<Int> = EqualizerPreset.STUDIO_FLAT.bandLevelsMb.toList(),
    val lastBackupExportText: String? = null
)

@androidx.annotation.OptIn(UnstableApi::class)
class RadioViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as MyRadioApplication
    private val repository = app.radioRepository
    private val prefsRepo = app.preferencesRepository
    private val audioRouter = AudioOutputRouter(application)
    private val eqController = RadioEqualizerController()
    private val streamRecorder = StreamRecorderAndCacheManager(application)
    val sdrEngine = SdrEngine(application, audioRouter, viewModelScope)

    private val connectivityManager =
        application.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    val preferences: StateFlow<UserPreferences> = prefsRepo.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserPreferences())

    val stations: StateFlow<List<RadioStation>> = repository.stationsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val favorites: StateFlow<List<RadioStation>> = repository.favoritesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val offlineAudio: StateFlow<List<OfflineAudioItem>> = repository.offlineAudioFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val alarms: StateFlow<List<RadioAlarm>> = repository.alarmsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val sdrStatus: StateFlow<SdrStatus> = sdrEngine.status

    private val _uiState = MutableStateFlow(RadioUiState())
    val uiState: StateFlow<RadioUiState> = _uiState.asStateFlow()

    private var recordingJob: Job? = null
    private var sleepTimerJob: Job? = null

    private val exoPlayer: ExoPlayer = ExoPlayer.Builder(application)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                .build(),
            true
        )
        .setHandleAudioBecomingNoisy(false)
        .build()

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            _uiState.update { it.copy(isOnlineAvailable = true) }
        }

        override fun onLost(network: Network) {
            val stillOnline = checkInternetAvailable()
            _uiState.update { it.copy(isOnlineAvailable = stillOnline) }
            if (!stillOnline && _uiState.value.sourceMode == PlaybackSourceMode.ONLINE_LIVE &&
                _uiState.value.isPlaying && preferences.value.autoFailoverToOffline
            ) {
                viewModelScope.launch {
                    failoverToOffline(_uiState.value.activeStation, "Connection dropped — switched to Smart Offline Cache")
                }
            }
        }
    }

    init {
        val online = checkInternetAvailable()
        _uiState.update {
            it.copy(
                isOnlineAvailable = online,
                outputSummary = audioRouter.inspectOutputs(),
                statusBanner = if (online) "Online • Speaker ready (no earphones needed)" else "Offline • Smart Offline & USB SDR ready"
            )
        }

        runCatching { connectivityManager.registerDefaultNetworkCallback(networkCallback) }

        exoPlayer.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                val buffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_READY) {
                    eqController.attachToSession(exoPlayer.audioSessionId)
                }
                _uiState.update { it.copy(isBuffering = buffering) }
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (_uiState.value.sourceMode != PlaybackSourceMode.OVER_THE_AIR_RF) {
                    _uiState.update { it.copy(isPlaying = isPlaying) }
                }
            }

            override fun onMediaMetadataChanged(mediaMetadata: MediaMetadata) {
                val title = mediaMetadata.title?.toString().orEmpty()
                val artist = mediaMetadata.artist?.toString().orEmpty()
                val combined = listOf(artist, title).filter { it.isNotBlank() }.joinToString(" — ")
                if (combined.isNotBlank()) {
                    _uiState.update { it.copy(nowPlayingMetadata = combined) }
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                if (_uiState.value.sourceMode == PlaybackSourceMode.ONLINE_LIVE &&
                    preferences.value.autoFailoverToOffline
                ) {
                    viewModelScope.launch {
                        failoverToOffline(
                            _uiState.value.activeStation,
                            "Stream unreachable — playing Smart Offline broadcast"
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isPlaying = false,
                            isBuffering = false,
                            statusBanner = "Playback error: ${error.errorCodeName}"
                        )
                    }
                }
            }
        })

        viewModelScope.launch {
            repository.initialize()
            val prefs = prefsRepo.preferencesFlow.first()
            applyOutputMode(prefs.preferredOutput)
            applyEqualizerPreset(prefs.equalizerPreset)
            _uiState.update {
                it.copy(
                    selectedBand = prefs.lastBand,
                    dialFrequency = if (prefs.lastBand == RadioBand.AM) prefs.lastAmFreq else prefs.lastFmFreq
                )
            }
            sdrEngine.setSquelch(prefs.squelchThreshold)
            sdrEngine.refreshUsbHardware()

            if (online) {
                refreshDirectory()
            }
        }
    }

    fun selectBand(band: RadioBand) {
        val targetFreq = when (band) {
            RadioBand.FM -> preferences.value.lastFmFreq
            RadioBand.AM -> preferences.value.lastAmFreq
            RadioBand.ONLINE -> 0.0
        }
        _uiState.update { it.copy(selectedBand = band, dialFrequency = targetFreq) }
        viewModelScope.launch { prefsRepo.setLastBandAndFrequency(band, targetFreq) }

        if (band == RadioBand.AM) {
            // Auto-assist voice clarity when switching to AM band
            applyEqualizerPreset(EqualizerPreset.AM_VOICE_CLARITY)
        }
        if (_uiState.value.sourceMode == PlaybackSourceMode.OVER_THE_AIR_RF && band != RadioBand.ONLINE) {
            sdrEngine.tune(band, targetFreq)
        }
    }

    fun scrubDialTo(frequency: Double) {
        val band = _uiState.value.selectedBand
        if (band == RadioBand.ONLINE) return
        val clamped = frequency.coerceIn(band.minFreq, band.maxFreq)
        val rounded = if (band == RadioBand.FM) {
            Math.round(clamped * 10.0) / 10.0
        } else {
            (Math.round(clamped / 10.0) * 10.0)
        }
        _uiState.update { it.copy(dialFrequency = rounded) }

        if (_uiState.value.sourceMode == PlaybackSourceMode.OVER_THE_AIR_RF) {
            sdrEngine.tune(band, rounded)
        } else {
            // Highlight nearest station matching this frequency if within tolerance
            val tolerance = if (band == RadioBand.FM) 0.25 else 25.0
            val match = stations.value.firstOrNull {
                it.band == band && it.frequency != null && abs(it.frequency - rounded) <= tolerance
            }
            if (match != null && match.id != _uiState.value.activeStation?.id) {
                playStation(match)
            }
        }
    }

    fun stepFrequency(direction: Int) {
        val band = _uiState.value.selectedBand
        if (band == RadioBand.ONLINE) return
        scrubDialTo(_uiState.value.dialFrequency + (band.step * direction))
    }

    fun playStation(station: RadioStation) {
        sdrEngine.stop()
        val freq = station.frequency ?: _uiState.value.dialFrequency
        _uiState.update {
            it.copy(
                selectedBand = station.band,
                dialFrequency = if (station.band != RadioBand.ONLINE && station.frequency != null) station.frequency else it.dialFrequency,
                activeStation = station,
                activeOfflineItem = null,
                nowPlayingMetadata = ""
            )
        }
        viewModelScope.launch {
            repository.markPlayed(station.id)
            prefsRepo.setLastBandAndFrequency(station.band, station.frequency)

            val online = checkInternetAvailable()
            if (!online) {
                failoverToOffline(station, "Offline — tuned into cached broadcast for ${station.name}")
                return@launch
            }

            audioRouter.applyToExoPlayer(exoPlayer, preferences.value.preferredOutput)
            exoPlayer.volume = 1f
            exoPlayer.setMediaItem(MediaItem.fromUri(Uri.parse(station.streamUrl)))
            exoPlayer.prepare()
            exoPlayer.play()

            _uiState.update {
                it.copy(
                    sourceMode = PlaybackSourceMode.ONLINE_LIVE,
                    isPlaying = true,
                    statusBanner = "Live ${station.band.label} • ${station.name} (${preferences.value.preferredOutput.label})"
                )
            }
        }
    }

    fun playOfflineItem(item: OfflineAudioItem) {
        sdrEngine.stop()
        val file = File(item.filePath)
        if (!file.exists()) {
            _uiState.update { it.copy(statusBanner = "Offline audio file no longer exists on disk") }
            return
        }
        audioRouter.applyToExoPlayer(exoPlayer, preferences.value.preferredOutput)
        exoPlayer.volume = 1f
        exoPlayer.setMediaItem(MediaItem.fromUri(Uri.fromFile(file)))
        exoPlayer.repeatMode = Player.REPEAT_MODE_ONE
        exoPlayer.prepare()
        exoPlayer.play()

        _uiState.update {
            it.copy(
                sourceMode = PlaybackSourceMode.SMART_OFFLINE,
                activeOfflineItem = item,
                isPlaying = true,
                nowPlayingMetadata = if (item.isPermanentRecording) "Saved Recording" else "Smart Offline Rolling Cache",
                statusBanner = "Offline Playback • ${item.stationName} (No internet or earphones needed)"
            )
        }
    }

    private suspend fun failoverToOffline(station: RadioStation?, banner: String) {
        val offline = repository.getBestOfflineAudioForStation(station?.id.orEmpty())
        if (offline != null) {
            playOfflineItem(offline)
            _uiState.update { it.copy(statusBanner = banner) }
        } else {
            exoPlayer.stop()
            _uiState.update {
                it.copy(
                    sourceMode = PlaybackSourceMode.SMART_OFFLINE,
                    isPlaying = false,
                    statusBanner = "No cached audio yet. Connect Wi-Fi to cache favorites or plug in USB-C SDR."
                )
            }
        }
    }

    fun togglePlayPause() {
        if (_uiState.value.sourceMode == PlaybackSourceMode.OVER_THE_AIR_RF) {
            if (sdrStatus.value.isReceiving) {
                sdrEngine.stop()
                _uiState.update { it.copy(isPlaying = false, statusBanner = "Over-the-Air SDR paused") }
            } else {
                connectSdrUsbOrTcp()
            }
            return
        }

        if (exoPlayer.isPlaying) {
            exoPlayer.pause()
            _uiState.update { it.copy(isPlaying = false) }
        } else if (exoPlayer.mediaItemCount > 0) {
            exoPlayer.play()
            _uiState.update { it.copy(isPlaying = true) }
        } else {
            val first = favorites.value.firstOrNull() ?: stations.value.firstOrNull()
            if (first != null) playStation(first)
        }
    }

    fun switchSourceMode(mode: PlaybackSourceMode) {
        when (mode) {
            PlaybackSourceMode.ONLINE_LIVE -> {
                sdrEngine.stop()
                exoPlayer.repeatMode = Player.REPEAT_MODE_OFF
                val target = _uiState.value.activeStation ?: favorites.value.firstOrNull() ?: stations.value.firstOrNull()
                if (target != null) playStation(target)
                else _uiState.update { it.copy(sourceMode = mode) }
            }
            PlaybackSourceMode.SMART_OFFLINE -> {
                sdrEngine.stop()
                viewModelScope.launch {
                    failoverToOffline(_uiState.value.activeStation, "Smart Offline Mode active")
                }
            }
            PlaybackSourceMode.OVER_THE_AIR_RF -> {
                exoPlayer.pause()
                val band = if (_uiState.value.selectedBand == RadioBand.ONLINE) RadioBand.FM else _uiState.value.selectedBand
                val freq = if (band == RadioBand.AM) preferences.value.lastAmFreq else preferences.value.lastFmFreq
                _uiState.update {
                    it.copy(
                        selectedBand = band,
                        dialFrequency = freq,
                        sourceMode = PlaybackSourceMode.OVER_THE_AIR_RF
                    )
                }
                connectSdrUsbOrTcp()
            }
        }
    }

    fun connectSdrUsbOrTcp() {
        exoPlayer.pause()
        val band = if (_uiState.value.selectedBand == RadioBand.ONLINE) RadioBand.FM else _uiState.value.selectedBand
        val freq = _uiState.value.dialFrequency.takeIf { it > 0 } ?: band.minFreq
        sdrEngine.setAudioOutputMode(preferences.value.preferredOutput)
        val usbDevice = sdrEngine.refreshUsbHardware()
        if (usbDevice != null) {
            sdrEngine.requestUsbPermissionAndConnect(band, freq)
        } else {
            val prefs = preferences.value
            sdrEngine.connectRtlTcp(prefs.rtlTcpHost, prefs.rtlTcpPort, band, freq)
        }
        _uiState.update { it.copy(sourceMode = PlaybackSourceMode.OVER_THE_AIR_RF, isPlaying = true) }
    }

    fun connectSdrRtlTcp(host: String, port: Int) {
        exoPlayer.pause()
        viewModelScope.launch { prefsRepo.setRtlTcpConfig(host, port) }
        val band = if (_uiState.value.selectedBand == RadioBand.ONLINE) RadioBand.FM else _uiState.value.selectedBand
        val freq = _uiState.value.dialFrequency.takeIf { it > 0 } ?: band.minFreq
        sdrEngine.setAudioOutputMode(preferences.value.preferredOutput)
        sdrEngine.connectRtlTcp(host, port, band, freq)
        _uiState.update { it.copy(sourceMode = PlaybackSourceMode.OVER_THE_AIR_RF, isPlaying = true) }
    }

    fun toggleLiveRecording() {
        if (_uiState.value.isRecording) {
            recordingJob?.cancel()
            recordingJob = null
            _uiState.update { it.copy(isRecording = false, recordingElapsedSec = 0L) }
            return
        }

        val station = _uiState.value.activeStation ?: return
        if (!checkInternetAvailable()) {
            _uiState.update { it.copy(statusBanner = "Connect to internet to record a live stream") }
            return
        }

        _uiState.update {
            it.copy(
                isRecording = true,
                recordingElapsedSec = 0L,
                statusBanner = "Recording ${station.name} to Offline Vault..."
            )
        }

        recordingJob = viewModelScope.launch {
            val result = streamRecorder.captureStream(
                station = station,
                isPermanentRecording = true,
                maxDurationSec = 3600L,
                maxBytes = 128L * 1024L * 1024L,
                onProgressSec = { sec ->
                    _uiState.update { it.copy(recordingElapsedSec = sec) }
                }
            )
            result.onSuccess { captured ->
                val maxCacheBytes = preferences.value.maxCacheMb.toLong() * 1024L * 1024L
                repository.registerOfflineAudio(
                    station = station,
                    file = captured.file,
                    durationSec = captured.durationSec,
                    isPermanentRecording = true,
                    maxCacheBytes = maxCacheBytes
                )
                _uiState.update {
                    it.copy(
                        isRecording = false,
                        recordingElapsedSec = 0L,
                        statusBanner = "Saved ${captured.durationSec}s recording of ${station.name}"
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isRecording = false,
                        recordingElapsedSec = 0L,
                        statusBanner = "Recording stopped: ${err.message}"
                    )
                }
            }
        }
    }

    fun cacheStationNow(station: RadioStation) {
        viewModelScope.launch {
            if (!checkInternetAvailable()) {
                _uiState.update { it.copy(statusBanner = "Cannot cache while offline") }
                return@launch
            }
            _uiState.update { it.copy(statusBanner = "Caching 20s offline snapshot of ${station.name}...") }
            val result = streamRecorder.captureStream(
                station = station,
                isPermanentRecording = false,
                maxDurationSec = 20L,
                maxBytes = 2L * 1024L * 1024L
            )
            result.onSuccess { captured ->
                repository.registerOfflineAudio(
                    station = station,
                    file = captured.file,
                    durationSec = captured.durationSec,
                    isPermanentRecording = false,
                    maxCacheBytes = preferences.value.maxCacheMb.toLong() * 1024L * 1024L
                )
                _uiState.update { it.copy(statusBanner = "Cached ${station.name} for offline playback") }
            }.onFailure { err ->
                _uiState.update { it.copy(statusBanner = "Cache failed for ${station.name}: ${err.message}") }
            }
        }
    }

    fun refreshDirectory() {
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshingDirectory = true) }
            val res = repository.refreshLocalDirectory()
            _uiState.update {
                it.copy(
                    isRefreshingDirectory = false,
                    statusBanner = res.fold(
                        onSuccess = { count -> "Synced $count live FM, AM & Online stations" },
                        onFailure = { "Offline mode — showing saved & starter stations" }
                    )
                )
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun updateDirectoryBandFilter(band: RadioBand?) {
        _uiState.update { it.copy(directoryBandFilter = band) }
    }

    fun updateDirectoryCategory(category: StationCategory) {
        _uiState.update { it.copy(directoryCategory = category) }
        if (checkInternetAvailable() && (category.remoteTag != null || category == StationCategory.KENYA)) {
            viewModelScope.launch {
                repository.searchRemoteStations(
                    query = _uiState.value.searchQuery,
                    bandFilter = _uiState.value.directoryBandFilter,
                    category = category
                )
            }
        }
    }

    fun executeRemoteSearch() {
        val query = _uiState.value.searchQuery
        val band = _uiState.value.directoryBandFilter
        val category = _uiState.value.directoryCategory
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshingDirectory = true) }
            val res = repository.searchRemoteStations(query, band, category)
            _uiState.update {
                it.copy(
                    isRefreshingDirectory = false,
                    statusBanner = res.fold(
                        onSuccess = { list -> "Found ${list.size} stations" },
                        onFailure = { "Showing local matches (offline)" }
                    )
                )
            }
        }
    }

    fun addCustomStation(name: String, url: String, band: RadioBand, frequency: Double?) {
        viewModelScope.launch {
            val added = repository.addCustomStation(name, url, band, frequency)
            playStation(added)
        }
    }

    fun toggleFavorite(station: RadioStation) {
        viewModelScope.launch { repository.toggleFavorite(station) }
    }

    fun assignPreset(station: RadioStation, slot: Int) {
        viewModelScope.launch {
            repository.assignPreset(station, slot)
            _uiState.update { it.copy(statusBanner = "Pinned ${station.name} to Preset #$slot") }
        }
    }

    fun applyOutputMode(mode: AudioOutputMode) {
        audioRouter.applyToExoPlayer(exoPlayer, mode)
        sdrEngine.setAudioOutputMode(mode)
        viewModelScope.launch { prefsRepo.setPreferredOutput(mode) }
        _uiState.update {
            it.copy(
                outputSummary = audioRouter.inspectOutputs(),
                statusBanner = "Audio routed to ${mode.label} (no earphones required)"
            )
        }
    }

    fun applyEqualizerPreset(preset: EqualizerPreset) {
        eqController.applyPreset(preset)
        viewModelScope.launch { prefsRepo.setEqualizerPreset(preset) }
        _uiState.update { it.copy(eqBandLevelsMb = eqController.currentBandLevels()) }
    }

    fun setEqualizerBand(bandIndex: Int, levelMb: Int) {
        eqController.setBandLevel(bandIndex, levelMb)
        _uiState.update { it.copy(eqBandLevelsMb = eqController.currentBandLevels()) }
    }

    fun setSleepTimerMinutes(minutes: Int) {
        sleepTimerJob?.cancel()
        if (minutes <= 0) {
            exoPlayer.volume = 1f
            _uiState.update { it.copy(sleepTimerRemainingSec = 0L, statusBanner = "Sleep timer cancelled") }
            return
        }
        var remaining = minutes * 60L
        _uiState.update { it.copy(sleepTimerRemainingSec = remaining, statusBanner = "Sleep timer set for $minutes min") }
        sleepTimerJob = viewModelScope.launch {
            while (isActive && remaining > 0) {
                delay(1000L)
                remaining--
                if (remaining in 1..10) {
                    exoPlayer.volume = remaining / 10f
                }
                _uiState.update { it.copy(sleepTimerRemainingSec = remaining) }
            }
            exoPlayer.pause()
            sdrEngine.stop()
            exoPlayer.volume = 1f
            _uiState.update { it.copy(isPlaying = false, sleepTimerRemainingSec = 0L, statusBanner = "Sleep timer paused radio") }
        }
    }

    fun addOrUpdateAlarm(hour: Int, minute: Int, station: RadioStation) {
        viewModelScope.launch {
            val id = repository.saveAlarm(
                RadioAlarm(hour = hour, minute = minute, stationId = station.id, stationName = station.name, enabled = true)
            )
            AlarmScheduler.scheduleAlarm(
                app,
                RadioAlarm(id = id, hour = hour, minute = minute, stationId = station.id, stationName = station.name, enabled = true)
            )
            _uiState.update {
                it.copy(statusBanner = String.format("Wake-up alarm set for %02d:%02d (%s)", hour, minute, station.name))
            }
        }
    }

    fun toggleAlarm(alarm: RadioAlarm) {
        viewModelScope.launch {
            val updated = alarm.copy(enabled = !alarm.enabled)
            repository.setAlarmEnabled(alarm.id, updated.enabled)
            AlarmScheduler.scheduleAlarm(app, updated)
        }
    }

    fun deleteAlarm(alarm: RadioAlarm) {
        viewModelScope.launch {
            AlarmScheduler.cancelAlarm(app, alarm)
            repository.deleteAlarm(alarm.id)
        }
    }

    fun handleAlarmLaunch(stationId: String) {
        if (stationId.isBlank()) return
        viewModelScope.launch {
            val station = repository.getStationById(stationId)
                ?: favorites.value.firstOrNull()
                ?: stations.value.firstOrNull()
            if (station != null) {
                applyOutputMode(AudioOutputMode.SPEAKER)
                playStation(station)
            }
        }
    }

    fun deleteOfflineItem(item: OfflineAudioItem) {
        viewModelScope.launch { repository.deleteOfflineItem(item) }
    }

    fun clearAutoCache() {
        viewModelScope.launch {
            repository.clearAutoCache()
            _uiState.update { it.copy(statusBanner = "Auto-cached files cleared (recordings preserved)") }
        }
    }

    fun setDarkTheme(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setDarkTheme(enabled) }
    }

    fun setWifiOnlyAutoCache(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setWifiOnlyAutoCache(enabled)
            AutoCacheWorker.schedule(app, enabled)
        }
    }

    fun setMaxCacheMb(mb: Int) {
        viewModelScope.launch {
            prefsRepo.setMaxCacheMb(mb)
            repository.enforceCacheQuota(mb.toLong() * 1024L * 1024L)
        }
    }

    fun setSquelch(level: Int) {
        sdrEngine.setSquelch(level)
        viewModelScope.launch { prefsRepo.setSquelchThreshold(level) }
    }

    fun exportBackup(asM3u: Boolean) {
        viewModelScope.launch {
            val text = if (asM3u) repository.exportFavoritesM3u() else repository.exportFavoritesJson()
            _uiState.update {
                it.copy(
                    lastBackupExportText = text,
                    statusBanner = if (asM3u) "Exported M3U playlist backup" else "Exported JSON favorites backup"
                )
            }
        }
    }

    fun importBackup(content: String) {
        viewModelScope.launch {
            val res = repository.importBackupOrPlaylist(content)
            _uiState.update { state ->
                state.copy(
                    statusBanner = res.fold(
                        onSuccess = { count -> "Imported $count radio stations" },
                        onFailure = { err -> "Import failed: ${err.message}" }
                    )
                )
            }
        }
    }

    private fun checkInternetAvailable(): Boolean {
        val active = connectivityManager.activeNetwork ?: return false
        val caps = connectivityManager.getNetworkCapabilities(active) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    override fun onCleared() {
        runCatching { connectivityManager.unregisterNetworkCallback(networkCallback) }
        recordingJob?.cancel()
        sleepTimerJob?.cancel()
        sdrEngine.stop()
        eqController.release()
        exoPlayer.release()
        super.onCleared()
    }
}
