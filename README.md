<p align="center">
  <img src="docs/images/myradio_hero.jpg" alt="MyRadio — Earphone-Free FM, AM & Online Radio for Android" width="100%" />
</p>

# MyRadio — Earphone-Free FM, AM & Online Radio for Android

**MyRadio** is a native Android (`Kotlin` + `Jetpack Compose`) studio radio application designed to play **FM, AM, and Online radio stations without requiring wired earphones**, operating seamlessly **both with and without an internet connection**.

Built with an **Obsidian & Amber Studio Radio** tactile aesthetic, 100% local-first privacy (zero login, zero paid API keys), and a tri-modal audio engine combining **Live Online Streaming**, **Smart Offline Auto-Caching & Recording**, and **Over-the-Air USB-C RTL-SDR Reception**.

---

## Why MyRadio? (How Earphone-Free Online + Offline FM/AM Works)

Traditional smartphone FM apps lock you out unless wired earphones are plugged in to act as an antenna, and standard Android phones have **no built-in AM receiver chip**. MyRadio solves this cleanly through **three unified engines**:

1. **Online Live Mode (`ONLINE LIVE`):** Streams 45,000+ worldwide FM simulcasts, AM simulcasts, and internet radio stations directly over your phone's **built-in speaker or Bluetooth**—no earphones needed.
2. **Smart Offline Mode (`SMART OFFLINE` — Zero Accessories):** Automatically caches rolling 30-minute broadcasts of your favorite stations while on Wi-Fi, supports one-tap live recording to your Offline Vault, ships with a bundled offline test broadcast for first-launch testing, and **auto-fails over seamlessly** if your internet drops.
3. **Over-the-Air Hardware RF Mode (`OVER-THE-AIR RF` — Optional USB-C SDR):** Plug in an RTL-SDR USB-C dongle (or connect via `rtl_tcp`) to receive true off-grid live **Wideband FM (`87.5–108.0 MHz`)** and **AM Medium Wave (`530–1700 kHz`)** waves in software while still routing audio straight to your phone speaker or Bluetooth.

<p align="center">
  <img src="docs/images/myradio_architecture.jpg" alt="MyRadio Tri-Modal Earphone-Free Architecture" width="100%" />
</p>

---

## System Architecture

```mermaid
flowchart TD
    UI["Jetpack Compose UI (Tactile Dial, Stations, Offline Vault, SDR Console)"]
    VM["RadioViewModel (StateFlow & Connectivity Failover)"]
    SVC["RadioPlaybackService (Media3 MediaSessionService)"]

    subgraph Engines["Tri-Modal Radio Engines"]
        ONLINE["Online Stream Engine (ExoPlayer HLS/Icecast/MP3/AAC + ICY Titles)"]
        OFFLINE["Smart Offline Engine (Rolling Wi-Fi Cache, Live Recorder & Bundled WAV)"]
        SDR["Over-the-Air SDR Engine (USB-C RTL2832U OTG + rtl_tcp -> Kotlin FM/AM DSP)"]
    end

    subgraph AudioOut["Earphone-Free Audio Pipeline"]
        EQ["RadioEqualizerController (5-Band EQ + AM Voice Clarity)"]
        ROUTER["AudioOutputRouter (Built-in Speaker / Bluetooth Device Routing)"]
    end

    subgraph Storage["100% Local-First Persistence"]
        REGION["DeviceRegionDetector (SIM / Network / TimeZone -> KE/Global)"]
        API["RadioBrowserClient (Multi-Mirror Open API + Frequency Classifier)"]
        DB["Room SQLite (Stations, Presets, Recordings, Alarms)"]
        WM["AutoCacheWorker (Wi-Fi Rolling Buffer + 500 MB LRU Eviction)"]
    end

    UI --> VM
    VM --> SVC
    SVC --> ONLINE
    SVC --> OFFLINE
    SVC --> SDR
    ONLINE --> EQ
    OFFLINE --> EQ
    SDR --> EQ
    EQ --> ROUTER
    VM --> REGION
    VM --> API
    VM --> DB
    WM --> DB
    WM --> OFFLINE
```

