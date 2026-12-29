# VortixTV for Android

A native, living-room-first IPTV and Hardware-DRM media player for **Android TV, Google TV, Fire TV, Tablets, and Phones**, built with **Kotlin**, **Jetpack Compose**, **AndroidX Media3 (ExoPlayer)**, **FFmpeg Software Audio**, and **Room**.

---

## Features

### Native Media3 Playback, FFmpeg Audio & DRM Engine
- **Hardware & Software DRM**: Widevine (`serviceCertificate` + `X-Custom-Data` + custom license headers), PlayReady, ClearKey (inline hex, multi-key, UUID, Base64URL, W3C JWK, nested wrapper JSON, Kodi 21 `drm_legacy` / `license_headers`, remote ClearKey POST→GET fallback), and HLS AES-128.
- **Built-in FFmpeg Audio Decoder**: Native Media3 FFmpeg extension decoding **AC3, E-AC3 (Dolby Digital+), DTS, Dolby TrueHD, FLAC, and ALAC** in software on TV boxes without licensed Dolby passthrough.
- **Smart Stream Header & Redirect Engine**: Native OkHttp interceptor handling pipe headers (`|User-Agent=...&Referer=...&Cookie=...`), `%7C` URL safety, redirect auth-query propagation, and `Set-Cookie` session carry-over with zero local proxy overhead.
- **Automatic Multi-Link Failover & Recovery**: Auto-failover across backup stream links, one-tap `Refresh Link`, `HLS ↔ TS` toggle, and automatic reconnect on transient network drops.

### Full IPTV Protocol Support & Fuzzy XMLTV EPG
- **M3U / M3U8**: Remote URLs, local file import, direct HLS master/media manifests, `#KODIPROP`, `#EXTVLCOPT`, `#EXTHTTP`, and multi-URL EPG discovery.
- **Xtream Codes API**: Constant-memory streaming sync, instant on-demand VOD/Series category hydration, short-EPG hydration, Catch-Up timeshift, and account expiry/connection metadata.
- **Stalker MAG Portals**: `MAG250` / `MAG254` / `MAG322` emulation, token refresh, live genres, VOD/Series hydration, and EPG ingestion.
- **Fuzzy XMLTV Channel Matching**: Parses `<channel><display-name>` and matches country prefixes (`[IN]`, `UK |`), quality suffixes (`FHD`, `4K`, `HEVC`), TLD-stripped IDs, and numeric prefix IDs automatically.

### Living-Room UX & Productivity
- **Unified Global Search**: Instant ranked search across Live TV, On-Now/Upcoming EPG shows, Movies, Series, Groups, and remote Xtream/Stalker catalogs.
- **Customizable Startup & Background Sync**: Choose your startup screen (**Home**, **Live TV Guide**, **Last Played Channel**, **Movies**, **Series**, **Multi-View**, or **Global Search**), optional **Auto-Start on TV Boot**, and periodic **WorkManager** background EPG auto-sync.
- **Phone Companion Portal (QR Code)**: PIN-protected LAN web app for adding/uploading playlists, controlling your TV with a D-Pad/keyboard remote, and downloading/restoring JSON backups from your phone.
- **Tracks, Audio/Subtitle Defaults & Online Subtitles**: Set preferred Audio & Subtitle languages, load local `.srt`/`.vtt`/`.ass` files, or search and attach online subtitles directly inside the player.
- **Multi-View, DVR, Profiles & PiP**: 2–4 tile Multi-View, live DVR recording, offline VOD downloads, Kids Mode & PIN-protected user profiles, Android System Picture-in-Picture, and an in-app GitHub Releases APK self-updater.

---

## Building from Source

```bash
# Run unit, migration, and Compose UI tests
./gradlew :app:testDebugUnitTest

# Build Debug APK
./gradlew :app:assembleDebug

# Build R8-minified Release APK (requires KEYSTORE_PATH, STORE_PASSWORD, KEY_PASSWORD, KEY_ALIAS)
./gradlew :app:assembleRelease
```

---

## Support

If you find VortixTV useful, consider supporting development on [Ko-fi](https://ko-fi.com/rusty24h).
