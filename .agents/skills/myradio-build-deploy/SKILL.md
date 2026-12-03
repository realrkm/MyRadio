---
name: myradio-build-deploy
description: >-
  Build, unit-test, troubleshoot, and deploy the MyRadio Android application to a connected
  device or emulator using Gradle 8.13, JDK 17, and ADB. Use whenever compiling, testing,
  packaging an APK, or installing updates onto a phone.
---

# MyRadio Build, Test & Deploy Runbook

## Prerequisites & Toolchain
- **JDK:** JDK 17 (pinned in `gradle.properties` via `org.gradle.java.home` or `JAVA_HOME`). Do **not** run Gradle 8.13 with JDK 25+.
- **Android SDK:** `compileSdk = 35`, `targetSdk = 35`, `minSdk = 26`. Ensure `local.properties` points to your local Android SDK (`sdk.dir=...`).
- **Gradle Wrapper:** Always invoke `.\gradlew.bat` (Windows) or `./gradlew` (macOS/Linux).

## Standard Verification Command
Run all unit tests and assemble the debug APK before committing or deploying:

```powershell
# Windows PowerShell
Set-Location "d:\Projects\MyRadio"
$env:JAVA_HOME = "C:\Program Files\Java\jdk-17"
.\gradlew.bat testDebugUnitTest assembleDebug --no-daemon
```

## Installing & Launching on a Connected Android Device
```powershell
$adb = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
& $adb devices -l
& $adb install -r "d:\Projects\MyRadio\app\build\outputs\apk\debug\app-debug.apk"
& $adb shell am start -n com.myradio.app/.MainActivity
```

## Unit Test Suites
All 4 test classes live in `app/src/test/java/com/myradio/app/`:
- `BandFrequencyClassifierTest` — FM/AM/Online frequency extraction.
- `FmAmDemodulatorTest` — Synthetic I/Q FM & AM DSP demodulation and squelch.
- `PlaylistBackupManagerTest` — JSON/M3U/PLS round-trip parsing and export.
- `CacheQuotaEvictionTest` — LRU auto-cache quota enforcement protecting permanent recordings.

## Common Pitfalls
- **Shadowed `it` inside `_uiState.update { ... }`:** Always name inner lambda parameters (e.g., `onFailure = { err -> ... }`) to avoid Kotlin compiler errors.
- **Cleartext HTTP Streams:** Many FM/AM Icecast/Shoutcast stations use `http://`. Keep `android:usesCleartextTraffic="true"` and `res/xml/network_security_config.xml` intact.
- **Git Hygiene:** Never commit `local.properties`, `app/build/`, or `*.apk` files (covered by `.gitignore`).
