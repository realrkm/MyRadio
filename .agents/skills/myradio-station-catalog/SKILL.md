---
name: myradio-station-catalog
description: >-
  Curate, verify, and expand Kenyan, global, and topic-based (AI, coding, business,
  personal growth, humor) radio stations in MyRadio. Use when adding stations, updating
  country detection, adjusting category filters, or modifying Radio Browser API queries.
---

# MyRadio Station Catalog & Discovery Runbook

## Key Files
- `app/src/main/java/com/myradio/app/data/local/StarterCatalogSeeder.kt` — Curated built-in station catalog + first-launch offline test WAV generator.
- `app/src/main/java/com/myradio/app/data/local/DeviceRegionDetector.kt` — SIM/Network/TimeZone country resolver.
- `app/src/main/java/com/myradio/app/data/remote/RadioBrowserClient.kt` — Multi-mirror Radio Browser REST API client (`de1`, `fi1`, `at1.api.radio-browser.info`).
- `app/src/main/java/com/myradio/app/data/remote/BandFrequencyClassifier.kt` — Extracts `87.5–108.0 MHz` (FM) and `530–1710 kHz` (AM) frequencies from station titles/tags.
- `app/src/main/java/com/myradio/app/data/model/RadioModels.kt` — `StationCategory` enum and matching rules.
- `app/src/main/java/com/myradio/app/data/repository/RadioRepository.kt` — Parallel local + world + topic directory sync.

## Procedure: Adding or Refreshing Curated Stations
1. **Verify Live Streams First:** Query Radio Browser (`hidebroken=true&order=votes&reverse=true`) and confirm `lastcheckok == 1` and a clean `url_resolved` before hardcoding any URL into `StarterCatalogSeeder.kt`.
2. **Avoid Expiring Token URLs:** Prefer stable StreamGuys, Icecast, Akamai HLS, or clean Zeno.fm permanent mountpoints over URLs with short-lived `rj-tok` or `zt=` JWT query tokens.
3. **Preserve User State on Seed:** `StarterCatalogSeeder.seedIfNeeded()` merges curated stations with `stationDao.getFavoritesOnce()` so existing favorites, presets, and `lastPlayedAt` timestamps are never overwritten.
4. **Update `StationCategory` if Adding New Topics:** Add the enum entry in `RadioModels.kt` with both local `matches(station)` keywords and an optional `remoteTag` for live Radio Browser fetching.
5. **Validate Classifier:** Run `BandFrequencyClassifierTest` after changing any regexes in `BandFrequencyClassifier.kt`.
