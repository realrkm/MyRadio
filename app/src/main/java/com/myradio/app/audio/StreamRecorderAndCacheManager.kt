package com.myradio.app.audio

import android.content.Context
import com.myradio.app.data.model.RadioStation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

data class CaptureResult(
    val file: File,
    val durationSec: Long,
    val bytesWritten: Long
)

class StreamRecorderAndCacheManager(
    private val context: Context,
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()
) {
    fun recordingsDir(): File = File(context.filesDir, "recordings").apply { mkdirs() }
    fun cacheDir(): File = File(context.filesDir, "offline_cache").apply { mkdirs() }

    /**
     * Captures a live radio HTTP audio stream to a local file until [maxDurationSec]
     * elapses, [maxBytes] is reached, or the coroutine is cancelled (e.g., user taps Stop Record).
     */
    suspend fun captureStream(
        station: RadioStation,
        isPermanentRecording: Boolean,
        maxDurationSec: Long = 1800L,
        maxBytes: Long = 32L * 1024L * 1024L,
        onProgressSec: ((Long) -> Unit)? = null
    ): Result<CaptureResult> = withContext(Dispatchers.IO) {
        val dir = if (isPermanentRecording) recordingsDir() else cacheDir()
        val ext = when {
            station.codec.contains("AAC", ignoreCase = true) -> "aac"
            station.codec.contains("OGG", ignoreCase = true) -> "ogg"
            else -> "mp3"
        }
        val safeId = station.id.replace(Regex("[^A-Za-z0-9_-]"), "_").take(24)
        val prefix = if (isPermanentRecording) "rec" else "cache"
        val outFile = File(dir, "${prefix}_${safeId}_${System.currentTimeMillis()}.$ext")

        val request = Request.Builder()
            .url(station.streamUrl)
            .header("User-Agent", "MyRadioAndroid/1.0.0")
            .header("Icy-MetaData", "0")
            .get()
            .build()

        val startMs = System.currentTimeMillis()
        var totalBytes = 0L

        try {
            val call = httpClient.newCall(request)
            call.execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("Stream returned HTTP ${response.code}")
                    )
                }
                val bodyStream = response.body?.byteStream()
                    ?: return@withContext Result.failure(IllegalStateException("Empty stream body"))

                FileOutputStream(outFile).use { fos ->
                    val buffer = ByteArray(16 * 1024)
                    var lastReportedSec = -1L
                    while (currentCoroutineContext().isActive) {
                        val elapsedSec = (System.currentTimeMillis() - startMs) / 1000L
                        if (elapsedSec >= maxDurationSec || totalBytes >= maxBytes) break

                        val read = bodyStream.read(buffer)
                        if (read <= 0) break

                        fos.write(buffer, 0, read)
                        totalBytes += read

                        if (elapsedSec != lastReportedSec) {
                            lastReportedSec = elapsedSec
                            onProgressSec?.invoke(elapsedSec)
                        }
                    }
                    fos.flush()
                }
            }

            val finalDuration = ((System.currentTimeMillis() - startMs) / 1000L).coerceAtLeast(1L)
            if (totalBytes < 4096L) {
                outFile.delete()
                Result.failure(IllegalStateException("Captured audio was too short"))
            } else {
                Result.success(CaptureResult(outFile, finalDuration, totalBytes))
            }
        } catch (t: Throwable) {
            val finalDuration = ((System.currentTimeMillis() - startMs) / 1000L).coerceAtLeast(1L)
            if (totalBytes >= 8192L && outFile.exists()) {
                // Keep partial recording when user manually stops recording
                Result.success(CaptureResult(outFile, finalDuration, totalBytes))
            } else {
                outFile.delete()
                Result.failure(t)
            }
        }
    }
}
