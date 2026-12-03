package com.myradio.app

import android.app.Application
import com.myradio.app.data.local.MyRadioDatabase
import com.myradio.app.data.repository.RadioRepository
import com.myradio.app.data.repository.UserPreferencesRepository
import com.myradio.app.worker.AutoCacheWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class MyRadioApplication : Application() {

    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val database by lazy { MyRadioDatabase.getInstance(this) }
    val preferencesRepository by lazy { UserPreferencesRepository(this) }
    val radioRepository by lazy { RadioRepository(this, database) }

    override fun onCreate() {
        super.onCreate()
        applicationScope.launch {
            radioRepository.initialize()
            val prefs = preferencesRepository.preferencesFlow.first()
            AutoCacheWorker.schedule(this@MyRadioApplication, prefs.wifiOnlyAutoCache)
        }
    }
}
