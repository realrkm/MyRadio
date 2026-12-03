package com.myradio.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.BluetoothAudio
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.SpeakerPhone
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.myradio.app.audio.OutputDeviceSummary
import com.myradio.app.data.model.AudioOutputMode
import com.myradio.app.data.model.EqualizerPreset
import com.myradio.app.data.model.RadioAlarm
import com.myradio.app.data.model.RadioBand
import com.myradio.app.data.model.RadioStation

@Composable
fun SpeakerOutputDialog(
    currentMode: AudioOutputMode,
    summary: OutputDeviceSummary,
    onSelect: (AudioOutputMode) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Audio Output (No Earphones Needed)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Route FM, AM, Online, and USB-C SDR audio directly to your built-in speaker or Bluetooth speaker.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                AudioOutputMode.entries.forEach { mode ->
                    val subtitle = when (mode) {
                        AudioOutputMode.SPEAKER -> "Always use phone loudspeaker (earphone-free)"
                        AudioOutputMode.BLUETOOTH -> summary.bluetoothName?.let { "Connected: $it" }
                            ?: "No Bluetooth speaker paired"
                        AudioOutputMode.SYSTEM_DEFAULT -> "Follow Android system audio routing"
                    }
                    OutlinedButton(
                        onClick = {
                            onSelect(mode)
                            onDismiss()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = when (mode) {
                                AudioOutputMode.SPEAKER -> Icons.Default.SpeakerPhone
                                AudioOutputMode.BLUETOOTH -> Icons.Default.BluetoothAudio
                                AudioOutputMode.SYSTEM_DEFAULT -> Icons.Default.VolumeUp
                            },
                            contentDescription = null
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = 10.dp)
                        ) {
                            Text(
                                text = if (mode == currentMode) "${mode.label} ✓" else mode.label,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(subtitle, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EqualizerDialog(
    currentPreset: EqualizerPreset,
    bandLevelsMb: List<Int>,
    onSelectPreset: (EqualizerPreset) -> Unit,
    onBandChange: (Int, Int) -> Unit,
    onDismiss: () -> Unit
) {
    val bandLabels = listOf("60 Hz", "230 Hz", "910 Hz", "3.6 kHz", "14 kHz")
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("5-Band Equalizer & AM Voice Clarity") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    EqualizerPreset.entries.forEach { preset ->
                        FilterChip(
                            selected = preset == currentPreset,
                            onClick = { onSelectPreset(preset) },
                            label = { Text(preset.label) }
                        )
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                bandLabels.forEachIndexed { idx, label ->
                    val level = bandLevelsMb.getOrElse(idx) { 0 }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = label,
                            modifier = Modifier.padding(end = 8.dp),
                            style = MaterialTheme.typography.labelMedium
                        )
                        Slider(
                            value = level.toFloat(),
                            onValueChange = { onBandChange(idx, it.toInt()) },
                            valueRange = -1200f..1200f,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${level / 100} dB",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SleepAndAlarmDialog(
    sleepRemainingSec: Long,
    alarms: List<RadioAlarm>,
    activeStation: RadioStation?,
    onSetSleepMinutes: (Int) -> Unit,
    onAddAlarm: (Int, Int, RadioStation) -> Unit,
    onToggleAlarm: (RadioAlarm) -> Unit,
    onDeleteAlarm: (RadioAlarm) -> Unit,
    onDismiss: () -> Unit
) {
    var alarmHour by remember { mutableIntStateOf(7) }
    var alarmMinute by remember { mutableIntStateOf(0) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Sleep Timer & Wake-Up Radio Alarm") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Sleep Timer (auto fade-out)", fontWeight = FontWeight.SemiBold)
                if (sleepRemainingSec > 0) {
                    Text(
                        "Active: ${sleepRemainingSec / 60}m ${sleepRemainingSec % 60}s remaining",
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0 to "Off", 15 to "15m", 30 to "30m", 45 to "45m", 60 to "60m").forEach { (mins, lbl) ->
                        FilterChip(
                            selected = (mins == 0 && sleepRemainingSec == 0L),
                            onClick = { onSetSleepMinutes(mins) },
                            label = { Text(lbl) }
                        )
                    }
                }

                HorizontalDivider()
                Text("Wake-Up Alarm (auto offline fallback)", fontWeight = FontWeight.SemiBold)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(onClick = { alarmHour = (alarmHour + 1) % 24 }) {
                        Text(String.format("%02d hr", alarmHour))
                    }
                    OutlinedButton(onClick = { alarmMinute = (alarmMinute + 15) % 60 }) {
                        Text(String.format("%02d min", alarmMinute))
                    }
                    Button(
                        enabled = activeStation != null,
                        onClick = {
                            activeStation?.let { onAddAlarm(alarmHour, alarmMinute, it) }
                        }
                    ) {
                        Icon(Icons.Default.Alarm, contentDescription = null)
                        Text(" Set", modifier = Modifier.padding(start = 4.dp))
                    }
                }

                alarms.forEach { alarm ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                String.format("%02d:%02d", alarm.hour, alarm.minute),
                                fontWeight = FontWeight.Bold
                            )
                            Text(alarm.stationName, style = MaterialTheme.typography.bodySmall)
                        }
                        Switch(checked = alarm.enabled, onCheckedChange = { onToggleAlarm(alarm) })
                        IconButton(onClick = { onDeleteAlarm(alarm) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete alarm")
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
fun AddCustomStationDialog(
    onAdd: (name: String, url: String, band: RadioBand, frequency: Double?) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("https://") }
    var selectedBand by remember { mutableStateOf(RadioBand.FM) }
    var freqText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Custom Radio Stream") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Station Name (e.g. City FM 99.5)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("Stream URL (MP3 / AAC / HLS)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RadioBand.entries.forEach { band ->
                        FilterChip(
                            selected = selectedBand == band,
                            onClick = { selectedBand = band },
                            label = { Text(band.label) }
                        )
                    }
                }
                if (selectedBand != RadioBand.ONLINE) {
                    OutlinedTextField(
                        value = freqText,
                        onValueChange = { freqText = it },
                        label = {
                            Text(
                                if (selectedBand == RadioBand.FM) "Frequency MHz (optional, e.g. 98.4)"
                                else "Frequency kHz (optional, e.g. 880)"
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank() && url.startsWith("http", ignoreCase = true),
                onClick = {
                    onAdd(name, url, selectedBand, freqText.toDoubleOrNull())
                    onDismiss()
                }
            ) { Text("Save & Play") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun ImportBackupDialog(
    exportedPreview: String?,
    onImport: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var pasteText by remember { mutableStateOf(exportedPreview.orEmpty()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Import / Export M3U, PLS or JSON") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Paste an M3U/PLS playlist or MyRadio JSON backup below to import, or copy your exported backup.",
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(Modifier.height(4.dp))
                OutlinedTextField(
                    value = pasteText,
                    onValueChange = { pasteText = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    label = { Text("Playlist or JSON Backup") }
                )
            }
        },
        confirmButton = {
            Button(
                enabled = pasteText.isNotBlank(),
                onClick = {
                    onImport(pasteText)
                    onDismiss()
                }
            ) { Text("Import") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}