---

## Key Features

### Tactile Studio Tuner & Controls
- **Scrubbable Canvas Frequency Dial:** Smooth horizontal-drag FM (`87.5–108.0 MHz`) and AM (`530–1700 kHz`) dial with glowing amber needle, haptic tick feedback, and emerald markers showing saved stations on the band.
- **Obsidian & Amber Studio Theme:** Dark-first high-contrast console palette (`#0D0F12` surface, `#FFB300` amber dial, `#10B981` emerald signal lock) with an instant Light Mode toggle.
- **Explicit Speaker & Bluetooth Switcher:** Guarantees loudspeaker or Bluetooth output even when a USB-C SDR dongle is plugged in.
- **5-Band Equalizer + AM Voice Clarity:** Built-in equalizer presets (`Studio Flat`, `AM Voice Clarity`, `FM Warm Music`, `Speaker Bass Boost`, `Late Night Soft`) that automatically enhance speech intelligibility on AM talk stations.
- **Sleep Timer & Wake-Up Radio Alarm:** Gradual 10-second fade-out sleep timer and `AlarmManager` wake-up alarms that automatically fall back to offline cached broadcasts if internet is unavailable.

### Curated Kenyan, Global & Topic Stations
- **Smart Region Detection:** Reads `TelephonyManager` SIM/network ISO country and timezone (not just UI language `en-US`) so listeners in Kenya automatically receive Kenyan stations first.
- **50+ Built-In Verified Stations + Live Sync:**
  - **Kenya (17+ stations):** Capital FM 98.4, Classic 105, Kiss 100, Radio Citizen 106.7, Radio Jambo 97.5, Radio Maisha 102.7, Hot 96, Kameme FM 101.1, Inooro FM 98.9, Ramogi FM 107.1, Radio 47, Nation FM 96.3, KBC English Service 95.6, Radio Kaya 93.1, East FM 106.3, Ghetto Radio 89.5, Kenya1 FM.
  - **AI, Coding & Software Development:** Jupiter Broadcasting Live, 93 Radio Learn: Tech & Coding, Emergent.FM AI & Coding Lo-Fi / Chillhop, Hacker-X College (AI & Python), radioGAGA 100% AI Radio, Defend Intelligence, TechLiveRadio, SomaFM DEF CON Radio.
  - **Business, Startups & Investments:** Bloomberg Radio London, Groundwork Startups & VC, 93 Radio Business & Money, Orrin Market, BNR Nieuwsradio, PAS FM Jakarta, Radio Bitcoin.
  - **Personal Growth & Education:** Oracle Radio Personal Development, Radio Sawt Alamal Motivation, FMV FIT Motivation, France Culture, RTHK Radio 5 (783 AM).
  - **Humor & Comedy:** .977 Stand-Up Comedy, WALM Classic Comedy, Radio Humor, Kenya1 FM.
  - **Rest of Africa & World:** Stations across Uganda, Ghana, Ethiopia, South Africa, UK, France, Germany, Netherlands, Japan, Brazil, Australia, UAE, Italy, India, Canada, and Hong Kong.
- **Category Filter Chips:** One-tap filtering in the Stations tab (`All` • `Kenya` • `World` • `AI & Tech` • `Coding` • `Business` • `Growth` • `Humor`) plus band chips (`FM`, `AM`, `ONLINE`), custom stream URLs, and M3U/PLS/JSON backup import & export.

### Over-the-Air Software-Defined Radio (RTL-SDR)
- **Dual Connection Modes:** Direct USB-C OTG (`UsbManager` bulk transfers for `RTL2832U` / `R820T` / `R828D`) and standard `rtl_tcp` socket client (`127.0.0.1:1234` or LAN IP).
- **Pure-Kotlin Real-Time I/Q DSP:** Wideband FM quadrature phase discriminator with 75 µs de-emphasis, AM Medium Wave envelope detector with Direct Sampling Q-branch + DC blocker + AGC, configurable squelch, RSSI/SNR meter, and automated FM/AM band scanner.

