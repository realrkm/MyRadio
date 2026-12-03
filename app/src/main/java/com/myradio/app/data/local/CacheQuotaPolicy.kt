package com.myradio.app.data.local

import com.myradio.app.data.model.OfflineAudioItem

object CacheQuotaPolicy {

    /**
     * Selects the oldest auto-cached items to evict so total auto-cache size
     * stays within [maxBytes]. Permanent user recordings are NEVER evicted.
     */
    fun selectItemsToEvict(
        items: List<OfflineAudioItem>,
        maxBytes: Long
    ): List<OfflineAudioItem> {
        val autoCached = items
            .filter { !it.isPermanentRecording }
            .sortedBy { it.createdAt }

        var totalBytes = autoCached.sumOf { it.sizeBytes }
        if (totalBytes <= maxBytes) return emptyList()

        val evicted = mutableListOf<OfflineAudioItem>()
        for (item in autoCached) {
            if (totalBytes <= maxBytes) break
            evicted += item
            totalBytes -= item.sizeBytes
        }
        return evicted
    }
}
