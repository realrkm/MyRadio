---
name: myradio-sdr-dsp
description: >-
  Maintain and test MyRadio's over-the-air USB-C RTL-SDR OTG driver, rtl_tcp client,
  and pure-Kotlin FM/AM I/Q DSP demodulator. Use when editing RF tuning, squelch,
  auto-scan, USB device filters, or DSP signal processing.
---

# MyRadio Over-the-Air SDR & DSP Runbook

## Key Files
- `app/src/main/java/com/myradio/app/sdr/FmAmDemodulator.kt` — Pure-Kotlin unsigned 8-bit interleaved I/Q demodulator (`240 kHz` -> 5x decimation -> `48 kHz` 16-bit mono PCM).
- `app/src/main/java/com/myradio/app/sdr/SdrEngine.kt` — Dual backend: direct Android `UsbManager` OTG bulk transfers + `rtl_tcp` TCP socket protocol (`127.0.0.1:1234` or LAN host), feeding `AudioTrack` via `AudioOutputRouter`.
- `app/src/main/res/xml/usb_device_filter.xml` — Supported RTL2832U / R820T / R828D USB VID/PID filters (`0x0BDA:0x2832`, `0x0BDA:0x2838`).

## DSP & Protocol Details
- **Wideband FM (`87.5–108.0 MHz`):** Quadrature phase-difference discriminator (`atan2`) + 75 µs single-pole de-emphasis filter + 5x decimation. `rtl_tcp` command `0x09` param `0` (normal VHF tuner path).
- **AM Medium Wave (`530–1700 kHz`):** Envelope detector (`hypot(i, q)`) + DC blocker (`0.995f` pole) + smooth AGC + 5x decimation. `rtl_tcp` command `0x09` param `2` (Direct Sampling Q-branch for RTL-SDR Blog V3/V4).
- **Speaker Routing While USB-C Dongle Is Plugged In:** Always set `audioTrack.preferredDevice = audioOutputRouter.resolveDeviceInfo(outputMode)` so Android does not attempt to route audio into the USB-C port.

## Verification
Keep `FmAmDemodulator.kt` free of Android SDK imports so it runs fast on the JVM in `FmAmDemodulatorTest.kt` (verifying FM tone recovery, AM envelope tone recovery, and squelch muting on zero-signal I/Q noise).
