package com.myradio.app.data.repository

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.myradio.app.data.model.AudioOutputMode
import com.myradio.app.data.model.EqualizerPreset
import com.myradio.app.data.model.RadioBand
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "myradio_prefs")

data class UserPreferences(
    val darkTheme: Boolean = true,
    val wifiOnlyAutoCache: Boolean = true,
    val maxCacheMb: Int = 500,
    val rollingBufferMinutes: Int = 30,
    val autoFailoverToOffline: Boolean = true,
    val preferredOutput: AudioOutputMode = AudioOutputMode.SPEAKER,
    val equalizerPreset: EqualizerPreset = EqualizerPreset.STUDIO_FLAT,
    val lastBand: RadioBand = RadioBand.FM,
    val lastFmFreq: Double = 98.4,
    val lastAmFreq: Double = 820.0,
    val rtlTcpHost: String = "127.0.0.1",
    val rtlTcpPort: Int = 1234,
    val squelchThreshold: Int = 25
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val WIFI_ONLY_CACHE = booleanPreferencesKey("wifi_only_cache")
        val MAX_CACHE_MB = intPreferencesKey("max_cache_mb")
        val ROLLING_MINUTES = intPreferencesKey("rolling_minutes")
        val AUTO_FAILOVER = booleanPreferencesKey("auto_failover")
        val PREFERRED_OUTPUT = stringPreferencesKey("preferred_output")
        val EQ_PRESET = stringPreferencesKey("eq_preset")
        val LAST_BAND = stringPreferencesKey("last_band")
        val LAST_FM_FREQ = doublePreferencesKey("last_fm_freq")
        val LAST_AM_FREQ = doublePreferencesKey("last_am_freq")
        val RTL_TCP_HOST = stringPreferencesKey("rtl_tcp_host")
        val RTL_TCP_PORT = intPreferencesKey("rtl_tcp_port")
        val SQUELCH = intPreferencesKey("squelch")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        UserPreferences(
            darkTheme = prefs[Keys.DARK_THEME] ?: true,
            wifiOnlyAutoCache = prefs[Keys.WIFI_ONLY_CACHE] ?: true,
            maxCacheMb = prefs[Keys.MAX_CACHE_MB] ?: 500,
            rollingBufferMinutes = prefs[Keys.ROLLING_MINUTES] ?: 30,
            autoFailoverToOffline = prefs[Keys.AUTO_FAILOVER] ?: true,
            preferredOutput = prefs[Keys.PREFERRED_OUTPUT]?.let {
                runCatching { AudioOutputMode.valueOf(it) }.getOrNull()
            } ?: AudioOutputMode.SPEAKER,
            equalizerPreset = prefs[Keys.EQ_PRESET]?.let {
                runCatching { EqualizerPreset.valueOf(it) }.getOrNull()
            } ?: EqualizerPreset.STUDIO_FLAT,
            lastBand = prefs[Keys.LAST_BAND]?.let {
                runCatching { RadioBand.valueOf(it) }.getOrNull()
            } ?: RadioBand.FM,
            lastFmFreq = prefs[Keys.LAST_FM_FREQ] ?: 98.4,
            lastAmFreq = prefs[Keys.LAST_AM_FREQ] ?: 820.0,
            rtlTcpHost = prefs[Keys.RTL_TCP_HOST] ?: "127.0.0.1",
            rtlTcpPort = prefs[Keys.RTL_TCP_PORT] ?: 1234,
            squelchThreshold = prefs[Keys.SQUELCH] ?: 25
        )
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DARK_THEME] = enabled }
    }

    suspend fun setWifiOnlyAutoCache(enabled: Boolean) {
        context.dataStore.edit { it[Keys.WIFI_ONLY_CACHE] = enabled }
    }

    suspend fun setMaxCacheMb(mb: Int) {
        context.dataStore.edit { it[Keys.MAX_CACHE_MB] = mb.coerceIn(100, 4096) }
    }

    suspend fun setRollingBufferMinutes(minutes: Int) {
        context.dataStore.edit { it[Keys.ROLLING_MINUTES] = minutes.coerceIn(5, 180) }
    }

    suspend fun setAutoFailover(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_FAILOVER] = enabled }
    }

    suspend fun setPreferredOutput(mode: AudioOutputMode) {
        context.dataStore.edit { it[Keys.PREFERRED_OUTPUT] = mode.name }
    }

    suspend fun setEqualizerPreset(preset: EqualizerPreset) {
        context.dataStore.edit { it[Keys.EQ_PRESET] = preset.name }
    }

    suspend fun setLastBandAndFrequency(band: RadioBand, frequency: Double?) {
        context.dataStore.edit {
            it[Keys.LAST_BAND] = band.name
            if (band == RadioBand.FM && frequency != null) it[Keys.LAST_FM_FREQ] = frequency
            if (band == RadioBand.AM && frequency != null) it[Keys.LAST_AM_FREQ] = frequency
        }
    }

    suspend fun setRtlTcpConfig(host: String, port: Int) {
        context.dataStore.edit {
            it[Keys.RTL_TCP_HOST] = host.ifBlank { "127.0.0.1" }
            it[Keys.RTL_TCP_PORT] = port.coerceIn(1, 65535)
        }
    }

    suspend fun setSquelchThreshold(level: Int) {
        context.dataStore.edit { it[Keys.SQUELCH] = level.coerceIn(0, 100) }
    }
}
