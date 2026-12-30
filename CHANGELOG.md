# Changelog

All notable changes to **VortixTV for Android TV, Tablet & Phone** are documented here.
The release workflow automatically extracts the matching `## [vX.Y.Z]` section into GitHub Release notes and the in-app **Settings → Updates** card.

## [v1.2.0] - 2026-12-30
- **🌍 43-Language Localization**: Full native UI localization across **43 languages** (`Afrikaans`, `Arabic`, `Bengali`, `Bulgarian`, `Catalan`, `Chinese Simplified & Traditional`, `Croatian`, `Czech`, `Danish`, `Dutch`, `English`, `Filipino`, `Finnish`, `French`, `German`, `Greek`, `Hebrew`, `Hindi`, `Hungarian`, `Indonesian`, `Italian`, `Japanese`, `Korean`, `Malay`, `Norwegian`, `Persian`, `Polish`, `Portuguese Brazil & Portugal`, `Romanian`, `Russian`, `Serbian`, `Slovak`, `Slovenian`, `Spanish`, `Swahili`, `Swedish`, `Thai`, `Turkish`, `Ukrainian`, `Urdu`, `Vietnamese`) bundled as 43 verified JSON packs (**1,189 keys per language / 51,127 localized strings**).
- **🔁 Instant 1-Frame Switching & Full RTL Mirroring**: Switch languages live with zero restart and zero playback interruption — with full right-to-left (`RTL`) layout mirroring for **Arabic**, **Hebrew**, **Persian**, and **Urdu**, plus LTR bidi isolates on QR/link URLs.
- **🔎 Dedicated `Settings → Language` Picker**: Searchable 43-language grid with **System Default** auto-detection (including regional variants `pt-BR`/`pt-PT` and `zh-CN`/`zh-TW`), native & English names, language codes, and `RTL` badges.
- **☁️ Backup & Cloud Sync Persistence**: Selected display language persists across restarts and syncs automatically through Schema v6 JSON Backup/Restore and WebDAV Cloud Sync.
- **🧪 Reliability & Test Suite**: Added automated Robolectric `VortixI18nTest` verifying all 43 asset bundles, key parity, placeholder parity, and RTL flags (`40/40` tests passing), plus fixed a Room teardown race in DVR recording tests.

## [v1.1.1] - 2026-12-29
- **🖼️ Persistent Floating Mini-Player (Picture-in-Menu)**: Minimize live or VOD playback into a docked 16:9 corner player while browsing Home, TV Guide, or Search — with instant expand, pause/play, mute, and close controls on both Android TV and phones.
- **🎮 Hardware Remote Button Remapping**: Rebind `D-Pad Up/Down/Left/Right`, `Long-Press OK`, `Menu`, and color keys (`Red`, `Green`, `Yellow`, `Blue`) to preferred player actions in **Settings → Remote & OSD**.
- **🔔 EPG Program Reminders ("Remind Me")**: Schedule on-screen **"Starting Now • Switch Now"** alerts for upcoming EPG programs and manage them in the DVR hub.
- **🌐 Multi-Source EPG Manager & Smart EPG ID Suggestions**: Add, reorder, toggle, and sync multiple external XMLTV / `.xml.gz` feeds in **Settings → TV Guide (EPG)**, with searchable EPG ID autocomplete when managing channels.
- **🎙️ Android TV Global Voice Search**: Exposes Live TV channels, Movies, and Series to the Android TV Launcher search bar & Google Assistant via `VortixTvSearchProvider`.
- **☁️ Cross-Device Cloud Sync (WebDAV)**: Push & pull Schema v6 backups across TVs and mobile devices via any standard WebDAV server, with optional auto-sync on app launch.
- **📱 Phone & Tablet Polish**: Responsive Settings playlist header wrapping, Mini-Player navigation bar clearance, and refined landscape player OSD alert positioning.

## [v1.1.0] - 2026-12-29
- **🍿 Cinema Hub Upgrades**: `More Like This` 2:3 full-bleed poster carousels, per-tab playlist filtering, sorting (`Default`, `Top Rated`, `Newest`, `A–Z`), `My List` watchlist shelf, and `Mark Watched` checkmarks.
- **⏭️ Smart Chapter Skip Intro & Play Next**: Embedded MP4/MKV/ID3 chapter detection (`Intro`, `Recap`, `End Credits`, `Outro`) with configurable fallback skip duration.
- **⏪ Live TV Timeshift**: Memory-capped rolling pause/rewind buffer (`Off / 5m / 15m / 30m`) with `-10s` rewind and one-click `Jump to Live`.
- **🖼️ Automatic Logo Fallback & Hide Dead Channel**: Community logo resolution fallback and one-click hiding of broken channels directly from the player error card.
- **🔄 Trakt.tv Sync**: Device OAuth QR/code login, bidirectional Watched History & Watchlist sync, and automatic scrobbling.

## [v1.0.2] - 2026-12-29
- **VOD Skip Intro & Play Next**: Dismissible floating `Skip Intro` pill, automatic end-credits `Up Next` countdown across episodes and movies, and dedicated player OSD seek/skip controls.
- **Auto Software-Decoder Fallback & TV Focus Polish**: Automatic software video decoder fallback when hardware HEVC fails on 4K VOD, uncropped top/side poster focus highlights on Android TV, clean 1-decimal ratings, and crisp channel logos across Live Guide & Search.
- **Protocol & UI Polish**: Reconciled Stalker MAG / Xtream / M3U provider counts, multi-playlist Live Guide grouping, compact TV Startup Destination drawer, and trimmed redundant hints.

## [v1.0.1] - 2026-12-29
- **Phone Controls & Global Search Polish**: Brightness/volume swipe gestures, Screen Lock, Auto-Rotate, and responsive Global Search input on phones.
- **TMDB / Cinemeta Enrichment & Android TV Home Channels**: Automatic movie/series artwork & metadata enrichment, Android TV Home channels, PiP `RemoteAction` buttons, Custom Channel Groups, Scheduled DVR, External Player handoff, and live Audio Sync Offset (`±500 ms`).

## [v1.0.0] - 2026-12-28
- **Initial Android TV, Tablet & Phone Release**: Native Jetpack Compose Liquid Glass UI, Media3 ExoPlayer + FFmpeg Audio, multi-DRM (`Widevine`, `PlayReady`, `ClearKey`, `HLS AES-128`), M3U/Xtream/Stalker MAG protocols, 2D Timeline EPG, Multi-View, Live DVR, Offline Downloads, Phone QR Companion, Multi-Profile & Kids Mode, and In-App GitHub Releases Self-Updater.
