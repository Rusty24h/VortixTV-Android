# Changelog

All notable changes to **VortixTV for Android TV, Tablet & Phone** are documented here.
The release workflow automatically extracts the matching `## [vX.Y.Z]` section into GitHub Release notes and the in-app **Settings → Updates** card.

## [v1.4.0] - 2027-01-02

- **Home** puts your next channel, movie or episode up front with artwork and resume progress. Use Edit on Home to reorder or hide rows.
- **Live TV** has a larger program timeline, aligned channel numbers and a preview with current and upcoming shows. Press Right to browse programs, Left to reach groups and Back from playback to return to your channel.
- **Player controls** keep the picture clear and distinguish live program times from the playback position. Short rolling live windows no longer look like movies about to end.
- **Movies and Series** show more posters at once. Use the playlist and sort menus to narrow the catalog. Season selection and episode progress now appear above related titles.
- **Settings and DVR** have clearer sections and remote-friendly menus that return focus when closed. Clearing viewing history requires confirmation. Search, Radio and Multi-View also have updated layouts.
- **Playback and large playlists** benefit from startup and catalog optimizations, shorter initial buffering on supported live profiles, and improved recovery from interrupted streams.
- **Backups and sync** preserve more viewing data, including My List and resume positions for matching titles. This release also improves compatibility with VortixTV for Windows.

## [v1.3.1] - 2027-01-01
- **📱 New Phone & Tablet Launcher Icon**: Introduced a new luminous cyan-to-magenta vortex play icon with the Play triangle placed dead-center in every launcher mask (circle, squircle, rounded square).
- **✨ Clean Adaptive Layers**: The artwork background was removed into a true transparent foreground over a seamless deep-midnight gradient, so adaptive icon parallax has no seams or dark halos.
- **🎨 Material You Themed Icon**: Added a crisp white monochrome silhouette for Android 13+ themed launcher icons, and regenerated all legacy `mdpi`–`xxxhdpi` square & round icons.
- The Android TV banner and in-app brand mark are unchanged.

## [v1.3.0] - 2027-01-01
- **🎨 Refined Studio Design, Black OLED & Unified VortixTV Branding**: Replaced the legacy backdrop with a clean matte obsidian studio canvas, added true `#000000` **Black OLED** alongside **Liquid Glass** & **Classic Dark** with live 3-up preview cards, redesigned **Settings** with Swiss-modernist grouping and TV click-to-cycle pills, introduced a bold full-frame Android TV launcher banner & adaptive icons, and matched the in-app **VORTIX TV** mark cleanly to the active accent color.
- **⚡ Automatic TS → HLS Failover, Adaptive Seek & Non-Seamless HDMI AFR**: Added automatic one-shot `.ts` → `.m3u8` failover across all 4 playback engines (Fullscreen Player, Mini-Player, EPG Preview, and Multi-View), progressive hold-to-seek acceleration (`10s → 30s → 2m → 5m`), `0–9` percentage timeline jump on VOD/Series, optional **Non-Seamless HDMI Refresh Mode** (`23.976 / 24 / 25 / 29.97 / 50 / 59.94 / 60 Hz`), `0.5x–2.0x` VOD/Series/Catch-Up playback speed, and one-click live program **↺ Restart**.
- **🧠 Per-Channel Track Memory, In-Player Episodes Drawer & Sleep Timer Prompt**: Automatically remembers audio language, subtitle track/off state, and aspect ratio per channel; adds a D-pad **Episodes Drawer** with season selector & completion progress inside the player; and adds a live **Sleep Timer countdown pill** with a 60-second **Stay Awake (`+15 min` / `Cancel` / `Stop Now`)** prompt.
- **📺 Advanced TV Guide, Custom Groups, Inline Rename & Series-Link Auto-Record**: Added first-class multi-playlist **Custom Groups**, bulk Manage Favorites & Copy/Move modes, interactive Group/Channel reordering, inline **Rename Channel / Group**, **Per-Channel EPG Time Offset** (`±12h`), `0–9` channel-number quick jump on Home & TV Guide, **7-Day Catch-Up Days** browser, **Watch History**, **Auto-Tune Program Reminders** (10-second countdown), and **Series-Link Auto-Record** rules with automatic EPG scheduling.
- **🔐 Protocol, DVR AES-128 & Multi-View Reliability**: Added RFC 8216 **AES-128 HLS decryption** on the fly inside the DVR recorder, **Stalker multi-page series & `season_id`** portal pagination, **Multi-View Max-Connection Guard** reading provider limits (`X/Y conn`), external USB/SAF recording folder support with configurable start/end padding, **NAS / Network Share** auto-upload for DVR recordings & backups, and full preservation of user customizations across M3U/Xtream/Stalker resyncs.
- **💬 3-Tab Subtitles, Free Online Search & Cinema Upgrades**: Rebuilt **Settings → Subtitles** with live preview, circular color swatches, TV click-to-cycle controls, **Free Online Subtitles** toggle, and optional OpenSubtitles.com API key; added **Watch Trailer** (native YouTube TV + in-app WebView embed fallback), clickable **Genres / Director / Cast** discovery chips, season watched counters, Movie Resume vs Start Over prompt, **Live Sports & Events** spotlight shelf, and **Trakt PKCE** secretless device login.
- **🔄 Cross-Platform `VTX1:` Sync QR, Quick Clean, Speed Diagnostics & Phone Companion**: Added bidirectional **`VTX1:` Sync Code + QR Display / Camera & Image Scan** (compatible with VortixTV on Tizen & Windows), **Quick Clean** bulk region/bouquet prefix filter, **Network Speed Diagnostics** with 1-click recommended buffer apply, **Low-RAM / Reduced Effects Mode** for Firestick & budget TV sticks, sanitized **Export Debug Report** with automatic crash capture, and an upgraded **`/setup` Phone Companion** web portal (Live Now Playing, full-catalog channel switcher, `.srt`/`.vtt` subtitle upload, `VTX1:`/API key push, and Wi-Fi DVR `.ts` downloads).
- **🌍 43-Language Parity, Accessibility & Phone Polish**: Expanded all **43 language packs** to **1,225 keys each (52,675 localized strings)** verified by automated parity tests, added TalkBack headings & semantics across menus/players, polished 360dp phone portrait layouts, and upgraded Room DB cleanly via `MIGRATION_11_12` & `MIGRATION_12_13` plus Schema v8 Backup/Restore.

