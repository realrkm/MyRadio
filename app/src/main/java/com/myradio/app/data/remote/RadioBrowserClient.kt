package com.myradio.app.data.remote

import com.myradio.app.data.model.RadioBand
import com.myradio.app.data.model.RadioStation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.TimeUnit

@Serializable
private data class RadioBrowserDto(
    val stationuuid: String = "",
    val name: String = "",
    @SerialName("url_resolved") val urlResolved: String = "",
    val url: String = "",
    val country: String = "",
    val countrycode: String = "",
    val tags: String = "",
    val codec: String = "",
    val bitrate: Int = 0
)

class RadioBrowserClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()
) {
    private val mirrors = listOf(
        "https://de1.api.radio-browser.info",
        "https://fi1.api.radio-browser.info",
        "https://at1.api.radio-browser.info"
    )

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    suspend fun fetchLocalStations(
        countryCode: String = Locale.getDefault().country.ifBlank { "US" },
        limit: Int = 60
    ): Result<List<RadioStation>> {
        val code = URLEncoder.encode(countryCode.uppercase(), "UTF-8")
        return requestStations("/json/stations/bycountrycodeexact/$code?order=clickcount&reverse=true&hidebroken=true&limit=$limit")
    }

    suspend fun fetchTopGlobalStations(limit: Int = 60): Result<List<RadioStation>> {
        return requestStations("/json/stations/topclick/$limit?hidebroken=true")
    }

    /** Most-voted stations for one country (used to build a balanced world mix). */
    suspend fun fetchTopForCountry(countryCode: String, limit: Int = 6): Result<List<RadioStation>> {
        val code = URLEncoder.encode(countryCode.uppercase(), "UTF-8")
        return requestStations("/json/stations/bycountrycodeexact/$code?order=votes&reverse=true&hidebroken=true&limit=$limit")
    }

    /** Stations carrying an exact tag, e.g. "technology", "business", "comedy". */
    suspend fun fetchByTag(tag: String, countryCode: String? = null, limit: Int = 25): Result<List<RadioStation>> {
        val params = mutableListOf(
            "tag=${URLEncoder.encode(tag, "UTF-8")}",
            "tagExact=true",
            "order=votes",
            "reverse=true",
            "hidebroken=true",
            "limit=$limit"
        )
        if (!countryCode.isNullOrBlank()) {
            params += "countrycode=${URLEncoder.encode(countryCode.uppercase(), "UTF-8")}"
        }
        return requestStations("/json/stations/search?${params.joinToString("&")}")
    }

    suspend fun searchStations(
        query: String,
        bandFilter: RadioBand? = null,
        countryCode: String? = null,
        limit: Int = 60,
        tag: String? = null
    ): Result<List<RadioStation>> {
        val params = mutableListOf(
            "order=clickcount",
            "reverse=true",
            "hidebroken=true",
            "limit=$limit"
        )
        if (query.isNotBlank()) {
            params += "name=${URLEncoder.encode(query.trim(), "UTF-8")}"
        }
        if (!countryCode.isNullOrBlank()) {
            params += "countrycode=${URLEncoder.encode(countryCode.uppercase(), "UTF-8")}"
        }
        when {
            !tag.isNullOrBlank() -> params += "tag=${URLEncoder.encode(tag, "UTF-8")}"
            bandFilter == RadioBand.FM -> params += "tag=fm"
            bandFilter == RadioBand.AM -> params += "tag=am"
        }
        return requestStations("/json/stations/search?${params.joinToString("&")}")
    }

    private suspend fun requestStations(path: String): Result<List<RadioStation>> = withContext(Dispatchers.IO) {
        var lastError: Throwable? = null
        for (mirror in mirrors) {
            try {
                val request = Request.Builder()
                    .url("$mirror$path")
                    .header("User-Agent", "MyRadioAndroid/1.0.0")
                    .get()
                    .build()

                httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        lastError = IllegalStateException("HTTP ${response.code} from $mirror")
                        return@use
                    }
                    val body = response.body?.string().orEmpty()
                    val dtos = json.decodeFromString<List<RadioBrowserDto>>(body)
                    val stations = dtos.mapNotNull { dto ->
                        val resolvedUrl = dto.urlResolved.ifBlank { dto.url }.trim()
                        if (resolvedUrl.isBlank() || dto.name.isBlank()) return@mapNotNull null
                        val classification = BandFrequencyClassifier.classify(dto.name, dto.tags)
                        RadioStation(
                            id = dto.stationuuid.ifBlank { resolvedUrl.hashCode().toString() },
                            name = dto.name.trim(),
                            streamUrl = resolvedUrl,
                            band = classification.band,
                            frequency = classification.frequency,
                            country = dto.country.trim(),
                            countryCode = dto.countrycode.trim().uppercase(),
                            tags = dto.tags.trim(),
                            codec = dto.codec.ifBlank { "MP3" },
                            bitrateKbps = if (dto.bitrate > 0) dto.bitrate else 128
                        )
                    }.distinctBy { it.streamUrl }

                    return@withContext Result.success(stations)
                }
            } catch (t: Throwable) {
                lastError = t
            }
        }
        Result.failure(lastError ?: IllegalStateException("Unable to reach Radio Browser mirrors"))
    }
}
