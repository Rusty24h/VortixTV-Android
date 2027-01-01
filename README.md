# 📺 VortixTV — Native Android TV, Tablet & Phone IPTV Player

![Version](https://img.shields.io/badge/Version-1.3.1-00e676?style=for-the-badge)
![Platform](https://img.shields.io/badge/Android_TV_%7C_Phone_%7C_Tablet-7.0%2B-3ddc84?style=for-the-badge&logo=android&logoColor=white)
[![Samsung Tizen TV](https://img.shields.io/badge/Tizen_TV-VortixTV_for_Samsung_TV-0072ff?style=for-the-badge&logo=samsung&logoColor=white)](https://github.com/Rusty24h/VortixTV)
[![Windows App](https://img.shields.io/badge/Windows_App-VortixTV_for_Windows-0078D6?style=for-the-badge&logo=data%3Aimage%2Fsvg%2Bxml%3Bbase64%2CPHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHZpZXdCb3g9IjAgMCAyNCAyNCIgZmlsbD0id2hpdGUiPjxwYXRoIGQ9Ik0wIDBoMTEuNHYxMS40SDB6bTEyLjYgMEgyNHYxMS40SDEyLjZ6TTAgMTIuNmgxMS40VjI0SDB6bTEyLjYgMEgyNFYyNEgxMi42eiIvPjwvc3ZnPg%3D%3D)](https://github.com/Rusty24h/VortixTV-Windows)
![Languages](https://img.shields.io/badge/Languages-43_%2B_RTL-06b6d4?style=for-the-badge)
[![Ko-fi](https://img.shields.io/badge/Ko--fi-Support%20This%20Project-FF5E5B?style=for-the-badge&logo=ko-fi&logoColor=white)](https://ko-fi.com/rusty24h)
![Protocols](https://img.shields.io/badge/Protocols-Stalker_MAG_%7C_Xtream_%7C_M3U8_%7C_DASH_%7C_DRM-a855f7?style=for-the-badge)
[![License: MIT](https://img.shields.io/badge/License-MIT-3b82f6?style=for-the-badge)](LICENSE)

**VortixTV** is a fast, native **Android TV, Google TV, Tablet, and Phone** IPTV & cinema player engineered with **Jetpack Compose**, **AndroidX Media3 (ExoPlayer + FFmpeg Software Audio)**, **OkHttp**, and **Room SQLite (WAL + indexed queries)** for instant browsing across **100,000+ live channels, movies, and series**.

Built as the Android companion to [VortixTV for Samsung Tizen TV](https://github.com/Rusty24h/VortixTV), it delivers a sleek Liquid Glass interface in **43 languages (with full RTL layout mirroring)**, full **Widevine / PlayReady / ClearKey / HLS AES-128 DRM** support, **Persistent Mini-Player**, **Multi-View**, **Live TV Timeshift**, **DVR & Program Reminders**, **Multi-Source EPG**, **Trakt.tv Sync**, **WebDAV Cross-Device Cloud Sync**, **Hardware Remote Button Remapping**, **Android TV Global Voice Search**, and **Phone QR Companion Remote**.

---

## 📑 Table of Contents

- [📸 Screenshots](#-screenshots)
- [✨ Key Features](#-key-features)
  - [1. Multi-Protocol IPTV, Multi-Profile & Phone QR Companion](#1-multi-protocol-iptv-multi-profile--phone-qr-companion)
  - [2. Media3 Playback Engine, DRM, Timeshift & Persistent Mini-Player](#2-media3-playback-engine-drm-timeshift--persistent-mini-player)
  - [3. 2D Timeline EPG, Multi-Source XMLTV, Reminders & DVR](#3-2d-timeline-epg-multi-source-xmltv-reminders--dvr)
  - [4. Cinema Hub: Movies, Series, My List, Chapters & Trakt.tv](#4-cinema-hub-movies-series-my-list-chapters--trakttv)
  - [5. 43 Languages & RTL, Android TV Launcher, Voice Search, Remote Remapping & Cloud Sync](#5-43-languages--rtl-android-tv-launcher-voice-search-remote-remapping--cloud-sync)
- [🎮 Android TV Remote Control Map](#-android-tv-remote-control-map)
- [🛠️ Installation & Building](#️-installation--building)
- [📂 Project Architecture](#-project-architecture)
- [📜 License](#-license)
- [⚠️ Disclaimer](#️-disclaimer)

---

## 📸 Screenshots

> All screenshots captured live at **1080p** on **Android TV**.

### 🏠 Unified Home Hub (Studio UI, Live Sports & Events Spotlight)
![VortixTV Home Hub](.github/screenshots/tv-home.png)

| 📡 Live TV 2D EPG Guide & Live Video Preview | 🖼️ Persistent Floating Mini-Player (Picture-in-Menu) |
| :---: | :---: |
| ![VortixTV Live TV 2D EPG](.github/screenshots/tv-live-epg.png) | ![VortixTV Persistent Mini-Player](.github/screenshots/tv-mini-player.png) |

### ▶️ Fullscreen Player OSD (Live Restart, Timeshift, Quality Selector & DVR)
![VortixTV Fullscreen Player OSD](.github/screenshots/tv-player-osd.png)

| 🎬 Movies Catalog (Playlist Filter, Sorting & Ratings) | 🍿 VOD Cinema Details & "More Like This" Posters |
| :---: | :---: |
| ![VortixTV Movies Grid](.github/screenshots/tv-movies-grid.png) | ![VortixTV Cinema Details & More Like This](.github/screenshots/tv-cinema-details.png) |

| 📺 Series Hub (Seasons, Episodes & Watched Tracking) | 🔍 Global Search & Android TV Voice Search |
| :---: | :---: |
| ![VortixTV Series Details](.github/screenshots/tv-series-details.png) | ![VortixTV Global Search](.github/screenshots/tv-global-search.png) |

| 🎨 Settings — Liquid Glass, Classic Dark & Black OLED | 💬 3-Tab Subtitles, Live Preview & Free Online Search |
| :---: | :---: |
| ![VortixTV Appearance Settings](.github/screenshots/tv-settings-appearance.png) | ![VortixTV Subtitles Settings](.github/screenshots/tv-settings-subtitles.png) |

| 🌍 43-Language Localization & Full RTL Mirroring | 🎮 Hardware Remote Button Remapping |
| :---: | :---: |
| ![VortixTV 43-Language Picker](.github/screenshots/tv-settings-language.png) | ![VortixTV Remote Button Remapping](.github/screenshots/tv-settings-remote.png) |

| 🔄 Cross-Platform `VTX1:` QR Sync, Backup & WebDAV | ℹ️ About, QR Codes & In-App Self-Updater |
| :---: | :---: |
| ![VortixTV Backup & VTX1 Cross-Platform Sync](.github/screenshots/tv-settings-cloud-sync.png) | ![VortixTV About & QR Codes](.github/screenshots/tv-settings-about.png) |

---

## ✨ Key Features

### 1. Multi-Protocol IPTV, Multi-Profile & Phone QR Companion
- 🔌 **Full Protocol Support**: **M3U / M3U8 / MPEG-DASH**, **Xtream Codes API** (Live, VOD, Series, Catch-Up, Short EPG), and **Stalker / Ministra MAG Portals** (`MAG250` / `MAG254` / `MAG322` header emulation & automatic `create_link` token refresh).
- 📱 **Phone QR Companion (`/setup`)**: Built-in LAN HTTP server with 4-digit PIN security — scan the QR code on your phone to add playlists, type into TV search, control playback as a remote pad, or export/restore backups.
- 👨‍👩‍👧 **Multi-Profile & Kids Mode**: Isolated favorites & continue watching per profile, 4-digit parental PIN gates for locked categories and profiles, and Kids Mode safety guards.
- 🗂️ **Channel Organization**: Create custom groups, reorder favorites, hide dead channels (including directly from the player error card), assign custom EPG IDs via searchable suggestions, and override logos with automatic community `tv-logos` CDN fallback.

### 2. Media3 Playback Engine, DRM, Timeshift & Persistent Mini-Player
- 🔐 **Native Multi-DRM Engine**: Full **Widevine**, **PlayReady**, **ClearKey** (hex pairs, multi-key, W3C JWK, `drm_legacy`, remote license servers with GET fallback), and **HLS AES-128** — with native `#KODIPROP`, `#EXTVLCOPT`, `#EXTHTTP`, pipe headers, redirect cookie/auth-query propagation, and multi-link automatic failover.
- 🎞️ **Hardware + Software Fallback & FFmpeg Audio**: Media3 ExoPlayer with automatic software HEVC fallback on hardware decoder errors, Auto Frame-Rate Matching (AFR), FFmpeg audio decoding (AC3 / E-AC3 / DTS / TrueHD / FLAC), and real-time **Audio Sync Offset (`±500 ms`)**.
- ⏪ **Live TV Timeshift**: Configurable memory-capped pause/rewind buffer (`Off / 5m / 15m / 30m`) with `-10s` rewind and one-click `Jump to Live`.
- 🖼️ **Persistent Mini-Player (Picture-in-Menu)**: Minimize fullscreen playback to a docked 16:9 floating corner player while browsing Home, TV Guide, or Search — plus full **Android Picture-in-Picture (PiP)** with `RemoteAction` controls, **Multi-View** (`2-Up`, `1+2`, `2×2` with seamless layout switching), and **External Player / Cast handoff**.
- 💬 **Subtitles Engine**: Embedded tracks, local `.srt`/`.vtt`/`.ass`/`.ttml` picker, built-in online subtitle search, live character encoding transcoding (UTF-8, UTF-16LE, Arabic Windows-1256, Latin-1), and live timestamp **Sync Offset (`±5.00 s`)**.

### 3. 2D Timeline EPG, Multi-Source XMLTV, Reminders & DVR
- 📅 **2D Multi-Channel EPG Grid**: Live video preview deck, smart groups (`All`, `Favorites`, `Recent`, Custom Groups), fuzzy XMLTV alias matching, and configurable EPG time-shift offset.
- 🌐 **Multi-Source EPG Manager**: Attach multiple external XMLTV / `.xml.gz` feeds in `Settings → TV Guide (EPG)` with priority ordering, enable/disable toggles, per-source show counts, and scheduled background WorkManager sync.
- 🔔 **Program Reminders ("Remind Me") & Scheduled DVR**: Click any upcoming EPG show to set a reminder (pops an in-app `"Starting Now • Switch Now"` overlay over any screen) or schedule a background DVR recording — plus one-click Live DVR recording and Catch-Up archive playback.

### 4. Cinema Hub: Movies, Series, My List, Chapters & Trakt.tv
- 🍿 **Premium VOD & Series Experience**: Per-tab playlist filtering, sorting (`Default`, `Top Rated`, `Newest`, `A–Z`), full-bleed 2:3 **`More Like This`** poster carousels, automatic TMDB / Cinemeta artwork enrichment, offline downloads with HTTP Range pause/resume, **`My List`** shelf, and **`Mark Watched`** badges.
- ⏭️ **Smart Chapter Skip Intro & Play Next**: Detects embedded MP4/MKV/ID3 `ChapterFrame` (`Intro`, `Recap`, `End Credits`, `Outro`) markers for exact skips and end-credits Up Next countdowns, falling back cleanly to configurable `skipIntroSeconds`.
- 🔄 **Trakt.tv Integration**: TV-friendly Device OAuth QR/code login (`trakt.tv/activate`), bidirectional Watched History & Watchlist sync, and automatic playback scrobbling.

### 5. 43 Languages & RTL, Android TV Launcher, Voice Search, Remote Remapping & Cloud Sync
- 🌍 **43 Languages & Instant RTL Mirroring**: Full native UI localization across **43 languages** (`Afrikaans`, `Arabic`, `Bengali`, `Bulgarian`, `Catalan`, `Chinese Simplified & Traditional`, `Croatian`, `Czech`, `Danish`, `Dutch`, `English`, `Filipino`, `Finnish`, `French`, `German`, `Greek`, `Hebrew`, `Hindi`, `Hungarian`, `Indonesian`, `Italian`, `Japanese`, `Korean`, `Malay`, `Norwegian`, `Persian`, `Polish`, `Portuguese Brazil & Portugal`, `Romanian`, `Russian`, `Serbian`, `Slovak`, `Slovenian`, `Spanish`, `Swahili`, `Swedish`, `Thai`, `Turkish`, `Ukrainian`, `Urdu`, `Vietnamese`) with instant 1-frame runtime switching, automatic System Default detection, searchable picker in `Settings → Language`, and full RTL layout mirroring for Arabic, Hebrew, Persian, and Urdu.
- 🎙️ **Android TV Global Voice Search & Home Channels**: Exposes Live TV, Movies, and Series to the Android TV Launcher search bar & Google Assistant via `VortixTvSearchProvider`, and publishes Favorites & Watch Next rows directly to the Android TV Home screen.
- 🎮 **Hardware Remote Button Remapping**: Rebind `D-Pad Up/Down/Left/Right`, `Long-Press OK`, `Menu`, and color keys (`Red`, `Green`, `Yellow`, `Blue`) to any player action in `Settings → Remote & OSD`.
- ☁️ **Cross-Platform `VTX1:` Sync & WebDAV Cloud Sync**: Transfer playlists, favorites, and themes between Android TV, Windows, and Samsung Tizen via **`VTX1:` QR/Sync codes**, or push & pull Schema v8 backups across devices via any WebDAV server — with optional auto-sync on launch.
- 🚀 **Startup Destination & In-App Self-Updater**: Boot straight into Home, Live TV Guide, Last Played Channel, Movies, Series, Multi-View, or Search — plus automatic boot start (`BOOT_COMPLETED`), OLED Burn-In Protection Clock, and one-click GitHub Releases APK self-updating.

---

## 🎮 Android TV Remote Control Map

| Remote Button | Default Action in Fullscreen Player | Remappable? |
| :--- | :--- | :---: |
| **D-Pad Up / Down** • **CH+ / CH−** | Surf Next / Previous Channel (with configurable zap debounce) | ✅ |
| **D-Pad Left** (Live TV) | Open 2-Column Groups & Channels Mini-Zap Overlay | ✅ |
| **D-Pad Left / Right** (VOD) | Seek `−10s` / `+10s` | ✅ |
| **OK / Center** | Show / Hide Player OSD & Recent Channels Strip | — |
| **Long-Press OK** | Open Groups & Channels Overlay | ✅ |
| **Digits `0–9`** | Direct Channel Number Jump | — |
| **INFO / `I`** | Toggle Live Video Telemetry HUD | ✅ |
| **Menu / Red / Green / Yellow / Blue** | Assignable to DVR, Mini-Player, Tracks, Aspect, Favorites, Multi-View, etc. | ✅ |
| **Back** | Close Overlay / Minimize to Mini-Player (optional) / Exit Player | ✅ |

---

## 🛠️ Installation & Building

### Option 1: Install Pre-Built APK (Recommended)
1. Download **`VortixTV-release.apk`** from the [GitHub Releases](https://github.com/Rusty24h/VortixTV-Android/releases) page.
2. **On Android TV / Google TV**:
   - Transfer via USB drive, local network transfer, or `adb install -r VortixTV-release.apk`.
   - Allow **Install unknown apps** when prompted (also enables built-in one-click updates via `Settings → Updates`).
3. **On Android Phone / Tablet**:
   - Tap the downloaded `.apk` to install.

### Option 2: Build from Source
Requirements: **JDK 21** and **Android SDK (API 37 / compileSdk 37)**.

```bash
# Clone the repository
git clone https://github.com/Rusty24h/VortixTV-Android.git
cd VortixTV-Android

# Run unit & Compose UI tests
./gradlew :app:testDebugUnitTest

# Build Debug APK
./gradlew :app:assembleDebug

# Build Signed Release APK (configure KEYSTORE_PATH / STORE_PASSWORD / KEY_ALIAS / KEY_PASSWORD)
./gradlew :app:assembleRelease
```

---

## 📂 Project Architecture

```text
app/src/main/java/com/example/
├── VortixApplication.kt                # Singleton AppContainer + shared Coil ImageLoader
├── MainActivity.kt                     # Adaptive TV/Phone shell, PiP, Voice Search & overlays
├── VortixBootReceiver.kt               # Auto-start on TV boot receiver
├── i18n/VortixI18n.kt                  # 43-language reactive localization & RTL mirroring engine
├── data/
│   ├── model/VortixModels.kt           # Room entities, settings, remote key bindings
│   ├── local/                          # Room DB (v13, WAL + indexes), DataStore prefs
│   ├── parser/                         # M3U/KODIPROP/DRM parser & XMLTV EPG + alias engine
│   ├── remote/                         # Xtream, Stalker MAG, Trakt, WebDAV Cloud Sync,
│   │                                   # TMDB/Cinemeta, OpenSubtitles, LAN QR Server, Updater
│   ├── repository/                     # Streaming sync engine, GlobalSearchEngine
│   ├── sync/                           # WorkManager periodic EPG & scheduled DVR workers
│   └── tv/                             # Android TV Home Channels & Global Voice Search Provider
├── player/
│   ├── VortixPlayerFactory.kt          # Media3 ExoPlayer, FFmpeg audio, Timeshift buffer
│   ├── VortixDrmEngine.kt              # Widevine / PlayReady / ClearKey / Header & Cookie engine
│   ├── ChapterSkipDetector.kt          # Media chapter Intro / Recap / Credits detector
│   ├── AudioSyncOffsetProcessor.kt     # Thread-safe PCM frame-aligned audio delay/trim
│   ├── DvrRecorderManager.kt           # Live MPEG-TS / HLS background DVR recorder
│   └── OfflineDownloadManager.kt       # Pause/resume HTTP Range VOD/Series downloader
└── ui/
    ├── components/GlassComponents.kt   # Liquid Glass cards, TV focus buttons, PIN dialog
    ├── theme/Theme.kt                  # Accent themes & surface styles
    ├── viewmodel/VortixViewModel.kt    # Reactive Flows, playback, Trakt, WebDAV, reminders
    └── screens/                        # Home, Live EPG, Movies/Series, Player, Mini-Player,
                                        # Multi-View, Search, DVR/Radio/OLED, Settings, Modals
```

---

## 📜 License

This project is licensed under the [MIT License](LICENSE) — free for personal and community use.
Android and Android TV are trademarks of Google LLC. This application is an independent client implementation.

## ⚠️ Disclaimer

This application is provided for personal use with legally obtained content. **VortixTV does not provide, host, or bundle any IPTV channels, playlists, or media streams.** The developer is not responsible for third-party playlists, external content, or compatibility issues on unsupported devices.