## [v1.2.1] - 2026-12-31
- **🎛️ DRM & Live Video Quality Selector**: Added a one-tap **`[HQ] Auto (…)`** quality pill button on both Android TV/tablet and compact phone OSD bars plus a floating, D-pad-navigable **Video Quality** picker showing resolution, frame rate, bitrate, and codec — with proper multi-AdaptationSet override clearing across Widevine, PlayReady, ClearKey DASH, and ABR HLS streams.
- **🔐 Resilient CDN Token, Cookie & Automatic HTTP 401/403 Recovery**: Preserves clean cookie-only `#EXTHTTP` stream URLs without injecting unsolicited query parameters on initial requests; parses Akamai (`exp=` / `/hdntl=.../`) and CloudFront (`expires=`) token expiry timestamps; captures rotated redirect tokens & `Set-Cookie` headers with host-scoped expired-cookie pruning; and performs automatic pre-play, proactive pre-expiry, and coalesced mid-stream HTTP 401/403 recovery (CDN redirect probe → throttled M3U playlist credential refresh updating sibling channels in Room DB).
- **⚡ Live-Edge DVR & Continuous Playback Stability**: Fixed live DASH/HLS streams with DVR windows starting at `00:00` instead of the live edge (`resetPosition = true`), and added automatic seamless `BehindLiveWindow` snap-to-live recovery so short-window live streams run continuously without dropping playback.
- **🔓 Clear HLS with Placeholder ClearKey Compatibility**: Stopped forcing ClearKey `MediaDrm` sessions on clear HLS/DASH streams tagged with dummy ClearKey payloads (`"AAA"`), restoring smooth playback across mixed-DRM playlists.
- **🎨 Player OSD & Geo-Block Diagnostics Polish**: Fixed the `RECENT` chip bar overlapping the playback error card on phones, shortened the TV Timeshift `Jump to Live` button so far-right Record/MultiView controls never clip, and added clear **`Geo-Blocked / Region Restricted (HTTP 450 / 451)`** error messaging.
- **🧪 Expanded Unit & Mock-Server Test Suite**: Added end-to-end tests covering Akamai token parsing, path/query token replacement, cookie-only requests, coalesced HTTP 403 recovery, Room credential refresh, and dummy ClearKey handling.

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