---

## Project Structure

```text
MyRadio/
├── AGENTS.md                           # AI agent architectural invariants & quick reference
├── .agents/skills/                     # Reusable AI agent maintenance skills
│   ├── myradio-build-deploy/SKILL.md   # Gradle 8.13 + JDK 17 + ADB build/deploy runbook
│   ├── myradio-station-catalog/SKILL.md# Station curation, Radio Browser & region detection
│   ├── myradio-audio-offline/SKILL.md  # Media3, speaker router, EQ, cache & alarm runbook
│   └── myradio-sdr-dsp/SKILL.md        # USB-C RTL-SDR, rtl_tcp & FM/AM I/Q DSP runbook
├── docs/images/                        # README hero & architecture illustrations
├── app/src/main/java/com/myradio/app/
│   ├── audio/                          # AudioOutputRouter, RadioPlaybackService, EQ, Recorder
│   ├── data/
│   │   ├── local/                      # Room DB, DAOs, StarterCatalogSeeder, DeviceRegionDetector, CacheQuotaPolicy
│   │   ├── model/                      # RadioStation, RadioBand, StationCategory, RadioAlarm
│   │   ├── playlist/                   # PlaylistBackupManager (M3U/PLS/JSON)
│   │   ├── remote/                     # RadioBrowserClient, BandFrequencyClassifier
│   │   └── repository/                 # RadioRepository, UserPreferencesRepository
│   ├── sdr/                            # FmAmDemodulator (WBFM/AM DSP), SdrEngine (USB OTG & rtl_tcp)
│   ├── ui/                             # RadioViewModel, TactileFrequencyDial, Screens, Theme
│   └── worker/                         # AutoCacheWorker (WorkManager), AlarmScheduler
└── app/src/test/java/com/myradio/app/  # JUnit 4 unit test suites (Classifier, DSP, Backup, LRU Cache)
```

---

## Building, Testing & Installing

### Prerequisites
- **JDK 17** (pinned for Gradle 8.13 compatibility)
- **Android SDK 35** (`compileSdk 35`, `minSdk 26`)
- Set `sdk.dir` in `local.properties` (excluded from Git)

### Run Unit Tests & Build Debug APK
```powershell
# Windows PowerShell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-17"
.\gradlew.bat testDebugUnitTest assembleDebug --no-daemon
```

```bash
# macOS / Linux
./gradlew testDebugUnitTest assembleDebug --no-daemon
```

### Install on a Connected Android Phone
```powershell
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.myradio.app/.MainActivity
```

---

## AI Agent Maintenance Skills

This repository is structured for seamless future maintenance and updates by AI coding agents (Antigravity, Claude Code, Codex, etc.):

| File | Purpose |
| :--- | :--- |
| [AGENTS.md](AGENTS.md) | Top-level architectural invariants (earphone-free audio routing, SIM/network country detection, permanent recording protection, toolchain versions). |
| [.agents/skills/myradio-build-deploy/SKILL.md](.agents/skills/myradio-build-deploy/SKILL.md) | Build, test, and ADB deployment commands plus common Kotlin/Gradle gotchas. |
| [.agents/skills/myradio-station-catalog/SKILL.md](.agents/skills/myradio-station-catalog/SKILL.md) | How to verify Radio Browser URLs, expand Kenyan/world/topic stations non-destructively, and maintain frequency parsing. |
| [.agents/skills/myradio-audio-offline/SKILL.md](.agents/skills/myradio-audio-offline/SKILL.md) | Maintaining Media3 playback, speaker/Bluetooth routing, 5-band EQ, Wi-Fi auto-cache, LRU eviction, and wake-up alarms. |
| [.agents/skills/myradio-sdr-dsp/SKILL.md](.agents/skills/myradio-sdr-dsp/SKILL.md) | Maintaining USB-C RTL-SDR OTG, `rtl_tcp`, and the pure-Kotlin FM/AM I/Q DSP demodulator. |
