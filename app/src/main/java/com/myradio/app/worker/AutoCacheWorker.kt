package com.myradio.app.worker

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.myradio.app.audio.StreamRecorderAndCacheManager
import com.myradio.app.data.local.MyRadioDatabase
import com.myradio.app.data.repository.RadioRepository
import com.myradio.app.data.repository.UserPreferencesRepository
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

class AutoCacheWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val db = MyRadioDatabase.getInstance(applicationContext)
        val repo = RadioRepository(applicationContext, db)
        val prefs = UserPreferencesRepository(applicationContext).preferencesFlow.first()
        val recorder = StreamRecorderAndCacheManager(applicationContext)

        val favorites = repo.getFavoritesOnce().take(4)
        if (favorites.isEmpty()) return Result.success()

        // Capture a rolling buffer slice per favorite (capped per background worker window)
        val sliceDurationSec = (prefs.rollingBufferMinutes * 60L).coerceAtMost(180L)
        val maxCacheBytes = prefs.maxCacheMb.toLong() * 1024L * 1024L

        for (station in favorites) {
            if (isStopped) break
            val capture = recorder.captureStream(
                station = station,
                isPermanentRecording = false,
                maxDurationSec = sliceDurationSec,
                maxBytes = 8L * 1024L * 1024L
            )
            capture.getOrNull()?.let { result ->
                repo.registerOfflineAudio(
                    station = station,
                    file = result.file,
                    durationSec = result.durationSec,
                    isPermanentRecording = false,
                    maxCacheBytes = maxCacheBytes
                )
            }
        }

        repo.enforceCacheQuota(maxCacheBytes)
        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "myradio_smart_auto_cache"

        fun schedule(context: Context, wifiOnly: Boolean) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(
                    if (wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED
                )
                .setRequiresBatteryNotLow(true)
                .build()

            val request = PeriodicWorkRequestBuilder<AutoCacheWorker>(4, TimeUnit.HOURS)
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        }
    }
}
