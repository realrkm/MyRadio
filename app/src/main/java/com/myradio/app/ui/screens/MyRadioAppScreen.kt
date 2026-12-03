package com.myradio.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SettingsInputAntenna
import androidx.compose.material.icons.filled.SpeakerPhone
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.myradio.app.data.model.OfflineAudioItem
import com.myradio.app.data.model.PlaybackSourceMode
import com.myradio.app.data.model.RadioBand
import com.myradio.app.data.model.RadioStation
import com.myradio.app.data.model.StationCategory
import com.myradio.app.ui.RadioUiState
import com.myradio.app.ui.RadioViewModel
import com.myradio.app.ui.components.AddCustomStationDialog
import com.myradio.app.ui.components.EqualizerDialog
import com.myradio.app.ui.components.ImportBackupDialog
import com.myradio.app.ui.components.SleepAndAlarmDialog
import com.myradio.app.ui.components.SpeakerOutputDialog
import com.myradio.app.ui.components.TactileFrequencyDial
import com.myradio.app.ui.theme.AmberDialGlow
import com.myradio.app.ui.theme.EmeraldSignal
import com.myradio.app.ui.theme.LiveCrimson

@Composable
fun MyRadioAppScreen(viewModel: RadioViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val prefs by viewModel.preferences.collectAsState()
    val stations by viewModel.stations.collectAsState()
    val favorites by viewModel.favorites.collectAsState()
    val offlineAudio by viewModel.offlineAudio.collectAsState()
    val alarms by viewModel.alarms.collectAsState()
    val sdrStatus by viewModel.sdrStatus.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) }
    var showSpeakerDialog by remember { mutableStateOf(false) }
    var showEqDialog by remember { mutableStateOf(false) }
    var showSleepAlarmDialog by remember { mutableStateOf(false) }
    var showAddStationDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }

    Scaffold(
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.Radio, contentDescription = "Tuner") },
                    label = { Text("Tuner") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.Search, contentDescription = "Stations") },
                    label = { Text("Stations") }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Default.Folder, contentDescription = "Offline Vault") },
                    label = { Text("Offline") }
                )
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    icon = { Icon(Icons.Default.SettingsInputAntenna, contentDescription = "SDR & Settings") },
                    label = { Text("SDR / Setup") }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                0 -> TunerHomeTab(
                    uiState = uiState,
                    preferredOutputLabel = prefs.preferredOutput.label,
                    stations = stations,
                    favorites = favorites,
                    sdrSignal = sdrStatus.signalStrength,
                    onSelectBand = viewModel::selectBand,
                    onSwitchSource = viewModel::switchSourceMode,
                    onScrubDial = viewModel::scrubDialTo,
                    onStepFreq = viewModel::stepFrequency,
                    onTogglePlay = viewModel::togglePlayPause,
                    onToggleRecord = viewModel::toggleLiveRecording,
                    onToggleFavorite = { uiState.activeStation?.let(viewModel::toggleFavorite) },
                    onPlayStation = viewModel::playStation,
                    onCacheNow = { uiState.activeStation?.let(viewModel::cacheStationNow) },
                    onOpenSpeaker = { showSpeakerDialog = true },
                    onOpenEq = { showEqDialog = true },
                    onOpenSleepAlarm = { showSleepAlarmDialog = true }
                )
                1 -> StationDirectoryTab(
                    uiState = uiState,
                    stations = stations,
                    onQueryChange = viewModel::updateSearchQuery,
                    onSearchRemote = viewModel::executeRemoteSearch,
                    onBandFilterChange = viewModel::updateDirectoryBandFilter,
                    onCategoryChange = viewModel::updateDirectoryCategory,
                    onRefresh = viewModel::refreshDirectory,
                    onOpenAddCustom = { showAddStationDialog = true },
                    onPlay = {
                        viewModel.playStation(it)
                        selectedTab = 0
                    },
                    onToggleFav = viewModel::toggleFavorite,
                    onCacheStation = viewModel::cacheStationNow
                )
                2 -> OfflineVaultTab(
                    items = offlineAudio,
                    wifiOnly = prefs.wifiOnlyAutoCache,
                    maxCacheMb = prefs.maxCacheMb,
                    onPlayItem = {
                        viewModel.playOfflineItem(it)
                        selectedTab = 0
                    },
                    onDeleteItem = viewModel::deleteOfflineItem,
                    onClearAutoCache = viewModel::clearAutoCache
                )
                3 -> SdrAndSettingsTab(
                    viewModel = viewModel,
                    onOpenImportExport = { showImportDialog = true }
                )
            }
        }
    }

    if (showSpeakerDialog) {
        SpeakerOutputDialog(
            currentMode = prefs.preferredOutput,
            summary = uiState.outputSummary,
            onSelect = viewModel::applyOutputMode,
            onDismiss = { showSpeakerDialog = false }
        )
    }

    if (showEqDialog) {
        EqualizerDialog(
            currentPreset = prefs.equalizerPreset,
            bandLevelsMb = uiState.eqBandLevelsMb,
            onSelectPreset = viewModel::applyEqualizerPreset,
            onBandChange = viewModel::setEqualizerBand,
            onDismiss = { showEqDialog = false }
        )
    }

    if (showSleepAlarmDialog) {
        SleepAndAlarmDialog(
            sleepRemainingSec = uiState.sleepTimerRemainingSec,
            alarms = alarms,
            activeStation = uiState.activeStation ?: favorites.firstOrNull(),
            onSetSleepMinutes = viewModel::setSleepTimerMinutes,
            onAddAlarm = viewModel::addOrUpdateAlarm,
            onToggleAlarm = viewModel::toggleAlarm,
            onDeleteAlarm = viewModel::deleteAlarm,
            onDismiss = { showSleepAlarmDialog = false }
        )
    }

    if (showAddStationDialog) {
        AddCustomStationDialog(
            onAdd = viewModel::addCustomStation,
            onDismiss = { showAddStationDialog = false }
        )
    }

    if (showImportDialog) {
        ImportBackupDialog(
            exportedPreview = uiState.lastBackupExportText,
            onImport = viewModel::importBackup,
            onDismiss = { showImportDialog = false }
        )
    }
}

