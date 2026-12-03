package com.myradio.app

import com.myradio.app.data.model.RadioBand
import com.myradio.app.data.model.RadioStation
import com.myradio.app.data.playlist.PlaylistBackupManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaylistBackupManagerTest {

    @Test
    fun roundTripsJsonBackup() {
        val original = listOf(
            RadioStation(
                id = "s1",
                name = "Capital FM 98.4",
                streamUrl = "https://example.com/capital",
                band = RadioBand.FM,
                frequency = 98.4,
                isFavorite = true
            )
        )
        val json = PlaylistBackupManager.exportToJson(original)
        val imported = PlaylistBackupManager.importFromJson(json).getOrThrow()
        assertEquals(1, imported.size)
        assertEquals("Capital FM 98.4", imported[0].name)
        assertEquals(98.4, imported[0].frequency!!, 0.01)
    }

    @Test
    fun parsesM3uAndPlsPlaylists() {
        val m3u = """
            #EXTM3U
            #EXTINF:-1,WNYC 93.9 FM
            https://fm939.wnyc.org/wnycfm
            #EXTINF:-1,WNYC 820 AM
            https://am820.wnyc.org/wnycam
        """.trimIndent()

        val parsedM3u = PlaylistBackupManager.parseM3uOrPls(m3u)
        assertEquals(2, parsedM3u.size)
        assertEquals(RadioBand.FM, parsedM3u[0].band)
        assertEquals(RadioBand.AM, parsedM3u[1].band)

        val pls = """
            [playlist]
            File1=https://ice1.somafm.com/groovesalad-128-mp3
            Title1=SomaFM Groove Salad
            NumberOfEntries=1
        """.trimIndent()

        val parsedPls = PlaylistBackupManager.parseM3uOrPls(pls)
        assertEquals(1, parsedPls.size)
        assertTrue(parsedPls[0].name.contains("SomaFM"))
    }
}
