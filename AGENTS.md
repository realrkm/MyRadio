# MyRadio — AI Agent Engineering Guide

This repository contains **MyRadio**, a native Android (`Kotlin` + `Jetpack Compose`) earphone-free FM, AM, and Online radio application that works both online and offline.

## Core Architectural Invariants (Never Break These)

1. **Earphone-Free Guarantee:**
   - Never gate playback on wired headset detection.
   - Always configure `ExoPlayer` with `setHandleAudioBecomingNoisy(false)` and route both `ExoPlayer` and SDR `AudioTrack` through `AudioOutputRouter` so built-in speaker or Bluetooth playback works even when a USB-C RTL-SDR dongle is attached.
2. **Real Country Detection (Never Trust `Locale.getDefault().country` Alone):**
   - Always resolve the user's region via `DeviceRegionDetector.detectCountryCode(context)` (`TelephonyManager.networkCountryIso` -> `simCountryIso` -> `TimeZone` -> `Locale`), because users with `en-US` UI language outside the US would otherwise receive US-only stations.
3. **Non-Destructive Seeding & Cache Eviction:**
   - `StarterCatalogSeeder.seedIfNeeded()` must preserve existing `isFavorite`, `presetSlot`, and `lastPlayedAt` values when upserting new curated stations.
   - `CacheQuotaPolicy.selectItemsToEvict()` must **never** evict items where `isPermanentRecording == true`.
4. **100% Local-First & No Paid API Keys:**
   - Do not add mandatory login screens or paid radio directory API keys. Keep Room SQLite + DataStore Preferences + M3U/PLS/JSON backup local-first and use Radio Browser's open multi-mirror API.
5. **Toolchain Pinning:**
   - The project compiles with **JDK 17**, **Gradle 8.13**, **AGP 8.7.3**, **Kotlin 2.1.0**, **KSP 2.1.0-1.0.29**, and **Android `compileSdk 35` / `minSdk 26`**.

## Available Project Skills (`.agents/skills/`)

Load the relevant skill before making changes in its domain:
- `myradio-build-deploy` — Building, running unit tests, and deploying to Android devices via ADB.
- `myradio-station-catalog` — Adding/verifying Kenyan, global, and topic stations, categories, and frequency classification.
- `myradio-audio-offline` — Modifying Media3 playback, speaker routing, equalizer, live recording, auto-cache, sleep timer, and alarms.
- `myradio-sdr-dsp` — Maintaining USB-C RTL-SDR OTG, `rtl_tcp`, and Kotlin FM/AM I/Q DSP demodulation.