@Composable
private fun TunerHomeTab(
    uiState: RadioUiState,
    preferredOutputLabel: String,
    stations: List<RadioStation>,
    favorites: List<RadioStation>,
    sdrSignal: Int,
    onSelectBand: (RadioBand) -> Unit,
    onSwitchSource: (PlaybackSourceMode) -> Unit,
    onScrubDial: (Double) -> Unit,
    onStepFreq: (Int) -> Unit,
    onTogglePlay: () -> Unit,
    onToggleRecord: () -> Unit,
    onToggleFavorite: () -> Unit,
    onPlayStation: (RadioStation) -> Unit,
    onCacheNow: () -> Unit,
    onOpenSpeaker: () -> Unit,
    onOpenEq: () -> Unit,
    onOpenSleepAlarm: () -> Unit
) {
    val markers = remember(stations, uiState.selectedBand) {
        stations.filter { it.band == uiState.selectedBand && it.frequency != null }
            .mapNotNull { it.frequency }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header + Connectivity indicator
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    "MyRadio",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = AmberDialGlow
                )
                Text(
                    "Earphone-Free FM • AM • Online",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (uiState.isOnlineAvailable) EmeraldSignal.copy(alpha = 0.18f)
                        else AmberDialGlow.copy(alpha = 0.2f)
                    )
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    text = if (uiState.isOnlineAvailable) "● ONLINE" else "● OFFLINE READY",
                    color = if (uiState.isOnlineAvailable) EmeraldSignal else AmberDialGlow,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Source Mode Switcher Pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            PlaybackSourceMode.entries.forEach { mode ->
                FilterChip(
                    selected = uiState.sourceMode == mode,
                    onClick = { onSwitchSource(mode) },
                    label = { Text(mode.shortLabel, fontSize = 11.sp, maxLines = 1) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Main Studio Console Card
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Band Selector
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RadioBand.entries.forEach { band ->
                        FilterChip(
                            selected = uiState.selectedBand == band,
                            onClick = { onSelectBand(band) },
                            label = {
                                Text(
                                    text = band.label,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        )
                    }
                }

                // Frequency Readout
                val bigReadout = when (uiState.selectedBand) {
                    RadioBand.FM -> String.format("%.1f", uiState.dialFrequency)
                    RadioBand.AM -> String.format("%.0f", uiState.dialFrequency)
                    RadioBand.ONLINE -> "LIVE"
                }
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = bigReadout,
                        fontSize = 52.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Monospace,
                        color = AmberDialGlow
                    )
                    if (uiState.selectedBand != RadioBand.ONLINE) {
                        Text(
                            text = " ${uiState.selectedBand.unit}",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 10.dp)
                        )
                    }
                }

                // Station Name & Metadata
                Text(
                    text = when (uiState.sourceMode) {
                        PlaybackSourceMode.SMART_OFFLINE -> uiState.activeOfflineItem?.stationName
                            ?: uiState.activeStation?.name ?: "Smart Offline Radio"
                        PlaybackSourceMode.OVER_THE_AIR_RF -> "Over-the-Air ${uiState.selectedBand.label} Tuner"
                        PlaybackSourceMode.ONLINE_LIVE -> uiState.activeStation?.name ?: "Select or scrub to a station"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (uiState.nowPlayingMetadata.isNotBlank()) {
                    Text(
                        text = uiState.nowPlayingMetadata,
                        style = MaterialTheme.typography.bodySmall,
                        color = EmeraldSignal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (uiState.sourceMode == PlaybackSourceMode.OVER_THE_AIR_RF) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("RF Signal", style = MaterialTheme.typography.labelSmall)
                        LinearProgressIndicator(
                            progress = { (sdrSignal / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier.weight(1f),
                            color = EmeraldSignal
                        )
                        Text("$sdrSignal%", style = MaterialTheme.typography.labelSmall)
                    }
                }

                // Tactile Frequency Dial
                TactileFrequencyDial(
                    band = uiState.selectedBand,
                    frequency = uiState.dialFrequency,
                    stationMarkers = markers,
                    onFrequencyChange = onScrubDial
                )

                // Fine Tuning & Play Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { onStepFreq(-1) }) {
                        Text("−", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    }

                    IconButton(onClick = onToggleRecord) {
                        Icon(
                            imageVector = if (uiState.isRecording) Icons.Default.Stop else Icons.Default.FiberManualRecord,
                            contentDescription = "Record",
                            tint = if (uiState.isRecording) LiveCrimson else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    FilledIconButton(
                        onClick = onTogglePlay,
                        modifier = Modifier.size(66.dp),
                        shape = CircleShape,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = AmberDialGlow,
                            contentColor = Color(0xFF14110A)
                        )
                    ) {
                        if (uiState.isBuffering) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(28.dp),
                                color = Color(0xFF14110A),
                                strokeWidth = 3.dp
                            )
                        } else {
                            Icon(
                                imageVector = if (uiState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = "Play/Pause",
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }

                    IconButton(onClick = onToggleFavorite) {
                        val isFav = uiState.activeStation?.isFavorite == true
                        Icon(
                            imageVector = if (isFav) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = if (isFav) AmberDialGlow else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    IconButton(onClick = { onStepFreq(1) }) {
                        Text("+", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    }
                }

                if (uiState.isRecording) {
                    Text(
                        text = "● REC ${uiState.recordingElapsedSec / 60}:${String.format("%02d", uiState.recordingElapsedSec % 60)}",
                        color = LiveCrimson,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }

                Text(
                    text = uiState.statusBanner,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2
                )
            }
        }

        // Utility Action Strip (Speaker / EQ / Sleep & Alarm / Cache Now)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AssistChip(
                onClick = onOpenSpeaker,
                label = { Text(preferredOutputLabel.substringBefore(" "), fontSize = 11.sp) },
                leadingIcon = { Icon(Icons.Default.SpeakerPhone, null, Modifier.size(16.dp)) },
                modifier = Modifier.weight(1f)
            )
            AssistChip(
                onClick = onOpenEq,
                label = { Text("EQ", fontSize = 11.sp) },
                leadingIcon = { Icon(Icons.Default.Equalizer, null, Modifier.size(16.dp)) },
                modifier = Modifier.weight(0.8f)
            )
            AssistChip(
                onClick = onOpenSleepAlarm,
                label = { Text("Timer", fontSize = 11.sp) },
                leadingIcon = { Icon(Icons.Default.Alarm, null, Modifier.size(16.dp)) },
                modifier = Modifier.weight(0.95f)
            )
            AssistChip(
                onClick = onCacheNow,
                label = { Text("Cache", fontSize = 11.sp) },
                leadingIcon = { Icon(Icons.Default.CloudDownload, null, Modifier.size(16.dp)) },
                modifier = Modifier.weight(0.95f)
            )
        }

        // Quick Presets Strip
        Text("Favorite Presets", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        val presetList = favorites.take(6)
        if (presetList.isEmpty()) {
            Text(
                "Tap the heart icon on any station to pin it here and auto-cache it on Wi-Fi.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                presetList.chunked(2).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowItems.forEach { station ->
                            val isSelected = station.id == uiState.activeStation?.id
                            Card(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onPlayStation(station) },
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = station.formattedFrequency(),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = AmberDialGlow,
                                        fontFamily = FontFamily.Monospace
                                    )
                                    Text(
                                        text = station.name,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        if (rowItems.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun StationDirectoryTab(
    uiState: RadioUiState,
    stations: List<RadioStation>,
    onQueryChange: (String) -> Unit,
    onSearchRemote: () -> Unit,
    onBandFilterChange: (RadioBand?) -> Unit,
    onCategoryChange: (StationCategory) -> Unit,
    onRefresh: () -> Unit,
    onOpenAddCustom: () -> Unit,
    onPlay: (RadioStation) -> Unit,
    onToggleFav: (RadioStation) -> Unit,
    onCacheStation: (RadioStation) -> Unit
) {
    val filtered = remember(stations, uiState.searchQuery, uiState.directoryBandFilter, uiState.directoryCategory) {
        stations.filter { s ->
            val matchesBand = uiState.directoryBandFilter == null || s.band == uiState.directoryBandFilter
            val matchesCategory = uiState.directoryCategory.matches(s)
            val q = uiState.searchQuery.trim()
            val matchesQuery = q.isBlank() ||
                s.name.contains(q, ignoreCase = true) ||
                s.country.contains(q, ignoreCase = true) ||
                s.tags.contains(q, ignoreCase = true)
            matchesBand && matchesCategory && matchesQuery
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = onQueryChange,
                placeholder = { Text("Search Kenya, AI, coding, business...") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onSearchRemote) {
                Icon(Icons.Default.Search, contentDescription = "Search Global Radio Browser")
            }
            IconButton(onClick = onRefresh) {
                Icon(Icons.Default.Refresh, contentDescription = "Sync Live Stations")
            }
            IconButton(onClick = onOpenAddCustom) {
                Icon(Icons.Default.Add, contentDescription = "Add Custom URL")
            }
        }

        // Region & Topic Category Filter Chips
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(StationCategory.entries) { category ->
                FilterChip(
                    selected = uiState.directoryCategory == category,
                    onClick = { onCategoryChange(category) },
                    label = { Text(category.label) }
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = uiState.directoryBandFilter == null,
                onClick = { onBandFilterChange(null) },
                label = { Text("All (${filtered.size})") }
            )
            RadioBand.entries.forEach { band ->
                FilterChip(
                    selected = uiState.directoryBandFilter == band,
                    onClick = { onBandFilterChange(band) },
                    label = { Text(band.label) }
                )
            }
        }

        if (uiState.isRefreshingDirectory) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = AmberDialGlow)
        }

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            items(filtered, key = { it.id }) { station ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onPlay(station) },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = station.formattedFrequency(),
                                    color = AmberDialGlow,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                                Text(
                                    text = station.name,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = listOf(station.country, "${station.codec} ${station.bitrateKbps}k", station.tags)
                                    .filter { it.isNotBlank() }
                                    .joinToString(" • "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = { onCacheStation(station) }) {
                            Icon(Icons.Default.CloudDownload, contentDescription = "Cache Offline")
                        }
                        IconButton(onClick = { onToggleFav(station) }) {
                            Icon(
                                imageVector = if (station.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = "Favorite",
                                tint = if (station.isFavorite) AmberDialGlow else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OfflineVaultTab(
    items: List<OfflineAudioItem>,
    wifiOnly: Boolean,
    maxCacheMb: Int,
    onPlayItem: (OfflineAudioItem) -> Unit,
    onDeleteItem: (OfflineAudioItem) -> Unit,
    onClearAutoCache: () -> Unit
) {
    val autoCacheBytes = items.filter { !it.isPermanentRecording }.sumOf { it.sizeBytes }
    val autoCacheMb = autoCacheBytes / (1024.0 * 1024.0)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Smart Offline Radio Vault", fontWeight = FontWeight.Bold, color = EmeraldSignal)
                Text(
                    "Auto-cache: ${String.format("%.1f", autoCacheMb)} MB / $maxCacheMb MB cap (${if (wifiOnly) "Wi-Fi only" else "Wi-Fi + Cellular"}). Plays over speaker with zero internet or earphones.",
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedButton(onClick = onClearAutoCache) {
                    Text("Clear Auto-Cache (Keep Recordings)")
                }
            }
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(items, key = { it.id }) { item ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onPlayItem(item) },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (item.isPermanentRecording) "● RECORDING • ${item.band.label}"
                                else "● AUTO-CACHED • ${item.band.label}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (item.isPermanentRecording) LiveCrimson else EmeraldSignal
                            )
                            Text(item.stationName, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${item.durationSec}s • ${item.sizeBytes / 1024} KB",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onPlayItem(item) }) {
                            Icon(Icons.Default.PlayArrow, contentDescription = "Play Offline", tint = AmberDialGlow)
                        }
                        IconButton(onClick = { onDeleteItem(item) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SdrAndSettingsTab(
    viewModel: RadioViewModel,
    onOpenImportExport: () -> Unit
) {
    val prefs by viewModel.preferences.collectAsState()
    val sdrStatus by viewModel.sdrStatus.collectAsState()

    var tcpHost by remember(prefs.rtlTcpHost) { mutableStateOf(prefs.rtlTcpHost) }
    var tcpPort by remember(prefs.rtlTcpPort) { mutableStateOf(prefs.rtlTcpPort.toString()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // USB-C & rtl_tcp SDR Hardware Card
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Usb, contentDescription = null, tint = AmberDialGlow)
                    Text("Off-Grid USB-C RTL-SDR & rtl_tcp Tuner", fontWeight = FontWeight.Bold)
                }
                Text(
                    sdrStatus.statusMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { viewModel.connectSdrUsbOrTcp() },
                        colors = ButtonDefaults.buttonColors(containerColor = AmberDialGlow, contentColor = Color(0xFF14110A)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (sdrStatus.isUsbHardwareDetected) "Connect USB-C SDR" else "Scan USB OTG")
                    }
                    if (sdrStatus.isReceiving) {
                        OutlinedButton(onClick = { viewModel.sdrEngine.stop() }) {
                            Text("Stop RF")
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = tcpHost,
                        onValueChange = { tcpHost = it },
                        label = { Text("rtl_tcp Host") },
                        singleLine = true,
                        modifier = Modifier.weight(1.4f)
                    )
                    OutlinedTextField(
                        value = tcpPort,
                        onValueChange = { tcpPort = it },
                        label = { Text("Port") },
                        singleLine = true,
                        modifier = Modifier.weight(0.7f)
                    )
                    Button(onClick = {
                        viewModel.connectSdrRtlTcp(tcpHost.trim(), tcpPort.toIntOrNull() ?: 1234)
                    }) {
                        Text("Link")
                    }
                }

                Text("RF Squelch Threshold: ${prefs.squelchThreshold}%", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = prefs.squelchThreshold.toFloat(),
                    onValueChange = { viewModel.setSquelch(it.toInt()) },
                    valueRange = 0f..90f
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        enabled = !sdrStatus.isScanning,
                        onClick = { viewModel.sdrEngine.startAutoScan(RadioBand.FM) },
                        modifier = Modifier.weight(1f)
                    ) { Text("Auto-Scan FM") }
                    OutlinedButton(
                        enabled = !sdrStatus.isScanning,
                        onClick = { viewModel.sdrEngine.startAutoScan(RadioBand.AM) },
                        modifier = Modifier.weight(1f)
                    ) { Text("Auto-Scan AM") }
                }

                if (sdrStatus.discoveredFrequencies.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        sdrStatus.discoveredFrequencies.forEach { f ->
                            AssistChip(
                                onClick = { viewModel.scrubDialTo(f) },
                                label = {
                                    Text(
                                        if (sdrStatus.tunedBand == RadioBand.FM) String.format("%.1f MHz", f)
                                        else String.format("%.0f kHz", f)
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }

        // Studio Settings & Local Backup Card
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Studio Preferences & Local Backup", fontWeight = FontWeight.Bold)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Obsidian & Amber Dark Mode")
                    Switch(checked = prefs.darkTheme, onCheckedChange = viewModel::setDarkTheme)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Wi-Fi Only Smart Auto-Cache")
                    Switch(checked = prefs.wifiOnlyAutoCache, onCheckedChange = viewModel::setWifiOnlyAutoCache)
                }

                Text("Smart Cache Storage Cap: ${prefs.maxCacheMb} MB", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = prefs.maxCacheMb.toFloat(),
                    onValueChange = { viewModel.setMaxCacheMb(it.toInt()) },
                    valueRange = 100f..2000f
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            viewModel.exportBackup(asM3u = false)
                            onOpenImportExport()
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Export JSON") }
                    OutlinedButton(
                        onClick = {
                            viewModel.exportBackup(asM3u = true)
                            onOpenImportExport()
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Export M3U") }
                    Button(
                        onClick = onOpenImportExport,
                        modifier = Modifier.weight(1f)
                    ) { Text("Import") }
                }
            }
        }
    }
}
