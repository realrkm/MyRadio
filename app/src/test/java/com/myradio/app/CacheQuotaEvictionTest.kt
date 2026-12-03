package com.myradio.app

import com.myradio.app.data.local.CacheQuotaPolicy
import com.myradio.app.data.model.OfflineAudioItem
import com.myradio.app.data.model.RadioBand
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CacheQuotaEvictionTest {

    @Test
    fun evictsOldestAutoCacheWithoutTouchingPermanentRecordings() {
        val mb = 1024L * 1024L
        val items = listOf(
            OfflineAudioItem(1, "s1", "Station 1", RadioBand.FM, "/a", 200 * mb, 600, 1000L, isPermanentRecording = true),
            OfflineAudioItem(2, "s2", "Station 2", RadioBand.FM, "/b", 300 * mb, 600, 2000L, isPermanentRecording = false),
            OfflineAudioItem(3, "s3", "Station 3", RadioBand.AM, "/c", 250 * mb, 600, 3000L, isPermanentRecording = false),
            OfflineAudioItem(4, "s4", "Station 4", RadioBand.ONLINE, "/d", 150 * mb, 600, 4000L, isPermanentRecording = false)
        )

        // Total auto-cache = 700 MB; cap = 500 MB -> must evict oldest auto-cache item (id=2, 300 MB)
        val evicted = CacheQuotaPolicy.selectItemsToEvict(items, maxBytes = 500 * mb)
        assertEquals(1, evicted.size)
        assertEquals(2L, evicted[0].id)
        assertTrue("Permanent recordings must never be evicted", evicted.none { it.isPermanentRecording })
    }
}
