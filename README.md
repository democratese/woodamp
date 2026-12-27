# WoodAmp WA-880

A Winamp-style music player for Android with a tweakable **10-band hardware DSP equalizer**, styled like a classic **1980s walnut wood-grain and brushed chrome hi-fi stereo stack**.

## Features

- **1980s Walnut Wood-Grain & Chrome Stack UI**
  - Procedural walnut wood-grain cabinet side cheeks, brushed aluminum faceplates, chrome divider trim, and corner Phillips-head mounting screws.
  - Smoked-glass VFD (Vacuum Fluorescent Display) with digital timer, scrolling track title, bitrate/sample-rate/stereo badges, 16-band peak-hold LED spectrum analyzer, and dual L/R VU meters.
  - Tactile beveled chrome transport buttons (`⏮ ▶ ⏸ ⏹ ⏭ ⏏`) with status LEDs, draggable knurled chrome rotary knobs for **Volume** and **Balance**, and collapsible `EQ` / `PL` stack decks.
- **Tweakable 10-Band Graphic Equalizer (`GE-880`)**
  - Real 10-band Winamp frequencies (`60Hz`, `170Hz`, `310Hz`, `600Hz`, `1K`, `3K`, `6K`, `12K`, `14K`, `16K` Hz) + **Preamp** + **Stereo L/R Balance** powered by Android `DynamicsProcessing` (API 28+), with automatic fallback to `android.media.audiofx.Equalizer`.
  - Hardware `BassBoost` **LOUD** switch and built-in anti-clipping limiter.
  - Live glowing VFD EQ curve graph, 11 built-in presets (`80s Hi-Fi`, `Flat`, `Rock`, `Pop`, `Jazz`, `Classical`, `Bass Boost`, `Club`, `Techno`, `Vocal`, `Full Bass & Treble`), and persistent custom user presets.
- **Playback & Local Music Library (`PL-880`)**
  - Media3 ExoPlayer + `MediaSessionService` for background playback and lock-screen media controls.
  - Load local device audio via MediaStore (`SCAN PHONE`) or Android Storage Access Framework (`⏏` / `+ ADD FILES`).
  - Includes 3 built-in synthesized 80s stereo WAV demo tracks so you can test playback and the 10-band EQ immediately after install.

## Building

Requires JDK 17+ and Android SDK (API 35).

```bash
gradle assembleDebug
```

The debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.
