---
name: myradio-audio-offline
description: >-
  Maintain MyRadio's earphone-free audio routing, Media3 playback service, 5-band equalizer,
  live stream recording, Smart Offline Wi-Fi auto-cache, sleep timer, and wake-up radio alarms.
  Use when modifying playback, offline failover, audio effects, or storage eviction behavior.
---

# MyRadio Audio Pipeline & Smart Offline Runbook

## Key Files
- `app/src/main/java/com/myradio/app/audio/AudioOutputRouter.kt` — Explicit Built-in Speaker vs. Bluetooth routing (`ExoPlayer.setPreferredAudioDevice` + `AudioManager.setCommunicationDevice` on API 31+).
- `app/src/main/java/com/myradio/app/audio/RadioPlaybackService.kt` — Foreground `MediaSessionService` (`foregroundServiceType="mediaPlayback"`).
- `app/src/main/java/com/myradio/app/audio/RadioEqualizerController.kt` — 5-band Android `Equalizer` with presets including `AM_VOICE_CLARITY` (mid-band speech boost, low/high noise cut).
- `app/src/main/java/com/myradio/app/audio/StreamRecorderAndCacheManager.kt` — OkHttp stream capture into `filesDir/recordings/` (permanent) or `filesDir/offline_cache/` (rolling cache).
- `app/src/main/java/com/myradio/app/data/local/CacheQuotaPolicy.kt` — Pure-Kotlin LRU eviction logic.
- `app/src/main/java/com/myradio/app/worker/AutoCacheWorker.kt` — Periodic WorkManager job (4h interval, Wi-Fi constraint configurable).
- `app/src/main/java/com/myradio/app/worker/AlarmScheduler.kt` — Wake-up radio alarm scheduler & `RadioAlarmReceiver`.

## Critical Invariants
1. **No Earphone Lockouts:** Never add headset-plug checks; keep `setHandleAudioBecomingNoisy(false)` so speaker playback continues uninterrupted.
2. **Permanent Recording Protection:** `CacheQuotaPolicy.selectItemsToEvict()` must only ever select rows where `isPermanentRecording == false`. Verify with `CacheQuotaEvictionTest`.
3. **Seamless Offline Failover:** When `ConnectivityManager.NetworkCallback.onLost` or `Player.Listener.onPlayerError` fires during `ONLINE_LIVE` playback (and `autoFailoverToOffline` is true), `RadioViewModel` must automatically switch to the latest cached audio for that station (or bundled offline broadcast).
4. **Wake-Up Alarm Reliability:** On `handleAlarmLaunch(stationId)`, force `AudioOutputMode.SPEAKER` so alarms sound loudly even without headphones, and allow offline cache fallback if internet is unavailable.
