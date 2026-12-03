package com.myradio.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface StationDao {
    @Query("SELECT * FROM stations ORDER BY isFavorite DESC, presetSlot ASC, lastPlayedAt DESC, name ASC")
    fun observeAllStations(): Flow<List<StationEntity>>

    @Query("SELECT * FROM stations WHERE isFavorite = 1 ORDER BY presetSlot ASC, name ASC")
    fun observeFavorites(): Flow<List<StationEntity>>

    @Query("SELECT * FROM stations WHERE isFavorite = 1")
    suspend fun getFavoritesOnce(): List<StationEntity>

    @Query("SELECT * FROM stations WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): StationEntity?

    @Query("SELECT COUNT(*) FROM stations")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(stations: List<StationEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(station: StationEntity)

    @Query("UPDATE stations SET isFavorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: String, favorite: Boolean)

    @Query("UPDATE stations SET presetSlot = NULL WHERE presetSlot = :slot")
    suspend fun clearPresetSlot(slot: Int)

    @Query("UPDATE stations SET presetSlot = :slot, isFavorite = 1 WHERE id = :id")
    suspend fun assignPresetSlot(id: String, slot: Int)

    @Query("UPDATE stations SET lastPlayedAt = :timestamp WHERE id = :id")
    suspend fun markPlayed(id: String, timestamp: Long)

    @Query("DELETE FROM stations WHERE id = :id AND isCustom = 1")
    suspend fun deleteCustom(id: String)
}

@Dao
interface OfflineAudioDao {
    @Query("SELECT * FROM offline_audio ORDER BY isPermanentRecording DESC, createdAt DESC")
    fun observeAll(): Flow<List<OfflineAudioEntity>>

    @Query("SELECT * FROM offline_audio WHERE stationId = :stationId ORDER BY createdAt DESC LIMIT 1")
    suspend fun getLatestForStation(stationId: String): OfflineAudioEntity?

    @Query("SELECT * FROM offline_audio ORDER BY createdAt DESC LIMIT 1")
    suspend fun getAnyLatest(): OfflineAudioEntity?

    @Query("SELECT * FROM offline_audio WHERE isPermanentRecording = 0 ORDER BY createdAt ASC")
    suspend fun getAutoCachedOldestFirst(): List<OfflineAudioEntity>

    @Query("SELECT COALESCE(SUM(sizeBytes), 0) FROM offline_audio WHERE isPermanentRecording = 0")
    suspend fun getAutoCacheTotalBytes(): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: OfflineAudioEntity): Long

    @Query("DELETE FROM offline_audio WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM offline_audio WHERE isPermanentRecording = 0")
    suspend fun clearAutoCache()
}

@Dao
interface AlarmDao {
    @Query("SELECT * FROM alarms ORDER BY hour ASC, minute ASC")
    fun observeAll(): Flow<List<AlarmEntity>>

    @Query("SELECT * FROM alarms WHERE enabled = 1")
    suspend fun getEnabledAlarms(): List<AlarmEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(alarm: AlarmEntity): Long

    @Query("UPDATE alarms SET enabled = :enabled WHERE id = :id")
    suspend fun setEnabled(id: Long, enabled: Boolean)

    @Query("DELETE FROM alarms WHERE id = :id")
    suspend fun delete(id: Long)
}
