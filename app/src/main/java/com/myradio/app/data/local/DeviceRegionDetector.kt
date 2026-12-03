package com.myradio.app.data.local

import android.content.Context
import android.telephony.TelephonyManager
import java.util.Locale
import java.util.TimeZone

/**
 * Resolves the device's real geographic country code (ISO-3166 alpha-2)
 * without being misled by an English (en-US) UI language setting.
 */
object DeviceRegionDetector {

    private val timeZoneCountryMap = mapOf(
        "Africa/Nairobi" to "KE",
        "Africa/Kampala" to "UG",
        "Africa/Dar_es_Salaam" to "TZ",
        "Africa/Kigali" to "RW",
        "Africa/Addis_Ababa" to "ET",
        "Africa/Lagos" to "NG",
        "Africa/Accra" to "GH",
        "Africa/Johannesburg" to "ZA",
        "Africa/Cairo" to "EG",
        "Europe/London" to "GB",
        "Europe/Berlin" to "DE",
        "Europe/Paris" to "FR",
        "Asia/Kolkata" to "IN",
        "Asia/Dubai" to "AE",
        "Asia/Tokyo" to "JP",
        "Australia/Sydney" to "AU",
        "America/Sao_Paulo" to "BR"
    )

    fun detectCountryCode(context: Context): String {
        val tm = runCatching {
            context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
        }.getOrNull()

        val networkIso = tm?.networkCountryIso?.trim()?.uppercase(Locale.US).orEmpty()
        if (networkIso.length == 2) return networkIso

        val simIso = tm?.simCountryIso?.trim()?.uppercase(Locale.US).orEmpty()
        if (simIso.length == 2) return simIso

        val tzCountry = timeZoneCountryMap[TimeZone.getDefault().id]
        if (tzCountry != null) return tzCountry

        return Locale.getDefault().country.uppercase(Locale.US).ifBlank { "KE" }
    }
}
