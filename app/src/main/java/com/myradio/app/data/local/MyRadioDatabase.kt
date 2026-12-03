package com.myradio.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [StationEntity::class, OfflineAudioEntity::class, AlarmEntity::class],
    version = 1,
    exportSchema = false
)
abstract class MyRadioDatabase : RoomDatabase() {
    abstract fun stationDao(): StationDao
    abstract fun offlineAudioDao(): OfflineAudioDao
    abstract fun alarmDao(): AlarmDao

    companion object {
        @Volatile
        private var INSTANCE: MyRadioDatabase? = null

        fun getInstance(context: Context): MyRadioDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MyRadioDatabase::class.java,
                    "myradio.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
